# UNIFLOW — MA TRẬN CHUYỂN ĐỔI & GAP ANALYSIS (25 NGHIỆP VỤ V2)

> **Baseline mã nguồn chính thức:** `origin/develop @ 6460d7a`  
> **Đặc tả mục tiêu:** `SCHEMA_V2.md` & 5 trang `members/tv1..tv5.html` (đã khóa phạm vi: `Business Scope: LOCKED`, `Implementation Spec: READY`, `Technical PoC: PENDING`)  
> **Quy ước trung thực:** Tách bạch rõ code **đã merge trên `origin/develop`** vs tài sản **chưa merge** trên nhánh phụ (`feat/product-readiness-ui-crud @ 148b52a`, PR #18 `f6d7220`, PR #22 `2c4be04`, `origin/tv3-p1-supabase @ 92c0eb5`, `origin/feature/tv2-an-*`, `build/develop-demo`). Mọi code chưa được xác minh chạy/build trên baseline hiện tại đều gắn nhãn `NOT_VERIFIED`.

---

## 1. Hệ nhãn phân loại & Bảng tổng hợp 25/25 nghiệp vụ

### 1.1. Multi-layer Status Tags

- `REUSE_AS_IS`: Tái sử dụng trực tiếp mà không đổi logic chính.
- `EXTEND_EXISTING`: Giữ nền hiện hữu và mở rộng thêm field/screen/use case.
- `REFACTOR_REQUIRED`: Phải sửa thuật toán, validation, state machine hoặc DI để đáp ứng V2.
- `MIGRATION_REQUIRED`: Phải chuyển hạ tầng/transport/persistence (MOCK → Firestore, Firebase Storage → Supabase private, Firebase Callable → Supabase Edge, schema v0 → `SCHEMA_V2.md`).
- `NEW_IMPLEMENTATION`: Chưa có trên `origin/develop` (có thể có prototype chưa merge — ghi rõ ở cột nhánh phụ).
- `LEGACY_ONLY`: Thành phần chỉ giữ tương thích ngược hoặc chuẩn bị gỡ sau migration.
- `BLOCKED_BY_POC`: Chưa thể chốt/triển khai production trước khi PoC liên quan PASS.
- `NOT_VERIFIED`: Chưa có bằng chứng build/test/runtime xác thực trên baseline hiện tại.

### 1.2. Bảng tổng hợp chuyển đổi 25 nghiệp vụ V2

| ID | TV | Tên nghiệp vụ V2 | AI | Mã v3.1 chính | Trên `origin/develop @ 6460d7a` (UI/Dom/Data/BE/Test) | Tài sản trên nhánh chưa merge | Tag chính | PoC |
|---|---|---|---|---|---|---|---|---|
| `01` | TV1 | Thời khóa biểu & xử lý xung đột | Không | F1.02, F1.07 | UI: Có · Dom: Có · Data: Firestore · BE: N/A · Test: Unit + Inst + 8 ảnh | `develop-demo`: UI restyle | `EXTEND_EXISTING` + `REFACTOR_REQUIRED` | — |
| `02` | TV1 | Deadline, ưu tiên & khối lượng | Không | F1.05 (+F1.01/04) | Rules có · UI/Repo: **Chưa có** | `product-readiness @ 148b52a`: Repo + UI + Overview/Calendar (ANR blocker) | `EXTEND_EXISTING` + `NEW_IMPLEMENTATION` | — |
| `03` | TV1 | Lập kế hoạch học & Time blocking | Không | F1.08, F1.09 | Chưa có | Chưa có | `NEW_IMPLEMENTATION` | — |
| `04` | TV1 | Đồng bộ lịch & deadline ngoài | Không | Thay F1.06 | Chưa có | Chưa có | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 4** |
| `05` | TV1 | Widget, Wallpaper & ghi nhanh | Không | F1.10, F1.11 | Chưa có | `tv3-p1-supabase`: tham khảo pattern Widget/Worker khác phân hệ | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 5** |
| `06` | TV2 | Không gian tài liệu App & Web | Không | F2.01–F2.05 | UI/Dom: Mock · Data: Fake · BE: Firebase Storage SDK (chưa nối) · Test: Unit + 8 ảnh mock | `product-readiness`: delete-ref guard · `tv2-an-document-viewer` & `tv2-an-web-upload` (mock) | `MIGRATION_REQUIRED` + `BLOCKED_BY_POC` | **PoC 1** |
| `07` | TV2 | Ghi chú kiến thức neo tài liệu | Không | F2.08 | Chưa có | `tv2-an-smart-notes` (`521e2b9`, mock) | `NEW_IMPLEMENTATION` + `MIGRATION_REQUIRED` | — |
| `08` | TV2 | Trợ lý tài liệu AI & tự giải thích | **CÓ** | F2.06, F2.07 | Stub `documentAssistant` (`unimplemented`) | Chưa có | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 3** |
| `09` | TV2 | Kiểm tra kiến thức & gap | **CÓ** (tùy chọn) | F2.09–F2.11 | Stub `generateLearningContent` | `tv2-an-quiz-flashcards-progress` (`05a4ed5`, mock) | `NEW_IMPLEMENTATION` + `MIGRATION_REQUIRED` | **PoC 3** |
| `10` | TV2 | Biên soạn, chia sẻ & tải gói ôn | Không | Mới | Chưa có | Chưa có | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 1** |
| `11` | TV3 | Phân tích đề bài & kế hoạch đồ án | **CÓ** | F3.01–F3.04 | Stub `analyzeAssignment` | `tv3-p1-supabase`: `draftNewProject.ts`, `projectGemini.ts`, `AiProjectEditor.kt` | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 2, 3** |
| `12` | TV3 | Phân công & cân đối workload | Không | F3.06, F3.15 (+alert F3.16) | Project/Member/Task MVP + Callable + 58 checks | PR #22 & `tv3-p1-supabase`: workspace P1, member slots | `EXTEND_EXISTING` + `MIGRATION_REQUIRED` | **PoC 2** |
| `13` | TV3 | Kanban, nộp bài & nghiệm thu | Không | F3.07–08, F3.12–14, F3.18 | Kanban 5 trạng thái + Callable + 17 Inst + 16 ảnh | `tv3-p1-supabase`: `project-api` Edge + `ProjectDelivery` + private files | `MIGRATION_REQUIRED` + `REFACTOR_REQUIRED` | **PoC 1, 2** |
| `14` | TV3 | Tìm lịch họp & xác nhận | Không | F3.10 | Chưa có trên `develop` | `tv3-p1-supabase`: `ProjectMeetings.kt`, `ProjectMeetingCalendar.kt`, `MeetingReminders.kt` | `EXTEND_EXISTING` + `MIGRATION_REQUIRED` | **PoC 2** |
| `15` | TV3 | Biên bản, quyết định & đầu việc | **CÓ** | Thay F3.16 | Chưa có | `tv3-p1-supabase`: một phần P1 meeting notes (cần kiểm chứng) | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 2, 3** |
| `16` | TV4 | Điểm, mục tiêu & mô phỏng GPA | Không | F4.05–06, F4.08–11 | UI/Dom: Có · Data: `FakePerformanceRepository` · Test: Unit + 5 ảnh | `product-readiness`: shared header + demo label | `MIGRATION_REQUIRED` + `REFACTOR_REQUIRED` | — |
| `17` | TV4 | Nhập & chuẩn hóa CTĐT từ file | **CÓ** (PDF/ảnh) | F4.01–F4.02 | `AcademicRoadmapScreen` mock | Chưa có | `NEW_IMPLEMENTATION` + `BLOCKED_BY_POC` | **PoC 3, 7** |
| `18` | TV4 | Degree Audit (MRV backtracking) | Không | F4.03–04, F4.15 | `GraduationProgressScreen` + `CalculateProgressUseCase` mock | Chưa có | `REFACTOR_REQUIRED` + `MIGRATION_REQUIRED` | **PoC 7** |
| `19` | TV4 | Báo cáo học tập & tốt nghiệp A4 | Không | F4.16 (thay F4.14) | Chưa có | Chưa có | `NEW_IMPLEMENTATION` | — |
| `20` | TV4 | Tự đánh giá rèn luyện & minh chứng | Không | F4.12, F4.13 | `ConductScoreScreen` mock + unit test | Chưa có | `MIGRATION_REQUIRED` + `BLOCKED_BY_POC` | **PoC 1, 7** |
| `21` | TV5 | Đối chiếu CV–JD (Rule-based) | Không | F5.03–F5.05 | Profile/JD nhập tay in-memory | PR #18 (`f6d7220`): `AnalyzeSkillGapUseCase` (in-memory) | `REFACTOR_REQUIRED` + `MIGRATION_REQUIRED` | — |
| `22` | TV5 | Lộ trình kỹ năng theo mục tiêu | Không | F5.01–02, F5.06–07 | `CareerRoadmapP1Screen` cơ bản | PR #18 (`f6d7220`): `RoadmapModels` | `REFACTOR_REQUIRED` + `MIGRATION_REQUIRED` | — |
| `23` | TV5 | Cơ hội & Eligibility (2-tier dedup) | Không | F5.08–F5.12 | UI/import thủ công in-memory + 24 ảnh | PR #18 (`f6d7220`): `CheckEligibilityUseCase`, `FilterAndRankOpportunitiesUseCase` | `REFACTOR_REQUIRED` + `MIGRATION_REQUIRED` + `BLOCKED_BY_POC` | **PoC 6** |
| `24` | TV5 | Quản lý ứng tuyển & Calendar opt-in | Không | F5.13, F5.14 | UI + consent `false` mặc định + test Flow (in-memory) | `product-readiness`: session scope Career | `MIGRATION_REQUIRED` + `EXTEND_EXISTING` | — |
| `25` | TV5 | CV & Portfolio từ minh chứng | Không | F5.15, F5.16 | UI portfolio/cert in-memory + unit test | Chưa có | `REFACTOR_REQUIRED` + `MIGRATION_REQUIRED` | **PoC 1** |

### 1.3. Tổng kết định lượng (25 nghiệp vụ V2 trên `origin/develop @ 6460d7a`)

- **Có code tái sử dụng trực tiếp trên `origin/develop` (UI/Domain/Rules/Data một phần):** **14/25** nghiệp vụ (`01, 02[Rules], 06, 12, 13, 16, 17[UI mock], 18, 20, 21, 22, 23, 24, 25`; **13/25** nếu không tính `02` chỉ có Rules). Trong đó chỉ **3/25** (`01, 12, 13`) có **backend/Firestore thật chạy được** trên `origin/develop`.
- **Có tài sản bổ sung đáng kể trên nhánh chưa merge:** **14/25** nghiệp vụ (`01, 02, 06, 07, 09, 11, 12, 13, 14, 15, 21, 22, 23, 24` — cộng `16` có header/nhãn demo ở `148b52a`; nổi bật là `product-readiness @ 148b52a`, `tv3-p1-supabase @ 92c0eb5`, `tv2-an-*`, PR #18 `f6d7220`).
- **Cần Migration hạ tầng/persistence (`MIGRATION_REQUIRED`):** **15/25** mục có nguồn v0/mock/callable cần chuyển (`06, 07, 09, 12, 13, 14, 16, 17, 18, 20, 21, 22, 23, 24, 25` — nếu tính cả `08, 11` có stub Firebase Callable cần chuyển sang Edge là **17/25**).
- **Cần Refactor thuật toán/state/validation lớn (`REFACTOR_REQUIRED`):** **8/25** (`01, 13, 16, 18, 21, 22, 23, 25`; thêm refactor nhẹ schema/logic tại `02, 12, 14, 20`).
- **Xây mới phần lớn trên `origin/develop` (`NEW_IMPLEMENTATION`):** **12/25** (`03, 04, 05, 07, 08, 09, 10, 11, 14, 15, 17[import], 19`; **13/25** nếu tính cả `02` thiếu toàn bộ UI/Repo Kotlin trên `develop`).
- **Đang có phụ thuộc PoC theo cột PoC ở bảng 1.2:** **16/25** nghiệp vụ (`04, 05, 06, 08, 09, 10, 11, 12, 13, 14, 15, 17, 18, 20, 23, 25`; riêng `09` chỉ phụ thuộc PoC 3 ở luồng nháp AI tùy chọn, luồng manual không bị chặn).

---

## 2. Phân tích chi tiết 25 nghiệp vụ V2

### Phân hệ TV1 — Academic Planner & Smart Schedule (Võ Minh Khoa · Không AI)

#### `01` — Quản lý thời khóa biểu & xử lý xung đột lịch
- **(a) Owner & Target:** TV1 · Không AI · `users/{uid}/events/{eventId}` + subcollection `exceptions/{occurrenceDate}` (`SCHEDULED → MODIFIED | CANCELLED`).
- **(b) Mã v3.1:** `F1.02`, `F1.07` (liên quan `F1.03`).
- **(c) Code trên `origin/develop`:** `feature/academic/domain/model/ClassSession.kt`, `domain/repository/TimetableRepository.kt`, `domain/usecase/DetectScheduleConflict.kt`, `data/mapper/FirestoreClassSessionMapper.kt`, `data/repository/FirestoreTimetableRepository.kt`, `ui/timetable/TimetableScreen.kt`, `TimetableViewModel.kt`, `ui/navigation/AcademicNavGraph.kt`. Tests: `FirestoreClassSessionMapperTest`, `TimetableDisplayStateTest`, `TimetableTest`, `TimetableViewModelTest`, `FirestoreTimetableInstrumentedTest`. Evidence: 13 ảnh `images/tv1/` (gồm 8 ảnh F1.02/F1.07 + 5 ảnh A04).
- **(d) Nhánh chưa merge:** `product-readiness @ 148b52a` sửa header chung `TimetableScreen.kt`; `build/develop-demo` có WIP restyle chưa commit.
- **(e) Reuse:** `REUSE_AS_IS` CRUD Firestore, legacy read-only compatibility (`LegacyClassInterval`), cross-semester conflict check, view modes `ALL/WEEK/DAY`.
- **(f) Refactor:** Hỗ trợ ca học qua nửa đêm (`endTime <= startTime` → +1 ngày), validate chặt `isValidIanaTimezone(timezone)`, đổi hardcode title `"Lịch học"` sang join/lưu tên môn cho Calendar/Reminder; dọn 2 lint hint `AutoboxingStateCreation` (`mutableIntStateOf`).
- **(g) Migrate:** Mở rộng `firestore.rules` thêm subcollection `exceptions/{occurrenceDate}` và field `version` + event type `MAKEUP`.
- **(h) Build new:** UI & repository chỉnh sửa/hủy 1 buổi học đơn lẻ (`exceptions`) mà không sửa chuỗi lặp gốc.
- **(i) Dependencies & Tags:** Phụ thuộc `CourseRepository`/`SemesterRepository` (TV4 producer thật). Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data: EXTEND_EXISTING` · `Backend: N/A` · `Rules: EXTEND_EXISTING` · `Test: REUSE_AS_IS (Emulator)`.
- **(j) Rủi ro:** Conflict detection đang ở client (mutex + `Source.SERVER`), không chống tuyệt đối race đa thiết bị nếu yêu cầu bảo đảm server-side.

#### `02` — Quản lý deadline, mức ưu tiên & khối lượng công việc
- **(a) Owner & Target:** TV1 · Không AI · `users/{uid}/deadlines/{deadlineId}` + projection chỉ đọc `users/{uid}/workItemRefs/{sourceKey}`. `OVERDUE` tính động.
- **(b) Mã v3.1:** `F1.05` (kèm phần hiển thị `F1.01`, `F1.04`).
- **(c) Code trên `origin/develop`:** Chỉ có **Firestore Rules** (`validDeadline()` tại `firebase/firestore.rules:70-92` và `match /deadlines/{deadlineId}:112-117`). **Không có Kotlin repo/UI.**
- **(d) Nhánh chưa merge:** `feat/product-readiness-ui-crud @ 148b52a` đã triển khai `Deadline.kt`, `DeadlineRepository.kt`, `FirestoreDeadlineRepository.kt` (125L), `DeadlineScreen.kt` (190L), `DeadlineViewModel.kt` (107L), `AcademicOverview.kt` (234L — Dashboard + Calendar), `DeadlineDatesTest.kt`, `DeadlineRuntimeTest.kt` (121L). **Blocker:** `DeadlineRuntimeTest` bị ANR/process crash trước khi chạy trên AVD (`NOT_VERIFIED`).
- **(e) Reuse:** `validDeadline()` Rules trên `develop`; mã nguồn Deadline + Overview trên `148b52a` (sau khi review/merge).
- **(f) Refactor:** Công thức risk/workload V2 (`risk = 0` khi `remainingMinutes <= 0`, `cumulativeShortfall` chỉ cộng `status == "OPEN"`). Đồng bộ schema `estimatedMinutes`, `remainingMinutes`, `importance (1..5)`, `sourceType`, `status: OPEN|DONE|CANCELLED`, `version` với `validDeadline()` hiện tại (đang dùng `priority: LOW|MEDIUM|HIGH`, `completed: bool`).
- **(g) Migrate:** Schema deadline v0 (`completed`, `priority`) → V2 (`status`, `importance`, `remainingMinutes`) + thêm `workItemRefs`.
- **(h) Build new:** Tích hợp projection `workItemRefs` từ TV3/TV5/TV2 + màn cảnh báo quá tải.
- **(i) Dependencies & Tags:** Contract `LinkedEvent` (TV5/TV3/TV2). Tags: `UI: NEW_IMPLEMENTATION (có ở 148b52a)` · `Domain: REFACTOR_REQUIRED` · `Data: NEW_IMPLEMENTATION (có ở 148b52a)` · `Rules: EXTEND_EXISTING` · `Test: NOT_VERIFIED (ANR)`.
- **(j) Rủi ro:** ANR trên AVD cần diagnostics logcat; chưa có nguồn thật từ TV3/TV5/TV2 đổ vào `workItemRefs`.

#### `03` — Lập kế hoạch học & tự động phân bổ thời gian (Time blocking)
- **(a) Owner & Target:** TV1 · Không AI · `users/{uid}/studyBlocks/{blockId}` + `users/{uid}/plannerSettings/default`. Kiểm `preview.planVersion == currentCalendarAndTaskVersion`.
- **(b) Mã v3.1:** `F1.08`, `F1.09`.
- **(c) Code trên `origin/develop`:** Không có.
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** Tái sử dụng dữ liệu `ClassSession` (`01`), `Deadline` (`02` ở `148b52a`) và `SessionScope`.
- **(f) Refactor:** Không.
- **(g) Migrate:** Bổ sung Rules `studyBlocks` và `plannerSettings`.
- **(h) Build new:** Thuật toán deterministic time blocking (trừ `block + requiredBreak`, không trừ `DONE` 2 lần, xử lý thiếu slot rảnh), UI cấu hình khung giờ rảnh/quiet hours, preview/confirm/lock/skip, xử lý `STALE_PREVIEW_REPLAN`.
- **(i) Dependencies & Tags:** Phụ thuộc `01`, `02`, và Calendar availability contract. Tags: `UI/Domain/Data/Rules/Test: NEW_IMPLEMENTATION`.
- **(j) Rủi ro:** Khác biệt `calendarVersion` khi người dùng sửa TKB trên 2 thiết bị cùng lúc.

#### `04` — Kết nối và đồng bộ lịch, deadline từ nguồn bên ngoài
- **(a) Owner & Target:** TV1 · Không AI · `users/{uid}/externalSources/{sourceId}` + `users/{uid}/externalEvents/{sourceKey}` (hash ổn định, tombstone chỉ khi `isCancelled == true` hoặc snapshot `complete == true`).
- **(b) Mã v3.1:** Thay `F1.06`.
- **(c) Code trên `origin/develop`:** Không có.
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** `DateFormatting` / timezone helpers, `SessionScope`.
- **(f) Refactor:** Không.
- **(g) Migrate:** Rules cho `externalSources` (cấm lưu OAuth token thô) & `externalEvents`; không lộ token lên Firestore.
- **(h) Build new:** Adapter Calendar Provider (Android), ICS file import, ICS subscription polling (`WorkManager`), MS Graph/MSAL (chỉ sau PoC 4), dedup & tombstone engine, UI kết nối/ngắt/xem lỗi sync.
- **(i) Dependencies & Tags:** **PoC 4**, HTTP client thống nhất, `WorkManager`. Tags: `All layers: NEW_IMPLEMENTATION + BLOCKED_BY_POC`.
- **(j) Rủi ro:** OAuth tenant HCMUS cho Microsoft Graph có thể bị hạn chế; cần ưu tiên ICS file + Android Calendar Provider trước.

#### `05` — Cá nhân hóa lịch ngoài ứng dụng & ghi nhận nhanh
- **(a) Owner & Target:** TV1 · Không AI · `users/{uid}/widgetConfigs/default` (mirror DataStore) + `users/{uid}/quickCaptures/{captureId}` (transaction kiểm `status == "DRAFT"` khi convert).
- **(b) Mã v3.1:** `F1.10`, `F1.11`.
- **(c) Code trên `origin/develop`:** Không có.
- **(d) Nhánh chưa merge:** Tham khảo (chỉ pattern, không ghép trực tiếp): `origin/tv3-p1-supabase @ 92c0eb5` có `ProjectTasksWidget.kt` (RemoteViews XML), `ProjectWidgetWorker.kt`, `MeetingReminders.kt`, `TaskReminderWorker.kt` (`NOT_VERIFIED`).
- **(e) Reuse:** `UserSettingsRepository` (DataStore) để mirror config offline.
- **(f) Refactor:** Không.
- **(g) Migrate:** Rules `widgetConfigs`, `quickCaptures`.
- **(h) Build new:** Home Widget (Glance hoặc RemoteViews), Lock-screen Wallpaper Generator (chế độ ẩn chi tiết mặc định `showDetails = false`), Quick Capture dialog/shortcut + idempotent convert sang `event`/`deadline`/`reminder`, Reminder Engine (`POST_NOTIFICATIONS`, `AlarmManager`/`WorkManager`, cancel/reschedule khi sửa/xóa).
- **(i) Dependencies & Tags:** **PoC 5**, phụ thuộc `01`, `02`. Tags: `All layers: NEW_IMPLEMENTATION + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Hạn chế background/wallpaper API theo từng hãng OEM Android (Xiaomi/Oppo/Samsung/Realme).

---

### Phân hệ TV2 — Learning & Document Management (Huỳnh Vĩnh An · AI tại `08, 09`)

#### `06` — Không gian tài liệu học phần, đồng bộ App & Web
- **(a) Owner & Target:** TV2 · Không AI · `users/{uid}/documents/{docId}` + `versions/{versionId}` + Supabase bucket private `uniflow-private` (`uploadIntentKey` / `finalizeKey`, state machine `INTENT_CREATED → PENDING → VERIFYING → READY | FAILED → ORPHAN_CANDIDATE → DELETED`).
- **(b) Mã v3.1:** `F2.01–F2.05` (gồm Web Upload P0 bắt buộc).
- **(c) Code trên `origin/develop`:** Full UI/domain mock (`MyCoursesScreen`, `DocumentLibraryScreen`, `LearningContainer`, `UploadDocumentUseCase`, `RetryUploadUseCase`, `DeleteDocumentUseCase`, `RenameDocumentUseCase`, `ValidateUpload`, `DocumentLimits` `< 20 MiB`, `VietnameseTextSearch`, `LearningFileRepository`). `LearningDataMode.FIREBASE` ném **`NotImplementedError`**. Tests: 12 unit test files + 8 ảnh mock `images/tv2/`. Stub `web-upload/public/index.html`.
- **(d) Nhánh chưa merge:**
  - `product-readiness @ 148b52a`: guard không xóa tài liệu đang được tham chiếu (`DeleteDocumentUseCase.kt`).
  - `origin/feature/tv2-an-document-viewer @ 9c162b8`: `AndroidPdfPageSource`, `AndroidExternalDocumentOpener`, `ViewerContent` (mock, 44 files, `NOT_VERIFIED`).
  - `origin/feature/tv2-an-web-upload @ b8b75ab`: Web Upload đầy đủ trên mock (11 files, `app.js`, `uploader.js`, `validator.js`, `tests/web-upload.test.mjs` 311L; trễ 88 commit so với `develop`, `NOT_VERIFIED`).
- **(e) Reuse:** Toàn bộ UI `MyCoursesScreen`, `DocumentLibraryScreen`, domain validators (`ValidateFileName`, `ValidateUpload`, `VietnameseTextSearch`), `FilterAndSortDocuments`, `UploadItemUiState`.
- **(f) Refactor:** Thay `LearningDataMode.MOCK` / `Fake*`; tách 2 khóa `uploadIntentKey` / `finalizeKey`; chuyển `filesDir/cache_uid_{uid}/{docId}_v{version}.bin`; chặn xóa `409 REFERENCED`.
- **(g) Migrate:** **Firebase Storage SDK (`personalDocumentStorageReference`) → Supabase Storage private qua Edge Signed URLs**; Firestore `documents` v0 → `versions` subcollection V2; Web Upload mock → Firebase Hosting tĩnh gọi Edge thật.
- **(h) Build new:** Edge endpoints `upload-intent`, `finalize`, `download-url`, `cleanup-orphans` (Cron); Android HTTP adapter; tích hợp `CourseRepository` thật từ TV4; PDF Viewer thật tải bytes từ cache/Supabase.
- **(i) Dependencies & Tags:** **PoC 1**, HTTP client thống nhất, TV4 `CourseRepository`. Tags: `UI: EXTEND_EXISTING` · `Domain: EXTEND_EXISTING` · `Data: MIGRATION_REQUIRED` · `Backend: NEW_IMPLEMENTATION + BLOCKED_BY_POC` · `Test: REUSE_AS_IS (mock)`.
- **(j) Rủi ro:** Không có atomic transaction xuyên Firestore–Supabase; dễ sinh orphan object nếu upload bị gián đoạn giữa chừng.

#### `07` — Ghi chú kiến thức liên kết tài liệu gốc
- **(a) Owner & Target:** TV2 · Không AI · `users/{uid}/notes/{noteId}` (`docId`/`sourceVersionId`/`pageNumber` nullable cho ghi chú độc lập; giữ `sourceVersionId` bất biến).
- **(b) Mã v3.1:** `F2.08`.
- **(c) Code trên `origin/develop`:** Không có (chưa có route Notes).
- **(d) Nhánh chưa merge:** `origin/feature/tv2-an-smart-notes @ 521e2b9` (86 files, `NoteItem`, `NoteDraft`, `MarkdownBlock`, `NoteFilter`, `SyncState`, mock; trễ 76 commit, `NOT_VERIFIED`).
- **(e) Reuse:** Salvage domain models (`NoteItem`, `MarkdownBlock`, `NoteFilter`) và UI components từ `tv2-an-smart-notes` sau rà soát diff.
- **(f) Refactor:** Bổ sung guard null-safe cho ghi chú độc lập không gắn PDF; bất biến hóa `sourceVersionId` khi tài liệu gốc lên `v2`; cảnh báo nguồn đã xóa thay vì cascade delete.
- **(g) Migrate:** `FakeLearningRepository` → Firestore `users/{uid}/notes` + Rules owner-only.
- **(h) Build new:** Route & kết nối mở đúng trang tài liệu gốc (`06`), tạo ghi chú từ AI Tutor (`08`), trạng thái `UNRESOLVED ↔ REVIEW_NEEDED ↔ CLARIFIED`.
- **(i) Dependencies & Tags:** Phụ thuộc `06`. Tags: `UI/Domain: EXTEND_EXISTING (nếu salvage từ tv2-an-smart-notes)` · `Data/Rules: NEW_IMPLEMENTATION`.
- **(j) Rủi ro:** `tv2-an-smart-notes` dựa trên branch cũ trước PR #19–#21, cần cherry-pick/port cẩn thận thay vì merge thẳng.

#### `08` — Trợ lý tài liệu AI & ôn tập bằng tự giải thích
- **(a) Owner & Target:** TV2 · **CÓ AI** (Edge + Gemini Free) · `users/{uid}/tutorSessions/{sessionId}` (`excerptCheckStatus` tách biệt với `claimSupportStatus` do người học tự xác nhận).
- **(b) Mã v3.1:** `F2.06`, `F2.07`.
- **(c) Code trên `origin/develop`:** Chỉ có stub fail-closed `documentAssistant` trong `functions/src/index.ts` và `UnavailableGeminiClient` trong `functions/src/ai/geminiClient.ts`.
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** Concept boundary `AiOperation = "DOCUMENT_ASSISTANT"` từ `geminiClient.ts`.
- **(f) Refactor:** Không.
- **(g) Migrate:** Endpoint `documentAssistant` chuyển từ Firebase Callable stub sang Supabase Edge + Gemini Free API.
- **(h) Build new:** PDF text extraction (license sạch, tránh GPL/AGPL), prompt & citation verifier (`EXCERPT_FOUND | EXCERPT_NOT_CONFIRMED | UNVERIFIED_PAGE_MISSING`), UI mode `QA` & `SELF_EXPLAIN` revisions, cache server theo `(uid, docId, sourceVersionId, pageRange, operation, promptVersion)`, fallback khi `429`/timeout, promote sang Note (`07`).
- **(i) Dependencies & Tags:** **PoC 3**, phụ thuộc `06`, `07`. Tags: `All layers: NEW_IMPLEMENTATION + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Quota Gemini Free Tier thấp; trích xuất tiếng Việt từ PDF scan/font lỗi.

#### `09` — Kiểm tra kiến thức & phân tích phần còn yếu
- **(a) Owner & Target:** TV2 · **CÓ AI** (tùy chọn nháp câu hỏi; chấm/phân tích deterministic) · `users/{uid}/quizzes`, `quizAttempts` (private tuyệt đối), `flashcards`. Guard `halfLifeDays > 0`, `minSamples >= 1`, `wSum > 0`.
- **(b) Mã v3.1:** `F2.09`, `F2.10`, `F2.11`.
- **(c) Code trên `origin/develop`:** Chỉ có stub `generateLearningContent` trong `functions/src/index.ts`.
- **(d) Nhánh chưa merge:** `origin/feature/tv2-an-quiz-flashcards-progress @ 05a4ed5` (112 files, `FlashcardModels`, `LearningHistoryModels`, mock; trễ 76 commit, `NOT_VERIFIED`).
- **(e) Reuse:** Salvage domain/UI quiz & flashcards từ `tv2-an-quiz-flashcards-progress` sau review.
- **(f) Refactor:** Áp dụng đủ guard `halfLifeDays/minSamples/wSum`, tách `WEAK` vs `INSUFFICIENT_DATA`, đảm bảo `quizAttempts` không bao giờ lọt vào Study Pack (`10`).
- **(g) Migrate:** Mock → Firestore `quizzes`/`quizAttempts`/`flashcards` + AI draft chuyển sang Supabase Edge (`generateLearningContent`).
- **(h) Build new:** Đẩy lịch ôn (SRS/gap) sang TV1 (`workItemRefs` / `QUIZ_REVIEW`).
- **(i) Dependencies & Tags:** **PoC 3** (cho AI draft; luồng manual không bị chặn), phụ thuộc `06/07`, tích hợp TV1 `02`. Tags: `UI/Domain: EXTEND_EXISTING (nếu salvage)` · `Data/BE: MIGRATION_REQUIRED + NEW_IMPLEMENTATION`.
- **(j) Rủi ro:** Branch `tv2-an-quiz-flashcards-progress` rất lớn và cũ (112 files, nối tiếp Viewer+Notes).

#### `10` — Biên soạn, chia sẻ & tải gói ôn tập (Study Pack)
- **(a) Owner & Target:** TV2 · Không AI · `studyPacks/{packId}`, `snapshots/{snapshotId}` (`reserveStableSnapshotId`, bất biến, strip `quizAttempts`), `grants/{targetUid}` (`ACTIVE|REVOKED|EXPIRED`).
- **(b) Mã v3.1:** Nghiệp vụ V2 mới (không có mã v3.1 trực tiếp).
- **(c) Code trên `origin/develop`:** Không có.
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** Storage helper & cache layer của `06`.
- **(f) Refactor:** Không.
- **(g) Migrate:** Không.
- **(h) Build new:** Edge endpoints tạo snapshot (idempotent), grant/revoke quyền, cấp Signed URL đọc snapshot theo grant hiện tại; UI soạn pack, chia sẻ UID/mã, thu hồi & xử lý `403` phía người nhận.
- **(i) Dependencies & Tags:** **PoC 1**, phụ thuộc `06`, `09`. Tags: `All layers: NEW_IMPLEMENTATION + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Không thu hồi được file người nhận đã tải offline hoặc Signed URL cũ chưa hết TTL — phải công bố rõ trên UI.

---

### Phân hệ TV3 — Project & Team Management (Nguyễn Quốc Nam · AI tại `11, 15`)

#### `11` — Phân tích đề bài & xây dựng kế hoạch đồ án
- **(a) Owner & Target:** TV3 · **CÓ AI** (Edge + Gemini Free) · `projects/{projectId}/requirements`, `milestones`, `deliverables`. Promote task dùng `idempotencyKey = sha256(projectId|reqId|stableDraftId)`, `assigneeUid = null`.
- **(b) Mã v3.1:** `F3.01–F3.04`.
- **(c) Code trên `origin/develop`:** Chỉ có stub `analyzeAssignment` trong `functions/src/index.ts`.
- **(d) Nhánh chưa merge:** `origin/tv3-p1-supabase @ 92c0eb5` đã có `functions/src/ai/draftNewProject.ts`, `projectGemini.ts`, `projectBlueprint.ts`, `ProjectBlueprint.kt`, `AiProjectEditor.kt` (`NOT_VERIFIED` trên baseline `develop`).
- **(e) Reuse:** Pattern draft/review từ `tv3-p1-supabase` sau khi audit tách khỏi Firebase Functions.
- **(f) Refactor:** Chuyển Gemini call sang Supabase Edge, bổ sung traceability `linkedTaskIds`, `idempotencyKey`, chặn AI tự phân công.
- **(g) Migrate:** Firebase Callable AI draft → Supabase Edge.
- **(h) Build new:** UI requirement traceability matrix, confirm gate `OWNER/LEADER`.
- **(i) Dependencies & Tags:** **PoC 2, PoC 3**. Tags: `All layers: NEW_IMPLEMENTATION (có prototype ở tv3-p1-supabase) + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Output AI sai lệch yêu cầu đề bài; bắt buộc human-in-the-loop review trước `CONFIRMED`.

#### `12` — Phân công & cân đối khối lượng công việc
- **(a) Owner & Target:** TV3 · Không AI · `projects/{projectId}/members` (`capacityHours: number | null`, 4 trạng thái `CAPACITY_UNKNOWN / INVALID_CAPACITY / NO_CAPACITY / OK|WARNING|OVERLOADED`), `tasks` (`dependsOnTaskIds[]` Kahn DAG), `assignmentHistory`.
- **(b) Mã v3.1:** `F3.06` (manual/rule-based), `F3.15` (+ giữ cảnh báo trễ/bị chặn từ `F3.16`).
- **(c) Code trên `origin/develop`:** `feature/project/domain/ProjectModels.kt`, `ProjectInput.kt`, `data/ProjectRepository.kt`, `ui/ProjectScreen.kt`, `ProjectEditors.kt`, `ProjectViewModel.kt`, `functions/src/project/commands.ts` (214L), `validation.ts`. Tests: `ProjectInputTest`, `ProjectProgressTest`, `project-validation.test.mjs`, `project-mvp-smoke.mjs` (58 checks).
- **(d) Nhánh chưa merge:** PR #22 (`2c4be04`) và `origin/tv3-p1-supabase` (`92c0eb5`) thêm `ProjectMemberSlots.kt`, `ProjectInsights.kt`, `ProjectOverview.kt`, `memberSlots.ts`, `p1.ts` (`NOT_VERIFIED`).
- **(e) Reuse:** Transaction/receipt idempotency logic (`projectOperations`), invite code SHA-256, `validation.ts` rules.
- **(f) Refactor:** Bổ sung `capacityHours: number | null` đủ 4 nhánh, Kahn DAG cycle check cho `dependsOnTaskIds[]`, `assignmentHistory` audit log, cảnh báo quá tải/trễ hạn động (không lưu status giả).
- **(g) Migrate:** **`functions/src/project/commands.ts` (Firebase Callable) → Supabase Edge `POST /v1/projects/command`**.
- **(h) Build new:** UI biểu đồ workload & dependency blocking cảnh báo trực quan.
- **(i) Dependencies & Tags:** **PoC 2**, TV1/TV4 refs. Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data: EXTEND_EXISTING` · `Backend: MIGRATION_REQUIRED + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Nghẽn cổ chai transport chuyển từ Firebase Callable sang Deno Edge + xử lý Int64 JSON từ Android.

#### `13` — Thực hiện, nộp sản phẩm & nghiệm thu task (Kanban)
- **(a) Owner & Target:** TV3 · Không AI · Kanban enum duy nhất **`TODO | IN_PROGRESS | IN_REVIEW | CHANGES_REQUESTED | DONE`** (bỏ `REOPENED_BY_LEADER`, `OVERDUE` tính động), `submissions` (bất biến, Supabase private), `reviews`.
- **(b) Mã v3.1:** `F3.07`, `F3.08`, `F3.12–F3.14`, `F3.18`.
- **(c) Code trên `origin/develop`:** Kanban 5 trạng thái chạy Firestore read + Firebase Callable write; 17 instrumentation tests + 16 ảnh PNG (PR #16). `storage.rules` đang chặn write `/projects/{projectId}/**`.
- **(d) Nhánh chưa merge:** `origin/tv3-p1-supabase @ 92c0eb5` **đã có** `supabase/functions/project-api/` (`index.ts`, `handler.ts`, `callable.ts`, `files.ts`, `storage.ts`, `bootstrap.ts`), `supabase/migrations/202612190001_private_project_files.sql`, `ProjectCallable.kt`, `FirebaseProjectFiles.kt`, `ProjectFilesPanel.kt`, `ProjectDelivery.kt`, `ProjectSupabaseSdkTest.kt` (`NOT_VERIFIED` trên `develop`).
- **(e) Reuse:** Kanban UI, version optimistic lock (`aborted` → `409 STALE_VERSION`), `project-api` Edge prototype từ `tv3-p1-supabase`.
- **(f) Refactor:** Chuẩn hóa reopen `DONE → IN_PROGRESS | CHANGES_REQUESTED` kèm `auditReason`; bổ sung subcollection `submissions` bất biến & `reviews` với `checklistSnapshot[]`; chốt quy tắc reviewer độc lập (Pending Decision).
- **(g) Migrate:** Callable → Supabase Edge; Project Storage (hiện `write: false` và lệch `deleted != true`) → Supabase private `uniflow-private/projects/...`.
- **(h) Build new:** Tích hợp xuất bản ghi minh chứng đã `DONE` sang TV5 (`25`).
- **(i) Dependencies & Tags:** **PoC 1, PoC 2**. Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data/BE/Storage: MIGRATION_REQUIRED + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Lệch policy `member()` giữa Firestore và Storage cũ; cần đồng bộ kiểm `project.deleted != true` ở Edge.

#### `14` — Tìm lịch họp & xác nhận tham gia
- **(a) Owner & Target:** TV3 · Không AI · `projects/{projectId}/meetings`. Chỉ tính `AVAILABLE/UNAVAILABLE` khi `consented == true && complete == true` (thiếu → `UNKNOWN`).
- **(b) Mã v3.1:** `F3.10`.
- **(c) Code trên `origin/develop`:** Chỉ có interface `AvailabilityRepository` và `FakeAvailabilityRepository` trong `core/model/`. Chưa có UI/backend meetings.
- **(d) Nhánh chưa merge:** `origin/tv3-p1-supabase @ 92c0eb5` có `ProjectMeetings.kt`, `ProjectMeetingCalendar.kt`, `MeetingReminders.kt` (`NOT_VERIFIED`).
- **(e) Reuse:** `Availability` / `BusyInterval` DTO trong `SharedContracts.kt`; UI prototype từ `tv3-p1-supabase`.
- **(f) Refactor:** Kiểm tra chặt `consented && complete` và hiển thị rõ `UNKNOWN` thay vì coi là rảnh.
- **(g) Migrate:** Meeting CRUD sang Supabase Edge `POST /v1/projects/command`.
- **(h) Build new:** Real `AvailabilityRepository` đọc projection opt-in từ TV1 + đẩy lịch họp `CONFIRMED` sang TV1 (`MEETING`).
- **(i) Dependencies & Tags:** **PoC 2**, TV1 `01/04` opt-in availability. Tags: `UI/Domain: EXTEND_EXISTING (nếu salvage tv3-p1-supabase)` · `Data/BE: NEW_IMPLEMENTATION`.
- **(j) Rủi ro:** Rò rỉ lịch cá nhân nếu không tách chi tiết sự kiện khỏi khoảng busy (`BusyInterval` chỉ có `start/end`).

#### `15` — Biên bản họp & theo dõi quyết định, đầu việc
- **(a) Owner & Target:** TV3 · **CÓ AI** (Edge + Gemini Free) · `minutes`, `decisions`, `actions` (**`stableActionId` bất biến qua các `minutesVersion`** + `idempotencyKey = sha256(projectId|meetingId|stableActionId)`).
- **(b) Mã v3.1:** Thay vị trí `F3.16` (quy tắc cảnh báo trễ/chặn giữ tại `12`).
- **(c) Code trên `origin/develop`:** Không có.
- **(d) Nhánh chưa merge:** Cần kiểm tra thêm mức độ meeting notes trong `tv3-p1-supabase` (tài liệu `TV3_P1.md`, `NOT_VERIFIED`).
- **(e) Reuse:** Edge auth/command pipeline của `12/13`.
- **(f) Refactor:** Không.
- **(g) Migrate:** Không.
- **(h) Build new:** Editor biên bản versioned, decision state machine (`PROPOSED → CONFIRMED → IMPLEMENTED | UNIMPLEMENTED | SUPERSEDED`), AI extract actions qua Edge (optional), nút convert action → task idempotent theo `stableActionId`.
- **(i) Dependencies & Tags:** **PoC 2, PoC 3**, phụ thuộc `12`, `14`. Tags: `All layers: NEW_IMPLEMENTATION + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Chỉnh sửa biên bản lên `v2` nếu sinh ID action mới sẽ tạo task trùng khi promote lại.

---

### Phân hệ TV4 — Academic Performance & Graduation Planning (Trương Lê Vũ Hoàng · AI chỉ PDF/ảnh tại `17`)

#### `16` — Phân tích kết quả học tập, mục tiêu điểm & mô phỏng GPA
- **(a) Owner & Target:** TV4 · Không AI · `users/{uid}/semesters`, `courses`, `courseAttempts`, `gpaScenarios` (tách khỏi điểm thật), `gradingPolicies`. Guard `0/0` ở `maxPossibleGpa`, cờ `alreadyAchieved` khi `neededAvg <= 0`.
- **(b) Mã v3.1:** `F4.05`, `F4.06`, `F4.08–F4.11`.
- **(c) Code trên `origin/develop`:** `CourseResultsScreen`, `GpaSimulatorScreen`, `CalculateGpaUseCase`, `SimulateGraduationUseCase`, `PerformanceRepository`, **`FakePerformanceRepository`**. Tests: `AssessmentCalculationTest`, `GoalSimulationTest`, `GpaCalculationTest` + 5 ảnh `images/tv4/`.
- **(d) Nhánh chưa merge:** `product-readiness @ 148b52a` thêm header chung + nhãn demo.
- **(e) Reuse:** Toàn bộ UI 2 màn + pure GPA/simulation math (đã tách earned credits ở PR #12).
- **(f) Refactor:** Vá chia 0 tại `maxPossibleGpa`, thêm `alreadyAchieved`, phân biệt rõ `null` vs `0.0`, tách `gpaScenarios` khỏi `courseAttempts`.
- **(g) Migrate:** **`FakePerformanceRepository` → Firestore thật theo UID** + trở thành canonical writer cho `CourseRepository`/`SemesterRepository` mà TV1/TV2/TV3 đọc.
- **(h) Build new:** `gradingPolicies` editor + validation Rules `courses`/`semesters`/`courseAttempts`.
- **(i) Dependencies & Tags:** Contract A06 `CourseRef`/`SemesterRef`/`AcademicSummary`. Tags: `UI: REUSE_AS_IS` · `Domain: REFACTOR_REQUIRED` · `Data/Rules: MIGRATION_REQUIRED`.
- **(j) Rủi ro:** Nếu TV4 chậm chuyển sang Firestore thật, TV1/TV2/TV3 tiếp tục thiếu nguồn môn/học kỳ chuẩn.

#### `17` — Nhập và chuẩn hóa chương trình đào tạo (CTĐT) từ tài liệu
- **(a) Owner & Target:** TV4 · **CÓ AI** (chỉ khi nguồn PDF/ảnh qua Edge; CSV/manual không dùng AI) · `users/{uid}/curricula/{curriculumId}/versions/{versionId}` (`equivalences[]`, `blocks[]`, `allowSplitCourseCredits`).
- **(b) Mã v3.1:** `F4.01`, `F4.02`.
- **(c) Code trên `origin/develop`:** `AcademicRoadmapScreen`, `RoadmapViewModel`, `RoadmapTest` (mock data).
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** `AcademicRoadmapScreen` shell & list components.
- **(f) Refactor:** Gỡ dữ liệu cứng; bổ sung validation không trùng mã, tín chỉ `1..20`, **kiểm tra chu trình tiên quyết (Kahn)**.
- **(g) Migrate:** Mock → Firestore `curricula/{id}/versions/{vId}` + file gốc PDF/ảnh trên Supabase private qua Edge.
- **(h) Build new:** CSV parser offline (ưu tiên làm trước), AI extraction endpoint cho PDF/ảnh (PoC 3), màn review draft trước `confirmedAt`.
- **(i) Dependencies & Tags:** **PoC 3** (chỉ PDF/ảnh), **PoC 7** (cấu trúc CTĐT HCMUS), **PoC 1** (lưu file gốc). Tags: `UI: EXTEND_EXISTING` · `Domain/Data/BE: NEW_IMPLEMENTATION + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Quy chế/CTĐT thay đổi theo từng khóa; không tự khóa quy tắc chưa xác minh.

#### `18` — Đối chiếu tiến độ chương trình & điều kiện tốt nghiệp (Degree Audit)
- **(a) Owner & Target:** TV4 · Không AI · `users/{uid}/degreeAudits/{auditId}` (**MRV constrained backtracking**, `equivalences[]`, `maxExpandedStates = 20000`, `maxTimeMs = 150`, fallback `HEURISTIC_FALLBACK_BOUNDED`).
- **(b) Mã v3.1:** `F4.03`, `F4.04`, `F4.15`.
- **(c) Code trên `origin/develop`:** `GraduationProgressScreen`, `ProgressViewModel`, `CalculateProgressUseCase`, `GraduationProgressTest` (dùng `FakePerformanceRepository`).
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** UI tổng quan tiến độ tín chỉ.
- **(f) Refactor:** **Thay thuật toán tính tổng/greedy đơn giản bằng MRV constrained backtracking** (đã dry-run PASS Node.js cho phản chứng `A:{M1,M2}, B:{M1}`), chỉ đọc `courseAttempts` thật (cấm trộn `gpaScenarios`), xuất `unknownRules[]` cho rule chưa xác minh.
- **(g) Migrate:** Mock → Firestore snapshot bất biến `degreeAudits/{auditId}`.
- **(h) Build new:** UI chỉnh tay phân bổ khi chạm trần `HEURISTIC_FALLBACK_BOUNDED` + hiển thị `UNKNOWN_RULE`.
- **(i) Dependencies & Tags:** **PoC 7**, phụ thuộc `16`, `17`. Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data: MIGRATION_REQUIRED + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Trường hợp quy chế tốt nghiệp (ngoại ngữ/GDTC/GDQP) chưa xác nhận chính thức với trường.

#### `19` — Biên soạn báo cáo học tập & tiến độ tốt nghiệp
- **(a) Owner & Target:** TV4 · Không AI · `users/{uid}/reportVersions/{reportId}` (PDF A4, bất biến, nhãn `[MÔ PHỎNG]` nếu `includeSimulation == true`, disclaimer không thay bảng điểm chính thức).
- **(b) Mã v3.1:** `F4.16` (thay vị trí `F4.14`).
- **(c) Code trên `origin/develop`:** Không có.
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** Số liệu tổng hợp từ `16`, `18`, `20`.
- **(f) Refactor:** Không.
- **(g) Migrate:** Không.
- **(h) Build new:** Report Builder UI (chọn học kỳ/sections/charts/commentary), Android PDF A4 generator có guard `splitOversizedBlockOrScale` (chống lặp vô hạn khi khối cao > 1 trang), snapshot `reportVersions` bất biến, xuất/chia sẻ PDF.
- **(i) Dependencies & Tags:** Phụ thuộc `16`, `18`. Tags: `All layers: NEW_IMPLEMENTATION`.
- **(j) Rủi ro:** Tràn trang/font tiếng Việt trong `PdfDocument` native Android cần test thật.

#### `20` — Tự đánh giá rèn luyện & quản lý minh chứng hoạt động
- **(a) Owner & Target:** TV4 · Không AI · `users/{uid}/conductTerms/{termId}/entries/{entryId}` (tách `selfAssessedScore` vs `officialScore`, chặn âm/NaN, dedup `criterionId|activityRefId`, ảnh `.webp` trên Supabase private).
- **(b) Mã v3.1:** `F4.12`, `F4.13`.
- **(c) Code trên `origin/develop`:** `ConductScoreScreen`, `ConductViewModel`, `ConductRecord`, `ConductScoreTest` (dùng `FakePerformanceRepository`).
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** UI form tự đánh giá & model cơ bản.
- **(f) Refactor:** Chặn điểm âm/NaN trước khi cộng trần rubric; chống cộng trùng; tách rõ điểm tự chấm vs chính thức.
- **(g) Migrate:** Mock → Firestore `conductTerms/entries` + ảnh minh chứng lưu Supabase private qua Edge (`uploadIntentKey`/`finalizeKey`).
- **(h) Build new:** Nén ảnh `.webp`, chụp/chọn minh chứng (`CameraX` tùy chọn hoặc SAF picker), gắn timestamp (không xem là xác thực chính thức).
- **(i) Dependencies & Tags:** **PoC 1**, **PoC 7** (rubric ĐRL HCMUS). Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data/Storage: MIGRATION_REQUIRED + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Rubric ĐRL từng khoa/năm khác nhau; cần cờ phiên bản rubric.

---

### Phân hệ TV5 — Student Growth & Career Development (Trần Tiến Đạt · Rule-based, Không AI)

#### `21` — Đối chiếu CV với JD & phân tích khoảng cách kỹ năng
- **(a) Owner & Target:** TV5 · **Không AI (Rule-based)** · `users/{uid}/matchReports/{reportId}` (5 trạng thái kỹ năng, tái chuẩn hóa trọng số — bỏ `avgOr0`, `coverageRatio`, `missingRequiredCount`, trả `score: null` khi `< minCoverage 0.50`).
- **(b) Mã v3.1:** `F5.03`, `F5.04` (manual), `F5.05`.
- **(c) Code trên `origin/develop`:** `CareerProfileScreen`, `CareerProfileViewModel`, `CareerProfileModels`, `CareerValidators`, `ProfileAndPortfolioViewModelTest` (global singleton `CareerServiceLocator` / `InMemoryCareerDataSource`).
- **(d) Nhánh chưa merge:** PR #18 (`origin/feature/tv5-career-p1 @ f6d7220`, 49 files, trễ 69 commit) có `AnalyzeSkillGapUseCase.kt` (101L) & `SkillGapModels.kt` (in-memory, `NOT_VERIFIED` trên `develop` mới). `product-readiness` tách container theo navigation entry.
- **(e) Reuse:** UI Profile/JD nhập tay, validator, khung `AnalyzeSkillGapUseCase` từ PR #18.
- **(f) Refactor:** **Sửa công thức matching** theo đúng V2 (5 trạng thái `VERIFIED_EVIDENCE / SELF_CLAIMED / NOT_FOUND_IN_CV / UNKNOWN_AMBIGUOUS / NOT_APPLICABLE`, tái chuẩn hóa trọng số, check `coverageRatio`). Gỡ `CareerServiceLocator` global singleton.
- **(g) Migrate:** `InMemoryCareerDataSource` → Firestore `users/{uid}/matchReports` + `careerProfiles`.
- **(h) Build new:** UI ma trận 5 trạng thái + hiển thị `INSUFFICIENT_DATA` rõ ràng.
- **(i) Dependencies & Tags:** Đọc `cvVersions` (`25`). Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data/Rules: MIGRATION_REQUIRED`.
- **(j) Rủi ro:** PR #18 cũ 69 commit và có thể vẫn dùng công thức cũ phạt nhóm rỗng — không merge thẳng.

#### `22` — Lập lộ trình phát triển kỹ năng theo mục tiêu
- **(a) Owner & Target:** TV5 · Không AI · `users/{uid}/roadmaps/{roadmapId}/milestones/{mId}` (Kahn cycle check `dependsOnMilestoneIds[]`, `COMPLETED_UNVERIFIED` vs `EVIDENCED`, `tv1SyncKey = roadmap:{id}:{mId}`).
- **(b) Mã v3.1:** `F5.01`, `F5.02`, `F5.06`, `F5.07`.
- **(c) Code trên `origin/develop`:** `CareerRoadmapP1Screen.kt` (tối giản), `CareerProfileModels` (in-memory).
- **(d) Nhánh chưa merge:** PR #18 (`f6d7220`) có `RoadmapModels.kt` (38L, `NOT_VERIFIED`).
- **(e) Reuse:** UI Explorer/Goal + khung milestone models.
- **(f) Refactor:** Thêm Kahn cycle check, validation effort/stage, tách `COMPLETED_UNVERIFIED` khỏi `EVIDENCED` (không tự nâng `VERIFIED_EVIDENCE` ở `21`).
- **(g) Migrate:** In-memory → Firestore `roadmaps/{id}/milestones`.
- **(h) Build new:** Đồng bộ/rút projection sang TV1 (`02`) qua `tv1SyncKey`.
- **(i) Dependencies & Tags:** Phụ thuộc `21`, tích hợp TV1 `02`. Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data/Rules: MIGRATION_REQUIRED`.
- **(j) Rủi ro:** Vòng đời xóa milestone phải rút sạch projection bên TV1.

#### `23` — Tổng hợp cơ hội & đối chiếu điều kiện cá nhân
- **(a) Owner & Target:** TV5 · **Không AI (Rule-based)** · Dedup 2 tầng: `opportunitySourceMappings/{sourceKey}` → `opportunities/{canonicalOpportunityId}` (`sourceLinks[]`, `deadlineHistory[]`, `approved: boolean`, `rules[].verified`). Bản nhập tay tại `users/{uid}/savedOpportunities`.
- **(b) Mã v3.1:** `F5.08`, `F5.09`, `F5.10` (manual), `F5.11`, `F5.12`.
- **(c) Code trên `origin/develop`:** `OpportunityHubScreen`, `OpportunityImportDialog`, `ImportOpportunityUseCase`, `DevCareerFixtures`, `OpportunityImportAndFilterTest` (in-memory). Rules đã có `match /opportunities` read khi `status == "APPROVED"`.
- **(d) Nhánh chưa merge:** PR #18 (`f6d7220`) có `CheckEligibilityUseCase.kt` (142L), `FilterAndRankOpportunitiesUseCase.kt` (141L) (fixture học vụ, `NOT_VERIFIED`). `build/develop-demo` sửa `DevCareerFixtures.kt` (+405L, chưa commit).
- **(e) Reuse:** UI Hub/filter/import tay, cấu trúc `CheckEligibilityUseCase` từ PR #18.
- **(f) Refactor:** **Bỏ title/deadline khỏi khóa dedup**, thay bằng `sourceKey = sha256(namespace | id/canonicalUrl)`; phân biệt `INSUFFICIENT_DATA` vs `UNVERIFIED_RULE`; đồng bộ `status == "APPROVED"` (Rules v0) ↔ `approved: boolean` (V2).
- **(g) Migrate:** In-memory → Firestore + **Supabase Cron (`syncOpportunities`)** thay Firebase `onSchedule` stub.
- **(h) Build new:** Adapter nguồn trường nhẹ (CTSV/FIT) + ingest/upsert server-side, consent đọc `AcademicSummary` từ TV4.
- **(i) Dependencies & Tags:** **PoC 6**, TV4 `AcademicSummary` opt-in. Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data/BE: MIGRATION_REQUIRED + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Nguồn ngoài (TopCV/ITviec/Facebook) dễ chặn crawl hoặc đổi HTML; luôn phải giữ nhập tay/share link.

#### `24` — Quản lý quá trình ứng tuyển & chuẩn bị hồ sơ
- **(a) Owner & Target:** TV5 · Không AI · `users/{uid}/applications/{appId}` (**`internalCalendarSyncConsent: boolean = false` mặc định**, tách biệt khỏi OS `READ_CALENDAR`, `tv1EventKeyPrefix = career:{appId}`).
- **(b) Mã v3.1:** `F5.13`, `F5.14`.
- **(c) Code trên `origin/develop`:** `ApplicationWorkspaceScreen`, `ApplicationWorkspaceViewModel`, `UpdateApplicationTrackingUseCase`, `CareerLinkedEventRepository`, `ApplicationTrackingAndCalendarSyncTest` (opt-in OFF đã sửa ở PR #8 + 19 ảnh P0; nhưng vẫn in-memory).
- **(d) Nhánh chưa merge:** `product-readiness @ 148b52a` sửa scope demo theo session/UID. PR #18 mở rộng thêm `ApplicationWorkspaceScreen/ViewModel`.
- **(e) Reuse:** Flow consent opt-in, checklist, UI workspace, regression tests PR #8.
- **(f) Refactor:** Đổi tên/chuẩn hóa field `syncToCalendar` → `internalCalendarSyncConsent`, tách bạch khỏi Android `READ_CALENDAR`, đủ vòng đời tạo/sửa/hủy/xóa/tắt công tắc.
- **(g) Migrate:** In-memory → Firestore `users/{uid}/applications` + validation Rules (hiện `allow read, write: if owner(uid)` không kiểm schema).
- **(h) Build new:** Kết nối consumer `LinkedEventRepository` thật sang TV1 (`01/02` Calendar).
- **(i) Dependencies & Tags:** TV1 Calendar consumer, `cvVersions` (`25`). Tags: `UI: REUSE_AS_IS` · `Domain: EXTEND_EXISTING` · `Data/Rules: MIGRATION_REQUIRED`.
- **(j) Rủi ro:** Hiện chưa có consumer thật phía TV1 nhận interview event.

#### `25` — Xây dựng CV & portfolio từ minh chứng thực tế
- **(a) Owner & Target:** TV5 · Không AI · `cvDrafts` (`revision`), `cvCounters` (`lastVersion`), `cvOps/{requestId}` (idempotency), `cvVersions` (bất biến, `isPublic = false` mặc định, `pinnedTv3Refs[]`).
- **(b) Mã v3.1:** `F5.15`, `F5.16`.
- **(c) Code trên `origin/develop`:** `PortfolioScreen`, `PortfolioViewModel`, `PortfolioModels`, `ProfileAndPortfolioViewModelTest` (in-memory; `FileRepository` & `ProjectSummaryRepository` là fake).
- **(d) Nhánh chưa merge:** Không có.
- **(e) Reuse:** UI portfolio/chứng chỉ & validators cơ bản.
- **(f) Refactor:** **Bổ sung Firestore transaction kiểm `draftRevision` (`409 REVISION_CONFLICT`), `cvCounters`, `cvOps[requestId]`, khôi phục bất biến** (tránh mất dữ liệu khi 2 thiết bị cùng lưu).
- **(g) Migrate:** In-memory → Firestore `cvDrafts/cvCounters/cvOps/cvVersions` + file CV/chứng chỉ trên Supabase private qua Edge.
- **(h) Build new:** Xuất PDF CV, `pinnedTv3Refs` thật đọc submission đã `DONE` từ TV3 (`13`), kiểm soát quyền chia sẻ minh chứng.
- **(i) Dependencies & Tags:** **PoC 1**, TV3 `13`, TV2 `06` file layer. Tags: `UI: EXTEND_EXISTING` · `Domain: REFACTOR_REQUIRED` · `Data/Storage: MIGRATION_REQUIRED + BLOCKED_BY_POC`.
- **(j) Rủi ro:** Đồng bộ minh chứng TV3 bị sửa/xóa sau khi CV đã xuất bản → bắt buộc lưu snapshot metadata trong `cvVersions`.

---

## 3. Kiểm kê thành phần Legacy & Quyết định giữ / thay / gỡ

### 3.1. Ánh xạ các mã v3.1 đã loại bỏ hoặc thay thế (trong tổng 74 mã `F1.xx–F5.xx`)

- **4 mã đã loại bỏ chính thức (theo `UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md`):** `F3.11`, `F3.17`, `F4.07`, `F5.17`.
- **3 mã đã thay vị trí:** `F1.06 → 04`, `F3.16 → 15` *(riêng quy tắc cảnh báo trễ/bị chặn giữ tại `12`)*, `F4.14 → 19`.
- **Tính năng v3.1 cũ đã loại bỏ khỏi scope từ trước:** Google Drive Integration, Member Presence, SOS Collaboration, Group Focus Session. (Đã xác nhận không khôi phục trong V2.)

### 3.2. File / Stub Legacy đang tồn tại trong `origin/develop @ 6460d7a`

| File / Symbol | Phân loại | Lý do & Kiểm tra bắt buộc trước khi gỡ/sửa |
|---|---|---|
| `LegacyClassInterval` + `FirestoreClassSessionMapper` | **`KEEP_COMPATIBILITY`** | Bảo toàn đọc dữ liệu `CLASS` v0 trong Firestore; read-only, không suy diễn recurrence |
| `firebase/storage.rules` + `FirebaseServices.personalDocumentStorageReference` | **`DEPRECATE_AFTER_MIGRATION`** | Giữ tạm cho tới khi PoC 1 + `06/10/13/20/25` cắt chuyển xong sang Supabase Storage private; **trước khi gỡ phải kiểm không còn import `firebase-storage`** |
| `functions/src/project/commands.ts` & `validation.ts` | **`DEPRECATE_AFTER_MIGRATION`** | Nguồn logic nghiệp vụ gốc để port sang Supabase Edge; chỉ gỡ sau khi `POST /v1/projects/command` vượt test ngang bằng & Android chuyển hẳn sang Edge |
| `functions/src/index.ts` stubs: `extractInformation`, `documentAssistant`, `generateLearningContent`, `analyzeAssignment`, `cleanupDocuments`, `syncOpportunities`, `dispatchNotifications` | **`DEPRECATE_AFTER_MIGRATION`** | Fail-closed stubs; không deploy mới lên Firebase Functions (Spark), gỡ sau khi Supabase Edge + Cron vận hành |
| `functions/src/index.ts`: **`sepayWebhook`** (HTTP 501) | **`SAFE_TO_REMOVE_WITH_CHECKS`** | Thanh toán / Buy Me a Coffee P2 nằm ngoài 25 nghiệp vụ V2. Kiểm không có client/webhook nào gọi trước khi xóa |
| `feature/support/ui/navigation/SupportNavGraph.kt`, `SupportPlaceholderScreen.kt` | **`SAFE_TO_REMOVE_WITH_CHECKS`** | Placeholder Buy Me a Coffee (ngoài 25 nghiệp vụ V2). Kiểm `RootNavGraph.kt` / `NavRoutes.kt` khi gỡ route |
| `AcademicPlaceholderScreen.kt`, `LearningPlaceholderScreen.kt`, `PerformancePlaceholderScreen.kt` | **`DEPRECATE_AFTER_MIGRATION`** | Placeholder UI v0; gỡ lần lượt khi các màn thật (`02–05`, `06–10`, `19`) được nối route |
| `CareerRoadmapP1Screen.kt` | **`DEPRECATE_AFTER_MIGRATION`** | Màn P1 tối giản trên `develop`; thay bằng Roadmap V2 (`22`) |
| `core/model/FakeRepositories.kt`, `FakeLearningRepository`, `FakePerformanceRepository`, `InMemoryCareerDataSource` | **`KEEP_COMPATIBILITY`** (chỉ cho unit test/preview) | Giữ làm test doubles trong `test/` hoặc debug preview tách biệt; **cấm nối vào production DI sau WP2** |
| `functions/src/ai/geminiClient.ts` (`UnavailableGeminiClient`) | **`DEPRECATE_AFTER_MIGRATION`** | Concept boundary `AiOperation` tái sử dụng sang Deno Edge; gỡ bản TS Firebase sau khi hoàn tất Edge AI |
| `uniflow-assets/tải xuống.svg`, `(1).svg`, `(2).svg` | **`SAFE_TO_REMOVE_WITH_CHECKS`** | 3 SVG sót lại không trang HTML nào tham chiếu (xác minh trong `verify_site.py` 43/46) |
| 9 file `docs/schema/*.md` v0 | **`KEEP_COMPATIBILITY`** (lịch sử) | Đánh dấu rõ tham chiếu lịch sử v0; nguồn chuẩn là `SCHEMA_V2.md` |
