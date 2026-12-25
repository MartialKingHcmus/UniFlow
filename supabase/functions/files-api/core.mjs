/**
 * UniFlow V2 PoC 1 — TV2 File Storage Edge API Core (`uniflow-private`).
 * Pure Web-standard ESM runnable in both Supabase Edge (Deno) and Node 22/24.
 *
 * Implements the 5 V2 endpoints from docs/UNIFLOW_ENGINEERING_V2.html:
 *   1. POST   /v1/files/upload-intent
 *   2. POST   /v1/files/finalize
 *   3. POST   /v1/files/download-url
 *   4. DELETE /v1/files/{fileId}
 *   5. POST   /v1/maintenance/cleanup-orphans
 *
 * Security invariants:
 * - Never accept client-supplied object paths.
 * - Never persist or log signed upload/download URLs in Firestore metadata.
 * - Enforce Firebase JWT (via authVerifier), live ownership/pack grant state,
 *   idempotency ledger (payloadHash collision -> 409), reference check before
 *   delete (409 REFERENCED), and lease-guarded orphan cleanup.
 */

export const BUCKET_NAME = "uniflow-private";
export const MAX_FILE_SIZE_BYTES = 20 * 1024 * 1024 - 1; // Strictly < 20 MiB (20971519)
export const MAX_FILE_NAME_LENGTH = 120;
export const DEFAULT_SIGNED_URL_TTL_SECONDS = 600; // 10 minutes (spec: 5-15 min)
export const DEFAULT_INTENT_TTL_SECONDS = 900; // 15 minutes
export const DEFAULT_CLEANUP_LEASE_SECONDS = 120;
export const DEFAULT_MAX_CLEANUP_ITEMS = 50;
export const HARD_MAX_CLEANUP_ITEMS = 200;

export const ALLOWED_LEARNING_MIMES = new Set([
  "application/pdf",
  "image/jpeg",
  "image/png",
  "text/plain",
  "text/csv",
  "text/comma-separated-values",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  "application/vnd.openxmlformats-officedocument.presentationml.presentation",
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
]);

const ALLOWED_PURPOSES = new Set(["READ", "DOWNLOAD", "PREVIEW"]);
const SHA256_REGEX = /^[a-f0-9]{64}$/;
const SAFE_ID_REGEX = /^[A-Za-z0-9_-]{1,128}$/;
const FORBIDDEN_FILE_NAME_CHARS = /[\/\\:*?"<>|\u0000-\u001f\u007f]/;

const textEncoder = new TextEncoder();

function jsonResponse(status, body) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
    },
  });
}

function errorResponse(status, code, message, requestId = null, extra = {}) {
  return jsonResponse(status, {
    error: { code, message, ...extra },
    ...(requestId ? { requestId } : {}),
  });
}

/**
 * Constant-time string comparison using UTF-8 bytes.
 * @param {string} a
 * @param {string} b
 */
export function constantTimeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  const ab = textEncoder.encode(a);
  const bb = textEncoder.encode(b);
  const maxLen = Math.max(ab.length, bb.length);
  let diff = ab.length ^ bb.length;
  for (let i = 0; i < maxLen; i++) {
    diff |= (ab[i] ?? 0) ^ (bb[i] ?? 0);
  }
  return diff === 0;
}

/**
 * Validates and normalizes a filename matching Android DocumentLimits & ValidateFileName.
 * @param {string} rawName
 * @returns {{ ok: true, safeName: string } | { ok: false, status: number, code: string, message: string }}
 */
export function sanitizeFileName(rawName) {
  if (typeof rawName !== "string") {
    return { ok: false, status: 400, code: "INVALID_ARGUMENT", message: "Missing fileName." };
  }
  const trimmed = rawName.trim();
  if (!trimmed || trimmed === "." || trimmed === "..") {
    return { ok: false, status: 400, code: "INVALID_ARGUMENT", message: "Invalid fileName." };
  }
  if (trimmed.length > MAX_FILE_NAME_LENGTH) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_ARGUMENT",
      message: `fileName must be <= ${MAX_FILE_NAME_LENGTH} characters.`,
    };
  }
  if (FORBIDDEN_FILE_NAME_CHARS.test(trimmed)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_ARGUMENT",
      message: "fileName contains forbidden path or control characters.",
    };
  }
  // Keep readable UTF-8 filename safe for object storage keys (replace whitespace runs with "_")
  const safeName = trimmed.replace(/\s+/g, "_");
  return { ok: true, safeName };
}

/**
 * Validates upload metadata against TV2 V2 rules (`06`).
 */
export function validateUploadMetadata({ fileName, mimeType, sizeBytes, sha256 }) {
  const nameResult = sanitizeFileName(fileName);
  if (!nameResult.ok) return nameResult;

  if (typeof mimeType !== "string") {
    return { ok: false, status: 415, code: "UNSUPPORTED_MEDIA_TYPE", message: "Missing mimeType." };
  }
  const normalizedMime = mimeType.trim().toLowerCase();
  if (!ALLOWED_LEARNING_MIMES.has(normalizedMime)) {
    return {
      ok: false,
      status: 415,
      code: "UNSUPPORTED_MEDIA_TYPE",
      message: `Unsupported MIME type: ${normalizedMime}.`,
    };
  }

  if (typeof sizeBytes !== "number" || !Number.isInteger(sizeBytes) || sizeBytes <= 0) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_ARGUMENT",
      message: "sizeBytes must be a positive integer.",
    };
  }
  if (sizeBytes > MAX_FILE_SIZE_BYTES) {
    return {
      ok: false,
      status: 413,
      code: "PAYLOAD_TOO_LARGE",
      message: "File size must be strictly less than 20 MiB.",
    };
  }

  if (typeof sha256 !== "string") {
    return { ok: false, status: 400, code: "INVALID_ARGUMENT", message: "Missing sha256 digest." };
  }
  const normalizedSha = sha256.trim().toLowerCase();
  if (!SHA256_REGEX.test(normalizedSha)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_ARGUMENT",
      message: "sha256 must be a 64-character lowercase hex string.",
    };
  }

  return {
    ok: true,
    safeName: nameResult.safeName,
    fileName: fileName.trim(),
    mimeType: normalizedMime,
    sizeBytes,
    sha256: normalizedSha,
  };
}

/**
 * Generates canonical object path in `uniflow-private` per SCHEMA_V2.md.
 * Never accepts arbitrary client paths.
 */
export function buildCanonicalObjectPath(params) {
  const { scope, uid, docId, versionNumber, sha256, safeName, packId, snapshotId, itemId, projectId, taskId, fileId } = params;
  const assertSafeId = (val, label) => {
    if (typeof val !== "string" || !SAFE_ID_REGEX.test(val)) {
      throw new Error(`Invalid ${label} for canonical object path.`);
    }
    return val;
  };
  const checkedName = sanitizeFileName(safeName);
  if (!checkedName.ok) throw new Error(checkedName.message);

  if (scope === "LEARNING_DOC") {
    assertSafeId(uid, "uid");
    assertSafeId(docId, "docId");
    if (!Number.isInteger(versionNumber) || versionNumber < 1) {
      throw new Error("versionNumber must be an integer >= 1.");
    }
    if (typeof sha256 !== "string" || !SHA256_REGEX.test(sha256)) {
      throw new Error("Invalid sha256 for canonical object path.");
    }
    return `users/${uid}/docs/${docId}/v${versionNumber}/${sha256.slice(0, 8)}_${checkedName.safeName}`;
  }
  if (scope === "PACK_SNAPSHOT") {
    return `packs/${assertSafeId(packId, "packId")}/snapshots/${assertSafeId(snapshotId, "snapshotId")}/${assertSafeId(itemId, "itemId")}_${checkedName.safeName}`;
  }
  if (scope === "PROJECT_SUBMISSION") {
    if (!Number.isInteger(versionNumber) || versionNumber < 1) {
      throw new Error("versionNumber must be an integer >= 1.");
    }
    return `projects/${assertSafeId(projectId, "projectId")}/tasks/${assertSafeId(taskId, "taskId")}/submissions/v${versionNumber}/${assertSafeId(fileId, "fileId")}_${checkedName.safeName}`;
  }
  throw new Error(`Unsupported scope: ${scope}`);
}

function stableStringify(value) {
  if (value === null || typeof value !== "object") return JSON.stringify(value);
  if (Array.isArray(value)) return `[${value.map(stableStringify).join(",")}]`;
  const keys = Object.keys(value).sort();
  return `{${keys.map((k) => `${JSON.stringify(k)}:${stableStringify(value[k])}`).join(",")}}`;
}

/**
 * Computes deterministic SHA-256 hex digest of a JSON-serializable payload.
 * @param {unknown} payload
 */
export async function computePayloadHash(payload) {
  const bytes = textEncoder.encode(stableStringify(payload));
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function randomId(prefix) {
  const raw = crypto.randomUUID().replace(/-/g, "").slice(0, 12);
  return `${prefix}_${raw}`;
}

async function readJsonBody(req) {
  const raw = await req.text();
  if (!raw.trim()) return { ok: true, value: {} };
  try {
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return { ok: false, message: "JSON body must be an object." };
    }
    return { ok: true, value: parsed };
  } catch {
    return { ok: false, message: "Invalid JSON body." };
  }
}

function extractBearerToken(req) {
  const auth = req.headers.get("authorization") || req.headers.get("Authorization") || "";
  const match = auth.match(/^Bearer\s+(.+)$/i);
  return match ? match[1].trim() : null;
}

function resolveIdempotencyKey(req, body) {
  const headerKey = (req.headers.get("idempotency-key") || req.headers.get("Idempotency-Key") || "").trim();
  const bodyKey = typeof body.requestId === "string" ? body.requestId.trim() : "";
  if (headerKey && bodyKey && headerKey !== bodyKey) {
    return { ok: false, message: "Idempotency-Key header must match body.requestId." };
  }
  const key = headerKey || bodyKey;
  if (!key) {
    return { ok: false, message: "Missing Idempotency-Key header or requestId." };
  }
  if (!SAFE_ID_REGEX.test(key)) {
    return { ok: false, message: "Invalid Idempotency-Key format." };
  }
  return { ok: true, key };
}

/**
 * Builds the HTTP request handler for UniFlow PoC 1 `/v1/files/*` & cleanup endpoint.
 *
 * @param {{
 *   authVerifier: (token: string) => Promise<{ uid: string }>,
 *   metadataStore: any,
 *   storageAdapter: any,
 *   cronSecret: string,
 *   now?: () => number,
 *   signedUrlTtlSec?: number,
 *   intentTtlSec?: number,
 *   cleanupLeaseSec?: number,
 * }} deps
 */
export function createFilesApiHandler(deps) {
  const {
    authVerifier,
    metadataStore,
    storageAdapter,
    cronSecret,
    now = () => Date.now(),
    signedUrlTtlSec = DEFAULT_SIGNED_URL_TTL_SECONDS,
    intentTtlSec = DEFAULT_INTENT_TTL_SECONDS,
    cleanupLeaseSec = DEFAULT_CLEANUP_LEASE_SECONDS,
  } = deps;

  async function requireUser(req) {
    const token = extractBearerToken(req);
    if (!token) {
      return { ok: false, response: errorResponse(401, "UNAUTHENTICATED", "Missing Authorization Bearer token.") };
    }
    try {
      const user = await authVerifier(token);
      if (!user || !user.uid) {
        return { ok: false, response: errorResponse(401, "UNAUTHENTICATED", "Invalid user identity.") };
      }
      return { ok: true, uid: user.uid };
    } catch (err) {
      const code = err?.code === "UNAVAILABLE" ? "UNAVAILABLE" : "UNAUTHENTICATED";
      const status = code === "UNAVAILABLE" ? 503 : 401;
      return { ok: false, response: errorResponse(status, code, err?.message || "Invalid or expired token.") };
    }
  }

  async function handleUploadIntent(req) {
    const auth = await requireUser(req);
    if (!auth.ok) return auth.response;

    const bodyRes = await readJsonBody(req);
    if (!bodyRes.ok) return errorResponse(400, "INVALID_ARGUMENT", bodyRes.message);
    const body = bodyRes.value;

    const idemRes = resolveIdempotencyKey(req, body);
    if (!idemRes.ok) return errorResponse(400, "INVALID_ARGUMENT", idemRes.message);
    const requestId = idemRes.key;

    if (body.objectPath !== undefined) {
      return errorResponse(
        400,
        "INVALID_ARGUMENT",
        "Client must not supply objectPath; paths are server-generated.",
        requestId,
      );
    }

    const scope = body.scope || "LEARNING_DOC";
    if (scope !== "LEARNING_DOC") {
      return errorResponse(400, "INVALID_ARGUMENT", `Scope ${scope} is not enabled on this endpoint yet.`, requestId);
    }

    const meta = validateUploadMetadata({
      fileName: body.fileName,
      mimeType: body.mimeType,
      sizeBytes: body.sizeBytes,
      sha256: body.sha256,
    });
    if (!meta.ok) {
      return errorResponse(meta.status, meta.code, meta.message, requestId);
    }

    const courseId = typeof body.courseId === "string" && body.courseId.trim() ? body.courseId.trim() : null;
    if (courseId && !SAFE_ID_REGEX.test(courseId)) {
      return errorResponse(400, "INVALID_ARGUMENT", "Invalid courseId.", requestId);
    }

    const requestedDocId = typeof body.documentId === "string" && body.documentId.trim() ? body.documentId.trim() : null;
    if (requestedDocId && !SAFE_ID_REGEX.test(requestedDocId)) {
      return errorResponse(400, "INVALID_ARGUMENT", "Invalid documentId.", requestId);
    }

    const payloadHash = await computePayloadHash({
      scope,
      courseId,
      documentId: requestedDocId,
      fileName: meta.fileName,
      mimeType: meta.mimeType,
      sizeBytes: meta.sizeBytes,
      sha256: meta.sha256,
      expectedVersion: body.expectedVersion ?? null,
    });

    const existingIdem = await metadataStore.getIdempotency(auth.uid, "upload-intent", requestId);
    if (existingIdem) {
      if (existingIdem.payloadHash !== payloadHash) {
        return errorResponse(
          409,
          "CONFLICT",
          "Idempotency-Key was already used with a different payload.",
          requestId,
          { retryable: false },
        );
      }
      // Never persist signedUploadUrl; issue a fresh short-lived URL on idempotent replay.
      const freshUpload = await storageAdapter.createSignedUploadUrl(
        BUCKET_NAME,
        existingIdem.result.objectPath,
        signedUrlTtlSec,
      );
      return jsonResponse(201, {
        ...existingIdem.result,
        signedUploadUrl: freshUpload.signedUploadUrl,
      });
    }

    const nowMs = now();
    let docId = requestedDocId || randomId("doc");
    let versionNumber = 1;
    let docVersion = 1;

    if (requestedDocId) {
      const existingDoc = await metadataStore.getDocument(requestedDocId);
      if (existingDoc) {
        if (existingDoc.ownerUid !== auth.uid) {
          return errorResponse(403, "PERMISSION_DENIED", "You do not own this document.", requestId);
        }
        if (body.expectedVersion !== undefined && existingDoc.version !== body.expectedVersion) {
          return errorResponse(
            409,
            "STALE_VERSION",
            "Document version has changed; reload before uploading a new version.",
            requestId,
            { retryable: false },
          );
        }
        versionNumber = (existingDoc.latestVersionNumber || 0) + 1;
        docVersion = (existingDoc.version || 1) + 1;
      }
    }

    const versionId = `v${versionNumber}`;
    const intentId = randomId("int");
    const objectPath = buildCanonicalObjectPath({
      scope: "LEARNING_DOC",
      uid: auth.uid,
      docId,
      versionNumber,
      sha256: meta.sha256,
      safeName: meta.safeName,
    });
    const expiresAtMs = nowMs + intentTtlSec * 1000;
    const expiresAt = new Date(expiresAtMs).toISOString();

    // Persist metadata without signedUploadUrl.
    await metadataStore.upsertPendingUpload({
      documentId: docId,
      ownerUid: auth.uid,
      courseId,
      fileName: meta.fileName,
      mimeType: meta.mimeType,
      sizeBytes: meta.sizeBytes,
      sha256: meta.sha256,
      versionId,
      versionNumber,
      docVersion,
      intentId,
      objectPath,
      uploadIntentKey: requestId,
      createdAtMs: nowMs,
      expiresAtMs,
    });

    const uploadGrant = await storageAdapter.createSignedUploadUrl(
      BUCKET_NAME,
      objectPath,
      signedUrlTtlSec,
    );

    const stableResult = { intentId, documentId: docId, versionId, objectPath, expiresAt };
    await metadataStore.saveIdempotency(auth.uid, "upload-intent", requestId, {
      payloadHash,
      result: stableResult,
      createdAtMs: nowMs,
    });

    return jsonResponse(201, {
      ...stableResult,
      signedUploadUrl: uploadGrant.signedUploadUrl,
    });
  }

  async function handleFinalize(req) {
    const auth = await requireUser(req);
    if (!auth.ok) return auth.response;

    const bodyRes = await readJsonBody(req);
    if (!bodyRes.ok) return errorResponse(400, "INVALID_ARGUMENT", bodyRes.message);
    const body = bodyRes.value;

    const idemRes = resolveIdempotencyKey(req, body);
    if (!idemRes.ok) return errorResponse(400, "INVALID_ARGUMENT", idemRes.message);
    const requestId = idemRes.key;

    const intentId = typeof body.intentId === "string" ? body.intentId.trim() : "";
    const versionId = typeof body.versionId === "string" ? body.versionId.trim() : "";
    if (!SAFE_ID_REGEX.test(intentId) || !SAFE_ID_REGEX.test(versionId)) {
      return errorResponse(400, "INVALID_ARGUMENT", "Missing or invalid intentId/versionId.", requestId);
    }

    const payloadHash = await computePayloadHash({ intentId, versionId });
    const existingIdem = await metadataStore.getIdempotency(auth.uid, "finalize", requestId);
    if (existingIdem) {
      if (existingIdem.payloadHash !== payloadHash) {
        return errorResponse(409, "CONFLICT", "Idempotency-Key reused with different payload.", requestId);
      }
      return jsonResponse(200, existingIdem.result);
    }

    const record = await metadataStore.getVersionByIntent(intentId, versionId);
    if (!record) {
      return errorResponse(404, "NOT_FOUND", "Upload intent not found.", requestId);
    }
    if (record.ownerUid !== auth.uid) {
      return errorResponse(403, "PERMISSION_DENIED", "You do not own this upload intent.", requestId);
    }

    if (record.status === "READY") {
      const result = {
        status: "READY",
        documentId: record.documentId,
        versionId: record.versionId,
        sha256: record.sha256,
        sizeBytes: record.sizeBytes,
        duplicateWarning: Boolean(record.duplicateWarning),
      };
      return jsonResponse(200, result);
    }

    const nowMs = now();
    if (record.expiresAtMs && nowMs > record.expiresAtMs) {
      return errorResponse(410, "GONE", "Upload intent has expired; request a new upload-intent.", requestId);
    }

    const objStat = await storageAdapter.statObject(BUCKET_NAME, record.objectPath);
    if (!objStat) {
      return errorResponse(409, "OBJECT_MISSING", "Uploaded object was not found in storage.", requestId, {
        retryable: true,
      });
    }
    if (objStat.sizeBytes !== record.sizeBytes) {
      return errorResponse(
        409,
        "SIZE_MISMATCH",
        `Uploaded object size (${objStat.sizeBytes}) does not match declared sizeBytes (${record.sizeBytes}).`,
        requestId,
        { retryable: false },
      );
    }
    if (objStat.sha256 && objStat.sha256.toLowerCase() !== record.sha256) {
      return errorResponse(
        409,
        "HASH_MISMATCH",
        "Uploaded object sha256 does not match declared digest.",
        requestId,
        { retryable: false },
      );
    }

    const duplicateWarning = await metadataStore.hasDuplicateReadySha(
      auth.uid,
      record.courseId,
      record.sha256,
      record.documentId,
    );

    await metadataStore.markVersionReady({
      documentId: record.documentId,
      versionId: record.versionId,
      finalizeKey: requestId,
      sizeBytes: objStat.sizeBytes,
      duplicateWarning,
      updatedAtMs: nowMs,
    });

    const result = {
      status: "READY",
      documentId: record.documentId,
      versionId: record.versionId,
      sha256: record.sha256,
      sizeBytes: objStat.sizeBytes,
      duplicateWarning,
    };
    await metadataStore.saveIdempotency(auth.uid, "finalize", requestId, {
      payloadHash,
      result,
      createdAtMs: nowMs,
    });
    return jsonResponse(200, result);
  }

  async function handleDownloadUrl(req) {
    const auth = await requireUser(req);
    if (!auth.ok) return auth.response;

    const bodyRes = await readJsonBody(req);
    if (!bodyRes.ok) return errorResponse(400, "INVALID_ARGUMENT", bodyRes.message);
    const body = bodyRes.value;

    const documentId = typeof body.documentId === "string" ? body.documentId.trim() : "";
    const versionId = typeof body.versionId === "string" ? body.versionId.trim() : "";
    const purpose = typeof body.purpose === "string" ? body.purpose.trim().toUpperCase() : "READ";

    if (!SAFE_ID_REGEX.test(documentId)) {
      return errorResponse(400, "INVALID_ARGUMENT", "Invalid documentId.");
    }
    if (!ALLOWED_PURPOSES.has(purpose)) {
      return errorResponse(400, "INVALID_ARGUMENT", "purpose must be READ, DOWNLOAD, or PREVIEW.");
    }

    const doc = await metadataStore.getDocument(documentId);
    if (!doc) {
      return errorResponse(404, "NOT_FOUND", "Document not found.");
    }
    if (doc.status === "DELETED" || doc.status === "DELETING") {
      return errorResponse(410, "GONE", "Document has been deleted.");
    }

    const targetVersionId = versionId || doc.currentVersionId;
    const version = targetVersionId ? await metadataStore.getVersion(documentId, targetVersionId) : null;
    if (!version || version.status !== "READY") {
      if (version && (version.status === "DELETED" || version.status === "DELETING")) {
        return errorResponse(410, "GONE", "Document version has been deleted.");
      }
      return errorResponse(404, "NOT_FOUND", "Ready document version not found.");
    }

    const nowMs = now();
    if (doc.ownerUid !== auth.uid) {
      const grant = await metadataStore.getPackGrant(auth.uid, documentId, version.versionId);
      if (!grant) {
        return errorResponse(403, "PERMISSION_DENIED", "You do not have access to this document.");
      }
      if (grant.status === "REVOKED" || grant.status === "EXPIRED" || (grant.expiresAtMs && grant.expiresAtMs <= nowMs)) {
        return errorResponse(410, "GONE", "Share grant has been revoked or expired.");
      }
      const rights = new Set(Array.isArray(grant.rights) ? grant.rights : []);
      const allowed = purpose === "PREVIEW"
        ? rights.has("READ") || rights.has("PREVIEW")
        : rights.has(purpose);
      if (!allowed) {
        return errorResponse(403, "PERMISSION_DENIED", `Grant does not allow ${purpose}.`);
      }
    }

    const signed = await storageAdapter.createSignedDownloadUrl(
      BUCKET_NAME,
      version.objectPath,
      signedUrlTtlSec,
    );
    const expiresAt = new Date(nowMs + signedUrlTtlSec * 1000).toISOString();

    return jsonResponse(200, {
      signedUrl: signed.signedUrl,
      expiresAt,
      contentType: version.mimeType,
    });
  }

  async function handleDeleteFile(req, fileId) {
    const auth = await requireUser(req);
    if (!auth.ok) return auth.response;

    if (!SAFE_ID_REGEX.test(fileId)) {
      return errorResponse(400, "INVALID_ARGUMENT", "Invalid fileId.");
    }

    const bodyRes = await readJsonBody(req);
    if (!bodyRes.ok) return errorResponse(400, "INVALID_ARGUMENT", bodyRes.message);
    const body = bodyRes.value;

    const idemRes = resolveIdempotencyKey(req, body);
    if (!idemRes.ok) return errorResponse(400, "INVALID_ARGUMENT", idemRes.message);
    const requestId = idemRes.key;

    if (!Number.isInteger(body.expectedVersion)) {
      return errorResponse(400, "INVALID_ARGUMENT", "expectedVersion must be an integer.", requestId);
    }

    const doc = await metadataStore.getDocument(fileId);
    if (!doc) {
      return errorResponse(404, "NOT_FOUND", "Document not found.", requestId);
    }
    if (doc.ownerUid !== auth.uid) {
      return errorResponse(403, "PERMISSION_DENIED", "You do not own this document.", requestId);
    }
    if (doc.version !== body.expectedVersion) {
      return errorResponse(
        409,
        "STALE_VERSION",
        "Document version has changed; reload before deleting.",
        requestId,
        { retryable: false },
      );
    }

    const refKinds = await metadataStore.getReferenceKinds(fileId);
    if (Array.isArray(refKinds) && refKinds.length > 0) {
      return errorResponse(
        409,
        "REFERENCED",
        "Document is referenced by other modules and cannot be deleted.",
        requestId,
        { refKinds, retryable: false },
      );
    }

    const nowMs = now();
    const operationId = randomId("op");
    const objectPaths = await metadataStore.markDocumentDeleting(fileId, nowMs);
    await storageAdapter.deleteObjects(BUCKET_NAME, objectPaths);
    await metadataStore.markDocumentDeleted(fileId, nowMs);

    return jsonResponse(202, { status: "DELETING", operationId });
  }

  async function handleCleanupOrphans(req) {
    if (!cronSecret || typeof cronSecret !== "string") {
      return errorResponse(500, "INTERNAL", "Cleanup cron secret is not configured.");
    }
    const providedSecret = req.headers.get("x-cron-secret") || req.headers.get("X-Cron-Secret") || "";
    const bearer = extractBearerToken(req);

    if (!providedSecret) {
      if (bearer) {
        return errorResponse(403, "PERMISSION_DENIED", "Cleanup endpoint is internal-only for cron.");
      }
      return errorResponse(401, "UNAUTHENTICATED", "Missing X-Cron-Secret header.");
    }
    if (!constantTimeEqual(providedSecret, cronSecret)) {
      return errorResponse(401, "UNAUTHENTICATED", "Invalid X-Cron-Secret header.");
    }

    const bodyRes = await readJsonBody(req);
    if (!bodyRes.ok) return errorResponse(400, "INVALID_ARGUMENT", bodyRes.message);
    const body = bodyRes.value;

    const dryRun = Boolean(body.dryRun);
    const maxItems = Math.min(
      Math.max(1, Number.isInteger(body.maxItems) ? body.maxItems : DEFAULT_MAX_CLEANUP_ITEMS),
      HARD_MAX_CLEANUP_ITEMS,
    );

    const leaseId = randomId("lease");
    const nowMs = now();
    const leaseAcquired = await metadataStore.acquireCleanupLease(leaseId, nowMs, cleanupLeaseSec * 1000);
    if (!leaseAcquired) {
      return errorResponse(409, "LEASE_HELD", "Another cleanup-orphans run holds the active lease.", null, {
        retryable: true,
      });
    }

    let scanned = 0;
    let deleted = 0;
    let skippedReferenced = 0;
    let errors = 0;

    try {
      const candidates = await metadataStore.listExpiredOrphanCandidates(nowMs, maxItems);
      for (const candidate of candidates) {
        scanned++;
        try {
          // Re-check latest state to avoid racing with a late finalize or new reference.
          const latest = await metadataStore.getVersion(candidate.documentId, candidate.versionId);
          if (!latest || latest.status === "READY" || latest.status === "DELETED") {
            continue;
          }
          const refs = await metadataStore.getReferenceKinds(candidate.documentId);
          if (Array.isArray(refs) && refs.length > 0) {
            skippedReferenced++;
            continue;
          }
          if (!dryRun) {
            await storageAdapter.deleteObjects(BUCKET_NAME, [latest.objectPath]);
            await metadataStore.markVersionDeleted(candidate.documentId, candidate.versionId, nowMs);
          }
          deleted++;
        } catch {
          errors++;
        }
      }
      return jsonResponse(200, { scanned, deleted, skippedReferenced, errors });
    } finally {
      await metadataStore.releaseCleanupLease(leaseId);
    }
  }

  return async function handleRequest(req) {
    const url = new URL(req.url);
    const path = url.pathname.replace(/\/+$/, "");

    if (req.method === "POST" && path === "/v1/files/upload-intent") {
      return handleUploadIntent(req);
    }
    if (req.method === "POST" && path === "/v1/files/finalize") {
      return handleFinalize(req);
    }
    if (req.method === "POST" && path === "/v1/files/download-url") {
      return handleDownloadUrl(req);
    }
    if (req.method === "POST" && path === "/v1/maintenance/cleanup-orphans") {
      return handleCleanupOrphans(req);
    }
    const deleteMatch = req.method === "DELETE" && path.match(/^\/v1\/files\/([^/]+)$/);
    if (deleteMatch) {
      return handleDeleteFile(req, decodeURIComponent(deleteMatch[1]));
    }
    return errorResponse(404, "NOT_FOUND", `Route not found: ${req.method} ${path}`);
  };
}
