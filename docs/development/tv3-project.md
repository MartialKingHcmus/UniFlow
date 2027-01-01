# TV3 Nguyễn Quốc Nam — start here

> **[Đặc tả TV3 hiện hành](../../members/tv3-project.html#scope-update)** · [SCHEMA_V2.md](../schema/SCHEMA_V2.md) gồm đúng 5 nghiệp vụ cốt lõi: `11` Phân tích đề và kế hoạch · `12` Phân công và workload · `13` Kanban và nghiệm thu · `14` Lịch họp · `15` Biên bản và quyết định (AI dùng tại `11`, `15`; cảnh báo trễ/bị chặn giữ làm quy tắc phụ trợ ở `12`/`13`). Nội dung bên dưới là ghi chú bàn giao lịch sử baseline v3.1 để truy vết mã cũ.

Local P0 implementation and run/test commands: [TV3 MVP guide](TV3_MVP.md).
P1 branch implementation, integration limits and checks: [TV3 P1](TV3_P1.md).

Business owner and editable area: `feature.project`. Read [baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), and your [website page](../../members/tv3-project.html). Full feature IDs, screens, priority and acceptance stay there.

- **P0 first:** F3.01 Project, F3.02 Team, F3.03 Invite, F3.06 manual assignment, F3.07 Kanban, F3.08 Task detail, F3.09 Milestone, F3.14 Dashboard.
- **Branch:** `feature/tv3-project` from `develop`.
- **Consume:** CourseRepository from TV4, AvailabilityRepository from TV1, FileRepository from TV2.
- **Provide:** ProjectSummaryRepository and deadline/linked event contract to TV1/TV5.
- **Fake dependencies:** FakeCourseRepository, FakeAvailabilityRepository, FakeFileRepository; never ship fake data as real.
- **Coordination:** TV1 opt-in free/busy; TV2 project files; Tech Lead role rules.
- **Fallback:** F3.04/05 analyzer: manual task draft; F3.06 manual assignment; meeting poll if no shared availability; manual minutes if transcript or AI is unavailable.
- **Shared files:** request PR review for RootNavGraph, Gradle, Manifest, design system, Firebase rules/config and core contracts; do not change another owner's feature package unilaterally.
- **Build/test:** from `android/`, run `.\\gradlew.bat assembleDebug` and `.\\gradlew.bat testDebugUnitTest`; add tests for nontrivial rules and permission cases. Functions owner also runs `npm run build` and `npm test` in `functions/`.
- **Done:** meet [Definition of Done](DEFINITION_OF_DONE.md); a skeleton screen or mock data is not a completed P0 feature.

## F3.10 and F3.11 implementation order

1. In screen 3.2, let Owner/Leader add and open the Google Meet link for a confirmed meeting. Keep task comments in screen 3.4.
2. In P1, let Owner/Leader paste an approved transcript or meeting notes to generate a draft. Show discussion topics, open issues, decisions and action items. Require review before publication to project members. Keep a manual editor available if AI fails.
3. In P2, test importing permitted Meet transcripts and transcribing an authorized meeting recording. Verify Vietnamese input, account eligibility, OAuth, storage cleanup and quota before enabling. Inform participants and obtain agreement before recording, transcribing or sending content to AI. [Meet artifacts](https://developers.google.com/workspace/meet/api/guides/artifacts)

The text/manual flow is locally implemented on `tv3-p1` with Emulator authorization coverage. Device acceptance and shared integration remain pending. Use sample transcripts until external integrations are ready. [Proposed schema](../schema/projects-and-tasks.md#biên-bản-họp-f311--đề-xuất) · [Proposed callable contracts](../api/README.md#tv3-meeting-minutes--proposed)
