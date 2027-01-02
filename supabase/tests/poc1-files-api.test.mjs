import test from "node:test";
import assert from "node:assert/strict";
import {
  BUCKET_NAME,
  MAX_FILE_SIZE_BYTES,
  buildCanonicalObjectPath,
  FileApiError,
  readOperation,
  createFilesApiHandler,
} from "../functions/files-api/core.mjs";
import { createCachedJwksFetcher, verifyFirebaseIdToken } from "../functions/files-api/jwt.mjs";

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

function createInMemoryHarness(signer, initialClockMs = Date.parse("2026-12-25T12:00:00Z"), jwksFetcher = async () => signer.jwks) {
  let clockMs = initialClockMs;
  const idempotency = new Map();
  const docs = new Map();
  const versions = new Map(); // `${docId}/${versionId}` -> record
  const intents = new Map(); // `${intentId}/${versionId}` -> `${docId}/${versionId}`
  const grants = new Map(); // `${targetUid}/${docId}/${versionId}` -> grant
  const refKinds = new Map(); // docId -> string[]
  const objects = new Map(); // objectPath -> { sizeBytes, sha256 }
  let activeLease = null;

  const keyOf = (input, op) => `${input.ownerUid}:${op}:${input.requestId}`;
  const ready = (record) => ({
    status: "READY", documentId: record.documentId, versionId: record.versionId,
    sha256: record.sha256, sizeBytes: record.sizeBytes, duplicateWarning: Boolean(record.duplicateWarning),
  });
  const active = (record) => ["INTENT_CREATED", "PENDING", "VERIFYING"].includes(record.status);
  const metadataStore = {
    async reserveUpload(input) {
      const key = keyOf(input, "upload-intent");
      const previous = readOperation(idempotency.get(key), input.payloadHash);
      if (previous) {
        const result = previous.result;
        const version = intents.get(result.intentId);
        if (!active(version) || version.expiresAtMs <= input.nowMs) {
          throw new FileApiError(410, "GONE", "Intent expired.");
        }
        version.cleanupAtMs = Math.max(version.cleanupAtMs, input.cleanupAtMs);
        return result;
      }
      const doc = docs.get(input.documentId);
      if (doc && doc.ownerUid !== input.ownerUid) throw new FileApiError(403, "PERMISSION_DENIED", "Not owner.");
      if (input.expectedVersion !== null && doc?.version !== input.expectedVersion) {
        throw new FileApiError(409, "STALE_VERSION", "Version changed.");
      }
      const versionNumber = (doc?.latestVersionNumber || 0) + 1;
      const versionId = "v" + versionNumber;
      const objectPath = buildCanonicalObjectPath({
        scope: "LEARNING_DOC", uid: input.ownerUid, docId: input.documentId,
        versionNumber, sha256: input.sha256, safeName: input.safeName,
      });
      docs.set(input.documentId, {
        ...doc, ownerUid: input.ownerUid, documentId: input.documentId,
        status: doc?.status ?? "PENDING", currentVersionId: doc?.currentVersionId ?? null,
        latestVersionNumber: versionNumber, version: (doc?.version || 0) + 1,
      });
      const record = { ...input, versionId, versionNumber, objectPath, status: "INTENT_CREATED" };
      versions.set(`${input.documentId}/${versionId}`, record);
      intents.set(input.intentId, record);
      const result = {
        documentId: input.documentId, versionId, objectPath, intentId: input.intentId,
        expiresAt: new Date(input.expiresAtMs).toISOString(),
      };
      idempotency.set(key, { payloadHash: input.payloadHash, result });
      return result;
    },
    async beginFinalize(input) {
      const key = keyOf(input, "finalize");
      const replay = readOperation(idempotency.get(key), input.payloadHash);
      if (replay?.result) return { result: replay.result };
      const record = intents.get(input.intentId);
      if (!record || input.versionId !== record.versionId) throw new FileApiError(404, "NOT_FOUND", "Missing intent.");
      if (record.ownerUid !== input.ownerUid) throw new FileApiError(403, "PERMISSION_DENIED", "Not owner.");
      if (record.status === "READY") {
        const result = ready(record);
        idempotency.set(key, { payloadHash: input.payloadHash, result });
        return { result };
      }
      if (record.expiresAtMs <= input.nowMs) throw new FileApiError(410, "GONE", "Intent expired.");
      if (!replay) idempotency.set(key, { payloadHash: input.payloadHash, result: null });
      return { record };
    },
    async commitFinalize(input) {
      const { record, result } = await this.beginFinalize(input);
      if (result) return result;
      record.duplicateWarning = [...versions.values()].some((other) =>
        other.ownerUid === record.ownerUid && other.courseId === record.courseId && other.sha256 === record.sha256 &&
        other.status === "READY" && other.documentId !== record.documentId);
      record.status = "READY";
      const doc = docs.get(record.documentId);
      doc.status = "READY";
      doc.currentVersionId = record.versionId;
      doc.sizeBytes = record.sizeBytes;
      const finalized = ready(record);
      idempotency.set(keyOf(input, "finalize"), { payloadHash: input.payloadHash, result: finalized });
      return finalized;
    },
    async getDocument(docId) {
      return docs.get(docId) ?? null;
    },
    async getVersion(docId, versionId) {
      return versions.get(`${docId}/${versionId}`) ?? null;
    },
    async getPackGrant(targetUid, documentId, versionId) {
      return grants.get(`${targetUid}/${documentId}/${versionId}`) ?? null;
    },
    async beginDelete(input) {
      const key = keyOf(input, "delete");
      const replay = readOperation(idempotency.get(key), input.payloadHash);
      if (replay) return replay;
      const doc = docs.get(input.documentId);
      if (!doc) throw new FileApiError(404, "NOT_FOUND", "Missing document.");
      if (doc.ownerUid !== input.ownerUid) throw new FileApiError(403, "PERMISSION_DENIED", "Not owner.");
      if (doc.version !== input.expectedVersion) throw new FileApiError(409, "STALE_VERSION", "Version changed.");
      const kinds = refKinds.get(input.documentId) ?? [];
      if (kinds.length) throw new FileApiError(409, "REFERENCED", "Still referenced.", { refKinds: kinds });
      doc.status = "DELETING";
      const operation = {
        payloadHash: input.payloadHash, result: { status: "DELETING", operationId: input.operationId }, complete: false,
      };
      idempotency.set(key, operation);
      return operation;
    },
    async listDeletionPaths({ documentId }) {
      return [...versions.values()].filter((v) => v.documentId === documentId).map((v) => v.objectPath);
    },
    async commitDelete(input) {
      docs.get(input.documentId).status = "DELETED";
      for (const version of versions.values()) if (version.documentId === input.documentId) version.status = "DELETED";
      idempotency.get(keyOf(input, "delete")).complete = true;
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
      return [...intents.values()]
        .filter((record) => active(record) && record.cleanupAtMs <= nowMs)
        .slice(0, maxItems).map((record) => ({ intentId: record.intentId }));
    },
    async claimOrphan({ intentId }) {
      const version = intents.get(intentId);
      if (version.status === "READY" || version.status === "DELETED") return null;
      if (refKinds.get(version.documentId)?.length) return { referenced: true };
      return { objectPath: version.objectPath };
    },
    async commitOrphan({ intentId }) {
      intents.get(intentId).status = "DELETED";
    },
  };

  let signedCounter = 0;
  const storageAdapter = {
    async createSignedUploadUrl(bucket, objectPath) {
      assert.equal(bucket, BUCKET_NAME);
      return {
        signedUploadUrl: `https://storage.local/upload/${bucket}/${objectPath}?sig=${++signedCounter}`,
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
        jwksFetcher,
        now: () => Math.floor(clockMs / 1000),
      }),
    metadataStore,
    storageAdapter,
    cronSecret: CRON_SECRET,
    now: () => clockMs,
    signedUploadRetentionMs: 0,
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

test("PoC 1 JWT Gate: JWKS availability errors fail closed with retryable 503 and recover", async (t) => {
  const signer = await createRsaTestSigner();
  const url = "https://jwks.example.test/keys";
  const validKeys = () => Response.json({ keys: signer.jwks }, { headers: { "Cache-Control": "max-age=3600" } });
  let respond = validKeys;
  let fetchCount = 0;
  // Exercise the hosted cached JWKS fetcher, with no real network or Firebase credentials.
  t.mock.method(globalThis, "fetch", async (input, init) => {
    assert.equal(input, url);
    assert.equal(init.method, "GET");
    assert.ok(init.signal instanceof AbortSignal);
    fetchCount++;
    return respond();
  });
  const baseBody = {
    requestId: "jwks-retry",
    documentId: "doc-jwks-recovery",
    courseId: "csc13009",
    fileName: "slide.pdf",
    mimeType: "application/pdf",
    sizeBytes: 1024,
    sha256: VALID_SHA,
  };
  const send = (h, token, body = baseBody) =>
    h.call("POST", "/v1/files/upload-intent", { token, body });
  const cases = [
    ["network", () => { throw new TypeError("mock network failure"); }],
    ["timeout", () => { throw new DOMException("mock timeout", "TimeoutError"); }],
    ["upstream HTTP", () => new Response(null, { status: 503 })],
    ["invalid JSON", () => new Response("not-json")],
    ["invalid key set", () => Response.json({ keys: null })],
  ];

  for (const [label, unavailable] of cases) {
    const h = createInMemoryHarness(signer, undefined, createCachedJwksFetcher(url));
    const token = await h.tokenFor("uidA");
    respond = unavailable;
    const failed = await send(h, token);
    assert.equal(failed.status, 503, label + " is a dependency failure, not an invalid token");
    assert.deepEqual(failed.json.error, {
      code: "UNAVAILABLE", message: "Authentication is temporarily unavailable.", retryable: true,
    }, label + " returns a safe retryable error");
    assert.equal(h.getDocRaw(baseBody.documentId), undefined, label + " must not reserve metadata");
    assert.equal(failed.json.signedUploadUrl, undefined);

    respond = validKeys;
    const beforeRecovery = fetchCount;
    const recovered = await send(h, token);
    assert.equal(recovered.status, 201, label + " must recover with the same idempotency key");
    assert.equal(recovered.json.versionId, "v1");
    const replay = await send(h, token);
    assert.equal(replay.status, 201);
    assert.equal(replay.json.intentId, recovered.json.intentId);
    assert.equal(fetchCount, beforeRecovery + 1, "a successful response is cached");
  }

  // Unknown kid during normal refresh: a failed refresh is a dependency error.
  // When the refresh succeeds but the key is still absent, the token is rejected.
  const h = createInMemoryHarness(signer, undefined, createCachedJwksFetcher(url));
  const token = await h.tokenFor("uidA");
  assert.equal((await send(h, token)).status, 201);
  const unknown = await h.tokenFor("uidA", { header: { kid: "unknown-kid" } });
  const other = { ...baseBody, requestId: "unknown-kid", documentId: "doc-unknown-kid" };
  respond = cases[0][1];
  const failedRefresh = await send(h, unknown, other);
  assert.equal(failedRefresh.status, 503);
  assert.equal(failedRefresh.json.error.retryable, true);
  assert.equal(h.getDocRaw(other.documentId), undefined);
  const afterFailedRefresh = fetchCount;
  assert.equal((await send(h, token)).status, 201, "failed forced refresh must not discard existing valid cached keys");
  assert.equal(fetchCount, afterFailedRefresh);
  respond = validKeys;
  const absentKey = await send(h, unknown, other);
  assert.equal(absentKey.status, 401);
  assert.equal(absentKey.json.error.code, "UNAUTHENTICATED");
  assert.equal(h.getDocRaw(other.documentId), undefined);
  const tampered = await h.tokenFor("uidA", { tamperSignature: true });
  assert.equal((await send(h, tampered, other)).status, 401);
  assert.equal(h.getDocRaw(other.documentId), undefined);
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
  assert.match(intentRes.json.objectPath, /^users\/uidA\/docs\/doc_[a-f0-9]{32}\/v1\/e3b0c442_chuong_3_compose\.pdf$/);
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
