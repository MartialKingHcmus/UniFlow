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

## Web client staging

The team can run the Emulator without the backend credential or Cron secret. The project owner can generate a separate local Web config using Node 22+ after preparing the six fields in [web-upload/.env.example](../../web-upload/.env.example). Keep the root `.env.example` unchanged; it is the separate local Gemini template, not a Web generator input. Never copy Gemini or backend credential fields into `uniflow-client.env`. Use an absolute path to an existing private input file and a new output path. The generator refuses to overwrite a file.

~~~powershell
node scripts/generate-web-config.mjs "C:\Users\Khoa\.uniflow-secrets\uniflow-client.env" "D:\UniFlow\build\uniflow-client-staging\firebase-config.js"
~~~

This path is specific to Khoa's machine. Other members use their own path and obtain the public Web configuration from the project owner or Firebase Console. To create a complete local Hosting artifact, select a new directory and run:

~~~powershell
node scripts/package-web-upload.mjs "C:\Users\Khoa\.uniflow-secrets\uniflow-client.env" "D:\UniFlow\build\uniflow-hosting-artifact"
~~~

The artifact contains its own firebase.json, SHA256.json and public directory with generated client configuration. The packager reads public assets from the current commit and refuses modified, untracked or ignored files under web-upload/public. Use a checkout at the candidate SHA. Record that SHA and the SHA-256 of SHA256.json in the approved deployment manifest. Before Hosting deployment, compare that digest with the approved manifest and run:

~~~powershell
node scripts/hosting-artifact-hashes.mjs "D:\UniFlow\build\uniflow-hosting-artifact"
~~~

For approved F5 only, pass the absolute artifact firebase.json to Firebase CLI with --config and use --project uniflow-dev-9100d --only hosting. The repository firebase/firebase.json points to the tracked placeholder and is for local use in this workflow. Keep backend credentials and Cron secrets out of the artifact and member handoff.

A fresh clone of the tooling branch at 64c348d on Windows with the documented JDK and an existing Android SDK and Gradle cache generated the ignored demo fixture, passed preflight and built Android debug. Web tests passed 17/17 at that SHA. Individual member login and feature validation are still pending.

| Member | Local setup | Optional Cloud inputs after approval |
|---|---|---|
| TV1 Khoa | Demo fixture and Emulator | Android google-services.json; Web client config when staging |
| TV2 An | Demo fixture and Emulator | Android google-services.json and approved Files API URL |
| TV3 Nam | Demo fixture and Emulator | Android google-services.json; local Functions only if needed |
| TV4 Hoàng | Demo fixture and Emulator | Android google-services.json |
| TV5 Đạt | Demo fixture and Emulator | Android google-services.json |

No member needs the Edge service account JSON, service-role key or Cron secret to run Android Emulator.

After #43 lands, each member records their develop SHA and confirms clone/sync, toolchain, demo fixture, Emulator startup, Android build/launch and test login. Attach the result of one local workflow in the member's own package. TV2 checks a Learning workflow, TV3 a Project workflow, TV4 a Course/Semester workflow and TV5 a Career workflow. Record missing contracts or fixtures beside the affected workflow. Use the shared contracts and environment matrix linked in START_HERE for the current endpoints and review status. Local confirmation and hosted acceptance are tracked separately.

## TV2–TV5 onboarding confirmation

Each owner completes this checklist on their own machine after the setup PR is integrated. Use the same develop SHA in the confirmation so the group can compare results.

| Check | TV2 An | TV3 Nam | TV4 Hoàng | TV5 Đạt |
|---|---|---|---|---|
| Clone or sync origin/develop and record SHA | ☐ | ☐ | ☐ | ☐ |
| Install listed JDK, Android SDK, Node, Firebase CLI and Deno tools | ☐ | ☐ | ☐ | ☐ |
| Generate ignored demo google-services.json fixture | ☐ | ☐ | ☐ | ☐ |
| Start Auth, Firestore and Storage Emulators with demo-uniflow | ☐ | ☐ | ☐ | ☐ |
| Build, install and open Android debug | ☐ | ☐ | ☐ | ☐ |
| Sign in to a disposable Auth Emulator account and sign out | ☐ | ☐ | ☐ | ☐ |
| Run one owned workflow and its relevant tests | ☐ | ☐ | ☐ | ☐ |
| Record result or blocker in the member's PR | ☐ | ☐ | ☐ | ☐ |

Feature smoke to select: TV2 uploads and opens a Learning document through its configured local test API; TV3 creates and edits a local Project item; TV4 reads canonical Course/Semester data and runs a Performance test; TV5 saves and reloads a Career profile for the signed-in Emulator UID. If a service needs an integration fixture that is not available locally, report that blocker instead of using Cloud server credentials.

## PRs and handoff

Use develop as PR base, independent review, and real runtime UI evidence for UI changes according to [Git workflow](GIT_WORKFLOW.md). Keep feature work in your package. Shared changes require [owners](TEAM_OWNERSHIP.md) and affected consumers.

Local readiness does not mean every feature uses a real backend. [Contracts](SHARED_CONTRACTS.md) records pending integrations. Fresh-clone, device session isolation and hosted E2E must be recorded separately before ACCEPTED.
