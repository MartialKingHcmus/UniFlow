# Implementation Checklist — Technical Governance v1.0

## Before implementation
- [ ] PR based on latest `develop`.
- [ ] Identify Feature ID, screen, owner and consumers.
- [ ] Read relevant schema and Contract Matrix.
- [ ] Confirm contract stable for this implementation.
- [ ] Identify Rules, Storage, Functions and migration impact.
- [ ] Select Fake/Emulator/Cloud environment explicitly.

## Before changing shared code
- [ ] Update contract/schema document first.
- [ ] Identify affected feature packages.
- [ ] Get producer and consumer review.
- [ ] Get Tech Lead review for Core/Navigation/Firebase/Rules/Functions/CI.
- [ ] Add compatibility and rollback notes if breaking.

## Before PR merge
- [ ] Build and relevant tests pass.
- [ ] Rules/Storage positive and negative tests pass if applicable.
- [ ] Session/UID isolation verified if auth-scoped behavior changes.
- [ ] UI evidence captured from PR build if UI changed.
- [ ] No secrets/local config committed.
- [ ] PR describes environment, SHA, commands, results and limitations.
- [ ] Independent peer approval recorded.
- [ ] Required owner approvals recorded.

## After merge
- [ ] Fetch latest `origin/develop`.
- [ ] Run relevant smoke tests on merged base.
- [ ] Update implementation status and evidence.
- [ ] Update decision register if a decision changed.
