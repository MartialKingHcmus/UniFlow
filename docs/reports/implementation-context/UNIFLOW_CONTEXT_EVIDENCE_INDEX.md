# UNIFLOW — CONTEXT EVIDENCE INDEX (TRA CỨU ĐƯỜNG DẪN, SHA & `NOT_VERIFIED`)

> Chỉ mục chứng cứ phục vụ AI Architect đối chiếu nhanh toàn bộ nhận định trong 3 tài liệu còn lại (`UNIFLOW_IMPLEMENTATION_CONTEXT.md`, `UNIFLOW_V2_FEATURE_GAP_MATRIX.md`, `UNIFLOW_V2_TRANSITION_ROADMAP.md`).  
> **Snapshot timestamp:** 21/12/2026 (UTC+7).

---

## 1. Sổ cái Git Refs, Full SHAs, Stash & Backup

| Loại | Ref / Worktree | Full SHA | Trạng thái / Ghi chú |
|---|---|---|---|
| Base chính | `main` / `origin/main` | `2bbe67f45f8e8cfa53ca79cfc9f5cd6dc80f97f6` | `100` commit phía sau `origin/develop` |
| **Baseline tích hợp** | `develop` / `origin/develop` | `6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4` | Merge PR #20 (17/12/2026) |
| Root HEAD | `feature/tv1-academic` (`D:/UniFlow`) | `d77bbf0139f70073f9d7efa393f8359cf03105be` | Phân kỳ `112/7` vs `origin/develop`, `dirty=55` |
| Backup | `backup/tv1-academic-before-split-20261214` | `d77bbf0139f70073f9d7efa393f8359cf03105be` | Bảo toàn nguyên trạng |
| Stash | `stash@{0}` | `ba899cc5de685d1e120b6ffec179d6e016f4d6ec` | `2026-12-14 17:16:13 +0700` — WIP trước tách Foundation/TV1 |
| Local WIP branch | `feat/product-readiness-ui-crud` (`build/product-readiness`) | `148b52a2405614bcafa6270992c746ca2e84208f` | `0/7` vs `origin/develop`, `dirty=0`, chưa push |
| Open PR #18 | `origin/feature/tv5-career-p1` | `f6d72208fbde36f0052f8f504fea02461b4c682d` | `69/8` vs `origin/develop`, 49 files |
| Open PR #22 | `origin/feature/tv3-p1-workspace-appearance` | `2c4be0441f4bd180efac3042891570285917bc16` | `0/16` vs `origin/develop`, 110 files |
| Unmerged Remote | `origin/tv3-p1-supabase` | `92c0eb50790155cb47f28a9a2dc7a80acf9f1a37` | `0/49` vs `origin/develop`, 198 files |
| Unmerged Remote | `origin/feature/tv2-an-document-viewer` | `9c162b84dd8caa5579b01da0e0e2b87b1209feab` | `0/14` vs `origin/develop`, 44 files |
| Unmerged Remote | `origin/feature/tv2-an-smart-notes` | `521e2b9871f45f2cdd8dc96b2e57ec78129a1071` | `76/12` vs `origin/develop`, 86 files |
| Unmerged Remote | `origin/feature/tv2-an-quiz-flashcards-progress` | `05a4ed5fe95d36ca394869829856c949526c5f5d` | `76/18` vs `origin/develop`, 112 files |
| Unmerged Remote | `origin/feature/tv2-an-web-upload` | `b8b75abd3b7fcb7c090f852a558bf9585382219e` | `88/1` vs `origin/develop`, 11 files |
| Worktree dirty | `D:/UniFlow/build/develop-demo` (`develop`) | `6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4` | `dirty=16` (14 tracked UI + `StudyJournalComponents.kt` + `drawable-nodpi/`) |
| Worktree clean | `chore-sdk-baseline-worktree` (`chore/android-sdk-baseline`) | `7b098777a362aaad5c3f17eb2d4c1f7add12e77d` | PR #21 |
| Worktree clean | `firebase-foundation` (`feature/firebase-foundation`) | `184f5ceacb1a23cc4717e2b10e0cde33a5f672cc` | — |
| Worktree clean | `main-review` (DETACHED) | `31676d78a6f450f3ff35a86ef99b9171897ff6d9` | — |
| Worktree clean | `pr-evidence-publish` (DETACHED) | `2bbe67f45f8e8cfa53ca79cfc9f5cd6dc80f97f6` | — |
| Worktree clean | `shared-development-environment` (`fix/shared-development-environment`) | `d2425b09d9cec31db4a812eddc54bf836ccc9556` | A03 |
| Worktree clean | `shared-firebase-storage-foundation` (`fix/shared-firebase-storage-foundation`) | `f9af1250b551d2645e39e793fc0a430d3aac9556` | PR #17 |
| Worktree clean | `shared-foundation-v1` (`docs/shared-foundation-v1`) | `17675fa740360840dc70e28ab07b6cfee94709b7` | PR #14 |
| Worktree dirty | `shared-governance` (`chore/shared-governance`) | `8c314a24a99a6475f1d85c6eeb25ed56dbd7d8d5` | PR #10, `dirty=1` (`D UniFlow.zip`) |
| Worktree clean | `tv1-a04-a05-worktree` (`feat/foundation-a04-a05-tv1-rules`) | `fade9c971fa3b5a10ac09bee9cf8cafa47b8aa20` | PR #20 |
| Worktree dirty | `tv1-timetable-worktree` (`feature/tv1-timetable-conflict-p0`) | `ef84671b63a3defd4838e271b29cfbe1a7d6e2c4` | PR #19, `dirty=4` untracked |
| Worktree clean | `tv3-meeting-publish` (DETACHED) | `4790a88cf2ea4a19764e3f96e76d26296e3d57a7` | — |

### Các nhánh remote khác trên `origin` (đã merge hoặc lịch sử)

- `origin/chore/repo-setup @ c9578eb`, `origin/docs/redesign-website @ e62121f`, `origin/feature/tv2-an-document-library @ 4861823`, `origin/feature/tv2-an-my-courses @ 48dd9db`, `origin/feature/tv3-project @ 376b94d`, `origin/feature/tv4-hoang-conduct-score @ 5126576`, `origin/feature/tv4-hoang-goal-simulator @ 1faaa36`, `origin/feature/tv4-hoang-gpa-calculator @ b190018`, `origin/feature/tv4-hoang-performance @ 1fd0486`, `origin/feature/tv4-hoang-roadmap-results-progress @ 9f01d65`, `origin/feature/tv5-career @ fb34956`.

---

## 2. Chỉ mục Tài liệu chuẩn (Authoritative) vs Tài liệu lịch sử

| Vai trò | Đường dẫn | Ghi chú mức độ đọc / hiệu lực |
|---|---|---|
| **Không tồn tại** | `AGENTS.md` | Không có ở root `D:\UniFlow` lẫn trên `origin/develop` |
| **Hiện hành (V2 Frozen)** | `docs/schema/SCHEMA_V2.md` (206L) | Nguồn chuẩn dữ liệu duy nhất cho `01–25` |
| **Hiện hành (V2 Frozen)** | `docs/reports/UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md` (214L) | Đọc toàn bộ; ghi nhận `LOCKED / READY / PENDING / NOT READY`, 14 dry-run, 7 PoC |
| **Hiện hành (V2 Frozen)** | `docs/UNIFLOW_PLAN_CURRENT.html`, `docs/UNIFLOW_ENGINEERING_V2.html`, `members/tv1..tv5.html`, `index.html` | Đang nằm dirty trên `D:\UniFlow @ d77bbf0` (chưa merge vào `origin/develop`) |
| **Snapshot tiến độ** | `BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md` (516L) | Đọc toàn bộ; nguồn chính cho PR #1–#22 & 4 lớp tiến độ |
| **Readiness local** | `build/product-readiness/docs/reports/PRODUCT_READINESS_IMPLEMENTATION_REPORT.md` (41L) & `PRODUCT_READINESS_AUDIT.md` (35L) | Đọc toàn bộ; ghi nhận `185/185` JVM pass & `DeadlineRuntimeTest` ANR |
| **Roadmap Foundation** | `build/develop-demo/docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md` (194L) | Đọc toàn bộ; lưu ý viết ngày 14/12 (trước PR #20/#21) |
| **Unmerged TV3 Supabase** | `origin/tv3-p1-supabase:docs/development/TV3_SUPABASE.md` | Đọc phần đầu; định danh project/ref đã được ẩn khi trích dẫn |
| **Lịch sử (v3.1)** | `UniFlow_Project_Scope_and_Development_Guide_v3.1.md` (1.187L), `docs/reports/UniFlow_KeHoach_PhanCong_NhiemVu.html` (3.269L) | Theo Final Audit: **chỉ quét cấu trúc, đếm 74 mã `F` và kiểm từ khóa bị loại bỏ — không tuyên bố đọc nguyên văn từng đoạn** |
| **Lịch sử (v0)** | 9 file `docs/schema/*.md` cũ (`academic-events.md` .. `timetable-class-events.md`) | Giữ truy vết code/PR cũ trên `origin/develop` |

---

## 3. Chỉ mục Mã nguồn AS-IS (`origin/develop @ 6460d7a`)

### 3.1. Android Core, App Shell & Shared Foundation

- `android/app/src/main/java/vn/hcmus/uniflow/UniFlowApplication.kt` (16L): `UniFlowApplication` (L7)
- `android/app/src/main/java/vn/hcmus/uniflow/MainActivity.kt` (96L): `MainActivity` (L30), `save()` (L59)
- `android/app/src/main/java/vn/hcmus/uniflow/navigation/RootNavGraph.kt` (77L): `RootNavGraph` (L36); `NavRoutes.kt` (6L): `NavRoutes` (L3)
- `android/app/src/main/java/vn/hcmus/uniflow/core/firebase/FirebaseServices.kt` (105L): `object FirebaseServices` (L24), `initialize()` (L52), `personalDocumentStorageReference()` (L92)
- `android/app/src/main/java/vn/hcmus/uniflow/core/auth/SessionCoordinator.kt` (101L): `SessionScope` (L15), `SessionState` (L27), `SessionCoordinator` (L38), `signOut()` (L64)
- `android/app/src/main/java/vn/hcmus/uniflow/core/auth/AuthRepository.kt` (19L) & `FirebaseAuthRepository.kt` (51L)
- `android/app/src/main/java/vn/hcmus/uniflow/core/firebase/FirestoreAcademicReferences.kt` (71L): `FirestoreCourseRepository` (L14), `FirestoreSemesterRepository` (L36)
- `android/app/src/main/java/vn/hcmus/uniflow/core/firebase/FirestoreProjectSummaries.kt` (23L): `FirestoreProjectSummaries` (L10)
- `android/app/src/main/java/vn/hcmus/uniflow/core/model/SharedContracts.kt` (23L), `SharedRepositories.kt` (27L), `FakeRepositories.kt` (33L)
- `android/app/src/main/java/vn/hcmus/uniflow/core/settings/UserSettingsRepository.kt` (42L)
- `android/app/src/main/java/vn/hcmus/uniflow/core/designsystem/theme/UniFlowTheme.kt`, `UniFlowIcons.kt`, `DialogSystemBars.kt`

### 3.2. Backend, Security Rules, Hosting, Gradle & CI

- `android/gradle/wrapper/gradle-wrapper.properties` (10L): Gradle `9.6.0`
- `android/gradle/libs.versions.toml` (50L): AGP `9.4.1`, Kotlin `2.2.10`, Compose BOM `2026.09.00`, Firebase BOM `34.19.0`, DataStore `1.3.0`
- `android/app/build.gradle.kts` (98L): `compileSdk = release(37)`, `targetSdk = 36`, `minSdk = 24`, Java `VERSION_11`
- `firebase/firebase.json` (25L): Ports `9099 / 8080 / 9199 / 5001 / 5000`
- `firebase/firestore.rules` (150L): `validClassEvent` (L32–L60), `validEvent` (L61–L69), `validDeadline` (L70–L92), `users/{uid}` deny (L93–L94), `deadlines` (L112–L117), `projects` read-only member (L129–L140), `opportunities` (L141–L144)
- `firebase/storage.rules` (20L): `member(projectId)` không kiểm `deleted != true` (L5–L7), `/users/{uid}/documents/` `< 20 MiB` (L8–L12), `/projects/` `write: if false` (L13–L16)
- `firebase/firestore.indexes.json` (5L): rỗng `[]`
- `functions/package.json` (19L): `node 22`, `firebase-admin ^14.5.1`, `firebase-functions ^7.4.0`, `typescript ^5.9.3`
- `functions/src/index.ts` (37L): export `projectCommand/createInvite/respondInvite` + stubs fail-closed + `sepayWebhook` (501)
- `functions/src/project/commands.ts` (214L), `validation.ts`, `shared/validation.ts`, `ai/geminiClient.ts` (29L)
- `web-upload/`: chỉ 3 files (`.env.example`, `README.md`, `public/index.html`) — không có `package.json`
- `.github/workflows/android-build.yml` (Temurin JDK 25, chỉ `assembleDebug`), `functions-ci.yml` (Node 22), `deploy.yml` (GitHub Pages), `.github/CODEOWNERS` (comment-only)

### 3.3. 5 Phân hệ Android (`origin/develop @ 6460d7a`)

- **Academic (TV1 — 9 files):** `feature/academic/` (`ClassSession`, `TimetableRepository`, `FirestoreTimetableRepository`, `FirestoreClassSessionMapper`, `DetectScheduleConflict`, `TimetableScreen`, `TimetableViewModel`, `AcademicNavGraph` [42L], `AcademicPlaceholderScreen`).
- **Learning (TV2 — 60 files):** `feature/learning/` (`LearningContainer` [151L — `MOCK`, `FIREBASE` throws `NotImplementedError`], `LearningDataMode`, `Fake*Repository`, `MyCoursesScreen`, `DocumentLibraryScreen`, `LearningPlaceholderScreen`, 13 use cases, `LearningNavGraph` [101L]).
- **Project (TV3 — 9 files):** `feature/project/` (`ProjectRepository` [80L — `FirebaseProjectRepository`], `ProjectInput`, `ProjectModels`, `ProjectComponents`, `ProjectEditors`, `ProjectScreen`, `ProjectValidationText`, `ProjectViewModel`, `ProjectNavGraph` [27L]).
- **Performance (TV4 — 25 files):** `feature/performance/` (`FakePerformanceRepository`, `PerformanceRepository`, `CalculateGpaUseCase`, `CalculateProgressUseCase`, `SimulateGraduationUseCase`, 5 screens, `PerformanceNavGraph` [66L], `PerformancePlaceholderScreen`).
- **Career (TV5 — 32 files):** `feature/career/` (`CareerServiceLocator` [51L global object], `InMemoryCareerDataSource`, `CareerRepositoryImpl`, `CareerLinkedEventRepository` [63L], `CareerNavGraph` [14L], `CareerShellScreen`, 5 screens + `CareerRoadmapP1Screen`).
- **Support (2 files):** `feature/support/` (`SupportNavGraph`, `SupportPlaceholderScreen`).

---

## 4. Chỉ mục Tài sản trên Nhánh chưa merge

- **`feat/product-readiness-ui-crud @ 148b52a` (24 files):** `UniFlowComponents.kt` (160L), `FirestoreDeadlineRepository.kt` (125L), `Deadline.kt` (63L), `DeadlineRepository.kt` (15L), `DeadlineScreen.kt` (190L), `DeadlineViewModel.kt` (107L), `AcademicOverview.kt` (234L), `DeadlineDatesTest.kt`, `DeadlineRuntimeTest.kt` (121L), `DeleteDocumentUseCase.kt` guard, session-scoped `CareerServiceLocator`/`CareerNavGraph`.
- **PR #22 `origin/feature/tv3-p1-workspace-appearance @ 2c4be04` (110 files):** `AppSurfaces.kt` (365L), `SettingsScreen.kt` (+599L), `MainActivity.kt` (+230L), `AppearanceFlowTest.kt` (116L), `ProjectStyleEvidenceTest.kt` (127L), `THIRD_PARTY_NOTICES.md`. **6 file trùng với `product-readiness`:** `MainActivity.kt`, `UniFlowTheme.kt`, `CareerShellScreen.kt`, `PerformanceNavGraph.kt`, `ProjectScreen.kt`, `RootNavGraph.kt`.
- **PR #18 `origin/feature/tv5-career-p1 @ f6d7220` (49 files):** `AnalyzeSkillGapUseCase.kt` (101L), `CheckEligibilityUseCase.kt` (142L), `FilterAndRankOpportunitiesUseCase.kt` (141L), `RoadmapModels.kt` (38L), `SkillGapModels.kt` (17L).
- **`origin/tv3-p1-supabase @ 92c0eb5` (198 files):** `supabase/functions/project-api/{bootstrap,callable,files,handler,index,storage}.ts`, `supabase/migrations/202612190001_private_project_files.sql`, `supabase/tests/*.test.ts`, `ProjectCallable.kt`, `FirebaseProjectFiles.kt`, `ProjectSupabaseSdkTest.kt`, `ProjectFilesSdkTest.kt`, `functions/src/ai/{draftNewProject,projectGemini}.ts`, `ProjectMeetings.kt`, `MeetingReminders.kt`, `TaskReminderWorker.kt`, `ProjectTasksWidget.kt`, `docs/development/{TV3_SUPABASE,TV3_P1,APP_APPEARANCE,PROJECT_UPLOAD_OPTIONS}.md`, `docs/reports/pr-evidence/images/tv3/p1-*/`.
- **`origin/feature/tv2-an-*`:** `viewer` (`AndroidPdfPageSource.kt` 151L, `ViewerContent.kt` 55L, sample assets), `smart-notes` (`MarkdownBlock.kt` 53L, `NoteItem.kt`), `quiz-flashcards-progress` (`FlashcardModels.kt` 25L, `LearningHistoryModels.kt` 20L), `web-upload` (`web-upload/public/js/*.js`, `css/style.css`, `tests/web-upload.test.mjs` 311L).

---

## 5. Chỉ mục Test Suites & Ảnh UI Evidence (`origin/develop @ 6460d7a`)

- **33 JVM unit test files:** Core (5: `Example`, `AuthInput`, `SessionCoordinator`, `FirestoreAcademicReferences`, `UserSettings`), TV1 (4), TV2 (12), TV3 (2), TV4 (6), TV5 (4).
- **8 Android instrumentation files:** `ExampleInstrumentedTest`, `AuthScreenTest`, `FirebaseStorageFoundationInstrumentedTest`, `AccountSettingsTest`, `SettingsFlowTest`, `FirestoreTimetableInstrumentedTest`, `ProjectFormsTest`, `ProjectRuntimeEvidenceTest`.
- **2 Functions tests:** `functions/tests/project-validation.test.mjs`, `validation.test.mjs`.
- **4 Firebase scripts:** `firebase/tests/{emulator-smoke,project-mvp-smoke,storage-smoke,write-demo-google-services}.mjs`.
- **67 Screenshot files** dưới `docs/reports/pr-evidence/images/`:
  - `tv1/` (13 files): 8 ảnh `f102-*` / `f107-*` + 5 ảnh `a04-01..05`.
  - `tv2/` (8 files): 3 ảnh `f201-*` + 2 ảnh `f202-*` + 3 ảnh `f203-*` (mock).
  - `tv3/` (17 files): `cloud-auth.png` + 16 ảnh trong `review-2026-12-17/`.
  - `tv4/` (5 files): `f401`, `f405`, `f410`, `f412`, `f415`.
  - `tv5/` (24 files): 5 ảnh `p0-f5*` + 19 ảnh `p0-rereview-01..19`.

---

## 6. Nguồn không truy cập được & Sổ cái `NOT_VERIFIED`

| Hạng mục | Lý do / Phạm vi | Trạng thái |
|---|---|---|
| Live GitHub PR review decisions, comments, CI status checks (PR #18, #22) | `gh` CLI **không được cài** trên máy; chỉ dựa vào local Git refs + `BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md` | **`NOT_VERIFIED`** |
| **7 Technical PoCs** (JWT/Storage, Edge tx, Gemini Free, ICS/MSAL, Widget/Wallpaper, Crawl CTSV/FIT, Quy chế HCMUS) | Chưa được chạy nghiệm thu chính thức toàn repo | **`NOT_VERIFIED`** |
| `DeadlineRuntimeTest` trên `feat/product-readiness-ui-crud @ 148b52a` | 3 lượt instrumentation gặp ANR/process crash trước khi chạy test | **`NOT_VERIFIED`** |
| Build/test/runtime của `origin/tv3-p1-supabase @ 92c0eb5`, PR #22 `2c4be04`, PR #18 `f6d7220`, 4 nhánh `origin/feature/tv2-an-*`, và WIP `build/develop-demo` | Không chạy Gradle/tests/builds trong lượt read-only snapshot này | **`NOT_VERIFIED`** |
| 14 kết quả thuật toán V2 dry-run (chỉ chạy Node.js, chưa port sang Kotlin JUnit) | Không thay thế Android JVM unit test trên Kotlin source | **`NOT_VERIFIED` (Kotlin)** |
| Live Firebase Cloud Spark, Supabase Free, Gemini Free Tier, thiết bị thật toàn app | Chưa có biên bản kiểm chứng end-to-end toàn bộ 25 nghiệp vụ trên cloud/device | **`NOT_VERIFIED`** |
| Đọc nguyên văn `UniFlow_Project_Scope_and_Development_Guide_v3.1.md` & `UniFlow_KeHoach_PhanCong_NhiemVu.html` | Theo Final Audit chỉ quét cấu trúc, đếm 74 mã `F` và kiểm từ khóa bị loại bỏ | **Structure-scanned only** |
| Kết quả chi tiết `review` PR #21 (quota GitHub API lúc lập báo cáo tiến độ) | Chỉ xác nhận trạng thái `merged` | **`NOT_VERIFIED`** |
