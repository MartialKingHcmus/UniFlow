# UniFlow repository readiness — 28/11/2026

> **Báo cáo lịch sử (28/11/2026).** Hiện trạng mã nguồn mới nhất (`HEAD d77bbf0` vs `origin/develop 6460d7a`) và kế hoạch 25 nghiệp vụ xem tại [README.md](README.md), [index.html#development-readiness](index.html#development-readiness) và [UNIFLOW_ENGINEERING_V2.html#reuse-tv1](docs/UNIFLOW_ENGINEERING_V2.html#reuse-tv1).

## Scope and pre-edit findings

Initial working tree was clean on branch `docs/redesign-website`; remote had `main` and no `develop`. Root baseline assigned TV2 An / TV3 Nam, while duplicate `docs/` baseline, archived report, generators and placeholder CODEOWNERS used the opposite assignment. README directed running a generator that overwrote the hand-edited site. Android had collaboration/progress placeholders; Express REST/Drive stubs conflicted with the Firebase Functions target. Schema/API docs were placeholders; Firestore denied all.

## Changes and architecture

- Canonical baseline remains at repo root; `docs/` copy is now a pointer. Current owner mapping is TV1 Khoa academic, TV2 An learning/FileRepository/Web Upload, TV3 Nam project, TV4 Hoàng performance, TV5 Đạt career. Group 08 TabToCode; 74 Feature IDs and 25 screens unchanged.
- Static handbook is preserved. Legacy generator entry scripts now exit before writing. `gen_sections/` and old HTML report are explicitly archived.
- Android RootNavGraph now references academic/learning/project/performance/career. Old collaboration/progress files contained only placeholders and were removed. New performance/career screens are placeholders. Shared models, interfaces and fake repositories provide contract-first development; CourseListExample demonstrates StateFlow loading/empty/success/error state, but is not a completed feature.
- Firebase target is Auth/Firestore/Storage SDK for client actions; Cloud Functions TypeScript for privileged callables, scheduler jobs and P2 webhook. `backend/` Express remains archived, not deployed. Functions exports are fail-closed placeholders; scheduled handlers have no business behavior. A shared GeminiClient interface covers only the four baseline AI operations; no live model is wired.
- Firestore/Storage rules allow owner-private personal records, member read of project data and approved public opportunities; project writes and project uploads remain blocked pending permission tests. Rules are **partial and unverified**. Web Upload is a placeholder foundation.
- [Schema](docs/schema/README.md), [API](docs/api/README.md), [contract matrix](docs/development/CONTRACT_MATRIX.md), [team guide](docs/development/START_HERE.md), [ownership](docs/development/TEAM_OWNERSHIP.md), [feature template](docs/development/FEATURE_TEMPLATE.md), [Emulator plan](docs/development/EMULATOR.md) and [ADR](docs/architecture/ADR-001-android-ui.md) define proposed handoffs and open decisions. CI added for Functions.

## Status with evidence

| Area | Status | Evidence | Remaining |
|---|---|---|---|
| Canonical baseline | Passed | Root v3.1 and `docs/` pointer | Keep a single edited source |
| Member assignment | Passed in active docs | Root guide, site, member guides | Historical generators/report intentionally archived |
| Android navigation | Skeleton | RootNavGraph has five target routes | Implement and test screens |
| Android build/test | Not Verified | Gradle 9.6 downloaded; task stopped: `SDK location not found` | Install SDK, configure ANDROID_HOME or local.properties; rerun assemble/test/lint |
| Functions build | Passed | `npm run build` TypeScript success | Implement handlers |
| Functions test | Passed (limited) | `npm test`: 2 validation tests pass | Auth/permission/integration tests |
| Firestore/Storage Rules | Not Verified | Rules files reviewed; Firebase CLI unavailable | Emulator allow/deny tests and tighter notification/project writes |
| Firebase Emulator | Blocked | `firebase` command missing | Install CLI/JDK and run local suite |
| Shared contracts | Partial | Kotlin models/interfaces/fakes and schema domain files | Full upload/task mutation contract, typed errors, real adapters |
| Git workflow | Pending | No remote develop; no confirmed usernames | Group creates develop and fills CODEOWNERS |
| Handbook static structure | Passed | `scripts/verify_site.py`: 74 IDs, 25 screens, 43 referenced images, internal paths resolve after report creation | Browser interaction/responsive not verified |
| P0 features | Pending Implementation | Screens/Functions/Web Upload are skeletons | Owners implement against contracts |

## Shared contracts and parallel work

TV1 can build Calendar with FakeCourse/Semester repositories. TV2 can build Library with FakeCourseRepository. TV3 can build Kanban without AI and meeting UI with FakeAvailabilityRepository. TV4 can build pure GPA calculation without AI. TV5 can build Opportunity Hub with seed data and consume FakeAcademicSummaryRepository. TV3/4/5 share FileRepository instead of separate upload implementations. These are **interface-level simulations**, not verified runtime integration. Required next handoff: TV2/TV3 agree project file metadata and role rules; TV3 implements membership/task mutation; TV4 confirms course/GPA rules; Tech Lead supplies Firebase adapters and rules tests.

## Decisions and blockers

See [decisions](docs/architecture/DECISIONS.md): Compose approval, named Tech Lead/backend owner, real GitHub usernames, Firebase billing/project/region, cohort academic rules, AI model PoC, allowed opportunity sources, and original checkpoint status. No production deploy or remote push was performed. No team member feature was claimed complete.

## Next owner actions

| Owner | First independent P0 work | Handoff needed |
|---|---|---|
| Khoa | Calendar/deadline UI and interval logic | Availability/LinkedEvent to Nam/Đạt |
| An | Library, mobile upload and Web Upload using one metadata contract | FileRepository lifecycle to Nam/Hoàng/Đạt |
| Nam | Project membership, invite, Kanban, task/milestone | Member-safe project summary/deadlines |
| Hoàng | Course/semester contract and pure GPA calculator | Course/Semester/AcademicSummary to others |
| Đạt | Career profile and manual opportunity hub/applications | Selected opportunity events to Khoa |

## File inventory

Created: `functions/`, `web-upload/`, `firebase/storage.rules`, `docs/architecture/`, `docs/development/`, domain files under `docs/schema/`, Kotlin shared model/fake files, Performance/Career placeholder files, Functions CI, this report and `CHANGELOG_READINESS.md`.

Changed: root baseline TOC, duplicate baseline pointer, README/README_AUDIT, API/schema README, five member pages, index, archived report banner, generator guards, RootNavGraph, Firebase config/rules, CODEOWNERS, deploy workflow, backend README, gitignore.

Archived/deprecated: Express `backend/`, `gen_sections/`, nine writing generator scripts and old HTML report. Removed only four obsolete Android placeholder files (collaboration/progress).
