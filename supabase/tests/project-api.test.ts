import "../functions/project-api/bootstrap.ts";
import assert from "node:assert/strict";
import { createHash, randomUUID } from "node:crypto";
import { getFirestore, Timestamp } from "npm:firebase-admin@14.5.1/firestore";
import { createHandler } from "../functions/project-api/handler.ts";
import { boundedBody, PrivateStorage } from "../functions/project-api/storage.ts";

// Real local Firebase Auth/Firestore; an HTTP Storage fixture, NOT a hosted Supabase acceptance test.
Deno.test("Supabase gateway: Firebase identity, existing commands, private file lifecycle and revocation", async () => {
  assert.equal(Deno.env.get("UNIFLOW_LOCAL_TEST"), "true");
  const objects = new Map<string, Uint8Array>(); let calls = 0;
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
    const store = new PrivateStorage(`http://127.0.0.1:${storage.addr.port}`, "local-storage-fixture"), handler = createHandler(store);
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
    await command(null, "createProject", { title: "Denied" }, "UNAUTHENTICATED");
    await invoke({ idToken: "not-a-firebase-token" }, "projectCommand", {}, "UNAUTHENTICATED");
    await command(owner, "createProject", { title: "Supabase adapter test" });
    const db = getFirestore(), project = db.doc(`projects/${pid}`), doc = project.collection("documents").doc(did);
    assert.equal((await project.get()).get("ownerUid"), owner.localId);
    const invite = await command(owner, "createInvite", { hours: 1 });
    await invoke(member, "projectCommand", { projectId: "", action: "requestJoin", payload: { code: invite.code }, requestId: randomUUID() });
    await command(owner, "respondInvite", { uid: member.localId, accept: true });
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
    const p1 = (action: string, payload: unknown, expected?: string) => invoke(owner, "projectP1Command", { projectId: pid, action, payload, requestId: randomUUID() }, expected);
    const resource = await p1("saveResource", { title: "PDF", documentId: did, version: 0 });
    await cmd(owner, "delete", "FAILED_PRECONDITION");
    await p1("deleteResource", { id: resource.id, version: 1 });
    await command(owner, "removeMember", { uid: member.localId });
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
    await command(owner, "deleteProject", { version: 1 });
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

Deno.test("AI project blueprint can ask a question, then validate a complete plan without calling Gemini", async () => {
  assert.equal(Deno.env.get("UNIFLOW_LOCAL_TEST"), "true");
  const { runNewProjectDraft } = await import("../functions/project-api/_shared/ai/draftNewProject.ts");
  const data = { title: "Student app", idea: "Build a tool for organizing class projects", deadlineAt: Date.now() + 9 * 86400000,
    teamSize: 2, consent: true, clarify: true };
  const auth = { uid: randomUUID(), token: {} } as any;
  let calls = 0;
  const stub: typeof fetch = (_url, init) => {
    calls++;
    const payload = JSON.parse(String(init?.body));
    const input = JSON.parse(payload.contents[0].parts[0].text);
    assert.equal(input.weekCount, 2);
    assert.equal(input.placeholderCount, 1);
    const week = { milestone: "Prototype", meetingTitle: "Progress review", purpose: "Identify what blocks the next delivery",
      tasks: [{ title: "Draft a screen", description: "Prepare the sketch", assignee: 1, hours: 2 }] };
    const answer = input.clarify
      ? { questions: ["What are the required screens?"], slots: [], weeks: [] }
      : { questions: [], slots: [{ name: "Designer", role: "MEMBER" }, { name: "Extra", role: "MEMBER" }],
        weeks: [week, { ...week, tasks: [{ ...week.tasks[0], assignee: 2 }] }] };
    return Promise.resolve(Response.json({ candidates: [{ finishReason: "STOP",
      content: { parts: [{ text: JSON.stringify(answer) }] } }] }));
  };
  await assert.rejects(runNewProjectDraft({ auth, data: { ...data, consent: false } }, "fixture", stub));
  assert.equal(calls, 0);
  const question = await runNewProjectDraft({ auth, data }, "fixture", stub);
  assert.deepEqual(question.questions, ["What are the required screens?"]);
  const complete = await runNewProjectDraft({ auth, data: { ...data, clarify: false, context: "Only a board is required" } }, "fixture", stub);
  assert.equal(complete.weeks?.length, 2);
  assert.equal(complete.weeks?.at(-1)?.dueAt, data.deadlineAt);
  assert.equal(complete.weeks?.at(0)?.tasks.at(0)?.assignee, 1);
  assert.equal(complete.weeks?.at(1)?.tasks.at(0)?.assignee, 0);
  assert.equal(complete.slots?.length, 1);
  assert.equal(calls, 2);
});
