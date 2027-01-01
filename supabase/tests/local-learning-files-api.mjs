import assert from "node:assert/strict";
import { initializeApp, deleteApp } from "npm:firebase-admin@14.5.1/app";
import { getAuth } from "npm:firebase-admin@14.5.1/auth";
import { initializeFirestore } from "npm:firebase-admin@14.5.1/firestore";
import { OAuth2Client } from "npm:google-auth-library@11.4.1";
import { createFilesApiHandler } from "../functions/files-api/core.mjs";
import { createFirestoreMetadataStore } from "../functions/files-api/firestore-store.mjs";
import { createSupabaseStorageAdapter } from "../functions/files-api/supabase-storage.mjs";

const projectId = "demo-uniflow";
const port = 8787;
const virtualStorage = "https://local-storage.example.test";
const objectPrefix = "/storage/v1/object/";

function localEndpoints() {
  const authHost = Deno.env.get("FIREBASE_AUTH_EMULATOR_HOST") ?? "";
  const firestoreHost = Deno.env.get("FIRESTORE_EMULATOR_HOST") ?? "";
  for (const host of [authHost, firestoreHost]) {
    assert.match(host, /^(127\.0\.0\.1|localhost):\d+$/, "Start both Firebase emulators on loopback.");
  }
  const storage = new URL(Deno.env.get("UNIFLOW_LOCAL_STORAGE_URL") ?? "");
  assert.ok(storage.protocol === "http:" && ["127.0.0.1", "localhost"].includes(storage.hostname) &&
    storage.port && storage.pathname === "/" && !storage.username && !storage.password &&
    !storage.search && !storage.hash, "Use only a local Supabase Storage URL.");
  return { authHost, firestoreHost, storage };
}

export function startLocalLearningFilesApi() {
  const { authHost, firestoreHost, storage } = localEndpoints();
  const serviceRole = Deno.env.get("UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY");
  assert.ok(serviceRole, "Supply the disposable service role for local Storage.");
  const firebase = initializeApp({ projectId });
  const db = initializeFirestore(firebase, { preferRest: true });
  const emulatorAuth = new OAuth2Client();
  emulatorAuth.setCredentials({ access_token: "owner", expiry_date: Date.now() + 3_600_000 });
  db.settings({ auth: emulatorAuth });

  function storageUrl(url) {
    const path = Deno.env.get("UNIFLOW_LOCAL_STORAGE_DIRECT") === "1"
      ? url.pathname.slice("/storage/v1".length) : url.pathname;
    return new URL(path + url.search, storage);
  }
  const handler = createFilesApiHandler({
    authVerifier: (token) => getAuth(firebase).verifyIdToken(token),
    metadataStore: createFirestoreMetadataStore(db),
    storageAdapter: createSupabaseStorageAdapter(virtualStorage, serviceRole, (input, init) =>
      fetch(storageUrl(new URL(input)), init)),
    cronSecret: crypto.randomUUID(),
  });

  const server = Deno.serve({ hostname: "127.0.0.1", port }, async (req) => {
    const url = new URL(req.url);
    if (!["127.0.0.1", "localhost", "10.0.2.2"].includes(url.hostname) || url.port !== String(port)) {
      return new Response(null, { status: 403 });
    }
    if (url.pathname.startsWith("/v1/files/")) {
      const result = await handler(req);
      const value = await result.json();
      for (const key of ["signedUploadUrl", "signedUrl"]) {
        if (typeof value[key] !== "string") continue;
        const signed = new URL(value[key]);
        assert.equal(signed.origin, virtualStorage);
        value[key] = url.origin + signed.pathname + signed.search;
      }
      return Response.json(value, { status: result.status, headers: result.headers });
    }
    const upload = url.pathname.startsWith(objectPrefix + "upload/sign/uniflow-private/") && req.method === "PUT";
    const download = url.pathname.startsWith(objectPrefix + "sign/uniflow-private/") && req.method === "GET";
    if ((upload || download) && url.searchParams.has("token")) {
      const headers = new Headers();
      if (upload) {
        headers.set("Content-Type", req.headers.get("Content-Type") ?? "application/octet-stream");
        headers.set("x-upsert", "false");
      }
      return fetch(storageUrl(url), { method: req.method, headers, body: req.body, redirect: "error" });
    }
    if (req.method === "GET" && (url.pathname === "/" ||
        /^\/(js\/[a-z-]+\.js|css\/[a-z-]+\.css)$/.test(url.pathname))) {
      const path = url.pathname === "/" ? "/index.html" : url.pathname;
      const type = path.endsWith(".js") ? "text/javascript" : path.endsWith(".css") ? "text/css" : "text/html";
      try {
        const content = await Deno.readFile(new URL("../../web-upload/public" + path, import.meta.url));
        return new Response(content, { headers: { "Content-Type": type + "; charset=utf-8" } });
      } catch (error) {
        if (!(error instanceof Deno.errors.NotFound)) throw error;
      }
    }
    return new Response(null, { status: 404 });
  });
  return {
    server, db,
    settings: {
      projectId, apiKey: "demo-local-only", endpoint: `http://127.0.0.1:${port}`,
      authOrigin: `http://${authHost}/identitytoolkit.googleapis.com`,
      tokenOrigin: `http://${authHost}/securetoken.googleapis.com`,
      firestoreOrigin: `http://${firestoreHost}`,
    },
    async close() {
      await server.shutdown();
      await deleteApp(firebase);
    },
  };
}

if (import.meta.main) {
  await startLocalLearningFilesApi().server.finished;
}
