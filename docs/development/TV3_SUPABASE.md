# TV3 P1 — Supabase Free deployment candidate

Branch: `tv3-p1-supabase`. This is an opt-in Project backend. Firebase Auth
(including Google) and Firestore remain the team identity/database. Project
commands and private file storage can run on Supabase without Firebase Functions
or Firebase Storage billing. Personal documents/avatar and other owners' features
still use their existing providers; this does not migrate the whole app.

No hosted project has been configured or deployed. The Android URL used in build
verification is a placeholder, not a working service. Keep the current phone
installation until a real project is configured.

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

## Prepare and deploy

Run from the repository root. Node 22 and Deno 2 are used for preparation/tests;
the Supabase CLI can be run with `npx supabase`.

```sh
node scripts/prepare-supabase.mjs
node scripts/supabase-env.mjs --service-account /absolute/path/to/service-account.json
npx supabase login
npx supabase secrets set --env-file supabase/.env.local --project-ref YOUR_PROJECT_REF
npx supabase functions deploy project-api --project-ref YOUR_PROJECT_REF --no-verify-jwt
```

The preparation script copies the same source handlers/validators used by the
Firebase tests, adding Deno import specifiers. `_shared/` is generated/ignored:
regenerate after editing `functions/src`. Existing Firebase callable exports
remain compatible with the team.

The secrets helper verifies the service account belongs to the Firebase project
in the Android JSON. It writes the credential and existing root `.env` Gemini
settings to ignored `supabase/.env.local` with mode 0600, without printing them.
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

## Android and physical phone

Copy `android/supabase.properties.example` to ignored
`android/supabase.properties` and replace the Project URL. These are public
settings only. Supabase mode requires Firebase **cloud**, not a local demo user.

```sh
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug \
  -PfirebaseEnvironment=cloud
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

Tests use real local Firebase identity/transactions over REST and an **HTTP
Storage fixture**, not hosted Supabase. They cover private file bytes/hash,
canonical roles/removal/deleted projects, invalid tokens/input, immutable retry,
upload leases, reference-protected deletion and existing P0/P1 commands. Hosted
Supabase, Google login against this backend, and physical-phone upload acceptance
remain pending until the user creates/configures the project. No hosted success
or complete P1 acceptance is claimed.

Verified locally on 2026-12-19: Supabase-mode Android debug build, lint and
**195 JVM tests** passed; Edge TypeScript check and **2 Deno tests** passed
(32 gateway operations plus additional byte/permission/input assertions);
secret-preparation fixture passed. Existing Functions build/unit files, **54
Firebase-local file checks** and **92 P1 assertions** also passed. No live AI
request, hosted deployment or new phone installation was performed for this
Supabase preparation milestone.
