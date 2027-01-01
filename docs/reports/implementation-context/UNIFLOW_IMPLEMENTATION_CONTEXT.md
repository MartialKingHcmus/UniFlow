# UNIFLOW — IMPLEMENTATION CONTEXT (AS-IS & TRANSITION BASELINE)

> **Tài liệu bàn giao ngữ cảnh kỹ thuật cho AI Architect bên ngoài repository.**  
> **Ngày thu thập:** 21/12/2026 (UTC+7) · **Nhóm:** Group 08 – TabToCode · **Học phần:** CSC13009 (ĐH Khoa học Tự nhiên – ĐHQG-HCM)  
> **Mốc tích hợp chuẩn (`origin/develop`):** `6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4`  
> **Trạng thái tài liệu:** Read-only snapshot. Không sửa mã nguồn sản phẩm, không sửa tài liệu V2 đã khóa, không thực hiện thao tác Git mutating, không chạy Gradle/test/PoC.  
> **Ghi chú bảo mật:** Mọi email kiểm thử, mật khẩu, token, API key, khóa dịch vụ, `google-services.json` và định danh project đám mây riêng tư đều được ẩn/thay bằng placeholder (`<account-a>`, `<account-b>`, `<firebase-project-id>`, `<supabase-project-ref>`).

---

## 1. Executive Context & Trạng thái đóng băng kế hoạch V2

UniFlow **không phải dự án greenfield**. Trước khi nhóm điều chỉnh kế hoạch từ **Baseline v3.1** (74 mã `F1.xx–F5.xx`) sang **V2** (5 phân hệ × 5 nghiệp vụ = **25 nghiệp vụ cốt lõi `01–25`**), repository đã có:

- Shared Foundation & Technical Governance (PR #10, #14), Firebase SDK wiring gồm Auth, Firestore, Functions và Storage SDK (PR #17).
- `SessionCoordinator` / `SessionScope` theo UID và cô lập navigation khi đổi tài khoản (PR #20).
- **161 file Kotlin main**, **33 file JVM unit test**, **8 file instrumentation test** (`androidTest`), **11 file `functions/`**, **9 file `firebase/`**, **3 file `web-upload/`** trên `origin/develop @ 6460d7a`.
- **19 PR đã merge** (`#1–#12`, `#14–#17`, `#19–#21`), **2 PR đang mở** (`#18`, `#22`), **1 PR đóng không merge** (`#13`), **1 nhánh local chưa push** (`feat/product-readiness-ui-crud @ 148b52a`), và **nhiều nhánh remote chưa merge** (đặc biệt `origin/tv3-p1-supabase @ 92c0eb5` và 4 nhánh `origin/feature/tv2-an-*`).
- **14 Git worktree** đang tồn tại và được bảo toàn nguyên vẹn.

### 1.1. Trạng thái đóng băng kế hoạch V2 (theo `UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md`)

| Trục | Trạng thái | Ghi chú |
|---|---|---|
| **Business Scope** | `LOCKED` | 5 thành viên × 5 nghiệp vụ = 25 nghiệp vụ (`01–25`); AI chỉ tại `08, 09, 11, 15, 17` |
| **Implementation Specification** | `READY` | `SCHEMA_V2.md`, 15 mục đặc tả/nghiệp vụ, 12 nhóm Edge API đề xuất, 11 luồng contract |
| **Technical PoC (7/7)** | `PENDING` | **0/7 PoC được nghiệm thu chính thức** (riêng nhánh chưa merge `origin/tv3-p1-supabase` có prototype sớm cho PoC 1/2/3 cần xác minh lại) |
| **Product Acceptance** | `NOT READY` | TV2/TV4/TV5 còn mock/in-memory trên `develop`; TV3 còn phụ thuộc Firebase Callable Emulator; chưa kiểm chứng Cloud/thiết bị thật toàn app |

### 1.2. Phân công thành viên chuẩn (đối chiếu báo cáo tiến độ & Final Audit)

| Mã | Thành viên | Phân hệ V2 | Nghiệp vụ | Vai trò bổ sung |
|---|---|---|---|---|
| **TV1** | Võ Minh Khoa | Academic Planner & Smart Schedule | `01–05` | **Tech Lead**, Shared Foundation, Auth/Session, Rules/Security, Integration |
| **TV2** | Huỳnh Vĩnh An | Learning & Document Management | `06–10` | Personal Storage lifecycle, Web Upload tĩnh, AI tại `08–09` |
| **TV3** | Nguyễn Quốc Nam | Project & Team Management | `11–15` | Backend commands (Callable → Edge), ACL nhóm, AI tại `11, 15` |
| **TV4** | Trương Lê Vũ Hoàng | Academic Performance & Graduation Planning | `16–20` | Course/Semester/AcademicSummary producer, Degree Audit MRV, AI chỉ PDF/ảnh tại `17` |
| **TV5** | Trần Tiến Đạt | Student Growth & Career Development | `21–25` | Rule-based matching (không AI), Opportunity Cron, CV/Portfolio transactional |

> **Lưu ý lịch sử:** Một số tài liệu/báo cáo rất cũ có thể từng ghi nhầm thứ tự TV2/TV3. Tên nhánh thực tế (`origin/feature/tv2-an-*`, `origin/feature/tv3-*`), `BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md` và `UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md` xác nhận **TV2 = Huỳnh Vĩnh An**, **TV3 = Nguyễn Quốc Nam**.

### 1.3. Kiến trúc mục tiêu V2 (TO-BE) vs hiện trạng `origin/develop` (AS-IS)

| Tầng | AS-IS (`origin/develop @ 6460d7a`) | TO-BE (V2 Freeze) |
|---|---|---|
| **Auth** | Firebase Auth (Email/Password + Google Sign-In) | Giữ nguyên Firebase Auth + xác thực ID token tại Edge |
| **Primary Database** | Cloud Firestore (Emulator mặc định, Cloud opt-in) | Cloud Firestore **Spark** (`SCHEMA_V2.md`) |
| **Object Storage** | Firebase Storage SDK (`firebase-storage`) + `storage.rules` | **Supabase Storage Free (private)** qua Edge Signed URLs |
| **Backend / API** | Firebase Cloud Functions v2 Callables (`functions/src/project/commands.ts`) | **Supabase Edge Functions (Deno)** & **Cron** |
| **AI Provider** | `UnavailableGeminiClient` placeholder trong `functions/src/ai/geminiClient.ts` | **Gemini Developer API Free Tier** qua Edge (chỉ `08, 09, 11, 15, 17`) |
| **Web Upload** | `web-upload/public/index.html` stub (bản đầy đủ mock ở nhánh `tv2-an-web-upload`) | **Firebase Hosting tĩnh** upload vào Supabase private qua Edge |
| **Local Cache** | DataStore (settings) + `FakeLearningFileRepository` cacheDir | Firestore offline cache + Android `filesDir/cache_uid_{uid}/...` |
| **DI** | Thủ công (`FirebaseServices`, `LearningContainer`, `CareerServiceLocator`) | Chưa chốt giữ manual hay đổi Hilt/Koin (Pending Decision) |

---

## 2. Snapshot Git Repository, 14 Worktree & Nhánh chưa merge

**Kiểm tra ngày:** 21/12/2026. **`AGENTS.md`:** **KHÔNG tồn tại** tại root `D:\UniFlow` lẫn trên `origin/develop`. **`gh` CLI:** không được cài trên máy (`'gh' is not recognized`) — mọi trạng thái GitHub PR review/CI trực tiếp (ngoài thông tin ghi nhận trong `BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md`) được đánh dấu `NOT_VERIFIED`.

### 2.1. Core Refs & SHAs

| Ref | Full SHA | Ghi chú |
|---|---|---|
| `main` / `origin/main` | `2bbe67f45f8e8cfa53ca79cfc9f5cd6dc80f97f6` | Cũ hơn `origin/develop` **100 commit** (`0` ahead, `100` behind) |
| `develop` / `origin/develop` | `6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4` | **Baseline tích hợp chuẩn** (merge PR #20; commit ngày 17/12/2026) |
| `HEAD` (`D:\UniFlow`) | `d77bbf0139f70073f9d7efa393f8359cf03105be` | Branch `feature/tv1-academic`; **phân kỳ với `origin/develop`**: `112` commit phía `develop`, `7` commit phía `HEAD` |
| `feature/tv1-academic` | `d77bbf0139f70073f9d7efa393f8359cf03105be` | Nhánh TV1 cũ — **giữ nguyên, không reset** |
| `backup/tv1-academic-before-split-20261214` | `d77bbf0139f70073f9d7efa393f8359cf03105be` | Bản sao lưu trước khi tách Foundation/TV1 — **bảo toàn tuyệt đối** |
| `feat/product-readiness-ui-crud` | `148b52a2405614bcafa6270992c746ca2e84208f` | Local-only (không có remote), `0` behind / `7` ahead so với `origin/develop` |
| `stash@{0}` | `ba899cc5de685d1e120b6ffec179d6e016f4d6ec` | `2026-12-14 17:16:13 +0700` · `On feature/tv1-academic: WIP before splitting shared foundation and TV1` — **không pop/drop** |

### 2.2. Toàn bộ 14 Git Worktrees

| # | Worktree Path | Branch / Mode | Short SHA | Full SHA | Dirty Count | Nội dung & Mức bảo toàn |
|---|---|---|---|---|---|---|
| 1 | `D:/UniFlow` | `feature/tv1-academic` | `d77bbf0` | `d77bbf0139f70073f9d7efa393f8359cf03105be` | **55** | **Rất cao** — Chứa toàn bộ bản sửa tài liệu V2 đã đóng băng (`SCHEMA_V2.md`, `members/*.html`, `UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md`) + untracked cũ (`UniFlow-full.zip`, `ui-assets/`, `uniflow-ui-proposal.html`, `android/hs_err_pid20232.log`, `android/replay_pid20232.log`) |
| 2 | `D:/UniFlow/build/chore-sdk-baseline-worktree` | `chore/android-sdk-baseline` | `7b09877` | `7b098777a362aaad5c3f17eb2d4c1f7add12e77d` | 0 | Đã merge qua PR #21 (sạch) |
| 3 | `D:/UniFlow/build/develop-demo` | `develop` | `6460d7a` | `6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4` | **16** | **Cao** — 14 file UI tracked sửa (+1069/-311) trên `MainActivity`, `UniFlowTheme`, `RootNavGraph`, TV1–TV5 + 2 untracked (`StudyJournalComponents.kt`, `drawable-nodpi/`). Chưa commit, chưa test trên candidate này |
| 4 | `D:/UniFlow/build/firebase-foundation` | `feature/firebase-foundation` | `184f5ce` | `184f5ceacb1a23cc4717e2b10e0cde33a5f672cc` | 0 | Lịch sử Foundation (sạch) |
| 5 | `D:/UniFlow/build/main-review` | `DETACHED` | `31676d7` | `31676d78a6f450f3ff35a86ef99b9171897ff6d9` | 0 | Review snapshot (sạch) |
| 6 | `D:/UniFlow/build/pr-evidence-publish` | `DETACHED` | `2bbe67f` | `2bbe67f45f8e8cfa53ca79cfc9f5cd6dc80f97f6` | 0 | Snapshot `main` (sạch) |
| 7 | `D:/UniFlow/build/product-readiness` | `feat/product-readiness-ui-crud` | `148b52a` | `148b52a2405614bcafa6270992c746ca2e84208f` | 0 | **Rất cao** — 7 commit local sạch chưa push/PR (Theme + `UniFlowComponents`, Deadline Firestore CRUD, AcademicOverview/Calendar, Learning delete guard, Career session container) |
| 8 | `D:/UniFlow/build/shared-development-environment` | `fix/shared-development-environment` | `d2425b0` | `d2425b09d9cec31db4a812eddc54bf836ccc9556` | 0 | Môi trường A03 (sạch; cần rà delta trước khi dọn) |
| 9 | `D:/UniFlow/build/shared-firebase-storage-foundation` | `fix/shared-firebase-storage-foundation` | `f9af125` | `f9af1250b551d2645e39e793fc0a430d3aac9556` | 0 | Đã merge PR #17 (sạch) |
| 10 | `D:/UniFlow/build/shared-foundation-v1` | `docs/shared-foundation-v1` | `17675fa` | `17675fa740360840dc70e28ab07b6cfee94709b7` | 0 | Đã merge PR #14 (sạch) |
| 11 | `D:/UniFlow/build/shared-governance` | `chore/shared-governance` | `8c314a2` | `8c314a24a99a6475f1d85c6eeb25ed56dbd7d8d5` | 1 | Đã merge PR #10; có 1 dirty entry (`D UniFlow.zip`) |
| 12 | `D:/UniFlow/build/tv1-a04-a05-worktree` | `feat/foundation-a04-a05-tv1-rules` | `fade9c9` | `fade9c971fa3b5a10ac09bee9cf8cafa47b8aa20` | 0 | Đã merge PR #20 (sạch) |
| 13 | `D:/UniFlow/build/tv1-timetable-worktree` | `feature/tv1-timetable-conflict-p0` | `ef84671` | `ef84671b63a3defd4838e271b29cfbe1a7d6e2c4` | 4 | Đã merge PR #19; 4 mục untracked local (`android/.kotlin/`, `android/hs_err_pid30008.log`, `android/replay_pid30008.log`, `how e160650`) |
| 14 | `D:/UniFlow/build/tv3-meeting-publish` | `DETACHED` | `4790a88` | `4790a88cf2ea4a19764e3f96e76d26296e3d57a7` | 0 | Snapshot TV3 (sạch) |

> **Lưu ý:** Toàn bộ `D:/UniFlow/build/*` thực chất chứa worktree sống; không bao giờ chạy lệnh xóa thư mục `build/` hoặc `git clean` ở repo gốc.

### 2.3. Open PRs & Nhánh remote/local chưa merge (PHÁT HIỆN QUAN TRỌNG)

| Nhánh / PR | Ref & SHA | So với `origin/develop` | Quy mô diff | Nội dung chính & Lưu ý |
|---|---|---|---|---|
| **PR #18** (Open) | `origin/feature/tv5-career-p1` @ `f6d72208fbde36f0052f8f504fea02461b4c682d` | `69` behind / `8` ahead | 49 files (+2703/-203) | TV5 P1 in-memory: `AnalyzeSkillGapUseCase`, `CheckEligibilityUseCase`, `FilterAndRankOpportunitiesUseCase`, `RoadmapModels`. Base cũ (chưa có PR #19–#21). Review GitHub trực tiếp: `NOT_VERIFIED` |
| **PR #22** (Open) | `origin/feature/tv3-p1-workspace-appearance` @ `2c4be0441f4bd180efac3042891570285917bc16` | `0` behind / `16` ahead | 110 files (+4614/-545) | TV3 P1 workspace + app-wide UI (`AppSurfaces.kt`, `MainActivity.kt`, `SettingsScreen.kt`, avatar, theme). **Trùng 6 file** với `feat/product-readiness-ui-crud`. Review/CI trực tiếp: `NOT_VERIFIED` |
| **Local WIP Branch** (chưa PR) | `feat/product-readiness-ui-crud` @ `148b52a2405614bcafa6270992c746ca2e84208f` | `0` behind / `7` ahead | 24 files (+1305/-78) | `UniFlowComponents.kt`, `FirestoreDeadlineRepository.kt`, `DeadlineScreen.kt`, `AcademicOverview.kt` (Dashboard + Calendar cá nhân), Learning delete-ref guard, Career session scope. `DeadlineRuntimeTest` gặp ANR |
| **Unmerged Remote (Rất quan trọng)** | `origin/tv3-p1-supabase` @ `92c0eb50790155cb47f28a9a2dc7a80acf9f1a37` | `0` behind / `49` ahead | **198 files (+14901/-2493)** | **Mở rộng PR #22 với prototype Supabase Free thực tế:** `supabase/functions/project-api/` (Deno), `supabase/migrations/202612190001_private_project_files.sql`, `ProjectCallable.kt`, `FirebaseProjectFiles.kt`, `ProjectSupabaseSdkTest.kt`, `functions/src/ai/projectGemini.ts`, `draftNewProject.ts`, `ProjectTasksWidget.kt`, `MeetingReminders.kt`, `TaskReminderWorker.kt`, `docs/development/TV3_SUPABASE.md`, `TV3_P1.md`. **Chưa merge vào `develop`, chưa Tech Lead phê duyệt toàn repo, build/test trên máy hiện tại: `NOT_VERIFIED`** |
| **Unmerged Remote (TV2)** | `origin/feature/tv2-an-document-viewer` @ `9c162b84dd8caa5579b01da0e0e2b87b1209feab` | `0` behind / `14` ahead | 44 files (+2967/-9) | Document Viewer mock (`AndroidPdfPageSource`, `AndroidExternalDocumentOpener`, `ViewerContent`, sample assets, UI evidence). Build/test hiện tại: `NOT_VERIFIED` |
| **Unmerged Remote (TV2)** | `origin/feature/tv2-an-smart-notes` @ `521e2b9871f45f2cdd8dc96b2e57ec78129a1071` | `76` behind / `12` ahead | 86 files (+7295/-39) | Chứa nối tiếp Viewer + Smart Notes mock (`MarkdownBlock`, `NoteItem`, `NoteDraft`, `SyncState`, `FakeLearningRepository`). Base cũ |
| **Unmerged Remote (TV2)** | `origin/feature/tv2-an-quiz-flashcards-progress` @ `05a4ed5fe95d36ca394869829856c949526c5f5d` | `76` behind / `18` ahead | 112 files (+11651/-62) | Chứa nối tiếp Notes + Quiz/Flashcards/History mock (`FlashcardModels`, `LearningHistoryModels`, `MockSeed` mở rộng). Base cũ |
| **Unmerged Remote (TV2)** | `origin/feature/tv2-an-web-upload` @ `b8b75abd3b7fcb7c090f852a558bf9585382219e` | `88` behind / `1` ahead | 11 files (+2831/-5) | Ứng dụng Web Upload tĩnh đầy đủ trên mock (`app.js`, `auth.js`, `documents.js`, `uploader.js`, `validator.js`, `style.css`, `tests/web-upload.test.mjs` 311L). Base rất cũ |

### 2.4. Tóm tắt PR đã merge / đóng (`#1–#21`, theo `BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md`)

- **Merged (19):** `#1–#6, #9` (setup/nền ban đầu), `#7` (TV4 GPA/goal/conduct), `#8` (TV5 Career P0, opt-in Calendar OFF), `#10` (Governance), `#11` (TV2 My Courses mock), `#12` (TV4 Roadmap/Results/Progress), `#14` (Shared Foundation v1.0), `#15` (TV2 Document Library mock + FileRepository abstraction), `#16` (TV3 Project MVP + Callables + Settings/Auth), `#17` (Firebase Storage SDK Foundation), `#19` (TV1 Timetable + Conflict Detection), `#20` (A04 SessionCoordinator/UID + A05 CLASS/Deadline Rules), `#21` (Android SDK baseline: `targetSdk=36`, `compileSdk=37`).
- **Closed, unmerged (1):** `#13` (PR TV2 cũ, thay bởi `#15`).

---

## 3. Bản đồ kiến trúc AS-IS (`origin/develop @ 6460d7a`)

Toàn bộ bảng dưới chỉ phản ánh code **đang thực sự nằm trên `origin/develop @ 6460d7a`** (161 Kotlin main files). Tài sản nằm trên nhánh chưa merge được ghi rõ ở cột Ghi chú / Mục 2.3.

### 3.1. Core, App Shell, Auth, Session & Shared Foundation

| Thành phần | File path (`origin/develop`) | Class / Interface chính | Trách nhiệm | Owner | Dependency chính | Runtime thực tế | Hoàn thiện | Test evidence | Khả năng tái sử dụng V2 | Rủi ro / Giới hạn |
|---|---|---|---|---|---|---|---|---|---|---|
| **App Init** | `android/.../UniFlowApplication.kt` (16L) | `UniFlowApplication` | Gọi `FirebaseServices.initialize(this)` | TV1 | `FirebaseServices` | Chạy thật khi launch | Cao | Indirect qua Android tests | `REUSE_AS_IS` | Chưa khởi tạo HTTP client/cache V2 |
| **Main Activity** | `android/.../MainActivity.kt` (96L) | `MainActivity` | Auth gate, `key(currentState.uid)` quanh `RootNavGraph`, DataStore settings save | TV1 | `FirebaseServices`, `SessionCoordinator`, `UserSettingsRepository` | Chạy thật | Cao | PR #20 (5 ảnh A→logout→B) | `EXTEND_EXISTING` | Trùng sửa với PR #22, `product-readiness`, `develop-demo` |
| **DI Wiring** | Không có Hilt/Koin | `FirebaseServices` (object), `LearningContainer`, `CareerServiceLocator` (object) | Khởi tạo thủ công singleton/factory | TV1/TV2/TV5 | — | Chạy thật | Trung bình | Partial | `REFACTOR_REQUIRED` | `CareerServiceLocator` là global singleton giữ in-memory state trên `develop` |
| **Navigation** | `navigation/RootNavGraph.kt` (77L), `NavRoutes.kt` (6L) | `RootNavGraph`, `NavRoutes` | Đồ thị điều hướng gốc cho 5 phân hệ + Support | TV1 | 5 Feature NavGraphs + Support | Chạy thật | Cao | PR #16/#20 | `EXTEND_EXISTING` | Chưa có deep link Notification/Widget/Quick Capture |
| **Design System** | `core/designsystem/theme/UniFlowTheme.kt`, `UniFlowIcons.kt`, `DialogSystemBars.kt` | `UniFlowTheme`, `UniFlowIcons` | Material 3 Light/Dark, màu `#2563EB` / `#60A5FA`, icons, dialog bars | TV1 | Compose Material 3 | Chạy thật | Trung bình | PR #16/#20 | `EXTEND_EXISTING` | Phân mảnh UI: `UniFlowComponents.kt` ở `148b52a`, `AppSurfaces.kt` ở `2c4be04`/`92c0eb5`, `StudyJournalComponents.kt` ở `develop-demo` |
| **Firebase Services** | `core/firebase/FirebaseServices.kt` (105L) | `FirebaseServices` | 1 `FirebaseApp` duy nhất; Auth, Firestore, Functions, Storage lazy; `personalDocumentStorageReference()` | TV1 | Firebase BOM 34.19.0, `BuildConfig` | Chạy thật (Emulator mặc định) | Cao | PR #17 (Storage 2/2 SDK), #20 | `EXTEND_EXISTING` / `MIGRATION_REQUIRED` | Còn gắn `FirebaseStorage` & `FirebaseFunctions`; V2 chuyển Storage/Command sang Supabase Edge |
| **Auth** | `core/auth/AuthRepository.kt` (19L), `FirebaseAuthRepository.kt` (51L), `GoogleSignInClient.kt`, `AuthScreen.kt`, `AuthInput.kt`, `AuthValidationText.kt` | `AuthRepository`, `FirebaseAuthRepository`, `AuthState` | Email/Password + Google Credential Manager, validation | TV1/TV3 | Firebase Auth, Credentials 1.6.0 | Chạy thật | Cao | `AuthInputTest`, `AuthScreenTest` | `REUSE_AS_IS` | Cần token refresh + interceptor khi gọi Supabase Edge |
| **Session Isolation** | `core/auth/SessionCoordinator.kt` (101L) | `SessionCoordinator`, `SessionScope`, `SessionState` | Tạo `CoroutineScope` theo UID, hủy scope cũ khi signOut/switch, chặn stale auth event | TV1 | `AuthRepository`, Coroutines | Chạy thật | Cao | `SessionCoordinatorTest`, PR #20 (5 ảnh) | `REUSE_AS_IS` | Cần nối hủy cache/WorkManager/Calendar sync của UID cũ |
| **Settings** | `core/settings/UserSettings.kt`, `UserSettingsRepository.kt` (42L), `SettingsScreen.kt`, `DateFormatting.kt` | `UserSettingsRepository` | Theme/locale/date format lưu qua DataStore Preferences | TV1/TV3 | DataStore 1.3.0 | Chạy thật | Cao | `UserSettingsTest`, `SettingsFlowTest`, `AccountSettingsTest` | `EXTEND_EXISTING` | `users/{uid}` profile Firestore vẫn đang `allow read, write: if false` |
| **Shared Contracts** | `core/model/SharedContracts.kt` (23L), `SharedRepositories.kt` (27L), `FakeRepositories.kt` (33L) | `CourseRef`, `SemesterRef`, `DocumentRef`, `FileScope`, `FileStatus`, `BusyInterval`, `Availability`, `ProjectSummary`, `AcademicSummary`, `LinkedEvent` | Interfaces & DTO dùng chung liên phân hệ | TV1 (coord.) | — | Chạy thật (chủ yếu fake consumers) | Thấp–Trung bình | Indirect | `EXTEND_EXISTING` | Thiếu field V2 (`sourceVersionId`, `consented` enforcement, `tv1SyncKey`, `claimSupportStatus`...) |
| **Shared Firestore Reads** | `core/firebase/FirestoreAcademicReferences.kt` (71L), `FirestoreProjectSummaries.kt` (23L) | `FirestoreCourseRepository`, `FirestoreSemesterRepository`, `FirestoreProjectSummaries` | Đọc `users/{uid}/courses`, `semesters`, `projectRefs` với safe-cast | TV1/TV3/TV4 | `FirebaseFirestore` | Chạy thật | Trung bình | `FirestoreAcademicReferencesTest` | `EXTEND_EXISTING` | TV4 chưa có canonical writer cho Course/Semester trên Firestore |
| **Local Cache / DB** | *Không có Room/SQLDelight trên `develop`* | DataStore + `FakeLearningFileRepository` cacheDir | Chưa có offline file cache chuẩn `cache_uid_{uid}/` | — | — | Không có | Chưa có | Không có | `NEW_IMPLEMENTATION` | Cần thêm cho offline viewer (`06`), widget mirror (`05`), reminder state |
| **Notifications** | *Không có Notification/Alarm/WorkManager trên `develop`* | — | Chỉ có `MeetingReminders.kt` / `TaskReminderWorker.kt` trên nhánh chưa merge `tv3-p1-supabase` | TV1 | — | Không có | Chưa có | Không có | `NEW_IMPLEMENTATION` | Cần `POST_NOTIFICATIONS`, `WorkManager`/`AlarmManager`, anti-duplicate |
| **Error / Logging** | Rải rác theo feature (`LearningError`, `ProjectValidationText`, `AuthValidationText`) | Chưa có chuẩn unified error/telemetry | Xử lý cục bộ theo màn | — | — | Cục bộ | Thấp | Partial | `EXTEND_EXISTING` | Cần chuẩn mapping HTTP `401/403/409/429/5xx` từ Edge + ẩn PII khỏi log |

### 3.2. Backend, Security Rules, Hosting & CI (`origin/develop @ 6460d7a`)

| Thành phần | File path | Chi tiết thực tế | Tình trạng / Giới hạn V2 |
|---|---|---|---|
| **Firestore Rules** | `firebase/firestore.rules` (150L) | `owner(uid)`, `member(projectId)` kiểm `deleted != true`, `validClassEvent` (TIMETABLE, weekday 1..7, `startMinute < endMinute`), `validDeadline` (allowlist, `requestId`, `dueAt` XOR `dueDate`, `createdAt` bất biến). `users/{uid}` profile **deny**; `projects/**` client **read-only**; `opportunities` public read khi `status == "APPROVED"`; `notifications` owner read / client write **deny**; default deny | Thiếu validation cho `courses`, `semesters`, `courseAttempts`, `documents`, `applications`, toàn bộ collection V2 mới (`studyBlocks`, `externalEvents`, `notes`, `tutorSessions`, `studyPacks`, `degreeAudits`, `conductTerms`, `cvDrafts`...). `opportunities` field V2 đổi `status` → `approved: boolean` cần đồng bộ |
| **Storage Rules** | `firebase/storage.rules` (20L) | `/users/{uid}/documents/{documentId}/{fileName}`: owner r/d, c/u `< 20 MiB`. `/projects/{projectId}/**`: read nếu `firestore.exists(.../members/$(uid))`, write **`false`**. Default deny | **Lệch policy A05:** Storage `member()` **không** kiểm `project.deleted != true` như Firestore `member()`. TO-BE V2 bỏ phụ thuộc Firebase Storage, chuyển sang Supabase Storage private |
| **Firestore Indexes** | `firebase/firestore.indexes.json` (5L) | `{ "indexes": [], "fieldOverrides": [] }` (hoàn toàn trống) | Chưa có composite index nào cho query V2 |
| **Firebase Config** | `firebase/firebase.json` (25L) | Ports Emulator: Auth `9099`, Firestore `8080`, Storage `9199`, Functions `5001`, Hosting `5000`, UI enabled | Không có cấu hình Supabase local trên `develop` |
| **Cloud Functions** | `functions/src/index.ts` (37L), `project/commands.ts` (214L), `project/validation.ts`, `shared/validation.ts`, `ai/geminiClient.ts` (29L) | **Hoạt động thật:** `projectCommand`, `createInvite`, `respondInvite` (Admin transaction, receipt idempotency `projectOperations/{uid}_{requestId}`, version check, invite code SHA-256). **Fail-closed stubs:** `extractInformation`, `documentAssistant`, `generateLearningContent`, `analyzeAssignment`, `cleanupDocuments` (`unimplemented`), `syncOpportunities` / `dispatchNotifications` (rỗng), `sepayWebhook` (HTTP 501). AI client chỉ là `UnavailableGeminiClient` | `functions/package.json` dùng `node: 22`, `firebase-admin: ^14.5.1`, `firebase-functions: ^7.4.0`, `typescript: ^5.9.3`. **TO-BE V2:** Port sang Supabase Edge (Deno) + Cron; gỡ `sepayWebhook` sau cutover |
| **Web Upload** | `web-upload/public/index.html`, `README.md`, `.env.example` | Chỉ là stub tối giản (không có `package.json` trên `develop`) | Bản đầy đủ mock nằm ở `origin/feature/tv2-an-web-upload @ b8b75ab` |
| **GitHub CI** | `.github/workflows/android-build.yml`, `functions-ci.yml`, `deploy.yml`, `.github/CODEOWNERS`, `pull_request_template.md` | `android-build.yml`: JDK **25**, `write-demo-google-services.mjs`, **chỉ chạy `assembleDebug`** (không chạy unit test / lint!). `functions-ci.yml`: Node 22, `npm ci`, `build`, `test`. `deploy.yml`: GitHub Pages deploy tài liệu HTML. `CODEOWNERS`: toàn comment-only | Chưa có CI kiểm `testDebugUnitTest`, `lintDebug`, Firestore Rules smoke hay Supabase Deno tests |

### 3.3. Ma trận nguồn dữ liệu THẬT vs MOCK khi chạy app (`origin/develop @ 6460d7a`)

| Phân hệ | Đường dây thực tế tại NavGraph / DI | Nguồn dữ liệu khi chạy app | Đánh giá thực tế |
|---|---|---|---|
| **Auth & Session** | `MainActivity` → `FirebaseServices` → `FirebaseAuthRepository` + `SessionCoordinator` | **THẬT** (Firebase Auth Emulator/Cloud) | Hoàn chỉnh cho Email/Google + đổi tài khoản |
| **TV1 Academic** | `AcademicNavGraph` → `TimetableViewModel` → `FirestoreTimetableRepository` (+ `FirestoreCourseRepository`, `FirestoreSemesterRepository`) | **THẬT** (Firestore `users/{uid}/events`) | Chỉ có `Timetable` (`01`); `Deadline` (`02`) & `Overview/Calendar` chỉ có ở local `148b52a`; `03/04/05` chưa có |
| **TV2 Learning** | `LearningNavGraph` → `LearningContainer` (`LearningDataMode.MOCK`) | **MOCK / CACHE** (`FakeLearningRepository`, `FakeDocumentRepository`, `FakeCourseRepository`, `FakeLearningFileRepository`) | `LearningDataMode.FIREBASE` ném `NotImplementedError`; `Viewer` là placeholder; `Notes/AI/Quiz/Pack` chưa có trên `develop` |
| **TV3 Project** | `ProjectNavGraph` → `FirebaseProjectRepository` | **THẬT** (Firestore read + Firebase Callable write `projectCommand` / `createInvite` / `respondInvite`) | Hoạt động trên Emulator; Cloud write chưa nghiệm thu trên `develop`; Storage upload bị chặn |
| **TV4 Performance** | `PerformanceNavGraph` → `FakePerformanceRepository` | **MOCK** (in-memory mẫu) | Đủ 5 màn UI + unit test tính toán, nhưng **không persist theo UID**, không nối producer thật |
| **TV5 Career** | `CareerNavGraph` → `CareerServiceLocator` (global object) → `CareerRepositoryImpl(InMemoryCareerDataSource)` | **MOCK** (in-memory singleton) | Đủ P0 UI + opt-in Calendar consent flag, nhưng **không persist**, `FileRepository`/`ProjectSummaryRepository` là fake |
| **Support** | `SupportNavGraph` → `SupportPlaceholderScreen` | **PLACEHOLDER** | Buy Me a Coffee (ngoài 25 nghiệp vụ V2) |

---

## 4. Trạng thái Shared Foundation (A01–A06)

| Mốc | Trạng thái (`BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md`) | Đánh giá sau đối chiếu V2 |
|---|---|---|
| **A01** — Readiness Audit | Hoàn tất lịch sử (`A01_COMPLETE_WITH_BLOCKERS`) | Đã qua |
| **A02** — Architecture & Ownership | Đã có qua PR #10, #14 | `CODEOWNERS` vẫn là comment-only; một số handle chưa xác nhận |
| **A03** — Environment & Runtime | Local Emulator ready; SDK baseline PR #21 | Còn thiếu môi trường Supabase local/staging chuẩn hóa toàn nhóm |
| **Firebase Storage SDK** | Đã merge PR #17 (2/2 SDK instrumentation độc lập) | Sẽ được **thay thế** bởi Supabase Storage private trong V2 (giữ tạm cho tới khi cutover) |
| **A04** — Auth / Session / UID | Đã merge PR #20 (unit + Timetable instrumentation + 5 ảnh) | Chưa bao phủ `CareerServiceLocator` singleton & `FakePerformanceRepository` trên `develop`; chưa dọn cache file offline/WorkManager theo UID |
| **A05** — Security / Rules | **PARTIAL** (chỉ `CLASS` & `Deadline` hoàn thiện allowlist) | `users/{uid}` deny; thiếu validation các domain khác; **lệch predicate `deleted != true` giữa Firestore và Storage**; chưa có Supabase private bucket/Edge ACL toàn repo |
| **A06** — Cross-feature Contracts | **PARTIAL** (`SharedContracts.kt` mới ở v0) | `CONTRACT_MATRIX.md` & `SCHEMA_V2.md` đã khóa mức tài liệu; **chưa cập nhật Kotlin interfaces, fakes và consumer tests** |

---

## 5. Toolchain, Dependencies & Khoảng trống thư viện cho V2

### 5.1. Đang có trên `origin/develop` (`android/gradle/libs.versions.toml`, `gradle-wrapper.properties`, `app/build.gradle.kts`)

- **Gradle:** `9.6.0` · **AGP:** `9.4.1` · **Kotlin:** `2.2.10` · **Java compatibility:** `VERSION_11` (CI `android-build.yml` dùng **Temurin JDK 25**; local worktree từng chạy JBR 21).
- **Android SDK:** `compileSdk = 37`, **`targetSdk = 36`** (chuẩn hóa theo D-111 / PR #21), `minSdk = 24`.
- **UI & Architecture:** Compose BOM `2026.09.00`, Material 3, Activity Compose `1.13.0`, Navigation Compose `2.10.2`, Lifecycle ViewModel KTX/Compose `2.9.4`, Core KTX `1.19.1`, AppCompat `1.8.0`, Material `1.14.0`.
- **Backend / Auth / Local:** Firebase BOM `34.19.0` (`firebase-auth`, `firebase-firestore`, `firebase-functions`, `firebase-storage`), Google Services plugin `4.6.0`, Credentials `1.6.0`, Google ID `1.1.1`, DataStore Preferences `1.3.0`.
- **Testing:** JUnit `4.13.2`, AndroidX JUnit `1.3.0`, Espresso `3.7.0`, Compose UI Test JUnit4/Manifest.
- **BuildConfig flags:** `FIREBASE_EMULATOR_HOST` (`10.0.2.2` AVD | `127.0.0.1` USB), `FIREBASE_FUNCTIONS_REGION` (`us-central1`), `USE_FIREBASE_EMULATORS` (`true` mặc định debug; `false` khi `-PfirebaseEnvironment=cloud` hoặc release).

### 5.2. Chưa có trên `origin/develop` (cần quyết định & PoC cho V2)

| Nhu cầu V2 | Nghiệp vụ | Thư viện còn thiếu |
|---|---|---|
| HTTP Client gọi Supabase Edge | Toàn repo (`06, 08–15, 17, 20, 23, 25`) | **Chưa chốt:** `OkHttp/Retrofit` hoặc `Ktor` (Pending Decision) |
| Local DB / Offline cache có cấu trúc | `03, 04, 05, 06, 07, 16–20` | `Room` hoặc `SQLDelight` (hoặc file cache + DataStore tối giản) |
| Background scheduling & Reminder | `02, 04, 05, 06, 14, 24` | `WorkManager` / `AlarmManager` (có bản sớm ở `tv3-p1-supabase`) |
| Home Widget | `05` | `Jetpack Glance` (riêng `tv3-p1-supabase` dùng RemoteViews XML) |
| PDF render & text extraction | `06, 07, 08, 17, 19` | `PdfRenderer` (native Android) / PDF text parser license sạch (tránh GPL/AGPL) |
| Camera scan minh chứng / CTĐT | `17, 20` | `CameraX` / ML Kit (tùy chọn sau PoC) |
| External calendar sync | `04` | ICS parser (tự viết nhẹ hoặc lib license sạch) + MSAL (sau PoC 4) |

---

## 6. UI Inventory, Bằng chứng kiểm thử & Blockers hiện hữu

### 6.1. Thống kê bằng chứng kiểm thử đã lưu (`origin/develop` + `product-readiness`)

| Hạng mục | Số lượng trên `origin/develop` | Kết quả gần nhất (theo báo cáo gốc) |
|---|---|---|
| JVM Unit Test files | **33 files** | PR #20: `183/183 PASS`; nhánh local `product-readiness @ 148b52a`: **`185/185 PASS`** (JUnit XML) |
| Android Instrumentation files | **8 files** (`AuthScreenTest`, `FirebaseStorageFoundationInstrumentedTest`, `AccountSettingsTest`, `SettingsFlowTest`, `FirestoreTimetableInstrumentedTest`, `ProjectFormsTest`, `ProjectRuntimeEvidenceTest`, `ExampleInstrumentedTest`) | PR #17: Storage SDK `2/2` (độc lập); PR #20: Timetable `2/2`; PR #16: Project `1+16/17`; `product-readiness` `DeadlineRuntimeTest`: **ANR / FAIL trước khi chạy** |
| Functions Node tests | **2 files** (`project-validation.test.mjs`, `validation.test.mjs`) | PR #16: 4 unit cases PASS |
| Firebase Smoke scripts | **4 files** (`emulator-smoke.mjs`, `project-mvp-smoke.mjs`, `storage-smoke.mjs`, `write-demo-google-services.mjs`) | PR #20 / `product-readiness`: `52/52` Firestore smoke PASS; PR #16: `58` Project checks PASS |
| Ảnh UI evidence (`docs/reports/pr-evidence/images/`) | **67 files** (`tv1`: 13, `tv2`: 8, `tv3`: 17, `tv4`: 5, `tv5`: 24) | Thuộc các PR #8, #11, #12, #15, #16, #19, #20 — **chưa có ảnh từ `product-readiness` hay build mới nhất PR #22** |
| Node.js algorithm dry-runs (V2 Final Audit) | **14 test cases** | `14/14 PASS` bằng JS dry-run (chưa port sang Kotlin JUnit) |

### 6.2. Các điểm chặn chính (Known Blockers)

1. **`DeadlineRuntimeTest` ANR / Process Crash (`product-readiness @ 148b52a`):** 3 lượt chạy dừng trước khi test bắt đầu dù `MainActivity` mở riêng bình thường. Chưa xác minh Deadline CRUD, persistence sau recreate hoặc đổi UID trên AVD.
2. **Hạn chế Emulator trên máy dev hiện tại:** GPU Intel Iris Xe chỉ có Vulkan `1.2.190` vs yêu cầu `1.3.240`, fallback Lavapipe/SwiftShader (`Failed to load opengl32sw`); AVD `Medium_Phone` đòi 2.560 MB RAM, từng chạm giới hạn virtual commit & JVM `malloc failed` (dẫn tới log crash `hs_err_pid20232.log`, `hs_err_pid30008.log`).
3. **7/7 PoC kỹ thuật chưa chạy nghiệm thu chính thức:** Chặn các tính năng phụ thuộc Supabase Edge/Storage, Gemini Free Tier, External Calendar, Widget/Wallpaper, Crawl CTSV/FIT và Quy chế học vụ HCMUS.
4. **Dữ liệu MOCK/In-Memory trên `origin/develop`:** TV2 (`MOCK`), TV4 (`FakePerformanceRepository`), TV5 (`InMemoryCareerDataSource` global singleton).
5. **Xung đột 6 file chung giữa PR #22 (`2c4be04`) và `feat/product-readiness-ui-crud` (`148b52a`):** `MainActivity.kt`, `UniFlowTheme.kt`, `CareerShellScreen.kt`, `PerformanceNavGraph.kt`, `ProjectScreen.kt`, `RootNavGraph.kt` — cộng thêm 14 file UI sửa chưa commit trong `build/develop-demo`.
6. **Phân kỳ nhánh gốc:** `D:\UniFlow` đứng tại `feature/tv1-academic @ d77bbf0` (phân kỳ 112/7 với `origin/develop`) và mang **55 dirty entries** chứa toàn bộ tài liệu V2 mới khóa — cần tách PR tài liệu sạch từ `origin/develop`, không merge/reset bừa.
7. **Lệch policy A05 Storage vs Firestore:** Storage `member()` không kiểm `project.deleted != true`.
8. **CI thiếu test & lint:** `.github/workflows/android-build.yml` chỉ chạy `assembleDebug`; không kiểm unit test, lint, Rules hay Deno tests.
9. **Giới hạn Cloud & Quota:** Chưa có biên bản kiểm chứng toàn diện Firebase Spark + Supabase Free + Gemini Free Tier ở môi trường cloud sạch của cả nhóm (trừ prototype riêng của TV3 trên `origin/tv3-p1-supabase`, `NOT_VERIFIED` toàn repo).
