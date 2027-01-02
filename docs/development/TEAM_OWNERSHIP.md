# Team ownership

> **V2 Foundation overlay (2027-01-01):** This register remains the source for feature ownership and review. The runtime boundary follows the V2 decision: Khoa governs Firebase Auth, Firestore, Hosting, Rules and indexes; TV2 owns File/Document behavior and the File API with Khoa review; TV3 owns Project commands and project ACL with Khoa review. Firebase Cloud Storage and Cloud Functions are not deploy targets while the Firebase project stays on Spark. Supabase group project ownership is still unverified. See [shared contracts](SHARED_CONTRACTS.md) and [acceptance checklist](MASTER_ACCEPTANCE_CHECKLIST.md).

**Võ Minh Khoa (TV1) is UniFlow's Tech Lead and Firebase Foundation owner.** He owns architecture and engineering standards, integration environments, CI/CD and PR quality. He approves changes to shared code and infrastructure. Feature owners own implementation, business validation, tests and delivery evidence in their packages.

| ID | Member | Kotlin package | Confirmed business ownership | GitHub username |
|---|---|---|---|---|
| TV1 | Võ Minh Khoa (24120194) | `feature.academic` | Academic Planner, Academic Events, Deadline | Pending confirmation |
| TV2 | Huỳnh Vĩnh An (24120162) | `feature.learning` | Learning, File/Document, Web Upload | Pending confirmation |
| TV3 | Nguyễn Quốc Nam (24120098) | `feature.project` | Project, Membership, Task | Pending confirmation |
| TV4 | Trương Lê Vũ Hoàng (24120056) | `feature.performance` | Academic Performance, graduation planning, academic reference data | Pending confirmation |
| TV5 | Trần Tiến Đạt (24120284) | `feature.career` | Career, Opportunities, Career event data | Pending confirmation |

## Shared ownership and review

The A02 technical and review assignments below remain the starting point. References to v1.0 apply under [ADR-002](../architecture/ADR-002-shared-foundation-governance.md). Implementation status is tracked separately.

Technical ownership covers path stewardship, design and approvals. Contract ownership covers the source of truth, semantics and producer obligations. Consumers review any change to the data or behavior they rely on. `PROPOSED` assignments are invitations for team confirmation and do not assign implementation work.

| Shared area and paths | Technical owner | Business or contract owner | Required reviewers for an affected change |
|---|---|---|---|
| Core Android and Design System · `core/`, shared resources, Android manifest and Gradle | Khoa | Affected feature owners own their use of shared components | Khoa and affected feature owners |
| Root Navigation · `MainActivity.kt`, `navigation/` | Khoa | Each TV owns destinations and route behavior inside its feature | Khoa and owners of affected routes |
| Auth, Session, Profile · `core/auth/`, session wiring and profile contract | Khoa | A02: implementation owner pending. v1.0 D-101: TV1 owns Auth, Session and Profile implementation | Khoa and affected consumers. Profile changes also require the profile producer once confirmed |
| Firebase configuration · `.firebaserc`, `firebase/firebase.json`, `core/firebase/`, build-variant wiring | Khoa | Feature owners supply service requirements and integration test cases | Khoa and affected SDK/service consumers |
| Firestore Rules and indexes · `firebase/firestore.rules`, `firebase/firestore.indexes.json` | Khoa | Each data producer supplies field and permission rules for its domain | Khoa, affected producers and consumers |
| Storage Rules · `firebase/storage.rules` | Khoa | TV2 for file metadata and personal storage, TV3 for project membership | Khoa, TV2 and affected consumers. TV3 reviews project scope |
| Cloud Functions · `functions/` | Khoa for shared governance and deployments | Function business rules belong to the respective features. A02: shared runtime implementation lead pending. v1.0: TV1 owns shared runtime and deployment. TV3 implements Project/Invite/Role callables | Khoa, function producer and affected consumers |
| CI/CD and PR policy · `.github/`, shared verification scripts | Khoa | Feature owners provide appropriate checks and evidence | Khoa and reviewers affected by the check or policy |
| Shared models and repositories · `core/model/` | Khoa | Respective contract producer in the [contract matrix](CONTRACT_MATRIX.md) | Khoa, producer and affected consumers |
| AI Gateway · `functions/src/ai/` | Khoa | A02 proposal carried forward as v1.0 coordination once the P1 work is activated. TV2 coordinates with TV1/TV3. Feature owners own their AI flows and fallback | Khoa, relevant AI producers and authorized data owners |
| Notification · shared client, scheduling and outbox | Khoa | TV1/Core coordinates Notification under v1.0 D-108 with TV3/TV5 as relevant. Event producers own their notification inputs | Khoa and affected event producers/consumers |

| Cross-feature data | Business or contract ownership | Required consumer review when affected |
|---|---|---|
| Course/Semester | TV4 owns the academic domain. v1.0 D-102 identifies TV4 as canonical producer. A06 still confirms mutation fields, lifecycle and compatibility | TV1, TV2, TV3 |
| Academic Events/Deadline | TV1 owns the domain. Physical Deadline schema and shared event shapes are **PROPOSED** | Calendar, Dashboard and Reminder consumers, including TV3/TV5 for linked events |
| Availability | TV1 provides the contract to TV3. Consent, revocation and fallback policy are **PROPOSED** | TV3 |
| File/Document | TV2 owns file and Web Upload lifecycle. Project scope is **PROPOSED** with TV3 | TV3, TV4, TV5 |
| Project/Membership/Task | TV3 owns project data, role rules and task behavior | TV1/TV5 for summaries and linked events, TV2 for project files |
| Academic Summary | TV4 owns the derived academic data under D-102 | TV5 and TV1 when the shared contract changes |
| Career/Linked Event | TV5 owns application and opportunity data and its emitted events. TV1 owns Calendar aggregation. Shared update/delete/opt-in behavior is **PROPOSED** | TV1 and TV5, plus TV3 for project event integration when affected |

Project Storage changes require TV2, TV3 and TV1 review. An independent peer is required under the Git workflow.

See [review rules](GIT_WORKFLOW.md) for mixed-scope changes and [open decisions](../architecture/DECISIONS.md) for pending assignments. The GitHub handles for all five members still need confirmation. The repository currently has a comment-only [CODEOWNERS](../../.github/CODEOWNERS).

## Trách nhiệm bàn giao

Producer phải cung cấp schema, sample data, interface/DTO, permission model, error semantics, lifecycle/idempotency, Fake/fixture, tests và migration plan.

Consumer phải dùng stable IDs, không tạo bản sao source of truth, xử lý Loading/Empty/Unknown/Error đúng contract và không dùng Fake trong production wiring.

## Vai trò Tech Lead

Tech Lead kiểm soát kiến trúc và chất lượng shared. Feature owner vẫn phải triển khai nghiệp vụ của mình. TV1 không có trách nhiệm viết thay toàn bộ File, Project, Performance hoặc Career implementation.

## Phạm vi trách nhiệm hiện hành (Kế hoạch V2 — 25 nghiệp vụ)

Mỗi thành viên phụ trách đúng **5 nghiệp vụ cốt lõi** (tổng cộng 25 nghiệp vụ `01–25`). Xem [bảng phân công](../../index.html#scope-update), [scope đã chốt](../UNIFLOW_SCOPE.md) và [SCHEMA_V2.md](../schema/SCHEMA_V2.md).

- **TV1 (`01–05`, `feature.academic`):** điều phối Foundation chung (`core/auth`, `core/firebase`, `core/designsystem`, `RootNavGraph`), contract liên kết lịch/deadline (`AcademicEvent` / `FreeBusy`). Không dùng Generative AI.
- **TV2 (`06–10`, `feature.learning`):** sở hữu `FileRepository`, Web Upload tĩnh trên Firebase Hosting, tài liệu private Supabase Storage, và AI học tập (`08`, `09`).
- **TV3 (`11–15`, `feature.project`):** sở hữu không gian đồ án nhóm, ma trận quyền Owner/Leader/Member/Reviewer, Kanban/nghiệm thu, chuyển đổi callable sang Supabase Edge, và AI phân tích đề/biên bản (`11`, `15`).
- **TV4 (`16–20`, `feature.performance`):** sở hữu `Course`/`Semester` dùng chung, `AcademicSummary` (GPA/tín chỉ/rèn luyện), degree audit, report builder, và AI chỉ cho trích xuất PDF/ảnh chương trình đào tạo (`17`).
- **TV5 (`21–25`, `feature.career`):** sở hữu nguồn cơ hội, bộ máy eligibility rule-based, application lifecycle và CV/portfolio minh chứng. Không dùng Generative AI ở bản đầu.

Mọi thay đổi liên phân hệ cần sự đồng thuận của producer, consumer và trưởng nhóm. Các thành viên có thể đề xuất phương án cải tiến (nêu rõ nhu cầu, lợi ích, phạm vi, tính khả thi và ảnh hưởng dữ liệu/tiến độ/phân hệ liên quan). Sau khi thống nhất phải cập nhật kế hoạch và contract chung.

## Bộ tài liệu Foundation Handoff chuẩn hóa (F7)

Mọi thành viên bắt buộc đối chiếu bộ 8 tài liệu chuẩn trước khi mở PR nghiệp vụ F8:

1. [TEAM_SETUP.md](TEAM_SETUP.md) — Cài đặt toolchain, Emulator local và quy trình PR.
2. [ENVIRONMENT_MATRIX.md](ENVIRONMENT_MATRIX.md) — Ma trận Mock / Local Emulator / Hosted Staging / Release.
3. [SHARED_CONTRACTS.md](SHARED_CONTRACTS.md) - Draft contracts and required producer/consumer sign-off; not frozen.
4. [FIREBASE_RULES_GUIDE.md](FIREBASE_RULES_GUIDE.md) — Bản đồ Security Rules, kiểm thử Emulator và rollback.
5. [EDGE_API_CONTRACT.md](EDGE_API_CONTRACT.md) — Hợp đồng `files-api` và danh sách scope chưa hỗ trợ.
6. [TEAM_OWNERSHIP.md](TEAM_OWNERSHIP.md) — Ma trận quyền sở hữu và reviewer bắt buộc (tài liệu này).
7. [CLOUD_DEPLOYMENT_RUNBOOK.md](CLOUD_DEPLOYMENT_RUNBOOK.md) — Deployment Manifest, IAM tối thiểu và kiểm thử Hosted F6.
8. [MASTER_ACCEPTANCE_CHECKLIST.md](MASTER_ACCEPTANCE_CHECKLIST.md) — Tiêu chí nghiệm thu F0–F7 và bàn giao F8.
