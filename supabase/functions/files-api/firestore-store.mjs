import {
  buildCanonicalObjectPath,
  computePayloadHash,
  FileApiError,
  grantAllowsPurpose,
  readOperation,
} from "./core.mjs";

const PROVIDER = "SUPABASE";
const UPLOAD_STATES = new Set(["INTENT_CREATED", "PENDING", "VERIFYING"]);
const TOMBSTONES = new Set(["DELETING", "DELETED"]);
const ORPHAN_RECHECK_MS = 60 * 60 * 1000;

function fail(status, code, message, extra) {
  throw new FileApiError(status, code, message, extra);
}

function intentIdentity(intent) {
  return {
    documentId: intent.documentId,
    ownerUid: intent.ownerUid,
    versionId: intent.versionId,
  };
}

function readyResult(version) {
  return {
    status: "READY",
    documentId: version.documentId,
    versionId: version.versionId,
    sha256: version.sha256,
    sizeBytes: version.sizeBytes,
    duplicateWarning: Boolean(version.duplicateWarning),
  };
}

/** Server-owned routing, operations and indexes around the canonical owner-scoped V2 documents. */
export function createFirestoreMetadataStore(db) {
  const owners = db.collection("fileDocumentOwners");
  const intents = db.collection("fileUploadIntents");
  const cleanupLease = db.doc("fileMaintenance/cleanupOrphans");
  const userRef = (uid) => db.collection("users").doc(uid);
  const docRef = (uid, id) => userRef(uid).collection("documents").doc(id);
  const versionRef = (uid, id, version) => docRef(uid, id).collection("versions").doc(version);
  const operationRef = (input, operation) =>
    userRef(input.ownerUid).collection("fileOperations").doc(`${operation}_${input.requestId}`);
  const referenceQuery = (doc) => doc.collection("fileReferences");
  const hashMatches = async (uid, courseId, sha256) => {
    const key = await computePayloadHash([courseId, sha256]);
    return userRef(uid).collection("fileReadyHashes").doc(key).collection("matches");
  };

  async function referenceKinds(transaction, doc) {
    const refs = await transaction.get(referenceQuery(doc));
    // A malformed server-side reference still prevents deletion.
    return [...new Set(refs.docs.map((ref) => ref.get("kind") || "FILE_REFERENCE"))];
  }

  async function lookupDocument(id) {
    const owner = (await owners.doc(id).get()).get("ownerUid");
    if (!owner) return null;
    const doc = docRef(owner, id);
    const data = (await doc.get()).data();
    if (data?.provider !== PROVIDER || data.ownerUid !== owner) return null;
    return { doc, data };
  }

  async function readDeleteDocument(tx, input) {
    const doc = docRef(input.ownerUid, input.documentId);
    const record = (await tx.get(doc)).data();
    if (!record) fail(410, "GONE", "Document has been deleted.");
    if (record.provider !== PROVIDER || record.ownerUid !== input.ownerUid) {
      fail(404, "NOT_FOUND", "Document not found.");
    }
    return { doc, record };
  }

  function assertDeleteOperation(record, operationId) {
    if (!TOMBSTONES.has(record.status) || record.deleteOperationId !== operationId) {
      fail(409, "STALE_VERSION", "Delete operation is no longer current.");
    }
  }

  function assertDeletionVersions(versions) {
    if (versions.some((version) => version.get("provider") !== PROVIDER)) {
      fail(409, "CONFLICT", "Document versions belong to a different storage provider.");
    }
  }

  async function readDeletionVersions(tx, doc) {
    const versions = (await tx.get(doc.collection("versions"))).docs;
    assertDeletionVersions(versions);
    return versions;
  }

  async function resolveFinalize(tx, input) {
    const op = operationRef(input, "finalize");
    const operation = readOperation((await tx.get(op)).data(), input.payloadHash);

    const intent = intents.doc(input.intentId);
    const pointer = (await tx.get(intent)).data();
    if (!pointer || pointer.versionId !== input.versionId) fail(404, "NOT_FOUND", "Upload intent not found.");
    if (pointer.ownerUid !== input.ownerUid) fail(403, "PERMISSION_DENIED", "You do not own this upload intent.");

    const doc = docRef(input.ownerUid, pointer.documentId);
    const docData = (await tx.get(doc)).data();
    if (!docData) fail(410, "GONE", "Document has been deleted.");
    if (docData.provider !== PROVIDER || docData.ownerUid !== input.ownerUid) {
      fail(404, "NOT_FOUND", "Document not found.");
    }
    if (!operation?.result && TOMBSTONES.has(docData.status)) fail(410, "GONE", "Document has been deleted.");
    const version = versionRef(input.ownerUid, pointer.documentId, pointer.versionId);
    const record = (await tx.get(version)).data();
    if (!record || record.intentId !== input.intentId) fail(404, "NOT_FOUND", "Upload intent not found.");
    if (record.provider !== PROVIDER) fail(409, "CONFLICT", "Document version belongs to a different storage provider.");
    // A successful idempotency result is usable only while its document and version
    // still belong to this provider; beginFinalize and commitFinalize share this check.
    if (operation?.result) return { result: operation.result };

    if (record.status === "READY") {
      const result = readyResult(record);
      tx.set(op, { payloadHash: input.payloadHash, result, createdAt: operation?.createdAt ?? new Date(input.nowMs) });
      return { result };
    }
    if (!UPLOAD_STATES.has(record.status) || record.expiresAt.toMillis() <= input.nowMs) {
      fail(410, "GONE", "Upload intent has expired; request a new upload-intent.");
    }
    return { op, operation, doc, docData, version, record };
  }

  async function assertLease(tx, leaseId, nowMs) {
    const lease = (await tx.get(cleanupLease)).data();
    if (lease?.leaseId !== leaseId || lease.expiresAt.toMillis() <= nowMs) {
      fail(409, "LEASE_HELD", "The cleanup lease is no longer active.", { retryable: true });
    }
  }

  return {
    async reserveUpload(input) {
      return db.runTransaction(async (tx) => {
        const op = operationRef(input, "upload-intent");
        const replay = readOperation((await tx.get(op)).data(), input.payloadHash);
        if (replay) {
          const previous = replay.result;
          const intent = intents.doc(previous.intentId);
          const pointer = (await tx.get(intent)).data();
          const doc = (await tx.get(docRef(input.ownerUid, previous.documentId))).data();
          const record = (await tx.get(versionRef(input.ownerUid, previous.documentId, previous.versionId))).data();
          if (!pointer || !doc || !record) fail(410, "GONE", "This upload intent is no longer active.");
          if (doc.provider !== PROVIDER || doc.ownerUid !== input.ownerUid) {
            fail(404, "NOT_FOUND", "Document not found.");
          }
          if (record.provider !== PROVIDER) {
            fail(409, "CONFLICT", "Document version belongs to a different storage provider.");
          }
          if (TOMBSTONES.has(doc.status) || !UPLOAD_STATES.has(record.status) || record.expiresAt.toMillis() <= input.nowMs) {
            fail(410, "GONE", "This upload intent is no longer active.");
          }
          if (!pointer.cleanupAt || pointer.cleanupAt.toMillis() < input.cleanupAtMs) {
            tx.update(intent, { cleanupAt: new Date(input.cleanupAtMs) });
          }
          return previous;
        }

        const locator = owners.doc(input.documentId);
        const route = (await tx.get(locator)).data();
        if (route && route.ownerUid !== input.ownerUid) {
          fail(403, "PERMISSION_DENIED", "You do not own this document.");
        }
        const doc = docRef(input.ownerUid, input.documentId);
        const previous = (await tx.get(doc)).data();
        if (route && !previous) fail(410, "GONE", "Document has been deleted.");
        if (previous && (!route || previous.provider !== PROVIDER)) {
          fail(409, "CONFLICT", "Existing document is not managed by the file API.");
        }
        if (previous && TOMBSTONES.has(previous.status)) fail(410, "GONE", "Document has been deleted.");
        if (input.expectedVersion !== null && previous?.version !== input.expectedVersion) {
          fail(409, "STALE_VERSION", "Document version has changed; reload before uploading a new version.");
        }

        const versionNumber = (previous?.latestVersionNumber || 0) + 1;
        const versionId = "v" + versionNumber;
        const objectPath = buildCanonicalObjectPath({
          scope: "LEARNING_DOC", uid: input.ownerUid, docId: input.documentId,
          versionNumber, sha256: input.sha256, safeName: input.safeName,
        });
        const file = {
          courseId: input.courseId, fileName: input.fileName, mimeType: input.mimeType, sizeBytes: input.sizeBytes,
        };
        const createdAt = new Date(input.nowMs);
        const expiresAt = new Date(input.expiresAtMs);
        const version = {
          ...file, provider: PROVIDER, documentId: input.documentId, ownerUid: input.ownerUid,
          versionId, versionNumber, objectPath, sha256: input.sha256, intentId: input.intentId,
          uploadIntentKey: input.requestId, finalizeKey: null, status: "INTENT_CREATED",
          createdAt, expiresAt, updatedAt: createdAt,
        };
        if (!route) tx.create(locator, { ownerUid: input.ownerUid });
        if (previous) {
          tx.update(doc, { latestVersionNumber: versionNumber, version: previous.version + 1, updatedAt: createdAt });
        } else {
          tx.create(doc, {
            ...file, provider: PROVIDER, ownerUid: input.ownerUid, documentId: input.documentId,
            status: "PENDING", topic: null, tags: [], docType: input.mimeType, currentVersionId: null,
            currentVersionNumber: 0, latestVersionNumber: versionNumber, version: 1,
            lastPage: 1, scrollOffset: 0, deletedAt: null, createdAt, updatedAt: createdAt,
          });
        }
        tx.create(versionRef(input.ownerUid, input.documentId, versionId), version);
        tx.create(intents.doc(input.intentId), {
          ...intentIdentity(version), cleanupAt: new Date(input.cleanupAtMs),
        });
        const result = { intentId: input.intentId, documentId: input.documentId, versionId, objectPath, expiresAt: expiresAt.toISOString() };
        tx.create(op, { payloadHash: input.payloadHash, result, createdAt });
        return result;
      });
    },

    async beginFinalize(input) {
      return db.runTransaction(async (tx) => {
        const state = await resolveFinalize(tx, input);
        if (state.result) return { result: state.result };
        const now = new Date(input.nowMs);
        if (state.record.status !== "VERIFYING") {
          tx.update(state.version, { status: "VERIFYING", updatedAt: now });
        }
        if (!state.operation) {
          tx.create(state.op, { payloadHash: input.payloadHash, result: null, createdAt: now });
        }
        return { record: state.record };
      });
    },

    async commitFinalize(input) {
      return db.runTransaction(async (tx) => {
        const state = await resolveFinalize(tx, input);
        if (state.result) return state.result;
        const { record, docData } = state;
        const matches = await hashMatches(input.ownerUid, record.courseId, record.sha256);
        const previousMatches = await tx.get(matches.limit(2));
        const duplicateWarning = previousMatches.docs.some((doc) => doc.id !== record.documentId);
        const updatedAt = new Date(input.nowMs);
        const result = readyResult({ ...record, duplicateWarning });
        tx.set(matches.doc(record.documentId), { documentId: record.documentId });
        tx.update(state.version, { status: "READY", finalizeKey: input.requestId, duplicateWarning, updatedAt });
        if (record.versionNumber > (docData.currentVersionNumber || 0)) {
          tx.update(state.doc, {
            currentVersionId: record.versionId, currentVersionNumber: record.versionNumber,
            courseId: record.courseId, fileName: record.fileName, mimeType: record.mimeType,
            sizeBytes: record.sizeBytes, docType: record.mimeType, status: "READY", updatedAt,
          });
        }
        // Keep the cleanup marker until the last signed upload URL can no longer
        // put bytes back after an early delete of this finalized version.
        tx.set(state.op, { payloadHash: input.payloadHash, result, createdAt: state.operation?.createdAt ?? updatedAt });
        return result;
      });
    },

    async getDocument(documentId) {
      return (await lookupDocument(documentId))?.data ?? null;
    },

    async getVersion(documentId, versionId) {
      const located = await lookupDocument(documentId);
      if (!located) return null;
      const version = (await located.doc.collection("versions").doc(versionId).get()).data();
      // Used both before signing and during the post-sign access recheck.
      return version?.provider === PROVIDER ? version : null;
    },

    async getPackGrant(targetUid, documentId, versionId, purpose, nowMs) {
      const located = await lookupDocument(documentId);
      if (!located) return null;
      const refs = await referenceQuery(located.doc).where("kind", "==", "PACK").get();
      let insufficient = null;
      let terminal = null;
      for (const ref of refs.docs) {
        const data = ref.data();
        if (data.versionId !== versionId || !data.packId || !data.snapshotId) continue;
        const pack = db.collection("studyPacks").doc(data.packId);
        const [grantDoc, snapshotDoc, packDoc] = await Promise.all([
          pack.collection("grants").doc(targetUid).get(),
          pack.collection("snapshots").doc(data.snapshotId).get(),
          pack.get(),
        ]);
        const grant = grantDoc.data();
        const snapshot = snapshotDoc.data();
        if (!grant || grant.targetUid !== targetUid || grant.snapshotId !== data.snapshotId ||
            packDoc.get("ownerUid") !== located.data.ownerUid ||
            snapshot?.immutable !== true || snapshot.ownerUid !== located.data.ownerUid ||
            !Array.isArray(snapshot.items) ||
            !snapshot.items.some((item) => (item?.documentId ?? item?.docId) === documentId &&
              (item?.sourceVersionId ?? item?.versionId) === versionId)) continue;

        const expiresAtMs = grant.expiresAt?.toMillis() ?? null;
        const status = packDoc.get("status") !== "PUBLISHED" ? "REVOKED" : grant.status;
        const result = { status, rights: grant.rights, expiresAtMs };
        if (status === "ACTIVE" && (!expiresAtMs || expiresAtMs > nowMs)) {
          if (grantAllowsPurpose(grant.rights, purpose)) return result;
          insufficient = result;
        } else {
          terminal = result;
        }
      }
      return insufficient ?? terminal;
    },

    async beginDelete(input) {
      return db.runTransaction(async (tx) => {
        const op = operationRef(input, "delete");
        const replay = readOperation((await tx.get(op)).data(), input.payloadHash);
        const owner = (await tx.get(owners.doc(input.documentId))).get("ownerUid");
        if (!owner) fail(404, "NOT_FOUND", "Document not found.");
        if (owner !== input.ownerUid) fail(403, "PERMISSION_DENIED", "You do not own this document.");
        const { doc, record } = await readDeleteDocument(tx, input);

        if (replay) {
          assertDeleteOperation(record, replay.result.operationId);
          await readDeletionVersions(tx, doc);
          return { result: replay.result, complete: replay.complete };
        }

        if (record.status === "DELETED") fail(410, "GONE", "Document has been deleted.");
        if (record.status === "DELETING" || record.version !== input.expectedVersion) {
          fail(409, "STALE_VERSION", "Document version has changed; reload before deleting.", { retryable: false });
        }

        const kinds = await referenceKinds(tx, doc);
        if (kinds.length) {
          fail(409, "REFERENCED", "Document is referenced and cannot be deleted.", { refKinds: kinds, retryable: false });
        }
        await readDeletionVersions(tx, doc);

        const result = { status: "DELETING", operationId: input.operationId };
        const updatedAt = new Date(input.nowMs);
        tx.update(doc, {
          status: "DELETING", deleteOperationId: input.operationId, version: record.version + 1, updatedAt,
        });
        tx.create(op, { payloadHash: input.payloadHash, result, complete: false, createdAt: updatedAt });
        return { result, complete: false };
      });
    },

    async listDeletionPaths(input) {
      return db.runTransaction(async (tx) => {
        const { doc, record } = await readDeleteDocument(tx, input);
        assertDeleteOperation(record, input.operationId);
        const versions = await readDeletionVersions(tx, doc);
        return versions.filter((version) => version.get("status") !== "DELETED")
          .map((version) => version.get("objectPath"));
      });
    },

    async commitDelete(input) {
      const op = operationRef(input, "delete");
      const deletedAt = new Date(input.nowMs);
      const versions = await db.runTransaction(async (tx) => {
        const { doc, record } = await readDeleteDocument(tx, input);
        assertDeleteOperation(record, input.operationId);
        return readDeletionVersions(tx, doc);
      });

      for (let offset = 0; offset < versions.length; offset += 200) {
        const refs = versions.slice(offset, offset + 200).map((version) => version.ref);
        await db.runTransaction(async (tx) => {
          const { record } = await readDeleteDocument(tx, input);
          assertDeleteOperation(record, input.operationId);
          if (record.status === "DELETED") return;

          const current = await tx.getAll(...refs);
          assertDeletionVersions(current);
          const markers = new Map();
          for (const version of current) {
            const data = version.data();
            if (data.status !== "DELETED") {
              tx.update(version.ref, { status: "DELETED", updatedAt: deletedAt, deletedAt });
            }
            const matches = await hashMatches(input.ownerUid, data.courseId, data.sha256);
            const marker = matches.doc(input.documentId);
            markers.set(marker.path, marker);
          }
          for (const marker of markers.values()) tx.delete(marker);
        });
      }

      await db.runTransaction(async (tx) => {
        const { doc, record } = await readDeleteDocument(tx, input);
        assertDeleteOperation(record, input.operationId);
        if (record.status === "DELETED") return;
        tx.update(doc, { status: "DELETED", currentVersionId: null, deletedAt, updatedAt: deletedAt });
        tx.update(op, { complete: true });
      });
    },

    async acquireCleanupLease(leaseId, nowMs, ttlMs) {
      return db.runTransaction(async (tx) => {
        const lease = (await tx.get(cleanupLease)).data();
        if (lease?.expiresAt.toMillis() > nowMs) return false;
        tx.set(cleanupLease, { leaseId, expiresAt: new Date(nowMs + ttlMs) });
        return true;
      });
    },

    async releaseCleanupLease(leaseId) {
      await db.runTransaction(async (tx) => {
        if ((await tx.get(cleanupLease)).get("leaseId") === leaseId) tx.delete(cleanupLease);
      });
    },

    async listExpiredOrphanCandidates(nowMs, maxItems) {
      const result = await intents.where("cleanupAt", "<=", new Date(nowMs)).orderBy("cleanupAt").limit(maxItems).get();
      return result.docs.map((item) => ({ intentId: item.id }));
    },

    async claimOrphan({ intentId, leaseId, nowMs, dryRun }) {
      return db.runTransaction(async (tx) => {
        await assertLease(tx, leaseId, nowMs);
        const intent = intents.doc(intentId);
        const pointer = (await tx.get(intent)).data();
        if (!pointer?.cleanupAt || pointer.cleanupAt.toMillis() > nowMs) return null;
        const doc = docRef(pointer.ownerUid, pointer.documentId);
        const docData = (await tx.get(doc)).data();
        const version = doc.collection("versions").doc(pointer.versionId);
        const record = (await tx.get(version)).data();
        if (docData?.provider !== PROVIDER || record?.provider !== PROVIDER || record.intentId !== intentId) {
          return null;
        }
        if (docData.status === "DELETING") {
          if (!dryRun) tx.update(intent, { cleanupAt: new Date(nowMs + ORPHAN_RECHECK_MS) });
          return null;
        }
        if (record.status === "READY" && docData.status !== "DELETED") {
          if (!dryRun) tx.set(intent, intentIdentity(record));
          return null;
        }
        const refs = await referenceKinds(tx, doc);
        if (refs.length) {
          if (!dryRun) tx.update(intent, { cleanupAt: new Date(nowMs + ORPHAN_RECHECK_MS) });
          return { referenced: true };
        }
        if (!dryRun) {
          tx.update(version, {
            status: record.status === "DELETED" ? "DELETED" : "DELETING",
            orphanLeaseId: leaseId,
            updatedAt: new Date(nowMs),
          });
        }
        return { objectPath: record.objectPath };
      });
    },

    async commitOrphan({ intentId, leaseId, nowMs }) {
      await db.runTransaction(async (tx) => {
        await assertLease(tx, leaseId, nowMs);
        const intent = intents.doc(intentId);
        const pointer = (await tx.get(intent)).data();
        if (!pointer) fail(409, "LEASE_HELD", "Orphan claim is no longer current.");
        const doc = docRef(pointer.ownerUid, pointer.documentId);
        const docData = (await tx.get(doc)).data();
        const version = doc.collection("versions").doc(pointer.versionId);
        const record = (await tx.get(version)).data();
        if (docData?.provider !== PROVIDER || record?.provider !== PROVIDER || record.intentId !== intentId ||
            record.orphanLeaseId !== leaseId) {
          fail(409, "LEASE_HELD", "Orphan claim is no longer current.");
        }
        const deletedAt = new Date(nowMs);
        tx.update(version, { status: "DELETED", deletedAt, updatedAt: deletedAt });
        tx.set(intent, intentIdentity(record));
        if (docData?.status === "PENDING" && docData.latestVersionNumber === record.versionNumber) {
          tx.update(doc, { status: "FAILED", updatedAt: deletedAt });
        }
      });
    },
  };
}
