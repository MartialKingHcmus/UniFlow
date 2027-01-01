# Cross-feature Data Contract Matrix

> **Tài liệu tham chiếu baseline v0 (lịch sử).** Bảng bên dưới phản ánh các interface ban đầu trong `core/model/SharedContracts.kt`. Chuẩn hiện hành đủ 12 yếu tố cho 11 luồng liên phân hệ xem tại [UNIFLOW_PLAN_CURRENT.html#contracts](../UNIFLOW_PLAN_CURRENT.html#contracts) và **[SCHEMA_V2.md](../schema/SCHEMA_V2.md)**.

The [schema index](../schema/README.md) describes current and proposed Firestore paths. The [API guide](../api/README.md) covers callable/HTTP boundaries. Shared Kotlin interfaces and development fakes live in `core/model/`. Check source and Rules for what is actually available. [A06 proposals](../architecture/DECISIONS.md#proposed-for-a06) require confirmation before changing a physical schema.

Decisions D-101–D-110 govern the v1.0 target under [ADR-002](../architecture/ADR-002-shared-foundation-governance.md). The matrix records the integrated baseline and the remaining implementation work. Field definitions live in the schema index.

## What a producer publishes

- **Identity and shape.** Identify producer, consumers, the single source of truth, collection/document path or derived source, stable ID, auth UID ownership, required/optional fields and types. Real UID comes from Firebase Auth. Treat timestamps as instants, specify the IANA timezone for local interpretation, and keep date-only values as dates. State how older or optional fields are read.
- **Runtime contract.** Provide the interface and result/error semantics, a development fake or explicit fixture, and consumer behavior while the real provider is pending. Distinguish missing, empty, unknown, denied and temporary failure. Preserve client/server permissions, scope, consent and revocation. A fake is for independent work. Verify authorization against real adapters and Rules.
- **Lifecycle.** Specify who can create/update/delete, what happens to dependents, and how retries, duplicate requests and partially failed operations behave. For mutating requests that may be retried, define a stable ID or idempotency key and the behavior when it is reused. Declare relevant inputs for Rules, indexes and callables.
- **Acceptance and review.** Define producer and consumer tests, including allowed and denied access when applicable. Name the producer and affected consumer reviewers. List the migration, compatibility and rollback approach before a breaking schema or API change.

## Handoff matrix

| Producer → consumer | Source and interface on the A02 baseline | Fallback and permission | Acceptance or unresolved dependency |
|---|---|---|---|
| A02 implementation owner pending; v1.0 TV1 → TV1–TV5 | Firebase Auth session via `AuthRepository`. Profile path/interface pending | Loading/SignedOut/SignedIn. Profile reads/writes denied on baseline | Restore session, isolate logout/account switch and close Profile schema/Rules P-009 |
| TV4 → TV1/2/3 | `users/{uid}/courses/{courseId}`, `CourseRepository`, Firestore read adapter | Owner UID, `FakeCourseRepository` | Same course ID across modules. v1.0 D-102 names TV4 as canonical producer. A06 confirms fields and writes |
| TV4 → TV1/2 | `users/{uid}/semesters/{semesterId}`, `SemesterRepository`, Firestore read adapter | Owner UID, `FakeSemesterRepository` | Same semester ID and date semantics. A06 confirms writes and course dependents |
| TV4 → TV5 | Derived Academic Summary from attempts and conduct, `AcademicSummaryRepository` | Owner/opt-in contract, `FakeAcademicSummaryRepository` | Missing grades remain unknown, cohort calculation verified |
| TV2 → TV3/4/5 | Document metadata and Storage bytes per schema. `FileRepository.get` exists | Owner or approved project scope, `FakeFileRepository` | v1.0 D-104 specifies `projects/{projectId}/documents/{documentId}`. Verify metadata/object consistency and role/revocation checks. Upload, retry and delete remain pending |
| TV1 → Calendar/Reminder and TV3/5 | `users/{uid}/events/{eventId}` baseline. Deadline and shared event interfaces pending | Owner scope. Consumer fixtures can cover event types while integration is pending | v1.0 D-103 specifies `users/{uid}/deadlines/{deadlineId}`. A06 covers temporal mapping, stable source identity and migration |
| TV1 → TV3 | `AvailabilityRepository` over authorized schedule data | Opt-in, `FakeAvailabilityRepository`. Missing or incomplete consent/data is unknown | No titles in response. Test consent, revocation and time boundaries |
| TV3 → TV1/5 and TV2 | Project/member/task documents. `ProjectSummaryRepository` on baseline. Project command/summary adapter work is in TV3's feature branch | Member-aware contract, `FakeProjectSummaryRepository`. Client project writes denied on baseline | Foreign/revoked members denied, updates preserve consistency, retries safe. Project file policy with TV2 |
| TV5 ↔ TV1, TV3 when project events are linked | Source feature data, `LinkedEventRepository` | Owner opt-in, `FakeLinkedEventRepository` | Source pair is stable. Define updates, deletions, opt-out and date representation |
| TV5 → TV1 | Career applications and opportunity records per schema | Owner-scoped applications, approved public opportunities. Feature fixtures until provider is ready | Approved-only discovery and stable identity. Only consented application events reach Calendar |
| TV1/Core under v1.0 D-108 → all TVs | `users/{uid}/notifications/{id}` in Rules. Shared repository/outbox pending | Owner read and no client writes on baseline | Authorized mark-read proposal, dedup and permission check on deep-link open |

## Contract semantics

### Identity
- UID lấy từ Firebase Auth; không dùng email làm owner key.
- Không tin UID do client gửi nếu không khớp session.
- Consumer chỉ truy cập dữ liệu cùng user hoặc resource có membership hợp lệ.

### Missing, empty, unknown và error

| Trường hợp | Ý nghĩa |
|---|---|
| Empty list | Query thành công, không có record |
| `null` | Giá trị chưa có/không xác định theo field contract |
| `UNKNOWN` | Không đủ dữ liệu hoặc thiếu consent |
| `PERMISSION_DENIED` | Không đủ quyền |
| `NOT_FOUND` | Resource không tồn tại/không còn được phép nhìn thấy |
| `NETWORK` | Lỗi kết nối |
| `UNAUTHENTICATED` | Không có phiên hợp lệ |
| `VALIDATION` | Input không hợp lệ |
| `CONFLICT` | Trạng thái/thao tác xung đột |
| `UNKNOWN_ERROR` | Lỗi chưa phân loại |

Không trả empty list khi permission denied. Không chuyển GPA thiếu dữ liệu thành 0. Không chuyển Availability unknown thành free.

### Time semantics
- Firestore Timestamp dùng cho instant.
- IANA timezone dùng cho hiển thị/diễn giải giờ địa phương.
- Date-only dùng `YYYY-MM-DD`, không tự ép thành UTC midnight.
- Interval phải có `start < end`.
- Recurrence phải giữ timezone và effective dates.

### Idempotency
- Tạo document có thể retry phải giữ stable ID hoặc idempotency key.
- Retry cùng key không tạo record mới.
- Function có side effect phải kiểm tra idempotency server-side.
- Event import dùng `sourceType + sourceId`.
- Upload retry dùng cùng `documentId`.

## Current Kotlin contracts và gap

Snapshot hiện tại:
- `CourseRef`: `courseId`, `semesterId`, `name`.
- `SemesterRef`: `semesterId`, `label`.
- `DocumentRef`: `documentId`, `storagePath`, `scope`.
- `Availability`: `intervals`, `complete`, `consented`.
- `ProjectSummary`: `projectId`, `title`, `deadlineEpochMs`.
- `AcademicSummary`: GPA/credits/conduct/complete.
- `LinkedEvent`: `sourceType`, `sourceId`, `atEpochMs`.
- `FileRepository` mới có `get(documentId)`.
- Chưa có NotificationRepository và task mutation contract hoàn chỉnh.

Không tự sửa các interface này trong feature PR. Contract expansion phải có PR shared riêng sau khi schema và consumers được xác định.

## Changing a contract

1. Update the existing contract/schema/API documentation in the PR and point to impacted interfaces, Rules, consumers and data. Record proposal status and unresolved questions in [DECISIONS](../architecture/DECISIONS.md).
2. Align producer and affected consumers before implementing a breaking change. Include a compatibility window or migration plan covering existing records, mixed client versions, rollout and rollback.
3. Update the corresponding fake and test both producer and consumer behavior in relevant layers. Share version/SHA, commands and positive/negative evidence in the PR.
4. The producer and affected consumer owners review. Khoa also reviews shared Kotlin, Rules, Firebase config and Functions changes. See the [Git workflow](GIT_WORKFLOW.md).
