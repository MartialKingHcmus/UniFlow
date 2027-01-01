import { createHash } from "node:crypto";
import { BUCKET_NAME, MAX_FILE_SIZE_BYTES } from "../../../supabase/functions/files-api/core.mjs";

const CREATE_ONLY = { "x-goog-if-generation-match": "0" };
const UPLOAD_TTL_MS = 15 * 60 * 1000;
const isMissing = (error) => Number(error?.code) === 404;

export function createCloudStorageAdapter(bucket, {
  now = Date.now,
  sign = async (file, options) => (await file.getSignedUrl(options))[0],
} = {}) {
  function object(logicalBucket, path, generation) {
    if (logicalBucket !== BUCKET_NAME) throw new Error("Unexpected file bucket.");
    return bucket.file(path, generation ? { generation } : undefined);
  }

  return {
    async createSignedUploadUrl(logicalBucket, path, { mimeType, sizeBytes }) {
      const signedUploadUrl = await sign(object(logicalBucket, path), {
        version: "v4",
        action: "write",
        expires: now() + UPLOAD_TTL_MS,
        contentType: mimeType,
        extensionHeaders: CREATE_ONLY,
      }, sizeBytes);
      return { signedUploadUrl, requiredUploadHeaders: { "Content-Type": mimeType, ...CREATE_ONLY } };
    },

    async createSignedDownloadUrl(logicalBucket, path, ttlSeconds) {
      const file = object(logicalBucket, path);
      const [metadata] = await file.getMetadata();
      const signedUrl = await sign(object(logicalBucket, path, metadata.generation), {
        version: "v4",
        action: "read",
        expires: now() + ttlSeconds * 1000,
        queryParams: { generation: String(metadata.generation) },
      });
      return { signedUrl };
    },

    async statObject(logicalBucket, path) {
      const file = object(logicalBucket, path);
      try {
        const [metadata] = await file.getMetadata();
        const declared = Number(metadata.size);
        const mimeType = metadata.contentType?.split(";")[0]?.toLowerCase();
        if (!Number.isSafeInteger(declared) || declared < 0) throw new Error("Invalid object size.");
        if (declared > MAX_FILE_SIZE_BYTES) return { sizeBytes: declared, sha256: null, mimeType };
        const hash = createHash("sha256");
        let sizeBytes = 0;
        const pinned = object(logicalBucket, path, metadata.generation);
        for await (const chunk of pinned.createReadStream({ decompress: false })) {
          sizeBytes += chunk.length;
          if (sizeBytes > MAX_FILE_SIZE_BYTES) return { sizeBytes, sha256: null, mimeType };
          hash.update(chunk);
        }
        return { sizeBytes, sha256: hash.digest("hex"), mimeType };
      } catch (error) {
        if (isMissing(error)) return null;
        throw error;
      }
    },

    async deleteObjects(logicalBucket, paths) {
      for (const path of paths) {
        try {
          await object(logicalBucket, path).delete();
        } catch (error) {
          if (!isMissing(error)) throw error;
        }
      }
    },
  };
}
