# UniFlow — Group 08 TabToCode

CSC13009 Mobile Application Development. The official business scope is [Baseline v3.1](UniFlow_Project_Scope_and_Development_Guide_v3.1.md). Start with the [developer guide](docs/development/START_HERE.md), [ownership matrix](docs/development/TEAM_OWNERSHIP.md) and [website handbook](index.html). Võ Minh Khoa is Tech Lead and Firebase Foundation owner.

## Documentation

Start with the [Documentation Index](docs/README.md), then follow [Contributing](CONTRIBUTING.md) for branch, ownership and review guidance. The [consistency audit](docs/reports/REPOSITORY_CONSISTENCY_AUDIT.md) records code and verification by branch and SHA.

## Clone and view documentation

```powershell
git clone https://github.com/MartialKingHcmus/UniFlow.git
cd UniFlow
python -m http.server 8000
```

Open http://localhost:8000. The six-page handbook is static. The old Python generators are archived. Run `python scripts/verify_site.py` to check static references and IDs.

## Android and Firebase local

UniFlow uses one Android app module with five feature packages, Kotlin, Compose/Material 3 and MVVM. See the [Android ADR](docs/architecture/ADR-001-android-ui.md) for the package and lifecycle rules. Cross-feature interfaces and fakes live in `core/model/`.

Nam/TV3 Project MVP and run/test commands: [TV3 MVP guide](docs/development/TV3_MVP.md). Appearance/language preferences are described in [UI settings](docs/development/UI_SETTINGS.md).

Use the [Firebase foundation guide](docs/development/FIREBASE_FOUNDATION.md) for SDK and JDK setup. Generate the ignored debug fixture with `node firebase/tests/write-demo-google-services.mjs` from the repo root. Default debug connects to `demo-uniflow` on local Auth/Firestore/Functions emulators. The explicit private Cloud-test option is documented in [Cloud testing](docs/development/CLOUD_TESTING.md); it does not establish readiness of the shared integration environment. From `android/`, run `./gradlew.bat assembleDebug testDebugUnitTest` on Windows. Functions uses Node 22 and the `npm ci`, `npm run build`, and `npm test` commands under `functions/`.

## Feature branches

Start topic branches from `develop` and submit PRs back to it. Use the [Git workflow](docs/development/GIT_WORKFLOW.md) and [shared evidence report](docs/reports/pr-evidence/index.html). GitHub usernames and automated CODEOWNERS enforcement are pending. See the [Governance Index](docs/governance/README.md) for shared implementation assignments and adoption status.

## Foundation status

Firebase SDKs support authorized client actions and Cloud Functions TypeScript handles privileged operations. The Express prototype is archived. See the [decision log](docs/architecture/DECISIONS.md) for current blockers and the [readiness report](REPOSITORY_READINESS_REPORT.md) for historical context.
