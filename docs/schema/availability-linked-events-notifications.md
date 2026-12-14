# Shared Read Models — Availability, Linked Events and Notifications

## 1. Availability — TV1 producer, TV3 consumer

Availability được tính từ lịch do TV1 sở hữu.

### Consent

Target path: `users/{uid}/sharingPreferences/availability`

Fields:
- `enabled: boolean`.
- `updatedAt: Timestamp`.

Chỉ owner đổi consent. Revoke có hiệu lực cho request mới.

### Response contract

```text
Availability
- intervals: List<BusyInterval>
- complete: Boolean
- consented: Boolean
```

`BusyInterval`: `startEpochMs`, `endEpochMs`, yêu cầu `startEpochMs < endEpochMs`.

Semantics:
- `consented=false` → UNKNOWN.
- `complete=false` → UNKNOWN.
- Permission denied → không trả dữ liệu.
- Không gửi course title, room, event title hoặc deadline description.
- Chỉ trả khoảng bận/rảnh trong range yêu cầu.

## 2. Linked Event — source producer, TV1 Calendar consumer

Linked Event là projection/read model, không phải source-of-truth collection.

Mỗi item cần:
- `sourceType`, `sourceId`.
- `title`/label tối thiểu.
- `temporalKind` và temporal fields tương ứng.
- `timezone`.
- `syncEnabled`/consent theo source contract.

Quy tắc:
- Source pair là identity ổn định.
- Không tạo duplicate khi observe/reload.
- Update source cập nhật projection.
- Delete source hoặc disable sync loại projection.
- Calendar không sửa dữ liệu gốc; mở màn hình nguồn.
- Project meeting chỉ hiển thị khi user còn active membership.
- Date-only values không convert thành UTC instant tùy tiện.

Model Kotlin hiện tại chỉ có `sourceType`, `sourceId`, `atEpochMs`; chưa đủ target contract.

## 3. Notifications — TV1/Core coordinator

**Path:** `users/{uid}/notifications/{notificationId}`

Target fields:
- `type: string`.
- `entityId: string`.
- `eventId: string` — stable dedup identity.
- `createdAt: Timestamp`.
- `readAt: Timestamp|null`.
- `title: string` — ngắn, không nhạy cảm.
- `body: string|null` — không chứa grades/private document content.

Permission:
- Server tạo notification.
- Owner đọc notification của mình.
- Client chỉ update `readAt` sau khi Rules allowlist được kiểm thử.
- Client không tự tạo/sửa notification payload.
- Deep link kiểm tra lại session và resource permission.

FCM chỉ là transport/hint. Firestore record là dữ liệu bền vững. Scheduled dispatch hiện là stub, chưa bật production.

## 4. Deduplication

`eventId`/dedupe key xác định cùng một notification qua retry. Server dùng transaction hoặc deterministic document ID. Không tạo notification nếu source không còn hợp lệ hoặc user không còn quyền.
