import assert from "node:assert/strict";
import { createFileApi } from "../../web-upload/public/js/file-api.js";
import { createFirebaseAuth, createFirestoreDocuments } from "../../web-upload/public/js/firebase-client.js";
import { createUploaderService, UPLOAD_TASK_STATE } from "../../web-upload/public/js/uploader.js";
import { startLocalLearningFilesApi } from "./local-learning-files-api.mjs";

const local = startLocalLearningFilesApi();
const { settings, db } = local;
const courseId = "algorithms";
const bytes = "UniFlow integrated Web Upload file";
const makeFile = (name) => new File([bytes], name, { type: "text/plain" });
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
  const calls = [];
  let loseFinalizeResponse = true;
  let pauseStorage = false;
  const beginStorage = Promise.withResolvers();
  const fileApi = createFileApi({
    endpoint: settings.endpoint,
    getToken: auth.token,
    fetchImpl: async (input, init) => {
      const url = new URL(input);
      const key = init.headers["Idempotency-Key"];
      calls.push({ path: url.pathname, key, method: init.method });
      if (init.method === "PUT") assert.equal(init.headers.Authorization, undefined);
      if (init.method === "PUT" && pauseStorage) {
        beginStorage.resolve();
        await new Promise((_, reject) => {
          if (init.signal.aborted) reject(init.signal.reason);
          else init.signal.addEventListener("abort", () => reject(init.signal.reason), { once: true });
        });
      }
      const response = await fetch(input, init);
      if (url.pathname.endsWith("/finalize") && loseFinalizeResponse && response.ok) {
        loseFinalizeResponse = false;
        await response.body?.cancel();
        return Response.json({ error: { code: "UNAVAILABLE" } }, { status: 503 });
      }
      return response;
    },
  });
  const documentService = createFirestoreDocuments({ settings, auth, fileApi });
  const uploader = createUploaderService({ useMock: false, fileApi, documentService });
  let session;
  auth.onAuthStateChanged((user) => { session = uploader.setAccount(user?.uid); });
  assert.equal((await auth.signIn(credentialsA)).ok, true);
  assert.deepEqual(await documentService.listCourses(a), [{ courseId, title: "Algorithms", code: "CS01" }]);

  const enqueue = (file) => uploader.enqueueFile(file, { session, courseId, isCurrentCourse: () => true });
  const first = await enqueue(makeFile("local-web.txt"));
  await first.promise;
  assert.equal(uploader.getTasks()[0].state, UPLOAD_TASK_STATE.FAILED, uploader.getTasks()[0].errorMessage);
  await uploader.retry(first.taskId);
  assert.equal(uploader.getTasks()[0].state, UPLOAD_TASK_STATE.SUCCESS, uploader.getTasks()[0].errorMessage);
  const finalizations = calls.filter((call) => call.path.endsWith("/finalize"));
  assert.equal(finalizations.length, 2);
  assert.equal(finalizations[0].key, finalizations[1].key);
  assert.equal(calls.filter((call) => call.method === "PUT").length, 1);
  const listed = await documentService.listReadyDocuments({ uid: a, courseId });
  assert.equal(listed.items[0].fileName, "local-web.txt");
  assert.equal(listed.items[0].documentId, first.documentId);
  const signed = await fetch(settings.endpoint + "/v1/files/download-url", {
    method: "POST", headers: { Authorization: "Bearer " + await auth.token(a), "Content-Type": "application/json" },
    body: JSON.stringify({ documentId: first.documentId, versionId: "v1" }),
  });
  assert.equal(signed.status, 200);
  const downloaded = await fetch((await signed.json()).signedUrl);
  assert.equal(await downloaded.text(), bytes);

  pauseStorage = true;
  const interrupted = await enqueue(makeFile("never-ready.txt"));
  await Promise.race([beginStorage.promise, interrupted.promise.then(() => assert.fail("PUT did not begin"))]);
  await auth.signOut();
  assert.equal((await auth.signIn(credentialsB)).ok, true);
  await interrupted.promise;
  assert.deepEqual(uploader.getTasks(), []);
  assert.equal(calls.filter((call) => call.path.endsWith("/finalize")).length, 2);
  assert.deepEqual((await documentService.listReadyDocuments({ uid: b, courseId })).items, []);
  assert.equal((await db.doc(`users/${a}/documents/${interrupted.documentId}`).get()).get("status"), "PENDING");
  assert.equal((await db.doc(`users/${b}/documents/${interrupted.documentId}`).get()).exists, false);
  console.log("PASS Web: Firebase Auth/Firestore emulators, real Supabase upload/download, stable finalize key, account change during PUT");

  if (Deno.env.get("UNIFLOW_RUN_BROWSER_INTEGRATION") === "1") {
    const browserTest = new Deno.Command("python", {
      args: ["web-upload/tests/web-upload-browser.py"],
      env: {
        UNIFLOW_BROWSER_ACCOUNTS: JSON.stringify({ a: credentialsA, b: credentialsB }),
      },
      stdout: "inherit", stderr: "inherit",
    });
    assert.ok((await browserTest.output()).success, "Web browser test failed.");
  }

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
    const test = new Deno.Command(adb, { args: ["-s", device, "shell", "am", "instrument", "-w",
      "-e", "class", "vn.hcmus.uniflow.feature.learning.LearningFilesInstrumentedTest",
      "vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner"], stdout: "piped", stderr: "inherit" });
    const result = await test.output();
    const output = new TextDecoder().decode(result.stdout);
    console.log(output);
    assert.ok(result.success && /OK \(\d+ test/.test(output), "Android workspace instrumentation failed.");
  }
} finally {
  await local.close();
}
