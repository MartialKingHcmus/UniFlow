const MAX_PAGES = 12;
const MAX_CITATIONS = 12;
const MAX_SOURCE_CHARS = 48_000;
const SAFE_ID = /^[A-Za-z0-9_-]{1,128}$/;
const FALLBACK_NOTE = "Mở PDF để đối chiếu nguồn và tạo ghi chú thủ công.";
const NO_EVIDENCE = "Không tìm thấy căn cứ trong phạm vi đã chọn.";
const statuses = Object.freeze({
  found: "EXCERPT_FOUND",
  absent: "EXCERPT_NOT_CONFIRMED",
  missing: "UNVERIFIED_PAGE_MISSING",
});

function validText(value, max) {
  return typeof value === "string" && value.trim().length > 0 && value.length <= max;
}

function normalize(value) {
  return value.normalize("NFC").toLocaleLowerCase("vi").replace(/\s+/gu, " ").trim();
}

function selectedPages(ranges) {
  if (!Array.isArray(ranges) || ranges.length < 1 || ranges.length > MAX_PAGES) return null;
  const pages = new Set();
  for (const range of ranges) {
    if (!range || typeof range !== "object" || Array.isArray(range)) return null;
    const { start, end } = range;
    if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || start < 1 ||
        end < start || end - start >= MAX_PAGES) return null;
    for (let page = start; page <= end; page++) pages.add(page);
    if (pages.size > MAX_PAGES) return null;
  }
  return [...pages].sort((a, b) => a - b);
}

/** Preserve the existing range-object request shape; discard client-supplied UID/path/metadata. */
export function parseTutorRequest(request) {
  const { mode, docRef, pageRanges, question, studentExplanation } = request ?? {};
  const pages = selectedPages(pageRanges);
  const prompt = mode === "QA" ? question : studentExplanation;
  if (!pages || !["QA", "SELF_EXPLAIN"].includes(mode) || !validText(prompt, 4000) ||
      typeof docRef?.docId !== "string" || !SAFE_ID.test(docRef.docId) ||
      typeof docRef.versionId !== "string" || !SAFE_ID.test(docRef.versionId)) return null;
  return { mode, docRef: { docId: docRef.docId, versionId: docRef.versionId }, pages, prompt: prompt.trim() };
}

export function tutorError(status, code) {
  return { status, body: { error: { code } } };
}

export function tutorFallback(error) {
  const quota = error?.status === 429;
  return {
    status: quota ? 429 : 503,
    body: { error: { code: quota ? "QUOTA" : "AI_UNAVAILABLE" }, citations: [], fallbackNote: FALLBACK_NOTE },
  };
}

/** A deadline and parent cancellation cover the entire operation, even if an adapter stalls. */
export async function withTutorDeadline(work, { timeoutMs = 8000, signal } = {}) {
  const controller = new AbortController();
  const abort = () => controller.abort();
  if (signal?.aborted) abort();
  else signal?.addEventListener("abort", abort, { once: true });
  const delay = Number.isFinite(timeoutMs) ? Math.min(Math.max(timeoutMs, 1), 15000) : 8000;
  let timer;
  try {
    controller.signal.throwIfAborted();
    const stopped = new Promise((_, reject) => {
      controller.signal.addEventListener("abort", () => reject(new Error("Tutor request cancelled or timed out")), { once: true });
    });
    timer = setTimeout(abort, delay);
    return await Promise.race([stopped, Promise.resolve().then(() => {
      controller.signal.throwIfAborted();
      return work(controller.signal);
    })]);
  } finally {
    clearTimeout(timer);
    signal?.removeEventListener("abort", abort);
  }
}

function selectPageText(source, pages) {
  const pageText = new Map();
  if (!source.pages || typeof source.pages !== "object" || Array.isArray(source.pages)) return pageText;
  let chars = 0;
  for (const page of pages) {
    const text = Object.hasOwn(source.pages, page) ? source.pages[page] : null;
    if (typeof text !== "string" || !text.trim()) continue;
    chars += text.length;
    if (chars > MAX_SOURCE_CHARS) return null;
    pageText.set(page, text);
  }
  return pageText;
}

function modelOutput(raw, mode, docRef, allowedPages, pageText) {
  if (typeof raw !== "string" || raw.length > 64_000) throw new Error("Invalid model output");
  const draft = JSON.parse(raw);
  if (!Array.isArray(draft?.citations) || draft.citations.length > MAX_CITATIONS) throw new Error("Invalid citations");
  const citations = draft.citations.map((citation) => {
    const { page, excerpt } = citation ?? {};
    if (!allowedPages.has(page) || !validText(excerpt, 1500)) throw new Error("Invalid citation source");
    if (citation.docId !== docRef.docId || citation.versionId !== docRef.versionId) {
      throw new Error("Citation refers to a different version");
    }
    const source = pageText.get(page);
    const found = typeof source === "string" && normalize(source).includes(normalize(excerpt));
    return {
      docId: docRef.docId, versionId: docRef.versionId, page, excerpt: excerpt.trim(),
      matchScore: found ? 1 : 0,
      excerptCheckStatus: found ? statuses.found : validText(source, MAX_SOURCE_CHARS) ? statuses.absent : statuses.missing,
      claimSupportStatus: "UNREVIEWED",
    };
  });
  const hasExcerpt = citations.some((citation) => citation.excerptCheckStatus === statuses.found);
  // A matching excerpt does not prove the claim. When no excerpt is found,
  // preserve the individual verification statuses but do not surface the draft as grounded feedback.
  const fallback = hasExcerpt ? {} : { fallbackNote: FALLBACK_NOTE };
  if (mode === "QA") {
    if (!validText(draft.answer, 8000)) throw new Error("Invalid answer");
    return { answer: hasExcerpt ? draft.answer.trim() : NO_EVIDENCE, citations, ...fallback };
  }
  const feedback = {};
  for (const key of ["correct", "missing", "possibleMisconception"]) {
    const category = draft.feedback?.[key];
    if (!Array.isArray(category) || category.length > 20 || !category.every((text) => validText(text, 1000))) {
      throw new Error("Invalid feedback");
    }
    feedback[key] = hasExcerpt ? category.map((text) => text.trim()) : [];
  }
  return { feedback, citations, ...fallback };
}

/** Run against an authorized source snapshot. The caller supplies a model adapter. */
export async function runTutorPoc3(request, { source, generate, timeoutMs = 8000, signal }) {
  const input = parseTutorRequest(request);
  if (!input) return tutorError(422, "INVALID_ARGUMENT");
  const { mode, docRef, pages, prompt } = input;
  if (source?.docId !== docRef.docId || source.versionId !== docRef.versionId) {
    return tutorError(403, "PERMISSION_DENIED");
  }
  const pageText = selectPageText(source, pages);
  if (!pageText) return tutorError(422, "INVALID_ARGUMENT");
  if (pageText.size === 0) return tutorFallback();
  try {
    return await withTutorDeadline(async (requestSignal) => {
      const raw = await generate({
        mode, docRef: { ...docRef }, prompt, pageText: Object.fromEntries(pageText), signal: requestSignal,
      });
      requestSignal.throwIfAborted();
      return { status: 200, body: modelOutput(raw, mode, docRef, new Set(pages), pageText) };
    }, { timeoutMs, signal });
  } catch (error) {
    return tutorFallback(error);
  }
}
