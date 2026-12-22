# TV3 — Projects, Membership, Tasks and Meetings

> **Schema nền v0 (lịch sử):** Chuẩn hiện hành xem **[SCHEMA_V2.md](SCHEMA_V2.md)** (TV3 `11–15`, `capacityHours: number|null`, `stableActionId`, enum Kanban không có `REOPENED_BY_LEADER`). Xem thêm [TV3](../../members/tv3-project.html#scope-update).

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

`projectInviteCodes/{sha256(code)}` is server-private: `projectId`, `createdBy`, `createdAt`, `expiresAt`. Mirrored in project-local `invites/{hash}`. Codes contain 64 random bits (16 hex characters), default 24-hour expiry, maximum seven days.

`projectOperations/{uid_requestId}` is a server-private receipt with request fingerprint/result for idempotent retries. Its `expiresAt` is a retention hint only; no TTL policy has been deployed.

Owner/leader manage tasks, milestones, invites and metadata. Only owner changes roles, removes members or deletes a project. Assignees may update their own task status/check marks; they cannot replace checklist items or change assignment/deadlines. Updates/deletes require current `version`; stale editors receive ABORTED and must reopen.

Project deletion sets a tombstone and atomically removes discovery refs. Rules and Functions deny further access; nested history remains for server cleanup rather than unbounded recursive deletion. No other feature's profile/calendar/file schema changes.

## Biên bản họp F3.11 — đề xuất

| Path | Proposed fields | Access |
|---|---|---|
| `projects/{projectId}/meetings/{meetingId}` | `title`, `startAt:Timestamp`, `endAt:Timestamp`, `meetUrl:string|null` | Members read. Server checks Owner/Leader for changes, validates the `https://meet.google.com/` URL and requires `startAt < endAt`. |
| `projects/{projectId}/meetingMinutes/{meetingId}` | `topics[]`, `openIssues[]`, `decisions[]`, `actionItems[]`, `approvedByUid`, `publishedAt:Timestamp`, `updatedAt:Timestamp` | One published document per meeting. Members read. Server checks Owner/Leader before reading input references or publishing. |

An action item has `title`, `assigneeUid:string|null` and `dueAt:Timestamp|null`. Verify the assignee is a current member before publishing. Drafts are sent back to the editor and are not published to the shared collection. The server uses Auth UID and server timestamps for approval fields. The default keeps no raw transcript or recording in the project record. Any temporary recording upload for P2 needs separate access rules and automatic deletion. Rules and callables for these paths still need implementation and Emulator verification.
