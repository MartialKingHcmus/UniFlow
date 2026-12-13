# Firebase Cloud testing on Android

The shared default remains the local `demo-uniflow` emulator suite. A separate
Firebase test project can be selected explicitly without changing `.firebaserc`,
committing credentials or changing the backend deployment.

## One-time Console setup

1. Register Android package `vn.hcmus.uniflow` in the intended Firebase project.
2. Enable the required Authentication providers. For Google, register the debug
   signing SHA-1 from `cd android && ./gradlew :app:signingReport`, enable Google,
   then download a fresh `google-services.json` with the OAuth client entries.
3. Put the file at `android/app/google-services.json`. It is ignored by Git.
   The root/app Google Services plugins and Firebase SDKs are already configured.
4. For the Project MVP, the Cloud environment also needs Firestore, the repo's
   Rules/indexes and the callable backend built from the feature branch. Sign-in
   alone does not install these resources. Cloud Functions deployment requires
   a Blaze billing plan; app builds do not enable it.

## Build and run

Use JDK 25, Android SDK 37, Node 22 and an authorized USB-debugging device, as with
the local workflow. From the repository root:

```sh
bash scripts/project-dev.sh cloud-phone
```

This validates the config's project/package, builds debug for Cloud, installs
with `adb install -r`, and opens the app. It does not run emulators, seed accounts,
deploy Functions/Rules, or change billing. `ANDROID_SERIAL` selects one phone.
The device may ask for installation approval; keep it unlocked. Installation
failure stops the command before launching an old APK.

The direct Android build command is:

```sh
cd android
./gradlew :app:assembleDebug -PfirebaseEnvironment=cloud
```

An ignored demo fixture in `src/debug/google-services.json` is overridden only
for an explicit Cloud debug build. The generated Google Services resource must
name the root JSON's project, and `USE_FIREBASE_EMULATORS` must be `false`.
Cloud startup also rejects a `demo-` project config. A Firebase account created
in an emulator is separate from an account in Cloud.

Functions default to `us-central1`. If the actual deployment uses another region:

```sh
FIREBASE_FUNCTIONS_REGION=asia-southeast1 bash scripts/project-dev.sh cloud-phone
# Or add -PfirebaseFunctionsRegion=asia-southeast1 to the direct Gradle command.
```

Use the backend's actual deployment region, not a guessed Firestore location.
Inspect it with Firebase Console or, after CLI login:

```sh
firebase functions:list --project YOUR_TEST_PROJECT_ID
```

Google Sign-In uses a user-initiated Credential Manager button and exchanges its
ID token with Firebase Auth. Cancellation leaves the form available for retry.
Sign-out clears the provider's credential session and Firebase's session; this
does not sign the Google account out of the phone. Missing OAuth config disables
the Google action while leaving email sign-in available. No token is saved or
logged by this integration. Check the Console configuration and SHA-1 if the
account chooser or Firebase rejects a real sign-in.

## Verification and UI tests

Build/lint/JVM checks can run with either environment:

```sh
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug \
  :app:assembleDebugAndroidTest -PfirebaseEnvironment=cloud
```

The Compose form tests use isolated activities, fake Auth calls and local
callbacks. They do not prove a real Google account can sign in, nor Cloud Rules
or callable deployment. For a phone that already has the app installed, install
the current app/test APKs with `adb install -r` and `adb install -r -t`, then run:

```sh
adb shell am instrument -w -r \
  -e class vn.hcmus.uniflow.feature.project.ProjectFormsTest,vn.hcmus.uniflow.core.auth.AuthScreenTest \
  vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner
```

This explicit runner does not uninstall the main app. The Gradle connected-test
runner can reinstall it and trigger device installation prompts. Check actual
test counts/failures; a Gradle success line after an APK installation failure
does not mean device tests passed.

To return to local testing, use `scripts/project-dev.sh phone` with the emulator
suite running; it explicitly builds `firebaseEnvironment=emulator` and forwards
the local ports. Cloud and emulator use separate Firebase app identities/sessions.

Official references: [Android setup](https://firebase.google.com/docs/android/setup),
[Google with Firebase Auth](https://firebase.google.com/docs/auth/android/google-signin),
[Credential Manager Google button](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation),
[Functions locations](https://firebase.google.com/docs/functions/locations),
[Functions deployment requirements](https://firebase.google.com/docs/functions/get-started).
