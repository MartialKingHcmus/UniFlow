# TV3 — Projects, Membership, Tasks and Meetings

- **Owner:** TV3.
- **Technical/Rules owner:** TV1.
- **Project file coordination:** TV2 + TV3.
- **Trạng thái:** Read schema hiện có; write authorization đang bị chặn và cần A05.

## 1. Project

**Path:** `projects/{projectId}`

Required: `ownerUid:string`, `title:string`, `createdAt:Timestamp`. Optional/current: `courseId:string|null`, `deadlineAt:Timestamp|null`.

Target additions cần xác nhận trong implementation PR:
- `status: ACTIVE | ARCHIVED`.
- `updatedAt`.
- `archivedAt`.

Không hard-delete project có documents/tasks tham chiếu nếu chưa xử lý dependent resources.

## 2. Membership

**Path:** `projects/{projectId}/members/{uid}`

Current required: `role: OWNER | LEADER | MEMBER`, `joinedAt:Timestamp`.

Target additions: `status: ACTIVE | REVOKED`, `invitedByUid`, `updatedAt`.

| Role | Quyền đích |
|---|---|
| OWNER | Toàn quyền project; quản lý role và archive |
| LEADER | Quản lý thành viên/task/milestone theo policy |
| MEMBER | Đọc project; cập nhật tiến độ task được giao |

- Owner membership phải tạo cùng thao tác tạo project.
- User không được tự thêm mình làm OWNER.
- Invite/accept/revoke/role change là privileged operations.
- Revoked member mất quyền Firestore và Storage.
- Không dựa vào role cache cũ.

## 3. Task

**Path:** `projects/{projectId}/tasks/{taskId}`

Required: `title:string`, `status`, `createdAt:Timestamp`, `updatedAt:Timestamp`.
`status`: `TODO | IN_PROGRESS | REVIEW | DONE | BLOCKED`.

Optional: `assigneeUid:string|null`, `dueAt:Timestamp|null`, `milestoneId:string|null`, `completedAt:Timestamp|null`.

Example: `{"title":"Implement board","status":"TODO","assigneeUid":"uid-b","dueAt":null}`.

- Overdue là derived state từ `dueAt` và status, không phải Kanban status.
- `assigneeUid` phải là active project member.
- MEMBER chỉ cập nhật field tiến độ của task được giao; không tự đổi title, assignee, dueAt hoặc role.
- OWNER/LEADER quản lý task theo policy.
- Milestone, submission, review và history cần TV3 định nghĩa trước khi triển khai.

## 4. Mutation architecture

- Create project và owner membership: Callable Function/transaction.
- Invite/respond/revoke/role changes: Callable Function.
- Task CRUD có thể dùng Firebase SDK khi Rules có field allowlist và role checks đã test.
- Không mở `allow write` cho mọi member.
- Callable lấy UID từ `request.auth.uid`, authorize role, validate payload, transaction khi cần và idempotency khi retry.

Hiện tại project writes bị chặn trong Rules. Callable exports hiện có là placeholder `UNIMPLEMENTED`; chưa phải Project backend hoạt động.

## Biên bản họp F3.11 — đề xuất

| Path | Proposed fields | Access |
|---|---|---|
| `projects/{projectId}/meetings/{meetingId}` | `title`, `startAt:Timestamp`, `endAt:Timestamp`, `meetUrl:string|null` | Members read. Server checks Owner/Leader for changes, validates the `https://meet.google.com/` URL and requires `startAt < endAt`. |
| `projects/{projectId}/meetingMinutes/{meetingId}` | `topics[]`, `openIssues[]`, `decisions[]`, `actionItems[]`, `approvedByUid`, `publishedAt:Timestamp`, `updatedAt:Timestamp` | One published document per meeting. Members read. Server checks Owner/Leader before reading input references or publishing. |

An action item has `title`, `assigneeUid:string|null` and `dueAt:Timestamp|null`. Verify the assignee is an active member before publishing. Drafts are sent back to the editor and are not published to the shared collection. The server uses Auth UID and server timestamps for approval fields. The default keeps no raw transcript or recording in the project record. Any temporary recording upload for P2 needs separate access rules and automatic deletion. Rules and callables for these paths still need implementation and Emulator verification.
