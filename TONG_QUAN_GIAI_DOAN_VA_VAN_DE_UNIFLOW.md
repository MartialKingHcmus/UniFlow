# TỔNG QUAN GIAI ĐOẠN, HIỆN TRẠNG, LỘ TRÌNH & VẤN ĐỀ HIỆN TẠI — UNIFLOW

**Ngày đối chiếu:** 21/12/2026 (UTC+7)  
**Nhóm:** Group 08 – TabToCode · **Học phần:** CSC13009 (Mobile Application Development, ĐH Khoa học Tự nhiên – ĐHQG-HCM)  
**Mốc tham chiếu Git:** `origin/develop @ 6460d7a` · `origin/main @ 2bbe67f` · Root `D:\UniFlow` (`feature/tv1-academic @ d77bbf0`)  
**Phạm vi hiện hành:** 5 phân hệ × 5 nghiệp vụ cốt lõi = **25 nghiệp vụ (`01–25`)** trên kiến trúc **Firebase Auth + Firestore Spark + Supabase Free + Gemini Free Tier**

> **Nguyên tắc báo cáo:** Chỉ dựa trên bằng chứng Git, mã nguồn và tài liệu thực tế đã kiểm tra. Không suy đoán tiến độ chưa có bằng chứng, không coi mock/in-memory là hoàn tất, và không đánh dấu PoC chưa chạy là đã đạt.

---

## 1. Tóm tắt điều hành

UniFlow hiện đang đứng ở **giao điểm chuyển tiếp** giữa:
1. **Hoàn tất đợt P0 & Foundation ban đầu** đã tích hợp trên `origin/develop` (`6460d7a`, 17/12/2026): có app shell Compose, Auth/Session cách ly UID (A04), một phần Security Rules (A05), chuẩn hóa SDK (`minSdk 24 / targetSdk 36 / compileSdk 37`), Timetable Firestore thật (TV1), Project Emulator/Callable (TV3) và các màn P0 khung của TV2/TV4/TV5.
2. **Bắt đầu triển khai Kế hoạch 25 nghiệp vụ cốt lõi (5×5, Vòng 2)** trên hạ tầng miễn phí không nâng Firebase Blaze (Firebase Auth + Firestore Spark + Supabase Storage Free private + Supabase Edge Functions + Cron + Gemini Free Tier + Firebase Hosting tĩnh).

Nói ngắn gọn: **nền móng và tài liệu kỹ thuật đã rất dày**, nhưng **chưa sẵn sàng nghiệm thu toàn đồ án** vì còn mock/in-memory ở TV2/TV4/TV5, chưa chạy 7 PoC cloud/tích hợp, chưa chuyển TV3 callable sang Supabase Edge và còn nợ dọn dẹp Git/worktree.

---

## 2. Các giai đoạn đồ án đã trải qua (21/11/2026 → 21/12/2026)

| Giai đoạn | Thời gian | Nội dung chính & PR / Commit tiêu biểu | Kết quả đạt được |
|---|---|---|---|
| **GĐ 1 — Khởi tạo & Handbook v3.1** | `21/11 – 28/11/2026` | `PR #1` (setup repo, CI, skeleton Android/Firebase/Functions), `PR #2` & `#4` (website tài liệu 6 trang Baseline v3.1, 74 mã cũ), `PR #3` (nền TV4 performance) | Có repo, CI cơ bản, cấu trúc package 5 phân hệ và tài liệu web đầu tiên. |
| **GĐ 2 — Firebase Foundation & P0 đầu tiên** | `01/12 – 09/12/2026` | `PR #5` (TV4 GPA calculator & simulator), `PR #6` (Firebase Foundation + Emulator), `PR #7` (TV4 Conduct Score), `PR #9` (merge `develop → main @ 2bbe67f`) | Khởi động được Firebase Emulator local, có những màn/use case đầu tiên của TV4. |
| **GĐ 3 — Governance & Shared Foundation v1.0** | `10/12 – 14/12/2026` | `PR #10` (shared governance), `PR #11` (TV2 My Courses), `PR #14` (Shared Foundation v1.0, quy định PR UI evidence) | Chốt ownership, Git workflow, DoR/DoD, yêu cầu bằng chứng ảnh/test trong PR. |
| **GĐ 4 — Tăng tốc tích hợp P0, A04/A05 & chuẩn hóa SDK** | `15/12 – 17/12/2026` | `PR #17` (Firebase Storage SDK), `PR #12` (TV4 Roadmap/Results/Progress), `PR #8` (TV5 Career P0), `PR #19` (TV1 Timetable & Conflict + instrumentation/8 ảnh), `PR #15` (TV2 Document Library), `PR #16` (TV3 Project + Callable Functions), `PR #21` (chuẩn hóa `targetSdk 36`), `PR #20` (A04 `SessionCoordinator` cách ly UID + A05 Rules CLASS/Deadline + fix API 36 inset) | Chốt mốc tích hợp `origin/develop @ 6460d7a`. App chạy được Auth, đổi tài khoản A→B, Timetable Firestore và Project Emulator. |
| **GĐ 5 — Product Readiness cục bộ, làm mới UI & Nộp tiến độ** | `18/12/2026` | 7 commit local trên nhánh `feat/product-readiness-ui-crud` (`148b52a`: Deadline Firestore, agenda cá nhân, unified theme); WIP làm mới UI Study Journal trong `build/develop-demo`; đóng gói bản nộp Moodle `D:\Submission\24120056-24120098-24120162-24120194-24120284.zip` | Có thêm Deadline Firestore & agenda cá nhân ở local (chưa PR/merge), có bản nộp tiến độ cho giảng viên. |
| **GĐ 6 — Tái chốt Scope 5×5 (25 nghiệp vụ), Hạ tầng Free & Tài liệu V2** | `21/12/2026` | Chốt `docs/UNIFLOW_SCOPE.md` (25 nghiệp vụ `01–25`, AI chỉ TV2 `08–09`, TV3 `11`/`15`, TV4 `17` PDF/ảnh; không nâng Blaze, dùng Supabase Free); tạo `UNIFLOW_ENGINEERING_V2.html`; sửa lỗi UTF-8 mojibake toàn bộ file `.md`; tái cấu trúc 6 trang HTML chính theo bố cục **V2-First** | Toàn bộ tài liệu kế hoạch đồng bộ 100%, mỗi nghiệp vụ có đặc tả đủ 15 mục, API/thư viện/pseudocode rõ ràng (đang là thay đổi chưa commit ở `D:\UniFlow`). |

---

## 3. Đã làm được gì? (Phân tách 4 lớp tiến độ)

> Không quy đổi % hoàn thành tùy ý. Mỗi hạng mục ghi đúng trạng thái bằng chứng thực tế.

| Mảng / Thành viên | Đã merge `origin/develop (6460d7a)` | Loại dữ liệu thực tế | Còn ở local / chưa merge | PR đang mở (cần rà lại) |
|---|---|---|---|---|
| **Hạ tầng chung (A01–A06)** | Firebase Auth/Firestore/Functions/Storage SDK, `SessionCoordinator` cách ly UID (A04), Rules CLASS/Deadline (A05 một phần), `targetSdk 36` (`PR #21`), Governance v1.0 | Emulator thật cho Auth/Firestore/Callable; **chưa nghiệm thu Cloud / Supabase Edge** | 7 commit UI/theme chung ở `feat/product-readiness-ui-crud`; WIP Study Journal ở `build/develop-demo`; tài liệu V2 ở `D:\UniFlow` | — |
| **TV1 — Võ Minh Khoa** (`01–05`, *Không AI*) | Timetable Firestore CRUD + Conflict Detection (`PR #19`) có unit test, instrumentation & 8 ảnh evidence | **Dữ liệu thật Firestore** (Timetable) | Deadline Firestore + agenda cá nhân đã commit trên `feat/product-readiness-ui-crud` (chưa merge `develop`); chưa có `03` Time blocking, `04` Lịch ngoài, `05` Widget/Wallpaper/Ghi nhanh | — |
| **TV2 — Huỳnh Vĩnh An** (`06–10`, *AI ở `08, 09`*) | `MyCoursesScreen`, `DocumentLibraryScreen`, upload validation, progress/retry, tìm kiếm tiếng Việt (`PR #11`, `#15`) | **Mock (`Fake*Repository` + `MockDataBanner`)**; nhánh FIREBASE còn `NotImplementedError` | Chưa có Web Upload tĩnh hoàn chỉnh, PDF Reader/Notes (`07`), AI Tutor (`08`), Quiz/Gap (`09`), Study Pack Share/Revoke (`10`) | — |
| **TV3 — Nguyễn Quốc Nam** (`11–15`, *AI ở `11, 15`*) | `ProjectScreen`, mời thành viên, role/command qua `projectCommand` / `createInvite` / `respondInvite` (`PR #16`) | **Firebase Emulator + Callable Functions thật** (cần chuyển sang Supabase Edge để bỏ Blaze) | Chưa có AI phân tích đề (`11`), Workload/DAG Kahn (`12`), Submission version/Reviewer (`13`), Meeting free/busy (`14`), Biên bản/Quyết định (`15`) | `PR #22` (UI/appearance mở rộng, thiếu runtime evidence & review) |
| **TV4 — Trương Lê Vũ Hoàng** (`16–20`, *AI chỉ PDF/ảnh ở `17`*) | Các màn & use case `CalculateGpaUseCase`, `CalculateProgressUseCase`, `SimulateGraduationUseCase`, `ConductScoreScreen`, `CourseResultsScreen`, `GraduationProgressScreen` (`PR #5, #7, #12`) | **Mock (`FakePerformanceRepository`)** | Chưa có Firestore persistence thật, phân biệt `null != 0.0`, nhập CTĐT CSV/AI (`17`), Degree Audit nhóm tín chỉ (`18`), Report Builder A4 (`19`), CameraX nén ảnh minh chứng (`20`) | — |
| **TV5 — Trần Tiến Đạt** (`21–25`, *Không AI*) | Các màn khung Opportunity Hub, Import dialog, Application Workspace, Portfolio, Career Profile, Roadmap P1 (`PR #8`) | **In-Memory (`InMemoryCareerDataSource`)** | Chưa có Firestore persistence, rule-based CV–JD alias matching (`21`), template roadmap + sync TV1 (`22`), Cron nguồn trường/khoa + eligibility 3 trạng thái (`23`), PDF CV & xác nhận đóng góp TV3 (`25`) | `PR #18` (P1 chờ review) |

---

## 4. Sẽ làm gì tiếp theo? (Lộ trình theo thứ tự ưu tiên)

### Bước 0 — Dọn dẹp & đồng bộ Git / Workspace *(ưu tiên ngay)*
1. Tạo nhánh docs từ `origin/develop`, đưa toàn bộ tài liệu V2 hiện có ở `D:\UniFlow` (20+ file `.md`, `UNIFLOW_ENGINEERING_V2.html`, `UNIFLOW_PLAN_CURRENT.html`, 6 trang HTML V2-First, `search.js`) vào PR riêng và merge vào `develop` (tránh trộn với nhánh cũ `feature/tv1-academic @ d77bbf0`).
2. Quyết định rõ cách xử lý:
   - 7 commit trên `feat/product-readiness-ui-crud` (`148b52a` — đặc biệt phần Deadline Firestore & agenda cá nhân của TV1).
   - WIP giao diện Study Journal trong `build/develop-demo`.
   - 2 PR đang mở (`#18`, `#22`) — review/merge hoặc đóng nếu không còn phù hợp scope 25 nghiệp vụ.
3. Lập kế hoạch dọn dẹp 14 worktree đang phân tán (chỉ gỡ sau khi đã xác nhận không mất commit/WIP).
4. Đồng bộ lại `develop` → `main` khi chốt mốc ổn định.

### Bước 1 — Chạy 7 PoC rủi ro cao *(tất cả hiện `CHƯA CHẠY`)*
| PoC | Phụ trách đề xuất | Mục tiêu kiểm chứng |
|---|---|---|
| Firebase JWT → Supabase Edge → private Storage & Web Upload | TV1 + TV2 | Tài khoản `A` upload web/đọc Android; `B` đọc khi có grant; outsider `403`; revoke chặn URL mới; dọn orphan |
| Project Command (`11–15`) Callable → Edge transaction | TV3 + TV1 | Role matrix, `409 STALE_VERSION`, idempotency ledger, DAG cycle `422` tương đương bộ test Emulator |
| Gemini Free Tier qua Edge | TV2 + TV3 + TV4 | Secret server, giới hạn trang/ký tự, citation verify (`08`), fallback khi `429`/`503` |
| Moodle ICS / Outlook Graph (MSAL) / Calendar Provider | TV1 | Test 1 nguồn trường thật được phép, chống trùng, đổi giờ/hủy, consent |
| Glance Widget & Lock-screen Wallpaper máy thật | TV1 | Safe zone đồng hồ, privacy mode, hành vi mở khóa & fallback lưu ảnh trên OEM thật |
| Adapter nguồn trường/khoa (`CTSV`/`FIT HCMUS`) + Cron | TV5 | Parse nhẹ được phép, `lastCheckedAt`, dedup, hết hạn, backoff lỗi |
| Quy chế học vụ HCMUS | TV4 | Xác nhận thang điểm, chính sách học lại, khối kiến thức & rubric rèn luyện chính thức |

### Bước 2 — Chốt quyết định kiến trúc & khóa Contract A06
- Chốt **Phương án A (Edge Middleware verify JWT)** hay Phương án B (Supabase Third-Party Auth + RLS) sau PoC 1.
- Chốt **1 HTTP stack duy nhất** cho Android gọi Edge (`OkHttp/Retrofit` hoặc `Ktor` + `kotlinx.serialization`).
- Chốt hạn mức sản phẩm nội bộ: dung lượng/MIME tối đa, số trang PDF mỗi lượt gửi AI, TTL signed URL (đề xuất 5–15 phút), chính sách xóa cache offline khi revoke, và quy tắc reviewer độc lập cho `13`.
- Khóa schema/path/ID dùng chung giữa Producer–Consumer (`Course/Semester`, `FileRepository`, `Availability`, `AcademicSummary`, `ProjectSummary`, `LinkedEvent`, `acceptedSubmission`).

### Bước 3 — Thay mock bằng persistence thật & hoàn thiện 25 nghiệp vụ
- **TV1:** Đưa Deadline Firestore vào `develop`, triển khai `03` Time Blocking, `04` Lịch ngoài, `05` Widget/Wallpaper/Ghi nhanh.
- **TV2:** Nối Supabase Edge + Storage private cho `06` + Web Upload tĩnh Firebase Hosting, triển khai `07–10`.
- **TV3:** Port `commands.ts`/`validation.ts` sang Supabase Edge, triển khai `11–15` (chú ý `15` thay `F3.16`, giữ cảnh báo trễ/bị chặn ở `12`/`13`).
- **TV4:** Bỏ `FakePerformanceRepository`, lưu Firestore thật, sửa `null != 0.0` + cấu hình học lại (`16`), triển khai `17–20`.
- **TV5:** Bỏ `InMemoryCareerDataSource`, lưu Firestore thật, triển khai rule-based matching (`21`), roadmap sync TV1 (`22`), Cron + eligibility 3 trạng thái (`23`), application version pinning (`24`), CV/portfolio từ TV3 (`25`).

### Bước 4 — Nghiệm thu tích hợp & Demo bảo vệ độc lập
- Chạy luồng liên thông end-to-end 2 tài khoản trên **cloud thật** (APK không phụ thuộc PC nhóm bật).
- Hoàn tất checklist trước demo (đánh thức dự án Supabase Free nếu bị pause, kiểm tra quota Gemini, chuẩn bị fixture fallback thủ công).
- Thu thập bằng chứng kiểm thử gắn rõ commit SHA, thiết bị/API Android, môi trường và kết quả thực tế.

---

## 5. Các vấn đề hiện tại & hướng xử lý

### 5.1. Vấn đề Git & quản lý workspace *(nghiêm trọng — nên xử lý đầu tiên)*
- **14 Git worktree cùng tồn tại** trong `D:\UniFlow\build\...`, dễ sửa nhầm nhánh hoặc nhầm bản demo.
- **Thư mục gốc `D:\UniFlow` đang đứng ở nhánh cũ `feature/tv1-academic @ d77bbf0`** (phân kỳ: 7 commit riêng HEAD, 112 commit riêng `origin/develop`), đồng thời đang chứa toàn bộ thay đổi tài liệu V2 **chưa commit**.
- **`origin/main` tụt 100 commit sau `origin/develop`**.
- **7 commit trên `feat/product-readiness-ui-crud` chưa mở PR**; **`build/develop-demo` có WIP UI Study Journal chưa commit**.
- **PR `#18` (TV5 P1) và PR `#22` (TV3 UI)** vẫn mở chưa được chốt.
- *Đề xuất:* Chốt PR tài liệu V2 từ một nhánh sạch tạo từ `origin/develop`, review/tách phần Deadline Firestore & UI cần giữ, rồi dọn các worktree đã merge/hết dùng.

### 5.2. Vấn đề dữ liệu giả (mock / in-memory)
- **TV2, TV4, TV5** trên `origin/develop` vẫn dùng dữ liệu giả/bộ nhớ tạm (`Fake*Repository`, `MockDataBanner`, `FakePerformanceRepository`, `InMemoryCareerDataSource`).
- **TV1** chưa đưa phần Deadline Firestore từ local vào `develop`; các nghiệp vụ mới của 5 thành viên (`03–05`, `07–10`, `11–15` mở rộng, `17–20`, `21–25`) vẫn chưa có code.
- *Đề xuất:* Ưu tiên hoàn thiện adapter dữ liệu thật cho luồng cốt lõi trước khi làm thêm hiệu ứng UI.

### 5.3. Vấn đề chuyển dịch kiến trúc Cloud (Spark + Supabase Free)
- **Chưa có Supabase project / Edge Functions / Cron live** nào được kiểm chứng; toàn bộ **7 PoC đều ở trạng thái `CHƯA CHẠY`**.
- **TV3 hiện đang gắn với Firebase Callable Functions (Emulator)** — nếu không chuyển sang Supabase Edge thì khi triển khai cloud sẽ vướng yêu cầu Firebase Blaze.
- **Rủi ro gói miễn phí:** Supabase Free có thể tự *pause* do không hoạt động; Gemini Free Tier có giới hạn RPM/RPD và điều khoản dữ liệu cần kiểm tra trước khi gửi nội dung nhạy cảm (bảng điểm/CV thật).
- *Đề xuất:* Làm PoC 1 (Auth JWT → Supabase private Storage) và PoC 2 (Project Command → Edge) trước tiên; luôn giữ nhánh fallback nhập tay/offline cho demo.

### 5.4. Vấn đề môi trường kiểm thử & công cụ kiểm tra cũ
- Máy phát triển local từng bị giới hạn RAM/Vulkan khi khởi động Android Emulator.
- [verify_site.py](file:///D:/UniFlow/scripts/verify_site.py) vẫn hardcode kiểm tra `74` mã `F` và `25` màn hình của Baseline v3.1 cũ, chưa kiểm tra được chất lượng `uf-01..uf-25`, 15 mục đặc tả hay mojibake.
- Chưa có kiểm thử trên thiết bị thật cho Widget/Wallpaper (`05`), Calendar Provider/Moodle/Outlook (`04`) và kiểm thử cloud end-to-end không cần PC nhóm.
- *Đề xuất:* Tách một task riêng cập nhật/viết thêm script kiểm tra tài liệu V2; mượn tối thiểu 1–2 điện thoại Android thật để kiểm thử sớm `04`/`05`/`20`.

### 5.5. Vấn đề governance & quy chế học vụ
- `CODEOWNERS` hiện vẫn ở dạng comment-only; một số GitHub handle thành viên còn `pending`.
- Quy chế tính GPA/học lại/điểm rèn luyện/xếp hạng tốt nghiệp HCMUS theo đúng khóa tuyển sinh cần được TV4 xác nhận chính thức (tránh hardcode sai quy chế).
- *Đề xuất:* Trưởng nhóm chốt 4 quyết định kỹ thuật tại [UNIFLOW_ENGINEERING_V2.html#open-decisions](file:///D:/UniFlow/docs/UNIFLOW_ENGINEERING_V2.html#open-decisions) và phân công lịch hoàn thành 7 PoC.

---

## 6. Liên kết tham chiếu nhanh
- [Handbook Tổng quan (V2-First)](file:///D:/UniFlow/index.html)
- [Scope đã chốt (25 nghiệp vụ)](file:///D:/UniFlow/docs/UNIFLOW_SCOPE.md)
- [Kế hoạch hiện hành, PoC & Ánh xạ 74 mã v3.1](file:///D:/UniFlow/docs/UNIFLOW_PLAN_CURRENT.html)
- [Kiến trúc Kỹ thuật V2 (JWT, Storage, API Edge, Thư viện & Thuật toán)](file:///D:/UniFlow/docs/UNIFLOW_ENGINEERING_V2.html)
- [Báo cáo tiến độ chi tiết 21/12/2026](file:///D:/UniFlow/BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md)
- Trang 5 thành viên: [TV1](file:///D:/UniFlow/members/tv1-academic.html) · [TV2](file:///D:/UniFlow/members/tv2-learning.html) · [TV3](file:///D:/UniFlow/members/tv3-project.html) · [TV4](file:///D:/UniFlow/members/tv4-performance.html) · [TV5](file:///D:/UniFlow/members/tv5-career.html)
