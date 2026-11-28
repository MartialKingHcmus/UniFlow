# Firebase Emulator setup and planned test accounts

Install Firebase CLI and supported JDK, then run from repository root:

```powershell
cd functions
npm ci
npm run build
cd ..
firebase emulators:start --config firebase/firebase.json --project demo-uniflow
```

Only the `demo-uniflow` project ID is for local use. Firebase CLI is absent in the current environment, so this command is **not verified**. Android Emulator uses host `10.0.2.2`: Auth 9099, Firestore 8080, Storage 9199, Functions 5001. The Android app does not yet initialize Firebase SDK; add emulator wiring before runtime tests. Do not point production builds to emulator or commit real credentials.

Planned fixture accounts: `owner@example.test`, `member@example.test`, `outsider@example.test`, created **only in Auth Emulator**. Planned tests: owner personal read/write, cross-user deny, project member read/nonmember deny, role escalation deny, personal Storage owner allow/foreign deny, project upload deny until role rules are reviewed, unapproved opportunity deny. Seed script and automated rule tests remain pending; these are test specifications, not passed results.
