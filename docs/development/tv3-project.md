# TV3 Nguyễn Quốc Nam — start here

Local P0 implementation and run/test commands: [TV3 MVP guide](TV3_MVP.md).

Business owner and editable area: `feature.project`. Read [baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), and your [website page](../../members/tv3-project.html). Full feature IDs, screens, priority and acceptance stay there.

- **P0 first:** F3.01 Project, F3.02 Team, F3.03 Invite, F3.07 Kanban, F3.08 Task detail, F3.09 Milestone, F3.14 Dashboard.
- **Branch after develop exists:** `feature/tv3-project`.
- **Consume:** CourseRepository from TV4, AvailabilityRepository from TV1, FileRepository from TV2.
- **Provide:** ProjectSummaryRepository and deadline/linked event contract to TV1/TV5.
- **Fake dependencies:** FakeCourseRepository, FakeAvailabilityRepository, FakeFileRepository; never ship fake data as real.
- **Coordination:** TV1 opt-in free/busy; TV2 project files; Tech Lead role rules.
- **Fallback:** F3.04/05 analyzer: manual task draft; F3.06 manual assignment; meeting poll if no shared availability.
- **Shared files:** request PR review for RootNavGraph, Gradle, Manifest, design system, Firebase rules/config and core contracts; do not change another owner's feature package unilaterally.
- **Build/test:** from `android/`, run `.\\gradlew.bat assembleDebug` and `.\\gradlew.bat testDebugUnitTest`; add tests for nontrivial rules and permission cases. Functions owner also runs `npm run build` and `npm test` in `functions/`.
- **Done:** meet [Definition of Done](DEFINITION_OF_DONE.md); a skeleton screen or mock data is not a completed P0 feature.
