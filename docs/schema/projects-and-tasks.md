# TV3 — Projects, Membership, Tasks and Meetings

- **Owner:** TV3; **technical/Rules owner:** TV1; **project file coordination:** TV2 + TV3.
- **Implementation status:** P0 on this branch is `LOCAL_IMPLEMENTED`; shared integration, Cloud deployment and owner/consumer review remain pending.
- The `develop` snapshot before this feature used placeholder Project callables. This merged branch supplies the implementation below; direct client writes remain denied.

## Foundation v1 alignment and remaining decisions

The foundation's owner-created membership, canonical membership authorization,
assigned-member progress restrictions, derived overdue state and authenticated,
transactional/idempotent callable requirements apply to this implementation.
Course/Semester remain TV4's canonical data. Project file scope remains coordinated
with TV2, and shared changes require Khoa plus affected consumer review.

The target project `status: ACTIVE|ARCHIVED` / `archivedAt` and membership
`status: ACTIVE|REVOKED` / `invitedByUid` fields are still proposals for a separate
migration. The tested P0 uses a project `deleted` tombstone and canonical member
entry removal for revocation. It does not hard-delete a project with nested
resources. Project Storage authorization, published meeting minutes and submission
review remain separate work. See [ADR-002](../architecture/ADR-002-shared-foundation-governance.md).

## P0 implemented schema and mutation contract

All mutations use authenticated TypeScript callable `projectCommand`. Clients read through membership Rules; direct project writes remain denied. Server transactions validate auth, role, field shape, versions and referenced course/member/milestone IDs.

`projects/{projectId}`: `ownerUid`, `title`, `description`, `courseId:string|null`, `deadlineAt:Timestamp|null`, `createdAt`, `updatedAt`, `version:int`, `deleted:bool`. Course IDs reference the owner's existing course collection. Canonical membership: `projects/{projectId}/members/{uid}` with `role:OWNER|LEADER|MEMBER`, authenticated `email`, `joinedAt`. Owner membership is created atomically; owner cannot be demoted or removed. Team size is limited to 30.

`users/{uid}/projectRefs/{projectId}`: server-maintained discovery mirror with `title`, `ownerUid`, `role`, `deadlineAt`. Owner-private reads; clients cannot write. This index never grants project access: Rules always check canonical membership.

`projects/{projectId}/tasks/{taskId}`: `title`, `description`, `status:TODO|IN_PROGRESS|REVIEW|DONE|BLOCKED`, `priority:LOW|MEDIUM|HIGH`, `createdAt`, `updatedAt`, `version`, nullable `assigneeUid`, `dueAt`, `originalDueAt`, `milestoneId`, `completedAt`; `estimatedHours:number (0–1000)`, `checklist:[{title,done:boolean}]` (max 30). Dates are Timestamps. Overdue is derived from dueAt/status and excludes DONE. Completion is server-stamped; reopening clears completedAt; originalDueAt survives edits.

`milestones/{milestoneId}` under a project: `title`, nullable `dueAt`, `createdAt`, `updatedAt`, `version`. Tasks must be unlinked before milestone deletion. Members must have tasks reassigned before removal.

`activityLogs/{taskId_requestId}` under a project: `taskId`, `actorUid`, `action`, previous task snapshot, next request fields (null for deletion), `createdAt`. History is atomic with task writes. Android displays the latest 100 entries.

`joinRequests/{uid}` under a project: `uid`, authenticated `email`, `status:PENDING|APPROVED|REJECTED`, `createdAt`, optional `respondedAt/respondedBy`. Pending requests grant no access. Owner/leader approves or rejects.

Projects can include an ordered `slots` array (up to 29) of
`{id, name, role, memberUid}`. A blank name displays as the localized
member number. Roles are MEMBER or LEADER. Join requests may carry `slotId`;
approval atomically claims a vacancy and updates both member and user summary.
Owner approval is required for Leader slots. Tasks with `assigneeSlotId`
derive their effective assignee from the current occupant. Legacy direct
assignments use `assigneeUid` and do not change when occupants swap.

`projectInviteCodes/{sha256(code)}` is server-private: `projectId`, `createdBy`, `createdAt`, `expiresAt`. Mirrored in project-local `invites/{hash}`. Codes contain 64 random bits (16 hex characters), default 24-hour expiry, maximum seven days.

`projectOperations/{uid_requestId}` is a server-private receipt with request fingerprint/result for idempotent retries. Its `expiresAt` is a retention hint only; no TTL policy has been deployed.

Owner/leader manage tasks, milestones, invites and metadata. Only owner changes roles, removes members or deletes a project. Assignees may update their own task status/check marks; they cannot replace checklist items or change assignment/deadlines. Updates/deletes require current `version`; stale editors receive ABORTED and must reopen.

Project deletion sets a tombstone and atomically removes discovery refs. Rules and Functions deny further access; nested history remains for server cleanup rather than unbounded recursive deletion. No other feature's profile/calendar/file schema changes.

## Biên bản họp F3.11 — đề xuất

The text/link subset below is now locally implemented on `tv3-p1`. This does not
approve Cloud deployment or finalize TV1/TV2 integrations. The additive P1
records and compatibility constraints are specified after this table.

| Path | Proposed fields | Access |
|---|---|---|
| `projects/{projectId}/meetings/{meetingId}` | `title`, `startAt:Timestamp`, `endAt:Timestamp`, `meetUrl:string|null` | Members read. Server checks Owner/Leader for changes, validates the `https://meet.google.com/` URL and requires `startAt < endAt`. |
| `projects/{projectId}/meetingMinutes/{meetingId}` | `topics[]`, `openIssues[]`, `decisions[]`, `actionItems[]`, `approvedByUid`, `publishedAt:Timestamp`, `updatedAt:Timestamp` | One published document per meeting. Members read. Server checks Owner/Leader before reading input references or publishing. |

An action item has `title`, `assigneeUid:string|null` and `dueAt:Timestamp|null`. The current member is verified before publication. Drafts return to the editor without a shared record. Approval identity/timestamps come from the server. No raw transcript or recording is kept. P2 recording imports need separate access/cleanup review. The P1 callables are implemented with local Emulator allow/deny tests; device acceptance and deployment remain pending.

## Additive P1 records — tv3-p1

All paths below are under `projects/{projectId}`. Current canonical members read;
clients cannot write. Server callables validate roles, references and versions.

| Collection | Fields and lifecycle |
|---|---|
| `plans/{id}` | Human-approved `requirements[]`, `deliverables[]`, `taskIds[]`, `milestoneIds[]`, `approvedByUid`, `createdAt`. Batch max 20 tasks / 10 milestones; task creation and history atomic. |
| `capacity/{uid}` | `skills[]` (max 10), `availableHours` 0–1000, `updatedAt`, `version`. Only caller declares their own capacity. Used for workload, not contribution ranking. |
| `availability/{uid}` | `consented`, bounded `startAt/endAt` epoch-ms range (max 12h), explicit free `intervals[]` (max 30), `updatedAt`, `version`. Only caller writes; consent revocation clears intervals; removal clears the record. No schedule titles. Missing/revoked/out-of-range data is UNKNOWN. |
| `meetingPolls/{id}` | Immutable `title/options[]` (max 10 epoch-ms intervals), `status:OPEN|CONFIRMED`, `createdBy`, `createdAt`, `version`, optional selected index. Owner/Leader creates/confirms future options. |
| `meetingPolls/{id}/votes/{uid}` | Caller-only `choices[]` option indexes, `updatedAt`; closed/expired votes rejected. Counts use current members only. |
| `meetings/{pollId}` | Confirmed `title`, Timestamp `startAt/endAt`, nullable validated `meetUrl`, `confirmedByUid`, `createdAt`, `version`, optional `updatedAt`. No personal calendar/notification write is claimed. |
| `meetingMinutes/{meetingId}` | Bounded topic/issue/decision strings, action items; server `approvedByUid`, `publishedAt`, `updatedAt`, `version`. Owner/Leader confirms. Manual and AI-edited minutes use the same path. |
| `tasks/{taskId}/comments/{id}` | Member `authorUid`, `body` max 2000, server `createdAt`. Client shows latest 100. |
| `resources/{id}` | `title`, validated HTTPS `url`, nullable same-project `taskId`, `createdBy`, `createdAt/updatedAt`, `version`; Owner/Leader manages. Does not implement Storage upload. |
| `submissions/{id}` | `taskId`, assignee `authorUid`, HTTPS `url`, optional `note`, `taskVersion`, `status:PENDING|APPROVED|CHANGES_REQUESTED`, timestamps, `version`; review adds `comment/reviewedByUid/reviewedAt`. Submission versions are retained. |
| `deliverables/{id}` | `title`, nullable same-project `taskId/resourceId`, `expectedFileName/actualFileName`, `checked`, `externallySubmitted`, server `confirmedByUid/updatedAt`, `version`. Exact required filename checked when marking complete. External submission is a user assertion. |

After submission, tasks additionally have `reviewRequired:true` and
`latestSubmissionId`. Submitting atomically enters REVIEW. A different
Owner/Leader approves to DONE (server completedAt) or requests changes to
IN_PROGRESS with a reason. Pending review blocks P0 task edit/delete. After
review is enabled, P0 status writes cannot bypass submission/approval; only a
leader reopens reviewed DONE work. Linked resources/checklist must be unlinked
before deleting a task/resource. Existing P0 data needs no migration.

Server-private `projectAiQuota/{uid_YYYY-MM-DD}` stores a daily combined attempt
count and an expiry hint; no raw source. Expiry does not imply a deployed TTL
policy. AI-generated fields require verbatim source excerpts; assignees/dates
remain blank until a human supplies them. Accepted task excerpts may persist as
descriptions. Current secret/config/run/rollback limits: [P1 guide](../development/TV3_P1.md).
