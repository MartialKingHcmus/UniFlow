# UniFlow - Team setup

Status: **LOCAL_READY / CLOUD_PENDING**. Local development can start from develop; Cloud acceptance and Foundation freeze remain blocked. See [acceptance](MASTER_ACCEPTANCE_CHECKLIST.md).

## Toolchain

| Component | Baseline |
|---|---|
| Android | Existing Gradle wrapper and dependencies; compileSdk 37, targetSdk 36, minSdk 24 |
| Gradle JDK | JDK 25, matching CI |
| Firebase Emulator JDK | JDK 21+; set JAVA_HOME and put its bin first on PATH |
| Android device | API 35/36 AVD or authorized USB device |
| Node | Node 22 in CI; audit host Node 24.15.0 |
| Firebase CLI | Rules CI pins 14.14.0, File API CI pins 15.39.0; audit host 15.37.0. Pin per gate until the team agrees one version |
| Deno | 2.9.10, matching File API CI |
| Supabase CLI | 3.8.0 via npx; no global upgrade required |

Deno can be isolated: npm install --prefix <temporary-tools-directory> --no-audit --no-fund --ignore-scripts deno@2.9.10. Use that package's deno executable directly or put its directory on the current terminal PATH. This does not alter the global toolchain.

## Clone and local run

~~~powershell
git clone https://github.com/MartialKingHcmus/UniFlow.git
Set-Location UniFlow
git fetch origin
git switch -c feature/tvX-topic origin/develop
node firebase/tests/write-demo-google-services.mjs
firebase.cmd emulators:start --config firebase/firebase.json --project demo-uniflow --only auth,firestore,storage
~~~

In a second terminal:
~~~powershell
node firebase/tests/emulator-smoke.mjs --seed
Set-Location android
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
~~~

Seed creates disposable a@abc.cc, b@abc.cc and c@abc.cc with password 12345678 for Auth Emulator only. It creates sample Course/Semester data for A. Never use these credentials in Cloud. Emulator data is ephemeral unless explicitly exported.

Android debug defaults to demo-uniflow; AVD connects through 10.0.2.2. Ports: Auth 9099, Firestore 8080, Storage 9199, Functions 5001 (legacy local only), Hosting 5000. Add functions only for the local TV3 Callable path after its Node dependencies are ready.

For USB, reverse required ports with adb reverse tcp:9099 tcp:9099 (repeat for 8080/9199 and 5001 when needed), then build with -PfirebaseEmulatorHost=127.0.0.1. Inspect adb devices and explicitly select your device before installing.

## Verification

Stop the interactive emulator before running an emulators:exec gate.
~~~powershell
firebase.cmd emulators:exec --config firebase/firebase.json --project demo-uniflow --only auth,firestore,storage "node firebase/tests/emulator-smoke.mjs && node firebase/tests/storage-smoke.mjs"
node --test supabase/tests/poc1-files-api.test.mjs web-upload/tests/web-upload.test.mjs
deno check --config supabase/functions/files-api/deno.json supabase/functions/files-api/index.ts
~~~

For File API Auth/Firestore integration, follow [TV2 PoC guide](TV2_POC1_STORAGE.md). Its Storage HTTP fixture is not hosted Storage evidence.

## Cloud access

Get the approved google-services.json privately from Khoa. Put it only at android/app/google-services.json and confirm git check-ignore excludes it. Never paste or commit its contents. Cloud debug is explicit: -PfirebaseEnvironment=cloud; File API URL is a separate -PlearningFilesApiUrl property. Return to default emulator debug for daily work.

The confirmed Cloud targets and current blockers are in [environment matrix](ENVIRONMENT_MATRIX.md). Cloud Firestore currently denies all. A build flag does not deploy, seed or grant access.

## PRs and handoff

Use develop as PR base, independent review, and real runtime UI evidence for UI changes according to [Git workflow](GIT_WORKFLOW.md). Keep feature work in your package. Shared changes require [owners](TEAM_OWNERSHIP.md) and affected consumers.

Local readiness does not mean every feature uses a real backend. [Contracts](SHARED_CONTRACTS.md) records pending integrations. Fresh-clone, device session isolation and hosted E2E must be recorded separately before ACCEPTED.
