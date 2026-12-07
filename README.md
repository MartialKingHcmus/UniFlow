# UniFlow — Group 08 TabToCode

CSC13009 Mobile Application Development. Current business scope is the single [Baseline v3.1](UniFlow_Project_Scope_and_Development_Guide_v3.1.md). Start with [developer guide](docs/development/START_HERE.md) and [website handbook](index.html). TV2 is Huỳnh Vĩnh An (Learning, Web Upload); TV3 is Nguyễn Quốc Nam (Project).

## Clone and view documentation

```powershell
git clone https://github.com/MartialKingHcmus/UniFlow.git
cd UniFlow
python -m http.server 8000
```

Open http://localhost:8000. The six-page site is static documentation. The old Python generators are archived and terminate before writing; do not use them to rebuild the site. `python scripts/verify_site.py` checks static references and IDs.

## Android

Nam/TV3 Project MVP and run/test commands: [TV3 MVP guide](docs/development/TV3_MVP.md).

Open `android/` in Android Studio, configure SDK, then from that folder run `./gradlew.bat assembleDebug` and `./gradlew.bat testDebugUnitTest` (PowerShell: `.\gradlew.bat`). Existing UI is Compose skeleton, not implemented P0 features. TV4/TV5 active packages are `feature.performance` and `feature.career`. Cross-feature interfaces and fake repositories are under `core/model`.

## Firebase local

Install Firebase CLI and a supported JDK. From repo root run `firebase emulators:start --config firebase/firebase.json --project demo-uniflow`. Emulator ports: Auth 9099, Firestore 8080, Storage 9199, Functions 5001, Hosting 5000. Android emulator reaches the host at `10.0.2.2`; use matching Firebase SDK emulator settings in the app when SDK integration is added. No production Firebase project or credentials are included. Functions project: `cd functions; npm ci; npm run build; npm test`. No real Gemini calls or deploys are part of local setup.

## Feature branches

The remote currently has no `develop` branch. After team approval, create it from the latest agreed `main`, then PR the shared Firebase Foundation branch into `develop`. Only after that PR is accepted should members branch from `develop` and PR their feature work back. See [Git workflow](docs/development/GIT_WORKFLOW.md). Actual GitHub usernames, Tech Lead and backend owner remain pending; CODEOWNERS is intentionally inactive.

## Current readiness

The backend target is Cloud Functions TypeScript; `backend/` is an archived Express stub. Firestore/Storage rules are conservative and partial. Web Upload is a foundation placeholder. See [readiness report](REPOSITORY_READINESS_REPORT.md) for tested and pending items.
