# TV4 Trương Lê Vũ Hoàng — start here

> **[Đặc tả TV4 hiện hành](../../members/tv4-performance.html#scope-update)** · [SCHEMA_V2.md](../schema/SCHEMA_V2.md) gồm đúng 5 nghiệp vụ cốt lõi: `16` Phân tích điểm và mô phỏng GPA · `17` Nhập chương trình đào tạo · `18` Degree audit · `19` Biên soạn báo cáo học tập · `20` Rèn luyện và minh chứng (AI chỉ hỗ trợ trích xuất PDF/ảnh tại `17`). Nội dung bên dưới là ghi chú bàn giao lịch sử baseline v3.1 để truy vết mã cũ.

Business owner and editable area: `feature.performance`. Read [baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), and your [website page](../../members/tv4-performance.html). Full feature IDs, screens, priority and acceptance stay there.

- **P0 first:** F4.01 Curriculum, F4.03 Roadmap, F4.05 Results, F4.06 Assessments, F4.09 GPA, F4.10 Goal, F4.12 Conduct, F4.15 Graduation tracker.
- **Branch after develop exists:** `feature/tv4-performance`.
- **Consume:** FileRepository from TV2 for evidence.
- **Provide:** CourseRepository, SemesterRepository to TV1/TV2/TV3; AcademicSummaryRepository to TV5.
- **Fake dependencies:** FakeCourseRepository, FakeSemesterRepository, FakeAcademicSummaryRepository, FakeFileRepository; never ship fake data as real.
- **Coordination:** Cohort rules need verification; TV2 evidence files; TV5 eligibility.
- **Fallback:** No generative AI in MVP; manual syllabus entry.
- **Shared files:** request PR review for RootNavGraph, Gradle, Manifest, design system, Firebase rules/config and core contracts; do not change another owner's feature package unilaterally.
- **Build/test:** from `android/`, run `.\\gradlew.bat assembleDebug` and `.\\gradlew.bat testDebugUnitTest`; add tests for nontrivial rules and permission cases. Functions owner also runs `npm run build` and `npm test` in `functions/`.
- **Done:** meet [Definition of Done](DEFINITION_OF_DONE.md); a skeleton screen or mock data is not a completed P0 feature.
