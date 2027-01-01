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
