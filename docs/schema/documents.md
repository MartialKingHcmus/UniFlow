# TV2 — Document Metadata and Firebase Storage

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

Direct client Firestore metadata writes remain denied. On `tv3-p1-supabase`,
an opt-in project implementation writes metadata through authorized server
commands. Owner/Leader management and member reads are tested locally; this is
a candidate for TV2/TV1 review, not approval to deploy shared Cloud Rules.
See [TV3 Supabase setup](../development/TV3_SUPABASE.md).

## 5. File validation

- Storage Rules hiện giới hạn dưới 20 MiB; giữ giới hạn MVP cho đến khi có quyết định mới.
- Kiểm tra MIME/extension ở client và server/Rules khi khả thi.
- The project candidate validates extension/MIME/size/SHA-256 on client/server;
  the private Supabase bucket also limits declared MIME and file size. This is
  not malware scanning/content-type detection. Personal paths keep existing policy.
- Không tin metadata client nếu chưa validate.
- Không ghi document contents vào logs/notification.

## 6. Shared Repository contract đích

`FileRepository` cần observe/get metadata, upload/progress, retry, delete, partial-failure handling và permission-aware access. Phải phân biệt not-found, permission-denied, network và upload failure.

`FileRepository` retains `get(documentId)` for compatibility. The additive
`ProjectFileRepository` has observe/upload-progress/delete/private-download and
immutable retry support on this branch. Personal repository implementations
are unchanged. Hosted Supabase and full device acceptance are pending.

## 7. Project provider candidate (2026-12-19)

Supabase metadata adds `storageProvider: supabase`, `sha256`, and a short-lived
server-only upload lease. Logical `storagePath` is unchanged inside the private
`project-files` bucket. Firebase-local upload uses a separate staging path and
private published object; it is retained for local regression, not required by
the Supabase Cloud path. Do not silently migrate existing objects between providers.
Referenced resources/submission history prevent file deletion. All Supabase
access goes through Edge Firebase-token/canonical-membership verification;
there are no direct client bucket policies or permanent download URLs.
