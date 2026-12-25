import test from "node:test";
import assert from "node:assert/strict";
import {
  BUCKET_NAME,
  MAX_FILE_SIZE_BYTES,
  buildCanonicalObjectPath,
  createFilesApiHandler,
} from "../functions/files-api/core.mjs";
import { verifyFirebaseIdToken } from "../functions/files-api/jwt.mjs";

const PROJECT_ID = "demo-uniflow";
const CRON_SECRET = "local-poc1-cron-secret-value";
const encoder = new TextEncoder();

function base64UrlEncode(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function createRsaTestSigner(kid = "test-kid-1") {
  const keyPair = await crypto.subtle.generateKey(
    {
      name: "RSASSA-PKCS1-v1_5",
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: "SHA-256",
    },
    true,
    ["sign", "verify"],
  );
  const publicJwk = await crypto.subtle.exportKey("jwk", keyPair.publicKey);
  const jwks = [{ ...publicJwk, kid, alg: "RS256", use: "sig" }];

  async function signJwt(claims, overrides = {}) {
    const header = { alg: "RS256", typ: "JWT", kid, ...overrides.header };
    const headerB64 = base64UrlEncode(encoder.encode(JSON.stringify(header)));
    const payloadB64 = base64UrlEncode(encoder.encode(JSON.stringify(claims)));
    const signingInput = encoder.encode(`${headerB64}.${payloadB64}`);
    const sig = new Uint8Array(
      await crypto.subtle.sign("RSASSA-PKCS1-v1_5", keyPair.privateKey, signingInput),
    );
    const sigB64 = overrides.tamperSignature
      ? base64UrlEncode(sig.map((b, i) => (i === 0 ? b ^ 0xff : b)))
      : base64UrlEncode(sig);
    return `${headerB64}.${payloadB64}.${sigB64}`;
  }

  return { jwks, signJwt };
}

function createInMemoryHarness(signer, initialClockMs = Date.parse("2026-12-25T12:00:00Z")) {
  let clockMs = initialClockMs;
  const idempotency = new Map();
  const docs = new Map();
  const versions = new Map(); // `${docId}/${versionId}` -> record
  const intents = new Map(); // `${intentId}/${versionId}` -> `${docId}/${versionId}`
  const grants = new Map(); // `${targetUid}/${docId}/${versionId}` -> grant
  const refKinds = new Map(); // docId -> string[]
  const objects = new Map(); // objectPath -> { sizeBytes, sha256 }
  let activeLease = null;

  const metadataStore = {
    async getIdempotency(uid, op, key) {
      return idempotency.get(`${uid}:${op}:${key}`) ?? null;
    },
    async saveIdempotency(uid, op, key, value) {
      idempotency.set(`${uid}:${op}:${key}`, structuredClone(value));
    },
    async getDocument(docId) {
      const d = docs.get(docId);
      return d ? structuredClone(d) : null;
    },
    async getVersion(docId, versionId) {
      const v = versions.get(`${docId}/${versionId}`);
      return v ? structuredClone(v) : null;
    },
    async getVersionByIntent(intentId, versionId) {
      const key = intents.get(`${intentId}/${versionId}`);
      if (!key) return null;
      const v = versions.get(key);
      return v ? structuredClone(v) : null;
    },
    async upsertPendingUpload(p) {
      const existing = docs.get(p.documentId);
      docs.set(p.documentId, {
        documentId: p.documentId,
        ownerUid: p.ownerUid,
        courseId: p.courseId,
        fileName: p.fileName,
        mimeType: p.mimeType,
        sizeBytes: p.sizeBytes,
        status: existing?.status === "READY" ? "READY" : "PENDING",
        currentVersionId: existing?.currentVersionId ?? null,
        latestVersionNumber: p.versionNumber,
        version: p.docVersion,
        deletedAt: null,
        updatedAtMs: p.createdAtMs,
      });
      const rec = {
        documentId: p.documentId,
        ownerUid: p.ownerUid,
        courseId: p.courseId,
        fileName: p.fileName,
        mimeType: p.mimeType,
        sizeBytes: p.sizeBytes,
        sha256: p.sha256,
        versionId: p.versionId,
        versionNumber: p.versionNumber,
        intentId: p.intentId,
        objectPath: p.objectPath,
        uploadIntentKey: p.uploadIntentKey,
        finalizeKey: null,
        status: "INTENT_CREATED",
        duplicateWarning: false,
        createdAtMs: p.createdAtMs,
        expiresAtMs: p.expiresAtMs,
      };
      versions.set(`${p.documentId}/${p.versionId}`, rec);
      intents.set(`${p.intentId}/${p.versionId}`, `${p.documentId}/${p.versionId}`);
    },
    async hasDuplicateReadySha(uid, courseId, sha256, excludeDocId) {
      for (const v of versions.values()) {
        if (
          v.ownerUid === uid &&
          v.courseId === courseId &&
          v.sha256 === sha256 &&
          v.status === "READY" &&
          v.documentId !== excludeDocId
        ) {
          return true;
        }
      }
      return false;
    },
    async markVersionReady({ documentId, versionId, finalizeKey, sizeBytes, duplicateWarning, updatedAtMs }) {
      const v = versions.get(`${documentId}/${versionId}`);
      v.status = "READY";
      v.finalizeKey = finalizeKey;
      v.sizeBytes = sizeBytes;
      v.duplicateWarning = duplicateWarning;
      const d = docs.get(documentId);
      d.status = "READY";
      d.currentVersionId = versionId;
      d.sizeBytes = sizeBytes;
      d.updatedAtMs = updatedAtMs;
    },
    async getPackGrant(targetUid, documentId, versionId) {
      return grants.get(`${targetUid}/${documentId}/${versionId}`) ?? null;
    },
    async getReferenceKinds(docId) {
      return refKinds.get(docId) ?? [];
    },
    async markDocumentDeleting(docId, nowMs) {
      const d = docs.get(docId);
      d.status = "DELETING";
      d.updatedAtMs = nowMs;
      const paths = [];
      for (const v of versions.values()) {
        if (v.documentId === docId && v.status !== "DELETED") {
          v.status = "DELETING";
          paths.push(v.objectPath);
        }
      }
      return paths;
    },
    async markDocumentDeleted(docId, nowMs) {
      const d = docs.get(docId);
      d.status = "DELETED";
      d.deletedAt = nowMs;
      d.updatedAtMs = nowMs;
      for (const v of versions.values()) {
        if (v.documentId === docId) v.status = "DELETED";
      }
    },
    async acquireCleanupLease(leaseId, nowMs, ttlMs) {
      if (activeLease && activeLease.expiresAtMs > nowMs) return false;
      activeLease = { leaseId, expiresAtMs: nowMs + ttlMs };
      return true;
    },
    async releaseCleanupLease(leaseId) {
      if (activeLease?.leaseId === leaseId) activeLease = null;
    },
    async listExpiredOrphanCandidates(nowMs, maxItems) {
      const out = [];
      for (const v of versions.values()) {
        if (
          ["INTENT_CREATED", "PENDING", "ORPHAN_CANDIDATE"].includes(v.status) &&
          v.expiresAtMs <= nowMs
        ) {
          out.push({ documentId: v.documentId, versionId: v.versionId });
          if (out.length >= maxItems) break;
        }
      }
      return out;
    },
    async markVersionDeleted(docId, versionId) {
      const v = versions.get(`${docId}/${versionId}`);
      if (v) v.status = "DELETED";
    },
  };

  let signedCounter = 0;
  const storageAdapter = {
    async createSignedUploadUrl(bucket, objectPath, ttlSec) {
      assert.equal(bucket, BUCKET_NAME);
      return {
        signedUploadUrl: `https://storage.local/upload/${bucket}/${objectPath}?sig=${++signedCounter}&ttl=${ttlSec}`,
      };
    },
    async createSignedDownloadUrl(bucket, objectPath, ttlSec) {
      assert.equal(bucket, BUCKET_NAME);
      return {
        signedUrl: `https://storage.local/download/${bucket}/${objectPath}?sig=${++signedCounter}&ttl=${ttlSec}`,
      };
    },
    async statObject(_bucket, objectPath) {
      return objects.get(objectPath) ?? null;
    },
    async deleteObjects(_bucket, objectPaths) {
      for (const p of objectPaths) objects.delete(p);
    },
  };

  const handler = createFilesApiHandler({
    authVerifier: (token) =>
      verifyFirebaseIdToken(token, {
        projectId: PROJECT_ID,
        jwksFetcher: async () => signer.jwks,
        now: () => Math.floor(clockMs / 1000),
      }),
    metadataStore,
    storageAdapter,
    cronSecret: CRON_SECRET,
    now: () => clockMs,
  });

  async function tokenFor(uid, overrides = {}) {
    const nowSec = Math.floor(clockMs / 1000);
    return signer.signJwt(
      {
        iss: `https://securetoken.google.com/${PROJECT_ID}`,
        aud: PROJECT_ID,
        sub: uid,
        email: `${uid}@example.test`,
        iat: nowSec - 10,
        auth_time: nowSec - 10,
        exp: nowSec + 3600,
        ...overrides.claims,
      },
      overrides,
    );
  }

  async function call(method, path, { token, headers = {}, body } = {}) {
    const reqHeaders = new Headers(headers);
    if (token) reqHeaders.set("Authorization", `Bearer ${token}`);
    if (body !== undefined) reqHeaders.set("Content-Type", "application/json");
    const res = await handler(
      new Request(`https://edge.local${path}`, {
        method,
        headers: reqHeaders,
        body: body !== undefined ? JSON.stringify(body) : undefined,
      }),
    );
    return { status: res.status, json: await res.json() };
  }

  return {
    advanceMs: (ms) => { clockMs += ms; },
    putObject: (path, sizeBytes, sha256) => objects.set(path, { sizeBytes, sha256 }),
    hasObject: (path) => objects.has(path),
    setGrant: (uid, docId, verId, grant) => grants.set(`${uid}/${docId}/${verId}`, grant),
    setRefs: (docId, kinds) => refKinds.set(docId, kinds),
    getDocRaw: (docId) => docs.get(docId),
    getVersionRaw: (docId, verId) => versions.get(`${docId}/${verId}`),
    holdLease: (ttlMs) => { activeLease = { leaseId: "other-worker", expiresAtMs: clockMs + ttlMs }; },
    tokenFor,
    call,
  };
}

const VALID_SHA = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
const OTHER_SHA = "1111111111111111111111111111111111111111111111111111111111111111";

test("PoC 1 JWT Gate: validates real RS256 Firebase ID tokens and rejects invalid/expired/wrong iss/aud", async () => {
  const signer = await createRsaTestSigner();
  const h = createInMemoryHarness(signer);
  const baseBody = {
    requestId: "req-jwt-1",
    scope: "LEARNING_DOC",
    courseId: "csc13009",
    fileName: "slide.pdf",
    mimeType: "application/pdf",
    sizeBytes: 1024,
    sha256: VALID_SHA,
  };

  assert.equal((await h.call("POST", "/v1/files/upload-intent", { body: baseBody })).status, 401);

  const tampered = await h.tokenFor("uidA", { tamperSignature: true });
  assert.equal((await h.call("POST", "/v1/files/upload-intent", { token: tampered, body: baseBody })).status, 401);

  const expired = await h.tokenFor("uidA", { claims: { exp: Math.floor(Date.parse("2026-12-25T11:59:00Z") / 1000) } });
  assert.equal((await h.call("POST", "/v1/files/upload-intent", { token: expired, body: baseBody })).status, 401);

  const wrongIss = await h.tokenFor("uidA", { claims: { iss: "https://securetoken.google.com/other-project" } });
  assert.equal((await h.call("POST", "/v1/files/upload-intent", { token: wrongIss, body: baseBody })).status, 401);

  const wrongAud = await h.tokenFor("uidA", { claims: { aud: "other-project" } });
  assert.equal((await h.call("POST", "/v1/files/upload-intent", { token: wrongAud, body: baseBody })).status, 401);

  const valid = await h.tokenFor("uidA");
  const okRes = await h.call("POST", "/v1/files/upload-intent", { token: valid, body: baseBody });
  assert.equal(okRes.status, 201);
});

test("PoC 1 Happy Path & Isolation: Account A upload->finalize->download; Account B gets 403", async () => {
  const signer = await createRsaTestSigner();
  const h = createInMemoryHarness(signer);
  const tokA = await h.tokenFor("uidA");
  const tokB = await h.tokenFor("uidB");

  const intentRes = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    headers: { "Idempotency-Key": "op-a-001" },
    body: {
      requestId: "op-a-001",
      scope: "LEARNING_DOC",
      courseId: "csc13009",
      fileName: "chuong 3 compose.pdf",
      mimeType: "application/pdf",
      sizeBytes: 2418200,
      sha256: VALID_SHA,
    },
  });
  assert.equal(intentRes.status, 201);
  assert.match(intentRes.json.objectPath, /^users\/uidA\/docs\/doc_[a-f0-9]{12}\/v1\/e3b0c442_chuong_3_compose\.pdf$/);
  assert.equal(h.getDocRaw(intentRes.json.documentId).signedUploadUrl, undefined);

  // Account B cannot finalize A's intent
  const bFinalize = await h.call("POST", "/v1/files/finalize", {
    token: tokB,
    body: { requestId: "op-b-fin", intentId: intentRes.json.intentId, versionId: intentRes.json.versionId },
  });
  assert.equal(bFinalize.status, 403);

  // Account A uploads bytes and finalizes
  h.putObject(intentRes.json.objectPath, 2418200, VALID_SHA);
  const finRes = await h.call("POST", "/v1/files/finalize", {
    token: tokA,
    body: { requestId: "op-a-fin", intentId: intentRes.json.intentId, versionId: intentRes.json.versionId },
  });
  assert.equal(finRes.status, 200);
  assert.equal(finRes.json.status, "READY");
  assert.equal(finRes.json.duplicateWarning, false);

  // Account A can get signed download URL (not persisted in metadata)
  const dlA = await h.call("POST", "/v1/files/download-url", {
    token: tokA,
    body: { documentId: intentRes.json.documentId, versionId: intentRes.json.versionId, purpose: "READ" },
  });
  assert.equal(dlA.status, 200);
  assert.equal(dlA.json.contentType, "application/pdf");
  assert.match(dlA.json.signedUrl, /download\/uniflow-private\//);
  assert.equal(h.getVersionRaw(intentRes.json.documentId, intentRes.json.versionId).signedUrl, undefined);

  // Account B cannot download or delete A's document
  const dlB = await h.call("POST", "/v1/files/download-url", {
    token: tokB,
    body: { documentId: intentRes.json.documentId, versionId: intentRes.json.versionId, purpose: "READ" },
  });
  assert.equal(dlB.status, 403);

  const delB = await h.call("DELETE", `/v1/files/${intentRes.json.documentId}`, {
    token: tokB,
    body: { requestId: "op-b-del", expectedVersion: 1 },
  });
  assert.equal(delB.status, 403);
});

test("PoC 1 Pack Grant & Revoke: active grant allows READ/PREVIEW, revoke returns 410 immediately", async () => {
  const signer = await createRsaTestSigner();
  const h = createInMemoryHarness(signer);
  const tokA = await h.tokenFor("uidA");
  const tokB = await h.tokenFor("uidB");

  const intentRes = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    body: {
      requestId: "op-pack-1",
      scope: "LEARNING_DOC",
      courseId: "csc13009",
      fileName: "notes.csv",
      mimeType: "text/csv",
      sizeBytes: 512,
      sha256: VALID_SHA,
    },
  });
  h.putObject(intentRes.json.objectPath, 512, VALID_SHA);
  await h.call("POST", "/v1/files/finalize", {
    token: tokA,
    body: { requestId: "op-pack-fin", intentId: intentRes.json.intentId, versionId: intentRes.json.versionId },
  });

  // Grant READ only to B
  h.setGrant("uidB", intentRes.json.documentId, intentRes.json.versionId, {
    status: "ACTIVE",
    rights: ["READ"],
    expiresAtMs: Date.parse("2026-12-26T12:00:00Z"),
  });

  assert.equal(
    (await h.call("POST", "/v1/files/download-url", {
      token: tokB,
      body: { documentId: intentRes.json.documentId, versionId: intentRes.json.versionId, purpose: "PREVIEW" },
    })).status,
    200,
  );
  assert.equal(
    (await h.call("POST", "/v1/files/download-url", {
      token: tokB,
      body: { documentId: intentRes.json.documentId, versionId: intentRes.json.versionId, purpose: "DOWNLOAD" },
    })).status,
    403,
  );

  // Revoke grant -> immediately returns 410 GONE
  h.setGrant("uidB", intentRes.json.documentId, intentRes.json.versionId, {
    status: "REVOKED",
    rights: ["READ"],
  });
  assert.equal(
    (await h.call("POST", "/v1/files/download-url", {
      token: tokB,
      body: { documentId: intentRes.json.documentId, versionId: intentRes.json.versionId, purpose: "READ" },
    })).status,
    410,
  );
});

test("PoC 1 Idempotency, Validation, Expiry, Mismatch, and Duplicate SHA Warning", async () => {
  const signer = await createRsaTestSigner();
  const h = createInMemoryHarness(signer);
  const tokA = await h.tokenFor("uidA");

  // Reject client-supplied objectPath
  assert.equal(
    (await h.call("POST", "/v1/files/upload-intent", {
      token: tokA,
      body: {
        requestId: "op-bad-path",
        objectPath: "users/uidB/docs/hijack/v1/x.pdf",
        fileName: "a.pdf",
        mimeType: "application/pdf",
        sizeBytes: 100,
        sha256: VALID_SHA,
      },
    })).status,
    400,
  );

  // Oversize (exact 20 MiB = MAX + 1) -> 413; unsupported MIME -> 415; traversal -> 400
  assert.equal(
    (await h.call("POST", "/v1/files/upload-intent", {
      token: tokA,
      body: { requestId: "op-big", fileName: "a.pdf", mimeType: "application/pdf", sizeBytes: MAX_FILE_SIZE_BYTES + 1, sha256: VALID_SHA },
    })).status,
    413,
  );
  assert.equal(
    (await h.call("POST", "/v1/files/upload-intent", {
      token: tokA,
      body: { requestId: "op-exe", fileName: "a.exe", mimeType: "application/x-msdownload", sizeBytes: 100, sha256: VALID_SHA },
    })).status,
    415,
  );
  assert.equal(
    (await h.call("POST", "/v1/files/upload-intent", {
      token: tokA,
      body: { requestId: "op-trav", fileName: "../evil.pdf", mimeType: "application/pdf", sizeBytes: 100, sha256: VALID_SHA },
    })).status,
    400,
  );

  // Same Idempotency-Key + same payload returns same intentId/documentId
  const payload = {
    requestId: "op-idem-1",
    scope: "LEARNING_DOC",
    courseId: "csc13009",
    fileName: "ok.pdf",
    mimeType: "application/pdf",
    sizeBytes: 1000,
    sha256: VALID_SHA,
  };
  const r1 = await h.call("POST", "/v1/files/upload-intent", { token: tokA, body: payload });
  const r2 = await h.call("POST", "/v1/files/upload-intent", { token: tokA, body: payload });
  assert.equal(r1.status, 201);
  assert.equal(r2.status, 201);
  assert.equal(r1.json.intentId, r2.json.intentId);
  assert.equal(r1.json.documentId, r2.json.documentId);

  // Same key + different payload -> 409 CONFLICT
  const rConflict = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    body: { ...payload, sha256: OTHER_SHA },
  });
  assert.equal(rConflict.status, 409);

  // Finalize mismatch (size mismatch) -> 409
  h.putObject(r1.json.objectPath, 999, VALID_SHA);
  assert.equal(
    (await h.call("POST", "/v1/files/finalize", {
      token: tokA,
      body: { requestId: "op-fin-mis", intentId: r1.json.intentId, versionId: r1.json.versionId },
    })).status,
    409,
  );

  // Fix object and finalize doc1
  h.putObject(r1.json.objectPath, 1000, VALID_SHA);
  const fin1 = await h.call("POST", "/v1/files/finalize", {
    token: tokA,
    body: { requestId: "op-fin-ok", intentId: r1.json.intentId, versionId: r1.json.versionId },
  });
  assert.equal(fin1.status, 200);
  assert.equal(fin1.json.duplicateWarning, false);

  // Second upload with same sha256 in same course sets duplicateWarning = true
  const rDup = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    body: { ...payload, requestId: "op-dup-2", fileName: "copy.pdf" },
  });
  h.putObject(rDup.json.objectPath, 1000, VALID_SHA);
  const finDup = await h.call("POST", "/v1/files/finalize", {
    token: tokA,
    body: { requestId: "op-fin-dup", intentId: rDup.json.intentId, versionId: rDup.json.versionId },
  });
  assert.equal(finDup.status, 200);
  assert.equal(finDup.json.duplicateWarning, true);

  // Expired intent -> 410 GONE
  const rExp = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    body: { ...payload, requestId: "op-exp-1", fileName: "late.pdf" },
  });
  h.advanceMs(16 * 60 * 1000);
  h.putObject(rExp.json.objectPath, 1000, VALID_SHA);
  assert.equal(
    (await h.call("POST", "/v1/files/finalize", {
      token: tokA,
      body: { requestId: "op-fin-late", intentId: rExp.json.intentId, versionId: rExp.json.versionId },
    })).status,
    410,
  );
});

test("PoC 1 Delete Guards & Cron Orphan Cleanup with Lease", async () => {
  const signer = await createRsaTestSigner();
  const h = createInMemoryHarness(signer);
  const tokA = await h.tokenFor("uidA");

  // Create & finalize a doc
  const rReady = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    body: { requestId: "op-d1", courseId: "csc13009", fileName: "keep.pdf", mimeType: "application/pdf", sizeBytes: 500, sha256: VALID_SHA },
  });
  h.putObject(rReady.json.objectPath, 500, VALID_SHA);
  await h.call("POST", "/v1/files/finalize", {
    token: tokA,
    body: { requestId: "op-d1-fin", intentId: rReady.json.intentId, versionId: rReady.json.versionId },
  });

  // Stale expectedVersion -> 409 STALE_VERSION
  const stale = await h.call("DELETE", `/v1/files/${rReady.json.documentId}`, {
    token: tokA,
    body: { requestId: "op-del-stale", expectedVersion: 99 },
  });
  assert.equal(stale.status, 409);
  assert.equal(stale.json.error.code, "STALE_VERSION");

  // Referenced doc -> 409 REFERENCED and bytes remain
  h.setRefs(rReady.json.documentId, ["STUDY_PACK"]);
  const blocked = await h.call("DELETE", `/v1/files/${rReady.json.documentId}`, {
    token: tokA,
    body: { requestId: "op-del-ref", expectedVersion: 1 },
  });
  assert.equal(blocked.status, 409);
  assert.equal(blocked.json.error.code, "REFERENCED");
  assert.deepEqual(blocked.json.error.refKinds, ["STUDY_PACK"]);
  assert.equal(h.hasObject(rReady.json.objectPath), true);

  // Remove ref -> delete succeeds (202), bytes removed, download-url returns 410
  h.setRefs(rReady.json.documentId, []);
  const deleted = await h.call("DELETE", `/v1/files/${rReady.json.documentId}`, {
    token: tokA,
    body: { requestId: "op-del-ok", expectedVersion: 1 },
  });
  assert.equal(deleted.status, 202);
  assert.equal(h.hasObject(rReady.json.objectPath), false);
  assert.equal(
    (await h.call("POST", "/v1/files/download-url", {
      token: tokA,
      body: { documentId: rReady.json.documentId, versionId: rReady.json.versionId, purpose: "READ" },
    })).status,
    410,
  );

  // Create an expired orphan upload (never finalized)
  const rOrphan = await h.call("POST", "/v1/files/upload-intent", {
    token: tokA,
    body: { requestId: "op-orph", courseId: "csc13009", fileName: "orphan.pdf", mimeType: "application/pdf", sizeBytes: 300, sha256: OTHER_SHA },
  });
  h.putObject(rOrphan.json.objectPath, 300, OTHER_SHA);
  h.advanceMs(20 * 60 * 1000);

  // Regular user Bearer token rejected (403); wrong secret rejected (401)
  assert.equal((await h.call("POST", "/v1/maintenance/cleanup-orphans", { token: tokA, body: {} })).status, 403);
  assert.equal((await h.call("POST", "/v1/maintenance/cleanup-orphans", { headers: { "X-Cron-Secret": "wrong" }, body: {} })).status, 401);

  // Active lease held -> 409 LEASE_HELD
  h.holdLease(60_000);
  assert.equal(
    (await h.call("POST", "/v1/maintenance/cleanup-orphans", { headers: { "X-Cron-Secret": CRON_SECRET }, body: {} })).status,
    409,
  );

  // After lease expires: dryRun does not delete; real run deletes orphan
  h.advanceMs(65_000);
  const dry = await h.call("POST", "/v1/maintenance/cleanup-orphans", {
    headers: { "X-Cron-Secret": CRON_SECRET },
    body: { dryRun: true, maxItems: 50 },
  });
  assert.equal(dry.status, 200);
  assert.equal(dry.json.deleted, 1);
  assert.equal(h.hasObject(rOrphan.json.objectPath), true);

  const real = await h.call("POST", "/v1/maintenance/cleanup-orphans", {
    headers: { "X-Cron-Secret": CRON_SECRET },
    body: { dryRun: false, maxItems: 50 },
  });
  assert.equal(real.status, 200);
  assert.equal(real.json.deleted, 1);
  assert.equal(h.hasObject(rOrphan.json.objectPath), false);
});

test("buildCanonicalObjectPath generates server-only SCHEMA_V2 paths", () => {
  assert.equal(
    buildCanonicalObjectPath({
      scope: "LEARNING_DOC",
      uid: "uid_a",
      docId: "doc_1",
      versionNumber: 2,
      sha256: VALID_SHA,
      safeName: "bai_tap.pdf",
    }),
    "users/uid_a/docs/doc_1/v2/e3b0c442_bai_tap.pdf",
  );
  assert.throws(() =>
    buildCanonicalObjectPath({
      scope: "LEARNING_DOC",
      uid: "../evil",
      docId: "doc_1",
      versionNumber: 1,
      sha256: VALID_SHA,
      safeName: "a.pdf",
    }),
  );
});
