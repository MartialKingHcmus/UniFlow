# TV3 — projects, membership and tasks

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
