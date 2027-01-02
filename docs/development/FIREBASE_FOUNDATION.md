# Shared Firebase foundation

For a short setup checklist for TV2–TV5, see [Firebase team handoff](FIREBASE_TEAM_HANDOFF.md).

The repository default Firebase project is `demo-uniflow` in `.firebaserc`. This is a demo ID, not the team's cloud project. Android **debug** uses a separately initialized Firebase app with this ID and routes Auth to `10.0.2.2:9099` and Firestore to `10.0.2.2:8080`. Its Firebase default initialization provider is disabled, and its debug-only network policy permits cleartext only to `10.0.2.2`. Android **release** uses the ignored `android/app/google-services.json` for the selected cloud project. A release APK can be built locally, but do not install, distribute or deploy it until the group reviews the project and permissions.

## Prerequisites and Android configuration

Install Android Studio with Android SDK Platform 37, platform tools and an Android Virtual Device, Node.js, Firebase CLI, and JDK 21 or newer. The Android project is in `android/`. Check `java -version`, `node --version` and `firebase --version` before starting. If `java -version` still reports Java 8 despite an installed newer JDK, point `JAVA_HOME` and the current terminal's `PATH` to that JDK before running Firebase CLI or Gradle. Set `ANDROID_HOME` to the installed Android SDK when Gradle cannot find it.

Each teammate obtains the Android config from the **approved team Firebase project** in Firebase Console → Project settings → Your apps → Android app `vn.hcmus.uniflow` → Download `google-services.json`. Save it as `android/app/google-services.json`; verify the JSON's `project_info.project_id` and Android package name against the approved project and `vn.hcmus.uniflow`. `git check-ignore -v android/app/google-services.json` must show the ignore rule. Never commit the JSON, service-account files or private keys. The JSON is needed by the Google Services Gradle plugin even when building debug, but debug connects only to the demo Emulator project.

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

The debug build uses `demo-uniflow` through `FirebaseServices`, regardless of the cloud ID in a teammate's local JSON. Keep the emulators running before launching debug. The app offers email/password sign-in and registration for the emulator.

Only release builds use Firebase Cloud. Confirm the `google-services.json` project ID, approved Auth provider, Firestore region and deployed rules with the team before installing or distributing a release. Never point a production build at a local emulator. Use an explicit `--project YOUR_APPROVED_PROJECT_ID` for any cloud CLI command and obtain approval before deployment.

The Android foundation includes Auth and Firestore SDKs only. Storage, Functions and FCM Android SDKs are not integrated; Storage Rules have local tests but no Android upload client. `UserRepository` awaits an agreed profile schema and mutation owner. Before Cloud Rules deployment, the team must review the CLASS event extension owned by TV1, project roles/member reads, profile mutations, Storage member access and size/type boundaries, and any additional field validation for member-owned collections. The current Emulator tests prove only their named cases.
