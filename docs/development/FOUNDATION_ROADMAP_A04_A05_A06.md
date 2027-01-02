# Shared Foundation Roadmap — A04, A05, A06

- **Program owner:** TV1 — Tech Lead.
- **Ngày lập:** 14/12/2026.
- **Mục tiêu:** Đưa Shared Foundation từ local readiness sang contract- and security-ready integration.

## 1. Trạng thái đầu vào

Theo báo cáo 13/12:
- A01: `A01_COMPLETE_WITH_BLOCKERS`.
- A02: `A02_COMPLETE_WITH_PENDING_DECISIONS`.
- A03: `A03_LOCAL_ENVIRONMENT_READY`.
- R0 Ownership/Architecture: PARTIAL.
- R1 Contracts: PARTIAL.
- R2 Data/cache/security: PARTIAL.
- R3 Integration/CI: PARTIAL.
- R4 Cloud/multi-device: BLOCKED.

A04 đã được mô tả nhưng chưa triển khai. A06 là Cross-feature Contract Review, còn ở trạng thái đề xuất. A05 chưa được định nghĩa thành work package độc lập trong báo cáo 13/12; v1.0 định nghĩa A05 là Security & Rules Readiness để xử lý R2.

## 2. Dependency-aware execution

A04 có thể chạy song song với việc chốt A06. A05 chỉ triển khai Rules/permissions sau khi contract A06 ổn định.

```text
A04 Session & Core wiring ───────────────────────────────┐
                                                          ├──> Integration readiness
A06 Contract Lock ───────> A05 Security & Rules ───────────┘
```

A04 và A06 có thể khởi động song song; A05 không được mở quyền trước khi schema/role/ownership được chốt.

## 3. A04 — Auth, Session and Shared Core Wiring

**Owner:** TV1. **Contributors:** TV2–TV5 cung cấp consumer scenarios/tests.

**Current status:** Chưa triển khai đầy đủ theo báo cáo 13/12.

### Scope
- Auth state source.
- SessionManager/SessionCoordinator.
- UID-scoped state và listener lifecycle.
- Cancellation handling.
- Navigation reset khi logout/account switch.
- Profile contract và owner-only access.
- Session-aware repository wiring.

### Tasks
1. Rà `FirebaseServices`, `AuthRepository`, `MainActivity`, Root Navigation.
2. Chuẩn hóa session state; phân biệt SignedOut với network/service failure.
3. Tạo session scope theo UID.
4. Cancel ViewModel/listener/coroutine khi UID đổi.
5. Clear cache và back stack của UID cũ.
6. Kiểm tra repository không dùng UID stale.
7. Chốt minimal Profile schema và Rules request.
8. Thực hiện tests S-01 đến S-10 trong `SESSION_ARCHITECTURE.md`.

### Deliverables
- Session implementation.
- Auth/Session repository tests.
- A/B account switch evidence.
- Profile schema/Rules proposal.
- Completion report gắn commit SHA và environment.

### Acceptance
- A → logout → B không lộ dữ liệu A.
- Listener/state A bị hủy.
- Auth/network failure không bị hiểu nhầm là logout.
- Session restoration hoạt động.
- Navigation không giữ back stack UID cũ.
- Cancellation không bị biến thành UI error.

## 4. A05 — Security and Firebase Rules Readiness

**Owner:** TV1. **Domain contributors:** TV2 File, TV3 Project, TV4 Academic, TV5 Career, TV1 Auth/Academic.

**Current status:** Work package mới được định nghĩa trong v1.0; chưa nghiệm thu.

### Dependency
A05 phụ thuộc contract/schema/role được chốt trong A06. Không mở write trước khi có field allowlist và negative tests.

### Scope
- Firestore Rules alignment.
- Storage Rules alignment.
- User Profile owner access.
- Course/Semester validation.
- Events/Deadlines validation.
- Personal Document validation.
- Project role authorization.
- Project Storage membership/revocation.
- Opportunity public-read policy.
- Notification readAt-only update.
- Callable authorization/idempotency.

### Tasks
1. Inventory Rules root và paths thực tế.
2. Giữ `validClassEvent` và validation hiện hữu.
3. Viết Rules theo từng collection; default deny.
4. Thêm Profile owner-only Rules.
5. Thêm Deadline Rules theo target schema.
6. Tăng cường Document/Application validation.
7. Thiết kế Project OWNER/LEADER/MEMBER permissions.
8. Kiểm thử member revocation trên Firestore và Storage.
9. Giới hạn Notification client mutation vào `readAt`.
10. Rà Callable Functions; placeholder `UNIMPLEMENTED` không phải production.
11. Chạy positive/negative tests.
12. Chỉ deploy khi Cloud project được xác minh và Tech Lead phê duyệt.

### Deliverables
- Firestore Rules PR.
- Storage Rules PR.
- Emulator test evidence.
- Authorization matrix.
- Deployment/rollback record nếu có Cloud deployment.

### Acceptance
- Owner allowed; foreign UID denied.
- Unauthenticated denied.
- Wrong role/revoked member denied.
- Invalid schema/state transition denied.
- Project Storage access bị thu hồi đúng khi membership revoke.
- Unknown path default deny.
- Test chạy trên đúng commit.

## 5. A06 — Cross-feature Contract Review and Lock

**Owner:** TV1 điều phối. **Producer owners:** TV1–TV5 theo domain.

**Current status:** Được đề xuất trong A02; chưa phải physical schema approval/implementation.

### Scope
1. Course/Semester/Course Attempts.
2. Academic Events/Deadline.
3. Personal/Project Documents.
4. Project/Membership/Task.
5. Academic Summary.
6. Availability.
7. Linked Event.
8. Notification.

### Tasks
1. Xác định canonical path và source of truth.
2. Chốt DTO, stable IDs và field semantics.
3. Chốt required/optional/null.
4. Chốt temporal model/timezone.
5. Chốt producer/consumer và permission.
6. Chốt create/update/delete lifecycle.
7. Chốt retry/idempotency.
8. Chốt Fake behavior và error semantics.
9. Chốt indexes từ query thực tế.
10. Viết migration plan cho Deadline và Project Documents.
11. Cập nhật SharedContracts/SharedRepositories qua PR riêng.
12. Ghi nhận consumer acceptance.

### Deliverables
- Updated schema docs.
- Contract Matrix.
- DTO/interface definitions.
- Fake/fixture update.
- Consumer tests.
- Migration plans.
- Decision register update.

### Acceptance
- Mỗi data domain có một owner.
- Không duplicate source of truth.
- Consumer dùng stable IDs.
- Missing/empty/unknown/error phân biệt rõ.
- Producer/consumer review hoàn tất.
- Breaking changes có compatibility/rollback plan.
- Không có feature-to-feature implementation import.

## 6. Phân công

| Thành viên | A04 | A05 | A06 |
|---|---|---|---|
| TV1 | Lead | Lead Rules/security | Coordinator; Events/Deadline/Auth |
| TV2 | Consumer test | File/Storage rules | Document/File contract |
| TV3 | Consumer test | Project roles/authorization | Project/Membership/Task |
| TV4 | Consumer test | Course/Academic Rules | Course/Semester/Academic Summary |
| TV5 | Consumer test | Career/Opportunity Rules | Career/Linked Event |

## 7. Không chuyển sang integration thật khi

- A04 chưa có session isolation evidence.
- A06 contract của domain liên quan chưa chốt.
- A05 Rules chưa có positive/negative tests.
- Cloud dev chưa xác minh mà task yêu cầu Cloud.

Trong thời gian chờ, feature owners có thể tiếp tục UI/domain logic với Fake/fixture, nhưng Fake phải tách khỏi production wiring. Không mở Rules rộng để unblock demo.

## 8. Báo cáo hoàn thành

Mỗi work package ghi status, commit SHA, environment, commands/tests, pass/fail/logs, known limitations, reviewer và rollback/next actions. Không đánh dấu hoàn thành chỉ vì đã tạo file/interface.
