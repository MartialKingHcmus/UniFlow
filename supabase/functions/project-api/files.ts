import { createHash, randomUUID } from "node:crypto";
import { getFirestore, Timestamp, Transaction, DocumentData } from "npm:firebase-admin@14.5.1/firestore";
import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";
import { check, id, text } from "./_shared/project/validation.ts";
import { MAX_PROJECT_FILE_BYTES, validateProjectFile } from "./_shared/project/fileValidation.ts";
import { boundedBody, PrivateStorage } from "./storage.ts";

type FileContext = Awaited<ReturnType<typeof context>>;
async function context(uid: string, projectId: unknown, documentId: unknown, manage = true) {
  const db = getFirestore(), project = db.doc(`projects/${id(projectId)}`), ref = project.collection("documents").doc(id(documentId));
  const authorize = async (tx: Transaction) => {
    const [root, member] = await tx.getAll(project, project.collection("members").doc(uid));
    if (!root.exists || root.get("deleted")) throw new HttpsError("not-found", "Project unavailable");
    if (!member.exists || (manage && !["OWNER", "LEADER"].includes(member.get("role")))) throw new HttpsError("permission-denied", "Project permission required");
  };
  return { db, project, ref, authorize };
}
function verify(bytes: Uint8Array, doc: DocumentData) {
  check(bytes.length === doc.sizeBytes && bytes.length < MAX_PROJECT_FILE_BYTES &&
    createHash("sha256").update(bytes).digest("hex") === doc.sha256, "Uploaded file checksum does not match");
}
function compatible(doc: DocumentData) {
  if (doc.storageProvider !== "supabase") throw new HttpsError("failed-precondition", "This file belongs to a different storage provider");
}
async function current(ctx: FileContext, tx: Transaction) {
  await ctx.authorize(tx);
  const snapshot = await tx.get(ctx.ref);
  if (!snapshot.exists) throw new HttpsError("not-found", "Project file unavailable");
  const doc = snapshot.data()!; compatible(doc); return doc;
}
function leased(doc: DocumentData) { return (doc.uploadLeaseUntil?.toMillis() ?? 0) > Date.now(); }

export async function fileCommand(uid: string, data: any, store: PrivateStorage) {
  const ctx = await context(uid, data?.projectId, data?.documentId), action = text(data?.action, "Action", 20);
  check(["prepare", "finalize", "fail", "delete"].includes(action), "Unknown file command");
  if (action === "prepare") {
    const input = validateProjectFile(data.file);
    return await ctx.db.runTransaction(async tx => {
      await ctx.authorize(tx); const snap = await tx.get(ctx.ref), doc = snap.data();
      if (doc) {
        compatible(doc);
        check(doc.uploadedByUid === uid && Object.entries(input).every(([key, value]) => doc[key] === value), "Retry must use the same file and uploader");
        if (doc.status === "READY") return { documentId: ctx.ref.id, status: "READY" };
        if (leased(doc)) throw new HttpsError("failed-precondition", "An upload is still running. Retry shortly");
        check(["PENDING", "FAILED"].includes(doc.status), "File is being deleted");
        tx.update(ctx.ref, { status: "PENDING", updatedAt: Timestamp.now(), errorCode: null });
      } else {
        tx.create(ctx.ref, { ...input, storageProvider: "supabase", scope: "PROJECT", status: "PENDING",
          projectId: ctx.project.id, uploadedByUid: uid,
          storagePath: `projects/${ctx.project.id}/documents/${ctx.ref.id}/${input.fileName}`,
          createdAt: Timestamp.now(), updatedAt: Timestamp.now() });
      }
      return { documentId: ctx.ref.id, status: "PENDING" };
    });
  }
  if (action === "delete") {
    const path = await ctx.db.runTransaction(async tx => {
      await ctx.authorize(tx); const snap = await tx.get(ctx.ref);
      if (!snap.exists) return null;
      const doc = snap.data()!; compatible(doc);
      if (leased(doc)) throw new HttpsError("failed-precondition", "An upload is still running. Retry shortly");
      const [resources, submissions] = await Promise.all([
        tx.get(ctx.project.collection("resources").where("documentId", "==", ctx.ref.id).limit(1)),
        tx.get(ctx.project.collection("submissions").where("documentId", "==", ctx.ref.id).limit(1)),
      ]);
      if (!resources.empty || !submissions.empty) throw new HttpsError("failed-precondition", "File is referenced by a resource or submission");
      tx.update(ctx.ref, { status: "DELETING", updatedAt: Timestamp.now() }); return doc.storagePath as string;
    });
    if (path) {
      await store.remove(path);
      await ctx.db.runTransaction(async tx => {
        const doc = await current(ctx, tx); check(doc.status === "DELETING", "File state changed"); tx.delete(ctx.ref);
      });
    }
    return { documentId: ctx.ref.id, status: "DELETED" };
  }
  const doc = await ctx.db.runTransaction(async tx => {
    const doc = await current(ctx, tx);
    if (doc.status === "READY") return doc;
    check(doc.uploadedByUid === uid && ["PENDING", "FAILED"].includes(doc.status), "File is unavailable");
    if (leased(doc)) throw new HttpsError("failed-precondition", "An upload is still running. Retry shortly");
    if (action === "fail") tx.update(ctx.ref, { status: "FAILED", updatedAt: Timestamp.now() });
    return doc;
  });
  if (doc.status === "READY" || action === "fail") return { documentId: ctx.ref.id, status: doc.status === "READY" ? "READY" : "FAILED" };
  // Lost upload response recovery. Objects are immutable and remain private throughout.
  const bytes = await store.get(doc.storagePath); verify(bytes, doc);
  await ctx.db.runTransaction(async tx => {
    const latest = await current(ctx, tx);
    check(latest.sha256 === doc.sha256 && ["PENDING", "FAILED", "READY"].includes(latest.status) && !leased(latest), "File state changed");
    tx.update(ctx.ref, { status: "READY", errorCode: null, updatedAt: Timestamp.now() });
  });
  return { documentId: ctx.ref.id, status: "READY" };
}

export async function uploadFile(uid: string, request: Request, store: PrivateStorage) {
  const params = new URL(request.url).searchParams, ctx = await context(uid, params.get("projectId"), params.get("documentId"));
  const lease = randomUUID();
  const doc = await ctx.db.runTransaction(async tx => {
    const doc = await current(ctx, tx);
    check(doc.uploadedByUid === uid && doc.status === "PENDING", "File is not pending upload");
    if (leased(doc)) throw new HttpsError("failed-precondition", "An upload is already running");
    tx.update(ctx.ref, { uploadLease: lease, uploadLeaseUntil: Timestamp.fromMillis(Date.now() + 180000) }); return doc;
  });
  try {
    check(request.headers.get("content-type") === doc.mimeType, "File type does not match");
    const bytes = await boundedBody(request, doc.sizeBytes); verify(bytes, doc);
    await store.put(doc.storagePath, doc.mimeType, bytes);
    verify(await store.get(doc.storagePath), doc); // Also checks an immutable object left by a previous attempt.
    await ctx.db.runTransaction(async tx => {
      const latest = await current(ctx, tx);
      check(latest.status === "PENDING" && latest.uploadLease === lease && latest.sha256 === doc.sha256, "File state changed");
      tx.update(ctx.ref, { status: "READY", uploadLease: null, uploadLeaseUntil: null, errorCode: null, updatedAt: Timestamp.now() });
    });
    return { documentId: ctx.ref.id, status: "READY" };
  } finally {
    // Release only our lease, including when upload is cancelled or permission changes.
    await ctx.db.runTransaction(async tx => {
      const snap = await tx.get(ctx.ref);
      if (snap.get("uploadLease") === lease) tx.update(ctx.ref, { uploadLease: null, uploadLeaseUntil: null });
    });
  }
}

export async function downloadFile(uid: string, request: Request, store: PrivateStorage) {
  const params = new URL(request.url).searchParams, ctx = await context(uid, params.get("projectId"), params.get("documentId"), false);
  const doc = await ctx.db.runTransaction(async tx => {
    const doc = await current(ctx, tx); check(doc.status === "READY", "File is unavailable"); return doc;
  });
  const bytes = await store.get(doc.storagePath); verify(bytes, doc);
  // Do not release bytes if membership was revoked while Storage was responding.
  await ctx.db.runTransaction(async tx => {
    const latest = await current(ctx, tx); check(latest.status === "READY" && latest.sha256 === doc.sha256, "File state changed");
  });
  return new Response(bytes, { headers: { "Content-Type": "application/octet-stream", "Cache-Control": "private, no-store",
    "Content-Disposition": `attachment; filename*=UTF-8''${encodeURIComponent(doc.fileName)}` } });
}
