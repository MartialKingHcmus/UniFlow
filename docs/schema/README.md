# Firestore contract v0 — proposed for parallel P0 work

Canonical scope: [Baseline v3.1](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md). Firebase Auth UID is the user key. Owner and consumers review schema changes.

| Path | Owner | Read | Write | Consumer |
|---|---|---|---|---|
| `users/{uid}/semesters/{id}`, `courses/{id}`, `courseAttempts/{id}` | TV4 Hoàng | Owner | Owner | TV1/2/3 |
| `users/{uid}/events/{id}` | TV1 Khoa | Owner | Owner | TV3/5 through contracts |
| `users/{uid}/documents/{id}` | TV2 An | Owner | Owner | TV3/4/5 |
| `projects/{id}`, `projects/{id}/members/{uid}`, `projects/{id}/tasks/{id}` | TV3 Nam | Member | Server only for now | TV1/5 |
| `projects/{id}/meetings/{meetingId}`, `projects/{id}/meetingMinutes/{meetingId}` (proposed) | TV3 Nam | Project members | Server after Owner/Leader check | TV3. TV1 receives confirmed meeting times only |
| `opportunities/{id}` | TV5 Đạt | Public if APPROVED | Server only | TV1/5 |
| `users/{uid}/applications/{id}` | TV5 Đạt | Owner | Owner | TV5 |
| `users/{uid}/notifications/{id}` | Core pending owner | Owner | Server only desired; rules not yet restrictive | All |

Current rules are **partial**: project and public writes are blocked until role tests pass. Personal paths are explicit, notifications are read-only for owners, and unknown collections are denied. Rules do not yet validate every field of each member-owned collection. See [conventions](conventions.md) and each domain file. No composite indexes are declared until a real query requires one.
