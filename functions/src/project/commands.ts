import { createHash, randomBytes } from "node:crypto";
import { getApps, initializeApp } from "firebase-admin/app";
import { getFirestore, Timestamp, DocumentData } from "firebase-admin/firestore";
import { HttpsError, onCall, CallableRequest } from "firebase-functions/v2/https";
import { check, text, id, date, checklist, statuses, priorities } from "./validation";
import { blueprintCommit } from "./projectBlueprint";
import { projectTemplate, templateLocale, templateStarters } from "./projectTemplates";
import { initialSlots, readSlots, slotDetails, taskAssignee, taskAssignment } from "./memberSlots";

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
  check(typeof icon === "string" && ["folder", "book", "calendar", "chart", "compass", "code", "target", "lab", "design", "team", "rocket"].includes(icon), "Invalid project icon");
  check(typeof iconColor === "string" && ["theme", "secondary", "tertiary", "neutral", "red", "orange", "gold", "green", "teal", "blue", "violet", "pink"].includes(iconColor), "Invalid project icon color");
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
    if (action === "requestJoin" || action === "previewInvite") {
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
    const slots = readSlots(project?.slots);
    const manager = me?.role === "OWNER" || me?.role === "LEADER";
    let result: Record<string, unknown> = { projectId };
    const userRef = (memberUid: string) => db.collection("users").doc(memberUid).collection("projectRefs").doc(projectId);
    const memberRef = (memberUid: string) => projectRef.collection("members").doc(memberUid);
    const summary = (p: DocumentData, role: string, memberCount = members.size) => ({
      title: p.title, deadlineAt: p.deadlineAt ?? null, role, ownerUid: p.ownerUid,
      icon: p.icon ?? "folder", iconColor: p.iconColor ?? "theme", memberCount,
      courseId: p.courseId ?? null, courseName: p.courseName ?? "", linkedCourseName: p.linkedCourseName ?? "",
      templateId: p.templateId ?? "standard"
    });
    const updateRosterSummaries = (memberCount: number, departing?: string) => {
      members.docs.filter(member => member.id !== departing).forEach(member =>
        tx.set(userRef(member.id), summary(project!, member.get("role"), memberCount)));
    };
    const readCourseName = async (owner: string, courseId: string | null, mustExist = true) => {
      if (courseId == null) return "";
      const course = await tx.get(db.doc(`users/${owner}/courses/${courseId}`));
      if (!course.exists && mustExist) denied("Course must belong to the project owner");
      const name = course.get("courseName");
      return typeof name === "string" ? name.trim() : "";
    };
    const saveSlots = (updated: typeof slots) => tx.update(projectRef, { slots: updated, version: project!.version + 1, updatedAt: now });
    const setRole = (target: string, role: string) => {
      if (target === project!.ownerUid) return;
      tx.update(memberRef(target), { role });
      tx.set(userRef(target), summary(project!, role));
    };
    const finish = () => { tx.create(receipt, { uid, fingerprint, result, createdAt: now, expiresAt: Timestamp.fromMillis(now.toMillis() + 30 * 86400000) }); return result; };

    if (action === "createProject") {
      if (projectSnap.exists) throw new HttpsError("already-exists", "Project already exists");
      const courseId = payload.courseId == null ? null : id(payload.courseId, "courseId");
      const linkedCourseName = await readCourseName(uid, courseId);
      const deadline = stamp(payload.deadlineAt);
      const templateId = projectTemplate(payload.templateId), locale = templateLocale(payload.templateLocale);
      check(payload.blueprint == null || deadline != null, "The AI plan needs a deadline");
      const blueprint = payload.blueprint == null ? null : blueprintCommit(payload.blueprint, deadline!.toMillis(), now.toMillis(), templateId, locale);
      const placeholders = blueprint?.slots ?? initialSlots(payload.slots);
      const p = { ownerUid: uid, title: text(payload.title, "Project title"), description: text(payload.description ?? "", "Description", 4000, true),
        courseId, linkedCourseName, courseName: text(payload.courseName ?? "", "Course name", 120, true), templateId, ...projectAppearance(payload),
        slots: placeholders.map(slot => slot.id === blueprint?.ownerSlotId ? { ...slot, memberUid: uid } : slot),
        deadlineAt: deadline, createdAt: now, updatedAt: now, version: 1, deleted: false };
      tx.create(projectRef, p);
      tx.create(memberRef(uid), { role: "OWNER", email: request.auth?.token.email ?? "", joinedAt: now, projectActive: true });
      tx.create(userRef(uid), summary(p, "OWNER", 1));
      const milestones = projectRef.collection("milestones"), tasks = projectRef.collection("tasks");
      const initial = { createdAt: now, updatedAt: now, version: 1 };
      if (blueprint == null) templateStarters(templateId, locale).forEach((stage, index) => {
        const milestoneId = `template-${index + 1}`;
        tx.create(milestones.doc(milestoneId), { ...initial, title: stage.title, dueAt: null });
        stage.tasks.forEach((title, offset) => {
          tx.create(tasks.doc(`${milestoneId}-task-${offset + 1}`), {
            ...initial, title, milestoneId, description: "", assigneeUid: null, dueAt: null, originalDueAt: null,
            status: "TODO", priority: "MEDIUM", estimatedHours: 0, checklist: [], completedAt: null
          });
        });
      });
      const savedMilestones = new Set<string>();
      blueprint?.weeks.forEach((week, index) => {
        const windowId = `plan-week-${index + 1}`;
        const milestoneId = week.phaseIndex == null ? windowId : `plan-phase-${week.phaseIndex + 1}`;
        const dueAt = stamp(week.dueAt);
        if (!savedMilestones.has(milestoneId)) {
          tx.create(milestones.doc(milestoneId), { ...initial,
            title: week.phaseTitle ?? week.milestone, dueAt: week.phaseDueAt == null ? dueAt : stamp(week.phaseDueAt)
          });
          savedMilestones.add(milestoneId);
        }
        week.tasks.forEach((task, offset) => {
          const { assignee, ...work } = task;
          const assigneeSlotId = assignee > 0 ? `slot-${assignee}` : blueprint.ownerRole ? "slot-owner" : null;
          tx.create(tasks.doc(`${windowId}-task-${offset + 1}`), {
            ...initial, ...work, milestoneId, assigneeUid: assigneeSlotId == null ? uid : null,
            ...(assigneeSlotId == null ? {} : { assigneeSlotId }),
            dueAt, originalDueAt: dueAt, status: "TODO", priority: "MEDIUM", completedAt: null,
          });
        });
        tx.create(projectRef.collection("meetingPolls").doc(windowId), {
          title: week.meetingTitle, purpose: week.purpose, status: "OPEN", createdBy: uid, createdAt: now, version: 1,
          options: [{ startAt: week.meetingStart, endAt: week.meetingEnd }]
        });
      });
      return finish();
    }
    if (!project || project.deleted) missing();
    if (action === "previewInvite" || action === "requestJoin") {
      if (me) throw new HttpsError("already-exists", "You are already a member");
      const availableSlots = slots.flatMap((slot, index) => slot.memberUid == null
        ? [{ id: slot.id, name: slot.name, role: slot.role, number: index + 1 }] : []);
      if (action === "previewInvite") return { projectId, requiresSlot: slots.length > 0, slots: availableSlots };
      const slotId = payload.slotId == null ? null : id(payload.slotId, "slotId");
      check(!slots.length || availableSlots.some(slot => slot.id === slotId), "Choose an available placeholder");
      check(slotId == null || availableSlots.some(slot => slot.id === slotId), "Placeholder is unavailable");
      const joinRef = projectRef.collection("joinRequests").doc(uid);
      const previous = await tx.get(joinRef);
      if (previous.get("status") === "PENDING" && (previous.get("slotId") ?? null) === slotId) {
        throw new HttpsError("already-exists", "Your request is awaiting approval");
      }
      tx.set(joinRef, { uid, email: request.auth?.token.email ?? "", slotId, status: "PENDING", createdAt: now });
      result = { projectId, message: "Request sent. A project leader must approve it." };
      return finish();
    }
    if (!me) denied();

    switch (action) {
      case "readProjectCourse":
        return { projectId, courseName: project.courseName || project.linkedCourseName ||
          await readCourseName(project.ownerUid, project.courseId ?? null, false) };
      case "updateProject": {
        if (!manager) denied();
        revision(payload, project!);
        if ("templateId" in payload && projectTemplate(payload.templateId) !== projectTemplate(project.templateId)) {
          throw new HttpsError("failed-precondition", "The project template is locked after creation");
        }
        const oldCourseId = project.courseId ?? null;
        const courseId = !("courseId" in payload) ? oldCourseId : payload.courseId == null ? null : id(payload.courseId, "courseId");
        const courseChanged = courseId !== oldCourseId;
        const refreshedCourseName = await readCourseName(project.ownerUid, courseId, courseChanged);
        const linkedCourseName = refreshedCourseName || (!courseChanged && courseId != null ? project.linkedCourseName ?? "" : "");
        const changes = { title: text(payload.title, "Project title"), description: text(payload.description ?? "", "Description", 4000, true),
          courseId, linkedCourseName, courseName: text(payload.courseName ?? project!.courseName ?? "", "Course name", 120, true),
          ...projectAppearance(payload, project), deadlineAt: stamp(payload.deadlineAt), updatedAt: now, version: project!.version + 1 };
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
          const slotId = join.get("slotId") ?? null;
          const slot = slots.find(item => item.id === slotId);
          if (slotId != null && (!slot || slot.memberUid != null)) {
            throw new HttpsError("failed-precondition", "The requested placeholder is already taken");
          }
          const role = slot?.role ?? "MEMBER";
          if (role === "LEADER" && me.role !== "OWNER") denied("Only the owner may approve a leader placeholder");
          if (slot) saveSlots(slots.map(item => item.id === slot.id ? { ...item, memberUid: target } : item));
          tx.create(memberRef(target), { role, email: join.get("email"), joinedAt: now, projectActive: true });
          tx.create(userRef(target), summary(project!, role, members.size + 1));
          updateRosterSummaries(members.size + 1);
        }
        tx.update(joinRef, { status: payload.accept ? "APPROVED" : "REJECTED", respondedAt: now, respondedBy: uid });
        break;
      }
      case "saveMemberSlot": {
        if (!manager) denied();
        revision(payload, project!);
        const existing = payload.slotId == null ? undefined : slots.find(slot => slot.id === id(payload.slotId, "slotId"));
        check(payload.slotId == null || existing, "Placeholder is unavailable");
        const details = slotDetails(payload);
        if (me.role !== "OWNER" && (details.role === "LEADER" || existing?.role === "LEADER")) denied();
        if (!existing) {
          check(slots.length < (slots.some(slot => slot.memberUid === project.ownerUid || slot.id === "slot-owner") ? 30 : 29),
            "No more member placeholders can be added");
          saveSlots([...slots, { id: generatedId, ...details, memberUid: null }]);
        } else {
          saveSlots(slots.map(slot => slot.id === existing.id ? { ...slot, ...details } : slot));
          if (existing.memberUid && existing.role !== details.role) setRole(existing.memberUid, details.role);
        }
        break;
      }
      case "claimOwnerSlot": {
        if (me.role !== "OWNER") denied();
        revision(payload, project!);
        const slotId = payload.slotId == null ? null : id(payload.slotId, "slotId");
        check(slotId == null || slots.some(slot => slot.id === slotId && (slot.memberUid == null || slot.memberUid === uid)),
          "Choose a vacant placeholder");
        saveSlots(slots.map(slot => slot.id === slotId ? { ...slot, memberUid: uid }
          : slot.memberUid === uid ? { ...slot, memberUid: null } : slot));
        break;
      }
      case "swapMemberSlots": {
        if (!manager) denied();
        revision(payload, project!);
        const first = slots.find(slot => slot.id === id(payload.firstSlotId, "firstSlotId"));
        const second = slots.find(slot => slot.id === id(payload.secondSlotId, "secondSlotId"));
        check(first && second && first.id !== second.id && first.memberUid && second.memberUid, "Choose two occupied placeholders");
        if (me.role !== "OWNER" && (first.role === "LEADER" || second.role === "LEADER" ||
            first.memberUid === project.ownerUid || second.memberUid === project.ownerUid)) denied();
        saveSlots(slots.map(slot => slot.id === first.id ? { ...slot, memberUid: second.memberUid }
          : slot.id === second.id ? { ...slot, memberUid: first.memberUid } : slot));
        setRole(first.memberUid, second.role);
        setRole(second.memberUid, first.role);
        break;
      }
      case "changeRole": case "removeMember": {
        if (me.role !== "OWNER") denied();
        const target = id(payload.uid, "uid");
        check(target !== project!.ownerUid, "The owner cannot be removed or demoted");
        check(members.docs.some((m) => m.id === target), "Member not found");
        const slot = slots.find(item => item.memberUid === target);
        if (action === "changeRole") {
          check(payload.role === "LEADER" || payload.role === "MEMBER", "Invalid role");
          setRole(target, payload.role);
          if (slot) saveSlots(slots.map(item => item.id === slot.id ? { ...item, role: payload.role } : item));
        } else {
          const assigned = await tx.get(projectRef.collection("tasks").where("assigneeUid", "==", target).limit(1));
          if (!assigned.empty) throw new HttpsError("failed-precondition", "Reassign this member's tasks before removing them");
          if (slot) saveSlots(slots.map(item => item.id === slot.id ? { ...item, memberUid: null } : item));
          tx.delete(memberRef(target)); tx.delete(userRef(target));
          updateRosterSummaries(members.size - 1, target);
          tx.delete(projectRef.collection("availability").doc(target));
          tx.delete(projectRef.collection("capacity").doc(target));
        }
        break;
      }
      case "leaveProject": {
        if (me.role === "OWNER") denied("The owner cannot leave the project");
        check(payload.confirmed === true, "Confirm leaving the project");
        if (slots.some(slot => slot.memberUid === uid)) {
          saveSlots(slots.map(slot => slot.memberUid === uid ? { ...slot, memberUid: null } : slot));
        }
        tx.delete(memberRef(uid));
        tx.delete(userRef(uid));
        updateRosterSummaries(members.size - 1, uid);
        tx.delete(projectRef.collection("availability").doc(uid));
        tx.delete(projectRef.collection("capacity").doc(uid));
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
        if (!manager && (!old || taskAssignee(old, slots) !== uid || action === "deleteTask")) denied();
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
            const assignment = taskAssignment(
              !("assigneeSlotId" in payload) && old?.assigneeSlotId
                ? { assigneeSlotId: old.assigneeSlotId }
                : payload,
              slots, members.docs.map(member => member.id));
            const milestoneId = payload.milestoneId == null ? null : id(payload.milestoneId, "milestoneId");
            if (milestoneId && !(await tx.get(projectRef.collection("milestones").doc(milestoneId))).exists) check(false, "Milestone not found");
            check(priorities.includes(payload.priority), "Invalid priority");
            check(typeof payload.estimatedHours === "number" && Number.isFinite(payload.estimatedHours) && payload.estimatedHours >= 0 && payload.estimatedHours <= 1000, "Estimated hours must be 0–1000");
            const dueAt = stamp(payload.dueAt);
            next = { title: text(payload.title, "Task title"), description: text(payload.description ?? "", "Description", 4000, true),
              ...assignment, milestoneId, dueAt, originalDueAt: old ? (old.originalDueAt ?? null) : dueAt,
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
        tx.create(projectRef.collection("activityLogs").doc(logId), { taskId, actorUid: uid, actorRole: me.role, taskTitle: payload.title ?? old?.title ?? "", action,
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
          const linked = await tx.get(projectRef.collection("tasks").where("milestoneId", "==", milestoneId).limit(201));
          if (!linked.empty) {
            if (payload.confirmed !== true || !Array.isArray(payload.taskIds)) {
              throw new HttpsError("failed-precondition", "Confirm deletion of the milestone and its linked tasks");
            }
            check(linked.size <= 200, "Unlink some tasks before deleting this milestone");
            const expected = new Set(payload.taskIds.map((value: unknown) => id(value, "taskId")));
            if (expected.size !== linked.size || linked.docs.some(task => !expected.has(task.id))) {
              throw new HttpsError("aborted", "Linked tasks changed. Review the milestone before confirming again.");
            }
            const detached = [];
            for (let offset = 0; offset < linked.size; offset += 30) {
              const taskIds = linked.docs.slice(offset, offset + 30).map(task => task.id);
              for (const collection of ["resources", "deliverables"]) {
                const references = await tx.get(projectRef.collection(collection).where("taskId", "in", taskIds).limit(450));
                detached.push(...references.docs);
              }
            }
            check(linked.size * 2 + detached.length + 2 <= 450, "Unlink some assets or tasks before deleting this milestone");
            detached.forEach(asset => tx.update(asset.ref, { taskId: null, updatedAt: now, version: (asset.get("version") ?? 0) + 1 }));
            linked.docs.forEach(task => {
              tx.delete(task.ref);
              tx.create(projectRef.collection("activityLogs").doc(`${task.id}_${requestId}`), {
                taskId: task.id, actorUid: uid, actorRole: me.role, taskTitle: task.get("title"),
                action: "deleteTask", previous: task.data(), next: null, createdAt: now
              });
            });
          } else if (Array.isArray(payload.taskIds) && payload.taskIds.length > 0) {
            throw new HttpsError("aborted", "Linked tasks changed. Review the milestone before confirming again.");
          }
          tx.delete(ref);
        } else {
          const selection = payload.taskLinks;
          if (selection != null) {
            check(Array.isArray(selection) && selection.length <= 200, "Choose up to 200 task link changes");
            const changes: { id: string; linked: boolean; version: unknown }[] = selection.map((entry: any) => {
              check(entry && typeof entry.linked === "boolean", "Choose whether to link each task");
              return { id: id(entry.id, "taskId"), linked: entry.linked as boolean, version: entry.version };
            });
            check(new Set(changes.map(change => change.id)).size === changes.length, "Duplicate task link");
            const tasks = changes.length === 0 ? [] : await tx.getAll(...changes.map(change => projectRef.collection("tasks").doc(change.id)));
            tasks.forEach((task, index) => {
              const change = changes[index];
              if (!task.exists) missing();
              revision(change, task.data()!);
              if (!change.linked && task.get("milestoneId") !== milestoneId) {
                throw new HttpsError("aborted", "Task is no longer linked to this milestone");
              }
              const next = { milestoneId: change.linked ? milestoneId : null, updatedAt: now, version: task.get("version") + 1 };
              tx.update(task.ref, next);
              tx.create(projectRef.collection("activityLogs").doc(`${task.id}_${requestId}`), {
                taskId: task.id, actorUid: uid, actorRole: me.role, taskTitle: task.get("title"), action: "saveTask",
                previous: task.data(), next: { ...next, status: task.get("status") }, createdAt: now
              });
            });
          }
          tx.set(ref, { title: text(payload.title, "Milestone title"), dueAt: stamp(payload.dueAt),
            createdAt: old.get("createdAt") ?? now, updatedAt: now, version: (old.get("version") ?? 0) + 1 });
        }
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
