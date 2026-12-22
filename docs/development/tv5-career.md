# TV5 Trần Tiến Đạt — start here

> **[Đặc tả TV5 hiện hành](../../members/tv5-career.html#scope-update)** · [SCHEMA_V2.md](../schema/SCHEMA_V2.md) gồm đúng 5 nghiệp vụ cốt lõi: `21` CV–JD matching · `22` Roadmap kỹ năng · `23` Cơ hội và eligibility · `24` Application lifecycle · `25` CV/portfolio minh chứng (rule-based, không dùng Generative AI). Nội dung bên dưới là ghi chú bàn giao lịch sử baseline v3.1 để truy vết mã cũ.

Business owner and editable area: `feature.career`. Read [baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), and your [website page](../../members/tv5-career.html). Full feature IDs, screens, priority and acceptance stay there.

- **P0 first:** F5.01 Explorer, F5.02 Goal, F5.03 Skill profile, F5.08 Opportunity Hub, F5.10 manual import, F5.13/14 Applications, F5.15 Portfolio, F5.16 Certificates.
- **Branch after develop exists:** `feature/tv5-career`.
- **Consume:** AcademicSummaryRepository from TV4, ProjectSummaryRepository from TV3, FileRepository from TV2.
- **Provide:** Selected opportunity LinkedEventRepository to TV1.
- **Fake dependencies:** FakeAcademicSummaryRepository, FakeProjectSummaryRepository, FakeFileRepository, FakeLinkedEventRepository; never ship fake data as real.
- **Coordination:** TV4 academic summary; TV3 opt-in project data; TV1 calendar; source permissions.
- **Fallback:** Manual opportunity import and rule filter; no crawler or AI prerequisite.
- **Shared files:** request PR review for RootNavGraph, Gradle, Manifest, design system, Firebase rules/config and core contracts; do not change another owner's feature package unilaterally.
- **Build/test:** from `android/`, run `.\\gradlew.bat assembleDebug` and `.\\gradlew.bat testDebugUnitTest`; add tests for nontrivial rules and permission cases. Functions owner also runs `npm run build` and `npm test` in `functions/`.
- **Done:** meet [Definition of Done](DEFINITION_OF_DONE.md); a skeleton screen or mock data is not a completed P0 feature.
