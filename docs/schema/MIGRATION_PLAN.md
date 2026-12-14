# Schema Migration Plan — v1.0

Đây là kế hoạch chuyển đổi, không phải lệnh chạy migration. Mọi bước phải nằm trong PR code/Rules riêng và có backup/rollback phù hợp.

## 1. Nguyên tắc

- Inventory trước khi migrate.
- Dry-run trước khi ghi.
- Script idempotent.
- Không xóa legacy data trong cùng bước tạo schema mới.
- Đọc được legacy và new records trong compatibility window.
- Không deploy Rules mới trước khi Emulator tests bao phủ cả hai schema.
- Cloud migration chỉ chạy sau khi Tech Lead xác minh project và quyền.

## 2. Deadline: Events → Deadlines

Hiện trạng: `type=DEADLINE` trong `users/{uid}/events/{eventId}`, yêu cầu `startAt/endAt`.

Target: `users/{uid}/deadlines/{deadlineId}` với `dueAt` hoặc `dueDate`.

1. Inventory legacy Deadline events.
2. Phân loại record có thể map chắc chắn; không suy đoán nếu thiếu dữ liệu.
3. Tạo dry-run migration idempotent.
4. Tạo target Deadline với ID ổn định.
5. Verify field mapping và Calendar result.
6. Chuyển client create/update sang collection mới.
7. Tiếp tục đọc legacy trong compatibility window.
8. Chỉ dừng legacy read khi không còn consumer.

Rollback: giữ legacy event; quay client về legacy read-only behavior nếu target có lỗi. Không xóa source trước khi xác nhận.

## 3. Project documents: user path → project path

Hiện trạng: `users/{uid}/documents/{documentId}` có `scope`/`projectId` optional; project Storage write đang bị chặn.

Target: `projects/{projectId}/documents/{documentId}` và Storage `projects/{projectId}/documents/{documentId}/{fileName}`.

1. Inventory docs có `scope=PROJECT` hoặc `projectId != null`.
2. Xác định projectId/uploader.
3. Kiểm tra active membership.
4. Copy object bằng server/admin operation được phê duyệt.
5. Tạo target metadata với stable ID/audit fields.
6. Verify member read, revoked member deny, non-member deny.
7. Chuyển client sang target path.
8. Giữ legacy record trong compatibility period.

Không dùng client-side copy để vượt Rules.

## 4. Events temporalKind

- Legacy record có `startAt/endAt` nhưng chưa có `temporalKind` được đọc như `INTERVAL`.
- Không backfill `INSTANT` hoặc `DATE_ONLY` nếu không đủ dữ liệu.
- Rules mới validate từng temporal variant.
- CLASS giữ required recurrence fields và `validClassEvent`.

## 5. Project roles

- Kiểm tra OWNER membership cho project hiện có.
- Không mở write nếu project không có owner membership hợp lệ.
- Test revoke member và Storage access.
- Không tự cấp quyền mặc định khi thiếu membership record.

## 6. Rollback requirements

Mỗi migration PR ghi project/environment, commit SHA, record count, dry-run output, backup/export reference nếu có, retry/idempotency, rollback steps, người phê duyệt. Không đưa credentials hoặc dữ liệu cá nhân thật vào PR logs.
