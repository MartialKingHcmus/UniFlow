# ADR-002 — Shared Foundation, Data Ownership and Integration Governance

- **Trạng thái:** `DECIDED_V1` — Tech Lead ban hành; có hiệu lực trong repository sau khi governance PR được merge.
- **Người quyết định:** TV1 — Tech Lead.
- **Ngày:** 14/12/2026.

## 1. Bối cảnh

Năm feature packages cùng sử dụng Auth, Course/Semester, Events, Documents, Project summaries, Academic summaries, Availability, Linked Events và Notifications. Nếu mỗi feature tự định nghĩa schema hoặc truy cập implementation feature khác, hệ thống sẽ có nhiều nguồn dữ liệu, circular dependency và khó kiểm soát quyền.

## 2. Quyết định

### 2.1 Single Source of Truth

| Miền dữ liệu | Owner |
|---|---|
| Auth, Session, Profile và shared infrastructure | TV1 |
| Academic Events, Timetable, Deadline, Availability | TV1 |
| Course, Semester, Course Attempts, Academic Summary | TV4 |
| Document/File và Web Upload | TV2 |
| Project, Membership, Task, Meeting | TV3 |
| Career Profile, Opportunity, Application, Portfolio | TV5 |
| Calendar aggregation và Notification coordination | TV1/Core |

### 2.2 Firebase architecture

- Firebase SDK dùng cho CRUD/upload thông thường khi Rules cho phép.
- Callable Functions dùng cho thao tác đặc quyền, multi-document atomicity hoặc role validation.
- Scheduled Functions dùng cho polling, cleanup và notification jobs sau khi có idempotency/authorization.
- HTTPS Function chỉ dùng cho webhook P2 có signature validation và replay protection.
- `functions/` là backend triển khai chính thức.
- Express prototype trong `backend/` không nằm trong deployment path.

### 2.3 Shared Core

Core cung cấp Auth/Session, Firebase services, shared DTO/contracts, repository interfaces, Design System, Navigation conventions, shared error semantics và Notification infrastructure khi được triển khai. Core không chứa business logic riêng của feature.

### 2.4 Contract-first integration

Producer phải công bố canonical path, stable ID, field semantics, UID ownership, permission, lifecycle, retry/idempotency, errors, fake/fixture, tests và migration plan trước khi consumer tích hợp thật.

### 2.5 Environment

- Local debug dùng Firebase Emulator với `demo-uniflow`.
- Cloud Integration chỉ dùng sau khi Tech Lead xác minh quyền, Auth providers, Firestore, Storage, region, billing và deployed Rules/Functions.
- Release chỉ dùng cấu hình Cloud được phê duyệt.
- Không đưa credential hoặc Firebase config riêng môi trường vào Git.

### 2.6 Security

Default deny; UID lấy từ Firebase Auth; personal data owner-scoped; project data membership/role-scoped; callable phải authorize resource; AI secrets chỉ ở server; Rules changes có positive và negative Emulator tests.

### 2.7 Feature completion

Không coi feature hoàn thành chỉ vì có UI hoặc Fake Repository. Phải có tương tác, xử lý, persistence theo yêu cầu, quyền đúng, test và evidence.

## 3. Schema decisions v1.0

1. TV4 là canonical producer cho Course/Semester và Academic Summary.
2. Deadline mới lưu tại `users/{uid}/deadlines/{deadlineId}`; Calendar aggregate từ Deadline và Events.
3. `CLASS` tiếp tục dùng `users/{uid}/events/{eventId}` và giữ recurrence fields từ implementation đã kiểm tra trên nhánh TV1. Rules của baseline develop vẫn kiểm tra interval.
4. Personal documents giữ dưới `users/{uid}/documents/{documentId}`.
5. Project documents dùng `projects/{projectId}/documents/{documentId}`; project upload chưa mở trước khi Rules/Storage authorization đạt.
6. Linked Event là projection, không duplicate source records.
7. Availability cần opt-in; thiếu consent/data phải trả `UNKNOWN`.
8. Notification record do server tạo; client chỉ được update `readAt` sau khi Rules được kiểm thử.

Các quyết định này mô tả schema đích. Migration và Rules phải được thực hiện bằng PR riêng.

## 4. Ngoài phạm vi

Không thay đổi Baseline v3.1; không đổi Android framework; không tách app module; không thêm Express backend; không triển khai AI Gateway hoàn chỉnh, crawler, Meet API production, payment hoặc Cloud deployment khi chưa xác minh project.

## 5. Hệ quả

Nhóm có chuẩn chung để code song song. Đổi lại, thay đổi shared cần Tech Lead và producer/consumer review; feature có thể tiếp tục dùng Fake cho đến khi contract/Rules sẵn sàng.
