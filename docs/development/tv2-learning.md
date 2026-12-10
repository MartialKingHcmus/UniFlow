# TV2 Huỳnh Vĩnh An — start here

Business owner and editable area: `feature.learning; web-upload/; document contract proposals`. Read [baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), and your [website page](../../members/tv2-learning.html). Full feature IDs, screens, priority and acceptance stay there.

- **P0 first:** F2.01 My Courses, F2.02 Library, F2.03 mobile upload, F2.04 Web Upload, F2.05 viewer, F2.08 Notes.
- **Branch after develop exists:** `feature/tv2-learning`.
- **Consume:** CourseRepository and SemesterRepository from TV4.
- **Provide:** FileRepository and document metadata to TV3/TV4/TV5; Gemini client proposal to AI owners.
- **Fake dependencies:** FakeCourseRepository, FakeSemesterRepository, FakeFileRepository; never ship fake data as real.
- **Coordination:** TV4 course IDs; Tech Lead Firebase setup and rules; TV3 project file roles.
- **Fallback:** Tutor/summary/quiz remain manual notes/cards/quiz when AI unavailable.
- **Shared files:** request PR review for RootNavGraph, Gradle, Manifest, design system, Firebase rules/config and core contracts; do not change another owner's feature package unilaterally.
- **Build/test:** from `android/`, run `.\\gradlew.bat assembleDebug` and `.\\gradlew.bat testDebugUnitTest`; add tests for nontrivial rules and permission cases. Functions owner also runs `npm run build` and `npm test` in `functions/`.
- **Done:** meet [Definition of Done](DEFINITION_OF_DONE.md); a skeleton screen or mock data is not a completed P0 feature.
