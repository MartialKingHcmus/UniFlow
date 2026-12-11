# Git workflow

Use `develop` for integration and `main` for stable releases. Start feature branches from `develop`, e.g. `feature/tv2-document-upload`, and open PRs back to it. Require one peer review plus shared contract owner/consumer review. Do not assume branch protection or CODEOWNERS are active. No direct main push, force push, reset-hard or cross-feature edits without agreement. Use Conventional Commits and the PR template. Run relevant Gradle/Functions/static checks before merge.

Record how to reproduce the check and what happened in every PR. For UI changes, capture the changed screens from a build of the PR code. Update your member section in `docs/reports/pr-evidence/index.html` and store the screenshots in `docs/reports/pr-evidence/images/tvN/`. Commit both in the PR and link the report. For changes without UI impact, include the relevant test results in the PR. [PR evidence guide](PR_UI_EVIDENCE.md)
