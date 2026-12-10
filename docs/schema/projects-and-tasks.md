# TV3 — projects, membership and tasks

`projects/{projectId}`: required `ownerUid:string`, `title:string`, `createdAt:Timestamp`; optional `courseId:string|null`, `deadlineAt:Timestamp|null`. Canonical membership: `projects/{projectId}/members/{uid}` with required `role:OWNER|LEADER|MEMBER`, `joinedAt:Timestamp`. Member read; server-only mutation until permission tests pass. Owner membership must exist at project creation.

`projects/{projectId}/tasks/{taskId}`: required `title:string`, `status:TODO|IN_PROGRESS|REVIEW|DONE|BLOCKED`, `createdAt:Timestamp`, `updatedAt:Timestamp`; optional `assigneeUid:string|null`, `dueAt:Timestamp|null`, `milestoneId:string|null`, `completedAt:Timestamp|null`. Overdue is derived from dueAt and status, not a Kanban status. Example: `{"title":"Implement board","status":"TODO","assigneeUid":"uid-b","dueAt":null}`. Milestones, submissions, reviews and history need TV3 field review. Current rules block project writes.
