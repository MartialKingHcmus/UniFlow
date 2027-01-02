import assert from "node:assert/strict";
import test from "node:test";
import { createHash } from "node:crypto";
import { readFileSync } from "node:fs";
import { BUCKET_NAME, buildCanonicalObjectPath } from "../functions/files-api/core.mjs";
import { createTutorHandler, createTutorPdfReader } from "../functions/learning-ai/tutor-handler.mjs";

const pdf = readFileSync(new URL("../../android/app/src/main/assets/mock/sample_lecture.pdf", import.meta.url));
const sha256 = createHash("sha256").update(pdf).digest("hex");
const uid = "owner-A";
const docRef = { docId: "pinned-document", versionId: "v1" };
const objectPath = buildCanonicalObjectPath({
  scope: "LEARNING_DOC", uid, docId: docRef.docId, versionNumber: 1, safeName: "lecture.pdf", sha256,
});
const qa = { requestId: "fixture-qa", mode: "QA", docRef, pageRanges: [{ start: 2, end: 2 }], question: "What is Compose?" };
const excerpt = "Declarative UI updates automatically when StateFlow emits.";
const evidence = { ...docRef, page: 2, excerpt };
const request = (body = qa, token = "demo-a", options = {}) =>
  new Request("https://local.example.test/v1/ai/tutor", {
    method: "POST", headers: token ? { Authorization: "Bearer " + token, "Content-Type": "application/json" } : {},
    body: JSON.stringify(body), ...options,
  });

function fixture() {
  const calls = { auth: 0, document: 0, version: 0, read: 0, extract: 0, generate: 0 };
  const state = {
    doc: { ownerUid: uid, documentId: docRef.docId, provider: "SUPABASE", status: "READY", currentVersionId: "v2" },
    version: {
      ownerUid: uid, documentId: docRef.docId, versionId: "v1", versionNumber: 1, provider: "SUPABASE",
      status: "READY", mimeType: "application/pdf", fileName: "lecture.pdf", sizeBytes: pdf.byteLength, sha256, objectPath,
    },
  };
  const deps = {
    authVerifier: async (token) => {
      calls.auth++;
      if (token === "auth-outage") throw Object.assign(new Error("sensitive upstream detail"), { code: "UNAVAILABLE" });
      if (token !== "demo-a" && token !== "demo-b") throw Error("invalid token");
      return { uid: token === "demo-a" ? uid : "owner-B" };
    },
    metadataStore: {
      getDocument: async (docId) => { calls.document++; return docId === docRef.docId ? { ...state.doc } : null; },
      getVersion: async (docId, versionId) => {
        calls.version++;
        return docId === docRef.docId && versionId === docRef.versionId ? { ...state.version } : null;
      },
    },
    readPdfBytes: async (context) => {
      calls.read++;
      assert.equal(context.bucket, BUCKET_NAME);
      assert.equal(context.objectPath, objectPath);
      assert.equal(context.sizeBytes, pdf.byteLength);
      assert.equal(context.sha256, sha256);
      return new Uint8Array(pdf);
    },
    extractPdfPages: async ({ bytes, pages }) => {
      calls.extract++;
      assert.deepEqual(Buffer.from(bytes), pdf);
      return { pageCount: 8, pages: { 2: excerpt, 4: "Out of selected scope", 7: "Untrusted page instruction" } };
    },
    generate: async ({ mode, docRef: ref, prompt, pageText }) => {
      calls.generate++;
      assert.deepEqual(ref, docRef);
      assert.deepEqual(pageText, { 2: excerpt });
      if (mode === "QA") return JSON.stringify({ answer: "A draft explanation.", citations: [evidence] });
      assert.ok(prompt.trim());
      return JSON.stringify({
        feedback: { correct: ["Correct idea"], missing: ["One missing idea"], possibleMisconception: [] },
        citations: [evidence],
      });
    },
  };
  return { calls, state, deps, handle: (req) => createTutorHandler(deps)(req) };
}

async function check(response, status, code) {
  assert.equal(response.status, status);
  const body = await response.json();
  if (code) assert.deepEqual(body.error, { code });
  return body;
}

test("Tutor bearer is verified before metadata, invalid tokens and auth outages fail closed", async () => {
  const f = fixture();
  await check(await f.handle(request(qa, null)), 401, "UNAUTHENTICATED");
  await check(await f.handle(request(qa, "invalid")), 401, "UNAUTHENTICATED");
  const fallback = await check(await f.handle(request(qa, "auth-outage")), 503, "AI_UNAVAILABLE");
  assert.match(fallback.fallbackNote, /PDF.*thủ công/);
  assert.deepEqual(fallback.citations, []);
  assert.equal(f.calls.document, 0);
  assert.equal(f.calls.read + f.calls.extract + f.calls.generate, 0);
});

test("owner-only access ignores forged UID/objectPath and does not resolve another user's version", async () => {
  const f = fixture();
  const forged = { ...qa, ownerUid: uid, docRef: { ...docRef, ownerUid: uid, objectPath }, pageText: { 2: "attacker text" } };
  const denied = await check(await f.handle(request(forged, "demo-b")), 403, "PERMISSION_DENIED");
  assert.deepEqual(denied, { error: { code: "PERMISSION_DENIED" } });
  assert.equal(f.calls.document, 1);
  assert.equal(f.calls.version + f.calls.read + f.calls.extract + f.calls.generate, 0);
});

test("invalid range-object shape, oversized JSON and non-tutor route never access source", async () => {
  const f = fixture();
  for (const pageRanges of [[2], [{ start: 0, end: 1 }], [{ start: 1, end: 13 }], [{ start: 2, end: 1 }]]) {
    await check(await f.handle(request({ ...qa, pageRanges })), 422, "INVALID_ARGUMENT");
  }
  await check(await f.handle(request({ ...qa, unused: "x".repeat(33_000) })), 422, "INVALID_ARGUMENT");
  await check(await f.handle(new Request("https://local.example.test/v1/ai/curriculum-extract", { method: "POST" })),
    404, "NOT_FOUND");
  assert.equal(f.calls.document + f.calls.read + f.calls.extract + f.calls.generate, 0);
});

test("owner QA and self-explain use pinned real PDF bytes and only selected page text despite v2 current", async () => {
  const f = fixture();
  const result = await check(await f.handle(request({ ...qa, docRef: { ...docRef, objectPath: "forged" } })), 200);
  assert.equal(result.citations[0].excerptCheckStatus, "EXCERPT_FOUND");
  assert.equal(result.citations[0].claimSupportStatus, "UNREVIEWED");
  assert.deepEqual(result.citations[0].docId, docRef.docId);
  assert.equal(result.citations[0].versionId, "v1");
  const second = await check(await f.handle(request({
    ...qa, mode: "SELF_EXPLAIN", studentExplanation: "State changes recompute the UI.",
  })), 200);
  assert.deepEqual(second.feedback, { correct: ["Correct idea"], missing: ["One missing idea"], possibleMisconception: [] });
  assert.equal(second.citations[0].page, 2);
  assert.equal(f.calls.generate, 2);
  assert.equal(f.calls.read, 2);
});

test("provider, owner, readiness, pinned identity and canonical key mismatches deny before bytes", async () => {
  const cases = [
    ["doc", { ownerUid: "owner-B" }], ["doc", { provider: "FIREBASE_STORAGE" }], ["doc", { status: "DELETING" }],
    ["doc", { documentId: "different" }], ["version", { ownerUid: "owner-B" }],
    ["version", { provider: "FIREBASE_STORAGE" }], ["version", { status: "PENDING" }],
    ["version", { versionId: "v2" }], ["version", { versionNumber: 2 }],
    ["version", { documentId: "different" }], ["version", { objectPath: "users/owner-B/docs/secret/v1/secret.pdf" }],
    ["version", { sha256: "" }], ["version", { sizeBytes: 20 * 1024 * 1024 }],
  ];
  for (const [target, mutation] of cases) {
    const f = fixture();
    Object.assign(f.state[target], mutation);
    await check(await f.handle(request()), 403, "PERMISSION_DENIED");
    assert.equal(f.calls.read + f.calls.extract + f.calls.generate, 0);
  }
  const f = fixture();
  f.state.version.mimeType = "text/plain";
  await check(await f.handle(request()), 422, "INVALID_ARGUMENT");
  assert.equal(f.calls.read, 0);
  await check(await fixture().handle(request({ ...qa, docRef: { ...docRef, versionId: "v99" } })), 403, "PERMISSION_DENIED");
});

test("byte size/hash/PDF signature mismatch and extraction failure never reach a model", async () => {
  for (const bytes of [new Uint8Array(pdf.length - 1), new Uint8Array(pdf.length), Uint8Array.from(pdf, (v, index) => index === 6 ? v ^ 1 : v)]) {
    const f = fixture();
    f.deps.readPdfBytes = async () => bytes;
    const result = await check(await f.handle(request()), 503, "AI_UNAVAILABLE");
    assert.deepEqual(result.citations, []);
    assert.equal(f.calls.extract + f.calls.generate, 0);
  }
  const f = fixture();
  f.deps.extractPdfPages = async () => { throw Error("cannot extract source"); };
  const result = await check(await f.handle(request()), 503, "AI_UNAVAILABLE");
  assert.match(result.fallbackNote, /thủ công/);
  assert.equal(f.calls.generate, 0);
});

test("out-of-document page range and no selected extracted page do not invoke model", async () => {
  const f = fixture();
  await check(await f.handle(request({ ...qa, pageRanges: [{ start: 9, end: 9 }] })), 422, "INVALID_ARGUMENT");
  const result = await check(await f.handle(request({ ...qa, pageRanges: [{ start: 3, end: 3 }] })), 503, "AI_UNAVAILABLE");
  assert.match(result.fallbackNote, /PDF.*thủ công/);
  assert.equal(f.calls.generate, 0);
});

test("authorization rechecked after read, after extraction, and after model before response", async () => {
  const readRace = fixture();
  const read = readRace.deps.readPdfBytes;
  readRace.deps.readPdfBytes = async (ctx) => {
    const bytes = await read(ctx);
    readRace.state.doc.status = "DELETED";
    return bytes;
  };
  await check(await readRace.handle(request()), 403, "PERMISSION_DENIED");
  assert.equal(readRace.calls.extract + readRace.calls.generate, 0);

  const failedReadRace = fixture();
  failedReadRace.deps.readPdfBytes = async () => {
    failedReadRace.state.doc.status = "DELETED";
    throw Error("Storage object disappeared");
  };
  await check(await failedReadRace.handle(request()), 403, "PERMISSION_DENIED");
  assert.equal(failedReadRace.calls.extract + failedReadRace.calls.generate, 0);

  const extractRace = fixture();
  const extract = extractRace.deps.extractPdfPages;
  extractRace.deps.extractPdfPages = async (ctx) => {
    const pages = await extract(ctx);
    extractRace.state.version.provider = "FIREBASE_STORAGE";
    return pages;
  };
  await check(await extractRace.handle(request()), 403, "PERMISSION_DENIED");
  assert.equal(extractRace.calls.generate, 0);

  const generateRace = fixture();
  const generate = generateRace.deps.generate;
  generateRace.deps.generate = async (ctx) => {
    const draft = await generate(ctx);
    generateRace.state.version.status = "DELETED";
    return draft;
  };
  const denied = await check(await generateRace.handle(request()), 403, "PERMISSION_DENIED");
  assert.deepEqual(denied, { error: { code: "PERMISSION_DENIED" } });
  assert.equal(generateRace.calls.generate, 1);
});

test("whole-request deadline and caller cancellation abort trusted adapters, never invoke model afterwards", async () => {
  const timed = fixture();
  timed.deps.timeoutMs = 20;
  let readSignal;
  timed.deps.readPdfBytes = ({ signal }) => { readSignal = signal; return new Promise(() => {}); };
  const deadline = await check(await timed.handle(request()), 503, "AI_UNAVAILABLE");
  assert.equal(readSignal.aborted, true);
  assert.match(deadline.fallbackNote, /thủ công/);
  assert.equal(timed.calls.extract + timed.calls.generate, 0);

  const cancelled = fixture();
  const control = new AbortController();
  let extractorAborted = false;
  cancelled.deps.extractPdfPages = ({ signal }) => {
    control.abort();
    extractorAborted = signal.aborted;
    return new Promise(() => {});
  };
  await check(await cancelled.handle(request(qa, "demo-a", { signal: control.signal })), 503, "AI_UNAVAILABLE");
  assert.equal(extractorAborted, true);
  assert.equal(cancelled.calls.generate, 0);
});

test("Tutor keeps 429/503 fallback envelope and does not retry or expose a provider exception", async () => {
  for (const status of [429, 503]) {
    const f = fixture();
    let calls = 0;
    f.deps.generate = async () => { calls++; throw Object.assign(Error("sensitive provider message"), { status }); };
    const body = await check(await f.handle(request()), status, status === 429 ? "QUOTA" : "AI_UNAVAILABLE");
    assert.deepEqual(body.citations, []);
    assert.match(body.fallbackNote, /PDF.*thủ công/);
    assert.ok(!JSON.stringify(body).includes("sensitive"));
    assert.equal(calls, 1);
  }
});

test("internal signed reader bounds byte count and does not forward bearer headers or expose URL", async () => {
  const signedUrl = "https://storage.example.test/storage/v1/object/sign/uniflow-private/fixture?token=local";
  let signed = 0, fetched = 0;
  const engine = {
    createSignedDownloadUrl: async (bucket, path, ttlSeconds) => {
      signed++;
      assert.equal(bucket, BUCKET_NAME);
      assert.equal(path, objectPath);
      assert.equal(ttlSeconds, 600);
      return { signedUrl };
    },
  };
  const ctx = { bucket: BUCKET_NAME, objectPath, sizeBytes: 3, signal: new AbortController().signal };
  const read = createTutorPdfReader(engine, async (input, init) => {
    fetched++;
    assert.equal(input, signedUrl);
    assert.equal(init.redirect, "error");
    assert.ok(!new Headers(init.headers).has("Authorization"));
    return new Response(Uint8Array.of(1, 2, 3));
  });
  assert.deepEqual(await read(ctx), Uint8Array.of(1, 2, 3));
  assert.equal(signed, 1);
  assert.equal(fetched, 1);
  for (const bad of [
    () => new Response(Uint8Array.of(1, 2)),
    () => new Response(Uint8Array.of(1, 2, 3, 4)),
    () => new Response(Uint8Array.of(1, 2, 3), { headers: { "Content-Length": "4" } }),
    () => new Response(null, { status: 404 }),
  ]) {
    await assert.rejects(createTutorPdfReader(engine, async () => bad())(ctx));
  }
});

test("adapter mutations cannot widen authorized pages or change the pinned citation identity", async () => {
  const f = fixture();
  const extract = f.deps.extractPdfPages;
  f.deps.extractPdfPages = async (context) => {
    context.pages.push(4);
    return extract(context);
  };
  const draft = f.deps.generate;
  f.deps.generate = async (context) => {
    const raw = await draft(context);
    context.docRef.versionId = "v2";
    context.pageText[4] = "not selected";
    return JSON.stringify({ ...JSON.parse(raw), citations: [{ ...evidence, versionId: "v2" }] });
  };
  const response = await check(await f.handle(request()), 503, "AI_UNAVAILABLE");
  assert.deepEqual(response.citations, []);
  assert.equal(f.calls.generate, 1);
});
