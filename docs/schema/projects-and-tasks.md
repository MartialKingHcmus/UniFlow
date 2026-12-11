# TV3 — projects, membership and tasks

`projects/{projectId}`: required `ownerUid:string`, `title:string`, `createdAt:Timestamp`; optional `courseId:string|null`, `deadlineAt:Timestamp|null`. Canonical membership: `projects/{projectId}/members/{uid}` with required `role:OWNER|LEADER|MEMBER`, `joinedAt:Timestamp`. Member read; server-only mutation until permission tests pass. Owner membership must exist at project creation.

`projects/{projectId}/tasks/{taskId}`: required `title:string`, `status:TODO|IN_PROGRESS|REVIEW|DONE|BLOCKED`, `createdAt:Timestamp`, `updatedAt:Timestamp`; optional `assigneeUid:string|null`, `dueAt:Timestamp|null`, `milestoneId:string|null`, `completedAt:Timestamp|null`. Overdue is derived from dueAt and status, not a Kanban status. Example: `{"title":"Implement board","status":"TODO","assigneeUid":"uid-b","dueAt":null}`. Milestones, submissions, reviews and history need TV3 field review. Current rules block project writes.

## Biên bản họp F3.11 — đề xuất

| Path | Proposed fields | Access |
|---|---|---|
| `projects/{projectId}/meetings/{meetingId}` | `title`, `startAt:Timestamp`, `endAt:Timestamp`, `meetUrl:string|null` | Members read. Server checks Owner/Leader for changes, validates the `https://meet.google.com/` URL and requires `startAt < endAt`. |
| `projects/{projectId}/meetingMinutes/{meetingId}` | `topics[]`, `openIssues[]`, `decisions[]`, `actionItems[]`, `approvedByUid`, `publishedAt:Timestamp`, `updatedAt:Timestamp` | One published document per meeting. Members read. Server checks Owner/Leader before reading input references or publishing. |

An action item has `title`, `assigneeUid:string|null` and `dueAt:Timestamp|null`. Verify the assignee is a current member before publishing. Drafts are sent back to the editor and are not published to the shared collection. The server uses Auth UID and server timestamps for approval fields. The default keeps no raw transcript or recording in the project record. Any temporary recording upload for P2 needs separate access rules and automatic deletion. Rules and callables for these paths still need implementation and Emulator verification.
