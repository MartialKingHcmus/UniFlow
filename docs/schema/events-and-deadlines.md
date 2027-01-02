# TV1 — Timetable, Academic Events and Deadlines

- **Owner:** TV1.
- **Consumers:** Calendar/Dashboard/Reminder; TV3 Availability; TV5/TV3 Linked Event integration.
- **Trạng thái:** Events path có trên develop. CLASS recurrence được kiểm tra trên nhánh TV1. Deadline collection là đích v1.0 cần migration.

## 1. Timetable CLASS — giữ nguyên cấu trúc đã kiểm tra

**Path:** `users/{uid}/events/{eventId}`

`F1.02` lưu mỗi ca học lặp hoặc một lần dưới `type: CLASS`; không tạo collection Course riêng trong TV1.

Base fields:
- `type: CLASS`
- `title: string`
- `startAt: Timestamp`
- `endAt: Timestamp`
- `timezone: IANA string`

`startAt`/`endAt` mô tả occurrence đầu tiên theo timezone thiết bị khi lưu ca.

CLASS fields:
| Field | Type | Semantics |
|---|---|---|
| `sourceType` | string | `TIMETABLE` |
| `sourceId` | string | Stable source ID; hiện dùng eventId |
| `semesterId` | string | ID do TV4 cung cấp |
| `courseId` | string | ID do TV4 cung cấp |
| `weekday` | int 1..7 | Monday = 1 |
| `startMinute` | int 0..1439 | Phút bắt đầu |
| `endMinute` | int 1..1440 | Phút kết thúc, lớn hơn startMinute |
| `room` | string | Phòng học |
| `effectiveFrom` | `YYYY-MM-DD` | Ngày hiệu lực đầu |
| `effectiveUntil` | `YYYY-MM-DD` | Ngày hiệu lực cuối |
| `repeatsWeekly` | boolean | Lặp hàng tuần |

Ca một lần có `effectiveFrom == effectiveUntil`. Occurrence hàng tuần được suy ra từ weekday/effective range, không tạo document cho từng tuần.

Validation:
- Client kiểm tra ngày, recurrence, interval và overlap.
- Firestore Rules trên TV1 `d77bbf0` kiểm tra owner, required fields, numeric bounds và `startAt < endAt`. Develop `969a91a` kiểm tra interval, chưa có validator CLASS riêng.
- Kiểm tra trùng ở client không đảm bảo chống race giữa hai thiết bị.
- Tích hợp validation CLASS bằng PR Rules riêng và giữ compatibility của bản ghi TV1.

## 2. Academic Events — target v1.0

**Path:** `users/{uid}/events/{eventId}`

Event types mới: `CLASS`, `EXAM`, `MEETING`, `OPPORTUNITY`. `DEADLINE` là legacy type; không tạo Deadline mới trong Events sau migration.

Mọi event có `type`, `title`, `temporalKind`, `timezone`, `createdAt`, `updatedAt`.

Temporal model:
| `temporalKind` | Required temporal fields | Ý nghĩa |
|---|---|---|
| `INTERVAL` | `startAt`, `endAt`, `timezone` | Có bắt đầu/kết thúc |
| `INSTANT` | `at`, `timezone` | Một thời điểm |
| `DATE_ONLY` | `date`, `timezone` | Một ngày lịch, không có giờ |

Optional: `courseId`, `semesterId`, `sourceType`, `sourceId`, `description`.

`CLASS` luôn là `INTERVAL` và giữ toàn bộ recurrence fields ở mục 1.

Legacy event không có `temporalKind` nhưng có `startAt/endAt` được đọc như `INTERVAL` trong compatibility window. Rules mới phải hỗ trợ legacy read nhưng chỉ cho phép create theo schema mới sau khi migration được kiểm thử.

## 3. Deadline — target v1.0

**Path:** `users/{uid}/deadlines/{deadlineId}`

| Field | Type | Required |
|---|---|---:|
| `title` | string | Có |
| `description` | string/null | Không |
| `dueAt` | Timestamp | Có nếu có giờ |
| `dueDate` | `YYYY-MM-DD` | Có nếu chỉ có ngày |
| `timezone` | IANA string | Có |
| `priority` | `LOW/MEDIUM/HIGH` | Có |
| `completed` | boolean | Có |
| `courseId` | string/null | Không |
| `semesterId` | string/null | Không |
| `requestId` | string | Có |
| `createdAt` | Timestamp | Có |
| `updatedAt` | Timestamp | Có |

Chỉ một trong `dueAt` hoặc `dueDate` được có giá trị. `requestId` hoặc document ID ổn định phải được tái sử dụng khi retry. Course/Semester reference phải thuộc cùng UID.

## 4. Calendar aggregation

Calendar là read/aggregation layer, không phải source of truth. Nguồn gồm Events, Deadlines và Linked Events được người dùng cho phép hiển thị.

Calendar không ghi bản sao Deadline/Application vào Events. Mỗi item giữ `sourceType/sourceId` để mở đúng màn hình nguồn và chống duplicate.

## 5. Migration từ legacy Deadline

1. Inventory legacy `type=DEADLINE` events.
2. Mapping `startAt/endAt` sang `dueAt` hoặc `dueDate`; không suy đoán nếu thiếu dữ liệu.
3. Dry-run migration script idempotent.
4. Deploy Rules tương thích đọc legacy và ghi collection mới.
5. Chuyển client create/update sang `deadlines`.
6. Verify Calendar, Dashboard, Reminder.
7. Chỉ dừng legacy read khi không còn consumer cần hỗ trợ.

Không xóa dữ liệu nguồn trước khi xác nhận rollback.
