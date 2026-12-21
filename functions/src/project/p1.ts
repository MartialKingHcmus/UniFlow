import { readSlots, taskAssignee } from "./memberSlots";
import { createHash } from "node:crypto";
import { getApps, initializeApp } from "firebase-admin/app";
import { getFirestore, Timestamp, DocumentData } from "firebase-admin/firestore";
import { CallableRequest, HttpsError, onCall } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import { check, text, id, date } from "./validation";
import { object, list, lines, interval, url, minutes, batch } from "./p1Validation";
import { ProjectGeminiClient } from "../ai/projectGemini";
import { availabilityWindows, meetingCalendar, meetingTimeZone } from "./meetingAvailability";

if (!getApps().length) initializeApp();
const geminiKey = defineSecret("GEMINI_API_KEY");
const denied = () => { throw new HttpsError("permission-denied", "Project permission required"); };
const absent = () => { throw new HttpsError("not-found", "Project item unavailable"); };
const stale = (p: any, old: DocumentData | undefined) => {
  if (p.version !== (old?.version ?? 0)) throw new HttpsError("aborted", "This item changed. Reopen before saving.");
};
const stamp = (n: unknown) => { const ms = date(n); return ms == null ? null : Timestamp.fromMillis(ms); };
const manager = (role: string) => role === "OWNER" || role === "LEADER";
const digest = (s: string) => createHash("sha256").update(s).digest("hex");
type Request = Pick<CallableRequest, "auth" | "data">;

// AI reads no unapproved file/transcript references. Auth/role/quota precede external I/O.
export async function runProjectDraft(request: Request, kind: "assignment" | "minutes", apiKey = geminiKey.value()) {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in required");
  const data = object(request.data), projectId = id(data.projectId), source = text(data.sourceText, "Source", 30000);
  check(data.consent === true, "Confirm permission to send this text to the AI processor");
  const db = getFirestore(), project = db.doc(`projects/${projectId}`);
  const quota = db.doc(`projectAiQuota/${uid}_${new Date().toISOString().slice(0, 10)}`);
  await db.runTransaction(async tx => {
    const [p, me, q] = await tx.getAll(project, project.collection("members").doc(uid), quota);
    if (!p.exists || p.get("deleted")) absent();
    if (!manager(me.get("role"))) denied();
    if (kind === "minutes") {
      const meeting = await tx.get(project.collection("meetings").doc(id(data.meetingId)));
      if (!meeting.exists) absent();
    }
    if ((q.get("count") ?? 0) >= 20) throw new HttpsError("resource-exhausted", "Daily AI limit reached. Use the manual editor.");
    tx.set(quota, { count: (q.get("count") ?? 0) + 1, expiresAt: Timestamp.fromMillis(Date.now() + 2 * 86400000) });
  });
  const result = await new ProjectGeminiClient(apiKey).generate({ operation: "PROJECT_ANALYZER", uid, input: source,
    promptVersion: kind === "minutes" ? "project-minutes-v1"
      : data.singleMilestone === true ? "project-milestone-v1" : "project-assignment-v1" });
  // Roles may change while the provider runs; do not return a draft after revocation.
  const [p, me] = await db.getAll(project, project.collection("members").doc(uid));
  if (!p.exists || p.get("deleted") || !manager(me.get("role"))) denied();
  return result;
}
const aiOptions = { secrets: [geminiKey], timeoutSeconds: 60, maxInstances: 3, concurrency: 4 };
export const analyzeAssignment = onCall(aiOptions, request => runProjectDraft(request, "assignment"));
export const draftMeetingMinutes = onCall(aiOptions, request => runProjectDraft(request, "minutes"));

export async function runP1Command(request: Request) {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in required");
  const data = object(request.data), action = text(data.action, "Action", 40), projectId = id(data.projectId), requestId = id(data.requestId);
  const p = object(data.payload ?? {}), db = getFirestore(), project = db.doc(`projects/${projectId}`);
  const receipt = db.doc(`projectOperations/${uid}_${requestId}`);
  const fingerprint = digest(JSON.stringify({ api: "p1", action, projectId, payload: p }));
  const generatedId = project.collection("resources").doc().id;
  return db.runTransaction(async tx => {
    // Authorize before returning a receipt: revoked members cannot replay old result data.
    const [root, me, prior] = await tx.getAll(project, project.collection("members").doc(uid), receipt);
    if (!root.exists || root.get("deleted")) absent();
    if (!me.exists) denied();
    if (prior.exists) {
      check(prior.get("fingerprint") === fingerprint, "requestId reused with different input");
      return prior.get("result");
    }
    const members = await tx.get(project.collection("members")), memberIds = members.docs.map(m => m.id);
    const canManage = manager(me.get("role")), now = Timestamp.now();
    const discordEvent = action === "createMeeting" || action === "confirmMeeting" ? "meetingConfirmed"
      : action === "rescheduleMeeting" ? "meetingRescheduled"
      : action === "submitTask" ? "submissionPendingReview"
      : action === "reviewSubmission" ? (p.approve === true ? "submissionApproved" : "submissionChangesRequested")
      : null;
    const discord = discordEvent ? await tx.get(db.doc(`projectDiscordIntegrations/${projectId}`)) : null;
    const manage = () => { if (!canManage) denied(); };
    const findMeetingTime = async (desired: ReturnType<typeof interval>, excluding?: string) => {
      const zone = meetingTimeZone(p.timeZone);
      const from = Math.max(desired.startAt, now.toMillis() + 60_000);
      const horizon = from + 14 * 86400000;
      const deadline = root.get("deadlineAt") as Timestamp | null | undefined;
      const to = Math.min(horizon, deadline?.toMillis() ?? horizon);
      const [schedules, meetings] = await Promise.all([
        tx.get(project.collection("availability")),
        tx.get(project.collection("meetings").where("endAt", ">=", stamp(from)))
      ]);
      const booked = meetings.docs.filter(doc => doc.id !== excluding).map(doc => ({
        startAt: (doc.get("startAt") as Timestamp).toMillis(), endAt: (doc.get("endAt") as Timestamp).toMillis()
      }));
      const availability = new Map(schedules.docs.map(doc => [doc.id, doc.data()]));
      const next = meetingCalendar(memberIds.map(member => availability.get(member) ?? {}), zone, booked)
        .next(from, to, desired.endAt - desired.startAt);
      if (!next) throw new HttpsError("failed-precondition", "No common time before the project deadline in the next 14 days.");
      return next;
    };
    const attachment = async () => {
      const documentId = p.documentId == null ? null : id(p.documentId);
      if (!documentId) return { url: url(p.url), documentId: null, fileName: null, sha256: null };
      check(p.url == null || p.url === "", "Choose a file or a URL, not both");
      const ref = project.collection("documents").doc(documentId), document = await tx.get(ref);
      check(document.exists && document.get("status") === "READY" && document.get("projectId") === projectId,
        "Choose a ready file from this project");
      // Serialize new references against file deletion, including empty-query races.
      tx.update(ref, { referenceTouchedAt: now });
      return { url: null, documentId, fileName: document.get("fileName"), sha256: document.get("sha256") };
    };
    let result: Record<string, unknown> = { projectId };
    const log = (taskId: string, before: DocumentData, after: DocumentData) => tx.create(project.collection("activityLogs").doc(`${taskId}_${requestId}`),
      { taskId, actorUid: uid, actorRole: me.get("role"), taskTitle: before.title ?? "", action, previous: before, next: after, createdAt: now });
    switch (action) {
      case "commitPlan": {
        manage(); check(p.confirmed === true, "Review the plan before creating tasks");
        const plan = batch(p, memberIds, readSlots(root.get("slots")));
        const taskIds = plan.tasks.map((_, i) => `${generatedId}_t${i}`), milestoneIds = plan.milestones.map((_, i) => `${generatedId}_m${i}`);
        plan.milestones.forEach((m, i) => tx.create(project.collection("milestones").doc(milestoneIds[i]),
          { ...m, dueAt: stamp(m.dueAt), createdAt: now, updatedAt: now, version: 1 }));
        plan.tasks.forEach(({ milestoneIndex, ...task }, i) => {
          const record = { ...task, dueAt: stamp(task.dueAt), originalDueAt: stamp(task.dueAt),
            milestoneId: milestoneIndex == null ? null : milestoneIds[milestoneIndex], status: "TODO", completedAt: null,
            createdAt: now, updatedAt: now, version: 1 };
          tx.create(project.collection("tasks").doc(taskIds[i]), record);
          log(taskIds[i], {}, record);
        });
        tx.create(project.collection("plans").doc(generatedId), { requirements: plan.requirements, deliverables: plan.deliverables,
          taskIds, milestoneIds, approvedByUid: uid, createdAt: now });
        result = { projectId, id: generatedId, taskIds, milestoneIds }; break;
      }
      case "saveCapacity": {
        const ref = project.collection("capacity").doc(uid), old = await tx.get(ref);
        stale(p, old.data());
        check(typeof p.availableHours === "number" && Number.isFinite(p.availableHours) && p.availableHours >= 0 && p.availableHours <= 1000, "Invalid available hours");
        tx.set(ref, { skills: lines(p.skills, 10), availableHours: p.availableHours, version: (old.get("version") ?? 0) + 1, updatedAt: now }); break;
      }
      case "saveAvailability": {
        const ref = project.collection("availability").doc(uid), old = await tx.get(ref);
        stale(p, old.data()); check(typeof p.consented === "boolean", "Choose sharing consent");
        if ("windows" in p) {
          const timeZone = meetingTimeZone(p.timeZone);
          const windows = p.consented ? availabilityWindows(p.windows, timeZone) : [];
          tx.set(ref, { windows, timeZone, consented: p.consented, updatedAt: now, version: (old.get("version") ?? 0) + 1 });
          break;
        }
        const range = interval(p), intervals = p.consented ? list(p.intervals, 30).map(interval) : [];
        check(intervals.every(i => i.startAt >= range.startAt && i.endAt <= range.endAt), "Free intervals must be inside the shared range");
        // Only explicitly supplied free intervals, scoped to this range. Missing data is UNKNOWN.
        tx.set(ref, { ...range, intervals, consented: p.consented, updatedAt: now, version: (old.get("version") ?? 0) + 1 }); break;
      }
      case "savePoll": {
        manage(); const pollId = p.id == null ? generatedId : id(p.id), ref = project.collection("meetingPolls").doc(pollId), old = await tx.get(ref);
        stale(p, old.data());
        if (old.exists) throw new HttpsError("failed-precondition", "Poll options are immutable. Create a new poll.");
        const options = list(p.options, 10).map(interval); check(options.length > 0, "Add poll options");
        check(options.every(o => o.startAt > now.toMillis()), "Choose future poll options");
        check(new Set(options.map(o => `${o.startAt}:${o.endAt}`)).size === options.length, "Duplicate poll options");
        tx.create(ref, { title: text(p.title, "Poll title"), purpose: text(p.purpose ?? "", "Meeting purpose", 600, true), options, status: "OPEN", createdAt: now, createdBy: uid, version: 1 });
        result.id = pollId; break;
      }
      case "votePoll": {
        const pollId = id(p.pollId), ref = project.collection("meetingPolls").doc(pollId), poll = await tx.get(ref);
        if (!poll.exists) absent();
        check(poll.get("status") === "OPEN", "Poll is closed");
        const choices = list(p.choices, 10); check(choices.every(i => Number.isInteger(i) && i >= 0 && i < poll.get("options").length), "Invalid option");
        check(choices.every(i => poll.get("options")[i].startAt > now.toMillis()), "Poll option expired");
        tx.set(ref.collection("votes").doc(uid), { choices: [...new Set(choices)], updatedAt: now }); break;
      }
      case "confirmMeeting": {
        manage(); const pollId = id(p.pollId), ref = project.collection("meetingPolls").doc(pollId), poll = await tx.get(ref);
        if (!poll.exists) absent(); stale(p, poll.data());
        check(poll.get("status") === "OPEN", "Poll is closed");
        const options = poll.get("options"); check(Number.isInteger(p.optionIndex) && p.optionIndex >= 0 && p.optionIndex < options.length, "Invalid option");
        const option = options[p.optionIndex]; check(option.startAt > now.toMillis(), "Meeting time expired");
        const selected = p.autoSchedule === true ? await findMeetingTime(interval(option), pollId) : option;
        tx.create(project.collection("meetings").doc(pollId), { title: poll.get("title"), purpose: poll.get("purpose") ?? "", startAt: stamp(selected.startAt), endAt: stamp(selected.endAt),
          meetUrl: url(p.meetUrl ?? "", true) || null, confirmedByUid: uid, createdAt: now, version: 1 });
        tx.update(ref, { status: "CONFIRMED", version: poll.get("version") + 1, selectedIndex: p.optionIndex });
        result.id = pollId; break;
      }
      case "createMeeting": {
        manage();
        const desired = interval(p);
        check(desired.startAt > now.toMillis(), "Choose a future meeting");
        const selected = p.autoSchedule === true ? await findMeetingTime(desired) : desired;
        tx.create(project.collection("meetings").doc(generatedId), {
          title: text(p.title, "Meeting title"), purpose: text(p.purpose ?? "", "Meeting purpose", 600, true),
          startAt: stamp(selected.startAt), endAt: stamp(selected.endAt), meetUrl: url(p.meetUrl ?? "", true) || null,
          confirmedByUid: uid, createdAt: now, version: 1
        });
        result.id = generatedId; break;
      }
      case "rescheduleMeeting": {
        manage(); const ref = project.collection("meetings").doc(id(p.meetingId)), old = await tx.get(ref);
        if (!old.exists) absent(); stale(p, old.data());
        const desired = interval({ startAt: old.get("startAt").toMillis(), endAt: old.get("endAt").toMillis() });
        check(desired.startAt > now.toMillis(), "Choose an upcoming meeting");
        const shift = 60_000;
        const selected = await findMeetingTime({ startAt: desired.startAt + shift, endAt: desired.endAt + shift }, ref.id);
        tx.update(ref, { startAt: stamp(selected.startAt), endAt: stamp(selected.endAt), updatedAt: now, version: old.get("version") + 1 });
        result = { projectId, id: ref.id, ...selected }; break;
      }
      case "updateMeetLink": {
        manage(); const ref = project.collection("meetings").doc(id(p.meetingId)), old = await tx.get(ref);
        if (!old.exists) absent(); stale(p, old.data());
        tx.update(ref, { meetUrl: url(p.meetUrl ?? "", true) || null, purpose: text(p.purpose ?? old.get("purpose") ?? "", "Meeting purpose", 600, true), updatedAt: now, version: old.get("version") + 1 }); break;
      }
      case "publishMinutes": {
        manage(); check(p.confirmed === true, "Review before publishing");
        const meetingId = id(p.meetingId), meeting = await tx.get(project.collection("meetings").doc(meetingId));
        if (!meeting.exists) absent();
        const ref = project.collection("meetingMinutes").doc(meetingId), old = await tx.get(ref); stale(p, old.data());
        const content = minutes(p.minutes, memberIds);
        check(content.topics.length + content.openIssues.length + content.decisions.length + content.actionItems.length > 0, "Minutes are empty");
        tx.set(ref, { ...content, actionItems: content.actionItems.map(a => ({ ...a, dueAt: stamp(a.dueAt) })), approvedByUid: uid,
          publishedAt: old.get("publishedAt") ?? now, updatedAt: now, version: (old.get("version") ?? 0) + 1 }); break;
      }
      case "addComment": {
        const taskId = id(p.taskId), task = await tx.get(project.collection("tasks").doc(taskId)); if (!task.exists) absent();
        tx.create(project.collection("tasks").doc(taskId).collection("comments").doc(generatedId),
          { authorUid: uid, body: text(p.body, "Comment", 2000), createdAt: now }); result.id = generatedId; break;
      }
      case "saveResource": {
        manage(); const resourceId = p.id == null ? generatedId : id(p.id), ref = project.collection("resources").doc(resourceId), old = await tx.get(ref); stale(p, old.data());
        const taskId = p.taskId == null ? null : id(p.taskId);
        if (taskId && !(await tx.get(project.collection("tasks").doc(taskId))).exists) absent();
        const attached = await attachment();
        tx.set(ref, { title: text(p.title, "Resource title"), ...attached, taskId, createdBy: old.get("createdBy") ?? uid,
          createdAt: old.get("createdAt") ?? now, updatedAt: now, version: (old.get("version") ?? 0) + 1 }); result.id = resourceId; break;
      }
      case "deleteResource": {
        manage(); const ref = project.collection("resources").doc(id(p.id)), old = await tx.get(ref); if (!old.exists) absent(); stale(p, old.data());
        const linked = await tx.get(project.collection("deliverables").where("resourceId", "==", ref.id).limit(1));
        check(linked.empty, "Unlink this resource from final checklist first"); tx.delete(ref); break;
      }
      case "submitTask": {
        const taskId = id(p.taskId), ref = project.collection("tasks").doc(taskId), task = await tx.get(ref); if (!task.exists) absent(); stale(p, task.data());
        if (taskAssignee(task.data()!, readSlots(root.get("slots"))) !== uid) denied();
        check(task.get("status") !== "DONE" && task.get("status") !== "REVIEW", "Reopen or wait for the current review");
        const attached = await attachment();
        const submission = { taskId, authorUid: uid, ...attached, note: text(p.note ?? "", "Submission note", 2000, true),
          status: "PENDING", createdAt: now, version: 1, taskVersion: task.get("version") + 1 };
        tx.create(project.collection("submissions").doc(generatedId), submission);
        const changes = { status: "REVIEW", completedAt: null, reviewRequired: true, latestSubmissionId: generatedId, version: task.get("version") + 1, updatedAt: now };
        tx.update(ref, changes); log(taskId, task.data()!, changes); result.id = generatedId; break;
      }
      case "reviewSubmission": {
        manage(); check(p.approve === true || p.approve === false, "Choose a review decision");
        const ref = project.collection("submissions").doc(id(p.submissionId)), submission = await tx.get(ref); if (!submission.exists) absent(); stale(p, submission.data());
        if (submission.get("authorUid") === uid) denied();
        check(submission.get("status") === "PENDING", "Submission already reviewed");
        const taskId = submission.get("taskId"), taskRef = project.collection("tasks").doc(taskId), task = await tx.get(taskRef);
        if (!task.exists) absent();
        check(task.get("latestSubmissionId") === ref.id && task.get("status") === "REVIEW", "Submission is no longer current");
        const comment = text(p.comment ?? "", "Review comment", 2000, p.approve);
        tx.update(ref, { status: p.approve ? "APPROVED" : "CHANGES_REQUESTED", comment, reviewedByUid: uid, reviewedAt: now, version: submission.get("version") + 1 });
        const changes = { status: p.approve ? "DONE" : "IN_PROGRESS", completedAt: p.approve ? now : null, version: task.get("version") + 1, updatedAt: now };
        tx.update(taskRef, changes); log(taskId, task.data()!, changes); break;
      }
      case "saveDeliverable": {
        manage(); const deliverableId = p.id == null ? generatedId : id(p.id), ref = project.collection("deliverables").doc(deliverableId), old = await tx.get(ref); stale(p, old.data());
        const taskId = p.taskId == null ? null : id(p.taskId), resourceId = p.resourceId == null ? null : id(p.resourceId);
        if (taskId && !(await tx.get(project.collection("tasks").doc(taskId))).exists) absent();
        if (resourceId && !(await tx.get(project.collection("resources").doc(resourceId))).exists) absent();
        check(typeof p.checked === "boolean" && typeof p.externallySubmitted === "boolean", "Confirm checklist state");
        const expectedFileName = text(p.expectedFileName ?? "", "Expected filename", 200, true), actualFileName = text(p.actualFileName ?? "", "Actual filename", 200, true);
        if (p.checked && expectedFileName) check(actualFileName === expectedFileName, "Filename does not match the requirement");
        tx.set(ref, { title: text(p.title, "Requirement", 500), taskId, resourceId, expectedFileName, actualFileName, checked: p.checked,
          externallySubmitted: p.externallySubmitted, confirmedByUid: uid, updatedAt: now, version: (old.get("version") ?? 0) + 1 }); result.id = deliverableId; break;
      }
      case "deleteDeliverable": {
        manage(); const ref = project.collection("deliverables").doc(id(p.id)), old = await tx.get(ref); if (!old.exists) absent(); stale(p, old.data()); tx.delete(ref); break;
      }
      default: check(false, "Unknown P1 action");
    }
    if (discordEvent && discord?.get("status") === "ACTIVE" && discord.get("events")?.[discordEvent] === true) {
      tx.create(db.collection("projectDiscordOutbox").doc(digest(`${uid}_${requestId}`)), {
        projectId, eventType: discordEvent, connectionId: discord.get("connectionId") ?? null,
        state: "PENDING", attempts: 0, dispatchAt: now, createdAt: now
      });
    }
    tx.create(receipt, { uid, fingerprint, result, createdAt: now, expiresAt: Timestamp.fromMillis(now.toMillis() + 30 * 86400000) });
    return result;
  });
}
export const projectP1Command = onCall({ timeoutSeconds: 30, maxInstances: 5 }, runP1Command);
export const publishMeetingMinutes = onCall(request => runP1Command({ ...request, data: { ...request.data, action: "publishMinutes" } }));
