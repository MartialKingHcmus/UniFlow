# Firestore Schema Index — UniFlow v1.0

> **Tài liệu tham chiếu baseline v0 (lịch sử).** Chuẩn triển khai hiện hành cho 25 nghiệp vụ (`01–25`) nằm duy nhất tại **[SCHEMA_V2.md](SCHEMA_V2.md)**. Đối chiếu thêm [contract liên phân hệ](../UNIFLOW_PLAN_CURRENT.html#contracts) và [vòng đời metadata & Supabase private Storage](../UNIFLOW_ENGINEERING_V2.html#storage-lifecycle).

Đây là schema đích và quy ước dữ liệu. Phân biệt:
- **Current:** path/field có trong schema hoặc Rules snapshot.
- **Target v1.0:** quyết định mới của Tech Lead, chưa triển khai.
- **Legacy:** dữ liệu cũ cần tiếp tục đọc trong compatibility window.
- **Blocked:** chưa mở quyền hoặc chưa đủ test.

> **Snapshot và đích.** Cây dưới đây mô tả cả các path đích. Mục Profile là tài liệu user dự kiến tại `users/{uid}`, hiện Rules deny. Với Rules/adapter theo SHA, xem [đối chiếu 12 contract](../reports/REPOSITORY_CONSISTENCY_AUDIT.md#d-kiểm-toán-data-contract), [Events legacy](academic-events.md), CLASS trên TV1 `d77bbf0:docs/schema/timetable-class-events.md` và [Notification legacy](notifications.md).

## 1. Schema files

| File | Domain | Owner |
|---|---|---|
| `conventions.md` | Quy ước chung | TV1 |
| `courses-and-semesters.md` | Semester, Course, Course Attempts | TV4 |
| `events-and-deadlines.md` | Timetable, Event, Deadline | TV1 |
| `documents.md` | Personal/Project Documents, Storage | TV2; TV3 cho project access |
| `projects-and-tasks.md` | Project, Membership, Task, Meeting | TV3 |
| `academic-performance.md` | Academic Summary | TV4 |
| `career-and-opportunities.md` | Opportunity, Application, Career | TV5 |
| `availability-linked-events-notifications.md` | Availability, Linked Event, Notification | TV1 + producers |
| `MIGRATION_PLAN.md` | Chuyển schema hiện tại sang target | TV1 + domain owners |

## 2. Collection overview

```text
users/{uid}                               # profile target document
├── semesters/{semesterId}
├── courses/{courseId}
├── courseAttempts/{attemptId}
├── events/{eventId}
├── deadlines/{deadlineId}                 # target v1.0
├── documents/{documentId}                 # personal files
├── applications/{applicationId}
├── notifications/{notificationId}
└── sharingPreferences/{preferenceId}      # target v1.0

projects/{projectId}
├── members/{uid}
├── tasks/{taskId}
├── documents/{documentId}                 # target v1.0
├── meetings/{meetingId}                   # proposed
└── meetingMinutes/{meetingId}             # proposed

opportunities/{opportunityId}
```

### Quyền tại baseline develop

| Path | Owner | Read | Write | Consumer |
|---|---|---|---|---|
| `users/{uid}/semesters/{id}`, `courses/{id}`, `courseAttempts/{id}` | TV4 Hoàng | Owner | Owner | TV1/2/3 |
| `users/{uid}/events/{id}` | TV1 Khoa | Owner | Owner | TV3/5 through contracts |
| `users/{uid}/documents/{id}` | TV2 An | Owner | Owner | TV3/4/5 |
| `projects/{id}`, `projects/{id}/members/{uid}`, `projects/{id}/tasks/{id}` | TV3 Nam | Member | Server only for now | TV1/5 |
| `projects/{id}/meetings/{meetingId}`, `projects/{id}/meetingMinutes/{meetingId}` (proposed) | TV3 Nam | Project members | Server after Owner/Leader check | TV3. TV1 receives confirmed meeting times only |
| `opportunities/{id}` | TV5 Đạt | Public if APPROVED | Server only | TV1/5 |
| `users/{uid}/applications/{id}` | TV5 Đạt | Owner | Owner | TV5 |
| `users/{uid}/notifications/{id}` | Core pending owner | Owner | Client deny; server dispatch pending | All |

Current rules are **partial**: project and public writes are blocked until role tests pass. Personal paths are explicit, notifications are read-only for owners, and unknown collections are denied. Rules do not yet validate every field of each member-owned collection. See [conventions](conventions.md) and each domain file. No composite indexes are declared until a real query requires one.

## 3. Quy tắc

- Schema docs không tự cấp quyền. Firestore/Storage Rules mới là enforcement.
- Path được mô tả không có nghĩa Rules đã cho phép.
- Target path phải có Rules tests trước khi dùng dữ liệu thật.
- Không tạo indexes trước khi có query thực tế; ghi index requirement trong PR.
- Không lưu binary/Base64 hoặc credential trong Firestore.
