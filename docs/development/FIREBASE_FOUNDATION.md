# Shared Firebase foundation

The repository default Firebase project is `demo-uniflow` in `.firebaserc`. This is a demo ID, not the team's cloud project. Android **debug** uses a separately initialized Firebase app with this ID and routes Auth to `10.0.2.2:9099` and Firestore to `10.0.2.2:8080`. Its Firebase default initialization provider is disabled, and its debug-only network policy permits cleartext only to `10.0.2.2`. Android **release** uses the ignored `android/app/google-services.json` for the selected cloud project. Do not build a release or deploy rules until the group reviews the project and permissions.

## Start local services

Install Firebase CLI, Node.js and JDK 21 or newer. In one terminal at the repository root:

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

## Android debug and cloud

Install the ignored `android/app/google-services.json` for the team's registered Android app `vn.hcmus.uniflow` before building. Verify its `project_id` and Android package name locally; do not commit it. The debug build still uses `demo-uniflow` through `FirebaseServices`, regardless of the cloud ID in this file. Keep the emulators running before launching debug. The app offers email/password sign-in and registration for the emulator. Sign out before switching accounts to verify isolation.

Only release builds use Firebase Cloud. Confirm the `google-services.json` project ID, approved Auth provider, Firestore region and deployed rules with the team before running a release. Never point a production build at a local emulator. Use an explicit `--project YOUR_APPROVED_PROJECT_ID` for any cloud CLI command and obtain approval before deployment.
