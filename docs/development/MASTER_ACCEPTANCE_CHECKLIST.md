# UniFlow - Master acceptance checklist

**LOCAL_READY (tested subset) / CLOUD_PENDING / NOT ACCEPTED.** Foundation is not frozen.

| Stage | Current evidence / remaining gate |
|---|---|
| F0 | develop baseline 91e025c; target confirmed; Free plan, effective runtime IAM and protected-branch evidence pending |
| F1 | Rules V2 and secret tooling changes are separate candidates needing review |
| F2 | Android build, 261 JVM tests, lint with 48 warnings; legacy Firestore 135 checks; Storage and 29 Node tests passed at checkpoint. Deno/API integration and V2 regression results must be attached by the corresponding PR |
| F3 | Cloud Firestore still deny-all; no candidate deployed |
| F4 | Private bucket/Edge/secrets deployment pending final manifest approval; hosted API acceptance absent |
| F5 | Hosting/Web config deployment pending F4 API acceptance |
| F6 | Cloud CRUD, A/B/outsider, bytes/hash/version, session and logout-in-flight not accepted |
| F7 | Producer/consumer sign-off and final freeze pending |

LOCAL_READY means the tested local foundation can support independent work. It does not certify all 25 business items or replace fresh-clone/device acceptance. CLOUD_PENDING means no deployed candidate acceptance. ACCEPTED requires actual evidence and review.

## Evidence required

- Exact commit SHA, environment, commands, tool versions, exit codes, test counts and known limitations.
- Allowed and denied Rules requests, malformed payloads and cross-UID isolation.
- Deno type-check and File API Auth/Firestore integration; label fixture Storage separately.
- Hosted JWT missing/invalid/expired/wrong-project, owner/grant/revoked/outsider authorization.
- File upload/finalize/download/retry/delete/cleanup, version/idempotency and bytes/hash equality across Web and Android.
- Device A/B switch, logout during an active request, persistence/restart and operation without Firebase Emulator.
- Secret scan, actual staged diff, independent reviewer, producer/consumer contract approval and rollback.

## Team work

TV1 owns 01-05 and shared integration; TV2 06-10 and files; TV3 11-15 and Project Edge; TV4 16-20 and canonical Course/Semester/Summary; TV5 21-25 and Career UID persistence. See [ownership](TEAM_OWNERSHIP.md) and [contracts](SHARED_CONTRACTS.md).

No CONDUCT_EVIDENCE, PROJECT_SUBMISSION, USER_AVATAR or PORTFOLIO_ATTACHMENT completion claim until its backend contract and tests exist. Do not start UI redesign, advanced TV1 or AI work as part of this checkpoint.

For non-UI PRs use command/test evidence; for UI changes follow the existing shared HTML and per-member image-folder policy. Cloud acceptance evidence belongs in a later PR after it is run.
