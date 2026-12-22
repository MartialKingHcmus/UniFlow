# TV5 — Career, Opportunities and Applications

> **Schema nền v0 (lịch sử):** Chuẩn hiện hành xem **[SCHEMA_V2.md](SCHEMA_V2.md)** (TV5 `21–25`, `opportunitySourceMappings`, `coverageRatio`, `internalCalendarSyncConsent`, `cvDrafts/cvCounters/cvOps/cvVersions`). Xem thêm [TV5](../../members/tv5-career.html#scope-update).

- **Owner:** TV5.
- **Consumer:** TV1 cho Linked Event projection.
- **Trạng thái:** Schema cơ bản đã có; Opportunity source/permission còn pending.

## 1. Opportunities

**Path:** `opportunities/{opportunityId}`

Required: `title`, `sourceUrl`, `status: PENDING_REVIEW | APPROVED | REJECTED`, `createdAt`.

Optional: `deadlineDate: YYYY-MM-DD|null`, `sourceId`, `externalId`.

- Public read chỉ khi `status == APPROVED`.
- Client không được write.
- Server/authorized process tạo và duyệt.
- Deduplicate theo `sourceId + externalId` hoặc canonical URL.
- Cursor chỉ advance sau khi record persist thành công.
- TV5 xác minh nguồn/quyền trước khi bật crawler.

## 2. Applications

**Path:** `users/{uid}/applications/{applicationId}`

Required: `opportunityId`, `status: SAVED | PREPARING | SUBMITTED | CLOSED`, `createdAt`.

Optional: `checklist`, `submittedAt`.

Owner-only; user khác không đọc được application.

## 3. Eligibility

Enum: `ELIGIBLE`, `INELIGIBLE`, `UNKNOWN`.

Thiếu dữ liệu hoặc chưa consent Academic Summary phải trả `UNKNOWN`, không suy diễn `INELIGIBLE`.

## 4. Career Profile và Portfolio

Career goals, skills, profile và portfolio là owner-private. Schema chi tiết do TV5 định nghĩa theo Feature ID và phải có Rules tương ứng trước khi ghi Firestore.

## 5. Linked Event

TV5 sở hữu nguồn sự kiện Career (ví dụ interview/application deadline). User chủ động bật đồng bộ. TV1 nhận projection qua `LinkedEventRepository`; không tạo bản sao Application/Opportunity trong Events.

Update/delete/disable-sync phải phản ánh theo `sourceType + sourceId`. Source không còn quyền hoặc bị xóa thì Calendar loại projection.
