# TV2 — Document Metadata and Firebase Storage

> **Schema nền v0 (lịch sử):** Chuẩn hiện hành xem **[SCHEMA_V2.md](SCHEMA_V2.md)** (bytes trên **Supabase Storage Free private**, `uploadIntentKey`/`finalizeKey`, `reserveStableSnapshotId`). Xem thêm [TV2](../../members/tv2-learning.html#uf-06).

- **Business owner:** TV2.
- **Project access owner:** TV3.
- **Technical/Rules owner:** TV1.
- **Trạng thái:** Personal metadata path hiện có; project metadata path là target v1.0.

## 1. Personal documents

**Firestore:** `users/{uid}/documents/{documentId}`

**Storage:** `users/{uid}/documents/{documentId}/{fileName}`

Required:
- `ownerUid: string` (bằng `{uid}`).
- `fileName: string`.
- `mimeType: string`.
- `sizeBytes: number >= 0`.
- `storagePath: string`.
- `scope: PRIVATE`.
- `status: PENDING | READY | FAILED | DELETING`.
- `createdAt`, `updatedAt`: Timestamp.

Optional: `courseId`, `errorCode`.

Không lưu binary/Base64 hoặc download token cố định trong Firestore.

## 2. Project documents — target v1.0

**Firestore:** `projects/{projectId}/documents/{documentId}`

**Storage:** `projects/{projectId}/documents/{documentId}/{fileName}`

Required:
- `projectId`.
- `uploadedByUid`.
- `fileName`.
- `mimeType`.
- `sizeBytes`.
- `storagePath`.
- `scope: PROJECT`.
- `status`.
- `createdAt`, `updatedAt`.

Optional: `taskId`, `description`, `errorCode`.

Project file có lifecycle và quyền theo membership, không chỉ theo UID uploader. Project documents cũ nằm dưới `users/{uid}/documents` với `scope=PROJECT` là legacy; chưa di chuyển nếu chưa inventory.

## 3. File lifecycle

```text
PENDING → READY
   └────→ FAILED → retry same documentId
READY → DELETING → cleanup object/metadata
```

`UPLOADING` và `CANCELLED` là UI states, không phải server enum.

Quy tắc:
- Retry dùng cùng `documentId`.
- Không sửa `ownerUid`, `projectId`, `storagePath` hoặc uploader identity sau khi object READY.
- Delete phải idempotent.
- Xử lý partial failure giữa metadata và Storage.
- Scheduled cleanup chỉ bật khi có orphan/retention policy.

## 4. Permission model

Personal:
- Owner UID được read/create/update/delete theo validation.
- UID khác và unauthenticated bị deny.

Project — target:
- Active project member được read.
- Ban đầu chỉ OWNER/LEADER được create/update/delete project document.
- MEMBER read-only trong MVP đầu tiên.
- Có thể mở MEMBER upload own document sau khi test uploader ownership, membership revocation và Storage Rules.
- Khi membership revoke, project Storage access bị deny theo membership hiện hành.

Project writes hiện bị chặn trong Firestore/Storage Rules; không bật project upload trước A05.

## 5. File validation

- Storage Rules hiện giới hạn dưới 20 MiB; giữ giới hạn MVP cho đến khi có quyết định mới.
- Kiểm tra MIME/extension ở client và server/Rules khi khả thi.
- Rules snapshot hiện chưa có MIME validation; đây là gap A05.
- Không tin metadata client nếu chưa validate.
- Không ghi document contents vào logs/notification.

## 6. Shared Repository contract đích

`FileRepository` cần observe/get metadata, upload/progress, retry, delete, partial-failure handling và permission-aware access. Phải phân biệt not-found, permission-denied, network và upload failure.

`FileRepository` hiện chỉ có `get(documentId)`. Không coi upload/delete/retry đã triển khai.
