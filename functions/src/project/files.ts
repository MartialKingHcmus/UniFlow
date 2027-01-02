import { createHash } from "node:crypto";
import { getApp, getApps, initializeApp } from "firebase-admin/app";
import { getFirestore, Timestamp, Transaction } from "firebase-admin/firestore";
import { pipeline } from "node:stream/promises";
import { getAuth } from "firebase-admin/auth";
import { getStorage } from "firebase-admin/storage";
import { HttpsError, onCall, onRequest, CallableRequest } from "firebase-functions/v2/https";
import { check, id, text } from "./validation";

if (!getApps().length) initializeApp();
import { MAX_PROJECT_FILE_BYTES, validateProjectFile } from "./fileValidation";
export { MAX_PROJECT_FILE_BYTES, validateProjectFile } from "./fileValidation";
function bucket() {
  const name = getApp().options.storageBucket ?? (process.env.FIREBASE_STORAGE_EMULATOR_HOST ? "demo-uniflow.appspot.com" : undefined);
  if (!name) throw new HttpsError("failed-precondition", "Project storage bucket is not configured");
  return getStorage().bucket(name);
}

/** Metadata writes stay server-only; clients can create one matching pending object. */
export async function runProjectFileCommand(request: Pick<CallableRequest, "auth" | "data">) {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in required");
  const data = request.data;
  check(data && typeof data === "object", "Invalid file command");
  const projectId = id(data.projectId), documentId = id(data.documentId), action = text(data.action, "Action", 20);
  check(["prepare", "finalize", "fail", "delete"].includes(action), "Unknown file command");
  const db = getFirestore(), project = db.doc(`projects/${projectId}`), ref = project.collection("documents").doc(documentId);
  const authorize = async (tx: Transaction) => {
    const [root, member] = await tx.getAll(project, project.collection("members").doc(uid));
    if (!root.exists || root.get("deleted")) throw new HttpsError("not-found", "Project unavailable");
    if (!["OWNER", "LEADER"].includes(member.get("role"))) throw new HttpsError("permission-denied", "Project manager permission required");
  };
  const old = await db.runTransaction(async tx => {
    await authorize(tx);
    const snapshot = await tx.get(ref), current = snapshot.data();
    if (action === "prepare") {
      const input = validateProjectFile(data.file);
      // Canonical member marker permits a two-document Storage Rules check.
      // Backfill only after reading the live project; deleteProject clears it atomically.
      tx.update(project.collection("members").doc(uid), { projectActive: true });
      if (current) {
        check(current.uploadedByUid === uid && Object.entries(input).every(([key, value]) => current[key] === value), "Retry must use the same file and uploader");
        if (current.status === "READY") return current;
        check(["PENDING", "FAILED"].includes(current.status), "File is being deleted");
        tx.update(ref, { status: "PENDING", updatedAt: Timestamp.now(), errorCode: null });
      } else {
        tx.create(ref, { ...input, projectId, uploadedByUid: uid, scope: "PROJECT", status: "PENDING",
          storagePath: `projects/${projectId}/documents/${documentId}/${input.fileName}`,
          uploadPath: `projectUploads/${projectId}/${documentId}/${input.fileName}`,
          createdAt: Timestamp.now(), updatedAt: Timestamp.now() });
      }
      return { ...input, status: current?.status === "READY" ? "READY" : "PENDING" };
    }
    if (!current) {
      if (action === "delete") return null;
      throw new HttpsError("not-found", "Project file unavailable");
    }
    if (action === "delete") {
      const [resources, submissions] = await Promise.all([
        tx.get(project.collection("resources").where("documentId", "==", documentId).limit(1)),
        tx.get(project.collection("submissions").where("documentId", "==", documentId).limit(1)),
      ]);
      if (!resources.empty || !submissions.empty) throw new HttpsError("failed-precondition", "File is referenced by a resource or submission");
      tx.update(ref, { status: "DELETING", updatedAt: Timestamp.now() });
    }
    else if (action === "fail") {
      check(current.uploadedByUid === uid, "Only the uploader can change upload state");
      if (current.status === "PENDING") tx.update(ref, { status: "FAILED", errorCode: "UPLOAD_INTERRUPTED", updatedAt: Timestamp.now() });
    } else {
      check(current.status === "READY" || (current.status === "PENDING" && current.uploadedByUid === uid), "File is not awaiting verification");
    }
    return current;
  });
  if (action === "prepare" || action === "fail" || old == null) return {
    documentId, status: action === "fail" && old?.status === "PENDING" ? "FAILED" : old?.status ?? "DELETED"
  };
  const object = bucket().file(old.storagePath);
  if (action === "delete") {
    // DELETING blocks new client uploads; delete is safe to retry after partial failure.
    await object.delete({ ignoreNotFound: true });
    await bucket().file(old.uploadPath).delete({ ignoreNotFound: true });
    await db.runTransaction(async tx => {
      await authorize(tx); const current = await tx.get(ref);
      if (current.exists && current.get("status") === "DELETING") tx.delete(ref);
    });
    return { documentId, status: "DELETED" };
  }
  if (old.status === "READY") return { documentId, status: "READY" };
  const staging = bucket().file(old.uploadPath);
  const verify = async (file: typeof staging) => {
    const [metadata] = await file.getMetadata();
    check(Number(metadata.size) === old.sizeBytes && metadata.contentType === old.mimeType, "Uploaded file metadata does not match");
    const pinned = bucket().file(file.name, { generation: metadata.generation });
    const hash = createHash("sha256"); let bytes = 0;
    for await (const chunk of pinned.createReadStream()) {
      bytes += chunk.length; check(bytes < MAX_PROJECT_FILE_BYTES, "File too large"); hash.update(chunk);
    }
    check(bytes === old.sizeBytes && hash.digest("hex") === old.sha256, "Uploaded file checksum does not match");
    return { metadata, pinned };
  };
  let source;
  try { source = await verify(staging); }
  catch (error: any) {
    if (error.code === 404) throw new HttpsError("not-found", "Upload has not completed");
    throw error;
  }
  // Publish using the Admin/GCS API, which creates no Firebase download token.
  // Never expose the temporary SDK upload token as a permanent project URL.
  try {
    await pipeline(source.pinned.createReadStream(), object.createWriteStream({ resumable: false,
      preconditionOpts: { ifGenerationMatch: 0 }, metadata: { contentType: old.mimeType, cacheControl: "private, no-store" } }));
  } catch (error: any) { if (error.code !== 412) throw error; }
  const published = await verify(object);
  await source.pinned.delete({ ignoreNotFound: true });
  await db.runTransaction(async tx => {
    await authorize(tx); const current = await tx.get(ref);
    check(current.exists && current.get("status") === "PENDING" && current.get("sha256") === old.sha256, "File state changed during verification");
    tx.update(ref, { status: "READY", generation: published.metadata.generation, errorCode: null, updatedAt: Timestamp.now() });
  });
  return { documentId, status: "READY" };
}
export const projectFileCommand = onCall({ timeoutSeconds: 60, maxInstances: 3, concurrency: 4 }, async request => {
  try { return await runProjectFileCommand(request); }
  catch (error) {
    if (error instanceof HttpsError) throw error;
    throw new HttpsError("unavailable", "File storage is temporarily unavailable. Retry later.");
  }
});


/** Download is authenticated per request, never a long-lived public/bearer URL. */
export const projectFileDownload = onRequest({ timeoutSeconds: 60, maxInstances: 3, concurrency: 4, cors: false }, async (request, response) => {
  if (request.method !== "GET") { response.status(405).end(); return; }
  try {
    const header = request.get("Authorization") ?? "";
    if (!header.startsWith("Bearer ")) { response.status(401).end(); return; }
    let uid: string;
    try { uid = (await getAuth().verifyIdToken(header.slice(7), true)).uid; }
    catch { response.status(401).end(); return; }
    const projectId = id(request.query.projectId), documentId = id(request.query.documentId);
    const db = getFirestore();
    const [root, me, document] = await db.getAll(db.doc(`projects/${projectId}`),
      db.doc(`projects/${projectId}/members/${uid}`), db.doc(`projects/${projectId}/documents/${documentId}`));
    if (!root.exists || root.get("deleted") || !me.exists) { response.status(403).end(); return; }
    if (!document.exists || document.get("status") !== "READY") { response.status(404).end(); return; }
    response.set({ "Content-Type": "application/octet-stream", "Cache-Control": "private, no-store",
      "Content-Disposition": `attachment; filename*=UTF-8''${encodeURIComponent(document.get("fileName"))}` });
    await pipeline(bucket().file(document.get("storagePath"), { generation: document.get("generation") }).createReadStream(), response);
  } catch (error) {
    if (!response.headersSent) response.status(error instanceof HttpsError ? 400 : 503).end();
    else response.destroy();
  }
});
