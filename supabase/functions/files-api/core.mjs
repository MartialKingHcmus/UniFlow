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
// Supabase upload URLs have a fixed two-hour lifetime. Leave time for uploads
// that were already in flight when the URL expired.
export const SIGNED_UPLOAD_RETENTION_MS = (2 * 60 * 60 + 5 * 60) * 1000;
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
  const raw = crypto.randomUUID().replace(/-/g, "");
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

export class FileApiError extends Error {
  constructor(status, code, message, extra = {}) {
    super(message);
    this.status = status;
    this.code = code;
    this.extra = extra;
  }
}

function abort(status, code, message, extra) {
  throw new FileApiError(status, code, message, extra);
}

export function readOperation(snapshot, payloadHash) {
  if (!snapshot) return null;
  if (snapshot.payloadHash !== payloadHash) {
    abort(409, "CONFLICT", "Idempotency-Key was already used with a different payload.", { retryable: false });
  }
  return snapshot;
}

/**
 * Builds the HTTP handler using a transactional metadata store and private storage.
 * @param {{
 *   authVerifier: (token: string) => Promise<{ uid: string }>,
 *   metadataStore: any,
 *   storageAdapter: any,
 *   cronSecret: string,
 *   now?: () => number,
 *   signedUrlTtlSec?: number,
 *   intentTtlSec?: number,
 *   cleanupLeaseSec?: number,
 *   signedUploadRetentionMs?: number,
 * }} deps
 */
export function createFilesApiHandler({
  authVerifier,
  metadataStore,
  storageAdapter,
  cronSecret,
  now = () => Date.now(),
  signedUrlTtlSec = DEFAULT_SIGNED_URL_TTL_SECONDS,
  intentTtlSec = DEFAULT_INTENT_TTL_SECONDS,
  cleanupLeaseSec = DEFAULT_CLEANUP_LEASE_SECONDS,
  signedUploadRetentionMs = SIGNED_UPLOAD_RETENTION_MS,
}) {
  async function requireUser(req) {
    const token = extractBearerToken(req);
    if (!token) abort(401, "UNAUTHENTICATED", "Missing Authorization Bearer token.");
    let user;
    try {
      user = await authVerifier(token);
    } catch (error) {
      if (error?.code === "UNAVAILABLE") abort(503, "UNAVAILABLE", "Authentication is temporarily unavailable.");
      abort(401, "UNAUTHENTICATED", "Invalid or expired token.");
    }
    if (!user?.uid || !SAFE_ID_REGEX.test(user.uid)) abort(401, "UNAUTHENTICATED", "Invalid user identity.");
    return user.uid;
  }

  async function readBody(req) {
    const body = await readJsonBody(req);
    if (!body.ok) abort(400, "INVALID_ARGUMENT", body.message);
    return body.value;
  }

  async function handleUploadIntent(uid, body, requestId) {
    if (body.objectPath !== undefined) {
      abort(400, "INVALID_ARGUMENT", "Client must not supply objectPath; paths are server-generated.");
    }

    const scope = body.scope || "LEARNING_DOC";
    if (scope !== "LEARNING_DOC") abort(400, "INVALID_ARGUMENT", "This endpoint only accepts LEARNING_DOC.");

    const meta = validateUploadMetadata(body);
    if (!meta.ok) abort(meta.status, meta.code, meta.message);

    const courseId = typeof body.courseId === "string" && body.courseId.trim() ? body.courseId.trim() : null;
    if (courseId && !SAFE_ID_REGEX.test(courseId)) abort(400, "INVALID_ARGUMENT", "Invalid courseId.");

    const requestedDocId = typeof body.documentId === "string" && body.documentId.trim() ? body.documentId.trim() : null;
    if (requestedDocId && !SAFE_ID_REGEX.test(requestedDocId)) abort(400, "INVALID_ARGUMENT", "Invalid documentId.");

    const expectedVersion = body.expectedVersion ?? null;
    if (expectedVersion !== null && (!requestedDocId || !Number.isSafeInteger(expectedVersion) || expectedVersion < 1)) {
      abort(400, "INVALID_ARGUMENT", "expectedVersion requires a documentId and a positive integer.");
    }

    const payloadHash = await computePayloadHash({
      scope, courseId, documentId: requestedDocId, fileName: meta.fileName,
      mimeType: meta.mimeType, sizeBytes: meta.sizeBytes, sha256: meta.sha256, expectedVersion,
    });

    const nowMs = now();
    const expiresAtMs = nowMs + intentTtlSec * 1000;
    const result = await metadataStore.reserveUpload({
      ownerUid: uid, requestId, payloadHash, requestedDocId,
      documentId: requestedDocId || randomId("doc"),
      intentId: randomId("int"), expectedVersion, courseId,
      ...meta,
      nowMs, expiresAtMs,
      cleanupAtMs: Math.max(expiresAtMs, nowMs + signedUploadRetentionMs),
    });

    const uploadGrant = await storageAdapter.createSignedUploadUrl(BUCKET_NAME, result.objectPath, {
      mimeType: meta.mimeType,
      sizeBytes: meta.sizeBytes,
    });
    return jsonResponse(201, {
      ...result,
      signedUploadUrl: uploadGrant.signedUploadUrl,
      ...(uploadGrant.requiredUploadHeaders && { requiredUploadHeaders: uploadGrant.requiredUploadHeaders }),
    });
  }

  async function handleFinalize(req, uid, body, requestId) {
    const intentId = typeof body.intentId === "string" ? body.intentId.trim() : "";
    const versionId = typeof body.versionId === "string" ? body.versionId.trim() : "";
    if (!SAFE_ID_REGEX.test(intentId) || !SAFE_ID_REGEX.test(versionId)) {
      abort(400, "INVALID_ARGUMENT", "Missing or invalid intentId/versionId.");
    }

    const payloadHash = await computePayloadHash({ intentId, versionId });
    const operation = { ownerUid: uid, requestId, payloadHash, intentId, versionId };
    const { record, result } = await metadataStore.beginFinalize({ ...operation, nowMs: now() });
    if (result) return jsonResponse(200, result);

    const object = await storageAdapter.statObject(BUCKET_NAME, record.objectPath);
    if (!object) abort(409, "OBJECT_MISSING", "Uploaded object was not found in storage.", { retryable: true });
    if (object.sizeBytes !== record.sizeBytes) {
      abort(409, "SIZE_MISMATCH", "Uploaded object size does not match the declared size.", { retryable: false });
    }
    if (!object.sha256 || object.sha256.toLowerCase() !== record.sha256) {
      abort(409, "HASH_MISMATCH", "Uploaded object sha256 does not match the declared digest.", { retryable: false });
    }
    if (object.mimeType && object.mimeType !== record.mimeType) {
      abort(409, "MIME_MISMATCH", "Uploaded object content type does not match the declared MIME.", { retryable: false });
    }

    const finalized = await metadataStore.commitFinalize({ ...operation, nowMs: now() });
    return jsonResponse(200, finalized);
  }

  async function resolveDownload(uid, documentId, versionId, purpose) {
    const doc = await metadataStore.getDocument(documentId);
    if (!doc) abort(404, "NOT_FOUND", "Document not found.");
    if (["DELETED", "DELETING"].includes(doc.status)) abort(410, "GONE", "Document has been deleted.");

    const target = versionId || doc.currentVersionId;
    const version = target ? await metadataStore.getVersion(documentId, target) : null;
    if (!version || version.status !== "READY") {
      if (["DELETED", "DELETING"].includes(version?.status)) abort(410, "GONE", "Document version has been deleted.");
      abort(404, "NOT_FOUND", "Ready document version not found.");
    }

    if (doc.ownerUid !== uid) {
      const nowMs = now();
      const grant = await metadataStore.getPackGrant(uid, documentId, version.versionId, purpose, nowMs);
      if (!grant) abort(403, "PERMISSION_DENIED", "You do not have access to this document.");
      if (["REVOKED", "EXPIRED"].includes(grant.status) || (grant.expiresAtMs && grant.expiresAtMs <= nowMs)) {
        abort(410, "GONE", "Share grant has been revoked or expired.");
      }
      if (grant.status !== "ACTIVE" || !grantAllowsPurpose(grant.rights, purpose)) {
        abort(403, "PERMISSION_DENIED", "Grant does not allow this purpose.");
      }
    }
    return version;
  }

  async function handleDownloadUrl(uid, body) {
    const documentId = typeof body.documentId === "string" ? body.documentId.trim() : "";
    const versionId = typeof body.versionId === "string" ? body.versionId.trim() : "";
    const purpose = typeof body.purpose === "string" ? body.purpose.trim().toUpperCase() : "READ";
    if (!SAFE_ID_REGEX.test(documentId) || (versionId && !SAFE_ID_REGEX.test(versionId))) {
      abort(400, "INVALID_ARGUMENT", "Invalid documentId/versionId.");
    }
    if (!ALLOWED_PURPOSES.has(purpose)) abort(400, "INVALID_ARGUMENT", "purpose must be READ, DOWNLOAD, or PREVIEW.");

    const version = await resolveDownload(uid, documentId, versionId, purpose);
    const signedAt = now();
    const signed = await storageAdapter.createSignedDownloadUrl(BUCKET_NAME, version.objectPath, signedUrlTtlSec);
    // Do not return an URL if access changed during the external signing call.
    await resolveDownload(uid, documentId, version.versionId, purpose);
    return jsonResponse(200, {
      signedUrl: signed.signedUrl,
      expiresAt: new Date(signedAt + signedUrlTtlSec * 1000).toISOString(),
      contentType: version.mimeType,
    });
  }

  async function handleDeleteFile(uid, documentId, body, requestId) {
    if (!SAFE_ID_REGEX.test(documentId)) abort(400, "INVALID_ARGUMENT", "Invalid fileId.");
    if (!Number.isSafeInteger(body.expectedVersion) || body.expectedVersion < 1) {
      abort(400, "INVALID_ARGUMENT", "expectedVersion must be a positive integer.");
    }

    const payloadHash = await computePayloadHash({ documentId, expectedVersion: body.expectedVersion });
    const deletion = {
      ownerUid: uid, documentId, requestId, payloadHash,
      expectedVersion: body.expectedVersion,
      operationId: randomId("op"),
    };
    const { result, complete } = await metadataStore.beginDelete({ ...deletion, nowMs: now() });
    if (!complete) {
      const operation = { ...deletion, operationId: result.operationId };
      const paths = await metadataStore.listDeletionPaths(operation);
      await storageAdapter.deleteObjects(BUCKET_NAME, paths);
      await metadataStore.commitDelete({ ...operation, nowMs: now() });
    }
    return jsonResponse(202, result);
  }

  async function handleCleanupOrphans(req) {
    if (!cronSecret) abort(500, "INTERNAL", "Cleanup cron secret is not configured.");
    const providedSecret = req.headers.get("x-cron-secret");
    if (extractBearerToken(req)) abort(403, "PERMISSION_DENIED", "Cleanup endpoint is internal-only for cron.");
    if (!providedSecret || !constantTimeEqual(providedSecret, cronSecret)) {
      abort(401, "UNAUTHENTICATED", "Missing or invalid X-Cron-Secret.");
    }

    const body = await readBody(req);
    const dryRun = body.dryRun === true;
    const maxItems = Math.min(
      Math.max(1, Number.isInteger(body.maxItems) ? body.maxItems : DEFAULT_MAX_CLEANUP_ITEMS),
      HARD_MAX_CLEANUP_ITEMS,
    );
    const leaseId = randomId("lease");
    const leaseAcquired = await metadataStore.acquireCleanupLease(leaseId, now(), cleanupLeaseSec * 1000);
    if (!leaseAcquired) abort(409, "LEASE_HELD", "Another cleanup-orphans run holds the active lease.", { retryable: true });

    const counts = { scanned: 0, deleted: 0, skippedReferenced: 0, errors: 0 };
    try {
      for (const candidate of await metadataStore.listExpiredOrphanCandidates(now(), maxItems)) {
        counts.scanned++;
        try {
          const claim = await metadataStore.claimOrphan({ ...candidate, leaseId, nowMs: now(), dryRun });
          if (claim?.referenced) {
            counts.skippedReferenced++;
          } else if (claim?.objectPath) {
            if (!dryRun) {
              await storageAdapter.deleteObjects(BUCKET_NAME, [claim.objectPath]);
              await metadataStore.commitOrphan({ ...candidate, leaseId, nowMs: now() });
            }
            counts.deleted++;
          }
        } catch {
          counts.errors++;
        }
      }
      return jsonResponse(200, counts);
    } finally {
      await metadataStore.releaseCleanupLease(leaseId);
    }
  }

  return async function handleRequest(req) {
    const path = new URL(req.url).pathname
      .replace(/^\/(?:functions\/v1\/)?files-api(?=\/|$)/, "")
      .replace(/\/+$/, "");
    let requestId;
    try {
      if (req.method === "POST" && path === "/v1/maintenance/cleanup-orphans") {
        return await handleCleanupOrphans(req);
      }
      const isPost = req.method === "POST";
      const deleteMatch = req.method === "DELETE" && path.match(/^\/v1\/files\/([^/]+)$/);
      const upload = isPost && path === "/v1/files/upload-intent";
      const finalize = isPost && path === "/v1/files/finalize";
      const download = isPost && path === "/v1/files/download-url";
      if (!upload && !finalize && !download && !deleteMatch) {
        abort(404, "NOT_FOUND", "Route not found.");
      }
      const uid = await requireUser(req);
      const body = await readBody(req);
      if (download) return await handleDownloadUrl(uid, body);

      const idem = resolveIdempotencyKey(req, body);
      if (!idem.ok) abort(400, "INVALID_ARGUMENT", idem.message);
      requestId = idem.key;
      if (upload) return await handleUploadIntent(uid, body, requestId);
      if (finalize) return await handleFinalize(req, uid, body, requestId);
      return await handleDeleteFile(uid, deleteMatch[1], body, requestId);
    } catch (error) {
      if (error instanceof FileApiError) {
        return errorResponse(error.status, error.code, error.message, requestId, error.extra);
      }
      // Transport errors can include signed URLs or credentials. Keep the response generic.
      return errorResponse(503, "UNAVAILABLE", "File services are temporarily unavailable.", requestId, { retryable: true });
    }
  };
}

export function grantAllowsPurpose(rights, purpose) {
  if (!Array.isArray(rights)) return false;
  return rights.includes(purpose) || (purpose === "PREVIEW" && rights.includes("READ"));
}
