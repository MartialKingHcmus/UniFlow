import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { createFileApi } from "../../web-upload/public/js/file-api.js";
import { createFirebaseAuth, createFirestoreDocuments } from "../../web-upload/public/js/firebase-client.js";
import { createUploaderService, UPLOAD_TASK_STATE } from "../../web-upload/public/js/uploader.js";
import { startLocalLearningFilesApi } from "./local-learning-files-api.mjs";

const crossClientPdf = Deno.env.get("UNIFLOW_RUN_CROSS_CLIENT_PDF") === "1";
if (crossClientPdf) {
  assert.equal(Deno.env.get("UNIFLOW_RUN_BROWSER_INTEGRATION"), "1", "Cross-client PDF requires Chromium");
  assert.equal(Deno.env.get("UNIFLOW_RUN_ANDROID_INTEGRATION"), "1", "Cross-client PDF requires an Android device");
}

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
    if (crossClientPdf) {
      // A bounded wait also supports starting the isolated AVD after Chromium
      // closes, so a low-memory development host need not run both UIs at once.
      const deadline = Date.now() + 180_000;
      let ready = false;
      while (Date.now() < deadline) {
        const boot = await new Deno.Command(adb, {
          args: ["-s", device, "shell", "getprop", "sys.boot_completed"],
          stdout: "piped", stderr: "null",
        }).output();
        if (boot.success && new TextDecoder().decode(boot.stdout).trim() === "1") {
          ready = true;
          break;
        }
        await new Promise((resolve) => setTimeout(resolve, 3_000));
      }
      assert.ok(ready, "The explicitly selected Android device did not boot within 180 seconds");
    }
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

    if (crossClientPdf) {
      const sha = (bytes) => createHash("sha256").update(bytes).digest("hex");
      const v1 = await Deno.readFile(new URL("../../android/app/src/main/assets/mock/sample_lecture.pdf", import.meta.url));
      const v2 = await Deno.readFile(new URL("./fixtures/source-note-replacement.pdf", import.meta.url));
      const shaV1 = sha(v1), shaV2 = sha(v2);
      assert.notEqual(shaV1, shaV2);
      const matches = await db.collection("users/" + a + "/documents")
        .where("fileName", "==", "cross-client-pinned-v1.pdf").get();
      assert.equal(matches.size, 1, "Browser retry has exactly one owner PDF");
      const browserDocument = matches.docs[0];
      const documentId = browserDocument.id;
      assert.equal(browserDocument.get("status"), "READY");
      assert.equal(browserDocument.get("currentVersionId"), "v1");
      const original = await browserDocument.ref.collection("versions").doc("v1").get();
      assert.equal(original.get("sha256"), shaV1);
      const group = "vn.hcmus.uniflow.feature.learning.LearningCrossClientPdfInstrumentedTest";
      const evidence = Deno.env.get("UNIFLOW_PR_CROSS_CLIENT_EVIDENCE_DIR");
      const localArgs = [
        "-e", "crossClientPdf", "true",
        "-e", "captureEvidence", evidence ? "true" : "false",
        "-e", "pdfDocumentId", documentId,
        "-e", "pdfShaV1", shaV1, "-e", "pdfShaV2", shaV2,
        "-e", "emailA", credentialsA.email, "-e", "passwordA", credentialsA.password, "-e", "uidA", a,
        "-e", "emailB", credentialsB.email, "-e", "passwordB", credentialsB.password, "-e", "uidB", b,
      ];
      async function runPhase(method) {
        const test = new Deno.Command(adb, {
          args: ["-s", device, "shell", "am", "instrument", "-w", "-e", "class", group + "#" + method,
            ...localArgs, "vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner"],
          stdout: "piped", stderr: "inherit",
        });
        const result = await test.output();
        const output = new TextDecoder().decode(result.stdout);
        console.log(output);
        assert.ok(result.success && /OK \(1 test\)/.test(output) && !/AssumptionViolated|INSTRUMENTATION_FAILED/.test(output),
          "Android cross-client phase failed: " + method);
      }

      await runPhase("createsPinnedNoteFromBrowserPdf");
      const storedNotes = await db.collection("users/" + a + "/notes")
        .where("docId", "==", documentId).get();
      assert.equal(storedNotes.size, 1, "Android owner created one note for the browser's exact docId");
      const note = storedNotes.docs[0];
      assert.equal(note.get("sourceVersionId"), "v1");
      assert.equal(note.get("pageNumber"), 2);

      assert.equal((await auth.signIn(credentialsA)).ok, true);
      const tokenA = await auth.token(a);
      const request = (token, path, payload, key) => fetch(settings.endpoint + "/v1/files/" + path, {
        method: "POST", headers: {
          Authorization: "Bearer " + token, "Content-Type": "application/json",
          ...(key ? { "Idempotency-Key": key } : {}),
        },
        body: JSON.stringify(payload), redirect: "error",
      });
      const reservation = await request(tokenA, "upload-intent", {
        documentId, expectedVersion: browserDocument.get("version"), courseId,
        fileName: "cross-client-pinned-v2.pdf", mimeType: "application/pdf", sizeBytes: v2.length, sha256: shaV2,
      }, documentId + "-cross-client-replace");
      assert.equal(reservation.status, 201);
      const reserved = await reservation.json();
      assert.equal(reserved.documentId, documentId);
      assert.equal(reserved.versionId, "v2");
      const signed = new URL(reserved.signedUploadUrl);
      assert.equal(signed.origin, settings.endpoint);
      assert.ok((await fetch(signed, {
        method: "PUT", headers: { "Content-Type": "application/pdf", "x-upsert": "false" },
        body: v2, redirect: "error",
      })).ok, "Upload distinct replacement PDF");
      const finalized = await request(tokenA, "finalize", { intentId: reserved.intentId, versionId: "v2" },
        documentId + "-cross-client-replace-finalize");
      assert.equal(finalized.status, 200);
      assert.equal((await finalized.json()).sha256, shaV2);
      assert.equal((await browserDocument.ref.get()).get("currentVersionId"), "v2");
      assert.equal((await note.ref.get()).get("sourceVersionId"), "v1");

      assert.equal((await auth.signIn(credentialsB)).ok, true);
      const tokenB = await auth.token(b);
      assert.equal((await request(tokenB, "download-url", { documentId, versionId: "v1" })).status, 403);
      await runPhase("reopensPinnedBytesAfterReplacementAndVerifiesDeletionAndIsolation");
      assert.equal((await browserDocument.ref.get()).get("status"), "DELETED");
      assert.equal((await note.ref.get()).get("sourceVersionId"), "v1");
      assert.equal((await note.ref.get()).get("pageNumber"), 2);
      assert.equal((await request(tokenA, "download-url", { documentId, versionId: "v1" })).status, 410);
      assert.equal((await db.doc("users/" + b + "/documents/" + documentId).get()).exists, false);

      if (evidence) {
        for (const name of [
          "tv2-cross-client-android-reader.png", "tv2-cross-client-android-created-note.png",
          "tv2-cross-client-android-newer-note.png", "tv2-cross-client-android-pinned-reader.png",
          "tv2-cross-client-android-latest-reader.png", "tv2-cross-client-android-deleted-note.png",
        ]) {
          const result = await new Deno.Command(adb, {
            args: ["-s", device, "exec-out", "run-as", "vn.hcmus.uniflow", "cat", "files/" + name],
            stdout: "piped", stderr: "inherit",
          }).output();
          assert.ok(result.success && result.stdout[0] === 137, "Capture native PNG after both phases pass");
          await Deno.writeFile(evidence + "/" + name, result.stdout);
        }
      }
      console.log("PASS same-owner Chromium PDF -> Android MainActivity reader/note -> distinct real v2 -> cold pinned v1 bytes/page -> source deletion and B isolation");
    }
  }
} finally {
  await local.close();
}
