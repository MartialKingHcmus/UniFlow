# Nam / TV3 Project MVP

Branch: `feature/tv3-project`. Created from `origin/develop` and fast-forwarded to
`origin/main` to include the already-merged Firebase Foundation (develop was five
commits behind). No remote branch was pushed or merged.

## Implemented P0 scope

- F3.01: create/edit/delete projects, description, shared course reference and deadline.
- F3.02: owner/leader/member roles; owner controls promotion and removal. Assigned
  tasks must be reassigned before a member can be removed. Owner cannot be demoted.
- F3.03: random 16-character expiring invite codes; join requests and leader approval/rejection.
- F3.06: manual assignee selection and estimated hours.
- F3.07/08: five Kanban statuses, task details, priority, checklist, deadlines and
  atomic history. Managers edit tasks; assignees update their own status/check marks.
- F3.09: milestone CRUD, task links, chronological timeline and computed completion.
- F3.14: task counts, percentage and overdue counts. Empty progress is unknown;
  overdue is independent of status and excludes DONE. Counts update every 30 seconds.

AI analysis, meeting polls, comments, attachments, submission review and reports
remain P1/P2. They are not part of this implementation.

## Shared stack and integration

Kotlin/Jetpack Compose, ViewModel + StateFlow, existing shared CourseRepository,
Firestore listeners and Firebase callable Functions in TypeScript/Node 22.
No Express server or duplicate auth/course/file implementation.

`FirebaseServices.projectSummaryRepository` implements the existing TV1/TV5
`ProjectSummaryRepository`. It observes the signed-in user's server-maintained
`users/{uid}/projectRefs`. It does not expose another user's private project list.
Project deadlines are supplied through this existing contract; automatic calendar
event creation remains with TV1 and must use their opt-in contract.

The Android Functions SDK uses the same named Firebase app as Auth and Firestore.
Debug always uses `demo-uniflow`. Its host defaults to `10.0.2.2` for an AVD;
`-PfirebaseEmulatorHost=127.0.0.1` selects USB forwarding for a physical phone.
Release retains the foundation's configured cloud Firebase app. No Cloud deployment
or billing change is included.

## Run on a phone (Linux/macOS shell)

Prerequisites: Node **22**, npm, JDK 25 (Gradle), Android SDK Platform 37,
platform-tools/adb and a USB-debugging-authorized phone. Configure `ANDROID_HOME`
or ignored `android/local.properties`. Firebase CLI is used if installed; otherwise
the script uses `npx firebase-tools`. It can also be set with `FIREBASE_CLI=/path/to/firebase`.

From the repository root, first select Node 22 (for example `nvm use 22` if using
nvm). Terminal 1, leave running:

```sh
bash scripts/project-dev.sh services
```

After Firebase reports ready, terminal 2:

```sh
bash scripts/project-dev.sh phone
```

The phone command seeds local accounts, creates an ignored public debug-only
Google Services fixture if needed, builds, forwards ports **9099, 8080 and 5001**,
installs and opens the app. Sign in with `a@abc.cc` / `12345678`. Other demo
accounts: `b@abc.cc`, `c@abc.cc`, same password. Keep services and USB connected.
Set `ANDROID_SERIAL` if more than one physical device is attached.

Services import and export local data in ignored `.firebase/project-dev-data`.
Stop services with Ctrl+C to export before closing the terminal. The isolated
test command uses fresh data and does not import this development snapshot.

If a port is taken, the script reports which ports. Use an already-running suite
only if it includes Auth, Firestore **and Functions**. Stop the prior suite using
its terminal's Ctrl+C before restarting; inspect leftover processes with `ss -ltnp`
on Linux. The script never kills unrelated services or deletes emulator data.

## Automated verification

Stop the services terminal with Ctrl+C first, or use the PID-checked local-suite stop
command below. Tests start an isolated suite on the same ports. From the repository root:

```sh
bash scripts/project-dev.sh stop
bash scripts/project-dev.sh test
```

This builds Functions, runs its unit tests, builds Android, runs JVM tests and lint,
then runs the original ten Firestore Rules checks and the Project multi-account
integration checks against real Auth/Firestore/Functions emulators. It does not
deploy anything. Android JVM tests cover empty progress, overdue boundaries, DONE
and reopen behavior. The integration test covers server authorization and actual
database state; it is not an Android device UI test.

Manual two-account check: owner creates a project/milestone/task and invite; a
second account requests to join; owner approves and assigns a task; member updates
its checklist/status; both devices see progress change. An outsider must not see
the project. Force an offline/USB disconnect and confirm writes show an error;
repeating the same save reuses its request ID. A stale editor must be closed and
reopened after an ABORTED error.

## Verification record — 2026-12-07

Verification passed using Node 22 and JDK 25: Functions build/unit tests, Android
assembleDebug/JVM tests/lintDebug, 10 existing Firestore checks and the final 58-check
Project integration suite (including shared callable aliases and rejection of stale
edits after deletion). The Project JVM suite contains three
tests; no skipped or failed tests in that suite. Lint completed successfully with
warnings (including available dependency updates and the clipboard API deprecation).

The phone command built, installed and launched the debug APK successfully on
Realme RMX5062 / Android 16. UI inspection confirmed the signed-in Project
workspace shows Create Project and Enter Invite Code, replacing the placeholder.
Full two-device UI acceptance, offline recovery and rotation are manual acceptance
checks; they are not claimed as automated Android UI test results.

## UI reference and contrast correction — 2026-12-07

The visual references are [TV3 workspace](../../uniflow-assets/tv3-1.png),
[TV3 Kanban](../../uniflow-assets/tv3-4.png), and the blue brand tokens in
`assets/css/tokens.css`. They are reference mockups, not real project data.

The initial MVP applied MaterialTheme without a root Material Surface. Plain Text
therefore inherited black content color on the dark window background. The root
theme now supplies both surface and foreground colors; edge-to-edge system bars
also adapt to light/dark mode. The workspace now follows the reference's blue
accent, charcoal cards, summary tiles and progress hierarchy, with real empty
states and project counts. Navigation uses consistent outline icons; the Kanban
uses a phone-sized two-column layout.

The revised build passed assembleDebug, testDebugUnitTest and lintDebug. Actual
workspace screenshots were inspected on Realme RMX5062 in both light and dark mode,
including system-bar contrast. The original dark setting was restored and the
updated app left open. This visual check does not replace the full manual
two-account workflow or establish pixel-perfect matching to the reference.

## Review and remaining integration

Shared theme/navigation, Gradle/Firebase configuration, callable exports, discovery-index Rules and
the project schema need Khoa/Tech Lead and consumer review before merging. An's
FileRepository/storage-role contract is still required for P1 attachments; no
Storage Rules or another owner's feature package was changed. Cloud deployment
and production permission/quota review are separate from the tested local suite.
