<p align="center">
  <img src="android/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" alt="UniFlow app icon" width="96" height="96">
</p>

<h1 align="center">UniFlow</h1>

<p align="center">
  <strong>An Android workspace for university life.</strong><br>
  Plan classes, organize study materials, coordinate group projects, and track academic and career goals.
</p>

<p align="center">
  English · <a href="README.vi.md">Tiếng Việt</a>
  &nbsp;·&nbsp; <a href="docs/development/START_HERE.md">Developer guide</a>
  &nbsp;·&nbsp; <a href="docs/README.md">Documentation</a>
</p>

<p align="center">
  <a href="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/android-build.yml"><img src="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/android-build.yml/badge.svg?branch=develop" alt="Android Build on develop"></a>
  <a href="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/functions-ci.yml"><img src="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/functions-ci.yml/badge.svg?branch=develop" alt="Functions CI on develop"></a>
</p>

<p align="center">
  <a href="android/"><img src="https://img.shields.io/badge/Android-1B5E42?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android"></a>
  <a href="android/"><img src="https://img.shields.io/badge/Kotlin-6946B8?style=flat-square&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin"></a>
  <a href="docs/architecture/ADR-001-android-ui.md"><img src="https://img.shields.io/badge/Jetpack%20Compose-285997?style=flat-square&amp;logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose and Material 3"></a>
  <a href="docs/development/FIREBASE_FOUNDATION.md"><img src="https://img.shields.io/badge/Firebase-9E3C28?style=flat-square&amp;logo=firebase&amp;logoColor=white" alt="Firebase"></a>
  <a href="functions/"><img src="https://img.shields.io/badge/TypeScript-245B91?style=flat-square&amp;logo=typescript&amp;logoColor=white" alt="TypeScript"></a>
  <a href="functions/package.json"><img src="https://img.shields.io/badge/Node.js%2022-315E33?style=flat-square&amp;logo=nodedotjs&amp;logoColor=white" alt="Node.js 22"></a>
  <a href="docs/development/TV3_SUPABASE.md"><img src="https://img.shields.io/badge/Supabase%20Sandbox-245B48?style=flat-square&amp;logo=supabase&amp;logoColor=white" alt="Supabase Project sandbox"></a>
  <a href="supabase/"><img src="https://img.shields.io/badge/Deno-2E3746?style=flat-square&amp;logo=deno&amp;logoColor=white" alt="Deno"></a>
  <a href="docs/development/TV3_P1.md"><img src="https://img.shields.io/badge/Gemini-4554A5?style=flat-square&amp;logo=googlegemini&amp;logoColor=white" alt="Gemini AI"></a>
</p>

<p align="center">CSC13009 Mobile Application Development · Group 08, TabToCode</p>

<p align="center">
  <a href="#product">Product</a> · <a href="#architecture">Architecture</a> ·
  <a href="#quick-start">Quick start</a> · <a href="#repository-map">Repository map</a>
</p>

---

## Product

| Area | What it covers |
| --- | --- |
| **Academic** | Class timetables, academic events, and deadlines. |
| **Learning** | Courses, study materials, and document workflows. |
| **Projects** | Team roles, task boards, milestones, meetings, and shared assets. |
| **Performance** | Grades, GPA goals, curriculum planning, and graduation progress. |
| **Career** | Opportunities, applications, career goals, and portfolio planning. |

The [v3.1 baseline](UniFlow_Project_Scope_and_Development_Guide_v3.1.md) defines the product scope. See the [development guides](docs/development/README.md) and [verification reports](docs/reports/README.md) for implementation status and evidence.

<!-- Add an approved app screenshot gallery here once new captures are ready. -->

## Architecture

```mermaid
flowchart LR
    App["Android app<br/>Kotlin · Compose · Material 3"]
    Auth["Firebase Authentication"]
    Data[("Firestore")]
    Functions["Firebase Cloud Functions<br/>TypeScript · Node.js 22"]
    Edge["Supabase Edge Function<br/>Optional Project sandbox"]
    Storage[("Private project storage")]
    Gemini["Gemini<br/>Optional AI drafts"]

    App --> Auth
    App --> Data
    App --> Functions
    App -. Project sandbox .-> Edge
    Functions --> Data
    Edge -->|verifies Firebase ID tokens| Auth
    Edge --> Data
    Edge --> Storage
    Functions -. optional .-> Gemini
    Edge -. optional .-> Gemini
```

One Android app module hosts the five feature packages and shares navigation, UI primitives, and repository contracts. Firebase provides identity and data access. The optional Supabase configuration handles Project commands and private files for the [TV3 sandbox](docs/development/TV3_SUPABASE.md). See the [Android architecture decision](docs/architecture/ADR-001-android-ui.md) for module and lifecycle conventions.

## Quick start

**Requirements** · Android Studio, JDK 25, Android SDK Platform 37, and Node.js 22.

```sh
git clone https://github.com/MartialKingHcmus/UniFlow.git
cd UniFlow
node firebase/tests/write-demo-google-services.mjs
cd android
bash ./gradlew assembleDebug testDebugUnitTest -PfirebaseEnvironment=emulator -PprojectBackend=firebase
```

On Windows, use `.\gradlew.bat assembleDebug testDebugUnitTest -PfirebaseEnvironment=emulator -PprojectBackend=firebase` from the `android/` directory. The fixture uses the local `demo-uniflow` environment.

<details>
<summary><strong>Run the local Project demo on a USB phone</strong></summary>

Keep the first terminal running. The second command seeds the demo team and installs **UniFlow Local** as a separate app on the connected phone.

```sh
# Terminal 1 · repository root
bash scripts/project-dev.sh services

# Terminal 2 · repository root
bash scripts/project-dev.sh mock-phone
```

See the [local team scenarios](docs/development/TV3_P1.md#local-team-scenarios) for the available test roles and the [Firebase handoff](docs/development/FIREBASE_TEAM_HANDOFF.md) for Emulator setup.

</details>

<details>
<summary><strong>Run backend tests or preview the handbook</strong></summary>

From the repository root, install the Functions dependencies, build the TypeScript sources, and run the tests.

```sh
npm ci --prefix functions
npm run build --prefix functions
npm test --prefix functions
```

To preview the static handbook, run `python -m http.server 8000` and open [localhost:8000](http://localhost:8000). Run `python scripts/verify_site.py` to check site links and IDs.

</details>

## Repository map

| Path | Purpose |
| --- | --- |
| [`android/`](android/) | Android app, shared UI and feature packages, unit tests, and device tests. |
| [`firebase/`](firebase/) · [`functions/`](functions/) | Firebase Rules and indexes, Emulator fixtures, and TypeScript callables. |
| [`supabase/`](supabase/) | Optional Project Edge Function and private Storage migration. |
| [`web-upload/`](web-upload/) | Companion web upload interface. |
| [`docs/`](docs/) · [`index.html`](index.html) | Architecture decisions, contracts, development guides, and the static handbook. |

## Team and contributions

**TabToCode · Group 08** — Võ Minh Khoa (Tech Lead and Academic), Huỳnh Vĩnh An (Learning), Nguyễn Quốc Nam (Projects), Trương Lê Vũ Hoàng (Performance), and Trần Tiến Đạt (Career).

Branch from `develop` and open pull requests back to `develop`. Follow [Contributing](CONTRIBUTING.md), the [Git workflow](docs/development/GIT_WORKFLOW.md), and the [team ownership matrix](docs/development/TEAM_OWNERSHIP.md). Use the [repository consistency audit](docs/reports/REPOSITORY_CONSISTENCY_AUDIT.md) when you need verification tied to a branch and commit.
