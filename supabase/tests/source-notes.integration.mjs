import assert from "node:assert/strict";
import { createFirebaseAuth } from "../../web-upload/public/js/firebase-client.js";
import { startLocalLearningFilesApi } from "./local-learning-files-api.mjs";
import { verifySourceNoteLifecycle } from "./source-note-contract.mjs";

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
  assert.equal((await auth.signIn(credentialsA)).ok, true);
  const tokenA = await auth.token(a);
  assert.equal((await auth.signIn(credentialsB)).ok, true);
  const tokenB = await auth.token(b);
  await verifySourceNoteLifecycle({
    endpoint: settings.endpoint, firestoreOrigin: settings.firestoreOrigin,
    ownerUid: a, otherUid: b, tokenA, tokenB, courseId, pdf,
  });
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
