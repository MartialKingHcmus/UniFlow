# Shared Firebase foundation

> **Lưu ý về kế hoạch cloud hiện hành:** Hướng dẫn bên dưới phục vụ phát triển cục bộ bằng Firebase Emulator trên mã hiện tại (`origin/develop` `6460d7a`). Kế hoạch triển khai cloud **không nâng Firebase Blaze** mà giữ Auth + Firestore Spark và chuyển các backend/AI/storage sang **Supabase Storage Free + Edge Functions + Cron**. Xem [kiến trúc hiện hành](../UNIFLOW_PLAN_CURRENT.html#architecture) và [kế hoạch chuyển đổi Callable → Edge](../UNIFLOW_ENGINEERING_V2.html#callable-migration).

Võ Minh Khoa owns the Firebase project, configuration, access and release approvals. The [team handoff](FIREBASE_TEAM_HANDOFF.md) is the local onboarding checklist. Review responsibilities are in [team ownership](TEAM_OWNERSHIP.md).

## Environments

| Environment | Intended use | Current configuration and approval |
|---|---|---|
| **Local** | Individual development, seed data and Rules/SDK tests | Firebase Emulator, project `demo-uniflow`. Debug creates a named Firebase app and routes Auth, Firestore, Functions and Storage to `10.0.2.2` on ports 9099, 8080, 5001 and 9199 on an AVD. The debug manifest removes default Firebase auto-init and limits local cleartext. Generate the ignored debug-only fixture for clean builds |
| **Integration** | Shared Firebase Cloud dev for authorized cross-feature verification | Khoa confirms project, UID access, region, providers, billing and deployed Rules/Functions before use. A01 found a local config for `uniflow-dev-9100d`. That metadata alone does not verify Cloud settings |
| **Release** | Approved demo or distribution | Use the Cloud config and data environment approved for the release candidate. Confirm access and acceptance evidence before distributing an APK |

The build has debug and release. **Default debug remains Emulator-only** and
release uses its approved ignored root `android/app/google-services.json`.
`FirebaseServices` selects the environment before initializing SDKs; debug removes
the default auto-init provider. Confirm project ID and Android package
`vn.hcmus.uniflow` with the owner for any shared Cloud environment.

### TV3 private Cloud-test option — shared review pending

This feature also contains an explicitly selected `-PfirebaseEnvironment=cloud`
debug option, previously requested and tested by Nam against his separate sandbox.
It selects the root JSON even when a demo fixture exists in `src/debug`. This is a
feature-branch extension, not approval of a shared Integration/Release environment
or a change to the governance policy. Khoa and affected consumers must review the
shared build/Auth/config changes before integration. See [Cloud testing](CLOUD_TESTING.md)
for the command and verification limits. Local tests continue to use demo accounts
and Emulator mode. No deployment or billing action is performed by this option.

## Local setup

1. Configure Android Studio, Android SDK Platform 37 (`compileSdk 37`, `targetSdk 36`, `minSdk 24` per `D-111` in [Environment Policy](ENVIRONMENT_POLICY.md)), platform tools and a standard **Android 16 (API 36)** or **Android 15 (API 35)** AVD. Use JDK 25 for Android to match CI and JDK 21 (or newer supported) for Firebase Emulator. Select Node 22 for Functions as declared in `functions/package.json`. Check `java -version`, `node --version`, `firebase --version` and the SDK path before running tasks.
2. From the repo root, generate the ignored fixture from public demo values.

   ```powershell
   node firebase/tests/write-demo-google-services.mjs
   ```

   The Google Services Gradle plugin uses `android/app/src/debug/google-services.json` for a clean debug build. Obtain the approved Cloud JSON from Khoa only for authorized Cloud-connected builds. Keep both files ignored.
3. Start the local suite in one terminal.

   ```powershell
   firebase emulators:start --config firebase/firebase.json --only auth,firestore,functions --project demo-uniflow
   ```

   Seed sample accounts from another terminal.

   ```powershell
   node firebase/tests/emulator-smoke.mjs --seed
   ```

   Use `firebase.cmd` if PowerShell blocks `firebase.ps1`. The seed script supplies temporary Auth accounts and owner-scoped TV4-shaped course and semester records. Emulator data is ephemeral unless exported. A physical phone needs explicit host/USB forwarding and separate verification. The default host targets an AVD; `-PfirebaseEmulatorHost=127.0.0.1` plus USB forwarding is available for a physical phone. [TV3 MVP guide](TV3_MVP.md) documents the `services` and `phone` commands, including local data persistence.
4. From `android/`, run `./gradlew.bat assembleDebug testDebugUnitTest` on Windows. Use the debug run configuration in Android Studio and sign in with a seeded local account. Sign out and repeat with the second account to check session isolation. The APK is at `android/app/build/outputs/apk/debug/app-debug.apk`. Course/Semester adapters are read-only. Timetable integration is on the TV1 branch.

## Rules and device verification

From the repository root, run smoke tests with dedicated Emulator data. Stop any local suite occupying the same ports before starting a fresh suite.

```powershell
firebase emulators:exec --config firebase/firebase.json --only auth,firestore,storage --project demo-uniflow "node firebase/tests/emulator-smoke.mjs && node firebase/tests/storage-smoke.mjs"
```

The scripts cover owner operations, named cross-UID and unauthenticated denials, invalid event intervals, notification write denial, unknown paths and denied project uploads. The TV3 Project authorization suite adds member/revoked/outsider and callable checks; see [TV3 MVP guide](TV3_MVP.md). Storage member access, size/type edge cases and full cross-feature Android integrations need separate evidence. On a test-ready branch and authorized device, use `./gradlew.bat connectedDebugAndroidTest` from `android/` or run the selected instrumentation test via ADB. The A01 develop package smoke crashed. See the [A03 follow-up](../architecture/DECISIONS.md#pending-confirmations-and-blockers). A branch with the TV1 Timetable tests needs the seeded Auth/Firestore Emulator for its repository integration checks.

## Android Storage SDK

`FirebaseServices.personalDocumentStorageReference(documentId, fileName)` returns a reference under `users/{uid}/documents/{documentId}/{fileName}`. The service uses the current Firebase Auth UID and accepts only a single segment for each ID and file name. Auth, Firestore and Storage use the same Firebase app. Storage initializes on first use. Debug selects the `demo-uniflow.appspot.com` bucket and routes Storage to the Emulator before the first operation. Release uses the bucket in the approved Cloud config.

Use the scoped reference for personal documents. Storage Rules enforce UID ownership, the size bound and project write denial. Project file wiring and session lifecycle have separate acceptance.

Start the Auth, Firestore and Storage Emulators for `demo-uniflow`, then run the SDK test on a dedicated AVD. The test creates and cleans up its own demo account.

```powershell
# From the repository root
firebase emulators:start --config firebase/firebase.json --only auth,firestore,storage --project demo-uniflow

# From android/ in a second terminal
.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=vn.hcmus.uniflow.core.firebase.FirebaseStorageFoundationInstrumentedTest"
```

The Android test uploads and downloads bytes through the SDK, checks the uploaded content at the local Storage endpoint, deletes and verifies the object is gone, and expects a permission error for an upload under another UID. Record its result separately from the HTTP Rules smoke and Gradle build.

## Shared security and deployment policy

- Keep Rules and indexes versioned under `firebase/`. Default to deny and grant only explicit access. A Rules change must include relevant allowed and denied tests on the Emulator. Review field validation, role changes, cross-UID paths, old records and affected consumers.
- Review privileged Functions for authentication and resource-level authorization. Validate requests, scope writes by authorized IDs, and handle retry/idempotency. Keep AI credentials exclusively server-side using approved secret management.
- Keep service-account keys, tokens, secrets and environment-specific Firebase configs out of Git and logs. Use the approved Firebase config for each environment and explicit `--project` selection for authorized Cloud CLI operations. Wire fakes and fixtures only in development/test or an approved isolated demo.
- Deploy Rules, Functions or indexes only through a deployment that Khoa explicitly authorizes and controls. Record the project, commit, reviewers, Emulator evidence and rollback approach. Confirm access and costs before changing billing or creating a Firebase project.

This branch includes Auth, Firestore, personal Storage and Functions SDKs, P0 Project callables and Credential Manager Google Sign-In. FCM and profile implementation remain separate work. Course/Semester adapters are read-only; verified Course producer integration remains separate from TV2's mock course screen. See [open decisions](../architecture/DECISIONS.md) for Cloud and runtime blockers.
