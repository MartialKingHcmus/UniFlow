# UniFlow - Firebase Rules guide

**LOCAL_READY / CLOUD_PENDING.** Source: firebase/firestore.rules and firestore.indexes.json. Deployed Cloud release was deny-all; local permissions below do not imply Cloud access.

## Permission boundaries

| Path | Local policy |
|---|---|
| users/{uid}/courses, semesters, courseAttempts | Owner; current shape validation is limited |
| users/{uid}/events, deadlines | Owner with current payload validation; V2 alignment is a separate PR |
| events/{eventId}/exceptions/{date} | V2 Rules candidate adds owner-scoped exceptions under existing CLASS parents; not yet deployed |
| notes | Owner plus source/shape checks |
| documents/versions | Owner read; managed file lifecycle server-only; legacy compatibility remains |
| projects and nested members/tasks | Member reads; client writes denied |
| projectRefs, notifications | Owner reads; client writes denied |
| curricula versions, degreeAudits, reportVersions | Owner reads and restricted immutable snapshot writes |
| opportunities | APPROVED records can currently be read anonymously; policy review remains open |
| Unknown paths | Denied |

Firestore Rules do not authorize Supabase Storage. File API must independently verify Firebase token and live Firestore ACL. Firebase Storage Rules remain only for legacy local regression; do not deploy Storage to the Spark project.

## Local gate

~~~powershell
firebase.cmd emulators:exec --config firebase/firebase.json --project demo-uniflow --only auth,firestore,storage "node firebase/tests/emulator-smoke.mjs && node firebase/tests/storage-smoke.mjs"
~~~

The Rules alignment PR adds firebase/tests/v2-academic-rules.mjs to this chain and CI. Review allowed, denied, invalid-payload, missing-field, stale-version and cross-UID cases.

## Compatibility and migration

Do not replace legacy client fields silently. V2 Deadline uses estimatedMinutes/remainingMinutes/importance/status/source/version; legacy uses priority/completed/requestId/createdAt. The candidate accepts each explicit shape, permits explicit migration and denies V2 downgrade. Exception updates must have valid dates/intervals and monotonic updatedAt. See the Rules PR for exact tested policy.

Existing full IANA timezone and overnight recurrence support are feature concerns requiring further acceptance; a Rules string check does not prove IANA membership. Do not claim complete V2 feature implementation.

## Release and rollback

Only after local tests, producer/consumer review and explicit manifest approval may Khoa deploy Rules/indexes to uniflow-dev-9100d. Keep a fresh read-only snapshot and previous release ID. Rollback uses the prior reviewed Rules release; restoring current deny-all immediately blocks clients. Index deletion can affect queries and must be reviewed independently.

See [controlled runbook](CLOUD_DEPLOYMENT_RUNBOOK.md); no deploy is authorized by reading this guide.
