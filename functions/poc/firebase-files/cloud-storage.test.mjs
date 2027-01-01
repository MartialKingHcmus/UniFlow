import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { Readable } from "node:stream";
import test from "node:test";
import { BUCKET_NAME, MAX_FILE_SIZE_BYTES } from "../../../supabase/functions/files-api/core.mjs";
import { createCloudStorageAdapter } from "./cloud-storage.mjs";

test("GCS upload requests a V4 create-only grant and returns the signed headers", async () => {
  let request;
  const file = { getSignedUrl: async (options) => {
    request = options;
    return ["https://storage.googleapis.com/fixture/object"];
  } };
  const adapter = createCloudStorageAdapter({ file: () => file }, { now: () => 1000 });
  const grant = await adapter.createSignedUploadUrl(BUCKET_NAME, "object", { mimeType: "text/plain", sizeBytes: 6 });
  assert.equal(request.version, "v4");
  assert.equal(request.action, "write");
  assert.equal(request.contentType, "text/plain");
  assert.equal(request.extensionHeaders["x-goog-if-generation-match"], "0");
  assert.equal(grant.requiredUploadHeaders["x-goog-if-generation-match"], "0");
  assert.equal(grant.requiredUploadHeaders["Content-Type"], "text/plain");
  assert.equal(request.expires, 901000);
});

test("GCS stat hashes raw bytes from the same object generation as its metadata", async () => {
  const file = {
    getMetadata: async () => [{ generation: "1234", size: "6", contentType: "text/plain; charset=utf-8" }],
    createReadStream: () => assert.fail("unversioned bytes must never be used"),
  };
  const pinned = { createReadStream: (options) => {
    assert.deepEqual(options, { decompress: false });
    return Readable.from([Buffer.from("abc"), Buffer.from("def")]);
  } };
  const adapter = createCloudStorageAdapter({ file: (_, options) => {
    if (!options) return file;
    assert.equal(options.generation, "1234");
    return pinned;
  } });
  const stat = await adapter.statObject(BUCKET_NAME, "object");
  assert.deepEqual(stat, {
    sizeBytes: 6, mimeType: "text/plain", sha256: createHash("sha256").update("abcdef").digest("hex"),
  });
});

test("oversized objects are rejected before reading bytes and deletes tolerate missing objects", async () => {
  const file = {
    getMetadata: async () => [{ size: String(MAX_FILE_SIZE_BYTES + 1), contentType: "text/plain" }],
    createReadStream: () => assert.fail("oversized content must not be streamed"),
    delete: async () => { throw Object.assign(new Error("missing"), { code: 404 }); },
  };
  const adapter = createCloudStorageAdapter({ file: () => file });
  const stat = await adapter.statObject(BUCKET_NAME, "object");
  assert.equal(stat.sizeBytes, MAX_FILE_SIZE_BYTES + 1);
  assert.equal(stat.sha256, null);
  await adapter.deleteObjects(BUCKET_NAME, ["object"]);
  await assert.rejects(adapter.statObject("unexpected-bucket", "object"), /Unexpected file bucket/);
});
