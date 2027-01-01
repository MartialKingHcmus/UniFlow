import { randomUUID } from "node:crypto";
import { pipeline } from "node:stream/promises";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { getStorage } from "firebase-admin/storage";
import { onRequest } from "firebase-functions/v2/https";
import { createFilesApiHandler, MAX_FILE_SIZE_BYTES } from "../../../supabase/functions/files-api/core.mjs";
import { createFirestoreMetadataStore } from "../../../supabase/functions/files-api/firestore-store.mjs";
import { createCloudStorageAdapter } from "./cloud-storage.mjs";

const projectId = "demo-uniflow";
const bucketName = projectId + ".appspot.com";
const localEndpoint = "http://127.0.0.1:5001/" + projectId + "/us-central1/firebaseFilesPoc";
const localEmulators = [
  "FIREBASE_AUTH_EMULATOR_HOST",
  "FIRESTORE_EMULATOR_HOST",
  "FIREBASE_STORAGE_EMULATOR_HOST",
];
let runtime;

function isEmulatorOnly() {
  return process.env.FUNCTIONS_EMULATOR === "true" &&
    process.env.GCLOUD_PROJECT === projectId &&
    localEmulators.every((name) => /^(127\.0\.0\.1|localhost):\d+$/.test(process.env[name] ?? ""));
}

function createRuntime() {
  const app = initializeApp({ projectId, storageBucket: bucketName });
  const bucket = getStorage(app).bucket();
  const grants = new Map();

  function sign(file, options, sizeBytes) {
    // Cloud IAM signing is checked separately on staging. Never issue these grants outside a demo emulator.
    for (const [key, grant] of grants) {
      if (grant.expires <= Date.now()) grants.delete(key);
    }
    const token = randomUUID();
    grants.set(token, { file, options, sizeBytes, expires: options.expires });
    return localEndpoint + "/_poc-storage/" + token;
  }

  const handle = createFilesApiHandler({
    authVerifier: (token) => getAuth(app).verifyIdToken(token),
    metadataStore: createFirestoreMetadataStore(getFirestore(app), { provider: "FIREBASE_STORAGE" }),
    storageAdapter: createCloudStorageAdapter(bucket, { sign }),
    cronSecret: randomUUID(),
  });
  return { grants, handle, writing: new Set() };
}

async function transfer(grant, writing, req, res) {
  if (!grant || grant.expires <= Date.now()) {
    res.status(403).end();
    return;
  }
  const { file, options, sizeBytes } = grant;
  try {
    if (options.action === "read" && req.method === "GET") {
      const [metadata] = await file.getMetadata();
      res.set("Content-Type", metadata.contentType);
      await pipeline(file.createReadStream({ decompress: false }), res);
      return;
    }
    if (options.action !== "write" || req.method !== "PUT" ||
        req.get("Content-Type") !== options.contentType ||
        req.get("x-goog-if-generation-match") !== "0") {
      res.status(403).end();
      return;
    }
    if (!req.rawBody || req.rawBody.length !== sizeBytes || sizeBytes > MAX_FILE_SIZE_BYTES) {
      res.status(400).end();
      return;
    }
    // The Storage Emulator ignored ifGenerationMatch on save in this fixture.
    // Serialize its local check-and-write. Real GCS verifies the signed precondition.
    if (writing.has(file.name)) {
      res.status(412).end();
      return;
    }
    writing.add(file.name);
    try {
      const [exists] = await file.exists();
      if (exists) {
        res.status(412).end();
        return;
      }
      await file.save(req.rawBody, {
        resumable: false,
        metadata: { contentType: options.contentType, cacheControl: "private, no-store" },
        preconditionOpts: { ifGenerationMatch: 0 },
      });
      res.status(200).end();
    } finally {
      writing.delete(file.name);
    }
  } catch (error) {
    if (res.headersSent) return;
    const status = Number(error?.code);
    res.status([404, 412].includes(status) ? status : 503).end();
  }
}

export const firebaseFilesPoc = onRequest(async (req, res) => {
  if (!isEmulatorOnly()) {
    res.status(403).json({ error: { code: "EMULATOR_ONLY" } });
    return;
  }
  runtime ??= createRuntime();

  const match = req.path.match(/^\/_poc-storage\/([a-f0-9-]{36})$/);
  if (match) {
    await transfer(runtime.grants.get(match[1]), runtime.writing, req, res);
    return;
  }

  const headers = new Headers();
  for (const name of ["authorization", "content-type", "idempotency-key"]) {
    const value = req.get(name);
    if (value) headers.set(name, value);
  }
  const request = new Request("http://127.0.0.1" + req.path, {
    method: req.method,
    headers,
    body: ["POST", "DELETE"].includes(req.method) ? req.rawBody : undefined,
  });
  const response = await runtime.handle(request);
  for (const [name, value] of response.headers) res.set(name, value);
  res.status(response.status).send(Buffer.from(await response.arrayBuffer()));
});
