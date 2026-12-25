/**
 * Supabase Edge Function entrypoint for UniFlow V2 PoC 1 (`uniflow-private`).
 * Deno runtime entrypoint — wraps pure ESM core in `core.mjs` & `jwt.mjs`.
 *
 * Required secrets in Supabase Edge Environment (never commit values):
 *   - FIREBASE_PROJECT_ID
 *   - SUPABASE_URL
 *   - SUPABASE_SERVICE_ROLE_KEY
 *   - UNIFLOW_CRON_SECRET
 *   - FIREBASE_SERVICE_ACCOUNT_BASE64 (for Firestore Admin REST adapter)
 */

import { createFilesApiHandler } from "./core.mjs";
import { createCachedJwksFetcher, verifyFirebaseIdToken } from "./jwt.mjs";

const firebaseProjectId = Deno.env.get("FIREBASE_PROJECT_ID") ?? "";
const supabaseUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/$/, "");
const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const cronSecret = Deno.env.get("UNIFLOW_CRON_SECRET") ?? "";

const jwksFetcher = createCachedJwksFetcher();

function assertEnv() {
  if (!firebaseProjectId || !supabaseUrl || !serviceRoleKey || !cronSecret) {
    throw new Error("Missing required Edge secrets for files-api.");
  }
}

/** Supabase Storage REST adapter using service_role credentials (server-only). */
function createSupabaseStorageAdapter(baseUrl, secret) {
  const headers = {
    apikey: secret,
    Authorization: `Bearer ${secret}`,
    "Content-Type": "application/json",
  };
  const encodeObjectPath = (objectPath) =>
    objectPath.split("/").map(encodeURIComponent).join("/");

  return {
    async createSignedUploadUrl(bucket, objectPath, _ttlSec) {
      const res = await fetch(
        `${baseUrl}/storage/v1/object/upload/sign/${bucket}/${encodeObjectPath(objectPath)}`,
        { method: "POST", headers, signal: AbortSignal.timeout(10000) },
      );
      if (!res.ok) throw new Error("Unable to create signed upload URL.");
      const data = await res.json();
      const rawUrl = typeof data.url === "string" ? data.url : "";
      const signedUploadUrl = rawUrl.startsWith("http") ? rawUrl : `${baseUrl}/storage/v1${rawUrl}`;
      return { signedUploadUrl };
    },

    async createSignedDownloadUrl(bucket, objectPath, ttlSec) {
      const res = await fetch(
        `${baseUrl}/storage/v1/object/sign/${bucket}/${encodeObjectPath(objectPath)}`,
        {
          method: "POST",
          headers,
          body: JSON.stringify({ expiresIn: ttlSec }),
          signal: AbortSignal.timeout(10000),
        },
      );
      if (!res.ok) throw new Error("Unable to create signed download URL.");
      const data = await res.json();
      const rawUrl = typeof data.signedURL === "string" ? data.signedURL : "";
      const signedUrl = rawUrl.startsWith("http") ? rawUrl : `${baseUrl}/storage/v1${rawUrl}`;
      return { signedUrl };
    },

    async statObject(bucket, objectPath) {
      const res = await fetch(
        `${baseUrl}/storage/v1/object/info/authenticated/${bucket}/${encodeObjectPath(objectPath)}`,
        { method: "GET", headers, signal: AbortSignal.timeout(10000) },
      );
      if (res.status === 404) return null;
      if (!res.ok) throw new Error("Unable to stat storage object.");
      const info = await res.json();
      return {
        sizeBytes: Number(info.size ?? info.metadata?.size ?? 0),
        sha256: info.metadata?.sha256 ?? null,
      };
    },

    async deleteObjects(bucket, objectPaths) {
      if (!objectPaths.length) return;
      const res = await fetch(`${baseUrl}/storage/v1/object/${bucket}`, {
        method: "DELETE",
        headers,
        body: JSON.stringify({ prefixes: objectPaths }),
        signal: AbortSignal.timeout(10000),
      });
      if (!res.ok) throw new Error("Unable to delete storage objects.");
    },
  };
}

/**
 * Placeholder Firestore Admin metadata store wiring.
 * Connect to `firebase-admin` (with `preferRest: true`, see TV3 `bootstrap.ts`)
 * once the shared Supabase Free & Firebase project secrets are provisioned.
 */
function createPendingFirestoreStore() {
  const notWired = (method) => () => {
    throw new Error(`Firestore metadataStore.${method} is pending live project provisioning (PoC 1).`);
  };
  return {
    getIdempotency: notWired("getIdempotency"),
    saveIdempotency: notWired("saveIdempotency"),
    getDocument: notWired("getDocument"),
    getVersion: notWired("getVersion"),
    getVersionByIntent: notWired("getVersionByIntent"),
    upsertPendingUpload: notWired("upsertPendingUpload"),
    hasDuplicateReadySha: notWired("hasDuplicateReadySha"),
    markVersionReady: notWired("markVersionReady"),
    getPackGrant: notWired("getPackGrant"),
    getReferenceKinds: notWired("getReferenceKinds"),
    markDocumentDeleting: notWired("markDocumentDeleting"),
    markDocumentDeleted: notWired("markDocumentDeleted"),
    acquireCleanupLease: notWired("acquireCleanupLease"),
    releaseCleanupLease: notWired("releaseCleanupLease"),
    listExpiredOrphanCandidates: notWired("listExpiredOrphanCandidates"),
    markVersionDeleted: notWired("markVersionDeleted"),
  };
}

Deno.serve(async (req: Request) => {
  assertEnv();
  const handler = createFilesApiHandler({
    authVerifier: (token) => verifyFirebaseIdToken(token, { projectId: firebaseProjectId, jwksFetcher }),
    metadataStore: createPendingFirestoreStore(),
    storageAdapter: createSupabaseStorageAdapter(supabaseUrl, serviceRoleKey),
    cronSecret,
  });
  return await handler(req);
});
