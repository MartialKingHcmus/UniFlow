# Shared Firebase foundation

For a short setup checklist for TV2–TV5, see [Firebase team handoff](FIREBASE_TEAM_HANDOFF.md).

The repository default Firebase project is `demo-uniflow` in `.firebaserc`. Debug
uses local Auth/Firestore/Functions emulators by default. Emulator builds initialize
a separate named app and allow cleartext only to the emulator host. Release uses
the ignored `android/app/google-services.json` for Cloud. Debug can also use Cloud
with the explicit `-PfirebaseEnvironment=cloud` option; see
[Cloud test setup](CLOUD_TESTING.md). The debug initialization provider is disabled;
`FirebaseServices` selects and initializes the requested environment itself.

## Prerequisites and Android configuration

Install Android Studio with Android SDK Platform 37, platform tools and an Android Virtual Device, Node.js, Firebase CLI, and JDK 21 or newer. The Android project is in `android/`. Check `java -version`, `node --version` and `firebase --version` before starting. If `java -version` still reports Java 8 despite an installed newer JDK, point `JAVA_HOME` and the current terminal's `PATH` to that JDK before running Firebase CLI or Gradle. Set `ANDROID_HOME` to the installed Android SDK when Gradle cannot find it.

Each teammate obtains the Android config from the **approved team Firebase project** in Firebase Console → Project settings → Your apps → Android app `vn.hcmus.uniflow` → Download `google-services.json`. Save it as `android/app/google-services.json`; verify the JSON's `project_info.project_id` and Android package name against the approved project and `vn.hcmus.uniflow`. `git check-ignore -v android/app/google-services.json` must show the ignore rule. Never commit the JSON, service-account files or private keys. The JSON is needed by the Google Services Gradle plugin even when building debug, but default debug connects to the demo Emulator project. Cloud debug explicitly selects this root config even when a demo fixture exists in `src/debug`.

GitHub Android CI generates an ignored `android/app/src/debug/google-services.json` from public demo values by running `firebase/tests/write-demo-google-services.mjs`. This lets pull requests build debug without a Cloud config or GitHub secret. The generated file is not committed and cannot be used to initialize the approved Cloud project. Release builds still require the approved local config above.

## Start local services

In one terminal at the repository root:

```powershell
firebase emulators:start --config firebase/firebase.json --only auth,firestore --project demo-uniflow
```

If PowerShell blocks `firebase.ps1`, run `firebase.cmd` with the same arguments. Auth and Firestore use ports 9099 and 8080 from `firebase/firebase.json`. Android Emulator reaches the host through `10.0.2.2`; a physical phone cannot use that address. No cloud login or billing is needed for the demo project. Do not run `firebase init`, which could overwrite existing configuration.

In a second terminal, seed local Auth accounts plus TV4-shaped semester/course references:

```powershell
node firebase/tests/emulator-smoke.mjs --seed
```

The local-only accounts are `a@abc.cc` (owner), `b@abc.cc` (second user), and `c@abc.cc` (outsider), each with password `12345678`. The seed script prints their emulator UIDs and places one semester and one course under the owner's UID. These are not cloud accounts or production data. Emulator data is ephemeral unless explicitly exported.

To run the Firestore Rules checks in a fresh emulator process:

```powershell
firebase emulators:exec --config firebase/firebase.json --only auth,firestore --project demo-uniflow "node firebase/tests/emulator-smoke.mjs"
```

The script checks owner create/read/delete, cross-user denial, invalid event denial, notification write denial, unknown collection denial and semester isolation. A pass here proves only the local Firestore Rules tested, not cloud deployment or Android device behavior.

## Build, run and check Android debug

With the approved JSON present locally and the emulators running, open `android/` in Android Studio, select an Android Virtual Device and run the `app` debug configuration. Or build first from a terminal:

```powershell
cd android
.\gradlew.bat assembleDebug testDebugUnitTest
```

The debug APK is at `android/app/build/outputs/apk/debug/app-debug.apk`. Android Studio can install and launch it on the AVD. Sign in with seeded `a@abc.cc` and password `12345678`; the signed-in navigation confirms that Auth Emulator accepted the account. Sign out and sign in with `b@abc.cc` to check account switching. The standalone Foundation branch does not yet have a Timetable Firestore screen: use the Firestore Rules script above to verify owner CRUD and cross-UID denial. Shared read-only Course/Semester Firestore adapters live in `core/firebase/FirestoreAcademicReferences.kt`; feature screens consume them after their own integration. The debug app's `FirebaseServices` uses the same demo project ID and Emulator ports as the scripts.

On a branch that also contains the TV1 Firestore integration, with both emulators running and the seed loaded, run the Android SDK integration test on an Android Virtual Device:

```powershell
cd android
.\gradlew.bat connectedDebugAndroidTest
```

The TV1 test signs in to the local Auth Emulator and exercises Timetable repository CRUD. The standalone foundation branch does not yet contain that test. The test uses and cleans up only Emulator data. It does not prove behavior on a physical phone or Firebase Cloud.

To verify existing Storage Rules, start the same demo project with `--only auth,firestore,storage` and run:

```powershell
node firebase/tests/storage-smoke.mjs
```

The Storage check covers owner upload/read/delete, cross-UID and unauthenticated denial, unknown paths, and blocked project uploads. Project member reads and file size limits need separate tests before cloud deployment. The Android Storage SDK is not part of this foundation.

## Android debug and cloud

Default debug uses `demo-uniflow` regardless of the cloud ID in the root JSON.
Keep emulators running before launching that build. Email/password and demo
accounts work in that environment; real Google accounts are not offered there.

Use `-PfirebaseEnvironment=cloud` for a deliberate Cloud debug build, or run
`scripts/project-dev.sh cloud-phone` after selecting Node 22. Cloud uses the root
JSON; it never seeds the local demo accounts. Google Sign-In uses Credential Manager
and Firebase Auth when the JSON contains a web OAuth client. The Functions region
defaults to `us-central1` and is configurable with `-PfirebaseFunctionsRegion=...`.

Before using a shared Cloud project, confirm the project ID, Auth providers, Rules,
indexes and callable deployment with its owner. Any deployment must explicitly name
the target project; this app configuration does not deploy backend services or
change billing. See [Cloud test setup](CLOUD_TESTING.md) for the verification limits.

The current Android integration includes Auth, Firestore and Functions. Storage
Rules have local tests but the shared Android upload client, FCM and profile
mutation ownership remain separate integration work. Review project member access,
file limits and consumer contracts before deploying changes to the shared backend.
