# Git workflow

Use `main` for stable releases and `develop` for integration. Start `feature/*`, `fix/*` and `chore/*` branches from the current `develop` and submit PRs back to `develop`. Integrate a stable release through a reviewed PR to `main`. Use Conventional Commits, small reviewable diffs and the [PR template](../../.github/pull_request_template.md). Preserve team branches and existing local changes. Keep changes to main and develop in the reviewed PR workflow. History rewrites and changes outside the approved scope require explicit team authorization.

## Review and evidence

| Change | Review responsibility |
|---|---|
| Feature-only | At least one peer other than the author. The [feature owner](TEAM_OWNERSHIP.md) validates business behavior and integration impact |
| Shared core, root navigation, build/CI, Firebase config, Rules or shared Functions | Tech Lead Võ Minh Khoa and owners affected by the change, in addition to the independent peer requirement |
| Contract/schema/API behavior | Producer and affected consumers. Tech Lead also reviews if shared code or infrastructure changes |
| Change covering several areas | Apply all relevant reviews. A reviewer may cover more than one role. If Khoa authored a shared change, his technical sign-off does not replace independent peer review |

Each PR records a Feature ID or Foundation milestone, scope, affected shared files, contract/schema changes, security and dependency effects, and known limitations. Record migration, compatibility and rollback when relevant. Include the tested commit, environment, commands, expected/actual results and any blocked checks. A verified APK build covers compilation. Integration approval also depends on the [Definition of Done](DEFINITION_OF_DONE.md) and the relevant owner reviews.

For UI changes, capture the changed screens from a build of the PR code. Update only your TV1–TV5 section in the [shared evidence report](../reports/pr-evidence/index.html), put images in `docs/reports/pr-evidence/images/tvN/`, commit both with the PR and link the section. For other changes provide relevant test evidence. [PR evidence guide](PR_UI_EVIDENCE.md)

## A09 proposal

GitHub enforcement is pending. Until enabled, reviewers apply the table above and record their review on the PR.

- Map verified GitHub handles to feature packages and shared paths in `CODEOWNERS` after all owners confirm their handles and repo access. Assign shared paths to Khoa. Contract reviews still need the relevant producer and consumers.
- Propose branch rules for `develop` and `main` that require PRs, at least one independent approval, matching code-owner review where configured and an agreed policy for updates to an approved PR. Confirm the administrator and review availability before enabling.
- Verify actual check names and trigger behavior on feature-only, docs-only, Rules-only, Functions and shared-code PRs before requiring checks. Proposed coverage is APK/unit/lint, Rules and Functions where applicable, with an aggregate result if path filters would otherwise leave a required check pending. Agree how instrumentation evidence is recorded after the A03 crash is resolved.
- Adopt any ruleset or CI change in a separate approved A09 change. A02 updates PR guidance only.
