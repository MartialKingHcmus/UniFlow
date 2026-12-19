import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";
import { MAX_PROJECT_FILE_BYTES } from "./_shared/project/fileValidation.ts";

/** Service-role credentials stay in this server. No signed/public URLs are issued. */
export class PrivateStorage {
  constructor(private base: string, private secret: string) {
    const url = new URL(base);
    if (url.protocol !== "https:" && !(Deno.env.get("UNIFLOW_LOCAL_TEST") === "true" &&
        url.protocol === "http:" && ["localhost", "127.0.0.1", "kong"].includes(url.hostname))) {
      throw new Error("Storage requires HTTPS");
    }
    if (!secret) throw new Error("Storage server credentials missing");
  }
  private async request(path: string, init: RequestInit = {}) {
    return await fetch(`${this.base.replace(/\/$/, "")}/storage/v1/${path}`, {
      ...init, redirect: "error", signal: AbortSignal.timeout(60000),
      headers: { apikey: this.secret, Authorization: `Bearer ${this.secret}`, ...init.headers },
    });
  }
  private path(path: string) { return `project-files/${path.split("/").map(encodeURIComponent).join("/")}`; }
  async put(path: string, mime: string, bytes: Uint8Array) {
    const response = await this.request(`object/${this.path(path)}`, { method: "POST",
      headers: { "Content-Type": mime, "x-upsert": "false", "Cache-Control": "private, no-store" }, body: new Uint8Array(bytes).buffer });
    if (response.ok) { await response.body?.cancel(); return; }
    // The API may report a duplicate as HTTP 400 or 409. Never blindly overwrite.
    const error = await response.json().catch(() => ({}));
    if (["409", "Duplicate"].includes(String(error.statusCode)) || response.status === 409) return;
    throw new HttpsError("unavailable", "File storage is unavailable");
  }
  async get(path: string): Promise<Uint8Array<ArrayBuffer>> {
    const response = await this.request(`object/authenticated/${this.path(path)}`);
    if (!response.ok) {
      const error = await response.json().catch(() => ({}));
      if (response.status === 404 || String(error.statusCode) === "404") throw new HttpsError("not-found", "File upload has not completed");
      throw new HttpsError("unavailable", "File storage is unavailable");
    }
    return await boundedBody(response, MAX_PROJECT_FILE_BYTES - 1);
  }
  async remove(path: string) {
    const response = await this.request("object/project-files", { method: "DELETE",
      headers: { "Content-Type": "application/json" }, body: JSON.stringify({ prefixes: [path] }) });
    if (!response.ok) { await response.body?.cancel(); throw new HttpsError("unavailable", "File deletion is unavailable"); }
    await response.body?.cancel();
  }
}

export async function boundedBody(source: Pick<Request | Response, "body" | "headers">, max: number) {
  const declared = source.headers.get("content-length");
  if (declared != null && (!/^\d+$/.test(declared) || Number(declared) > max)) {
    await source.body?.cancel(); throw new HttpsError("invalid-argument", "File is too large");
  }
  if (!source.body) throw new HttpsError("invalid-argument", "Missing file");
  const reader = source.body.getReader(), chunks: Uint8Array[] = []; let size = 0;
  try {
    while (true) {
      const { done, value } = await reader.read(); if (done) break;
      size += value.length;
      if (size > max) throw new HttpsError("invalid-argument", "File is too large");
      chunks.push(value);
    }
  } catch (error) { await reader.cancel().catch(() => {}); throw error; }
  finally { reader.releaseLock(); }
  const bytes = new Uint8Array(size); let offset = 0;
  for (const chunk of chunks) { bytes.set(chunk, offset); offset += chunk.length; }
  return bytes;
}
