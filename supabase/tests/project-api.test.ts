import "../functions/project-api/bootstrap.ts";
import assert from "node:assert/strict";
import { createHash, randomUUID } from "node:crypto";
import { getFirestore, Timestamp } from "npm:firebase-admin@14.5.1/firestore";
import { TokenVerifier, TrackSource } from "npm:livekit-server-sdk@2.21.0";
import { getAuth } from "npm:firebase-admin@14.5.1/auth";
import { createHandler } from "../functions/project-api/handler.ts";
import { boundedBody, PrivateStorage } from "../functions/project-api/storage.ts";

// Real local Firebase Auth/Firestore; an HTTP Storage fixture, NOT a hosted Supabase acceptance test.
Deno.test("Supabase gateway: Firebase identity, existing commands, private file lifecycle and revocation", async () => {
  assert.equal(Deno.env.get("UNIFLOW_LOCAL_TEST"), "true");
  const objects = new Map<string, Uint8Array>(); let calls = 0;
  let privateRepo = false;
  let githubRequests = 0;
  let discordRequests = 0;
  let discordStatus = 204;
  const discordBodies: Record<string, unknown>[] = [];
  const storage = Deno.serve({ hostname: "127.0.0.1", port: 0, onListen() {} }, async request => {
    calls++;
    assert.equal(request.headers.get("authorization"), "Bearer local-storage-fixture");
    const path = decodeURIComponent(new URL(request.url).pathname);
    if (request.method === "DELETE") {
      for (const p of (await request.json()).prefixes) objects.delete(`project-files/${p}`);
      return Response.json([]);
    }
    const key = path.replace(/^\/storage\/v1\/object\/(authenticated\/)?/, "");
    if (request.method === "POST") {
      assert.equal(request.headers.get("x-upsert"), "false");
      if (objects.has(key)) return Response.json({ statusCode: "409", error: "Duplicate" }, { status: 400 });
      objects.set(key, new Uint8Array(await request.arrayBuffer())); return Response.json({ Key: key });
    }
    const bytes = objects.get(key);
    return bytes ? new Response(new Uint8Array(bytes)) : Response.json({ statusCode: "404" }, { status: 400 });
  });
  try {
    const githubFetch: typeof fetch = async (input, init) => {
      const url = new URL(String(input));
      if (url.origin === "https://discord.com") {
        if (init?.method === "PATCH") {
          const branding = JSON.parse(String(init.body));
          assert.match(branding.name, /^UniFlow \| /);
          assert.match(branding.avatar, /^data:image\/png;base64,/);
          return Response.json({ name: branding.name });
        }
        discordRequests++;
        discordBodies.push(JSON.parse(String(init?.body)));
        return new Response(null, { status: discordStatus, headers: discordStatus === 429 ? { "retry-after": "12" } : {} });
      }
      githubRequests++;
      assert.equal(url.origin, "https://api.github.com");
      if (url.pathname === "/user/12345") return Response.json({ id: 12345, login: "example" });
      if (url.pathname === "/users/example/repos") {
        assert.equal(url.searchParams.get("type"), "owner");
        const page = url.searchParams.get("page");
        return Response.json([
          { id: page === "1" ? 91 : 95, name: page === "1" ? "repo" : "older", private: false, owner: { id: 12345 } },
          { id: 92, name: "private", private: true, owner: { id: 12345 } },
          { id: 93, name: "different-owner", private: false, owner: { id: 99 } }
        ], { headers: page === "1" ? { Link: '<https://api.github.com/users/example/repos?page=2>; rel="next"' } : {} });
      }
      if (url.pathname === "/repos/limited/repo") {
        return new Response(null, { status: 429, headers: { "retry-after": "12" } });
      }
      if (url.pathname === "/repos/example/repo/commits") {
        const date = new Date(Date.now() - 60_000).toISOString();
        return Response.json([
          { sha: "a", commit: { committer: { date } }, author: { id: 12345 } },
          { sha: "a", commit: { committer: { date } }, author: { id: 12345 } },
          { sha: "b", commit: { committer: { date } }, author: { id: 6789 } },
          { sha: "c", commit: { committer: { date: "2000-01-01" } }, author: { id: 12345 } }
        ]);
      }
      if (url.pathname.startsWith("/repos/") && !url.pathname.endsWith("/issues") && !url.pathname.endsWith("/pulls")) {
        const isPrivateFixture = url.pathname === "/repos/private/repo";
        return Response.json({ id: isPrivateFixture ? 92 : 91, full_name: isPrivateFixture ? "private/repo" : "example/repo",
          html_url: `https://github.com/${isPrivateFixture ? "private/repo" : "example/repo"}`, private: isPrivateFixture || privateRepo });
      }
      if (url.pathname === "/repos/example/repo/issues") {
        const page = url.searchParams.get("page");
        return Response.json([
          { number: 7, title: `Issue page ${page}`, state: "open", html_url: "https://github.com/example/repo/issues/7", updated_at: "2026-12-21T00:00:00Z" },
          { number: 8, title: "Pull request in issue endpoint", state: "open", html_url: "https://github.com/example/repo/pull/8",
            updated_at: "2026-12-21T00:00:00Z", pull_request: { url: "https://api.github.com/repos/example/repo/pulls/8" } },
        ], { headers: page === "1" ? { Link: '<https://api.github.com/repos/example/repo/issues?page=2>; rel="next"' } : {} });
      }
      if (url.pathname === "/repos/example/repo/pulls") {
        const page = url.searchParams.get("page");
        return Response.json([{ number: 9, title: `Pull request page ${page}`, state: "open", html_url: "https://github.com/example/repo/pull/9",
          updated_at: "2026-12-21T00:00:00Z", merged_at: null }],
        { headers: page === "1" ? { Link: '<https://api.github.com/repos/example/repo/pulls?page=2>; rel="next"' } : {} });
      }
      throw new Error(`Unexpected GitHub request: ${url.pathname}`);
    };
    const store = new PrivateStorage(`http://127.0.0.1:${storage.addr.port}`, "local-storage-fixture"), handler = createHandler(store, githubFetch);
    const account = async () => {
      const response = await fetch("http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-only", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email: `edge-${randomUUID()}@example.test`, password: "Test-only-12345", returnSecureToken: true }),
      }); assert.equal(response.status, 200); return await response.json();
    };
    const owner = await account(), member = await account(), outsider = await account();
    const pid = randomUUID(), did = randomUUID();
    let checks = 0;
    const invoke = async (user: any, name: string, data: unknown, expected?: string) => {
      const response = await handler(new Request(`http://localhost/functions/v1/project-api/${name}`, { method: "POST",
        headers: { "Content-Type": "application/json", ...(user ? { Authorization: `Bearer ${user.idToken}` } : {}) }, body: JSON.stringify({ data }) }));
      const body = await response.json(); checks++;
      if (expected) assert.equal(body.error?.status, expected, JSON.stringify(body));
      else assert.equal(body.error, undefined, JSON.stringify(body));
      return body.result;
    };
    const command = (user: any, action: string, payload: unknown, expected?: string) => invoke(user, "projectCommand", { projectId: pid, action, payload, requestId: randomUUID() }, expected);
    const templateProject = randomUUID();
    const templateCommand = (action: string, payload: unknown, expected?: string) =>
      invoke(owner, "projectCommand", { projectId: templateProject, action, payload, requestId: randomUUID() }, expected);
    await templateCommand("createProject", { title: "Invalid template", templateId: "invented" }, "INVALID_ARGUMENT");
    await templateCommand("createProject", { title: "Kanban fixture", templateId: "kanban", templateLocale: "vi" });
    const templateRoot = getFirestore().doc(`projects/${templateProject}`);
    assert.equal((await templateRoot.get()).get("templateId"), "kanban");
    assert.equal((await templateRoot.collection("milestones").doc("template-1").get()).get("title"), "Luồng công việc Kanban");
    assert.equal((await templateRoot.collection("tasks").get()).size, 3);
    assert.equal((await getFirestore().doc(`users/${owner.localId}/projectRefs/${templateProject}`).get()).get("templateId"), "kanban");
    await templateCommand("updateProject", { title: "Forbidden edit", version: 1, templateId: "scrum" }, "FAILED_PRECONDITION");
    await templateCommand("updateProject", { title: "Renamed Kanban fixture", version: 1 });
    assert.equal((await templateRoot.get()).get("templateId"), "kanban");
    await command(null, "createProject", { title: "Denied" }, "UNAUTHENTICATED");
    await invoke({ idToken: "not-a-firebase-token" }, "projectCommand", {}, "UNAUTHENTICATED");
    await command(owner, "createProject", { title: "Supabase adapter test", slots: [
      { name: "Implementation", role: "MEMBER" }, { name: "Testing", role: "MEMBER" }
    ] });
    const db = getFirestore(), project = db.doc(`projects/${pid}`), doc = project.collection("documents").doc(did);
    const ownSummary = db.doc(`users/${owner.localId}/projectRefs/${pid}`);
    const memberSummary = db.doc(`users/${member.localId}/projectRefs/${pid}`);
    assert.equal((await project.get()).get("ownerUid"), owner.localId);
    assert.equal((await ownSummary.get()).get("memberCount"), 1);
    await db.doc(`users/${owner.localId}/courses/course-1`).set({ courseName: "Software Engineering", semesterId: "semester-1" });
    await command(owner, "claimOwnerSlot", { slotId: "slot-1", version: 1 });
    await command(owner, "updateProject", { title: "Supabase adapter test", courseId: "course-1", courseName: "Capstone", version: 2 });
    assert.equal((await project.get()).get("courseName"), "Capstone");
    const invite = await command(owner, "createInvite", { hours: 1 });
    await invoke(member, "projectCommand", { projectId: "", action: "requestJoin", payload: { code: invite.code, slotId: "slot-2" }, requestId: randomUUID() });
    await command(owner, "respondInvite", { uid: member.localId, accept: true });
    assert.equal((await ownSummary.get()).get("memberCount"), 2);
    const joinedSummary = await memberSummary.get();
    assert.equal(joinedSummary.get("memberCount"), 2);
    assert.equal(joinedSummary.get("courseName"), "Capstone");
    assert.equal(joinedSummary.get("linkedCourseName"), "Software Engineering");
    const github = (user: any, action: string, payload: unknown = {}, expected?: string) =>
      invoke(user, "projectGithubCommand", { projectId: pid, action, payload }, expected);
    const discord = (user: any, action: string, payload: unknown = {}, expected?: string) =>
      invoke(user, "projectDiscordCommand", { projectId: pid, action, payload }, expected);
    await github(null, "readActivity", {}, "UNAUTHENTICATED");
    await github(outsider, "readActivity", {}, "PERMISSION_DENIED");
    await github(member, "listMyRepos", {}, "PERMISSION_DENIED");
    await github(owner, "listMyRepos", {}, "FAILED_PRECONDITION");
    await getAuth().updateUser(owner.localId, { providerToLink: { providerId: "github.com", uid: "12345" } });
    assert.deepEqual(await github(owner, "listMyRepos"), {
      repositories: [{ repoId: 91, fullName: "example/repo", htmlUrl: "https://github.com/example/repo" }],
      hasMore: true
    });
    assert.deepEqual(await github(owner, "listMyRepos", { page: 2 }), {
      repositories: [{ repoId: 95, fullName: "example/older", htmlUrl: "https://github.com/example/older" }],
      hasMore: false
    });
    await github(member, "linkPublicRepo", { url: "https://github.com/example/repo" }, "PERMISSION_DENIED");
    await github(owner, "linkPublicRepo", { url: "https://127.0.0.1/repo" }, "INVALID_ARGUMENT");
    await github(owner, "linkPublicRepo", { url: "https://github.com.attacker.invalid/repo" }, "INVALID_ARGUMENT");
    await github(owner, "linkPublicRepo", { url: "https://github.com/example/repo?redirect=https://attacker.invalid" }, "INVALID_ARGUMENT");
    await github(owner, "linkPublicRepo", { url: "https://user@github.com/example/repo" }, "INVALID_ARGUMENT");
    await github(owner, "linkPublicRepo", { url: "https://github.com/private/repo" }, "FAILED_PRECONDITION");
    const linkedRepo = await github(owner, "linkPublicRepo", { url: "https://github.com/example/repo.git" });
    const week = { start: Date.now() - 86_400_000, end: Date.now() + 6 * 86_400_000 };
    await github(outsider, "readWeeklyCommits", week, "PERMISSION_DENIED");
    const commits = await github(member, "readWeeklyCommits", week);
    assert.deepEqual(commits.counts, { [owner.localId]: 1 });
    assert.equal(commits.partial, false);
    assert.equal(linkedRepo.repository.fullName, "example/repo");
    assert.equal((await project.get()).get("github.private"), false);
    assert.equal((await github(member, "readLink")).repository.fullName, "example/repo");
    const activity = await github(member, "readActivity");
    assert.equal(activity.issues.length, 1);
    assert.equal(activity.issues[0].number, 7);
    assert.equal(activity.pullRequests.length, 1);
    assert.equal(activity.hasMoreIssues, true);
    assert.equal(activity.hasMorePullRequests, true);
    assert.equal((await github(member, "readActivity", { page: 2 })).issues[0].title, "Issue page 2");

    Deno.env.set("DISCORD_WEBHOOK_ENCRYPTION_KEY", btoa("0123456789abcdef0123456789abcdef"));
    Deno.env.set("DISCORD_DISPATCH_SECRET", "test-only-server-secret");
    const webhookUrl = "https://discord.com/api/webhooks/123456789012345678/Abcdefghijklmnopqrstuvwx12345678";
    await discord(outsider, "readSettings", {}, "PERMISSION_DENIED");
    await discord(member, "configure", { url: webhookUrl }, "PERMISSION_DENIED");
    await discord(owner, "configure", { url: "https://discord.com.attacker.invalid/api/webhooks/123456789012345678/Abcdefghijklmnopqrstuvwx12345678" }, "INVALID_ARGUMENT");
    const savedDiscord = await discord(owner, "configure", { url: webhookUrl });
    assert.equal(savedDiscord.connected, true);
    assert.equal(Object.values(savedDiscord.events).some(Boolean), false);
    const discordSecret = await db.doc(`projectDiscordIntegrations/${pid}`).get();
    assert.notEqual(discordSecret.get("ciphertext"), webhookUrl);
    assert.equal(JSON.stringify(discordSecret.data()).includes("Abcdefghijklmnopqrstuvwx12345678"), false);
    const memberDiscord = await discord(member, "readSettings");
    assert.equal(memberDiscord.connected, true);
    assert.equal(memberDiscord.maskedWebhook.includes("Abcdefghijklmnopqrstuvwx12345678"), false);
    await discord(member, "updateEvents", { events: { meetingConfirmed: true } }, "PERMISSION_DENIED");
    await discord(member, "disconnect", {}, "PERMISSION_DENIED");
    const allDiscordEvents = { meetingConfirmed: true, meetingRescheduled: true, submissionPendingReview: true,
      submissionApproved: true, submissionChangesRequested: true };
    await discord(owner, "updateEvents", { events: allDiscordEvents });
    await project.collection("members").doc(member.localId).update({ role: "LEADER" });
    await discord(member, "updateEvents", { events: { meetingConfirmed: false } });
    await project.collection("members").doc(member.localId).update({ role: "MEMBER" });
    await discord(owner, "updateEvents", { events: allDiscordEvents });
    assert.equal((await discord(member, "readSettings")).events.meetingConfirmed, true);
    assert.equal((await discord(owner, "test")).tested, true);
    assert.deepEqual(discordBodies.at(-1)?.allowed_mentions, { parse: [] });
    discordStatus = 429;
    await discord(owner, "test", {}, "RESOURCE_EXHAUSTED");
    discordStatus = 404;
    await discord(owner, "test", {}, "FAILED_PRECONDITION");
    assert.equal((await discord(owner, "readSettings")).invalid, true);
    discordStatus = 204;
    await discord(owner, "configure", { url: webhookUrl });

    const dispatch = async (eventId?: string, secret = "test-only-server-secret") => handler(new Request(
      "http://localhost/functions/v1/project-api/projectDiscordDispatch", { method: "POST",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${secret}` }, body: JSON.stringify({ eventId }) }));
    const deliveredEvent = db.doc("projectDiscordOutbox/test-discord-delivery");
    await deliveredEvent.set({ projectId: pid, eventType: "meetingConfirmed", state: "PENDING", attempts: 0,
      nextAttemptAt: Timestamp.fromMillis(Date.now() - 1000) });
    assert.equal((await dispatch(deliveredEvent.id, "wrong-secret")).status, 401);
    const sentCount = discordRequests;
    const sent = await dispatch(deliveredEvent.id);
    assert.equal((await sent.json()).result.state, "SENT");
    assert.equal((await deliveredEvent.get()).get("state"), "SENT");
    assert.equal((await dispatch(deliveredEvent.id)).status, 200);
    assert.equal(discordRequests, sentCount + 1);

    const retryEvent = db.doc("projectDiscordOutbox/test-discord-retry");
    await retryEvent.set({ projectId: pid, eventType: "submissionPendingReview", state: "PENDING", attempts: 0,
      nextAttemptAt: Timestamp.fromMillis(Date.now() - 1000) });
    discordStatus = 429;
    const retryResponse = await dispatch(retryEvent.id);
    assert.equal((await retryResponse.json()).result.retryAfterSeconds, 12);
    assert.equal((await retryEvent.get()).get("state"), "RETRY");
    assert.ok((await retryEvent.get()).get("nextAttemptAt").toMillis() > Date.now());
    await retryEvent.update({ nextAttemptAt: Timestamp.fromMillis(Date.now() - 1000) });
    discordStatus = 204;
    assert.equal((await (await dispatch(retryEvent.id)).json()).result.state, "SENT");
    assert.equal((await retryEvent.get()).get("state"), "SENT");

    await project.collection("members").doc(member.localId).update({ role: "LEADER" });
    await github(member, "unlinkRepo");
    await github(member, "linkPublicRepo", { url: "https://github.com/example/repo" });
    await project.collection("members").doc(member.localId).update({ role: "MEMBER" });
    await github(member, "unlinkRepo", {}, "PERMISSION_DENIED");
    privateRepo = true;
    await github(member, "readActivity", {}, "FAILED_PRECONDITION");
    privateRepo = false;
    await github(owner, "linkPublicRepo", { url: "https://github.com/limited/repo" }, "RESOURCE_EXHAUSTED");
    await github(owner, "unlinkRepo");
    assert.equal((await project.get()).get("github"), undefined);
    assert.ok(githubRequests >= 10);
    await project.update({ linkedCourseName: "", courseName: "" });
    assert.equal((await command(member, "readProjectCourse", {})).courseName, "Software Engineering");
    await command(outsider, "readProjectCourse", {}, "PERMISSION_DENIED");
    await command(owner, "swapMemberSlots", { firstSlotId: "slot-1", secondSlotId: "slot-2", version: 4 });
    assert.equal((await project.collection("members").doc(owner.localId).get()).get("role"), "OWNER");
    assert.equal((await project.get()).get("slots")[1].memberUid, owner.localId);
    const p1 = (action: string, payload: unknown, expected?: string, user = owner) => invoke(user, "projectP1Command",
      { projectId: pid, action, payload, requestId: randomUUID() }, expected);
    const plan = await p1("commitPlan", { confirmed: true, milestones: [{ title: "Prototype" }], tasks: [
      { title: "Build a screen", estimatedHours: 2, priority: "MEDIUM", milestoneIndex: 0, assigneeSlotId: "slot-2" },
      { title: "Test existing screen", estimatedHours: 3, priority: "HIGH", assigneeSlotId: "slot-2" }
    ] });
    const [prototypeTask, existingTask] = plan.taskIds;
    const existing = project.collection("tasks").doc(existingTask);
    const newMilestone = { id: "additional", title: "Existing tasks", version: 0 };
    await command(member, "saveMilestone", { ...newMilestone, taskLinks: [{ id: existingTask, version: 1, linked: true }] }, "PERMISSION_DENIED");
    await command(owner, "saveMilestone", { ...newMilestone,
      taskLinks: [{ id: existingTask, version: 1, linked: true }, { id: prototypeTask, version: 0, linked: true }] }, "ABORTED");
    assert.equal((await existing.get()).get("milestoneId"), null);
    assert.equal((await project.collection("milestones").doc(newMilestone.id).get()).exists, false);
    await command(owner, "saveMilestone", { ...newMilestone,
      taskLinks: [{ id: existingTask, version: 1, linked: true }, { id: prototypeTask, version: 1, linked: true }] });
    assert.equal((await existing.get()).get("milestoneId"), newMilestone.id);
    assert.equal((await existing.get()).get("assigneeSlotId"), "slot-2");
    assert.equal((await existing.get()).get("estimatedHours"), 3);
    await command(owner, "saveMilestone", { ...newMilestone, version: 1, taskLinks: [{ id: existingTask, version: 2, linked: false }] });
    assert.equal((await existing.get()).get("milestoneId"), null);
    await command(owner, "saveMilestone", { id: plan.milestoneIds[0], version: 1, title: "Prototype",
      taskLinks: [{ id: prototypeTask, version: 2, linked: true }] });
    const milestone = { id: plan.milestoneIds[0], version: 2 };
    await command(owner, "deleteMilestone", milestone, "FAILED_PRECONDITION");
    await command(owner, "deleteMilestone", { ...milestone, confirmed: true, taskIds: [] }, "ABORTED");
    const link = await p1("saveResource", { title: "Reference", url: "https://example.com/spec", taskId: plan.taskIds[0], version: 0 });
    await command(owner, "deleteMilestone", { ...milestone, confirmed: true, taskIds: [prototypeTask] });
    assert.equal((await project.collection("tasks").doc(plan.taskIds[0]).get()).exists, false);
    assert.equal((await project.collection("milestones").doc(milestone.id).get()).exists, false);
    assert.equal((await project.collection("resources").doc(link.id).get()).get("taskId"), null);

    const day = Math.floor(Date.now() / 86400000) * 86400000 + 2 * 86400000;
    const hour = 3600000;
    await p1("saveAvailability", { version: 0, consented: true, timeZone: "UTC",
      windows: [{ startAt: day, endAt: day + 8 * hour, free: false }] }, undefined, member);
    const meeting = await p1("createMeeting", { title: "Project review", startAt: day + 2 * hour, endAt: day + 2.5 * hour });
    await p1("rescheduleMeeting", { version: 1, meetingId: meeting.id, timeZone: "UTC" }, "PERMISSION_DENIED", member);
    const rescheduled = await p1("rescheduleMeeting", { version: 1, meetingId: meeting.id, timeZone: "UTC" });
    assert.equal(rescheduled.startAt, day + 8 * hour);
    assert.equal(rescheduled.endAt, day + 8.5 * hour);
    const auto = await p1("createMeeting", { title: "Follow-up", startAt: day + 2 * hour, endAt: day + 2.5 * hour,
      autoSchedule: true, timeZone: "UTC" });
    assert.equal((await project.collection("meetings").doc(auto.id).get()).get("startAt").toMillis(), day + 8.5 * hour);
    const outbox = await db.collection("projectDiscordOutbox").get();
    const projectEvents = outbox.docs.filter(event => event.get("projectId") === pid && event.get("state") === "PENDING")
      .map(event => event.get("eventType"));
    assert.equal(projectEvents.filter(event => event === "meetingConfirmed").length, 2);
    assert.equal(projectEvents.filter(event => event === "meetingRescheduled").length, 1);
    await existing.update({ assigneeSlotId: null, assigneeUid: member.localId });
    const submitted = await p1("submitTask", { taskId: existingTask, version: 3, url: "https://example.com/submission", note: "Ready for review" }, undefined, member);
    const pendingOutbox = await db.collection("projectDiscordOutbox").get();
    const pending = pendingOutbox.docs.find(event => event.get("eventType") === "submissionPendingReview" &&
      event.get("projectId") === pid && event.get("state") === "PENDING");
    assert.ok(pending);
    await p1("reviewSubmission", { submissionId: submitted.id, version: 1, approve: true, comment: "Looks good" });
    const approvedOutbox = await db.collection("projectDiscordOutbox").get();
    assert.equal(approvedOutbox.docs.filter(event => event.get("projectId") === pid && event.get("eventType") === "submissionApproved").length, 1);
    const changesTask = project.collection("tasks").doc("discord-review-changes");
    await changesTask.set({ title: "Review changes fixture", status: "TODO", version: 1,
      assigneeUid: member.localId, assigneeSlotId: null, estimatedHours: 1 });
    const changesSubmission = await p1("submitTask", { taskId: changesTask.id, version: 1,
      url: "https://example.com/submission", note: "Ready for review" }, undefined, member);
    await p1("reviewSubmission", { submissionId: changesSubmission.id, version: 1, approve: false, comment: "Please revise the details" });
    const reviewedOutbox = await db.collection("projectDiscordOutbox").get();
    assert.equal(reviewedOutbox.docs.filter(event => event.get("projectId") === pid && event.get("eventType") === "submissionChangesRequested").length, 1);
    const batchResponse = await dispatch();
    assert.equal(batchResponse.status, 200);
    const batch = (await batchResponse.json()).result;
    assert.equal(batch.errors, 0);
    assert.ok(batch.processed >= 5);
    assert.equal((await pending.ref.get()).get("state"), "SENT");
    assert.equal((await pending.ref.get()).get("dispatchAt"), undefined);
    await existing.update({ assigneeUid: owner.localId });
    await changesTask.update({ assigneeUid: owner.localId });
    const bytes = new TextEncoder().encode("%PDF-1.4\nSynthetic project test\n%%EOF\n");
    const file = { fileName: "test.pdf", mimeType: "application/pdf", sizeBytes: bytes.length, sha256: createHash("sha256").update(bytes).digest("hex") };
    const cmd = (user: any, action: string, expected?: string, details = file) => invoke(user, "projectFileCommand", { projectId: pid, documentId: did, action, file: details }, expected);
    await cmd(member, "prepare", "PERMISSION_DENIED");
    await cmd(outsider, "prepare", "PERMISSION_DENIED");
    await cmd(owner, "prepare", "INVALID_ARGUMENT", { ...file, fileName: "../test.pdf" });
    await cmd(owner, "prepare"); await cmd(owner, "finalize", "NOT_FOUND");
    const upload = async (user: any, data: Uint8Array, mime = file.mimeType) => {
      const response = await handler(new Request(`http://localhost/projectFileUpload?projectId=${pid}&documentId=${did}`, {
        method: "POST", headers: { Authorization: `Bearer ${user.idToken}`, "Content-Type": mime }, body: new Uint8Array(data),
      })); checks++; return await response.json();
    };
    assert.equal((await upload(member, bytes)).error.status, "PERMISSION_DENIED");
    assert.equal((await upload(owner, bytes, "image/png")).error.status, "INVALID_ARGUMENT");
    assert.equal((await upload(owner, new Uint8Array(bytes.length))).error.status, "INVALID_ARGUMENT");
    assert.equal((await upload(owner, bytes)).result.status, "READY");
    await cmd(owner, "prepare"); await cmd(owner, "finalize");
    assert.equal((await doc.get()).get("storageProvider"), "supabase");
    const download = (user: any) => handler(new Request(`http://localhost/projectFileDownload?projectId=${pid}&documentId=${did}`, {
      headers: user ? { Authorization: `Bearer ${user.idToken}` } : {},
    }));
    const saved = await download(member); assert.equal(saved.status, 200);
    assert.equal(saved.headers.get("cache-control"), "private, no-store");
    assert.deepEqual(new Uint8Array(await saved.arrayBuffer()), bytes);
    assert.equal((await download(null)).status, 401); assert.equal((await download(outsider)).status, 403);
    const resource = await p1("saveResource", { title: "PDF", documentId: did, version: 0 });
    await cmd(owner, "delete", "FAILED_PRECONDITION");
    await p1("deleteResource", { id: resource.id, version: 1 });
    const joinMeeting = (user: typeof owner, meetingId: string, expected?: string) =>
      invoke(user, "projectMeetingToken", { projectId: pid, meetingId }, expected);
    const liveMeeting = randomUUID();
    const liveMeetingRef = project.collection("meetings").doc(liveMeeting);
    const liveStart = Date.now() + 3 * 60_000;
    await liveMeetingRef.set({ startAt: Timestamp.fromMillis(liveStart), endAt: Timestamp.fromMillis(liveStart + 30 * 60_000) });
    const fixtureSecret = "local-livekit-test-secret-only";
    Deno.env.set("LIVEKIT_URL", "wss://fixture.livekit.cloud");
    Deno.env.set("LIVEKIT_API_KEY", "fixture-key");
    Deno.env.set("LIVEKIT_API_SECRET", fixtureSecret);
    await joinMeeting(null, liveMeeting, "UNAUTHENTICATED");
    await joinMeeting(outsider, liveMeeting, "PERMISSION_DENIED");
    await joinMeeting(member, "unknown", "NOT_FOUND");
    const memberAccess = await joinMeeting(member, liveMeeting);
    const ownerAccess = await joinMeeting(owner, liveMeeting);
    assert.equal(memberAccess.url, "wss://fixture.livekit.cloud");
    const verifier = new TokenVerifier("fixture-key", fixtureSecret);
    const memberGrant = await verifier.verify(memberAccess.token);
    const ownerGrant = await verifier.verify(ownerAccess.token);
    assert.equal(memberGrant.video?.room, ownerGrant.video?.room);
    assert.notEqual(memberGrant.sub, member.localId);
    assert.notEqual(memberGrant.sub, ownerGrant.sub);
    assert.equal(memberGrant.video?.roomJoin, true);
    assert.equal(memberGrant.video?.canPublishData, false);
    assert.deepEqual(memberGrant.video?.canPublishSources,
      [TrackSource.MICROPHONE, TrackSource.CAMERA].map(source => TrackSource[source].toLowerCase()));
    assert.equal(memberGrant.video?.roomAdmin, undefined);
    await liveMeetingRef.update({ startAt: Timestamp.fromMillis(liveStart + 30 * 60_000),
      endAt: Timestamp.fromMillis(liveStart + 60 * 60_000) });
    await joinMeeting(member, liveMeeting, "FAILED_PRECONDITION");
    await command(owner, "removeMember", { uid: member.localId });
    await joinMeeting(member, liveMeeting, "PERMISSION_DENIED");
    Deno.env.delete("LIVEKIT_URL");
    Deno.env.delete("LIVEKIT_API_KEY");
    Deno.env.delete("LIVEKIT_API_SECRET");
    await github(member, "readActivity", {}, "PERMISSION_DENIED");
    assert.equal((await ownSummary.get()).get("memberCount"), 1);
    assert.equal((await memberSummary.get()).exists, false);
    await db.doc(`users/${owner.localId}/courses/course-1`).delete();
    const beforeEdit = await project.get();
    await command(owner, "updateProject", { title: "Edited with an unavailable course", version: beforeEdit.get("version"),
      courseName: "Capstone display name", description: "Updated project details", deadlineAt: Date.now() + 86400000,
      icon: "rocket", iconColor: "teal" });
    const edited = await project.get();
    assert.equal(edited.get("courseId"), "course-1");
    assert.equal(edited.get("courseName"), "Capstone display name");
    assert.equal(edited.get("description"), "Updated project details");
    assert.equal(edited.get("icon"), "rocket");
    await command(owner, "updateProject", { title: "Invalid replacement course", version: edited.get("version"), courseId: "missing" },
      "PERMISSION_DENIED");
    await command(owner, "updateProject", { title: "Unlinked course", version: edited.get("version"), courseId: null });
    assert.equal((await project.get()).get("courseId"), null);
    assert.equal((await download(member)).status, 403);
    await cmd(owner, "delete"); await cmd(owner, "delete"); assert.equal(objects.size, 0);
    await cmd(owner, "prepare");
    await doc.update({ uploadLease: "active", uploadLeaseUntil: Timestamp.fromMillis(Date.now() + 60000) });
    await cmd(owner, "delete", "FAILED_PRECONDITION");
    await cmd(owner, "prepare", "FAILED_PRECONDITION");
    await doc.update({ uploadLeaseUntil: null, uploadLease: null });
    // Recover an object successfully stored before the caller lost its response.
    await store.put((await doc.get()).get("storagePath"), file.mimeType, bytes);
    await cmd(owner, "finalize");
    await cmd(owner, "delete");
    await cmd(owner, "prepare");
    await command(owner, "deleteProject", { version: (await project.get()).get("version") });
    assert.equal((await upload(owner, bytes)).error.status, "NOT_FOUND");
    await cmd(owner, "prepare", "NOT_FOUND");
    assert.equal((await download(owner)).status, 404);
    const malformed = await handler(new Request("http://localhost/projectCommand", { method: "POST", headers: { Authorization: `Bearer ${owner.idToken}` }, body: "{" }));
    assert.equal((await malformed.json()).error.status, "INVALID_ARGUMENT");
    assert.equal((await handler(new Request("http://localhost/projectCommand"))).status, 405);
    assert.equal((await handler(new Request("http://localhost/not-allowed"))).status, 404);
    assert.ok(calls > 0);
    console.log(`${checks} gateway operations plus byte equality, role revocation, lease and response checks passed`);
  } finally { await storage.shutdown(); }
});

Deno.test("bounded file input rejects oversized streams without trusting content-length", async () => {
  const request = new Request("http://localhost", { method: "POST", body: new ReadableStream({ start(controller) {
    controller.enqueue(new Uint8Array(4)); controller.enqueue(new Uint8Array(4)); controller.close();
  } }) });
  await assert.rejects(() => boundedBody(request, 6), /too large/);
});

Deno.test("automatic scheduling respects each member's local sleep and exact availability boundaries", async () => {
  const { meetingCalendar } = await import("../functions/project-api/_shared/project/meetingAvailability.ts");
  const hour = 3_600_000;
  const day = Date.UTC(2026, 11, 21);
  const afterSleep = day + 7 * hour;
  const awake = meetingCalendar([{}], "UTC", []);
  assert.equal(awake.next(day + hour, day + 12 * hour, hour)?.startAt, afterSleep);
  const edge = day + 12 * hour + 7 * 60_000;
  const member = meetingCalendar([{ consented: true, timeZone: "America/New_York",
    windows: [{ startAt: edge, endAt: edge + hour, free: true }] }], "UTC", []);
  assert.equal(member.hasConflict({ startAt: edge - 1, endAt: edge + hour }), true);
  assert.equal(member.next(day + 10 * hour, edge + hour, hour)?.startAt, edge);
});

Deno.test("AI project blueprint can ask a question, then validate a complete plan without calling Gemini", async () => {
  assert.equal(Deno.env.get("UNIFLOW_LOCAL_TEST"), "true");
  const { runNewProjectDraft } = await import("../functions/project-api/_shared/ai/draftNewProject.ts");
  const data = { title: "Student app", idea: "Build a tool for organizing class projects", deadlineAt: Date.now() + 9 * 86400000,
    teamSize: 2, consent: true, clarify: true, templateId: "scrum", templateLocale: "vi" };
  const auth = { uid: randomUUID(), token: {} } as any;
  let calls = 0;
  const stub: typeof fetch = (_url, init) => {
    calls++;
    const payload = JSON.parse(String(init?.body));
    const input = JSON.parse(payload.contents[0].parts[0].text);
    assert.equal(input.weekCount, 2);
    assert.equal(input.placeholderCount, 1);
    assert.match(payload.systemInstruction.parts[1].text, /Sprint Goal/);
    const week = { milestone: "Prototype", meetingTitle: "Progress review", purpose: "Identify what blocks the next delivery",
      tasks: [{ title: "Draft a screen", description: "Prepare the sketch", assignee: 1, hours: 2, checklist: ["Sketch the empty state"] }] };
    const answer = input.clarify
      ? { questions: ["What are the required screens?"], slots: [], weeks: [] }
      : { questions: [], ownerRole: "Project coordination", slots: [{ name: "Design", role: "MEMBER" }, { name: "Extra", role: "MEMBER" }],
        weeks: [week, { ...week, tasks: [{ ...week.tasks[0], assignee: 2 }] }] };
    return Promise.resolve(Response.json({ candidates: [{ finishReason: "STOP",
      content: { parts: [{ text: JSON.stringify(answer) }] } }] }));
  };
  await assert.rejects(runNewProjectDraft({ auth, data: { ...data, consent: false } }, "fixture", stub));
  assert.equal(calls, 0);
  const question = await runNewProjectDraft({ auth, data }, "fixture", stub);
  assert.deepEqual(question.questions, ["What are the required screens?"]);
  let attempts = 0;
  const temporarilyBusy: typeof fetch = (url, init) => {
    attempts++;
    if (attempts === 1) return Promise.resolve(new Response(null, { status: 503 }));
    assert.match(String(url), /\/gemini-3\.1-flash-lite:generateContent$/);
    return stub(url, init);
  };
  const complete = await runNewProjectDraft({ auth, data: { ...data, clarify: false, context: "Only a board is required" } }, "fixture", temporarilyBusy);
  assert.equal(attempts, 2);
  assert.equal(complete.weeks?.length, 2);
  assert.equal(complete.weeks?.at(-1)?.dueAt, data.deadlineAt);
  assert.equal(complete.weeks?.at(0)?.tasks.at(0)?.assignee, 1);
  assert.equal(complete.weeks?.at(1)?.tasks.at(0)?.assignee, 0);
  assert.equal(complete.slots?.length, 1);
  assert.equal(complete.ownerRole, "Project coordination");
  assert.equal(complete.templateId, "scrum");
  assert.deepEqual(complete.weeks?.[0].tasks[0].checklist, ["Sketch the empty state"]);
  assert.equal(calls, 2);
});

Deno.test("Waterfall uses ordered milestones across plan windows and rejects drafts from a different template", async () => {
  const { runProjectCommand } = await import("../functions/project-api/_shared/project/commands.ts");
  const { blueprintDates, blueprintCommit } = await import("../functions/project-api/_shared/project/projectBlueprint.ts");
  const day = 86_400_000;
  const startAt = Date.now() - 1000, deadlineAt = startAt + 42 * day;
  const windows = blueprintDates(startAt, deadlineAt, "waterfall", "vi");
  assert.deepEqual(windows.map(window => window.phaseIndex), [0, 0, 1, 2, 3, 4]);
  const short = blueprintDates(startAt, startAt + 2 * day, "waterfall");
  assert.deepEqual(short.map(window => window.phaseTitle), ["Requirements", "Design", "Implementation", "Verification", "Release and handoff"]);
  const draft = { startAt, templateId: "waterfall", templateLocale: "vi", confirmed: true, teamSize: 1, slots: [],
    weeks: windows.map((_, i) => ({ milestone: `Checkpoint ${i + 1}`, meetingTitle: "Phase review", purpose: "Confirm phase output",
      tasks: [{ title: "Record and verify the phase output", assignee: 0, hours: 1, checklist: ["Record evidence"] }] })) };
  assert.throws(() => blueprintCommit(draft, deadlineAt, Date.now(), "scrum", "vi"), /selected template/);
  const projectId = randomUUID();
  await runProjectCommand({ auth: { uid: randomUUID(), token: {} } as any, data: { action: "createProject", requestId: randomUUID(), projectId,
    payload: { title: "Waterfall test", deadlineAt, templateId: "waterfall", templateLocale: "vi", blueprint: draft } } });
  const root = getFirestore().collection("projects").doc(projectId);
  assert.equal((await root.collection("milestones").get()).size, 5);
  assert.equal((await root.collection("milestones").doc("plan-phase-1").get()).get("dueAt").toMillis(), windows[1].dueAt);
  assert.equal((await root.collection("tasks").doc("plan-week-2-task-1").get()).get("milestoneId"), "plan-phase-1");
  assert.equal((await root.collection("meetingPolls").get()).size, 6);
});
