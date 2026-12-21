# Nam / TV3 Project MVP

Branch: `feature/tv3-project`. Includes Firebase Foundation and a merge of main
through `2bbe67f`. The branch was pushed through `adf7e2a`; later changes require
their own push. No merge into main is implied by this document.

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
Debug defaults to `demo-uniflow`; explicit Cloud debug is described in [Cloud testing](CLOUD_TESTING.md). Its host defaults to `10.0.2.2` for an AVD;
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

## Client UX and input handling — 2026-12-13

The Project feature now uses scrollable forms with a fixed action footer, keyboard
insets, inline errors, counters, save-in-progress controls and discard confirmation.
Forms keep their drafts in saved state. A deadline uses a date/time picker and the
device timezone; past deadlines remain valid with an explicit warning. Editing
another field preserves the original deadline's seconds/milliseconds.

Project names support Vietnamese and emoji and reject blank/invisible text,
malformed Unicode, control characters and values above 200 UTF-16 units. Optional
descriptions allow paragraphs up to 4000 units. Large paste attempts are rejected
with feedback while retaining the previous value. Hours accept `2,5` and `2.5`
within 0–1000; negative, non-finite, scientific/ambiguous input and underflow are
rejected. Invite codes normalize copied spaces/dashes and require exactly 16 hex
characters. Checklist entries reject duplicate normalized names and stop at 30.
The server remains responsible for authorization and validation.

Removed assignees/courses/milestones, changed document versions and changed task
roles block stale submissions with an explanation. Backend failures preserve form
data and show Vietnamese recovery messages. Course loading has its own retry
control. Repeating an identical timed-out command retains its idempotency key.
Workspace search accepts Vietnamese without accents. Kanban has an assignee
filter and full-width task cards with status tabs on phones; wider screens retain
multiple columns.

Verification: debug app/test APK build, lint and all 26 JVM tests passed. Nine
Compose interaction tests compile, covering validation, duplicate saves, draft
restoration, stale versions and a role change. Physical-device execution is
currently **not verified**: Realme RMX5062 / Android 16 rejected the test APK with
installation error `-99` and the device installer also rejected reinstallation of the main APK with `-99`.
The test runner removed the previously installed app; the new app has not yet
been restored on the phone. Device unlock/installation confirmation is pending.
A Gradle `BUILD SUCCESSFUL` after that device failure is not a passing UI test.
New screenshots and full light/dark, keyboard and rotation acceptance remain
pending; see the TV3 section of the shared PR evidence page.

To run only the form tests once the phone accepts APK installation:

```sh
cd android
ANDROID_SERIAL=<phone-serial> ./gradlew :app:connectedDebugAndroidTest \
  -PfirebaseEmulatorHost=127.0.0.1 \
  -Pandroid.testInstrumentationRunnerArguments.class=vn.hcmus.uniflow.feature.project.ProjectFormsTest
```

These tests use isolated Compose activities and do not send test form data to
Firebase. The Android test runner can reinstall the app; use the phone command
above afterward and sign in to a demo account if prompted.

Official references used for these choices:
[Material touch targets and semantics](https://developer.android.com/develop/ui/compose/accessibility/api-defaults),
[Compose text fields](https://developer.android.com/develop/ui/compose/text/user-input),
[date pickers and UTC calendar dates](https://developer.android.com/develop/ui/compose/components/datepickers).

## Cloud configuration handoff

A Functions region is its deployment location. Android currently requests callable
Functions in `us-central1`; the leader should confirm the actual deployed region
in Firebase Console or `firebase functions:list`. Client and callable locations
must match. Region is configuration, not a password. No deployment or cloud
project switch was performed by this UX change. See
[Firebase locations](https://firebase.google.com/docs/functions/locations).

Google Sign-In is now integrated through Credential Manager and Firebase Auth.
It requires Google provider enabled, the development signing SHA-1 registered,
and an updated root `google-services.json` with the web OAuth client. Cloud debug
is explicitly selected with `-PfirebaseEnvironment=cloud` or the `cloud-phone`
script command. An Admin service-account private key is not needed in the Android
app. See [Cloud testing](CLOUD_TESTING.md) for commands and remaining Cloud checks.

## Cloud debug and device verification — 2026-12-13

Source: `b14a2409a86dd01d68425ba52cff817f3d6dfecb`. The updated root JSON matched
the Android package and debug signing SHA-1, and contained Android + web OAuth
clients. Cloud generated resources were verified to select that project's config,
not the coexisting ignored demo fixture; the build flag disabled emulators.
A subsequent Emulator build selected `demo-uniflow` with emulators enabled.
Both modes built and passed 30 JVM tests; Cloud lint and test APK compilation passed.

The Cloud APK was installed with `adb install -r` and launched successfully on
Realme RMX5062 / Android 16. The real signed-out screen showed an available Google
button. The nine Project form tests and four isolated Auth UI tests then ran on
the device; Android TestRunner reported **13 tests, 0 failed, 0 ignored**. The host
ADB logging process was interrupted, so the final result was collected directly
from that instrumentation process's TestRunner log. App installation was retained
and MainActivity reopened afterward.

These device tests use fake Auth calls and local form callbacks. They validate
forms and UI behavior, not real Google consent/token exchange, shared Cloud Rules,
backend deployment or the full multi-account MVP. The phone user subsequently selected their own Google account and confirmed
a successful real sign-in. The signed-in logout action was also observed in the
app; no personal account was selected by the agent. Firebase CLI could not list Functions because it was not authenticated;
The signed-in Project screen loaded its empty list from Firestore. A read-only
GET to the configured `us-central1` projectCommand endpoint returned HTTP 404,
so Cloud Project writes cannot be verified until that callable is available in
the configured region. Earlier installation failures above are
historical and were resolved after the device accepted installation.

## Review and remaining integration

Shared theme/navigation, Gradle/Firebase configuration, callable exports, discovery-index Rules and
the project schema need Khoa/Tech Lead and consumer review before merging. An's
FileRepository/storage-role contract is still required for P1 attachments; no
Storage Rules or another owner's feature package was changed. Cloud deployment
and production permission/quota review are separate from the tested local suite.


## Develop synchronization — 2026-12-14

Merge commit: `ab6cd0cb05804fdb24a8cf5c780b9fdc87391b7b`.
Develop base: `af1574babcdaa6f16821d492824775fa29e8e7b6`.
The merge preserves the history of both branches. It brings in TV2's mock My
Courses screen, its document-library navigation, and Foundation v1 governance.

Four conflicts were resolved: README, LearningPlaceholderScreen, Firebase
Foundation guide and Project schema. Learning's courseId/back callback interface
was retained with localized placeholder labels. The root Learning tab also stays
selected for its nested document-library route. Foundation ownership and review
rules were retained; the Project document distinguishes implemented P0 behavior
from proposed archive/revocation fields. The private Cloud-debug option remains
an explicitly selected feature-branch extension requiring shared review.

On this merged source, Cloud app/test APK build and lint passed. All 52 JVM tests
passed with zero failures/errors/skips, including the newly merged Learning tests.
`python scripts/verify_site.py` passed. No Cloud deployment was performed.

The merged Cloud APK was installed with `adb install -r` on the connected Realme
RMX5062 / Android 16 and MainActivity launched successfully. A settings device
check timed out waiting for the initial UI; the next case was interrupted after
Nam asked to stop automated screen changes. Automated device testing was stopped
and the test app process closed. Those settings checks and runtime screenshots
are not reported as passed on this merge. TV2's My Courses screen still uses its
own mock data and inherited Vietnamese UI; this merge does not make it a Firebase
course producer. Shared feature/contract review remains required before merging
the PR to develop.
