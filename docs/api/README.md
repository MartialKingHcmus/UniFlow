# Firebase API contract v0

> **Tài liệu tham chiếu baseline v0 (lịch sử).** Nội dung bên dưới mô tả bộ Firebase Callable Functions trên nhánh mã hiện hành (`origin/develop` `6460d7a`). Đối với kế hoạch cloud không nâng Blaze (chuyển sang Supabase Edge Functions), xem [hợp đồng API đề xuất V2](../UNIFLOW_ENGINEERING_V2.html#api-contracts), [SCHEMA_V2.md](../schema/SCHEMA_V2.md) và [lộ trình chuyển đổi callable](../UNIFLOW_ENGINEERING_V2.html#callable-migration).

Android and Web use Firebase Auth SDK for identity, Firestore SDK plus rules for owner CRUD, and Storage SDK plus rules for file bytes. Privileged calls use callable Functions; scheduler uses scheduled Functions; SePay P2 uses an HTTPS onRequest webhook. [Express backend](../../backend/README.md) is archived. Names below match `functions/src/index.ts`; exports are fail-closed skeletons unless stated.

| Function | Trigger | Owner | Auth / authorization | Request → response | Errors / retry |
|---|---|---|---|---|---|
| extractInformation | callable | TV1 | UID; quota/input check pending | text/documentId + mode → draft JSON | UNAUTHENTICATED, INVALID_ARGUMENT, RESOURCE_EXHAUSTED; manual fallback |
| documentAssistant | callable | TV2 | UID + document access | documentId, mode, question? → answer/summary + source hints | same; no auto retry on billing |
| generateLearningContent | callable | TV2 | UID + document access | documentId, mode, count → draft quiz/flashcards | same; validate JSON before save |
| analyzeAssignment | callable | TV3 | UID + Owner/Leader + consent + quota | projectId/sourceText/consent → source-grounded draft | local text implementation on tv3-p1; user confirms |
| createInvite / respondInvite | callable | TV3 | UID + project role | projectId, inviteId/requestId → membership result | PERMISSION_DENIED, ALREADY_EXISTS; idempotency key required |
| cleanupDocuments | callable | TV2 | UID + file access or scheduler | documentId → status | NOT_FOUND, PERMISSION_DENIED; retry safely |
| syncOpportunities | scheduled | TV5 | service only | source config → upsert/outbox | cursor after persist; duplicate safe |
| dispatchNotifications | scheduled | Core pending | service only | outbox event → FCM | retry/outbox dedup |
| sepayWebhook | HTTPS | backend pending, P2 | signature verification required | SePay payload → ack | reject invalid signature; unique transaction ID |

## Implemented TV3 local MVP

Authenticated callable `projectCommand` accepts `{action, projectId, requestId, payload}`.
Request IDs are stable UUIDs for retries; reuse with different input returns
INVALID_ARGUMENT. Responses contain `{projectId}`, plus `id` for tasks/milestones
or `code/expiresAt` for invites. Request dates are UTC epoch milliseconds or null.

Actions: `createProject`, `updateProject`, `deleteProject`, `createInvite`,
`requestJoin`, `respondInvite`, `changeRole`, `removeMember`, `saveTask`,
`deleteTask`, `saveMilestone`, `deleteMilestone`. For requestJoin supply an empty
projectId and a code in payload. `createInvite` and `respondInvite` also remain
available as callable aliases using this envelope. Updates/deletes carry the current
entity `version` in payload; stale writes return ABORTED. See the [project schema](../schema/projects-and-tasks.md)
for fields/permissions and [TV3 MVP](../development/TV3_MVP.md) for tests.

Non-Project callables and scheduled jobs remain skeletons. No Cloud deployment or billing
change has been performed. Production deployment still requires peer review,
quota/abuse controls and the team's permission review. Keep AI keys server-side.
Do not add parallel REST endpoints.

## TV3 meeting minutes — proposed

These contracts are implemented locally on `tv3-p1` and exported by `functions/src/index.ts`. They remain subject to shared review and Cloud deployment. Auth UID, canonical Owner/Leader membership and the meeting's project are checked before processing. AI input is limited to approved text; document references are not accepted yet.

| Proposed callable | Request | Response |
|---|---|---|
| `draftMeetingMinutes` | `projectId`, `meetingId`, `sourceText` (max 30,000), `consent:true` | `{draft, modelVersion, promptVersion}`; each item has `title/evidence`. No assignment/deadline inferred. Returns to editor without publishing. |
| `publishMeetingMinutes` | Same command envelope as `projectP1Command`, with payload `meetingId`, current `version` (0 for first publication), `confirmed:true`, reviewed `minutes` | `{projectId}`. Published document contains server approval metadata/timestamps. Manual minutes use identical validation. |

Check empty/malformed input, role changes, another project's meeting, model timeout and quota. Use server-side AI credentials and avoid logging transcript text. If draft generation fails, keep the user's input available for manual editing. P2 Meet import and recording transcription need a separate provider and access review before the contract is expanded. [Proposed data model](../schema/projects-and-tasks.md#biên-bản-họp-f311--đề-xuất)

## TV3 P1 command envelope

`projectP1Command` accepts `{action, projectId, requestId, payload}`. Its receipt
namespace shares the server-private P0 collection, with a distinct fingerprint.
Use stable request IDs for retries. Canonical membership is checked before
receipt replay; writes additionally check roles and entity versions.

Actions: `commitPlan`, `saveCapacity`, `saveAvailability`, `savePoll`, `votePoll`,
`confirmMeeting`, `updateMeetLink`, `publishMinutes`, `addComment`,
`saveResource`, `deleteResource`, `submitTask`, `reviewSubmission`,
`saveDeliverable`, `deleteDeliverable`. Versions start at 1; send 0 to create.
`commitPlan` requires explicit confirmation and permits at most 20 tasks and
10 milestones in one transaction. New IDs are returned in `taskIds/milestoneIds`.
Comments require membership; availability/capacity target the caller only;
submissions require the task assignee; reviews require another Owner/Leader.

`analyzeAssignment` and `draftMeetingMinutes` consume the same server-side
20-attempt/UID/UTC-day quota (including failures), require explicit consent,
never automatically retry and never create tasks/publish minutes. Their provider
uses the existing GeminiClient operation boundary. File uploads and linked
calendar/notification integration remain pending. See [P1 guide](../development/TV3_P1.md).
