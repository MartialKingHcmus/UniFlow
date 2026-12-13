# Cross-feature contract governance

The [schema index](../schema/README.md) describes current and proposed Firestore paths. The [API guide](../api/README.md) covers callable/HTTP boundaries. Shared Kotlin interfaces and development fakes live in `core/model/`. Check source and Rules for what is actually available. [A06 proposals](../architecture/DECISIONS.md#proposed-for-a06) require confirmation before changing a physical schema.

## What a producer publishes

- **Identity and shape.** Identify producer, consumers, the single source of truth, collection/document path or derived source, stable ID, auth UID ownership, required/optional fields and types. Real UID comes from Firebase Auth. Treat timestamps as instants, specify the IANA timezone for local interpretation, and keep date-only values as dates. State how older or optional fields are read.
- **Runtime contract.** Provide the interface and result/error semantics, a development fake or explicit fixture, and consumer behavior while the real provider is pending. Distinguish missing, empty, unknown, denied and temporary failure. Preserve client/server permissions, scope, consent and revocation. A fake is for independent work. Verify authorization against real adapters and Rules.
- **Lifecycle.** Specify who can create/update/delete, what happens to dependents, and how retries, duplicate requests and partially failed operations behave. For mutating requests that may be retried, define a stable ID or idempotency key and the behavior when it is reused. Declare relevant inputs for Rules, indexes and callables.
- **Acceptance and review.** Define producer and consumer tests, including allowed and denied access when applicable. Name the producer and affected consumer reviewers. List the migration, compatibility and rollback approach before a breaking schema or API change.

## Handoff matrix

| Producer → consumer | Source and interface on the A02 baseline | Fallback and permission | Acceptance or unresolved dependency |
|---|---|---|---|
| Auth/Profile owner pending → TV1–TV5 | Firebase Auth session via `AuthRepository`. Profile path/interface pending | Loading/SignedOut/SignedIn. Profile reads/writes denied on baseline | Restore session, isolate logout/account switch and confirm profile ownership |
| TV4 → TV1/2/3 | `users/{uid}/courses/{courseId}`, `CourseRepository`, Firestore read adapter | Owner UID, `FakeCourseRepository` | Same course ID across modules. A06 confirms canonical producer, fields and writes |
| TV4 → TV1/2 | `users/{uid}/semesters/{semesterId}`, `SemesterRepository`, Firestore read adapter | Owner UID, `FakeSemesterRepository` | Same semester ID and date semantics. A06 confirms writes and course dependents |
| TV4 → TV5 | Derived Academic Summary from attempts and conduct, `AcademicSummaryRepository` | Owner/opt-in contract, `FakeAcademicSummaryRepository` | Missing grades remain unknown, cohort calculation verified |
| TV2 → TV3/4/5 | Document metadata and Storage bytes per schema. `FileRepository.get` exists | Owner or approved project scope, `FakeFileRepository` | Authorize file access and check metadata/object consistency. Upload, retry and delete remain pending |
| TV1 → Calendar/Reminder and TV3/5 | `users/{uid}/events/{eventId}` baseline. Deadline and shared event interfaces pending | Owner scope. Consumer fixtures can cover event types while integration is pending | Agree interval, instant and date-only mapping, source identity and Deadline path in A06 |
| TV1 → TV3 | `AvailabilityRepository` over authorized schedule data | Opt-in, `FakeAvailabilityRepository`. Missing or incomplete consent/data is unknown | No titles in response. Test consent, revocation and time boundaries |
| TV3 → TV1/5 and TV2 | Project/member/task documents. `ProjectSummaryRepository` on baseline. Project command/summary adapter work is in TV3's feature branch | Member-aware contract, `FakeProjectSummaryRepository`. Client project writes denied on baseline | Foreign/revoked members denied, updates preserve consistency, retries safe. Project file policy with TV2 |
| TV5 ↔ TV1, TV3 when project events are linked | Source feature data, `LinkedEventRepository` | Owner opt-in, `FakeLinkedEventRepository` | Source pair is stable. Define updates, deletions, opt-out and date representation |
| TV5 → TV1 | Career applications and opportunity records per schema | Owner-scoped applications, approved public opportunities. Feature fixtures until provider is ready | Approved-only discovery and stable identity. Only consented application events reach Calendar |
| Notification producer pending → all TVs | `users/{uid}/notifications/{id}` in Rules. Shared repository/outbox pending | Owner read and no client writes on baseline | Authorized mark-read proposal, dedup and permission check on deep-link open |

## Changing a contract

1. Update the existing contract/schema/API documentation in the PR and point to impacted interfaces, Rules, consumers and data. Record proposal status and unresolved questions in [DECISIONS](../architecture/DECISIONS.md).
2. Align producer and affected consumers before implementing a breaking change. Include a compatibility window or migration plan covering existing records, mixed client versions, rollout and rollback.
3. Update the corresponding fake and test both producer and consumer behavior in relevant layers. Share version/SHA, commands and positive/negative evidence in the PR.
4. The producer and affected consumer owners review. Khoa also reviews shared Kotlin, Rules, Firebase config and Functions changes. See the [Git workflow](GIT_WORKFLOW.md).
