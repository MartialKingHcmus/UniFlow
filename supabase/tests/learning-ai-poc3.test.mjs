import assert from "node:assert/strict";
import test from "node:test";
import { runTutorPoc3 } from "../functions/learning-ai/poc3.mjs";
import { citation, docRef, qa, selfExplain, source } from "./fixtures/learning-ai-poc3.mjs";

const answer = "Có đường đi giữa mọi cặp đỉnh.";
const simulate = (request, response) => runTutorPoc3(request, {
  source, generate: async () => JSON.stringify(response),
});

test("QA checks one exact excerpt, one unconfirmed excerpt and a page with no extracted text", async () => {
  const result = await simulate(qa, {
    answer,
    citations: [
      { ...citation(1, "ĐỒ THỊ  LIÊN THÔNG".normalize("NFD")), claimSupportStatus: "USER_CONFIRMED_SUPPORTED" },
      citation(2, "Mọi đồ thị là cây."),
      citation(3, "Không có văn bản trích xuất."),
    ],
  });
  assert.equal(result.status, 200);
  assert.equal(result.body.answer, answer);
  assert.deepEqual(result.body.citations.map((item) => item.excerptCheckStatus),
    ["EXCERPT_FOUND", "EXCERPT_NOT_CONFIRMED", "UNVERIFIED_PAGE_MISSING"]);
  assert.ok(result.body.citations.every((item) => item.claimSupportStatus === "UNREVIEWED"));
  assert.deepEqual(result.body.citations.map((item) => item.matchScore), [1, 0, 0]);
});

test("SELF_EXPLAIN validates its feedback schema and sends only selected page text", async () => {
  const feedback = { correct: ["Đúng số cạnh."], missing: [], possibleMisconception: [] };
  const result = await runTutorPoc3(selfExplain, {
    source,
    generate: async ({ pageText }) => {
      assert.deepEqual(pageText, { 2: source.pages[2] });
      return JSON.stringify({ feedback, citations: [citation(2, "n - 1 cạnh")] });
    },
  });
  assert.equal(result.status, 200);
  assert.deepEqual(result.body.feedback, feedback);
  assert.equal((await simulate(selfExplain, { feedback: { correct: "invalid" }, citations: [] })).status, 503);
});

test("rejected input and unavailable versions never invoke the model", async () => {
  const generate = () => assert.fail("model should not run");
  assert.equal((await runTutorPoc3({ ...qa, pageRanges: [{ start: 1, end: 100 }] }, { source, generate })).status, 422);
  assert.equal((await runTutorPoc3({ ...qa, docRef: { ...docRef, versionId: "v2" } }, { source, generate })).status, 403);
});

test("malformed responses and citations outside the approved document version fail schema validation", async () => {
  assert.equal((await runTutorPoc3(qa, { source, generate: async () => "malformed JSON" })).status, 503);
  for (const invalid of [citation(4, answer), { ...citation(1, answer), versionId: "v2" }]) {
    const result = await simulate(qa, { answer, citations: [invalid] });
    assert.equal(result.status, 503);
    assert.deepEqual(result.body.citations, []);
  }
});

test("Gemini 429 returns one manual fallback without retrying the model", async () => {
  let calls = 0;
  const result = await runTutorPoc3(qa, { source, generate: async () => {
    calls++;
    throw Object.assign(new Error("quota"), { status: 429 });
  } });
  assert.equal(calls, 1);
  assert.equal(result.status, 429);
  assert.equal(result.body.error.code, "QUOTA");
  assert.match(result.body.fallbackNote, /PDF.*thủ công/);
});

test("deadline cancels the model request and returns a manual fallback", async () => {
  let signal;
  const result = await runTutorPoc3(qa, { source, timeoutMs: 20, generate: (call) => {
    signal = call.signal;
    return new Promise(() => {});
  } });
  assert.equal(signal.aborted, true);
  assert.equal(result.status, 503);
  assert.match(result.body.fallbackNote, /PDF.*thủ công/);
});

test("untrusted docRef fields are not forwarded and only selected owner text is supplied", async () => {
  const request = {
    ...qa,
    docRef: { ...docRef, ownerUid: "forged-owner", objectPath: "users/other/private.pdf" },
    pageRanges: [{ start: 2, end: 2 }],
  };
  const result = await runTutorPoc3(request, {
    source,
    generate: async (input) => {
      assert.deepEqual(input.docRef, docRef);
      assert.deepEqual(input.pageText, { 2: source.pages[2] });
      assert.deepEqual(Object.keys(input).sort(), ["docRef", "mode", "pageText", "prompt", "signal"]);
      return JSON.stringify({ answer, citations: [citation(2, "n - 1 cạnh")] });
    },
  });
  assert.equal(result.status, 200);
});

test("missing or oversized source text fails closed without invoking a model", async () => {
  let calls = 0;
  const generate = () => { calls++; throw Error("model should not run"); };
  const missing = await runTutorPoc3(qa, { source: { ...docRef, pages: { 1: "  " } }, generate });
  assert.equal(missing.status, 503);
  assert.equal(missing.body.error.code, "AI_UNAVAILABLE");
  assert.match(missing.body.fallbackNote, /PDF.*thủ công/);
  const large = await runTutorPoc3(qa, { source: { ...docRef, pages: { 1: "x".repeat(48_001) } }, generate });
  assert.equal(large.status, 422);
  assert.equal(calls, 0);
});

test("all-unconfirmed citations never surface fabricated QA or self-explanation claims", async () => {
  const invented = "Khẳng định không có trong tài liệu.";
  const result = await simulate(qa, { answer: invented, citations: [citation(1, invented)] });
  assert.equal(result.status, 200);
  assert.notEqual(result.body.answer, invented);
  assert.match(result.body.answer, /Không tìm thấy căn cứ/);
  assert.equal(result.body.citations[0].excerptCheckStatus, "EXCERPT_NOT_CONFIRMED");
  assert.equal(result.body.citations[0].claimSupportStatus, "UNREVIEWED");
  assert.match(result.body.fallbackNote, /PDF.*thủ công/);

  const explanation = await simulate(selfExplain, {
    feedback: { correct: [invented], missing: [], possibleMisconception: [] }, citations: [],
  });
  assert.equal(explanation.status, 200);
  assert.deepEqual(explanation.body.feedback, { correct: [], missing: [], possibleMisconception: [] });
  assert.match(explanation.body.fallbackNote, /PDF.*thủ công/);
});

test("external cancellation aborts the model and keeps the established fallback envelope", async () => {
  const control = new AbortController();
  let signal, abortedAtCancel;
  const pending = runTutorPoc3(qa, {
    source, signal: control.signal, timeoutMs: 5_000,
    generate: (input) => {
      signal = input.signal;
      control.abort();
      abortedAtCancel = signal.aborted;
      return new Promise(() => {});
    },
  });
  const result = await pending;
  assert.equal(abortedAtCancel, true);
  assert.equal(signal.aborted, true);
  assert.deepEqual(result.body.error, { code: "AI_UNAVAILABLE" });
  assert.deepEqual(result.body.citations, []);
  assert.match(result.body.fallbackNote, /PDF.*thủ công/);
});
