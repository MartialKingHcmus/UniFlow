# TV1 Võ Minh Khoa — start here

> **[Đặc tả TV1 hiện hành](../../members/tv1-academic.html#scope-update)** · [SCHEMA_V2.md](../schema/SCHEMA_V2.md) gồm đúng 5 nghiệp vụ cốt lõi: `01` Thời khóa biểu và xung đột · `02` Deadline và workload · `03` Time blocking · `04` Kết nối lịch ngoài · `05` Lịch ngoài app và ghi nhanh (không dùng Generative AI). Nội dung bên dưới là ghi chú bàn giao lịch sử baseline v3.1 để truy vết mã cũ.

Business owner and editable area: `feature.academic`. Read [baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), and your [website page](../../members/tv1-academic.html). Full feature IDs, screens, priority and acceptance stay there.

- **P0 first:** F1.01 Dashboard, F1.02 Timetable, F1.04 Calendar, F1.05 Deadline, F1.07 conflicts, F1.11 reminders.
- **Branch after develop exists:** `feature/tv1-academic`.
- **Consume:** CourseRepository and SemesterRepository from TV4; ProjectSummaryRepository from TV3.
- **Provide:** AvailabilityRepository and LinkedEventRepository to TV3/TV5.
- **Fake dependencies:** FakeCourseRepository, FakeSemesterRepository, FakeProjectSummaryRepository; never ship fake data as real.
- **Coordination:** TV4 course/semester; TV3 project deadlines; TV5 opportunity dates.
- **Fallback:** F1.06 scanner manual entry; F1.08/09 scheduling by rules.
- **Shared files:** request PR review for RootNavGraph, Gradle, Manifest, design system, Firebase rules/config and core contracts; do not change another owner's feature package unilaterally.
- **Build/test:** from `android/`, run `.\\gradlew.bat assembleDebug` and `.\\gradlew.bat testDebugUnitTest`; add tests for nontrivial rules and permission cases. Functions owner also runs `npm run build` and `npm test` in `functions/`.
- **Done:** meet [Definition of Done](DEFINITION_OF_DONE.md); a skeleton screen or mock data is not a completed P0 feature.
