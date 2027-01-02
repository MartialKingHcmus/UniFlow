import assert from "node:assert/strict";
import { initializeApp, deleteApp } from "npm:firebase-admin@14.5.1/app";
import { getAuth } from "npm:firebase-admin@14.5.1/auth";
import { initializeFirestore } from "npm:firebase-admin@14.5.1/firestore";
import { OAuth2Client } from "npm:google-auth-library@11.4.1";
import { createHash } from "node:crypto";
import { createFilesApiHandler, SIGNED_UPLOAD_RETENTION_MS } from "../functions/files-api/core.mjs";
import { createFirestoreMetadataStore } from "../functions/files-api/firestore-store.mjs";
import { createSupabaseStorageAdapter } from "../functions/files-api/supabase-storage.mjs";
import { verifyHostedFilesApi } from "./hosted-files-api-smoke.mjs";
import { verifySourceNoteLifecycle } from "./source-note-contract.mjs";
import { verifyTutorGrounding } from "./learning-tutor-contract.mjs";

const projectId = "demo-uniflow";
const firestoreHost = Deno.env.get("FIRESTORE_EMULATOR_HOST") ?? "";
const authHost = Deno.env.get("FIREBASE_AUTH_EMULATOR_HOST") ?? "";
for (const host of [firestoreHost, authHost]) {
  assert.match(host, /^(127\.0\.0\.1|localhost):\d+$/, "Use loopback Firebase emulators only.");
}
const app = initializeApp({ projectId });
const db = initializeFirestore(app, { preferRest: true });
const emulatorAuth = new OAuth2Client();
emulatorAuth.setCredentials({ access_token: "owner", expiry_date: Date.now() + 3_600_000 });
db.settings({ auth: emulatorAuth });

const cronSecret = "emulator-only-cron";
const bytes = new TextEncoder().encode("UniFlow emulator document");
const sha256 = createHash("sha256").update(bytes).digest("hex");
const mime = "text/plain";
const objects = new Map();
const objectContentTypes = new Map();
let failUploadSign = false;
let failDelete = false;
let onDownloadSign;
let onObjectRead;
const storageCalls = { uploadSign: 0, downloadSign: 0, objectRead: 0 };
let nowMs = Date.now();
const urlPrefix = "/storage/v1/object/";
const engine = createSupabaseStorageAdapter("https://edge.example.test", "local-test-service-role",
  async (input, init) => {
    const url = new URL(input);
    assert.equal(url.origin, "https://edge.example.test");
    assert.equal(init.headers.Authorization, "Bearer local-test-service-role");
    assert.equal(init.redirect, "error");
    const path = decodeURIComponent(url.pathname.slice(urlPrefix.length));
    if (init.method === "POST" && path.startsWith("upload/sign/uniflow-private/")) {
      storageCalls.uploadSign++;
      assert.equal(init.headers["x-upsert"], "false");
      if (failUploadSign) {
        failUploadSign = false;
        return new Response(null, { status: 503 });
      }
      return Response.json({ url: `/object/${url.pathname.slice(urlPrefix.length)}?token=upload-local` });
    }
    if (init.method === "POST" && path.startsWith("sign/uniflow-private/")) {
      storageCalls.downloadSign++;
      await onDownloadSign?.();
      assert.equal(JSON.parse(init.body).expiresIn, 600);
      return Response.json({ signedURL: `/object/${url.pathname.slice(urlPrefix.length)}?token=download-local` });
    }
    if (!init.method && path.startsWith("authenticated/uniflow-private/")) {
      storageCalls.objectRead++;
      await onObjectRead?.();
      const objectPath = path.slice("authenticated/uniflow-private/".length);
      const object = objects.get(objectPath);
      if (!object) return Response.json({ statusCode: "404" }, { status: 400 });
      return new Response(object, { headers: { "Content-Type": objectContentTypes.get(objectPath) ?? "text/plain; charset=utf-8" } });
    }
    assert.equal(init.method, "DELETE");
    assert.equal(path, "uniflow-private");
    if (failDelete) {
      failDelete = false;
      return new Response(null, { status: 503 });
    }
    for (const objectPath of JSON.parse(init.body).prefixes) {
      objects.delete(objectPath);
      objectContentTypes.delete(objectPath);
    }
    return Response.json([]);
  },
);
const storage = createFirestoreMetadataStore(db);
const handler = createFilesApiHandler({
  authVerifier: async (token) => ({ uid: (await getAuth(app).verifyIdToken(token)).uid }),
  metadataStore: storage, storageAdapter: engine, cronSecret, now: () => nowMs,
});

async function createUser() {
  const response = await fetch(`http://${authHost}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-local-only`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      email: `${crypto.randomUUID()}@example.test`, password: "only-local-test-27", returnSecureToken: true,
    }),
  });
  assert.equal(response.status, 200, "create emulator user");
  return await response.json();
}

async function endpoint(method, route, token, requestId, body, extraHeaders) {
  const headers = new Headers(extraHeaders);
  headers.set("Content-Type", "application/json");
  if (requestId) headers.set("Idempotency-Key", requestId);
  if (token) headers.set("Authorization", `Bearer ${token}`);
  const result = await handler(new Request("https://edge.example.test/functions/v1/files-api/v1/" + route, {
    method, headers, body: JSON.stringify(body ?? {}),
  }));
  return { status: result.status, body: await result.json() };
}

async function firestoreClient(method, path, account, fields) {
  const url = `http://${firestoreHost}/v1/projects/${projectId}/databases/(default)/documents/${path}`;
  return fetch(url, {
    method,
    headers: { Authorization: `Bearer ${account.idToken}`, "Content-Type": "application/json" },
    body: fields && JSON.stringify({ fields }),
  });
}

function check(result, status, code) {
  assert.equal(result.status, status, result.body.error?.code ?? "unexpected response status");
  if (code) assert.equal(result.body.error.code, code);
  return result.body;
}

const first = await createUser();
const second = await createUser();
const a = first.idToken;
const b = second.idToken;
const ownerDoc = (id) => db.doc(`users/${first.localId}/documents/${id}`);
const uploadArgs = {
  fileName: "emulator.txt", mimeType: mime, sizeBytes: bytes.byteLength, sha256, courseId: "test-course",
};
const reserve = (key, additional = {}) =>
  endpoint("POST", "files/upload-intent", a, key, { ...uploadArgs, ...additional });
const finalize = (upload, key, token = a) =>
  endpoint("POST", "files/finalize", token, key, { intentId: upload.intentId, versionId: upload.versionId });
const download = (id, token = a, versionId) =>
  endpoint("POST", "files/download-url", token, null, { documentId: id, purpose: "READ", versionId });
const cleanup = (dryRun = false) =>
  endpoint("POST", "maintenance/cleanup-orphans", null, null, { dryRun }, { "X-Cron-Secret": cronSecret });

try {
  const sameKey = await Promise.all([reserve("same"), reserve("same"), reserve("same")]);
  const upload = check(sameKey[0], 201);
  for (const replay of sameKey.slice(1)) {
    const result = check(replay, 201);
    assert.equal(result.documentId, upload.documentId);
    assert.equal(result.intentId, upload.intentId);
  }
  assert.equal((await db.collection("fileUploadIntents").get()).size, 1);
  check(await reserve("same", { fileName: "different.txt" }), 409, "CONFLICT");

  failUploadSign = true;
  check(await reserve("storage-timeout"), 503, "UNAVAILABLE");
  const afterSigningFailure = check(await reserve("storage-timeout"), 201);
  assert.equal((await db.collection("fileUploadIntents").get()).size, 2);
  assert.notEqual(afterSigningFailure.intentId, upload.intentId);

  assert.equal((await firestoreClient("GET", ownerDoc(upload.documentId).path, first)).status, 200);
  assert.equal((await firestoreClient("GET", ownerDoc(upload.documentId).path, second)).status, 403);
  assert.equal((await firestoreClient("DELETE", ownerDoc(upload.documentId).path, first)).status, 403);
  const legacyPath = `users/${first.localId}/documents/legacy`;
  assert.equal((await firestoreClient("PATCH", legacyPath, first, { fileName: { stringValue: "legacy" } })).status, 200);
  check(await reserve("legacy", { documentId: "legacy" }), 409, "CONFLICT");

  check(await finalize(upload, "not-yet-uploaded"), 409, "OBJECT_MISSING");
  check(await finalize(afterSigningFailure, "not-yet-uploaded"), 409, "CONFLICT");
  check(await finalize(upload, "b-finalize", b), 403, "PERMISSION_DENIED");
  objects.set(upload.objectPath, new Uint8Array(bytes.length));
  check(await finalize(upload, "bad-content"), 409, "HASH_MISMATCH");
  objects.set(upload.objectPath, bytes);
  const finalizeTogether = await Promise.all([finalize(upload, "ready"), finalize(upload, "ready")]);
  finalizeTogether.forEach((result) => assert.equal(check(result, 200).status, "READY"));
  check(await download(upload.documentId), 200);
  check(await download(upload.documentId, b), 403, "PERMISSION_DENIED");
  const owner = await ownerDoc(upload.documentId).get();
  assert.equal(owner.get("provider"), "SUPABASE");
  assert.equal(owner.get("currentVersionId"), upload.versionId);
  const versionPath = `${owner.ref.path}/versions/${upload.versionId}`;
  assert.equal((await firestoreClient("GET", versionPath, first)).status, 200);
  assert.equal((await firestoreClient("GET", versionPath, second)).status, 403);
  assert.equal((await firestoreClient("DELETE", versionPath, first)).status, 403);
  const persisted = await db.doc(`users/${first.localId}/fileOperations/upload-intent_same`).get();
  assert.equal(persisted.get("result.signedUploadUrl"), undefined);

  const duplicate = check(await reserve("duplicate"), 201);
  objects.set(duplicate.objectPath, bytes);
  assert.equal(check(await finalize(duplicate, "duplicate-finalize"), 200).duplicateWarning, true);

  // Provider changes are server-side emulator fixtures, not client permissions or a migration.
  // A replay must not issue a fresh Supabase URL or extend cleanup for another provider.
  const guardUploadKey = "provider-guard-upload";
  const guarded = check(await reserve(guardUploadKey), 201);
  objects.set(guarded.objectPath, bytes);
  const guardedDoc = ownerDoc(guarded.documentId);
  const guardedVersion = guardedDoc.collection("versions").doc(guarded.versionId);
  const guardedIntent = db.collection("fileUploadIntents").doc(guarded.intentId);
  nowMs += 1000; // A replay would otherwise extend the signed-upload cleanup marker.

  for (const [target, status, code] of [
    [guardedDoc, 404, "NOT_FOUND"],
    [guardedVersion, 409, "CONFLICT"],
  ]) {
    await target.update({ provider: "FIREBASE_STORAGE" });
    const documentBefore = (await guardedDoc.get()).data();
    const versionBefore = (await guardedVersion.get()).data();
    const intentBefore = (await guardedIntent.get()).data();
    const callsBefore = { ...storageCalls };
    check(await reserve(guardUploadKey), status, code);
    check(await finalize(guarded, "provider-guard-finalize"), status, code);
    assert.deepEqual(storageCalls, callsBefore, "wrong provider must not reach Storage");
    assert.deepEqual((await guardedDoc.get()).data(), documentBefore);
    assert.deepEqual((await guardedVersion.get()).data(), versionBefore);
    assert.deepEqual((await guardedIntent.get()).data(), intentBefore);
    assert.deepEqual(objects.get(guarded.objectPath), bytes);
    assert.equal((await db.doc("users/" + first.localId + "/fileOperations/finalize_provider-guard-finalize").get()).exists,
      false, "rejected finalize must not reserve an operation");
    await target.update({ provider: "SUPABASE" });
  }

  const stillPending = check(await reserve(guardUploadKey), 201);
  assert.equal(stillPending.intentId, guarded.intentId);
  assert.equal(stillPending.versionId, guarded.versionId);

  // The provider changes during the external Storage read, after beginFinalize.
  // Commit must revalidate rather than mark the new provider's document READY.
  onObjectRead = () => guardedVersion.update({ provider: "FIREBASE_STORAGE" });
  check(await finalize(guarded, "provider-guard-finalize"), 409, "CONFLICT");
  onObjectRead = undefined;
  assert.equal((await guardedDoc.get()).get("status"), "PENDING");
  assert.equal((await guardedVersion.get()).get("status"), "VERIFYING");
  assert.equal((await guardedVersion.get()).get("provider"), "FIREBASE_STORAGE");
  assert.equal((await db.doc("users/" + first.localId + "/fileOperations/finalize_provider-guard-finalize").get()).get("result"),
    null, "failed commit must not cache READY");
  await guardedVersion.update({ provider: "SUPABASE" });
  const guardedReady = check(await finalize(guarded, "provider-guard-finalize"), 200);
  assert.equal(guardedReady.status, "READY");
  assert.deepEqual(check(await finalize(guarded, "provider-guard-finalize"), 200), guardedReady);
  check(await download(guarded.documentId), 200);

  for (const [target, status, code] of [
    [guardedDoc, 404, "NOT_FOUND"],
    [guardedVersion, 409, "CONFLICT"],
  ]) {
    await target.update({ provider: "FIREBASE_STORAGE" });
    const callsBefore = { ...storageCalls };
    const documentBefore = (await guardedDoc.get()).data();
    const versionBefore = (await guardedVersion.get()).data();
    // Even a cached successful finalize must not report READY for the wrong provider.
    check(await finalize(guarded, "provider-guard-finalize"), status, code);
    check(await finalize(guarded, "wrong-provider-new-finalize"), status, code);
    check(await download(guarded.documentId), 404, "NOT_FOUND");
    check(await download(guarded.documentId, a, guarded.versionId), 404, "NOT_FOUND");
    assert.deepEqual(storageCalls, callsBefore, "wrong provider must not sign an URL");
    assert.deepEqual((await guardedDoc.get()).data(), documentBefore);
    assert.deepEqual((await guardedVersion.get()).data(), versionBefore);
    assert.deepEqual(objects.get(guarded.objectPath), bytes);
    await target.update({ provider: "SUPABASE" });
  }

  onDownloadSign = () => guardedVersion.update({ provider: "FIREBASE_STORAGE" });
  const blockedDownload = await download(guarded.documentId, a, guarded.versionId);
  check(blockedDownload, 404, "NOT_FOUND");
  assert.equal(blockedDownload.body.signedUrl, undefined, "do not expose a URL after provider changes during signing");
  onDownloadSign = undefined;
  await guardedVersion.update({ provider: "SUPABASE" });
  check(await download(guarded.documentId), 200);
  assert.deepEqual(check(await finalize(guarded, "provider-guard-finalize"), 200), guardedReady);

  const providerCheck = check(await reserve("provider-check"), 201);
  objects.set(providerCheck.objectPath, bytes);
  check(await finalize(providerCheck, "ready-provider-check"), 200);
  const providerDoc = ownerDoc(providerCheck.documentId);
  const providerVersion = providerDoc.collection("versions").doc(providerCheck.versionId);
  const savedDocument = (await providerDoc.get()).data();
  const savedVersion = (await providerVersion.get()).data();
  const deleteProviderCheck = () => endpoint("DELETE", "files/" + providerCheck.documentId, a,
    "delete-provider-check", { expectedVersion: savedDocument.version });

  await providerDoc.update({ provider: "FIREBASE_STORAGE" });
  check(await deleteProviderCheck(), 404, "NOT_FOUND");
  assert.deepEqual((await providerDoc.get()).data(), { ...savedDocument, provider: "FIREBASE_STORAGE" });
  assert.deepEqual((await providerVersion.get()).data(), savedVersion);
  assert.deepEqual(objects.get(providerCheck.objectPath), bytes);

  await providerDoc.update({ provider: "SUPABASE" });
  await providerVersion.update({ provider: "FIREBASE_STORAGE" });
  check(await deleteProviderCheck(), 409, "CONFLICT");
  assert.deepEqual((await providerDoc.get()).data(), savedDocument);
  assert.deepEqual((await providerVersion.get()).data(), { ...savedVersion, provider: "FIREBASE_STORAGE" });
  assert.deepEqual(objects.get(providerCheck.objectPath), bytes);

  await providerVersion.update({ provider: "SUPABASE" });
  const providerDeleted = check(await deleteProviderCheck(), 202);
  assert.equal((await providerVersion.get()).get("status"), "DELETED");
  assert.equal(objects.has(providerCheck.objectPath), false);
  assert.deepEqual(check(await deleteProviderCheck(), 202), providerDeleted);

  const attempts = await Promise.all([
    reserve("v2-one", { documentId: upload.documentId, expectedVersion: 1 }),
    reserve("v2-two", { documentId: upload.documentId, expectedVersion: 1 }),
  ]);
  const accepted = attempts.find((result) => result.status === 201);
  assert.ok(accepted, "one version allocation succeeds");
  const secondVersion = accepted.body;
  assert.equal(secondVersion.versionId, "v2");
  check(attempts.find((result) => result !== accepted), 409, "STALE_VERSION");
  const thirdVersion = check(await reserve("v3", { documentId: upload.documentId, expectedVersion: 2 }), 201);
  objects.set(secondVersion.objectPath, bytes);
  objects.set(thirdVersion.objectPath, bytes);
  check(await finalize(thirdVersion, "finish-v3"), 200);
  check(await finalize(secondVersion, "finish-v2"), 200);
  assert.equal((await ownerDoc(upload.documentId).get()).get("currentVersionId"), "v3");

  const pack = db.doc("studyPacks/poc-test");
  const snapshotId = "poc-snapshot";
  const grant = pack.collection("grants").doc(second.localId);
  const ref = ownerDoc(upload.documentId).collection("fileReferences").doc("poc-pack");
  await Promise.all([
    pack.set({ ownerUid: first.localId, status: "PUBLISHED" }),
    pack.collection("snapshots").doc(snapshotId).set({
      ownerUid: first.localId, immutable: true,
      items: [{ docId: upload.documentId, sourceVersionId: upload.versionId }],
    }),
    grant.set({ targetUid: second.localId, snapshotId, status: "ACTIVE", rights: ["READ"], expiresAt: null }),
    ref.set({ kind: "PACK", packId: pack.id, snapshotId, versionId: upload.versionId }),
  ]);
  check(await download(upload.documentId, b, upload.versionId), 200);
  onDownloadSign = () => grant.update({ status: "REVOKED" });
  check(await download(upload.documentId, b, upload.versionId), 410, "GONE");
  onDownloadSign = undefined;
  const remove = (key, token = a) => endpoint("DELETE", "files/" + upload.documentId, token, key, { expectedVersion: 3 });
  check(await remove("b-delete", b), 403, "PERMISSION_DENIED");
  check(await remove("delete-referenced"), 409, "REFERENCED");
  await ref.delete();
  failDelete = true;
  check(await remove("delete"), 503, "UNAVAILABLE");
  check(await download(upload.documentId), 410, "GONE");
  const deletingRef = ownerDoc(upload.documentId);
  const deleteOperation = {
    ownerUid: first.localId, documentId: upload.documentId, requestId: "delete",
    operationId: (await deletingRef.get()).get("deleteOperationId"), nowMs,
  };
  await deletingRef.update({ provider: "FIREBASE_STORAGE" });
  check(await remove("delete"), 404, "NOT_FOUND");
  await assert.rejects(storage.listDeletionPaths(deleteOperation), { code: "NOT_FOUND" });
  await assert.rejects(storage.commitDelete(deleteOperation), { code: "NOT_FOUND" });
  assert.equal((await deletingRef.get()).get("status"), "DELETING");
  assert.equal((await db.doc(versionPath).get()).get("status"), "READY");
  assert.deepEqual(objects.get(thirdVersion.objectPath), bytes);
  await deletingRef.update({ provider: "SUPABASE" });
  const deleted = check(await remove("delete"), 202);
  assert.deepEqual(check(await remove("delete"), 202), deleted);
  assert.equal(objects.has(thirdVersion.objectPath), false);
  objects.set(upload.objectPath, bytes); // Old upload URL after deletion of a previously READY file.

  const pendingDeletion = check(await reserve("pending-delete"), 201);
  check(await endpoint("DELETE", "files/" + pendingDeletion.documentId, a, "delete-pending", { expectedVersion: 1 }), 202);
  objects.set(pendingDeletion.objectPath, bytes); // An already-issued upload URL may still be usable.
  const orphan = check(await reserve("orphan"), 201);
  objects.set(orphan.objectPath, bytes);
  const movedOrphan = check(await reserve("moved-orphan"), 201);
  objects.set(movedOrphan.objectPath, bytes);
  const movedDocRef = ownerDoc(movedOrphan.documentId);
  const movedVersionRef = movedDocRef.collection("versions").doc(movedOrphan.versionId);
  await movedDocRef.update({ provider: "FIREBASE_STORAGE" });
  nowMs += 20 * 60 * 1000;
  check(await finalize(orphan, "late"), 410, "GONE");
  assert.equal(check(await cleanup(), 200).deleted, 0);
  assert.equal(objects.has(orphan.objectPath), true);
  nowMs += SIGNED_UPLOAD_RETENTION_MS;
  assert.equal(await storage.acquireCleanupLease("already-running", nowMs, 1000), true);
  check(await cleanup(), 409, "LEASE_HELD");
  nowMs += 1001;
  assert.ok(check(await cleanup(true), 200).deleted >= 2);
  assert.equal(objects.has(orphan.objectPath), true);
  assert.ok(check(await cleanup(), 200).deleted >= 2);
  assert.equal(objects.has(orphan.objectPath), false);
  assert.equal(objects.has(pendingDeletion.objectPath), false);
  assert.equal(objects.has(upload.objectPath), false);
  assert.equal(objects.has(duplicate.objectPath), true);
  assert.deepEqual(objects.get(movedOrphan.objectPath), bytes);
  assert.equal((await movedDocRef.get()).get("status"), "PENDING");
  assert.equal((await movedVersionRef.get()).get("status"), "INTENT_CREATED");
  await movedDocRef.update({ provider: "SUPABASE" });
  const leaseId = "moved-orphan-lease";
  assert.equal(await storage.acquireCleanupLease(leaseId, nowMs, 1000), true);
  const claim = { intentId: movedOrphan.intentId, leaseId, nowMs };
  assert.equal((await storage.claimOrphan(claim)).objectPath, movedOrphan.objectPath);
  await movedVersionRef.update({ provider: "FIREBASE_STORAGE" });
  await assert.rejects(storage.commitOrphan(claim), { code: "LEASE_HELD" });
  await storage.releaseCleanupLease(leaseId);
  assert.equal((await movedDocRef.get()).get("status"), "PENDING");
  assert.equal((await movedVersionRef.get()).get("status"), "DELETING");

  const fixtureEndpoint = "https://edge.example.test/functions/v1/files-api";
  async function fetchFixtureFile(input, init = {}) {
    const url = new URL(input);
    assert.equal(url.origin, "https://edge.example.test");
    if (url.pathname.startsWith("/functions/v1/files-api/")) return handler(new Request(url, init));
    const path = decodeURIComponent(url.pathname);
    const headers = new Headers(init.headers);
    assert.ok(!headers.has("Authorization"));
    if (init.method === "PUT") {
      const objectPath = path.split("/storage/v1/object/upload/sign/uniflow-private/")[1];
      assert.ok(objectPath);
      objects.set(objectPath, new Uint8Array(init.body));
      objectContentTypes.set(objectPath, headers.get("Content-Type") ?? "application/octet-stream");
      return new Response(null, { status: 201 });
    }
    const objectPath = path.split("/storage/v1/object/sign/uniflow-private/")[1];
    assert.ok(objectPath);
    const object = objects.get(objectPath);
    return object ? new Response(object) : new Response(null, { status: 404 });
  }

  await verifyHostedFilesApi({
    endpoint: fixtureEndpoint, tokenA: a, tokenB: b, fetchImpl: fetchFixtureFile,
  });

  // Exercise 07 through the same production API handler and actual Rules in CI.
  // The bytes are a tracked PDF fixture, not an assertion against hosted Supabase.
  const pdf = await Deno.readFile(new URL("../../android/app/src/main/assets/mock/sample_lecture.pdf", import.meta.url));
  await verifySourceNoteLifecycle({
    endpoint: fixtureEndpoint, firestoreOrigin: "http://" + firestoreHost, ownerUid: first.localId,
    otherUid: second.localId, tokenA: a, tokenB: b, courseId: uploadArgs.courseId, pdf, fetchFiles: fetchFixtureFile,
  });

  await verifyTutorGrounding({
    endpoint: fixtureEndpoint, firestoreOrigin: "http://" + firestoreHost, db,
    metadataStore: storage, storageAdapter: engine, authVerifier: (token) => getAuth(app).verifyIdToken(token),
    ownerUid: first.localId, otherUid: second.localId, tokenA: a, tokenB: b,
    courseId: uploadArgs.courseId, pdf, fetchFiles: fetchFixtureFile,
  });

  const localStorageUrl = Deno.env.get("UNIFLOW_LOCAL_STORAGE_URL");
  const localStorageKey = Deno.env.get("UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY");
  if (localStorageUrl || localStorageKey) {
    assert.ok(localStorageUrl && localStorageKey, "Supply both local Storage settings.");
    const local = new URL(localStorageUrl);
    assert.ok(
      local.protocol === "http:" && ["127.0.0.1", "localhost"].includes(local.hostname) && local.port &&
      local.pathname === "/" && !local.username && !local.password && !local.search && !local.hash,
      "The integration test only connects to a local Supabase API port.",
    );
    const smokeOrigin = "https://local-storage.example.test";
    const directStorage = Deno.env.get("UNIFLOW_LOCAL_STORAGE_DIRECT") === "1";
    const forward = async (input, init) => {
      const url = new URL(input);
      assert.equal(url.origin, smokeOrigin);
      assert.ok(url.pathname.startsWith("/storage/v1/object/"));
      const path = directStorage ? url.pathname.slice("/storage/v1".length) : url.pathname;
      return fetch(new URL(path + url.search, local), { ...init, redirect: "error" });
    };
    const localEngine = createSupabaseStorageAdapter(smokeOrigin, localStorageKey, forward);
    const localHandler = createFilesApiHandler({
      authVerifier: (token) => getAuth(app).verifyIdToken(token),
      metadataStore: storage,
      storageAdapter: localEngine,
      cronSecret,
    });
    let checkedPrivateObject = false;
    let downloadedUrl;
    await verifyHostedFilesApi({
      endpoint: smokeOrigin + "/functions/v1/files-api",
      tokenA: a,
      tokenB: b,
      fetchImpl: async (input, init) => {
        const url = new URL(input);
        if (url.pathname.startsWith("/functions/v1/files-api/")) {
          return localHandler(new Request(url, init));
        }

        const response = await forward(url, init);
        if (!init.method && response.ok && url.pathname.startsWith("/storage/v1/object/sign/")) {
          downloadedUrl = url;
        }
        if (init.method === "PUT" && response.ok) {
          const object = url.pathname.split("/storage/v1/object/upload/sign/")[1];
          assert.ok(object, "Storage uploads use only the signed upload endpoint.");
          const unsignedRead = await forward(smokeOrigin + "/storage/v1/object/public/" + object);
          await unsignedRead.body?.cancel();
          assert.ok([400, 401, 403, 404].includes(unsignedRead.status), "The private object cannot be read from an unsigned public URL.");
          checkedPrivateObject = true;
        }
        return response;
      },
    });
    assert.ok(checkedPrivateObject);
    assert.ok(downloadedUrl);
    const deletedObject = await forward(downloadedUrl);
    await deletedObject.body?.cancel();
    assert.ok([400, 404].includes(deletedObject.status), "The previously signed URL can no longer retrieve the deleted object.");
    console.log("Real local Supabase Storage passed: signed upload, checksum finalize, A download, B denied, private bucket and physical deletion.");
    await verifyTutorGrounding({
      endpoint: smokeOrigin + "/functions/v1/files-api", firestoreOrigin: "http://" + firestoreHost, db,
      metadataStore: storage, storageAdapter: localEngine, authVerifier: (token) => getAuth(app).verifyIdToken(token),
      ownerUid: first.localId, otherUid: second.localId, tokenA: a, tokenB: b,
      courseId: uploadArgs.courseId, pdf, storageLabel: "real local Supabase Storage",
      useLocalTextTools: Deno.env.get("UNIFLOW_TUTOR_LOCAL_TEXT_TOOLS") === "1",
      fetchFiles: (input, init) => new URL(input).pathname.startsWith("/functions/v1/files-api/")
        ? localHandler(new Request(input, init)) : forward(input, init),
    });
  }

  console.log("File API Firestore/Auth Emulator passed: concurrent reservations and finalize, signed URL retry, A/B ownership and grant revocation, Rules, provider-safe upload/finalize/download/delete and retries, and orphan cleanup.");
} finally {
  await deleteApp(app);
}
