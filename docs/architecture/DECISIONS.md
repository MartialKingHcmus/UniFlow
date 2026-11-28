# Open decisions

| Decision | Current state | Needed owner |
|---|---|---|
| UI Compose versus XML | Compose proposed; see ADR-001 | Group/course |
| Tech Lead and backend owner | Unassigned | Group |
| GitHub usernames / CODEOWNERS | Unknown; rules inactive | All members |
| Firebase project, billing, region, quota | Not configured | Group/Tech Lead |
| Firestore project role mutations and Storage project path | Blocked pending tests | TV3 + TV2 + Tech Lead |
| Cohort GPA/conduct rules | Unverified | TV4 |
| Gemini model and budget | PoC pending | AI owners |
| Opportunity sources/permission | PoC pending | TV5 |
| Original 28/11/2026 checkpoint and remaining schedule | Baseline reference only | Group |

Architecture target: Firebase SDK for client CRUD/upload; callable Functions for privileged actions; scheduled Functions for polling/notifications; HTTPS function for P2 webhook. The Express stub is archived. Do not deploy production resources before authorization.
