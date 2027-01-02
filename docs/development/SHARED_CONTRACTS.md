# UniFlow - Shared contracts

**DRAFT FOR CONSUMER REVIEW.** This publishes current source boundaries and V2 targets; it does not certify all adapters or freeze contracts without owner/consumer sign-off.

| Contract | Producer / consumers | Current state and required review |
|---|---|---|
| Auth/Session | TV1 / TV1-5 | SessionCoordinator cancels SessionScope; MainActivity keys RootNavGraph by UID. Bind every feature job/cache/listener and run device A/B switch/logout-in-flight tests |
| Course/Semester/AcademicSummary | TV4 / TV1,2,3,5 | Core read interfaces and Firestore adapters exist. Keep canonical IDs; no consumer-owned Course collection. Confirm producer mutation lifecycle and nullable summary completeness |
| Deadline/Event/FreeBusy | TV1 / TV3,5 | Timetable exists. Deadline Rules legacy/V2 alignment and exceptions are a separate Rules PR. Availability backend/consent remains pending; incomplete/no-consent means UNKNOWN |
| File/Gateway | TV2 / TV3,4,5 | LEARNING_DOC local API implementation. Hosted scope not accepted. Other upload scopes stay fail-closed |
| Project commands | TV3 / TV1,2,5 | develop still uses local Firebase Callable; port command transport/ACL/version/idempotency to Edge in a separate shared review |
| Errors | TV1 + producers / all | Distinguish empty, unknown, unauthenticated, permission, invalid input, stale version, unavailable. Preserve CancellationException |
| Environment | TV1 / all | Emulator default; Cloud explicit. See environment matrix |
| Navigation | TV1 / all | Five feature graphs; RootNavGraph is shared. Route/back-stack changes require affected owners |

## Current source and field semantics

- core/model/SharedContracts.kt and SharedRepositories.kt define CourseRef, SemesterRef, AcademicSummary, Availability, BusyInterval, LinkedEvent and minimal FileRepository.
- core/firebase/FirestoreAcademicReferences.kt maps Firestore courseName/courseCode into Kotlin name/code and semester label. TV4 owns mutations. Consumers keep stable document IDs.
- Missing scores/credits are null, not zero. AcademicSummary.complete and Availability.complete/consented must be interpreted explicitly.
- feature/learning/data/datasource/remote/LearningFilesApi.kt is the current TV2 HTTP transport. core FileRepository is minimal and does not yet represent the complete V2 lifecycle.
- feature/performance/data/remote/EdgeEvidenceStorageGateway.kt must remain fail-closed until CONDUCT_EVIDENCE is supported server-side.
- Career service wiring still contains development UID/in-memory state. TV5 owns production UID persistence; it is not accepted as isolated Cloud data.

## V2 semantics to preserve

Follow [SCHEMA_V2](../schema/SCHEMA_V2.md): UTC instants versus date-only with timezone, stable source IDs, optimistic versions, idempotency and explicit lifecycle. Linked events are projections, not a second source of truth. FreeBusy shares intervals only with consent, never titles or rooms.

The Rules PR preserves legacy shapes, adds explicit V2 Deadline validation and exception allow/deny tests, and prevents versioned record downgrade. It does not implement Deadline UI/business behavior. Current timetable overnight/timezone behavior still needs TV1 acceptance before full V2 feature completion.

Producer handoff includes schema, API/DTO, permission model, null/error semantics, retry/version/delete behavior, labelled fixtures, tests and migration/rollback. Consumers approve their affected fields and handle UNKNOWN/error states.

## Required sign-off

| Area | Required reviewers | Status |
|---|---|---|
| Course/Semester/Summary | Hoang, Khoa, An, Nam, Dat as affected | PENDING |
| Event/Deadline/FreeBusy | Khoa, Nam, Dat | PENDING |
| File and scope extension | An, Khoa; Nam/Hoang/Dat by scope | PENDING |
| Project Edge | Nam, Khoa and affected consumers | PENDING |
| Session/Navigation | Khoa and affected feature owners | PENDING |

See [ownership](TEAM_OWNERSHIP.md). No signature is inferred from a document being present.
