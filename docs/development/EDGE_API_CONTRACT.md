# UniFlow - Files Edge API contract

Status: local implementation; **CLOUD_PENDING**. Source is supabase/functions/files-api. Hosted base candidate: https://xcktvpzqjcianiszpfvo.supabase.co/functions/v1/files-api.

Firebase ID token is sent as Authorization: Bearer. The handler derives UID from verified RS256 signature, iss/aud/sub/exp/iat. Supabase Auth is not used. CORS is an origin allow-list, not authorization.

| Route | Request / result |
|---|---|
| POST /v1/files/upload-intent | fileName, mimeType, sizeBytes, sha256; optional documentId/courseId/expectedVersion; 201 intent/document/version and signedUploadUrl |
| POST /v1/files/finalize | intentId, versionId; verify owner/bytes/hash/MIME; 200 READY |
| POST /v1/files/download-url | documentId, optional versionId/purpose READ-DOWNLOAD-PREVIEW; owner/current grant; 200 signedUrl/expiresAt/contentType |
| DELETE /v1/files/{documentId} | expectedVersion; 202 operation, reject referenced/stale records |
| POST /v1/maintenance/cleanup-orphans | Server X-Cron-Secret; optional dryRun/maxItems; lease-guarded cleanup counts |

Upload intent, finalize and delete require Idempotency-Key or body requestId. Both must match if supplied. The ledger rejects payload mismatches and prevents duplicate records on replay. Download URL does not require a key. Maintenance cleanup uses the server Cron secret and its own lease. Never accept objectPath from clients or persist/log signed URLs.

## Current limits

Only upload scope LEARNING_DOC is enabled. Files are strictly below 20 MiB (20,971,519 bytes); names are at most 120 chars; MIME allow-list is in core.mjs. Download URL defaults to 600 seconds; intent to 900 seconds. Signed upload URLs have a longer provider lifetime; cleanup retains a safety margin. Changing limits requires one coordinated Edge/SQL/Android/Web/test PR.

Object path is server-generated users/{uid}/docs/{docId}/v{version}/{sha8}_{safeName}. Firestore is canonical metadata/ACL; private Supabase bucket uniflow-private stores bytes. No atomic transaction spans the services; lifecycle, retry, idempotency and cleanup provide recovery.

CONDUCT_EVIDENCE, PROJECT_SUBMISSION, USER_AVATAR and PORTFOLIO_ATTACHMENT are not accepted upload scopes. Keep adapters disabled/fail-closed until reviewed backend contracts and tests exist.

## Errors and authorization

JSON error is {error:{code,message,...},requestId?}. Statuses include 400 invalid scope/input, 401 unauthenticated, 403 permission, 404 missing, 409 conflict/stale/referenced/content mismatch, 410 deleted/revoked/expired, 413 size, 415 MIME and 503 unavailable.

Download checks owner/grant before and after signing. Revoke prevents new URLs; it cannot retract bytes already downloaded or an old URL before TTL. Delete and cleanup guard references and lease ownership. Storage service credentials remain server-only.

Files API uses Firestore Admin and bypasses client Rules. Runtime IAM must cover data reads/queries/transactions/writes; roles/datastore.user provides those operations but is broad database access. Application ACL remains mandatory. Actual runtime IAM and hosted tests are still required.

The Project Edge contract is separate: develop uses projectCommand Callable. PR #24 is unmerged prototype material; no Project Edge endpoint is certified by this document.
