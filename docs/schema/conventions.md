# Firestore Data Conventions

> **Schema nền v0 (lịch sử):** Quy ước V2 chuẩn (UTC, `null != 0`, `expectedVersion`, `Idempotency-Key`, không atomic cross-service) xem **[SCHEMA_V2.md](SCHEMA_V2.md)** và [UNIFLOW_ENGINEERING_V2.html](../UNIFLOW_ENGINEERING_V2.html#api-contracts).

## Identity và IDs
- Firebase Auth UID là user identity duy nhất.
- Không dùng email làm document ID hoặc quyền sở hữu.
- Document ID ổn định, không phụ thuộc tên hiển thị.
- Retry phải giữ nguyên ID/idempotency key.
- Không nhận UID tùy ý từ client nếu không xác thực với `request.auth.uid`.

## Types

| Ý nghĩa | Kiểu |
|---|---|
| Instant | Firestore `Timestamp` |
| Date-only | String `YYYY-MM-DD` |
| Timezone | IANA timezone, ví dụ `Asia/Ho_Chi_Minh` |
| Count/credits | Number theo domain contract |
| Enum | UPPERCASE string |
| Unknown | `null` hoặc trạng thái `UNKNOWN` theo contract |

Không thay unknown bằng 0. `earnedCredits` và `gpaCredits` là hai giá trị khác nhau.

## Timestamp
- `createdAt`, `updatedAt`, `publishedAt` dùng server timestamp trong production khi thao tác qua server.
- Client timestamp chỉ dùng trong fixture/local khi được ghi chú.
- Không dùng local timezone để lưu instant.
- Date-only không tự chuyển thành UTC midnight.

## Field conventions
- Field name lowerCamelCase.
- Enum value UPPERCASE.
- Required/optional phải ghi rõ.
- Optional field có thể vắng mặt hoặc null theo contract; không trộn semantics tùy tiện.
- Không thêm field nếu chưa cập nhật schema và Rules validation.

## Security
- Không lưu password, refresh token, service-account key, API key hoặc secret.
- Không lưu file binary/Base64 trong Firestore.
- Không ghi private document content, grades hoặc token vào log.
- Mọi query phải có owner/member scope.
- Rules phải validate type, required fields, immutable fields và role.

## Schema change
Mọi breaking change cần owner approval, consumer review, Rules/Storage/Functions impact, migration/compatibility plan, tests record cũ/mới và rollback strategy.
