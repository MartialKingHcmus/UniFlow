import assert from "node:assert/strict";
import { createHash, randomUUID } from "node:crypto";

const project = "demo-uniflow";
const endpoint = "http://127.0.0.1:5001/" + project + "/us-central1/firebaseFilesPoc";
const authHost = process.env.FIREBASE_AUTH_EMULATOR_HOST;
const firestoreHost = process.env.FIRESTORE_EMULATOR_HOST;
const storageHost = process.env.FIREBASE_STORAGE_EMULATOR_HOST;
for (const host of [authHost, firestoreHost, storageHost]) {
  assert.match(host ?? "", /^(127\.0\.0\.1|localhost):\d+$/, "Use the dedicated loopback emulators.");
}
const identity = `http://${authHost}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-local-only`;
const firestore = `http://${firestoreHost}/v1/projects/${project}/databases/(default)/documents`;
const storage = `http://${storageHost}/v0/b/${project}.appspot.com/o`;
const run = randomUUID();

function bearer(account) {
  return { Authorization: "Bearer " + account.idToken };
}

async function signUp(label) {
  const response = await fetch(identity, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email: `${label}-${run}@example.test`, password: randomUUID(), returnSecureToken: true }),
  });
  assert.equal(response.status, 200, "Create a disposable Auth Emulator account.");
  return response.json();
}

async function request(route, account, body, key, expected, method = "POST") {
  const headers = { "Content-Type": "application/json", ...(account && bearer(account)) };
  if (key) headers["Idempotency-Key"] = run + "-" + key;
  const response = await fetch(endpoint + "/v1/files/" + route, {
    method, headers, body: JSON.stringify(body), redirect: "error", signal: AbortSignal.timeout(30_000),
  });
  const result = await response.json();
  assert.equal(response.status, expected, route + ": " + (result.error?.code ?? response.status));
  return result;
}

async function transfer(url, options) {
  const target = new URL(url);
  assert.equal(target.origin, "http://127.0.0.1:5001", "PoC grant must stay on loopback.");
  assert.ok(target.pathname.startsWith(new URL(endpoint).pathname + "/_poc-storage/"));
  return fetch(target, { ...options, redirect: "error", signal: AbortSignal.timeout(30_000) });
}

const a = await signUp("owner");
const b = await signUp("other");
const first = Buffer.from("Firebase File API PoC version 1");
const second = Buffer.from("Firebase File API PoC version 2");
const mimeType = "text/plain";
const draft = (bytes) => ({
  courseId: "algorithm-course",
  fileName: "lecture.txt",
  mimeType,
  sizeBytes: bytes.length,
  sha256: createHash("sha256").update(bytes).digest("hex"),
});

await request("upload-intent", null, draft(first), "unauthenticated", 401);
const v1 = await request("upload-intent", a, draft(first), "intent-v1", 201);
const replay = await request("upload-intent", a, draft(first), "intent-v1", 201);
assert.equal(replay.documentId, v1.documentId);
assert.equal(replay.versionId, "v1");
assert.equal(replay.intentId, v1.intentId);
assert.deepEqual(v1.requiredUploadHeaders, {
  "Content-Type": "text/plain", "x-goog-if-generation-match": "0",
});
const finish = (version) => ({ intentId: version.intentId, versionId: version.versionId });
assert.equal((await request("finalize", a, finish(v1), "finalize-v1", 409)).error.code, "OBJECT_MISSING");
assert.equal((await request("finalize", b, finish(v1), "forbidden-finalize", 403)).error.code, "PERMISSION_DENIED");

const docRef = `${firestore}/users/${a.localId}/documents/${v1.documentId}`;
const clientOverride = await fetch(docRef + "?updateMask.fieldPaths=status", {
  method: "PATCH", headers: { ...bearer(a), "Content-Type": "application/json" },
  body: JSON.stringify({ fields: { status: { stringValue: "READY" } } }),
});
assert.equal(clientOverride.status, 403, "The owner cannot forge a server-managed READY state.");
await clientOverride.body?.cancel();

const put = (grant, data) => transfer(grant.signedUploadUrl, {
  method: "PUT", body: data, headers: grant.requiredUploadHeaders,
});
assert.equal((await put(v1, first)).status, 200);
assert.equal((await put(v1, Buffer.alloc(first.length, 65))).status, 412, "A signed create cannot overwrite a version.");
assert.equal((await put(replay, first)).status, 412, "A replayed intent cannot overwrite its object.");
const finalized = await request("finalize", a, finish(v1), "finalize-v1", 200);
assert.deepEqual(await request("finalize", a, finish(v1), "finalize-v1", 200), finalized);
assert.equal(finalized.sha256, draft(first).sha256);

const directPath = storage + "/" + encodeURIComponent(v1.objectPath) + "?alt=media";
const direct = await fetch(directPath, { headers: bearer(a) });
assert.equal(direct.status, 403, "Raw object reads stay behind File API even for the owner.");
await direct.body?.cancel();

const v2 = await request("upload-intent", a, {
  ...draft(second), documentId: v1.documentId, expectedVersion: 1,
}, "intent-v2", 201);
assert.equal(v2.versionId, "v2");
assert.equal((await put(v2, second)).status, 200);
await request("finalize", a, finish(v2), "finalize-v2", 200);
const metadata = await fetch(docRef, { headers: bearer(a) });
assert.equal(metadata.status, 200);
const { fields } = await metadata.json();
assert.equal(fields.provider.stringValue, "FIREBASE_STORAGE");
assert.equal(fields.currentVersionId.stringValue, "v2");

const pinned = { documentId: v1.documentId, versionId: "v1", purpose: "READ" };
const signedOld = await request("download-url", a, pinned, null, 200);
const readOld = await transfer(signedOld.signedUrl);
assert.equal(readOld.status, 200);
assert.deepEqual(Buffer.from(await readOld.arrayBuffer()), first);
const signedLatest = await request("download-url", a, { documentId: v1.documentId, purpose: "READ" }, null, 200);
const readLatest = await transfer(signedLatest.signedUrl);
assert.equal(readLatest.status, 200);
assert.deepEqual(Buffer.from(await readLatest.arrayBuffer()), second);
await request("download-url", b, pinned, null, 403);

const mutation = { expectedVersion: Number(fields.version.integerValue) };
await request(v1.documentId, b, mutation, "denied-delete", 403, "DELETE");
const deleted = await request(v1.documentId, a, mutation, "delete", 202, "DELETE");
assert.deepEqual(await request(v1.documentId, a, mutation, "delete", 202, "DELETE"), deleted);
assert.equal((await request("download-url", a, pinned, null, 410)).error.code, "GONE");
assert.equal((await transfer(signedOld.signedUrl)).status, 404, "Delete removes v1 bytes from the emulator.");
assert.equal((await transfer(signedLatest.signedUrl)).status, 404, "Delete removes v2 bytes from the emulator.");
console.log("PASS Firebase File API PoC: Auth, Storage, Firestore and Functions emulators. Retry, A/B access, pinned versions and physical deletion verified.");
