# Architecture and Foundation decisions

> **Ghi chú cập nhật:** Bảng bên dưới ghi nhận các quyết định mở của baseline v3.1. Đối với kế hoạch 25 nghiệp vụ trên kiến trúc Firebase Spark + Supabase Free, xem [SCHEMA_V2.md](../schema/SCHEMA_V2.md), [trạng thái quyết định kiến trúc](../UNIFLOW_PLAN_CURRENT.html#architecture) và [danh sách PoC & quyết định cần trưởng nhóm xác nhận](../UNIFLOW_ENGINEERING_V2.html#open-decisions).

> A02 decision history. See the [Decision Register](DECISION_REGISTER.md) for v1.0 decisions and their merge condition. Historical statuses below apply to the A02 snapshot.

## Confirmed in A02

| Decision | Status |
|---|---|
| Business scope | **CONFIRMED.** Root [Baseline v3.1](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), 74 Feature IDs and 25 business screens |
| Technical leadership | **CONFIRMED.** Võ Minh Khoa (TV1) is Tech Lead and Firebase Foundation owner. See [ownership](../development/TEAM_OWNERSHIP.md) |
| Android architecture | **CONFIRMED for UniFlow engineering.** Retain the current Compose/Material 3, MVVM and single-app-module stack. [ADR-001](ADR-001-android-ui.md) |
| Firebase architecture | **CONFIRMED.** Firebase SDK for ordinary authorized client CRUD/upload, callable Functions for privileged actions, scheduled Functions for jobs and the existing HTTPS webhook scope. See [environment policy](../development/FIREBASE_FOUNDATION.md). The archived Express prototype remains outside the deployment path |
| Git model | **CONFIRMED.** `main` stable, `develop` integration and reviewed PRs from topic branches. [Git workflow](../development/GIT_WORKFLOW.md) |

## Proposed for A06

The items below guide review and are not approved physical schema, Rules or API changes.

| Contract | Proposal | Reviewers |
|---|---|---|
| Course/Semester | TV4 owns the shared source of truth and supplies the Course/Semester contract and mutation lifecycle. Consumers reuse canonical document IDs | TV4 and TV1/2/3 |
| Deadline | Store at `users/{uid}/deadlines/{deadlineId}` with `dueAt` and completion state. Calendar aggregates deadlines from that source. Consider an event subtype if its validation and query behavior are agreed | TV1 and affected Calendar/Reminder consumers |
| Academic Event | Distinguish intervals, instants and date-only events. Keep timezone and temporal validation explicit. Agree how consumers handle existing event documents | TV1, TV3, TV5 |
| Availability | Require opt-in consent and revocation. Missing/incomplete data and lack of consent yield unknown. Return only the busy/free information needed | TV1, TV3 |
| Project/File | Align owner/member/revoked permissions across Firestore, Storage and callable authorization. Specify metadata and deletion order, including project soft-delete and membership revocation | TV2, TV3, Khoa and affected consumers |
| Notification | Define mark-read permissions, event-based deduplication and deep-link authorization at open time | Proposed Notification coordinator TV1, TV3, TV5 and Khoa |
| Linked Event | Define source identity and update/delete/disable-sync semantics. Preserve date-only values and require consent where applicable | TV1, TV5 and TV3 where project events are linked |

## Pending confirmations and blockers

| Item | State and follow-up | Owner or reviewers |
|---|---|---|
| Auth/Profile and shared Functions runtime implementation | **PENDING.** Confirm named implementation leads. Khoa retains technical governance | Group and Khoa |
| AI Gateway / Notification coordination | **PROPOSED.** Confirm assignments listed in [ownership](../development/TEAM_OWNERSHIP.md) | Khoa and relevant TV1/2/3/5 owners |
| GitHub usernames and branch protection | **PENDING.** Confirm handles for TV1–TV5, check names and PR trigger coverage before adding CODEOWNERS or enforcing checks in A09 | All members and GitHub administrator |
| Cloud dev project, permissions, providers, region, Rules and billing | **BLOCKED for verification in A01.** Local metadata referenced `uniflow-dev-9100d`. Confirm the Cloud environment and deployed version with authorized access before integration or distribution | Khoa and authorized tester |
| Instrumentation on `origin/develop@2bbe67f45f8e` | **FAIL in A01.** Debug and test APKs built and installed on a dedicated read-only `Medium_Phone` AVD. `ExampleInstrumentedTest` reported `Process crashed` twice, with no usable stack trace in the crash buffer. A03 should retain full runner/ActivityManager logs, check app startup and runner configuration, and compare an authorized AVD/API level if needed | Core Android and Khoa |
| Toolchain and emulator setup | **Standardized in D-111 (`ENVIRONMENT_POLICY.md`).** Android uses `minSdk 24`, `targetSdk 36` (Android 16), `compileSdk 37`, Java 11 bytecode, JDK 25 for Gradle/CI, JDK 21 for Firebase Emulator, and AVD API 35/36 for UI evidence. Node 22 for Functions remains tracked under `P-004` against transitive Node >=24.12.0 warnings | Core, backend lead and Khoa |
| Cohort GPA/conduct rules | **PENDING** verification | TV4 |
| Gemini model and budget | **PENDING** PoC | AI feature owners |
| TV3 Meet transcript and recording transcription | **PROPOSED.** P1 pasted transcript/notes. P2 verifies Workspace permissions, OAuth, Vietnamese quality, quota and temporary file deletion | TV3 and backend implementation lead |
| Opportunity sources and permission | **PENDING** PoC | TV5 |
| Original 28/11/2026 checkpoint and remaining schedule | Baseline reference | Group |
