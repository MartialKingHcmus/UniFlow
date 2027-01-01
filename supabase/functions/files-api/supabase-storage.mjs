import { createHash } from "node:crypto";
import { MAX_FILE_SIZE_BYTES } from "./core.mjs";

export function createSupabaseStorageAdapter(baseUrl, secret, fetchImpl = fetch) {
  const origin = new URL(baseUrl);
  if (origin.protocol !== "https:" || origin.username || origin.password || !secret) {
    throw new Error("Private storage requires HTTPS and a server credential.");
  }
  const base = origin.origin;
  const headers = { apikey: secret, Authorization: `Bearer ${secret}` };
  const objectKey = (bucket, path) => [bucket, ...path.split("/")].map(encodeURIComponent).join("/");

  async function request(path, init) {
    return await fetchImpl(`${base}/storage/v1/${path}`, {
      ...init,
      redirect: "error",
      signal: AbortSignal.timeout(30000),
      headers: { ...headers, ...init?.headers },
    });
  }

  function signedUrl(rawUrl) {
    if (typeof rawUrl !== "string" || !rawUrl) throw new Error("Storage did not return a signed URL.");
    const path = rawUrl.startsWith("/object/") ? "/storage/v1" + rawUrl : rawUrl;
    const url = new URL(path, base);
    if (url.origin !== base || !url.pathname.startsWith("/storage/v1/object/") || !url.searchParams.get("token")) {
      throw new Error("Storage returned an invalid signed URL.");
    }
    return url.href;
  }

  return {
    async createSignedUploadUrl(bucket, objectPath) {
      const response = await request(`object/upload/sign/${objectKey(bucket, objectPath)}`, {
        method: "POST", headers: { "x-upsert": "false" },
      });
      if (!response.ok) {
        await response.body?.cancel();
        throw new Error("Storage could not sign the upload.");
      }
      const data = await response.json();
      return { signedUploadUrl: signedUrl(data.url) };
    },

    async createSignedDownloadUrl(bucket, objectPath, ttlSec) {
      const response = await request(`object/sign/${objectKey(bucket, objectPath)}`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ expiresIn: ttlSec }),
      });
      if (!response.ok) {
        await response.body?.cancel();
        throw new Error("Storage could not sign the download.");
      }
      const data = await response.json();
      return { signedUrl: signedUrl(data.signedURL) };
    },

    async statObject(bucket, objectPath) {
      const response = await request(`object/authenticated/${objectKey(bucket, objectPath)}`);
      if (!response.ok) {
        const error = await response.json().catch(() => null);
        if (response.status === 404 || String(error?.statusCode) === "404") return null;
        throw new Error("Storage could not read the uploaded file.");
      }
      if (!response.body) throw new Error("Storage returned a missing body.");
      const declared = response.headers.get("content-length");
      if (declared && Number(declared) > MAX_FILE_SIZE_BYTES) {
        await response.body.cancel();
        return { sizeBytes: Number(declared), sha256: null };
      }
      const reader = response.body.getReader();
      const hash = createHash("sha256");
      let sizeBytes = 0;
      try {
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          sizeBytes += value.byteLength;
          if (sizeBytes > MAX_FILE_SIZE_BYTES) {
            await reader.cancel();
            return { sizeBytes, sha256: null };
          }
          hash.update(value);
        }
      } finally {
        reader.releaseLock();
      }
      return {
        sizeBytes,
        sha256: hash.digest("hex"),
        mimeType: response.headers.get("content-type")?.split(";")[0].trim().toLowerCase() ?? null,
      };
    },

    async deleteObjects(bucket, objectPaths) {
      for (let offset = 0; offset < objectPaths.length; offset += 100) {
        const response = await request("object/" + encodeURIComponent(bucket), {
          method: "DELETE", headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ prefixes: objectPaths.slice(offset, offset + 100) }),
        });
        const ok = response.ok;
        await response.body?.cancel();
        if (!ok) throw new Error("Private storage could not delete the files.");
      }
    },
  };
}
