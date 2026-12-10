# Cross-feature handoff matrix

All interfaces live at `android/app/src/main/java/vn/hcmus/uniflow/core/model/`. Fakes in `FakeRepositories.kt` are development-only. Domain paths are in [schema](../schema/README.md). Errors use null/empty only where contract says so; permission failures must be explicit in real adapters. Handoff target is M0/M1 contract review before dependent P0 work; implementation follows original M2–M4 plan.

| Supplier → consumer | Interface / input → output | Permission and fallback | Acceptance |
|---|---|---|---|
| TV4 → TV1/2/3 | CourseRepository(uid) → Flow<CourseRef> | owner UID; FakeCourseRepository | Same courseId across modules; empty list shown |
| TV4 → TV1/2 | SemesterRepository(uid) → Flow<SemesterRef> | owner UID; FakeSemesterRepository | No duplicate semester source |
| TV4 → TV5 | AcademicSummaryRepository(uid) → summary? | opt-in/owner only; FakeAcademicSummaryRepository | missing values remain unknown |
| TV2 → TV3/4/5 | FileRepository(documentId) → DocumentRef? | owner/project role; FakeFileRepository | foreign file denied in real adapter; metadata path consistent |
| TV1 → TV3 | AvailabilityRepository(uid, range) → Availability | opt-in; FakeAvailabilityRepository | incomplete/without consent is unknown |
| TV3 → TV1/5 | ProjectSummaryRepository(uid) → Flow<ProjectSummary> | member only; FakeProjectSummaryRepository | private project not leaked |
| TV1/TV5 → each other | LinkedEventRepository(uid) → Flow<LinkedEvent> | owner opt-in; FakeLinkedEventRepository | source pair prevents duplicates |

Missing before production: typed error/result, full FileRepository upload lifecycle, task mutation interface, notification interface, real Firebase adapters, role-aware project Storage and callable contract tests. No feature-to-feature implementation imports; use shared contracts to avoid circular dependency.
