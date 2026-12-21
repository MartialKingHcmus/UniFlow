# TV3 P1 — Supabase Free deployment candidate

Branch: `tv3-p1-supabase`. This is an opt-in Project backend. Firebase Auth
(including Google) and Firestore remain the team identity/database. Project
commands and private file storage can run on Supabase without Firebase Functions
or Firebase Storage billing. Personal documents/avatar and other owners' features
still use their existing providers; this does not migrate the whole app.

The preparation milestone used a placeholder Android URL. The user has since
created **FinalTermUniFlow** (`qgliufjgjwnldktxftst`) and its real URL is saved in
ignored `android/supabase.properties`. The private `project-files` bucket and
**version 2** of `project-api` are deployed. Five endpoint authentication, method
and route checks and **50 authenticated hosted checks** pass, including callable
Int64 payloads emitted by Android. The private Firebase
test project `uniflow-test-c5cb2` has a Standard/Native `(default)` Firestore database
in `asia-southeast1`, the repository's Rules/indexes, and billing remains disabled.
The real-URL Cloud/Supabase APK is installed and opened on Realme RMX5062; Google
sign-in and file-picker acceptance on the phone still need user confirmation.

## Create the free project

1. Create a **Free** project at <https://supabase.com/dashboard>. Choose a nearby
   region. Copy its Project URL (`https://<ref>.supabase.co`).
2. Run `supabase/migrations/202612190001_private_project_files.sql` in its SQL
   editor. It creates the private `project-files` bucket, size/type limits, and
   no public client policies. Use a fresh bucket; existing broad Storage policies
   must not grant access to it.
3. Keep using the same Firebase project and `android/app/google-services.json`.
   Enable Google login and register the debug signing SHA-1 as before. Firestore
   must be enabled and the repository's membership/read Rules must be present.
   Firestore Rules/index deployment is separate; do not deploy Firebase Functions
   or enable Blaze for this path.
4. In Firebase project settings → Service accounts, generate/download a private
   service-account JSON for that Firebase project. Keep it outside tracked source.
   The Edge function needs server credentials to run the existing Firestore
   transactions. Never put this JSON, a service-role key or Gemini key in Android.
   `android/app/google-services.json` is Android client configuration, not this
   server credential. See the [Admin SDK setup](https://firebase.google.com/docs/admin/setup#initialize_the_sdk_in_non-google_environments).

## Prepare and deploy

Run from the repository root. Node 22 and Deno 2 are used for preparation/tests.
The commands below use Supabase CLI **3.7.0** with an explicit remote project;
replace `YOUR_PROJECT_REF` with `qgliufjgjwnldktxftst` for FinalTermUniFlow.

```sh
node scripts/prepare-supabase.mjs
node scripts/supabase-env.mjs --service-account /absolute/path/to/service-account.json \
  --output "$HOME/.config/uniflow/secrets/supabase-qgliufjgjwnldktxftst.env"
npx --yes supabase@3.7.0 login
npx --yes supabase@3.7.0 secrets set \
  --env-file "$HOME/.config/uniflow/secrets/supabase-qgliufjgjwnldktxftst.env" --remote=YOUR_PROJECT_REF
npx --yes supabase@3.7.0 functions deploy project-api --remote=YOUR_PROJECT_REF --no-verify-jwt --use-api
```

The user completes CLI login in their own terminal. `--use-api` bundles the Edge
function on Supabase without starting local Docker containers. After login, the
bucket migration can also be applied from this checkout instead of the SQL editor:

```sh
npx --yes supabase@3.7.0 db query --remote=YOUR_PROJECT_REF \
  --file supabase/migrations/202612190001_private_project_files.sql
```

Check the printed target and SQL before confirming the hosted change. These
commands follow the [CLI reference](https://supabase.com/docs/reference/cli/introduction).

The preparation script copies the same source handlers/validators used by the
Firebase tests, adding Deno import specifiers. `_shared/` is generated/ignored:
regenerate after editing `functions/src`. Existing Firebase callable exports
remain compatible with the team.

The secrets helper verifies the service account belongs to the Firebase project
in the Android JSON. It writes the credential and existing root `.env` Gemini
settings with mode 0600, without printing them. The default output is ignored
`supabase/.env.local`; `--output` selects a private location outside the checkout.
It verifies filesystem permissions before writing any secrets and replaces the
output atomically. Mounted drives may ignore chmod: this checkout's F: drive
does, so its active secrets live under `$HOME/.config/uniflow/secrets/` instead.
`FIREBASE_SERVICE_ACCOUNT_BASE64` is still a secret. The hosted runtime supplies
`SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` automatically. AI remains optional;
without its key, the manual editor works and AI reports unavailable.

`verify_jwt=false` is intentional: Supabase's gateway cannot treat Firebase tokens
as its own JWTs. **Every allowed handler verifies the Firebase ID token, including
revocation**, before invoking domain code. No authenticated business operation
is exposed by disabling the gateway check. Unknown routes/methods are rejected.
The Android Functions SDK uses the existing callable JSON/error protocol and
attaches the Firebase token. No separate Supabase login/anonymous key is needed
for this server-mediated design.

### Firebase private test project

The user explicitly authorized this setup on **`uniflow-test-c5cb2` only**. It is
separate from the team's Firebase project. The Owner CLI identity is used for
bootstrap; the Edge runtime uses the Firebase service-account secret.

If reproducing on an approved empty test project, enable `firestore.googleapis.com`
in the Google Cloud API library first. List databases before creating `(default)`;
its location cannot be changed after creation. For the approved Singapore setup:

```sh
npx --yes firebase-tools@16.0.1 login
npx --yes firebase-tools@16.0.1 firestore:databases:list --project uniflow-test-c5cb2
# Only if (default) does not exist:
npx --yes firebase-tools@16.0.1 firestore:databases:create '(default)' \
  --location asia-southeast1 --edition standard --project uniflow-test-c5cb2
npx --yes firebase-tools@16.0.1 deploy --only firestore:rules,firestore:indexes \
  --config firebase/firebase.json --project uniflow-test-c5cb2
```

This bootstrap created the database with `freeTier=true`, PITR disabled, and
realtime updates enabled. The Rules compiler and Rules/index release passed.
Cloud Billing was read before and after setup: `billingEnabled=false` both times.

## Android and physical phone

Copy `android/supabase.properties.example` to ignored
`android/supabase.properties` and replace the Project URL. These are public
settings only. Supabase mode requires Firebase **cloud**, not a local demo user.

```sh
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug \
  -PfirebaseEnvironment=cloud -PprojectBackend=supabase
adb -s 3B1F6EE9CEQTEDU1 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s 3B1F6EE9CEQTEDU1 shell am start -n vn.hcmus.uniflow/.MainActivity
```

No Android virtual device is involved. Sign in with Google, create a project,
then use Project → Delivery → Project files. Owner/Leader uploads/deletes; members
download. Test with a second account and remove membership to check access
revocation. Test cancel/retry, wrong type, empty/oversized file and offline retry.
`-PprojectBackend=firebase` explicitly selects the previous backend; add
`-PfirebaseEnvironment=emulator -PfirebaseEmulatorHost=127.0.0.1` for USB-local
testing. Release/CI builds must explicitly select their intended backend.

## File lifecycle and permissions

- Metadata stays at `projects/{pid}/documents/{id}` with `storageProvider=supabase`,
  SHA-256, immutable path, MIME, size, uploader and lifecycle status. Files are
  nonempty and strictly below 20 MiB. No binary/token/public URL in Firestore.
- Edge verifies live project/canonical membership; Owner/Leader uploads/deletes,
  all active members download. Firebase ID tokens and Storage server credentials
  never appear in URLs. No permanent/signed download URL is returned.
- Upload checks declared MIME/extension and actual size/hash, creates an immutable
  object, then marks READY only after another permission check. It does not scan
  for malware or prove that file contents match the declared MIME.
- Retry retains the document ID/checksum. A lost success response is recovered
  by verifying the existing object. An upload lease blocks deletion/overlapping
  upload while an upload is active (expires after three minutes).
- Deletion is idempotent and blocked for files referenced by resources or
  submission history. Firebase-local files are not silently treated as Supabase
  files. Existing data requires an explicit inventory/migration.
- Cancelled/permission-revoked uploads can leave private pending objects. Scheduled
  cleanup is not enabled until retention policy is agreed. Review stale objects
  before demo quotas fill; do not delete submission history.

Free quotas and inactivity pauses apply. Current official pricing lists 1 GB
Storage, 50 MB platform file limit and 500,000 Edge invocations; the app uses a
stricter 20 MiB limit. Gemini's own quota/billing is separate from Supabase.
Sources: <https://supabase.com/pricing>,
<https://supabase.com/docs/guides/functions/limits>,
<https://supabase.com/docs/guides/functions/auth>.

## Verification and limits

```sh
node scripts/prepare-supabase.mjs
deno check --config supabase/functions/project-api/deno.json supabase/functions/project-api/index.ts
# With the existing LOCAL Firebase Auth/Firestore services running:
UNIFLOW_LOCAL_TEST=true GCLOUD_PROJECT=demo-uniflow \
FIRESTORE_EMULATOR_HOST=127.0.0.1:8080 FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099 \
deno test --allow-env --allow-net --allow-read --allow-sys \
  --config supabase/functions/project-api/deno.json supabase/tests/project-api.test.ts
node --test supabase/tests/env-helper.test.mjs
```

The local Deno tests use Firebase identity/transactions over REST and an **HTTP
Storage fixture**, not hosted Supabase. They cover private file bytes/hash,
canonical roles/removal/deleted projects, invalid tokens/input, immutable retry,
upload leases, reference-protected deletion and existing P0/P1 commands. Hosted
Supabase, Google login against this backend, and physical-phone upload acceptance
are tracked separately below. No complete P1 acceptance is claimed.

Verified locally on 2026-12-19: Supabase-mode Android debug build, lint and
**195 JVM tests** passed; Edge TypeScript check and **2 Deno tests** passed
(32 gateway operations plus additional byte/permission/input assertions);
secret-preparation fixture passed. Existing Functions build/unit files, **54
Firebase-local file checks** and **92 P1 assertions** also passed. No live AI
request, hosted deployment or new phone installation was performed for this
Supabase preparation milestone.

After receiving the real FinalTermUniFlow URL on 2026-12-19, Android Cloud mode
with the Supabase backend passed assembleDebug, lintDebug and **195 JVM tests**
(zero failures/errors/skips). Shared modules were regenerated; Edge TypeScript
check and the secret-preparation fixture passed again. Supabase CLI login and
matching server credentials were subsequently verified. The bucket migration was
applied and read back: `public=false`, limit 20,971,519 bytes and zero Storage
object policies. Secrets were uploaded from a private home directory;
`project-api` is ACTIVE at version 1 with `verify_jwt=false`. Five hosted endpoint
checks pass (missing/invalid Firebase token, anonymous download, wrong method,
unknown route). One initial download probe encountered a transport error; its
individual retry passed.

The approved private Firebase bootstrap above resolved the initial Firestore
`SERVICE_DISABLED` preflight. The subsequent complete hosted run passed **49
checks** against real Firebase Auth, Firestore and Supabase Storage. It covers
project/invite/role commands; Owner/Member client reads and denied direct writes;
Owner/Leader uploads, Member download and byte/checksum equality; private object
access and no public download capability; READY retry discovery and recovery of
an immutable object whose metadata is still PENDING; resource-protected deletion;
idempotent deletion; live membership removal, revoked Firebase sessions and
deleted-project rejection.

The hosted fixture cleanup passed for its files, project, invitations, operation
receipts and four synthetic accounts. A post-cleanup SQL query confirmed zero
objects in `project-files`, `public=false` and zero Storage object policies. No
live Gemini request was sent. The full run corrected an initial test assumption:
Android skips byte upload when `prepare` returns READY; uploading bytes again
requires PENDING metadata. The deployed Edge code remained at version 1.

The secrets helper now has **4 passing fixture tests**, including refusal of an
Android client JSON, private external output, preservation of existing settings,
and refusal before writing credentials when a filesystem ignores private modes.
Actual permission refusal on F: and successful mode-0600 output in home were also
checked. No secrets remain in `supabase/.env.local` on F:.

To repeat the opt-in hosted acceptance:

```sh
node supabase/tests/hosted-project-api.mjs --run-hosted \
  --service-account /absolute/path/to/service-account.json \
  --project-url https://qgliufjgjwnldktxftst.supabase.co
```

This runner creates isolated synthetic Firebase accounts and a project, then
checks Owner/Leader/Member, private stored bytes/checksum, retry, resource-protected
deletion, membership removal and revoked Firebase sessions. It cleans its fixture
files/project/accounts in `finally`; no AI endpoint is called. Google sign-in and
phone picker/cancel/recreation acceptance remain separate checks.

### Android callable interoperability fix — 2026-12-19

The user reported creation failing after selecting a deadline and a valid 5-MiB
PDF named `2026.findings-acl.1147.pdf` being rejected. Course linkage is optional
in the existing domain contract. Firebase Android Functions SDK 22.1.1 encodes
Kotlin `Long` as callable `google.protobuf.Int64Value` objects; the initial Edge
handler parsed plain JSON without decoding those values. Consequently deadline
and byte-count validation received objects instead of numbers. The original 49
hosted checks sent plain JSON numbers and did not establish Android SDK
interoperability. See the [callable serialization specification](https://firebase.google.com/docs/functions/callable-reference#serialization).

`callable.ts` now decodes signed/unsigned callable integers recursively before
domain validation, preserving nulls and unknown types. Malformed or imprecise
numbers and excessive nesting are rejected. Auth, membership/roles, versioning,
file limits and the original Firebase callable implementations retain their
existing validation. A typed-deadline hosted fixture reproduced the failure on
version 1; the updated version 2 passes **50 hosted checks** with Android-shaped
deadline/file-size values. The full run and fixture cleanup passed. An earlier
run encountered a transport timeout; only idempotent project commands with the
same requestId now allow one transport retry in the test runner.

Verification: **6 callable decoder Deno tests**, Edge type check, Android
Cloud/Supabase app and instrumentation APK builds, lint and **198 JVM tests**
passed. Three JVM cases cover the reported filename/5-MiB size and separate
name/type/empty/size errors.

The opt-in `ProjectSupabaseSdkTest` exercises named Firebase Auth, project creation
with/without a deadline and no course, actual Android URI capture, a synthetic
5-MiB PDF with the reported filename, private download/byte equality and deletion.
It does not sign out the default Google account or drive activities/theme/locale.
`hosted-sdk-fixture.mjs` prepares an isolated account and private token file and
cleans its cloud data. Pass only the file path to tools; do not paste tokens into
instrumentation arguments or commit them.

The first physical SDK attempt ended in `DEADLINE_EXCEEDED`. The next reached
Supabase HTTPS and synthetic Firebase sign-in, then the ADB connection was lost
before a result. Firestore confirms creation of the first course-less/deadline-less
fixture project; full SDK upload/download acceptance is **not claimed**. The test
now has bounded phase timeouts and a private completion marker for interrupted
ADB sessions. Reconnect RMX5062 before completing this acceptance.

### Compact Project workspace — 2026-12-19

Project uses three visible destinations (Overview, Tasks, Delivery) and a More
menu for members, milestones, planning, meetings and insights. The workspace
title/back action share one header. Cards, metrics, progress and tool shortcuts
use less vertical space while keeping touch targets and user theme/density/font
preferences. Ordinary save notices dismiss automatically; read/command errors
are visible on the workspace.

Project creation requires only the name. Deadline is optional; description and
course controls expand on demand. An empty course list explains that standalone
projects are supported. Field counters/hints show when useful instead of adding
a permanent row to every input.

Delivery separates Files, Links and Checklist, preserving their drafts across
section switches. Links/checklist creation forms open only on Add/Edit. The file
list shows filename, readable size/status, a download action and a management
menu; upload progress shows byte counts and cancel. File input errors distinguish
empty, oversized, unsupported, unreadable, bad-name and permission cases. The
personal Learning file implementation is untouched.

The main compact APK was installed successfully before the SDK attempt. Final
notice/error and large-font navigation refinements were built/linted after the
USB disconnect; installing that final APK and visual phone acceptance are pending
reconnection. No AVD, phone theme/locale automation or live Gemini request was run.

### Physical phone installation — 2026-12-19

Android app source is unchanged from `da6a838`; public local configuration selects
Firebase Cloud and `https://qgliufjgjwnldktxftst.supabase.co`. The final assembleDebug
passed. Generated BuildConfig and APK contents were checked for the real URL and
Cloud/Supabase selection; a scan for the configured service-account and Gemini
secret values found no matches in the APK. APK SHA-256:
`72875a7248106fb6689ad127b4611ecf986d3e46434f3582f176a1737dcca4a4`.

`adb -s 3B1F6EE9CEQTEDU1 install -r` returned Success on RMX5062; package update time
is `2026-12-19 21:04:08` (phone time), version 1.0 / code 1. One MainActivity start
returned Status ok and the app process was present. No theme/locale automation,
virtual device, instrumentation suite or live AI request was run for this install.
User confirmation of Google login, project creation and phone upload/download is
pending. Cancel/retry, pickers, recreation and multiple real accounts still need
device acceptance; the remaining P1 integrations are listed in `TV3_P1.md`.

### Project appearance and device avatar

Project create/update accepts optional `icon` and `iconColor` IDs. The gateway
validates the preset values and stores them on the project and member discovery
summaries. Older clients that omit the fields preserve an existing appearance.
The hosted test gateway passed create, update, legacy edit and Firestore readback
with a synthetic account. Firebase Functions and Storage deployment are separate.

The private test Firebase Storage bucket returned HTTP 404. In the Supabase build,
new profile photos are resized and saved in app-private device storage by Firebase
account. The header and Settings use this local photo, with the existing account
photo as the default. This avatar preference does not sync between devices.
