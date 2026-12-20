# Nam / TV3 — P1

Branch `tv3-p1` starts from `feature/tv3-project` at `514e9b9` (PR #16).
Scope: baseline v3.1 §5, `members/tv3-project.html`, and `tv3-project.md`.
Same stack: Kotlin/Compose, Firebase SDK/callables, TypeScript, Node 22.
No Express service, client-side AI key, or changes to another owner's feature package.

2026-12-19: `tv3-p1-supabase` carries the remaining P1 work and an opt-in
Supabase Free backend/storage candidate. Firebase Google Auth/Firestore remain
shared. See [setup, deployment and limitations](TV3_SUPABASE.md). The private
Supabase bucket and Edge function are deployed; **50 hosted checks** pass against
real Firebase Auth/Firestore and Supabase Storage. The approved private Firebase
test database is configured, billing remains disabled, and the real-URL APK is
installed/opened on RMX5062. On 2026-12-21, Nam reported that the previously
failing phone flow worked after the fix. Full multi-account, retry and picker
acceptance remains pending. The Android callable Int64 fix and compact Project
layout are documented in [the deployment/acceptance record](TV3_SUPABASE.md).

## Coverage and remaining integration

| Feature | Implementation | Still pending |
|---|---|---|
| F3.04 | Authorized text, consent, Gemini draft with verbatim source excerpts, manual fallback | PDF/image input through TV2; Cloud rollout and real-data PoC |
| F3.05 | Editable requirements/deliverables, bounded task/milestone batch, assignees/dates/checklists, atomic confirmation and deduplication | Device acceptance |
| F3.06 | Declared skill/capacity suggestions minus open work and other draft assignments; explicit selection and advance assignment to team placeholders | Verify the shared self-report convention and whether the rule should also rank by the member's project role |
| F3.10 | Opt-in free intervals, unknown handling, ranked slots/counts, manual poll/votes, confirmed project meeting and validated Meet link | TV1 availability/calendar and notification integration |
| F3.11 | Task comments; AI or manual minutes; versioned Owner/Leader publication, member reads | Device acceptance; P2 Meet/audio import excluded |
| F3.12 | Versioned HTTPS resources; project file panel with upload/progress/cancel/retry/private download/delete; additive ProjectFileRepository; Firebase-local adapter and hosted Supabase file smoke verified | File selector in resources; TV2/TV1 contract review; full device permission and retry coverage |
| F3.13 | Link submission by assignee, another leader approves/requests changes; versions and history; server accepts authorized READY file references | File selection UI and device acceptance |
| F3.15 | Open task/estimated-hour workload, declared capacity, no contribution ranking | Device acceptance |
| F3.16 | Explainable overdue, blocked, unassigned, near-due milestone and capacity warnings | No AI prediction |
| F3.17 | Snapshot CSV, UTC timestamps, quoting/formula neutralization, Android document picker | Report date range specified in the TV3 feature list; device export acceptance. PDF is P2 |
| F3.18 | Requirements, task/resource links, exact comparison of entered filenames, explicit external-submission confirmation | Verify workflow against actual file references and uploader filenames |

Do not mark all P1 DONE/Cloud verified. In particular, files and shared
calendar/notifications are integration work, not hidden mock implementations.

The current Project UI includes a team-hours graph based on estimated effort
for tasks due this week. The Android home-screen widget lists upcoming To Do tasks for the next 1–30
days. **Settings → Widget** has an independent Light, Dark or Glass theme and
a filter for direct and placeholder assignments. Tapping a task opens its
regular Project details. Android schedules background refreshes, so updates
can lag behind Firestore. **Settings → Notifications** can also schedule a
local reminder for each confirmed Project meeting. Exact timing uses Android
exact alarm access when available.

Project owners can create named Member or Leader placeholders before inviting
anyone. An invite preview lists vacant placeholders. The existing approval
step binds the person to the slot. Owners control Leader permissions and
can swap people between occupied slots without rewriting task history.
Slot assignments follow the occupant. Direct account assignments stay put.

### New project planning and notifications

The AI project editor sends only the explicitly approved idea and context, project
name, team size and number of planning weeks to Gemini. The owner reviews the
placeholders and plan before a single transaction creates the project. The plan
covers up to 52 weeks. It creates proposed meeting polls with a purpose for each
week, so the team can vote or confirm the time. It does not create calendar
invitations. The owner can review and edit the resulting project in the usual views.

Members can leave from Project settings by typing the confirmation or using
enabled biometrics. The server revokes access and vacates their placeholder.
Existing activity retains the former member's identity. Android sends owner
notifications for pending join requests and can also notify the owner about
member task changes. The app checks for changes in the background and when an
owned project refreshes in the foreground.

## Local environment

The supplied key is saved in ignored root `.env`, alongside `GEMINI_MODEL`.
For a fresh checkout, copy `.env.example` to `.env` and set your own key.

```sh
node scripts/project-ai-env.mjs
```

This copies the key into ignored `functions/.secret.local` and the non-secret
model into ignored `functions/.env`, preserving other variables. It prints no
credentials. Android never reads these files. Cloud uses `defineSecret`; do not
deploy an API key as an ordinary environment variable. No Cloud secret,
Function, Rule, index, TTL policy, billing or deployment setting was changed.

The synthetic Vietnamese PoC verified `gemini-3.5-flash-lite`; 2.5 Flash returned
404 for this account. Recheck model access for other accounts. Both Project
flows implement the existing `GeminiClient`/`PROJECT_ANALYZER` boundary with
separate prompt versions. Khoa's shared-AI review remains required; other
features' AI pipelines remain skeletons.

Before external I/O, the server checks auth, project, Owner/Leader role, meeting
where applicable, consent and a combined 20-attempt/UID/UTC-day quota. Failed
attempts count. It rechecks role after generation. Source is bounded to 30,000
characters, provider timeout to 40 seconds, with no automatic retry. Provider
headers/responses and raw source are not logged or persisted. Accepted short
evidence excerpts may become task descriptions after confirmation. Exact source
matching and JSON validation do not establish factual correctness: human review
is required. App Check and global abuse/budget controls need deployment review.

## Run and test

Use Node 22 and the repository's existing JDK/SDK setup. The 2026-12-18 phone
installation/launch record is below; repeated phone UI automation remains stopped.

```sh
# Terminal 1: local Auth/Firestore/Functions, persistent development data.
bash scripts/project-dev.sh services
# Terminal 2: only when you want to install/open on the connected phone.
bash scripts/project-dev.sh phone

# Stop services first; this test starts an isolated suite.
bash scripts/project-dev.sh test

# Optional: while services run, send two synthetic samples to live Gemini.
node firebase/tests/project-ai-poc.mjs --live-ai
```

`phone` uses the local demo account shown by the script, separate from the
Google-authenticated Cloud sandbox. A Cloud APK alone does not supply the
undeployed P1 backend. The normal test runner never makes live AI requests.

```sh
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug \
  :app:assembleDebugAndroidTest -PfirebaseEnvironment=cloud
```

Evidence: Android build/lint and JVM tests; backend unit tests; baseline Rules,
P0 and P1 Emulator suites; two live synthetic Vietnamese samples through
authenticated callables. The assignment PoC created three tasks only after
explicit confirmation. The undecided meeting sample produced zero decisions
and action items, then published through the normal reviewed flow.

Device acceptance remains: VI/EN, themes, font scaling, pickers, confirmations,
editor recreation, two-account realtime and document-picker export. No new P1
runtime screenshots or passed instrumentation run are claimed.

### Verification record — 2026-12-14

Final source: `b8e4b930a1a9a8a7d79efe10f03bbacb5dac542d` (backend milestone
`85a0800`). JDK 25 / Node 22.24.0; checks ran on the same worktree contents
before the source commits were created.

- Android Cloud debug app and instrumentation APK builds: passed. Lint: passed
  with existing warnings. JVM: **58 tests, 0 failures/errors/skips**.
- Functions TypeScript build and **10 individual unit tests**: passed. The normal
  npm runner also passes; the direct import run records the individual tests.
- Isolated local Emulator: **10 Rules checks + 58 P0 checks + 92 P1 assertions**,
  all passed. Final regression sends no live AI requests.
- Live PoC ran during implementation with the same final AI/P1 provider source:
  two Vietnamese synthetic samples through authenticated Emulator callables,
  `gemini-3.5-flash-lite`; three tasks after explicit confirmation, zero invented
  meeting decisions/actions. It was not a deployed Cloud callable test.
- Root `.env` and Functions secret override are ignored; credential scan of
  tracked/candidate files passed. No phone install, launch or UI automation.
- Shared site link/asset verification passed. See [TV3 P1 evidence](../reports/pr-evidence/index.html#tv3-p1).

## Review, compatibility and rollback

Review: Khoa for shared Functions/AI and P0 authorization hardening; TV1 for
availability/calendar/notifications; TV2 for file lifecycle; an independent peer
for Project. Direct project client writes remain denied under current Rules.
The new additive collections use canonical project-member reads.

Once submitted, `reviewRequired` prevents bypassing approval through P0 task
updates. Pending review locks task edit/delete; self-review is denied. Only a
leader can reopen reviewed completed work. Member removal clears shared
capacity/availability; existing task reassignment checks remain.

No Cloud migration ran. Before deployment, rollback can revert code. After P1
data exists, preserve the review guard or migrate/archive affected tasks before
rolling authorization back to P0.

References: [Firebase secrets](https://firebase.google.com/docs/functions/config-env),
[Gemini structured output](https://ai.google.dev/gemini-api/docs/structured-output),
[models](https://ai.google.dev/gemini-api/docs/models).


## Local sync after PR #16 review — 2026-12-17

Merge source `f6baf32` incorporates reviewed P0 branch `376b94d`, including
current develop `e3d851e`, removal of cross-owner feature changes, the SDK-valid
demo key and Settings recreation fix. All original P1 milestones are preserved.
After resolving only P1 resource/report insertions, build/lint and 79 JVM tests
passed (zero failures/errors/skips); Functions build, 10 unit cases and 92 P1
Emulator assertions also passed. No new live Gemini request or P1 phone UI
automation was performed during this sync.

PR #16 remains P0/shared scope and has passing CI. Its 17 AVD instrumentation
tests and 16 screenshots correspond to P0 source `70f71d5`, not a new P1 UI
acceptance run. Nam's phone has that verified PR APK; local checkout remains
`tv3-p1` for continued P1 work. The P1 branch is still local; this sync does not
publish or merge it. See [PR review follow-up](PR16_REVIEW_FIXES.md).

## P1 phone launch — 2026-12-18

Source `c12c07f`, local branch `tv3-p1`, clean worktree before this record.
`assembleDebug` passed with Emulator mode and host `127.0.0.1`. The P1 APK was
installed with `adb -s 3B1F6EE9CEQTEDU1 install -r` on Realme RMX5062;
MainActivity opened with `Status: ok` (cold launch). USB ports 9099, 8080 and
5001 are forwarded to the local Auth/Firestore/Functions suite. This replaces
the P0 review APK that was installed on the previous day.

Services were started with the persistent `project-dev.sh services` workflow.
Demo accounts were seeded. Sign in locally as `a@abc.cc` / `12345678`, open or
create a project, then scroll the workspace tab row to Planning, Meetings,
Delivery and Insights. Keep the cable connected and services running.

The explicit live AI PoC passed through authenticated local callables with two
synthetic Vietnamese inputs and `gemini-3.5-flash-lite`. It produced two task
suggestions, created only after confirmation; the undecided meeting sample
produced zero decisions/action items. No personal input or Cloud deployment.
This verifies the backend/provider path, not every phone UI flow.

The phone was no longer showing UniFlow when the optional foreground check ran,
so no additional UI inspection or automation was performed. No P1 screenshot,
completed phone acceptance suite, CSV picker test or file/calendar integration
completion is claimed. The previously documented integration limits remain.

## Workspace visual refresh — 2026-12-18

Source `17bb74a` includes visual milestone `bce5f68` on local `tv3-p1`.
The reference informed the sage/cream background, translucent rounded cards,
ink typography and dark navigation dock. Progress, workload and meeting markers
use actual project data; no invented chart history or member rankings.
Overview has direct shortcuts to the four P1 tools. Each section opens at the
top, and saved input drafts survive switching tools within the same account/project.
The shared navigation appearance is intentional and needs Khoa review; Academic,
Learning, Performance and Career feature packages are unchanged by this refresh
(baseline `40b0856`, integrated develop `e3d851e`). Current local remote-tracking
develop is newer (`6460d7a`); those newer commits have not been merged in this refresh.

Final Emulator build: assembleDebug, assembleDebugAndroidTest,
testDebugUnitTest and lintDebug passed; **79 JVM tests**, zero failures/errors/skips.
`ProjectStyleEvidenceTest` passed with real Auth/Firestore/Functions Emulator
SDK commands and synthetic example.test fixtures: four tasks, 25% completed,
confirmed meeting, capacity and resource link. It checks tool navigation, month
controls and draft retention, and records English/light, English/dark and
Vietnamese/dark. The existing Auth/Settings/Project regression classes passed
**16 tests**, for **17 UI tests** total without skips. No live AI call was needed
for this visual change; the earlier provider verification remains separate.

Ten original screenshots are in
[the evidence report](../reports/pr-evidence/index.html#tv3-p1-style): nine from
the automated flow, plus a manual 150% system-font inspection of the project
list. The large-text check covers that screen and navigation only, not every
P1 form. All screenshots came from isolated Android 15/API 35 AVD at 540×1080
with KVM; none were generated or edited. Physical-phone theme/locale automation
was not run. The refreshed APK is installed on Realme RMX5062 (package update
18/12/2026 09:49:45); USB forwarding remains configured for local services.
Use Settings → Light for the closest match to the supplied reference.

Upload remains pending the shared TV2/A05 lifecycle and provider decision.
See [upload options and proposed flow](PROJECT_UPLOAD_OPTIONS.md). No bucket,
billing, credentials, Cloud deployment or storage-provider switch was performed.
This is not acceptance of every P1 integration or the full phone test matrix.

## Light reference refinement — 2026-12-18

Source `65b14f1` replaces the very pale wash with a visible sage/olive/peach
gradient, translucent white cards and white borders. Light Project integrates
Settings/search into its title area, extends the gradient behind the status
bar and joins the rounded content panel to the charcoal dock/navigation area.
The progress fill uses a coral/amber/lime gradient for the actual completed
task fraction. Dark Project keeps its existing palette and shared header;
other feature packages are unchanged by this revision. Shared MainActivity and
RootNavGraph inset/header changes still require Khoa review.

Final assembleDebug, assembleDebugAndroidTest, testDebugUnitTest and lintDebug
passed: 79 JVM tests, zero failures/errors/skips. The extended style flow passed
(1 test), including working search/no-match/clear, retained P1 draft, month
controls, light/dark/locale changes and opening Settings from another root tab.
Existing Auth/AccountSettings/ProjectForms/SettingsFlow regression passed all
16 tests; total 17 UI tests without skips. A preliminary run hit a local callable
timeout during concurrent build/startup; the final runs passed after local
workers were ready. No production backend or live AI call was used.

[Original runtime screenshots](../reports/pr-evidence/index.html#tv3-p1-gradient)
were captured on the isolated API 35 AVD, 540×1080. Screenshots are not edited.
The final APK was installed and opened on Realme RMX5062 with `Status: ok`;
its installed SHA-256 matches the tested APK:
`b9139bb40228d407f485b79aa7a62bede718979c93d581f92235a2bac01ce449`.
No theme/locale automation ran on the physical phone. Select Light in Settings
to see this reference treatment. Local services were restored after interruption
using an export of the surviving demo Firestore and the prior Auth snapshot;
no emulator database was cleared. Keep USB connected for local testing.

## Develop-synced phone launch — 2026-12-19

Source `2c4be0441f4bd180efac3042891570285917bc16` on
`feature/tv3-p1-workspace-appearance`, including the develop merge `5c3abc7`.
Built with Emulator mode and host `127.0.0.1`; assembleDebug,
testDebugUnitTest and lintDebug passed. JVM results: **190 tests**, zero
failures/errors/skips. No instrumentation or theme automation ran on the phone.

Installed and opened on Realme RMX5062 via ADB (`Status: ok`); the app process
remained running. Installed APK SHA-256 matched the newly built artifact:
`d70efc7ec348b5748135d364a9d7ef74908390be8cecc5e236a9e11b33f5d4ec`.
Local Auth/Firestore/Functions/Storage services run with the persisted demo
snapshot and USB forwarding on ports 9099/8080/5001/9199. Storage is available
for the merged avatar/file paths; an actual avatar upload was not verified.
Keep USB and the local services running. No Cloud deployment or credentials
change was performed during this launch.

### Local team scenarios

Start `bash scripts/project-dev.sh services`, then run
`bash scripts/project-dev.sh mock-phone` from another terminal. This seeds the
fixture and installs UniFlow Local alongside the Cloud app on the USB phone.
Tap any role under the test accounts heading to sign in directly. Keep USB
connected and the local services running while testing. To create a fresh
`[P1 demo] Sprint nhóm` project with the same accounts, run
`node firebase/tests/seed-project-team.mjs`. The room has two managers, two
members, and a fifth account that stays outside the room and has its own project.
The sprint includes tasks due this week in several states, a task due next
week, a confirmed upcoming meeting, an open poll, resource links and a
handover checklist.

| Account | Scenario |
|---|---|
| `p1-owner@example.test` | Project settings, invitations, assignment, deletion and permission changes |
| `p1-leader@example.test` | Review a pending submission, manage poll and resources |
| `p1-member@example.test` | Pending review, blocked overdue task, over-capacity, commenting and voting |
| `p1-teammate@example.test` | Approved submission and unknown availability |
| `p1-outsider@example.test` | Project access denied |

### Cloud team scenarios

The same five roles are available in the private Firebase test project
`uniflow-test-c5cb2` with the FinalTermUniFlow Supabase Project backend. This
fixture uses Firebase Email/Password accounts and creates a separate
`[P1 demo] Sprint nhóm` project for each seed run. Mock accounts are reusable
across runs. The hosted seed also uploads two private text files, one linked
from a resource and one listed only under project files.

```sh
node firebase/tests/seed-project-team.mjs --cloud --service-account /private/admin.json
cd android
bash ./gradlew :app:assembleDebug -PfirebaseEnvironment=cloud -PprojectBackend=supabase -PenableCloudMockAccounts=true
```

The seed stores a random sandbox-only password in
`~/.config/uniflow/p1-cloud-mock-password`. The opt-in debug APK includes that
password to support the five shortcuts, so share it only with sandbox testers.
The standard Cloud build and release builds omit the shortcuts and credentials.
The Cloud test app can sign in over Wi-Fi or mobile data. Google Sign-In remains available.

The password for these local accounts is `12345678`. The fixture also populates a
milestone, checklist and resource link. To exercise assignment alerts, enable
them for a member, let the first background check record the current tasks, then
assign a new task from the Owner/Leader account. Due reminders cover the 24 hours
before a deadline and overdue work. Android schedules the checks opportunistically.
