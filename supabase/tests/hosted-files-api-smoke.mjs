import assert from "node:assert/strict";
import { createHash, randomUUID } from "node:crypto";
import { pathToFileURL } from "node:url";

const PREFIX = "/functions/v1/files-api";
const STORAGE_ROUTE = "/storage/v1/object/";

export async function verifyHostedFilesApi({ endpoint, tokenA, tokenB, fetchImpl = fetch }) {
  if (!endpoint) throw new Error("UNIFLOW_POC_EDGE_URL is required.");
  const edge = new URL(endpoint);
  if (edge.protocol !== "https:" || edge.username || edge.password || edge.search || edge.hash ||
      edge.pathname.replace(/\/$/, "") !== PREFIX) {
    throw new Error("UNIFLOW_POC_EDGE_URL must be the HTTPS files-api endpoint for the authorized PoC project.");
  }
  if (!tokenA || !tokenB || tokenA === tokenB) throw new Error("Two distinct Firebase test ID tokens are required.");

  async function request(method, route, token, body, requestId, status) {
    const headers = { Authorization: `Bearer ${token}`, "Content-Type": "application/json" };
    if (requestId) headers["Idempotency-Key"] = requestId;
    const response = await fetchImpl(edge.origin + PREFIX + "/v1/" + route, {
      method, headers, body: JSON.stringify(body), redirect: "error", signal: AbortSignal.timeout(30000),
    });
    if (response.status !== status) {
      await response.body?.cancel();
      throw new Error(`${method} ${route.split("/").slice(0, 2).join("/")} returned ${response.status}, expected ${status}.`);
    }
    return await response.json();
  }

  function storageUrl(value) {
    const url = new URL(value);
    if (url.origin !== edge.origin || url.username || url.password ||
        !url.pathname.startsWith(STORAGE_ROUTE) || !url.searchParams.get("token")) {
      throw new Error("The function returned an unexpected storage URL.");
    }
    return url;
  }

  const runId = randomUUID();
  const sample = Buffer.from("UniFlow PoC smoke " + runId, "utf8");
  const sha256 = createHash("sha256").update(sample).digest("hex");
  const contentType = "text/plain";
  const upload = await request("POST", "files/upload-intent", tokenA, {
    scope: "LEARNING_DOC", fileName: `poc-${runId}.txt`,
    mimeType: contentType, sizeBytes: sample.byteLength, sha256,
  }, runId + "-upload", 201);
  assert.match(upload.documentId, /^doc_[a-f0-9]{32}$/, "expected a newly allocated PoC document");
  const finalize = { intentId: upload.intentId, versionId: upload.versionId };
  const download = { documentId: upload.documentId, versionId: upload.versionId, purpose: "READ" };
  let primaryError;
  try {
    const sent = await fetchImpl(storageUrl(upload.signedUploadUrl), {
      method: "PUT", body: sample, headers: { "Content-Type": contentType, "Cache-Control": "private, no-store" },
      redirect: "error", signal: AbortSignal.timeout(30000),
    });
    await sent.body?.cancel();
    if (!sent.ok) throw new Error(`Signed Supabase upload returned ${sent.status}.`);

    const deniedFinalize = await request("POST", "files/finalize", tokenB, finalize, runId + "-b-finalize", 403);
    assert.equal(deniedFinalize.error?.code, "PERMISSION_DENIED");
    const ready = await request("POST", "files/finalize", tokenA, finalize, runId + "-finalize", 200);
    assert.equal(ready.status, "READY");
    assert.equal(ready.sha256, sha256);

    const signed = await request("POST", "files/download-url", tokenA, download, null, 200);
    const found = await fetchImpl(storageUrl(signed.signedUrl), { redirect: "error", signal: AbortSignal.timeout(30000) });
    if (!found.ok) {
      await found.body?.cancel();
      throw new Error("The authorized download failed.");
    }
    assert.deepEqual(Buffer.from(await found.arrayBuffer()), sample);
    const denied = await request("POST", "files/download-url", tokenB, download, null, 403);
    assert.equal(denied.error?.code, "PERMISSION_DENIED");
  } catch (error) {
    primaryError = error;
  }

  try {
    await request("DELETE", "files/" + upload.documentId, tokenA, { expectedVersion: 1 }, runId + "-delete", 202);
    await request("POST", "files/download-url", tokenA, download, null, 410);
  } catch (error) {
    if (primaryError) throw new Error(`${primaryError.message} Cleanup also failed: ${error.message}`);
    throw error;
  }
  if (primaryError) throw primaryError;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  try {
    await verifyHostedFilesApi({
      endpoint: process.env.UNIFLOW_POC_EDGE_URL,
      tokenA: process.env.UNIFLOW_POC_FIREBASE_TOKEN_A,
      tokenB: process.env.UNIFLOW_POC_FIREBASE_TOKEN_B,
    });
    console.log("Hosted PoC 1 API passed: A upload/finalize/download, B denied, fixture deleted.");
  } catch (error) {
    console.error(`Hosted PoC 1 API smoke failed: ${error.message}`);
    process.exitCode = 1;
  }
}
