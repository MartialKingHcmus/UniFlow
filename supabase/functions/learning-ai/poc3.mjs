const MAX_PAGES = 12;
const MAX_CITATIONS = 12;
const SAFE_ID = /^[A-Za-z0-9_-]{1,128}$/;
const FALLBACK_NOTE = "Mở PDF để đối chiếu nguồn và tạo ghi chú thủ công.";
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
    if (!range || typeof range !== "object") return null;
    const { start, end } = range;
    if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || start < 1 ||
        end < start || end - start >= MAX_PAGES) return null;
    for (let page = start; page <= end; page++) pages.add(page);
    if (pages.size > MAX_PAGES) return null;
  }
  return pages;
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
      excerptCheckStatus: found ? statuses.found : validText(source, Number.MAX_SAFE_INTEGER) ? statuses.absent : statuses.missing,
      claimSupportStatus: "UNREVIEWED",
    };
  });
  if (mode === "QA") {
    if (!validText(draft.answer, 8000)) throw new Error("Invalid answer");
    return { answer: draft.answer.trim(), citations };
  }
  const feedback = {};
  for (const key of ["correct", "missing", "possibleMisconception"]) {
    const category = draft.feedback?.[key];
    if (!Array.isArray(category) || category.length > 20 || !category.every((text) => validText(text, 1000))) {
      throw new Error("Invalid feedback");
    }
    feedback[key] = category.map((text) => text.trim());
  }
  return { feedback, citations };
}

/** Run against an authorized fixture snapshot. The caller supplies a model adapter. */
export async function runTutorPoc3(request, { source, generate, timeoutMs = 8000 }) {
  const { mode, docRef, pageRanges, question, studentExplanation } = request ?? {};
  const pages = selectedPages(pageRanges);
  const prompt = mode === "QA" ? question : studentExplanation;
  if (!pages || !["QA", "SELF_EXPLAIN"].includes(mode) || !validText(prompt, 4000) ||
      typeof docRef?.docId !== "string" || !SAFE_ID.test(docRef.docId) ||
      typeof docRef.versionId !== "string" || !SAFE_ID.test(docRef.versionId)) {
    return { status: 422, body: { error: { code: "INVALID_ARGUMENT" } } };
  }
  if (source?.docId !== docRef.docId || source.versionId !== docRef.versionId) {
    return { status: 403, body: { error: { code: "PERMISSION_DENIED" } } };
  }

  const pageText = new Map([...pages].flatMap((page) =>
    typeof source.pages[page] === "string" ? [[page, source.pages[page]]] : []));
  const controller = new AbortController();
  const timeout = Math.min(Math.max(timeoutMs, 1), 15000);
  let timer;
  const deadline = new Promise((_, reject) => {
    timer = setTimeout(() => {
      reject(new Error("Tutor request timed out"));
      controller.abort();
    }, timeout);
  });
  try {
    const raw = await Promise.race([
      deadline,
      generate({ mode, docRef, prompt: prompt.trim(), pageText: Object.fromEntries(pageText), signal: controller.signal }),
    ]);
    return { status: 200, body: modelOutput(raw, mode, docRef, pages, pageText) };
  } catch (error) {
    const quota = error?.status === 429;
    return {
      status: quota ? 429 : 503,
      body: { error: { code: quota ? "QUOTA" : "AI_UNAVAILABLE" }, citations: [], fallbackNote: FALLBACK_NOTE },
    };
  } finally {
    clearTimeout(timer);
  }
}
