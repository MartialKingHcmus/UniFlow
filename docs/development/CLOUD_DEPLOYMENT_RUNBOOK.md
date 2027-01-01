# UniFlow - Controlled Cloud deployment runbook

**HOLD: no Cloud writes authorized.** Khoa confirmed targets only. Final manifest must include exact candidate SHA, artifact hashes, gates, reviewer and rollback before approval.

## Confirmed targets

Firebase uniflow-dev-9100d, Spark; Supabase uniflow-dev, ref xcktvpzqjcianiszpfvo, organization KorZ, region eu-west-2. Verify Supabase Free plan/member role and Firebase runtime IAM. Do not create another project or use Nam's sandbox.

Service account uniflow-edge-backend@uniflow-dev-9100d.iam.gserviceaccount.com already exists. Do not duplicate it. Runtime needs Firestore data query/transaction/write operations; roles/datastore.user is the proposed data role. Do not grant Owner/Editor/Firebase Admin. Keys must remain outside the repository with restricted ACL; verify identity, registered/non-disabled key and effective permissions without logging token/private key.

## Deployment sequence

| Stage | Artifacts / operation | Required gate before proceeding |
|---|---|---|
| F0 | Git, target, Free plan/IAM/credential inventory | Confirmed identity/permissions and clean reviewed diff |
| F1 | Rules/API/tooling blocker resolution | Regression and secret-handling review |
| F2 | Local quality gates | Android build/unit/lint, Deno check, API integration, Rules, Node and secret/diff review |
| F3 | Firestore Rules and indexes only | Explicit approval of final manifest; fresh rollback snapshot |
| F4 | Supabase private bucket migration, selected missing Edge Secrets, files-api | Exact ref, migration dry-run, rollback, private policy, IAM; then hosted API smoke before F5 |
| F5 | Firebase Hosting and public Web Upload configuration | Hosted API/JWT/ACL smoke passes; exact origin/CORS/config confirmed |
| F6 | Android-Web-Cloud E2E | Bytes/hash/version, A/B/outsider, retry/revoke/delete/cleanup/session/logout-in-flight; app without Emulator |
| F7 | Shared Foundation freeze/handoff | Real evidence accepted by owner and independent reviewer |

## Preflight and approval record

Record candidate SHA and SHA-256 of Rules, indexes, migration, Edge entrypoint/dependency lock and Web config. Snapshot current deployed Rules/indexes and existing bucket/function configuration. Recheck target, quota and billing immediately before mutation.

Migration dry-run must use the confirmed ref and --skip-vault to avoid unrelated Vault updates; retain output and CLI version. A dry-run is not applied migration evidence. Review CLI behavior before execution.

Existing secret names should be inventoried without printing values. FIREBASE_PROJECT_ID already exists; compare digests if possible and preserve unchanged entries. Never recreate SUPABASE_URL/SUPABASE_SERVICE_ROLE_KEY. Prepare only required missing names: FIREBASE_SERVICE_ACCOUNT_BASE64, UNIFLOW_CRON_SECRET and UNIFLOW_WEB_ORIGINS. Secret helper is reviewed in a separate tooling PR and is not accepted merely because syntax-check succeeds.

No raw values, passwords, tokens, private keys or signed URLs in process arguments, logs, reports or Git. Do not set Gemini secrets.

## Rollback

- Firestore: restore previous approved Rules release; current deny-all is the emergency block. Restore indexes only after query review.
- Edge: deploy recorded previous version or suspend the affected flow. Do not delete user objects as a rollback.
- Bucket: preserve private flag and bytes. Avoid destructive down migration; fix forward or roll back approved policy/config only.
- Secrets: retain previous credentials in the approved secret store for controlled rotation. Do not overwrite existing secrets without a reviewed reason.
- Hosting: retain the previous release/version ID before publishing; roll back to it if E2E fails.

Run positive and negative smoke checks after any approved deploy or rollback. Stop on a security/data-integrity failure. Do not enable Blaze, deploy Firebase Functions/Storage, expose a bucket or migrate business data to PostgreSQL.
