import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { createFirebaseAuth } from "../../web-upload/public/js/firebase-client.js";
import { startLocalLearningFilesApi } from "./local-learning-files-api.mjs";

const local = startLocalLearningFilesApi();
const { settings, db } = local;
const courseId = "algorithms";
const credentials = () => ({ email: `${crypto.randomUUID()}@example.test`, password: crypto.randomUUID() });

async function seed(account) {
  const user = await fetch(settings.authOrigin + "/v1/accounts:signUp?key=demo-local-only", {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ ...account, returnSecureToken: true }),
  });
  assert.equal(user.status, 200);
  const { localId: uid } = await user.json();
  await db.doc(`users/${uid}/courses/${courseId}`).set({ courseCode: "CS01", courseName: "Algorithms", semesterId: "s1" });
  await db.doc(`users/${uid}/semesters/s1`).set({ label: "Semester 1" });
  return uid;
}

try {
  const credentialsA = credentials();
  const credentialsB = credentials();
  const a = await seed(credentialsA);
  const b = await seed(credentialsB);
  const auth = createFirebaseAuth(settings);
  const pdf = await Deno.readFile(new URL("../../android/app/src/main/assets/mock/sample_lecture.pdf", import.meta.url));
  const sha256 = createHash("sha256").update(pdf).digest("hex");
  assert.equal((await auth.signIn(credentialsA)).ok, true);
  const tokenA = await auth.token(a);
  const tokenHeaders = { Authorization: "Bearer " + tokenA, "Content-Type": "application/json" };
  const api = (path, data, key) => fetch(settings.endpoint + "/v1/files/" + path, {
    method: "POST", headers: { ...tokenHeaders, "Idempotency-Key": key }, body: JSON.stringify(data),
  });
  const intentResponse = await api("upload-intent", {
    courseId, fileName: "note-source.pdf", mimeType: "application/pdf", sizeBytes: pdf.length, sha256,
  }, "notes-source-reserve");
  assert.equal(intentResponse.status, 201);
  const intent = await intentResponse.json();
  assert.ok((await fetch(intent.signedUploadUrl, {
    method: "PUT", headers: { "Content-Type": "application/pdf" }, body: pdf,
  })).ok);
  assert.equal((await api("finalize", { intentId: intent.intentId, versionId: intent.versionId }, "notes-source-finalize")).status, 200);

  const firestore = settings.firestoreOrigin + "/v1/projects/demo-uniflow/databases/(default)/documents/";
  const notePath = `users/${a}/notes/pinned-page`;
  async function commitNote(fields, token) {
    return fetch(firestore.replace(/documents\/$/, "documents:commit"), {
      method: "POST", headers: { "Content-Type": "application/json", Authorization: "Bearer " + token },
      body: JSON.stringify({ writes: [{
        update: { name: "projects/demo-uniflow/databases/(default)/documents/" + notePath, fields },
        updateTransforms: ["createdAt", "updatedAt"].map((fieldPath) =>
          ({ fieldPath, setToServerValue: "REQUEST_TIME" })),
      }] }),
    });
  }
  const field = (stringValue) => ({ stringValue });
  const note = {
    ownerUid: field(a), courseId: field(courseId), title: field("Pinned source"), topic: field(""),
    body: field("Read this page"), status: field("UNRESOLVED"), docId: field(intent.documentId),
    sourceVersionId: field(intent.versionId), pageNumber: { integerValue: "2" }, version: { integerValue: "1" },
  };
  assert.equal((await commitNote({ ...note, sourceVersionId: field("v999") }, tokenA)).status, 403);
  const saved = await commitNote(note, tokenA);
  assert.equal(saved.status, 200, await saved.text());
  const replacement = await api("upload-intent", {
    documentId: intent.documentId, expectedVersion: 1, courseId, fileName: "note-source-v2.pdf",
    mimeType: "application/pdf", sizeBytes: pdf.length, sha256,
  }, "notes-replace-reserve");
  assert.equal(replacement.status, 201);
  const latest = await replacement.json();
  assert.equal(latest.versionId, "v2");
  assert.ok((await fetch(latest.signedUploadUrl, {
    method: "PUT", headers: { "Content-Type": "application/pdf" }, body: pdf,
  })).ok);
  assert.equal((await api("finalize", { intentId: latest.intentId, versionId: latest.versionId }, "notes-replace-finalize")).status, 200);
  const current = await db.doc(`users/${a}/documents/${intent.documentId}`).get();
  assert.equal(current.get("currentVersionId"), latest.versionId);
  const pinned = await api("download-url", { documentId: intent.documentId, versionId: intent.versionId }, "notes-read-source");
  assert.equal(pinned.status, 200);
  const pinnedLink = new URL((await pinned.json()).signedUrl);
  assert.match(pinnedLink.pathname, /\/v1\/[^/]+_note-source\.pdf$/);
  assert.equal((await auth.signIn(credentialsB)).ok, true);
  assert.equal((await fetch(firestore + notePath, { headers: { Authorization: "Bearer " + await auth.token(b) } })).status, 403);
  const stored = await db.doc(notePath).get();
  assert.equal(stored.get("sourceVersionId"), intent.versionId);
  assert.equal(stored.get("pageNumber"), 2);
  console.log("PASS source notes: Rules isolate the owner and the note keeps v1 after v2 becomes current");
  if (Deno.env.get("UNIFLOW_RUN_ANDROID_INTEGRATION") === "1") {
    const adb = Deno.env.get("UNIFLOW_ADB") ?? "adb";
    const device = Deno.env.get("UNIFLOW_ANDROID_DEVICE") ?? "localhost:5563";
    for (const apk of [
      "android/app/build/outputs/apk/debug/app-debug.apk",
      "android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk",
    ]) {
      const install = new Deno.Command(adb, { args: ["-s", device, "install", "-r", apk],
        stdout: "inherit", stderr: "inherit" });
      assert.ok((await install.output()).success, "Install the Android integration APKs.");
    }
    const evidence = Deno.env.get("UNIFLOW_PR_ANDROID_SCREENSHOT_DIR");
    const test = new Deno.Command(adb, { args: ["-s", device, "shell", "am", "instrument", "-w",
      "-e", "captureEvidence", evidence ? "true" : "false",
      "-e", "class", "vn.hcmus.uniflow.feature.learning.LearningSourceNotesInstrumentedTest",
      "vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner"], stdout: "piped", stderr: "inherit" });
    const result = await test.output();
    const output = new TextDecoder().decode(result.stdout);
    console.log(output);
    assert.ok(result.success && /OK \(\d+ test/.test(output), "Android source notes instrumentation failed.");
    if (evidence) {
      for (const name of ["tv2-source-note-list.png", "tv2-source-note-viewer.png"]) {
        const screenshot = await new Deno.Command(adb, {
          args: ["-s", device, "exec-out", "run-as", "vn.hcmus.uniflow", "cat", "files/" + name],
          stdout: "piped", stderr: "inherit",
        }).output();
        assert.ok(screenshot.success && screenshot.stdout[0] === 137, "Capture a native PNG from the test APK.");
        await Deno.writeFile(evidence + "/" + name, screenshot.stdout);
      }
    }
  }
} finally {
  await local.close();
}
