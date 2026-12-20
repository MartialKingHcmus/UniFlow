import { createHash, randomBytes } from "node:crypto";
import { getApps, initializeApp } from "firebase-admin/app";
import { getFirestore, Timestamp, DocumentData } from "firebase-admin/firestore";
import { HttpsError, onCall, CallableRequest } from "firebase-functions/v2/https";
import { check, text, id, date, checklist, statuses, priorities } from "./validation";

if (!getApps().length) initializeApp();
const hash = (value: string) => createHash("sha256").update(value).digest("hex");
function denied(message = "You do not have permission"): never { throw new HttpsError("permission-denied", message); }
function missing(): never { throw new HttpsError("not-found", "Project or item is unavailable"); }
const stamp = (value: unknown) => { const ms = date(value); return ms == null ? null : Timestamp.fromMillis(ms); };
function revision(payload: any, current: DocumentData) {
  if (payload.version !== current.version) throw new HttpsError("aborted", "This item changed. Close the editor and reopen it before saving.");
}

function projectAppearance(payload: Record<string, unknown>, previous?: DocumentData) {
  const icon = payload.icon ?? previous?.icon ?? "folder";
  const iconColor = payload.iconColor ?? previous?.iconColor ?? "theme";
  check(typeof icon === "string" && ["folder", "book", "calendar", "chart", "compass"].includes(icon), "Invalid project icon");
  check(typeof iconColor === "string" && ["theme", "secondary", "tertiary", "neutral"].includes(iconColor), "Invalid project icon color");
  return { icon, iconColor };
}

// All writes use Admin transactions with explicit authorization. Client rules stay read-only.
export async function runProjectCommand(request: Pick<CallableRequest, "auth" | "data">) {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in required");
  const data = request.data;
  check(data && typeof data === "object", "Missing request");
  const action = text(data.action, "action", 40);
  const requestId = id(data.requestId, "requestId");
  const payload = data.payload ?? {};
  check(payload && typeof payload === "object" && !Array.isArray(payload), "Invalid payload");
  const db = getFirestore();
  const receipt = db.collection("projectOperations").doc(`${uid}_${requestId}`);
  const fingerprint = hash(JSON.stringify({ action, projectId: data.projectId, payload }));
  // Stable IDs outside the transaction: retries never create a second item/code.
  const generatedId = db.collection("projects").doc().id;
  const code = randomBytes(8).toString("hex").toUpperCase();

  return db.runTransaction(async (tx) => {
    const oldReceipt = await tx.get(receipt);
    if (oldReceipt.exists) {
      check(oldReceipt.get("fingerprint") === fingerprint, "requestId was reused for another operation");
      return oldReceipt.get("result");
    }
    const now = Timestamp.now();
    let projectId: string;
    if (action === "requestJoin") {
      const inviteCode = text(payload.code, "Invite code", 16).toUpperCase();
      check(/^[A-F0-9]{16}$/.test(inviteCode), "Invalid invite code");
      const invite = await tx.get(db.collection("projectInviteCodes").doc(hash(inviteCode)));
      if (!invite.exists || invite.get("expiresAt").toMillis() <= now.toMillis()) {
        throw new HttpsError("not-found", "Invite is invalid or expired");
      }
      projectId = invite.get("projectId");
    } else projectId = id(data.projectId, "projectId");

    const projectRef = db.collection("projects").doc(projectId);
    const projectSnap = await tx.get(projectRef);
    const project = projectSnap.data();
    const members = await tx.get(projectRef.collection("members"));
    const me = members.docs.find((doc) => doc.id === uid)?.data();
    const manager = me?.role === "OWNER" || me?.role === "LEADER";
    let result: Record<string, unknown> = { projectId };
    const userRef = (memberUid: string) => db.collection("users").doc(memberUid).collection("projectRefs").doc(projectId);
    const memberRef = (memberUid: string) => projectRef.collection("members").doc(memberUid);
    const summary = (p: DocumentData, role: string) => ({ title: p.title, deadlineAt: p.deadlineAt, role, ownerUid: p.ownerUid,
      icon: p.icon ?? "folder", iconColor: p.iconColor ?? "theme" });
    const finish = () => { tx.create(receipt, { uid, fingerprint, result, createdAt: now, expiresAt: Timestamp.fromMillis(now.toMillis() + 30 * 86400000) }); return result; };

    if (action === "createProject") {
      if (projectSnap.exists) throw new HttpsError("already-exists", "Project already exists");
      const courseId = payload.courseId == null ? null : id(payload.courseId, "courseId");
      if (courseId && !(await tx.get(db.doc(`users/${uid}/courses/${courseId}`))).exists) denied("Choose one of your courses");
      const p = { ownerUid: uid, title: text(payload.title, "Project title"), description: text(payload.description ?? "", "Description", 4000, true),
        courseId, ...projectAppearance(payload), deadlineAt: stamp(payload.deadlineAt), createdAt: now, updatedAt: now, version: 1, deleted: false };
      tx.create(projectRef, p);
      tx.create(memberRef(uid), { role: "OWNER", email: request.auth?.token.email ?? "", joinedAt: now, projectActive: true });
      tx.create(userRef(uid), summary(p, "OWNER"));
      return finish();
    }
    if (!project || project.deleted) missing();
    if (action === "requestJoin") {
      if (me) throw new HttpsError("already-exists", "You are already a member");
      const joinRef = projectRef.collection("joinRequests").doc(uid);
      const previous = await tx.get(joinRef);
      if (previous.get("status") === "PENDING") throw new HttpsError("already-exists", "Your request is awaiting approval");
      tx.set(joinRef, { uid, email: request.auth?.token.email ?? "", status: "PENDING", createdAt: now });
      result = { projectId, message: "Request sent. A project leader must approve it." };
      return finish();
    }
    if (!me) denied();

    switch (action) {
      case "updateProject": {
        if (!manager) denied();
        revision(payload, project!);
        const courseId = payload.courseId == null ? null : id(payload.courseId, "courseId");
        if (courseId && !(await tx.get(db.doc(`users/${project!.ownerUid}/courses/${courseId}`))).exists) denied("Course must belong to the project owner");
        const changes = { title: text(payload.title, "Project title"), description: text(payload.description ?? "", "Description", 4000, true),
          courseId, ...projectAppearance(payload, project), deadlineAt: stamp(payload.deadlineAt), updatedAt: now, version: project!.version + 1 };
        tx.update(projectRef, changes);
        members.docs.forEach((member) => tx.set(userRef(member.id), summary({ ...project, ...changes }, member.get("role"))));
        break;
      }
      case "deleteProject": {
        if (me.role !== "OWNER") denied();
        revision(payload, project!);
        tx.update(projectRef, { deleted: true, updatedAt: now, version: project!.version + 1 });
        members.docs.forEach((member) => {
          tx.delete(userRef(member.id));
          tx.update(member.ref, { projectActive: false });
        });
        break;
      }
      case "createInvite": {
        if (!manager) denied();
        const hours = payload.hours ?? 24;
        check(Number.isInteger(hours) && hours >= 1 && hours <= 168, "Invite lifetime must be 1–168 hours");
        const invite = { projectId, createdBy: uid, createdAt: now, expiresAt: Timestamp.fromMillis(now.toMillis() + hours * 3600000) };
        tx.create(db.collection("projectInviteCodes").doc(hash(code)), invite);
        tx.create(projectRef.collection("invites").doc(hash(code)), invite);
        result = { projectId, code, expiresAt: invite.expiresAt.toMillis() };
        break;
      }
      case "respondInvite": {
        if (!manager) denied();
        const target = id(payload.uid, "uid");
        check(typeof payload.accept === "boolean", "Choose approve or reject");
        const joinRef = projectRef.collection("joinRequests").doc(target);
        const join = await tx.get(joinRef);
        if (join.get("status") !== "PENDING") throw new HttpsError("failed-precondition", "Join request is no longer pending");
        if (payload.accept) {
          check(members.size < 30, "Project supports up to 30 members");
          if (members.docs.some((m) => m.id === target)) throw new HttpsError("already-exists", "Already a member");
          tx.create(memberRef(target), { role: "MEMBER", email: join.get("email"), joinedAt: now, projectActive: true });
          tx.create(userRef(target), summary(project!, "MEMBER"));
        }
        tx.update(joinRef, { status: payload.accept ? "APPROVED" : "REJECTED", respondedAt: now, respondedBy: uid });
        break;
      }
      case "changeRole": case "removeMember": {
        if (me.role !== "OWNER") denied();
        const target = id(payload.uid, "uid");
        check(target !== project!.ownerUid, "The owner cannot be removed or demoted");
        check(members.docs.some((m) => m.id === target), "Member not found");
        if (action === "changeRole") {
          check(["LEADER", "MEMBER"].includes(payload.role), "Invalid role");
          tx.update(memberRef(target), { role: payload.role });
          tx.set(userRef(target), summary(project!, payload.role));
        } else {
          const assigned = await tx.get(projectRef.collection("tasks").where("assigneeUid", "==", target).limit(1));
          if (!assigned.empty) throw new HttpsError("failed-precondition", "Reassign this member's tasks before removing them");
          tx.delete(memberRef(target)); tx.delete(userRef(target));
          tx.delete(projectRef.collection("availability").doc(target));
          tx.delete(projectRef.collection("capacity").doc(target));
        }
        break;
      }
      case "saveTask": case "deleteTask": {
        const taskId = payload.id == null ? generatedId : id(payload.id, "taskId");
        const ref = projectRef.collection("tasks").doc(taskId);
        const previous = await tx.get(ref);
        const old = previous.data();
        if (!old && payload.version != null && payload.version !== 0) missing();
        if (old) revision(payload, old);
        if (old?.reviewRequired && old.status === "REVIEW") throw new HttpsError("failed-precondition", "Review the pending submission before editing or deleting this task");
        if (!manager && (!old || old.assigneeUid !== uid || action === "deleteTask")) denied();
        if (action === "deleteTask") {
          if (!old) missing();
          const resources = await tx.get(projectRef.collection("resources").where("taskId", "==", taskId).limit(1));
          const deliverables = await tx.get(projectRef.collection("deliverables").where("taskId", "==", taskId).limit(1));
          check(resources.empty && deliverables.empty, "Unlink resources and final checklist items before deleting this task");
          tx.delete(ref);
        } else {
          let next: DocumentData;
          if (!manager) {
            check(Object.keys(payload).every((key) => ["id", "version", "status", "checklist"].includes(key)), "Members may update only status and checklist on their assigned tasks");
            next = { ...old, status: payload.status, checklist: checklist(payload.checklist) };
            check(next.checklist.length === old!.checklist.length && next.checklist.every((item: any, index: number) => item.title === old!.checklist[index].title), "Members may check items but cannot replace the checklist");
          } else {
            const assigneeUid = payload.assigneeUid == null ? null : id(payload.assigneeUid, "assigneeUid");
            check(assigneeUid == null || members.docs.some((m) => m.id === assigneeUid), "Assignee must be a project member");
            const milestoneId = payload.milestoneId == null ? null : id(payload.milestoneId, "milestoneId");
            if (milestoneId && !(await tx.get(projectRef.collection("milestones").doc(milestoneId))).exists) check(false, "Milestone not found");
            check(priorities.includes(payload.priority), "Invalid priority");
            check(typeof payload.estimatedHours === "number" && Number.isFinite(payload.estimatedHours) && payload.estimatedHours >= 0 && payload.estimatedHours <= 1000, "Estimated hours must be 0–1000");
            const dueAt = stamp(payload.dueAt);
            next = { title: text(payload.title, "Task title"), description: text(payload.description ?? "", "Description", 4000, true),
              assigneeUid, milestoneId, dueAt, originalDueAt: old ? (old.originalDueAt ?? null) : dueAt,
              priority: payload.priority, estimatedHours: payload.estimatedHours, checklist: checklist(payload.checklist), status: payload.status };
          }
          check(statuses.includes(next.status), "Invalid task status");
          if (old?.reviewRequired) {
            if (old.status === "DONE" && next.status !== "DONE" && !manager) denied("Only a project leader may reopen reviewed work");
            check(next.status !== "DONE" || old.status === "DONE", "Approve the current submission through review first");
            check(next.status !== "REVIEW" || old.status === "REVIEW", "Submit a new version for review");
            check(old.status !== "REVIEW" || next.status === "REVIEW", "Review the pending submission first");
            next.reviewRequired = true;
            next.latestSubmissionId = old.latestSubmissionId;
          }
          next.completedAt = next.status === "DONE" ? (old?.status === "DONE" ? old.completedAt : now) : null;
          next.createdAt = old?.createdAt ?? now;
          next.updatedAt = now; next.version = (old?.version ?? 0) + 1;
          tx.set(ref, next);
        }
        const logId = `${taskId}_${requestId}`;
        tx.create(projectRef.collection("activityLogs").doc(logId), { taskId, actorUid: uid, action,
          previous: old ?? null, next: action === "deleteTask" ? null : { ...payload }, createdAt: now });
        result = { projectId, id: taskId };
        break;
      }
      case "saveMilestone": case "deleteMilestone": {
        if (!manager) denied();
        const milestoneId = payload.id == null ? generatedId : id(payload.id, "milestoneId");
        const ref = projectRef.collection("milestones").doc(milestoneId);
        const old = await tx.get(ref);
        if (!old.exists && payload.version != null && payload.version !== 0) missing();
        if (old.exists) revision(payload, old.data()!);
        if (action === "deleteMilestone") {
          if (!old.exists) missing();
          const linked = await tx.get(projectRef.collection("tasks").where("milestoneId", "==", milestoneId).limit(1));
          if (!linked.empty) throw new HttpsError("failed-precondition", "Unlink milestone tasks before deleting it");
          tx.delete(ref);
        } else tx.set(ref, { title: text(payload.title, "Milestone title"), dueAt: stamp(payload.dueAt), createdAt: old.get("createdAt") ?? now, updatedAt: now, version: (old.get("version") ?? 0) + 1 });
        result = { projectId, id: milestoneId };
        break;
      }
      default: check(false, "Unknown project action");
    }
    return finish();
  });
}

export const projectCommand = onCall(runProjectCommand);
// Preserve the foundation's public callable names for other clients.
export const createInvite = onCall((request) => runProjectCommand({ auth: request.auth, data: { ...request.data, action: "createInvite" } }));
export const respondInvite = onCall((request) => runProjectCommand({ auth: request.auth, data: { ...request.data, action: "respondInvite" } }));
