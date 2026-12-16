# Definition of Done

- The change matches the accepted Feature ID or Foundation milestone and its acceptance criteria. Shared contract changes have the producer and affected consumers' agreement, compatibility or migration guidance and rollback where needed.
- Build and relevant unit, lint, integration, Rules or device checks pass for the candidate SHA. Record the command, environment and actual result. Document blockers and skipped or historical checks explicitly.
- Handle validation, applicable loading/success/empty/error states, cancellation, offline behavior and relevant edge cases. Permissions, session lifecycle and data isolation are tested for changes that affect them. Config and logs protect secrets and private data.
- The PR includes test evidence, relevant documentation and UI screenshots when applicable. At least one independent peer and the responsible owners review it according to the [Git workflow](GIT_WORKFLOW.md). Use the [PR evidence guide](PR_UI_EVIDENCE.md) for UI changes.
- A mock, placeholder, interface or skeleton can demonstrate progress. Report its actual status.

| Status | Evidence |
|---|---|
| `UI_IMPLEMENTED` | Screen and interaction exist. Data or business behavior may still use fixtures |
| `LOCAL_IMPLEMENTED` | Business behavior works locally with relevant tests. Shared or remote verification remains open |
| `INTEGRATION_PENDING` | Shared dependency, contract, permissions or integrated validation is outstanding |
| `INTEGRATION_VERIFIED` | Integrated flows verified on a named commit and integration test environment, with relevant contracts and permissions checked |
| `CLOUD_VERIFIED` | Relevant flows and permissions verified on the authorized Firebase Cloud environment for a named commit |
| `DONE` | All applicable acceptance and review criteria met, with evidence. Cloud verification applies when the milestone depends on Cloud |

Keep verification scope visible. A local Emulator pass covers the cases it ran. Cloud and device results need separate evidence when relevant.

For a documentation-only PR, validate document and handbook links, source evidence and the intended diff. Runtime/build evidence applies when the change affects those surfaces. [Acceptance and Evidence](ACCEPTANCE_AND_EVIDENCE.md)
