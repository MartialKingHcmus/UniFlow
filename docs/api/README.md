# Firebase API contract v0

Android and Web use Firebase Auth SDK for identity, Firestore SDK plus rules for owner CRUD, and Storage SDK plus rules for file bytes. Privileged calls use callable Functions; scheduler uses scheduled Functions; SePay P2 uses an HTTPS onRequest webhook. [Express backend](../../backend/README.md) is archived. Names below match `functions/src/index.ts`; exports are fail-closed skeletons unless stated.

| Function | Trigger | Owner | Auth / authorization | Request → response | Errors / retry |
|---|---|---|---|---|---|
| extractInformation | callable | TV1 | UID; quota/input check pending | text/documentId + mode → draft JSON | UNAUTHENTICATED, INVALID_ARGUMENT, RESOURCE_EXHAUSTED; manual fallback |
| documentAssistant | callable | TV2 | UID + document access | documentId, mode, question? → answer/summary + source hints | same; no auto retry on billing |
| generateLearningContent | callable | TV2 | UID + document access | documentId, mode, count → draft quiz/flashcards | same; validate JSON before save |
| analyzeAssignment | callable | TV3 | UID + project/document access | documentId/text → task draft | same; user confirms |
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

Other callables and scheduled jobs remain skeletons. No Cloud deployment or billing
change has been performed. Production deployment still requires peer review,
quota/abuse controls and the team's permission review. Keep AI keys server-side.
Do not add parallel REST endpoints.
