# Safe Edge secret tooling candidate

This helper is local tooling, not deployment approval. No Cloud secret write was performed while developing it.

## Behavior

- Dry-run is the default; --dry-run is explicit and creates no cron/temp files or Cloud calls.
- Only the confirmed Firebase/Supabase target and expected service account are accepted.
- Key and existing cron files must be absolute real paths outside every checkout under the primary repository. Symlink aliases are resolved.
- Input NTFS ACL must grant only the current user, SYSTEM or Administrators; Unix input mode must exclude group/others.
- JSON identity, parseable RSA private key, key ID shape, HTTPS origins and single-line cron value are checked. These local checks do not prove key registration/revocation or runtime IAM.
- Apply additionally requires --approved-sha equal to HEAD and a clean checkout. It reads secret-name/digest inventory, preserves equal entries and fails on conflicting existing entries. No implicit rotation.
- The helper never provides SUPABASE_URL/SUPABASE_SERVICE_ROLE_KEY.
- It restricts an empty temporary directory before writing an env file, uses shell:false, keeps values out of arguments, captures CLI output and removes the file/directory in finally. Public CLI errors are generic.
- Supabase CLI is pinned to 3.8.0. Windows launches npx's JS entry through Node instead of executing a .cmd with shell:false.

## Usage before approval

Prepare the cron secret in the approved private secret store; never reuse Emulator fixtures. Do not paste values into a command or report.

~~~powershell
node scripts/set-supabase-files-api-secrets.mjs --service-account <external-json-path> --cron-secret-file <external-cron-path> --project-ref xcktvpzqjcianiszpfvo --firebase-project uniflow-dev-9100d --web-origins https://uniflow-dev-9100d.web.app --dry-run
~~~

Only after final manifest approval may the operator replace --dry-run with --apply --approved-sha <exact-reviewed-full-SHA>. Keep the entire checkout clean. Runtime IAM, key registration, Supabase Free plan, rollback and deploy permissions must be validated separately.

Read/list and set are not a cross-request transaction. Serialize deployment operators and review drift immediately before applying; the service has no secret compare-and-set in this flow.

## Local tests

~~~powershell
node --test scripts/set-supabase-files-api-secrets.test.mjs
~~~

Tests use generated fixture keys, not real credentials. They cover dry-run, wrong targets/flags, env injection, identity, missing files, digest conflict, ACL and cleanup on success/failure. The real Cloud write path is not exercised and remains CLOUD_PENDING.
