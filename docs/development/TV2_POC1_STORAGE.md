# TV2 PoC 1 — Private Storage Edge API (`uniflow-private`)

> **Nhánh:** `feature/tv2-an-poc1-storage-edge` (tách từ `develop @ f5315fd`)  
> **Phạm vi:** Hiện thực prototype Edge Function và bộ kiểm thử cổng PoC 1 cho nghiệp vụ **TV2 `06` Workspace tài liệu** (dùng chung được với TV3 `13`, TV2 `10`, TV4 `17/20`), bám đúng [`docs/schema/SCHEMA_V2.md`](../schema/SCHEMA_V2.md) và [`docs/UNIFLOW_ENGINEERING_V2.html`](../UNIFLOW_ENGINEERING_V2.html).

## 1. Thành phần đã tạo

| File | Vai trò |
|---|---|
| [`supabase/migrations/202612250001_uniflow_private_bucket.sql`](../../supabase/migrations/202612250001_uniflow_private_bucket.sql) | Tạo bucket private **`uniflow-private`** (`public = false`, giới hạn `20,971,519 bytes` `< 20 MiB`, union MIME của TV2 + TV3 bao gồm `text/csv`). Không mở client storage policy trực tiếp. |
| [`supabase/functions/files-api/jwt.mjs`](../../supabase/functions/files-api/jwt.mjs) | Xác thực **Firebase ID Token (RS256)** bằng WebCrypto thuần (kiểm tra `alg`, `kid`, JWKS SecureToken, `iss`, `aud`, `sub`, `exp`, `iat`, `auth_time`). |
| [`supabase/functions/files-api/core.mjs`](../../supabase/functions/files-api/core.mjs) | Logic thuần Web-standard ESM (chạy được trên cả **Deno** và **Node 22/24**) cho 5 endpoint chuẩn V2. |
| [`supabase/functions/files-api/index.ts`](../../supabase/functions/files-api/index.ts) | Entrypoint Supabase Edge (`Deno.serve`) nối `Supabase Storage REST adapter` cho `uniflow-private` (Firestore Admin adapter chờ provisioning project dùng chung). |
| [`supabase/tests/poc1-files-api.test.mjs`](../../supabase/tests/poc1-files-api.test.mjs) | Bộ test tự động kiểm chứng toàn bộ gate của PoC 1 bằng cặp khóa RSA-2048 thật. |

## 2. 5 Endpoint chuẩn V2

| Endpoint | Xác thực | Hành vi chính & mã lỗi |
|---|---|---|
| `POST /v1/files/upload-intent` | Bearer Firebase JWT + `Idempotency-Key` | Kiểm tra tên (`<= 120`), MIME (9 loại TV2), size (`< 20 MiB`), `sha256`. Sinh `objectPath` phía server (`users/{uid}/docs/{docId}/v{v}/{sha8}_{safeName}`), **từ chối** `objectPath` từ client (`400`). Replay cùng key + cùng payload trả lại cùng `intentId`/`documentId`; khác payload trả `409`. **Không lưu `signedUploadUrl` vào Firestore.** |
| `POST /v1/files/finalize` | Bearer Firebase JWT + `Idempotency-Key` | Kiểm tra owner (`403`), hết hạn intent (`410`), object thực tế tồn tại & khớp `sizeBytes`/`sha256` (`409`), trả `duplicateWarning` nếu trùng hash trong cùng môn, chuyển trạng thái sang `READY`. |
| `POST /v1/files/download-url` | Bearer Firebase JWT | Kiểm tra owner hoặc `packGrant` `ACTIVE` (quyền `READ`/`DOWNLOAD`/`PREVIEW`). Grant đã `REVOKED`/`EXPIRED` hoặc doc `DELETED` trả `410`. Trả Signed URL ngắn hạn (`10 phút`), không lưu/log URL. |
| `DELETE /v1/files/{fileId}` | Bearer Firebase JWT + `Idempotency-Key` | Kiểm tra owner (`403`), `expectedVersion` (`409 STALE_VERSION`), reference count (`409 REFERENCED` trả `refKinds` và giữ nguyên bytes). Hợp lệ → đánh dấu `DELETING`, xóa bytes, đánh dấu `DELETED`, trả `202`. |
| `POST /v1/maintenance/cleanup-orphans` | `X-Cron-Secret` (constant-time) | Chặn user Bearer token (`403`) và secret sai (`401`). Giữ lease (`409 LEASE_HELD`), quét intent/orphan hết hạn, re-check `status != READY` & `refKinds == []` trước khi xóa, hỗ trợ `dryRun`. |

## 3. Chạy kiểm thử local ngay (Node 24)

```powershell
node --test supabase/tests/poc1-files-api.test.mjs
```

## 4. Trạng thái kiểm chứng trung thực

- **Đã kiểm chứng (local automated gates):** Xem kết quả chạy `node --test supabase/tests/poc1-files-api.test.mjs` trên nhánh `feature/tv2-an-poc1-storage-edge` (JWT RS256 thật, happy path A, cô lập B `403`, grant/revoke `410`, idempotency/conflict `409`, validation `400/413/415`, expiry `410`, duplicate hash warning, delete `STALE_VERSION`/`REFERENCED`, cron `cleanup-orphans` & lease).
- **Chưa kiểm chứng (live cloud — phụ thuộc provisioning):**
  - Chưa triển khai migration SQL & Edge Function lên **Supabase Free** live (cần Tech Lead cấp `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `FIREBASE_SERVICE_ACCOUNT_BASE64`, `UNIFLOW_CRON_SECRET`).
  - Chưa nối `metadataStore` thật sang Firestore Admin (`preferRest: true` theo pattern của TV3 `bootstrap.ts`).
  - Chưa kiểm thử end-to-end Android/Web Upload → Supabase Storage thật bằng 2 tài khoản `A`/`B`.
