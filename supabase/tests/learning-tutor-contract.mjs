import assert from "node:assert/strict";
import { createHash, randomUUID } from "node:crypto";
import { readFile } from "node:fs/promises";
import { createTutorHandler, createTutorPdfReader } from "../functions/learning-ai/tutor-handler.mjs";

const v1Excerpt = "Declarative UI updates automatically when StateFlow emits.";
const v2Excerpt = "UniFlow replacement version 2";
const sha = (bytes) => createHash("sha256").update(bytes).digest("hex");

/** Optional local-only extraction acceptance; installed tools on stdin, no new runtime package. */
async function textTool(command, args, bytes, signal) {
  const child = new Deno.Command(command, {
    args, stdin: "piped", stdout: "piped", stderr: "piped", signal,
  }).spawn();
  const writer = child.stdin.getWriter();
  try {
    await writer.write(bytes);
    await writer.close();
  } finally {
    writer.releaseLock();
  }
  const output = await child.output();
  assert.ok(output.success, "Local PDF text tool failed: " + command);
  return new TextDecoder().decode(output.stdout);
}

async function localExtract({ bytes, pages, signal }) {
  const info = await textTool("pdfinfo", ["-"], bytes, signal);
  const pageCount = Number(info.match(/^Pages:\s+(\d+)\s*$/m)?.[1]);
  assert.ok(Number.isSafeInteger(pageCount) && pageCount > 0);
  const text = {};
  for (const page of pages) {
    signal.throwIfAborted();
    if (page > pageCount) continue;
    text[page] = await textTool("pdftotext", ["-f", String(page), "-l", String(page), "-enc", "UTF-8", "-", "-"], bytes, signal);
  }
  return { pageCount, pages: text };
}

/**
 * Uses real Auth/Firestore emulator and File API. The CI HTTP Storage fixture
 * carries real PDF bytes; the optional separate local stack also reads the
 * bytes from the real private bucket. Model output is always deterministic.
 */
export async function verifyTutorGrounding({
  endpoint, firestoreOrigin, db, metadataStore, storageAdapter, authVerifier,
  ownerUid, otherUid, tokenA, tokenB, courseId, pdf, fetchFiles = fetch,
  storageLabel = "Storage HTTP fixture", useLocalTextTools = false,
}) {
  const firestore = new URL(firestoreOrigin);
  assert.ok(firestore.protocol === "http:" && ["127.0.0.1", "localhost"].includes(firestore.hostname) &&
    firestore.port && firestore.pathname === "/" && !firestore.username && !firestore.password &&
    !firestore.search && !firestore.hash, "Use loopback Auth/Firestore emulators.");
  assert.notEqual(ownerUid, otherUid);
  const replacement = await readFile(new URL("./fixtures/source-note-replacement.pdf", import.meta.url));
  const v1Hash = sha(pdf), v2Hash = sha(replacement);
  assert.notEqual(v1Hash, v2Hash);
  // Known text fixture bound to the actual tracked PDF digests; CI does not
  // claim production PDF extraction. The real-local variant extracts on stdin.
  const fixtureText = new Map([
    [v1Hash, { pageCount: 8, pages: { 2: v1Excerpt, 3: "Chapter 2: Unidirectional Data Flow" } }],
    [v2Hash, { pageCount: 1, pages: { 1: v2Excerpt } }],
  ]);
  const run = randomUUID();
  const headers = (token, key) => ({
    Authorization: "Bearer " + token, "Content-Type": "application/json",
    ...(key ? { "Idempotency-Key": run + "-" + key } : {}),
  });
  async function checked(response, status, code) {
    const body = await response.json();
    assert.equal(response.status, status, code ?? body.error?.code ?? "unexpected status");
    if (code) assert.equal(body.error?.code, code);
    return body;
  }
  async function files(method, route, body, key, status, token = tokenA) {
    return checked(await fetchFiles(endpoint + "/v1/files/" + route, {
      method, headers: headers(token, key), body: JSON.stringify(body), redirect: "error",
    }), status);
  }
  async function reserve(bytes, name, key, extra = {}) {
    return files("POST", "upload-intent", {
      courseId, fileName: name, mimeType: "application/pdf", sizeBytes: bytes.length, sha256: sha(bytes), ...extra,
    }, key, 201);
  }
  async function finalize(intent, bytes, key) {
    const response = await fetchFiles(intent.signedUploadUrl, {
      method: "PUT", headers: { "Content-Type": "application/pdf", "x-upsert": "false" },
      body: bytes, redirect: "error",
    });
    assert.ok(response.ok);
    await response.body?.cancel();
    const ready = await files("POST", "finalize", { intentId: intent.intentId, versionId: intent.versionId }, key, 200);
    assert.equal(ready.status, "READY");
    assert.equal(ready.sha256, sha(bytes));
  }

  const first = await reserve(pdf, "tutor-original.pdf", "v1-reserve");
  assert.equal(first.versionId, "v1");
  const docRef = { docId: first.documentId, versionId: "v1" };
  const ownerDoc = db.doc("users/" + ownerUid + "/documents/" + first.documentId);
  const versionDoc = ownerDoc.collection("versions").doc("v1");
  const qa = { requestId: "tutor-qa", mode: "QA", docRef, pageRanges: [{ start: 2, end: 2 }], question: "What is declarative UI?" };

  const calls = { reads: 0, extracts: 0, model: 0 };
  let actualBytesHash, modelInput, modelDraft, modelError, afterRead, afterExtract, afterModel;
  const readPdf = createTutorPdfReader(storageAdapter, fetchFiles);
  const handler = createTutorHandler({
    authVerifier, metadataStore, timeoutMs: 15_000,
    readPdfBytes: async (context) => {
      calls.reads++;
      const bytes = await readPdf(context);
      actualBytesHash = sha(bytes);
      await afterRead?.();
      return bytes;
    },
    extractPdfPages: async (context) => {
      calls.extracts++;
      const hash = sha(context.bytes);
      const expected = fixtureText.get(hash);
      assert.ok(expected, "Extractor accepts only the exact tracked approved PDF bytes");
      const result = useLocalTextTools ? await localExtract(context) : expected;
      assert.equal(result.pageCount, expected.pageCount);
      // CI fixture deliberately includes an unrelated page: model must still
      // receive ONLY selected pages. Local extraction uses the exact page range.
      await afterExtract?.();
      return result;
    },
    generate: async (input) => {
      calls.model++;
      modelInput = input;
      await afterModel?.();
      if (modelError) throw modelError;
      return JSON.stringify(modelDraft);
    },
  });
  const invoke = (body, token = tokenA) => handler(new Request("https://tutor.example.test/v1/ai/tutor", {
    method: "POST", headers: token ? headers(token) : { "Content-Type": "application/json" }, body: JSON.stringify(body),
  }));
  const citation = (ref, page, excerpt) => ({ ...ref, page, excerpt, claimSupportStatus: "USER_CONFIRMED_SUPPORTED" });
  const qaDraft = (ref, page, excerpt) => ({ answer: "Generated fixture answer", citations: [citation(ref, page, excerpt)] });
  const assertModelInput = (ref, page, excerpt) => {
    assert.deepEqual(modelInput.docRef, ref);
    assert.deepEqual(Object.keys(modelInput).sort(), ["docRef", "mode", "pageText", "prompt", "signal"]);
    assert.deepEqual(Object.keys(modelInput.pageText), [String(page)]);
    assert.ok(modelInput.pageText[page].includes(excerpt));
  };

  // Auth/ACL failures have the same envelope as the current consumer contract
  // and do not even reach private Storage, extraction or model.
  const before = { ...calls };
  await checked(await invoke(qa, null), 401, "UNAUTHENTICATED");
  await checked(await invoke(qa, "malformed-local-token"), 401, "UNAUTHENTICATED");
  await checked(await invoke(qa), 403, "PERMISSION_DENIED"); // not READY
  await checked(await invoke({ ...qa, ownerUid, docRef: { ...docRef, ownerUid } }, tokenB), 403, "PERMISSION_DENIED");
  await checked(await invoke({ ...qa, pageRanges: [2] }), 422, "INVALID_ARGUMENT");
  assert.deepEqual(calls, before);

  await finalize(first, pdf, "v1-finalize");
  const denyBefore = { ...calls };
  await checked(await invoke({ ...qa, docRef: { ...docRef, ownerUid, objectPath: first.objectPath } }, tokenB),
    403, "PERMISSION_DENIED");
  await checked(await invoke({ ...qa, docRef: { ...docRef, versionId: "v999" } }), 403, "PERMISSION_DENIED");
  assert.deepEqual(calls, denyBefore);

  modelDraft = qaDraft(docRef, 2, v1Excerpt);
  const answer = await checked(await invoke({
    ...qa, ownerUid: otherUid, pageText: { 2: "untrusted client context" },
    docRef: { ...docRef, ownerUid: otherUid, objectPath: "users/other/private-file" },
  }), 200);
  assert.equal(actualBytesHash, v1Hash);
  assertModelInput(docRef, 2, v1Excerpt);
  assert.equal(answer.citations[0].excerptCheckStatus, "EXCERPT_FOUND");
  assert.equal(answer.citations[0].claimSupportStatus, "UNREVIEWED");
  assert.equal(answer.citations[0].versionId, "v1");

  modelDraft = { feedback: { correct: ["Uses StateFlow"], missing: ["Explain state"], possibleMisconception: [] },
    citations: [citation(docRef, 2, v1Excerpt)] };
  const feedback = await checked(await invoke({ ...qa, mode: "SELF_EXPLAIN", studentExplanation: "The UI reflects state." }), 200);
  assert.deepEqual(feedback.feedback, modelDraft.feedback);
  assertModelInput(docRef, 2, v1Excerpt);

  // Publish v2 through the same File API after v1; the Tutor must not read
  // currentVersionId implicitly or confuse content/hash/page numbers.
  const latest = await reserve(replacement, "tutor-replacement.pdf", "v2-reserve", {
    documentId: first.documentId, expectedVersion: 1,
  });
  assert.equal(latest.versionId, "v2");
  await finalize(latest, replacement, "v2-finalize");
  assert.equal((await ownerDoc.get()).get("currentVersionId"), "v2");
  modelDraft = qaDraft(docRef, 2, v1Excerpt);
  await checked(await invoke(qa), 200);
  assert.equal(actualBytesHash, v1Hash);
  assertModelInput(docRef, 2, v1Excerpt);
  const latestRef = { ...docRef, versionId: "v2" };
  modelDraft = qaDraft(latestRef, 1, v2Excerpt);
  await checked(await invoke({ ...qa, docRef: latestRef, pageRanges: [{ start: 1, end: 1 }] }), 200);
  assert.equal(actualBytesHash, v2Hash);
  assertModelInput(latestRef, 1, v2Excerpt);
  const prevModel = calls.model;
  await checked(await invoke({ ...qa, docRef: latestRef }), 422, "INVALID_ARGUMENT");
  assert.equal(calls.model, prevModel);

  // A model-provided fake quotation keeps its verification status; no
  // unsupported answer masquerades as grounded. Wrong source/page fails closed.
  modelDraft = qaDraft(docRef, 2, "A made-up quotation.");
  const unsupported = await checked(await invoke(qa), 200);
  assert.match(unsupported.answer, /Không tìm thấy căn cứ/);
  assert.equal(unsupported.citations[0].excerptCheckStatus, "EXCERPT_NOT_CONFIRMED");
  assert.equal(unsupported.citations[0].claimSupportStatus, "UNREVIEWED");
  assert.match(unsupported.fallbackNote, /PDF.*thủ công/);
  for (const draft of [qaDraft(latestRef, 2, v1Excerpt), qaDraft(docRef, 3, "Unidirectional Data Flow")]) {
    modelDraft = draft;
    const invalid = await checked(await invoke(qa), 503, "AI_UNAVAILABLE");
    assert.deepEqual(invalid.citations, []);
    assert.match(invalid.fallbackNote, /thủ công/);
  }

  for (const status of [429, 503]) {
    const beforeModel = calls.model;
    modelError = Object.assign(Error("fixture upstream failure"), { status });
    const fallback = await checked(await invoke(qa), status, status === 429 ? "QUOTA" : "AI_UNAVAILABLE");
    assert.equal(calls.model, beforeModel + 1);
    assert.deepEqual(fallback.citations, []);
    assert.match(fallback.fallbackNote, /PDF.*thủ công/);
  }
  modelError = undefined;
  modelDraft = qaDraft(docRef, 2, v1Excerpt);

  // Server-only emulator metadata mutations simulate corrupted provider/path
  // and source loss during each external boundary. They are not client writes.
  const preTamper = { ...calls };
  await versionDoc.update({ objectPath: latest.objectPath });
  await checked(await invoke(qa), 403, "PERMISSION_DENIED");
  await versionDoc.update({ objectPath: first.objectPath, provider: "FIREBASE_STORAGE" });
  await checked(await invoke(qa), 403, "PERMISSION_DENIED");
  await versionDoc.update({ provider: "SUPABASE" });
  assert.deepEqual(calls, preTamper);

  afterRead = () => ownerDoc.update({ status: "DELETING" });
  const readRace = { ...calls };
  await checked(await invoke(qa), 403, "PERMISSION_DENIED");
  assert.equal(calls.reads, readRace.reads + 1);
  assert.equal(calls.extracts, readRace.extracts);
  assert.equal(calls.model, readRace.model);
  afterRead = undefined;
  await ownerDoc.update({ status: "READY" });

  afterExtract = () => versionDoc.update({ status: "DELETING" });
  const extractRace = { ...calls };
  await checked(await invoke(qa), 403, "PERMISSION_DENIED");
  assert.equal(calls.model, extractRace.model);
  afterExtract = undefined;
  await versionDoc.update({ status: "READY" });

  afterModel = () => versionDoc.update({ status: "DELETING" });
  const modelRace = calls.model;
  const deniedDraft = await checked(await invoke(qa), 403, "PERMISSION_DENIED");
  assert.deepEqual(deniedDraft, { error: { code: "PERMISSION_DENIED" } });
  assert.equal(calls.model, modelRace + 1);
  afterModel = undefined;
  await versionDoc.update({ status: "READY" });

  // The current Rules do not support tutorSessions or note promotion metadata.
  // Do not silently create history with Admin or bypass the producer review.
  const session = await fetch(firestore.origin + "/v1/projects/demo-uniflow/databases/(default)/documents/users/" +
    ownerUid + "/tutorSessions/" + run, {
    method: "PATCH", headers: headers(tokenA), body: JSON.stringify({ fields: { ownerUid: { stringValue: ownerUid } } }),
  });
  assert.equal(session.status, 403);
  await session.body?.cancel();

  const root = "projects/demo-uniflow/databases/(default)/documents";
  const notePath = "users/" + ownerUid + "/notes/" + run;
  const string = (value) => ({ stringValue: value });
  const noteFields = {
    ownerUid: string(ownerUid), courseId: string(courseId), docId: string(first.documentId),
    sourceVersionId: string("v1"), pageNumber: { integerValue: "2" },
    title: string("Local Tutor promotion proposal"), body: string("Manual review required"), topic: string(""),
    status: string("UNRESOLVED"), version: { integerValue: "1" },
    fromTutorSessionId: string(run),
  };
  const promoted = await fetch(firestore.origin + "/v1/" + root + ":commit", {
    method: "POST", headers: headers(tokenA),
    body: JSON.stringify({ writes: [{
      update: { name: root + "/" + notePath, fields: noteFields },
      currentDocument: { exists: false },
      updateTransforms: ["createdAt", "updatedAt"].map((fieldPath) => ({ fieldPath, setToServerValue: "REQUEST_TIME" })),
    }] }),
  });
  assert.equal(promoted.status, 403, "Current Notes Rules reject unapproved Tutor promotion metadata");
  await promoted.body?.cancel();
  assert.equal((await db.doc(notePath).get()).exists, false);

  const parentVersion = (await ownerDoc.get()).get("version");
  await files("DELETE", first.documentId, { expectedVersion: parentVersion }, "delete", 202);
  assert.equal((await ownerDoc.get()).get("status"), "DELETED");
  const finalCalls = { ...calls };
  await checked(await invoke(qa), 403, "PERMISSION_DENIED");
  await checked(await invoke(qa, tokenB), 403, "PERMISSION_DENIED");
  assert.deepEqual(calls, finalCalls);

  console.log("PASS Tutor grounding: " + storageLabel + ", " +
    (useLocalTextTools ? "actual local PDF text tools" : "digest-bound extraction fixture") +
    ", Auth/Firestore real A/B, pinned v1/v2 bytes, selected scope, unreviewed claims, fallback, source recheck; no model/key/Cloud/session writes");
}
