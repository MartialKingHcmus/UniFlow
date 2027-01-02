# Firebase setup for TV2–TV5

Use the team-approved integration branch after the Foundation PR is accepted. The detailed setup and test commands are in [Shared Firebase foundation](FIREBASE_FOUNDATION.md).

1. Install Android Studio, Android SDK Platform 37/platform tools and an Android Virtual Device, JDK 21+, Node.js and Firebase CLI. Confirm `java -version`, `node --version` and `firebase --version`; select the newer JDK if the terminal still finds Java 8.
2. In the approved Firebase Console project, open Project settings → Your apps → Android `vn.hcmus.uniflow`, download `google-services.json` and put it at `android/app/google-services.json`. Verify the project ID and package name locally. Check `git check-ignore -v android/app/google-services.json`; never commit the JSON or a service account.
3. From the repository root, start `firebase emulators:start --config firebase/firebase.json --only auth,firestore --project demo-uniflow`. In another terminal run `node firebase/tests/emulator-smoke.mjs --seed`. These local accounts are temporary and separate from Cloud.
4. Open `android/` in Android Studio, build/run `app` debug on the AVD, and sign in with seeded `a@abc.cc` / `12345678`. The signed-in navigation is the Auth check. Sign out and try `b@abc.cc` / `12345678`. With the emulators still running, run `node firebase/tests/emulator-smoke.mjs`; it should report `10 checks passed` for Firestore owner access and cross-UID denial. The Foundation branch has no TV1 Timetable CRUD screen.
5. Use the shared contracts and Firebase services in `core/`; do not create a second course/semester collection or use fake repositories as production data. Ask the relevant owner to review schema and Rules changes before integrating a feature. Keep local development on the demo project; Cloud release and Rules deployment require team approval.

The current Foundation provides Auth and Firestore Android SDKs. Storage, Functions and FCM Android SDKs, a profile `UserRepository`, project role policy and the TV1 CLASS event extension remain outside this handoff or await review.
