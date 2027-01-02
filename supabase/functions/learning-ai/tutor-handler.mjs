import { createHash } from "node:crypto";
import { BUCKET_NAME, DEFAULT_SIGNED_URL_TTL_SECONDS, MAX_FILE_SIZE_BYTES, buildCanonicalObjectPath } from "../files-api/core.mjs";
import { parseTutorRequest, runTutorPoc3, tutorError, tutorFallback, withTutorDeadline } from "./poc3.mjs";

const MAX_REQUEST_BYTES = 32_768;
const SAFE_ID = /^[A-Za-z0-9_-]{1,128}$/;
const SHA256 = /^[a-f0-9]{64}$/;

class TutorBoundaryError extends Error {
  constructor(status, code) {
    super(code);
    this.status = status;
    this.code = code;
  }
}

function denied() {
  throw new TutorBoundaryError(403, "PERMISSION_DENIED");
}

function invalid() {
  throw new TutorBoundaryError(422, "INVALID_ARGUMENT");
}

/** Read at most the local PoC request limit; never trust Content-Length alone. */
async function readJson(request, signal) {
  const declared = request.headers.get("content-length");
  if (declared && Number(declared) > MAX_REQUEST_BYTES) invalid();
  if (!request.body) invalid();
  const reader = request.body.getReader();
  const abort = () => { reader.cancel().catch(() => {}); };
  signal.addEventListener("abort", abort, { once: true });
  try {
    const chunks = [];
    let size = 0;
    while (true) {
      signal.throwIfAborted();
      const { done, value } = await reader.read();
      signal.throwIfAborted();
      if (done) break;
      size += value.byteLength;
      if (size > MAX_REQUEST_BYTES) {
        await reader.cancel();
        invalid();
      }
      chunks.push(value);
    }
    const bytes = new Uint8Array(size);
    let offset = 0;
    for (const chunk of chunks) {
      bytes.set(chunk, offset);
      offset += chunk.byteLength;
    }
    try {
      return JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(bytes));
    } catch {
      invalid();
    }
  } finally {
    signal.removeEventListener("abort", abort);
    reader.releaseLock();
  }
}

/**
 * Owner-only local Tutor context. The File API store already resolves a docId
 * using its canonical owner locator and rejects a foreign provider. Check the
 * exact historical version and reconstruct its canonical path before any bytes
 * are requested; a client cannot provide a Storage key or an owner UID.
 */
async function resolveOwnerVersion(metadataStore, uid, docRef, signal) {
  signal.throwIfAborted();
  const doc = await metadataStore.getDocument(docRef.docId);
  signal.throwIfAborted();
  if (doc?.ownerUid !== uid || doc.documentId !== docRef.docId || doc.provider !== "SUPABASE" ||
      doc.status !== "READY") denied();
  const version = await metadataStore.getVersion(docRef.docId, docRef.versionId);
  signal.throwIfAborted();
  if (version?.ownerUid !== uid || version.documentId !== docRef.docId || version.versionId !== docRef.versionId ||
      version.provider !== "SUPABASE" || version.status !== "READY" ||
      !Number.isSafeInteger(version.versionNumber) || version.versionNumber < 1 ||
      "v" + version.versionNumber !== docRef.versionId) denied();
  if (version.mimeType !== "application/pdf") invalid();
  if (!Number.isSafeInteger(version.sizeBytes) || version.sizeBytes < 1 || version.sizeBytes > MAX_FILE_SIZE_BYTES ||
      !SHA256.test(version.sha256)) denied();

  let expectedPath;
  try {
    expectedPath = buildCanonicalObjectPath({
      scope: "LEARNING_DOC", uid, docId: docRef.docId, versionNumber: version.versionNumber,
      safeName: version.fileName, sha256: version.sha256,
    });
  } catch {
    denied();
  }
  if (version.objectPath !== expectedPath) denied();
  return {
    uid, docId: docRef.docId, versionId: docRef.versionId,
    objectPath: expectedPath, sizeBytes: version.sizeBytes, sha256: version.sha256,
  };
}

async function recheckOwnerVersion(metadataStore, snapshot, signal) {
  let current;
  try {
    current = await resolveOwnerVersion(metadataStore, snapshot.uid, snapshot, signal);
  } catch (error) {
    if (error instanceof TutorBoundaryError) denied();
    throw error;
  }
  // Do not compare currentVersionId: a newly published v2 must not break a
  // still-READY, immutable v1 that the learner explicitly chose.
  if (Object.keys(snapshot).some((key) => current[key] !== snapshot[key])) denied();
}


async function withSourceRecheck(metadataStore, snapshot, signal, work) {
  let value;
  try {
    value = await work();
  } catch (error) {
    signal.throwIfAborted();
    // If a read/extractor failed because access changed, deny rather than
    // presenting a retryable service error with a link to a removed source.
    await recheckOwnerVersion(metadataStore, snapshot, signal);
    throw error;
  }
  signal.throwIfAborted();
  await recheckOwnerVersion(metadataStore, snapshot, signal);
  return value;
}

/**
 * Trusted server adapter reusing File API's signed-download storage adapter.
 * The URL is used only for this bounded byte read, never passed to a model or client.
 */
export function createTutorPdfReader(storageAdapter, fetchSigned = fetch) {
  return async ({ bucket, objectPath, sizeBytes, signal }) => {
    if (bucket !== BUCKET_NAME || !Number.isSafeInteger(sizeBytes) || sizeBytes < 1 ||
        sizeBytes > MAX_FILE_SIZE_BYTES) throw Error("Invalid trusted PDF metadata");
    signal.throwIfAborted();
    const { signedUrl } = await storageAdapter.createSignedDownloadUrl(bucket, objectPath, DEFAULT_SIGNED_URL_TTL_SECONDS);
    signal.throwIfAborted();
    const response = await fetchSigned(signedUrl, { redirect: "error", signal });
    signal.throwIfAborted();
    if (!response.ok || !response.body) {
      await response.body?.cancel();
      throw Error("Private PDF unavailable");
    }
    const declared = response.headers.get("content-length");
    if (declared && Number(declared) !== sizeBytes) {
      await response.body.cancel();
      throw Error("Private PDF size changed");
    }
    const reader = response.body.getReader();
    const abort = () => { reader.cancel().catch(() => {}); };
    signal.addEventListener("abort", abort, { once: true });
    try {
      const bytes = new Uint8Array(sizeBytes);
      let offset = 0;
      while (true) {
        signal.throwIfAborted();
        const { done, value } = await reader.read();
        signal.throwIfAborted();
        if (done) break;
        if (value.byteLength > sizeBytes - offset) {
          await reader.cancel();
          throw Error("Private PDF size changed");
        }
        bytes.set(value, offset);
        offset += value.byteLength;
      }
      if (offset !== sizeBytes) throw Error("Private PDF incomplete");
      return bytes;
    } finally {
      signal.removeEventListener("abort", abort);
      reader.releaseLock();
    }
  };
}

/**
 * Local, injectable Feature 08 boundary. No Supabase Edge entrypoint, Gemini
 * credential, production extractor, history writes or model cache is wired here.
 * The caller must provide trusted server-only adapters (not data from a client):
 * readPdfBytes receives a canonical key and must return bounded Uint8Array;
 * extractPdfPages receives validated bytes and explicit page numbers and returns
 * { pageCount, pages }. generate receives ONLY the selected text and prompt.
 */
export function createTutorHandler({ authVerifier, metadataStore, readPdfBytes, extractPdfPages, generate, timeoutMs = 8000 }) {
  return async function handleTutor(request) {
    if (request.method !== "POST" || new URL(request.url).pathname !== "/v1/ai/tutor") {
      const error = tutorError(404, "NOT_FOUND");
      return Response.json(error.body, { status: error.status });
    }

    let result;
    try {
      result = await withTutorDeadline(async (signal) => {
        const bearer = request.headers.get("authorization")?.match(/^Bearer\s+(\S+)$/i)?.[1];
        if (!bearer) return tutorError(401, "UNAUTHENTICATED");
        let user;
        try {
          user = await authVerifier(bearer);
        } catch (error) {
          signal.throwIfAborted();
          return error?.code === "UNAVAILABLE" ? tutorFallback() : tutorError(401, "UNAUTHENTICATED");
        }
        signal.throwIfAborted();
        if (typeof user?.uid !== "string" || !SAFE_ID.test(user.uid)) return tutorError(401, "UNAUTHENTICATED");

        const body = await readJson(request, signal);
        const input = parseTutorRequest(body);
        if (!input) return tutorError(422, "INVALID_ARGUMENT");
        const snapshot = await resolveOwnerVersion(metadataStore, user.uid, input.docRef, signal);

        const bytes = await withSourceRecheck(metadataStore, snapshot, signal, () => readPdfBytes({
          bucket: BUCKET_NAME, objectPath: snapshot.objectPath, sizeBytes: snapshot.sizeBytes,
          sha256: snapshot.sha256, signal,
        }));
        if (!(bytes instanceof Uint8Array) || bytes.byteLength !== snapshot.sizeBytes ||
            new TextDecoder().decode(bytes.subarray(0, 5)) !== "%PDF-" ||
            createHash("sha256").update(bytes).digest("hex") !== snapshot.sha256) {
          return tutorFallback();
        }
        const extracted = await withSourceRecheck(metadataStore, snapshot, signal, () =>
          extractPdfPages({ bytes, pages: [...input.pages], signal }));
        if (!Number.isSafeInteger(extracted?.pageCount) || extracted.pageCount < 1 ||
            !extracted.pages || typeof extracted.pages !== "object" || Array.isArray(extracted.pages)) {
          return tutorFallback();
        }
        if (input.pages.some((page) => page > extracted.pageCount)) return tutorError(422, "INVALID_ARGUMENT");
        // Even a trusted extractor may return extra pages. They cannot be sent
        // to the model or used to validate a citation outside the chosen range.
        const source = {
          ...input.docRef,
          pages: Object.fromEntries(input.pages.flatMap((page) =>
            Object.hasOwn(extracted.pages, page) && typeof extracted.pages[page] === "string"
              ? [[page, extracted.pages[page]]] : [])),
        };
        // Do not release text after access/provider changes during Storage or
        // extraction; do not return a result if the source changed during generation.
        const draft = await runTutorPoc3(body, { source, generate, timeoutMs, signal });
        signal.throwIfAborted();
        await recheckOwnerVersion(metadataStore, snapshot, signal);
        return draft;
      }, { timeoutMs, signal: request.signal });
    } catch (error) {
      result = error instanceof TutorBoundaryError ? tutorError(error.status, error.code) : tutorFallback(error);
    }
    return Response.json(result.body, { status: result.status });
  };
}
