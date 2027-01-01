import { cert, initializeApp, type ServiceAccount } from "npm:firebase-admin@14.5.1/app";
import { initializeFirestore } from "npm:firebase-admin@14.5.1/firestore";
import { createFilesApiHandler } from "./core.mjs";
import { createFirestoreMetadataStore } from "./firestore-store.mjs";
import { createCachedJwksFetcher, verifyFirebaseIdToken } from "./jwt.mjs";
import { createSupabaseStorageAdapter } from "./supabase-storage.mjs";

function required(name: string): string {
  const value = Deno.env.get(name);
  if (!value) throw new Error(`Missing required files-api setting: ${name}`);
  return value;
}

const projectId = required("FIREBASE_PROJECT_ID");
if (projectId.startsWith("demo-") || Deno.env.get("FIRESTORE_EMULATOR_HOST") || Deno.env.get("FIREBASE_AUTH_EMULATOR_HOST")) {
  throw new Error("The hosted files-api requires a non-demo Firebase project.");
}

const encodedServiceAccount = required("FIREBASE_SERVICE_ACCOUNT_BASE64");
let account: ServiceAccount & { project_id?: string };
try {
  const bytes = Uint8Array.from(atob(encodedServiceAccount), (char) => char.charCodeAt(0));
  account = JSON.parse(new TextDecoder().decode(bytes));
} catch {
  throw new Error("Invalid Firestore service account configuration.");
}
if (account?.project_id !== projectId) throw new Error("The Firestore and Firebase Auth projects must match.");

const app = initializeApp({ projectId, credential: cert(account) });
const db = initializeFirestore(app, { preferRest: true });
const jwksFetcher = createCachedJwksFetcher();
const handler = createFilesApiHandler({
  authVerifier: (token) => verifyFirebaseIdToken(token, { projectId, jwksFetcher }),
  metadataStore: createFirestoreMetadataStore(db),
  storageAdapter: createSupabaseStorageAdapter(required("SUPABASE_URL"), required("SUPABASE_SERVICE_ROLE_KEY")),
  cronSecret: required("UNIFLOW_CRON_SECRET"),
});
const allowedOrigins = new Set((Deno.env.get("UNIFLOW_WEB_ORIGINS") ?? "")
  .split(",").map((origin) => origin.trim()).filter(Boolean));

Deno.serve(async (req) => {
  const origin = req.headers.get("origin");
  const allowed = origin !== null && allowedOrigins.has(origin);
  if (req.method === "OPTIONS") {
    if (!allowed) return new Response(null, { status: 403, headers: { Vary: "Origin" } });
    return new Response(null, {
      status: 204,
      headers: {
        "Access-Control-Allow-Origin": origin,
        "Access-Control-Allow-Methods": "POST, DELETE, OPTIONS",
        "Access-Control-Allow-Headers": "Authorization, Content-Type, Idempotency-Key, X-Request-Id, apikey, x-client-info",
        Vary: "Origin",
      },
    });
  }
  const response = await handler(req);
  response.headers.append("Vary", "Origin");
  if (allowed) response.headers.set("Access-Control-Allow-Origin", origin);
  return response;
});
