import assert from "node:assert/strict";
import { createHash, randomUUID } from "node:crypto";
import { readFile } from "node:fs/promises";

// Shared by the File API CI suite (Storage HTTP fixture) and the real-local-Storage
// runner. All note CRUD requests use Firebase ID tokens against the actual Rules.
export async function verifySourceNoteLifecycle({
  endpoint, firestoreOrigin, ownerUid, otherUid, tokenA, tokenB, courseId, pdf, fetchFiles = fetch,
}) {
  const firestore = new URL(firestoreOrigin);
  assert.ok(firestore.protocol === "http:" && ["127.0.0.1", "localhost"].includes(firestore.hostname) &&
    firestore.port && firestore.pathname === "/" && !firestore.username && !firestore.password &&
    !firestore.search && !firestore.hash, "Use a loopback Firestore Emulator.");
  assert.notEqual(ownerUid, otherUid);
  assert.ok(tokenA && tokenB && tokenA !== tokenB);
  const root = "projects/demo-uniflow/databases/(default)/documents";
  const firestoreBase = firestore.origin + "/v1/" + root;
  const runId = randomUUID();
  const notePath = `users/${ownerUid}/notes/${runId}`;
  const notePathB = `users/${otherUid}/notes/${runId}`;
  const string = (stringValue) => ({ stringValue });
  const integer = (value) => ({ integerValue: String(value) });
  const headers = (token) => ({ Authorization: "Bearer " + token, "Content-Type": "application/json" });

  async function checked(response, status, label) {
    const body = await response.json().catch(() => ({}));
    assert.equal(response.status, status, label + (body.error?.status ? ": " + body.error.status : ""));
    return body;
  }

  async function api(method, path, data, key, status, token = tokenA) {
    return checked(await fetchFiles(endpoint + "/v1/files/" + path, {
      method, headers: { ...headers(token), ...(key ? { "Idempotency-Key": runId + "-" + key } : {}) },
      body: JSON.stringify(data), redirect: "error",
    }), status, method + " " + path);
  }

  async function readNote(path, token, status) {
    const response = await fetch(firestoreBase + "/" + path, { headers: headers(token) });
    return (await checked(response, status, "Read source note")).fields;
  }

  async function writeNote(path, fields, token, status, create = false) {
    const write = {
      update: { name: root + "/" + path, fields },
      currentDocument: { exists: !create },
      ...(create ? {} : { updateMask: { fieldPaths: Object.keys(fields) } }),
      updateTransforms: (create ? ["createdAt", "updatedAt"] : ["updatedAt"]).map((fieldPath) =>
        ({ fieldPath, setToServerValue: "REQUEST_TIME" })),
    };
    await checked(await fetch(firestoreBase + ":commit", {
      method: "POST", headers: headers(token), body: JSON.stringify({ writes: [write] }),
    }), status, create ? "Create source note" : "Update source note");
  }

  async function deleteNote(token, status) {
    await checked(await fetch(firestoreBase + "/" + notePath, { method: "DELETE", headers: headers(token) }),
      status, "Delete source note");
  }

  const metadata = {
    courseId, fileName: "note-source.pdf", mimeType: "application/pdf", sizeBytes: pdf.length,
    sha256: createHash("sha256").update(pdf).digest("hex"),
  };
  const replacementPdf = await readFile(new URL("./fixtures/source-note-replacement.pdf", import.meta.url));
  const replacementMetadata = { ...metadata, fileName: "note-source-v2.pdf", sizeBytes: replacementPdf.length,
    sha256: createHash("sha256").update(replacementPdf).digest("hex") };
  assert.notEqual(replacementMetadata.sha256, metadata.sha256, "Version fixtures must differ in bytes");
  const intent = await api("POST", "upload-intent", metadata, "reserve", 201);
  assert.equal(intent.versionId, "v1");
  const note = {
    ownerUid: string(ownerUid), courseId: string(courseId), title: string("Pinned source"), topic: string(""),
    body: string("Read this page"), status: string("UNRESOLVED"), docId: string(intent.documentId),
    sourceVersionId: string(intent.versionId), pageNumber: integer(2), version: integer(1),
  };
  // A cannot anchor a not-yet-ready version. A valid source is required even for the owner.
  await writeNote(notePath, note, tokenA, 403, true);

  async function uploadAndFinalize(upload, key, content, expected) {
    const sent = await fetchFiles(upload.signedUploadUrl, {
      method: "PUT", headers: { "Content-Type": metadata.mimeType, "x-upsert": "false" },
      body: content, redirect: "error",
    });
    await sent.body?.cancel();
    assert.ok(sent.ok, "Signed PDF upload");
    const ready = await api("POST", "finalize", { intentId: upload.intentId, versionId: upload.versionId },
      key, 200);
    assert.equal(ready.status, "READY");
    assert.equal(ready.sha256, expected.sha256);
  }

  await uploadAndFinalize(intent, "finalize", pdf, metadata);
  await writeNote(notePath, { ...note, sourceVersionId: string("v999") }, tokenA, 403, true);
  await writeNote(notePath, { ...note, courseId: string(courseId + "-other") }, tokenA, 403, true);
  await writeNote(notePath, { ...note, pageNumber: integer(0) }, tokenA, 403, true);
  await writeNote(notePath, note, tokenB, 403, true);
  // Even on B's own path and with B as owner, B cannot anchor A's document.
  await writeNote(notePathB, { ...note, ownerUid: string(otherUid) }, tokenB, 403, true);
  await writeNote(notePath, note, tokenA, 200, true);
  const saved = await readNote(notePath, tokenA, 200);
  assert.equal(saved.sourceVersionId.stringValue, "v1");
  assert.equal(saved.pageNumber.integerValue, "2");

  const edit = { body: string("Revised notes"), status: string("CLARIFIED"), topic: string("Graphs"), version: integer(2) };
  await readNote(notePath, tokenB, 403);
  await writeNote(notePath, edit, tokenB, 403);
  await deleteNote(tokenB, 403);
  const denied = await api("POST", "download-url", { documentId: intent.documentId, versionId: "v1" },
    null, 403, tokenB);
  assert.equal(denied.error.code, "PERMISSION_DENIED");

  const latest = await api("POST", "upload-intent", {
    ...replacementMetadata, documentId: intent.documentId, expectedVersion: 1,
  }, "replace-reserve", 201);
  assert.equal(latest.versionId, "v2");
  await uploadAndFinalize(latest, "replace-finalize", replacementPdf, replacementMetadata);

  // v2 is real and READY; a client still cannot repoint the existing note.
  for (const change of [
    { sourceVersionId: string("v2") },
    { pageNumber: integer(1) },
    { docId: string("other-document") },
    { courseId: string(courseId + "-other") },
  ]) {
    await writeNote(notePath, { ...edit, ...change }, tokenA, 403);
  }
  await writeNote(notePath, { ...edit, version: integer(1) }, tokenA, 403);
  assert.deepEqual(await readNote(notePath, tokenA, 200), saved, "Denied mutations must not alter the note");

  await writeNote(notePath, edit, tokenA, 200);
  const updated = await readNote(notePath, tokenA, 200);
  assert.equal(updated.version.integerValue, "2");
  assert.equal(updated.status.stringValue, "CLARIFIED");
  assert.equal(updated.body.stringValue, "Revised notes");
  assert.equal(updated.topic.stringValue, "Graphs");
  for (const field of ["docId", "sourceVersionId", "pageNumber", "courseId", "ownerUid", "createdAt"]) {
    assert.deepEqual(updated[field], saved[field], "Owner edit preserves " + field);
  }

  const current = await api("POST", "download-url", { documentId: intent.documentId }, null, 200);
  assert.match(new URL(current.signedUrl).pathname, /\/v2\/[^/]+_note-source-v2\.pdf$/);
  const currentBytes = await fetchFiles(current.signedUrl, { method: "GET", redirect: "error" });
  assert.ok(currentBytes.ok, "Read replacement PDF");
  const actualReplacement = new Uint8Array(await currentBytes.arrayBuffer());
  assert.deepEqual(actualReplacement, new Uint8Array(replacementPdf));
  const pinned = await api("POST", "download-url", { documentId: intent.documentId, versionId: "v1" }, null, 200);
  assert.match(new URL(pinned.signedUrl).pathname, /\/v1\/[^/]+_note-source\.pdf$/);
  const fetched = await fetchFiles(pinned.signedUrl, { method: "GET", redirect: "error" });
  assert.ok(fetched.ok, "Read pinned PDF");
  const actualPinned = new Uint8Array(await fetched.arrayBuffer());
  assert.deepEqual(actualPinned, new Uint8Array(pdf));
  assert.notDeepEqual(actualPinned, actualReplacement, "Pinned PDF v1 differs from replacement v2");

  // A source note is not a deletion-blocking pack/submission reference.
  await api("DELETE", intent.documentId, { expectedVersion: 2 }, "delete-source", 202);
  const gone = await api("POST", "download-url", { documentId: intent.documentId, versionId: "v1" }, null, 410);
  assert.equal(gone.error.code, "GONE");
  assert.deepEqual(await readNote(notePath, tokenA, 200), updated, "Deleting the source must keep the note");
  await writeNote(notePath, { ...edit, body: string("Source removed"), version: integer(3) }, tokenA, 200);
  await writeNote(notePath + "-new", note, tokenA, 403, true);
  await deleteNote(tokenA, 200);
  await readNote(notePath, tokenA, 404);
  console.log("PASS source-note lifecycle: A/B Rules CRUD, immutable anchor and optimistic version, pinned PDF v1 after v2 with distinct SHA-256 and bytes, source deletion retains note");
}
