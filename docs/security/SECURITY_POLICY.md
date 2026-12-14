# UniFlow Security Policy

- **Security/Rules owner:** TV1 — Tech Lead.
- **Domain policy owners:** TV2–TV5 theo miền dữ liệu.
- **Nguyên tắc:** Default Deny, Least Privilege, Verify Every Resource.

## 1. Identity

- Firebase Auth là identity provider duy nhất.
- UID là owner key; không dùng email để cấp quyền.
- Client không được tự khai UID/role để vượt quyền.
- Cloud Functions lấy UID từ `request.auth.uid`.
- Không lưu password, refresh token hoặc service-account credential trong Firestore/Git.

## 2. Data classification

| Loại | Ví dụ | Quyền mặc định |
|---|---|---|
| Personal | Timetable, Deadline, Course Attempts, Application, Profile | Owner UID |
| Project shared | Project, Task, Meeting, Project Document | Active member theo role |
| Public approved | Opportunity | Read khi APPROVED |
| Server-managed | Notification, privileged mutations, sync state | Server write |
| Derived/private | Academic Summary, Availability | Owner hoặc opt-in scope |

## 3. Firestore Rules baseline — repository root snapshot

| Path | Hiện trạng | Chính sách |
|---|---|---|
| `/users/{uid}` | Read/write false | Profile chưa mở; cần schema + owner validation |
| `semesters`, `courses`, `courseAttempts` | Owner read/write | Giữ; tăng field validation khi cần |
| `events` | Owner read/delete; create/update qua `validEvent` | Giữ CLASS validation; temporal schema mới qua PR |
| `documents`, `applications` | Owner read/write | Tăng cường field validation/status transitions |
| `notifications` | Owner read; client write false | Server-create; readAt-only update sau tests |
| `projects` và subcollections | Member read; write false | Giữ deny đến khi role rules/callables đạt |
| `opportunities` | Read khi `status == APPROVED`; write false | Giữ |
| Unknown paths | Deny | Giữ |

Không copy đè Rules root bằng bản worktree A02 đơn giản hơn; root có `validClassEvent` và validation Timetable.

## 4. Storage Rules baseline

| Path | Hiện trạng | Chính sách |
|---|---|---|
| `users/{uid}/documents/{documentId}/{fileName}` | Owner read/delete; create/update owner-only; size <20 MiB | Giữ giới hạn, bổ sung MIME/type validation |
| `projects/{projectId}/...` | Member read; write false | Không mở project upload trước A05 |
| Unknown path | Deny | Giữ |

Storage snapshot chưa chứng minh MIME validation hoặc project role-specific write. Đây là gap, không phải feature đã hoàn thành.

## 5. Project authorization

- Active membership là điều kiện tối thiểu để đọc project.
- OWNER/LEADER/MEMBER có quyền khác nhau.
- Không cho phép self-promotion.
- Create project phải tạo owner membership cùng transaction.
- Invite/respond/revoke/role change là privileged operations.
- Member revoked mất quyền Firestore và Storage.
- Task update của MEMBER giới hạn vào task được giao và field tiến độ được phép.
- Không dùng `allow write: if member(projectId)` cho toàn bộ project.

## 6. Cloud Functions security

Mọi callable phải:
1. Require authentication.
2. Validate payload/type/length.
3. Lấy UID từ Auth context.
4. Authorize resource/project membership/role.
5. Validate state transition.
6. Dùng transaction khi nhiều document cần nhất quán.
7. Có idempotency cho thao tác retry được.
8. Không trả private fields không cần thiết.
9. Log an toàn, không chứa token/file content.
10. Có test unauthenticated, unauthorized, invalid input và success.

Các callable trong `functions/src/index.ts` hiện là contract placeholders trả `UNIMPLEMENTED`; scheduled functions và webhook cũng chưa phải production implementation. Không mô tả Functions backend là hoàn thành.

## 7. File security

- Không lưu binary/Base64 trong Firestore.
- Kiểm tra file size và MIME type.
- Không tin metadata do client gửi nếu chưa validate.
- Không expose permanent download token công khai.
- Project Storage access phải kiểm tra active membership.
- Delete/revoke xử lý cả metadata và object.
- Không ghi document contents vào logs hoặc notification payload.

## 8. Availability và Academic Summary consent

- Availability chỉ chia sẻ BusyInterval.
- Không chia sẻ course title, room hoặc event details.
- Thiếu consent/incomplete data → UNKNOWN.
- Academic Summary chỉ chia sẻ field tối thiểu theo opt-in.
- Revoke consent có hiệu lực cho request mới.

## 9. Secrets và configuration

- Không commit `google-services.json` riêng môi trường, service account, API key hoặc `.env` chứa secret.
- AI API key chỉ ở server qua secret management được phê duyệt.
- Không ghi token vào log.
- Chỉ deploy với explicit project ID và authorization của Tech Lead.
- Không dùng credential local Emulator trong Cloud.

## 10. Environment security

- Local Emulator: `demo-uniflow`, dữ liệu giả, không Cloud billing.
- Integration Cloud: chỉ Tech Lead/người được cấp quyền; project và deployed Rules phải được xác minh.
- Release: chỉ dùng cấu hình được phê duyệt; không phân phối APK Cloud-connected khi chưa xác minh.
- Rules Emulator pass không chứng minh Cloud Rules đã deploy đúng.

## 11. Rules change checklist

- [ ] Domain owner mô tả permission.
- [ ] Có schema/field validation.
- [ ] Có positive tests.
- [ ] Có negative tests: unauthenticated, foreign UID, wrong role, revoked member.
- [ ] Có test legacy records nếu schema đổi.
- [ ] Có test Storage path tương ứng.
- [ ] Tech Lead review.
- [ ] Có rollback plan.
- [ ] Deployment được Tech Lead cho phép và ghi project/commit.

## 12. Verification status

Báo cáo A01/A03 ghi nhận Rules tests chạy trên Emulator; Cloud dev và multi-device Cloud chưa được xác minh. A03 ghi nhận instrumentation từng gặp ANR lúc cold boot rồi pass khi AVD ổn định. Những kết quả này không thay thế test lại trên commit mới.
