# UNIFLOW — LỘ TRÌNH CHUYỂN ĐỔI V3.1 → V2 & KẾ HOẠCH TRIỂN KHAI

> **Mục tiêu:** Cung cấp kế hoạch kỹ thuật thực thi rõ ràng, giảm thiểu xung đột Git, chuyển đổi an toàn sang **Firebase Spark + Supabase Free + Gemini Free**, và khóa thứ tự triển khai cho 5 thành viên.  
> **Baseline:** `origin/develop @ 6460d7a` · **Phạm vi:** 25 nghiệp vụ V2 (`01–25`) đã đóng băng.

---

## 1. Chiến lược đồng bộ Git, 14 Worktrees & Nhánh chưa merge

### 1.1. Thứ tự xử lý bắt buộc (tránh mất dữ liệu / xung đột mù)

1. **Bảo toàn tuyệt đối trước mọi thao tác:**
   - Giữ nguyên `backup/tv1-academic-before-split-20261214 @ d77bbf0` và `stash@{0} @ ba899cc`.
   - Không chạy `git clean`, không xóa thư mục `D:\UniFlow\build\*` (đang chứa 13 worktree con).
2. **Bước A — Đưa tài liệu V2 đã đóng băng vào `develop` bằng PR riêng:**
   - Hiện 55 dirty entries chứa `SCHEMA_V2.md`, 5 trang `members/*.html`, `UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md` đang nằm trên nhánh phân kỳ `feature/tv1-academic @ d77bbf0` (`112` behind / `7` ahead).
   - **Không merge/reset trực tiếp nhánh gốc.** Tạo nhánh sạch `docs/v2-spec-freeze` từ `origin/develop @ 6460d7a`, copy có chọn lọc các file tài liệu V2 (loại bỏ `UniFlow-full.zip`, `ui-assets/`, `uniflow-ui-proposal.html`, `hs_err_pid*.log`), mở PR tài liệu để cả nhóm bám đúng nguồn chuẩn.
3. **Bước B — Đối chiếu & hợp nhất xung đột UI giữa 3 nguồn (PR #22, `product-readiness`, `develop-demo`):**
   - **6 file trùng nhau chính xác** giữa PR #22 (`2c4be04`) và `feat/product-readiness-ui-crud` (`148b52a`):
     1. `MainActivity.kt`
     2. `core/designsystem/theme/UniFlowTheme.kt`
     3. `feature/career/ui/navigation/CareerShellScreen.kt`
     4. `feature/performance/ui/navigation/PerformanceNavGraph.kt`
     5. `feature/project/ui/ProjectScreen.kt`
     6. `navigation/RootNavGraph.kt`
   - Cộng thêm **14 file UI tracked sửa chưa commit** + `StudyJournalComponents.kt` + `drawable-nodpi/` trong `D:\UniFlow\build\develop-demo`.
   - **Chiến lược:** Không merge mù cả 3 cùng lúc. Chốt **1 bộ Design System & App Shell duy nhất** (khuyến nghị giữ token/shell sạch + `UniFlowComponents.kt` từ `148b52a`, chọn lọc phần tốt từ `AppSurfaces.kt` của PR #22 sau khi có screenshot runtime; **archive** hoặc tách riêng WIP `StudyJournal` của `develop-demo`). Sau đó mới đưa phần **Academic `Deadline` + `Overview`** từ `148b52a` thành 1 PR domain riêng.
4. **Bước C — Quyết định số phận `origin/tv3-p1-supabase @ 92c0eb5` (198 files):**
   - Nhánh này là **siêu tập của PR #22** đã có prototype Supabase Edge (`supabase/functions/project-api/`), SQL migration private bucket (`202612190001_private_project_files.sql`), `ProjectCallable.kt`, `FirebaseProjectFiles.kt`, `ProjectTasksWidget.kt`, `MeetingReminders.kt` và AI PoC.
   - **Không merge nguyên khối 198 file vào `develop`.** Đề xuất **đóng/thay thế PR #22** nếu thống nhất đi theo Supabase, và tách `92c0eb5` thành các PR nhỏ theo ownership: (i) Foundation Supabase Edge Auth/Storage pattern (TV1+TV3), (ii) Project Command Edge port + private files (TV3), (iii) Meeting/Widget/UI P1 (TV3), (iv) AI Draft blueprint (TV3, sau PoC 3).
5. **Bước D — Xử lý PR #18 (`origin/feature/tv5-career-p1 @ f6d7220`, trễ 69 commit):**
   - Giữ mở (chưa merge). Rebase/đồng bộ trên `origin/develop` mới sau Bước A/B; **bắt buộc refactor công thức** trước khi merge: `21` (tái chuẩn hóa trọng số, 5 trạng thái), `22` (Kahn cycle check), `23` (dedup 2 tầng).
6. **Bước E — Xử lý 4 nhánh remote TV2 (`origin/feature/tv2-an-*`):**
   - Không merge nguyên chuỗi `viewer → smart-notes → quiz-flashcards-progress` (base cũ 76 commit, 112 files toàn mock).
   - **Salvage có chọn lọc** UI/domain thuần (ví dụ `AndroidPdfPageSource`, `MarkdownBlock`, `FlashcardModels`) và mã nguồn tĩnh `origin/feature/tv2-an-web-upload @ b8b75ab` khi triển khai `06/07/09` trên Firestore + Supabase thật.
7. **Bước F — Dọn các worktree đã merge (chỉ sau khi xác nhận không còn WIP):**
   - Có thể gỡ sau: `chore-sdk-baseline-worktree`, `shared-firebase-storage-foundation`, `shared-foundation-v1`, `tv1-a04-a05-worktree`, `tv1-timetable-worktree` (lưu ý xem lại `how e160650` trước), `main-review`, `pr-evidence-publish`. Kiểm tra delta `shared-development-environment @ d2425b0` trước khi dọn.

---

## 2. Ba kế hoạch Migration hạ tầng cốt lõi

### 2.1. Migration A — Firebase Storage → Supabase Storage (Private)

| Khía cạnh | AS-IS (`origin/develop`) | TO-BE (V2) |
|---|---|---|
| Provider | Firebase Storage SDK (`firebase-storage`) + `firebase/storage.rules` | Supabase Storage Free — **1 bucket private `uniflow-private`** (mở rộng pattern `202612190001_private_project_files.sql` ở `tv3-p1-supabase`) |
| Quyền truy cập | Rules trực tiếp từ Android (đang lệch check `project.deleted != true`) | **Không mở client policy trên bucket.** Mọi thao tác upload/download đi qua Edge xác thực Firebase JWT + kiểm membership/grant hiện tại trên Firestore |
| Path convention | `users/{uid}/documents/{documentId}/{fileName}` | `users/{uid}/docs/{docId}/v{v}/{sha8}_{safe}`, `packs/{packId}/snapshots/{snapId}/...`, `projects/{projectId}/tasks/{taskId}/submissions/v{v}/...`, `users/{uid}/curriculum/...`, `users/{uid}/conduct/...`, `users/{uid}/career/...` |
| Upload lifecycle | Trực tiếp từ client | **2 pha không nguyên tử:** `upload-intent` (tạo version `INTENT_CREATED`, cấp Signed Upload URL TTL ngắn, lưu `uploadIntentKey`) → client PUT bytes → `finalize` (kiểm size/MIME/sha256, `VERIFYING → READY`, lưu `finalizeKey`) |
| Delete / Cleanup | Client delete | Chặn `409 REFERENCED` nếu còn tham chiếu ở Submission/Pack/Conduct/CV; tombstone `deletedAt`; **Cron `cleanup-orphans`** có lease dọn object quá TTL ở `INTENT_CREATED`/`FAILED`/`ORPHAN_CANDIDATE` |
| Cutover & Rollback | Giữ `firebase-storage` song song trong WP1–WP2 | Cắt chuyển lần lượt: `06` + Web Upload → `13` → `10` → `20` → `25`. Sau khi 0 consumer dùng `FirebaseStorage`, gỡ dependency `firebase-storage` và `storage.rules` |

### 2.2. Migration B — Firebase Functions Callables → Supabase Edge Functions & Cron

- **Điểm xuất phát thực tế:** `functions/src/project/commands.ts` (214L) + `validation.ts` đang chạy trên Emulator; và `origin/tv3-p1-supabase` đã có sẵn **`supabase/functions/project-api/`** (Deno) để tham chiếu kỹ thuật.
- **Xác thực Firebase ID Token trong Deno Edge:** Verify JWT qua Google JWKS/public certs (project `<firebase-project-id>`), kiểm `iss`, `aud`, `exp`, `sub` (UID). Dùng service account Firebase (chỉ lưu trong Supabase Secrets, tuyệt đối không đưa vào Android) để chạy Admin Firestore transactions.
- **Lưu ý tương thích Android:** Chuẩn hóa Int64/Timestamp serialization (tài liệu `TV3_SUPABASE.md` ghi nhận payload Int64 từ Android cần kiểm thử rõ khi port Callable → HTTP JSON).
- **12 nhóm Edge endpoints mục tiêu V2** (đồng bộ `UNIFLOW_ENGINEERING_V2.html#api-contracts`):
  1. `POST /v1/projects/command` (gồm `createInvite`/`respondInvite`, requirements `11`, tasks/DAG `12`, submissions/reviews `13`, meetings `14`, minutes/actions `15`)
  2. `POST /v1/files/upload-intent`, `/v1/files/finalize`, `GET /v1/files/download-url`, `DELETE /v1/files/{id}` (dùng chung `06, 10, 13, 17, 20, 25`)
  3. `POST /v1/study-packs/snapshot`, `/grant`, `/revoke` (`10`)
  4. `POST /v1/ai/document-assistant` (`08` — Gemini Free + citation verifier + cache)
  5. `POST /v1/ai/generate-quiz` (`09` — optional draft)
  6. `POST /v1/ai/analyze-assignment` (`11`)
  7. `POST /v1/ai/extract-minutes` (`15`)
  8. `POST /v1/ai/extract-curriculum` (`17` — PDF/ảnh only)
  9. `POST /v1/opportunities/ingest` / Cron `sync-opportunities` (`23` — thay `onSchedule`)
  10. `POST /v1/cron/cleanup-orphans` (dọn file lỗi/mồ côi xuyên dịch vụ)
  11. `POST /v1/notifications/dispatch` (tùy chọn khi có push/outbox)
- **Loại bỏ:** Không deploy các Firebase Functions stubs (`sepayWebhook`, `extractInformation`...). Chỉ xóa `functions/` sau khi Edge đạt parity tests.

### 2.3. Migration C — Schema v0 → `SCHEMA_V2.md`, Firestore Rules & Indexes

1. **Giữ tương thích ngược đường dẫn hiện có:** `users/{uid}/events`, `deadlines`, `documents`, `courses`, `semesters`, `courseAttempts`, `applications`, `projects/{projectId}/*`, `opportunities`. Bổ sung field mới dạng optional/nullable để bản ghi cũ không vỡ.
2. **Mở khóa & chuẩn hóa Rules V2 (`firebase/firestore.rules`):**
   - Mở `users/{uid}` profile (chỉ `owner(uid)` + allowlist schema).
   - Bổ sung `events/{eventId}/exceptions/{date}` (`01`) + hỗ trợ `MAKEUP` + overnight.
   - Nâng cấp `validDeadline()` sang field V2 (`estimatedMinutes`, `remainingMinutes`, `importance`, `status: OPEN|DONE|CANCELLED`, `sourceType`, `version`) và thêm `workItemRefs` (read-only/projection).
   - Thêm rules owner-only + schema validation cho: `studyBlocks`, `plannerSettings`, `externalSources` (cấm lưu token thô), `externalEvents`, `widgetConfigs`, `quickCaptures`, `documents/{id}/versions`, `notes`, `tutorSessions`, `quizzes`, `quizAttempts`, `flashcards`, `gpaScenarios`, `gradingPolicies`, `curricula/{id}/versions`, `degreeAudits`, `reportVersions`, `conductTerms/{id}/entries`, `matchReports`, `roadmaps/{id}/milestones`, `savedOpportunities`, `cvDrafts`, `cvCounters`, `cvOps`, `cvVersions`.
   - Thêm read rules cho `studyPacks/{packId}` / `snapshots` / `grants` (client write **`false`**, chỉ Edge ghi).
   - Đồng bộ `opportunities`: đổi kiểm `status == "APPROVED"` → `approved == true` (hoặc hỗ trợ chuyển tiếp cả hai) và thêm `opportunitySourceMappings` (server write).
   - Vá **lệch policy `member()`** (đảm bảo Edge và Firestore cùng kiểm `project.deleted != true`).
3. **Composite Indexes (`firebase/firestore.indexes.json`):** Hiện đang trống `[]`; phải tạo index thực tế cho query `deadlines (status, dueAt)`, `events (semesterId, startAt)`, `documents (courseId, status, updatedAt)`, `notes (docId, pageNumber)`, `opportunities (approved, status, currentDeadlineAt)`, `projects/*/tasks (status, assigneeUid, dueAt)`.
4. **Dọn dữ liệu mẫu v0:** `LegacyClassInterval` giữ read-only; tài khoản cũ chưa có `version` mặc định `1`.

---

## 3. Kế hoạch 7 Technical PoCs (Gate bắt buộc trước WP2–WP4)

> **Hiện trạng:** `0/7` PoC được nghiệm thu chính thức toàn repo. Ghi chú nếu `origin/tv3-p1-supabase` có prototype sớm — vẫn bắt buộc chạy lại xác minh trên môi trường sạch của nhóm.

| PoC | Mục tiêu & Phạm vi kiểm chứng | Owner | Tiêu chí PASS | Fallback nếu FAIL | Prototype sẵn? |
|---|---|---|---|---|---|
| **PoC 1** | Firebase JWT ↔ Supabase Edge ↔ private Storage (`uniflow-private`) + Web Upload tĩnh 2 tài khoản (`<account-a>`, `<account-b>`) | TV1 + TV2 | A upload/finalize/read OK; B nhận `403`; revoke chặn cấp URL mới; orphan cleanup chạy đúng | Chỉ cho upload app qua Edge proxy / giảm dung lượng file tối đa | Một phần (`tv3-p1-supabase` có `project-api` + SQL) |
| **PoC 2** | Port `projectCommand` Transaction (Firestore Admin + Idempotency + Optimistic Version + Int64 JSON) sang Deno Edge | TV3 + TV1 | 100% parity test với 58 checks cũ; 2 request cùng `requestId` chỉ ghi 1 lần; lệch `version` trả `409` | Tạm giữ local Emulator cho test trong khi sửa Deno/Admin SDK adapter | Một phần (`supabase/functions/project-api/`) |
| **PoC 3** | Gemini Developer API Free Tier qua Edge + kiểm tra trích dẫn + fallback `429`/timeout | TV2 + TV3 + TV4 | JSON schema hợp lệ; citation matcher phát hiện `EXCERPT_NOT_CONFIRMED`; khi mock `429` UI hiển thị fallback không crash | Giảm độ dài ngữ cảnh / đổi model Free Tier khác / tạm tắt AI để giữ luồng manual | Một phần (`draftNewProject.ts` + `projectGemini.ts`) |
| **PoC 4** | Moodle ICS file/subscription + Outlook MS Graph/MSAL + Android Calendar Provider | TV1 | Import ICS lặp/ngoại lệ/hủy chuẩn timezone; tombstone khi `complete == true`; không lưu OAuth token thô | Chốt MVP dùng ICS file + Android Calendar Provider, hoãn MSAL sang sau | Chưa có |
| **PoC 5** | Glance Widget (hoặc RemoteViews) + Lock-screen Wallpaper trên **máy thật** | TV1 | Render offline từ DataStore; `showDetails=false` ẩn chi tiết; không crash OEM Android 11–16 | Dùng `RemoteViews` XML + xuất ảnh wallpaper để người dùng đặt thủ công | Tham khảo `ProjectTasksWidget.kt` (`tv3-p1-supabase`) |
| **PoC 6** | Adapter RSS/API/HTML nhẹ CTSV/FIT + Supabase Cron (`syncOpportunities`) | TV5 | Parse được dữ liệu thật với `sourceKey` bất biến; đổi title/deadline không tạo bản trùng; xử lý lỗi không xóa dữ liệu cũ | Ưu tiên RSS/feed JSON chính thức + luôn duy trì nhập tay/share link | Chưa có |
| **PoC 7** | Xác nhận quy chế học vụ HCMUS (thang điểm, học cải thiện, khối tín chỉ, tương đương, rubric ĐRL) | TV4 | Văn bản quy chế tham chiếu được đính kèm; các rule chưa rõ gắn cờ `UNKNOWN_RULE` rõ ràng | Cấu hình `gradingPolicies` & `blocks` chỉnh tay linh hoạt, hiển thị cảnh báo mô phỏng | Chưa có |

---

## 4. Biểu đồ phụ thuộc & Phân rã Work Packages (WP0–WP5)

```mermaid
flowchart TD
    WP0["WP0: Git Cleanup, V2 Docs PR & Shell Reconciliation"] --> POC1["PoC 1: JWT + Supabase Edge + Private Storage"]
    WP0 --> POC2["PoC 2: Project Command Edge Transaction"]
    WP0 --> POC3["PoC 3: Gemini Free + Citation + 429 Fallback"]
    WP0 --> POC4["PoC 4: ICS / Graph / Calendar Provider"]
    WP0 --> POC5["PoC 5: Widget & Wallpaper (Real Device)"]
    WP0 --> POC6["PoC 6: CTSV/FIT Adapter + Cron"]
    WP0 --> POC7["PoC 7: HCMUS Academic Regulations"]

    POC1 --> FND["WP1: Shared Foundation V2 (HTTP Client, Edge Auth, Storage Helper, Rules V2, Contracts V2)"]
    POC2 --> FND

    FND --> WP2["WP2: Persistence Cutover (TV1 Deadline, TV2 Docs, TV3 Edge, TV4 Courses/Attempts, TV5 Firestore)"]
    POC7 --> WP3_TV4["WP3-TV4: Degree Audit MRV (18), Report A4 (19), Conduct (20)"]
    POC4 --> WP3_TV1["WP3-TV1: Time Blocking (03), Ext Calendar (04)"]
    POC5 --> WP3_TV1B["WP3-TV1: Widget/Wallpaper/Quick Capture (05)"]
    POC6 --> WP3_TV5["WP3-TV5: Opportunity Cron (23), Match/Roadmap/CV (21,22,24,25)"]

    WP2 --> WP3_TV1
    WP2 --> WP3_TV1B
    WP2 --> WP3_TV2["WP3-TV2: Viewer/Notes (07), Study Pack (10)"]
    WP2 --> WP3_TV3["WP3-TV3: Workload/DAG (12), Kanban/Review (13), Meeting (14)"]
    WP2 --> WP3_TV4
    WP2 --> WP3_TV5

    POC3 --> WP4["WP4: Controlled AI Pipelines (08, 09, 11, 15, 17) + Web Upload Hosting"]
    WP3_TV2 --> WP4
    WP3_TV3 --> WP4
    WP3_TV4 --> WP4

    WP3_TV1 --> WP5["WP5: 5 E2E Demo Scenarios, Device QA & Acceptance"]
    WP3_TV1B --> WP5
    WP3_TV5 --> WP5
    WP4 --> WP5
```

### Tóm tắt đầu ra từng Work Package

- **WP0 (Tuần 1 — Sync & Quyết định):** Mở PR tài liệu V2 đóng băng; chốt HTTP client, DI, Merge order cho PR #22/`product-readiness`/`tv3-p1-supabase`; sửa `DeadlineRuntimeTest` ANR; nâng cấp CI `android-build.yml` chạy `testDebugUnitTest` + `lintDebug`.
- **WP1 (Tuần 1–2 — PoCs & Foundation V2):** Chạy 7 PoC (song song); triển khai `EdgeApiClient` dùng chung, Firebase JWT Middleware, `uniflow-private` Storage helper + `cleanup-orphans` Cron, `firestore.rules` & `firestore.indexes.json` V2, cập nhật `SharedContracts.kt` + `SharedRepositories.kt`.
- **WP2 (Tuần 2–3 — Xóa toàn bộ MOCK trên `develop`):** Hợp nhất `02` Deadline (TV1), nối `06` Docs/Upload + Web Upload (TV2), cắt chuyển `12/13` sang Edge (TV3), nối `16` Courses/Semesters/Attempts thật (TV4 — **mở khóa producer cho TV1/TV2/TV3**), nối `24/25` base Firestore theo UID (TV5 — gỡ singleton `CareerServiceLocator`).
- **WP3 (Tuần 3–5 — Core V2 Algorithms & Cross-feature):** `01(exceptions), 03, 04, 05` (TV1); `07, 10` (TV2); `12(DAG/capacity), 13(submission/review), 14(opt-in meeting)` (TV3); `17(CSV), 18(MRV), 19(A4 PDF), 20(webp/dedup)` (TV4); `21(renorm), 22(Kahn), 23(2-tier dedup + Cron), 25(tx revision)` (TV5).
- **WP4 (Tuần 5–6 — AI Pipelines & Web Hosting):** Kích hoạt 5 pipeline AI (`08, 09, 11, 15, 17`) qua Edge + Gemini Free với cache, citation verification và fallback `429`; deploy Web Upload tĩnh lên Firebase Hosting.
- **WP5 (Tuần 6–7 — Hardening & Nghiệm thu):** Chạy đủ 5 kịch bản E2E liên thông (theo `UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md`), kiểm thử cách ly 2 tài khoản (`<account-a>`, `<account-b>`), chụp đủ screenshot trên build cuối, dọn legacy stubs an toàn.

---

## 5. Ước lượng Workload (S/M/L/XL) & Ma trận làm việc song song

| Thành viên | Track chính | Mức tải tổng | Điểm nghẽn chính | Cách chạy song song / Giảm tải |
|---|---|---|---|---|
| **TV1** (Khoa) | **Tech Lead + Foundation** (`WP0/WP1`, PoC 1/4/5) + **`01–05`** | **XL** (Rất cao vì kiêm 2 vai) | Nghẽn review PR, thiết bị OEM cho Widget/Wallpaper, MSAL OAuth | Ủy quyền PoC 1/2 cho TV2+TV3 đồng chủ trì; chốt ICS file + Calendar Provider trước, hoãn MSAL nếu trễ; **không viết thay adapter của TV2–TV5** |
| **TV2** (An) | PoC 1/3 + **`06–10`** + Web Upload Hosting | **L–XL** | Cross-service consistency (Firestore–Supabase), PDF text extraction license sạch | Có thể tái dùng `origin/feature/tv2-an-web-upload` & UI từ `tv2-an-document-viewer`/`smart-notes`; làm `06 + Web Upload + 07` song song với `PoC 3` |
| **TV3** (Nam) | PoC 2/3 + **`11–15`** (Edge Port + ACL + DAG + AI) | **XL** *(giảm xuống **L** nếu tái dùng sạch `tv3-p1-supabase`)* | Port Callable → Deno Edge, Int64 JSON, transaction version | Bắt đầu tách `tv3-p1-supabase` ngay ở WP0; TV1 chỉ review biên bảo mật |
| **TV4** (Hoàng) | PoC 7 + **`16–20`** (Producer Course/Semester + MRV + A4 PDF) | **L** | Xác nhận quy chế HCMUS, không có nguồn điểm tự động | **Ưu tiên số 1 ở WP2 là `16` (Courses/Semesters thật)** để mở khóa TV1/TV2/TV3; làm CSV offline (`17`) trước PDF/ảnh AI |
| **TV5** (Đạt) | PoC 6 + **`21–25`** (Rule-based + Cron + TX CV) | **L** | Nguồn crawl dễ đổi HTML/chặn, PR #18 cũ 69 commit | Làm `21/22/24/25` (thuần Firestore + unit tests) hoàn toàn song song trong lúc TV1–TV3 làm PoC 1/2; luôn giữ nhập tay cho `23` |

---

## 6. Chiến lược Kiểm thử & Nâng cấp CI

1. **Khắc phục blocker `DeadlineRuntimeTest` ANR:** Lấy `logcat` / `traces.txt` trên AVD API 35/36 sạch (hoặc máy thật qua USB để tránh lỗi Vulkan 1.2.190 / thiếu RAM commit trên máy dev hiện tại).
2. **Nâng cấp GitHub Actions CI:**
   - `android-build.yml`: Bổ sung `testDebugUnitTest` và `lintDebug` (hiện chỉ chạy `assembleDebug`); thống nhất JDK (CI đang dùng Temurin **25** vs local JBR **21**).
   - Thêm workflow `supabase-ci.yml`: chạy `deno test` cho Edge Functions và `node --test` cho `web-upload/tests/`.
   - Thêm job chạy Firestore Rules smoke (`demo-uniflow` Emulator) cho PR chạm `firebase/firestore.rules`.
3. **Port 14 Node.js algorithm dry-runs sang Kotlin JUnit:** Bắt buộc viết unit test Kotlin chính thức cho `02` (`risk=0`, filter `OPEN`), `12` (4 nhánh `capacityHours`), `14` (`consented && complete`), `16` (`0/0`, `alreadyAchieved`), `18` (phản chứng greedy + `HEURISTIC_FALLBACK_BOUNDED`), `21` (weight renorm, 5 trạng thái, coverage `< 0.50`), `22` (Kahn cycle), `23` (`sourceKey` bất biến), `25` (`REVISION_CONFLICT` & idempotency).
4. **Phân lớp bằng chứng rõ ràng** (không đánh tráo): (1) JVM Unit Tests · (2) HTTP Rules Smoke · (3) Supabase Edge/Deno Tests · (4) Android SDK Instrumentation · (5) UI Runtime Screenshots (Light/Dark + 2 tài khoản A/B) · (6) Live Cloud Spark/Supabase Verification.

---

## 7. Danh mục Quyết định đang chờ Tech Lead (13 Open Decisions)

| # | Quyết định cần chốt | Lựa chọn | Hạn chót | Ảnh hưởng |
|---|---|---|---|---|
| **D1** | Mô hình Auth ↔ Supabase Storage | Edge Middleware (ưu tiên) vs Third-Party Auth + RLS | Trước WP1 | PoC 1, toàn bộ file flow |
| **D2** | HTTP Client Android duy nhất | `OkHttp/Retrofit` vs `Ktor` | WP0 | Toàn bộ gọi Edge V2 |
| **D3** | Dependency Injection | Giữ manual container (theo UID) vs thêm `Hilt`/`Koin` | WP0 | Giảm boilerplate vs đổi cấu trúc lớn |
| **D4** | Hạn mức sản phẩm & Retention | MIME/size tối đa, số trang PDF/AI call, TTL Signed URL, purge cache offline khi revoke, giữ snapshot khi xóa nguồn | WP1 | `06, 08, 10, 17, 20, 25` |
| **D5** | Quy tắc Reviewer độc lập (`13`) | Bắt buộc khác `authorUid` vs cho phép ngoại lệ nhóm 1 người | Trước WP3 | State machine `13` |
| **D6** | Merge order UI/App Shell | Chọn nền từ `product-readiness` vs PR #22 vs `tv3-p1-supabase` + số phận WIP `develop-demo` | **Ngay (WP0)** | Giải phóng 6 file xung đột |
| **D7** | Số phận `origin/tv3-p1-supabase @ 92c0eb5` | Tách thành 4 PR nhỏ thay PR #22 vs làm lại từ đầu | **Ngay (WP0)** | Tiết kiệm 1–2 tuần cho TV3 |
| **D8** | Số phận PR #18 & 4 nhánh `tv2-an-*` | Salvage có chọn lọc + refactor V2 vs đóng & làm mới | WP0 | TV2 & TV5 |
| **D9** | Thống nhất JDK dev/CI | Chốt JDK 21 hay JDK 25 cho cả `android-build.yml` & local | WP0 | Độ ổn định build |
| **D10** | Quy định lưu cache offline có cấu trúc | `Room`/`SQLDelight` vs file cache + `DataStore` tối giản | WP1 | `03, 04, 05, 06, 07` |
| **D11** | Cập nhật `scripts/verify_site.py` cho V2 | Giữ kiểm v3.1 song song hay cập nhật sang 25 mã `01–25` | WP0 | Tài liệu HTML |
| **D12** | Kích hoạt `CODEOWNERS` thật | Thu thập GitHub handles chính thức 5 thành viên | WP0 | Branch protection & review |
| **D13** | Quy chuẩn học vụ HCMUS (`18`/`20`) & thời điểm gỡ legacy (`sepayWebhook`, `support/`, `firebase-storage`) | Chốt nguồn quy chế & milestone xóa stub | WP1 / WP5 | TV4, repo cleanliness |

---

## 8. Risk Register & Thứ tự triển khai khuyến nghị

| Rủi ro | Khả năng | Tác động | Giảm thiểu / Fallback |
|---|---|---|---|
| Xung đột/mất code khi gộp PR #22, `product-readiness`, `develop-demo` | Cao | Cao | So diff từng file trong 6 file trùng; tách nhánh sạch từ `origin/develop`; cấm merge mù |
| TV1 quá tải (Tech Lead + Foundation + `01–05`) | Cao | Cao | Đóng băng vai trò coordinator; TV2/TV3 đồng dẫn PoC 1/2; hoãn MSAL nếu trễ |
| Không nhất quán dữ liệu xuyên Firestore–Supabase | Trung bình | Cao | 2-phase `uploadIntentKey`/`finalizeKey`, `cleanup-orphans` Cron có lease, chặn xóa `409 REFERENCED` |
| Hết quota Gemini Free Tier / Supabase Free pause | Trung bình | Trung bình–Cao | Cache server theo hash nội dung, rate limit per-UID, fallback `429` giữ luồng manual 100% usable |
| Lỗi Emulator graphics (Vulkan 1.2) / thiếu RAM trên máy dev | Cao | Trung bình | Ưu tiên test trên điện thoại Android thật qua USB (`127.0.0.1` + `adb reverse`) hoặc AVD nhẹ API 35 |
| Chậm quy chế HCMUS / crawl bị chặn | Trung bình | Trung bình | `UNKNOWN_RULE` rõ ràng + chỉnh tay (`18`); ưu tiên RSS/nhập tay (`23`) |
| License PDF parser vi phạm GPL/AGPL | Thấp–TB | Cao | Rà license trước khi thêm thư viện trích text PDF (`08/17`); ưu tiên Apache-2.0/MIT hoặc native `PdfRenderer` |

### Thứ tự hành động khuyến nghị (Next 14 Days)

1. **Ngày 1–2:** Thực hiện **Bước A** (PR tài liệu V2 đóng băng) + chốt **D1, D2, D3, D6, D7** với 5 thành viên.
2. **Ngày 3–5:** Khởi chạy song song **PoC 1 (TV1+TV2)**, **PoC 2 (TV3)**, **PoC 3 (TV2+TV3+TV4)** (tận dụng kinh nghiệm `origin/tv3-p1-supabase`), sửa `DeadlineRuntimeTest` ANR trên máy thật/AVD ổn định và nâng cấp CI `android-build.yml`.
3. **Ngày 6–10:** Chốt Foundation V2 (HTTP client, Edge middleware, private bucket, Rules/Indexes V2) và mở khóa **WP2** — đặc biệt **TV4 `16` (Courses/Semesters thật)**, **TV1 `02` (Deadline)**, **TV3 `12/13` (Edge)**, **TV2 `06` (Docs + Web Upload)**.
4. **Ngày 11–14:** Hoàn tất cutover bỏ toàn bộ mock trên `develop`, TV5 hoàn thiện `21/22/24/25` trên Firestore thật + tách khỏi `CareerServiceLocator` singleton, chuẩn bị bước vào **WP3** (thuật toán nâng cao V2) và **WP4** (AI Pipelines).
