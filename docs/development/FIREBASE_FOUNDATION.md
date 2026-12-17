# Shared Firebase foundation

Võ Minh Khoa owns the Firebase project, configuration, access and release approvals. The [team handoff](FIREBASE_TEAM_HANDOFF.md) is the local onboarding checklist. Review responsibilities are in [team ownership](TEAM_OWNERSHIP.md).

## Environments

| Environment | Intended use | Current configuration and approval |
|---|---|---|
| **Local** | Individual development, seed data and Rules/SDK tests | Firebase Emulator, project `demo-uniflow`. Debug creates a named Firebase app and routes Auth, Firestore and Storage to `10.0.2.2` on ports 9099, 8080 and 9199 on an AVD. The debug manifest removes default Firebase auto-init and limits local cleartext. Generate the ignored debug-only fixture for clean builds |
| **Integration** | Shared Firebase Cloud dev for authorized cross-feature verification | Khoa confirms project, UID access, region, providers, billing and deployed Rules/Functions before use. A01 found a local config for `uniflow-dev-9100d`. That metadata alone does not verify Cloud settings |
| **Release** | Approved demo or distribution | Use the Cloud config and data environment approved for the release candidate. Confirm access and acceptance evidence before distributing an APK |

These roles do not create a new variant or project. The current Android build has debug and release. Debug targets only the Emulator. A Cloud-connected build currently obtains its Firebase config through the release path and uses the approved ignored `android/app/google-services.json`. Confirm the project ID and package `vn.hcmus.uniflow` with Khoa. Real credentials and data stay outside local Emulator tests.

## Local setup

1. Configure Android Studio, Android SDK Platform 37, platform tools and an AVD. Use JDK 25 for Android to match CI and a supported JDK for Firebase Emulator. A01 verified Rules smoke with JDK 21. Select Node 22 for Functions as declared in `functions/package.json`. Check `java -version`, `node --version`, `firebase --version` and the SDK path before running tasks.
2. From the repo root, generate the ignored fixture from public demo values.

   ```powershell
   node firebase/tests/write-demo-google-services.mjs
   ```

   The Google Services Gradle plugin uses `android/app/src/debug/google-services.json` for a clean debug build. Obtain the approved Cloud JSON from Khoa only for authorized Cloud-connected builds. Keep both files ignored.
3. Start the local suite in one terminal.

   ```powershell
   firebase emulators:start --config firebase/firebase.json --only auth,firestore --project demo-uniflow
   ```

   Seed sample accounts from another terminal.

   ```powershell
   node firebase/tests/emulator-smoke.mjs --seed
   ```

   Use `firebase.cmd` if PowerShell blocks `firebase.ps1`. The seed script supplies temporary Auth accounts and owner-scoped TV4-shaped course and semester records. Emulator data is ephemeral unless exported. A physical phone needs explicit host/USB forwarding and separate verification. The current `develop` debug configuration targets an AVD.
4. From `android/`, run `./gradlew.bat assembleDebug testDebugUnitTest` on Windows. Use the debug run configuration in Android Studio and sign in with a seeded local account. Sign out and repeat with the second account to check session isolation. The APK is at `android/app/build/outputs/apk/debug/app-debug.apk`. Course/Semester adapters are read-only. Timetable integration is on the TV1 branch.

## Rules and device verification

From the repository root, run smoke tests with dedicated Emulator data. Stop any local suite occupying the same ports before starting a fresh suite.

```powershell
firebase emulators:exec --config firebase/firebase.json --only auth,firestore,storage --project demo-uniflow "node firebase/tests/emulator-smoke.mjs && node firebase/tests/storage-smoke.mjs"
```

The scripts cover owner operations, named cross-UID and unauthenticated denials, invalid event intervals, notification write denial, unknown paths and denied project uploads. Member read/revocation, size/type edge cases and full Android integrations need separate evidence. On a test-ready branch and authorized device, use `./gradlew.bat connectedDebugAndroidTest` from `android/` or run the selected instrumentation test via ADB. The A01 develop package smoke crashed. See the [A03 follow-up](../architecture/DECISIONS.md#pending-confirmations-and-blockers). A branch with the TV1 Timetable tests needs the seeded Auth/Firestore Emulator for its repository integration checks.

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

The Android Foundation includes Auth, Firestore and personal Storage wiring. Functions/FCM SDK integration and a profile repository remain separate work. See [open decisions](../architecture/DECISIONS.md) for Cloud and runtime blockers.
