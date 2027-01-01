# BÁO CÁO KIỂM TOÁN CUỐI & ĐỒNG BỘ TÀI LIỆU KỸ THUẬT — UNIFLOW

**Ngày lập:** 21/12/2026 (UTC+7)  
**Nhóm:** Group 08 – TabToCode · **Học phần:** CSC13009 (ĐH Khoa học Tự nhiên – ĐHQG-HCM)  
**Phạm vi khóa:** 5 thành viên × 5 nghiệp vụ cốt lõi = **25 nghiệp vụ (`01–25`)**  
**Hạ tầng mục tiêu:** Firebase Auth + Firestore **Spark** + Supabase Storage Free (**private**) + Supabase Edge Functions & Cron + Gemini Developer API Free Tier + Firebase Hosting tĩnh + Android cache theo UID  
**Mốc mã nguồn tham chiếu:** `HEAD d77bbf0` (`feature/tv1-academic`) · `origin/develop 6460d7a`

> **Nguyên tắc trung thực:** Báo cáo không tự đặt điểm số, phân tách rõ **đặc tả thiết kế đã đạt** vs **mục chờ PoC** vs **mục CHƯA XÁC MINH thực tế trên cloud/thiết bị**. Không sửa mã nguồn sản phẩm, Rules, Functions, Gradle hoặc script kiểm tra.

---

## 1. Danh mục toàn bộ tài liệu đã đọc & kiểm toán

| Nhóm                         | Tài liệu đã đọc                                                                                                                                                                                                                                                                                             | Quy mô / Ghi chú                                                                                                                                                                                |
| ---------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Nguồn phạm vi gốc            | `docs/UNIFLOW_SCOPE.md`, `docs/UNIFLOW_SCOPE.html`, `docs/CODEX_PROMPT.md`, `KE_HOACH_UNIFLOW_25_TINH_NANG.html`                                                                                                                                                                                            | Nguồn khóa 25 nghiệp vụ, không sửa                                                                                                                                                              |
| 6 trang Handbook chính       | `index.html`, `members/tv1-academic.html` .. `members/tv5-career.html`                                                                                                                                                                                                                                      | Bố cục V2-First, giữ nguyên ảnh & section v3.1 hiển thị trực tiếp                                                                                                                               |
| Kiến trúc & Kế hoạch V2      | `docs/UNIFLOW_PLAN_CURRENT.html`, `docs/UNIFLOW_ENGINEERING_V2.html`                                                                                                                                                                                                                                        | Đã đồng bộ thuật toán, API, 11 luồng contract & 74 mã cũ                                                                                                                                        |
| Toàn bộ Schema (9 cũ + 1 V2) | `docs/schema/README.md`, `academic-events.md`, `academic-performance.md`, `career-and-opportunities.md`, `conventions.md`, `courses-and-semesters.md`, `documents.md`, `notifications.md`, `projects-and-tasks.md`, `timetable-class-events.md`, **`SCHEMA_V2.md`**                                         | Tạo mới `SCHEMA_V2.md` làm chuẩn hiện hành duy nhất                                                                                                                                             |
| API / Governance / Handoff   | `README.md`, `docs/api/README.md`, `docs/architecture/ADR-001-android-ui.md`, `DECISIONS.md`, `docs/development/CONTRACT_MATRIX.md`, `START_HERE.md`, `TEAM_OWNERSHIP.md`, `DEFINITION_OF_READY.md`, `DEFINITION_OF_DONE.md`, `EMULATOR.md`, `FEATURE_TEMPLATE.md`, `FIREBASE_FOUNDATION.md`, `tv1..tv5.md` | Sửa sạch UTF-8 mojibake & đồng bộ liên kết `SCHEMA_V2.md`                                                                                                                                       |
| **2 tài liệu lịch sử dài**   | **`UniFlow_Project_Scope_and_Development_Guide_v3.1.md`** (1.187 dòng, 74 mã `F`) · **`docs/reports/UniFlow_KeHoach_PhanCong_NhiemVu.html`** (3.269 dòng)                                                                                                                                                   | **Mức độ đọc thực tế:** chỉ quét cấu trúc đề mục, đếm 74 mã `F` và kiểm từ khóa tính năng đã bỏ (Google Drive/Presence/SOS/SePay/Blaze) — **không tuyên bố đọc nguyên văn từng đoạn mô tả dài** |
| Báo cáo khác                 | `AUDIT_REPORT.md`, `README_AUDIT.md`, `REPOSITORY_READINESS_REPORT.md`, `BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md`, `TONG_QUAN_GIAI_DOAN_VA_VAN_DE_UNIFLOW.md`                                                                                                                                                 | Đã gắn nhãn lịch sử rõ ràng                                                                                                                                                                     |
| Đối chiếu mã nguồn (chỉ đọc) | `android/gradle/libs.versions.toml`, `android/app/build.gradle.kts` (cả `HEAD` và `origin/develop`), danh sách file `android/app/src/main/java/`, `functions/src/`                                                                                                                                          | Xác minh dependencies & đường dẫn tái sử dụng thật                                                                                                                                              |

---

## 2. Kết quả kiểm toán 25/25 nghiệp vụ

| ID   | TV  | Nghiệp vụ                                                             | Phạm vi AI                                           | Thay đổi / Kết luận kiểm toán                                                                                                                |
| ---- | --- | --------------------------------------------------------------------- | ---------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| `01` | TV1 | Quản lý thời khóa biểu và xử lý xung đột lịch                         | Không AI · Nâng cấp F1.02/F1.07                      | Vá ca học qua nửa đêm (`endTime <= startTime`) & validation `zoneId`                                                                         |
| `02` | TV1 | Quản lý deadline, mức ưu tiên và khối lượng công việc                 | Không AI · Nâng cấp F1.05                            | Vá `risk=0` khi `rem=0 & free=0`, lọc `cumulativeShortfall` chỉ tính `OPEN`                                                                  |
| `03` | TV1 | Lập kế hoạch học và tự động phân bổ thời gian (Time blocking)         | Không AI · Gộp F1.08/F1.09                           | **Bảo toàn hiệu chỉnh trước đó** + đồng bộ `SCHEMA_V2.md` & API/Contract                                                                     |
| `04` | TV1 | Kết nối và đồng bộ lịch, deadline từ nguồn bên ngoài                  | Không AI · Thay F1.06                                | **Bảo toàn hiệu chỉnh trước đó** + đồng bộ `SCHEMA_V2.md` & API/Contract                                                                     |
| `05` | TV1 | Cá nhân hóa lịch ngoài ứng dụng và ghi nhận nhanh                     | Không AI · Nâng cấp F1.10/F1.11                      | Thêm transaction idempotent kiểm `status == DRAFT` khi convert quick capture                                                                 |
| `06` | TV2 | Không gian tài liệu học phần, đồng bộ app và web                      | Không AI · Gộp F2.01–F2.05                           | Tách `uploadIntentKey` / `finalizeKey`, nêu rõ không atomic xuyên Firestore–Supabase                                                         |
| `07` | TV2 | Ghi chú kiến thức liên kết tài liệu gốc                               | Không AI · Nâng cấp F2.08                            | Thêm guard null-safe khi ghi chú độc lập không gắn PDF                                                                                       |
| `08` | TV2 | Trợ lý tài liệu AI và ôn tập bằng tự giải thích                       | CÓ AI (Edge + Gemini Free)                           | **Bảo toàn hiệu chỉnh trước đó** + đồng bộ `SCHEMA_V2.md` & API/Contract                                                                     |
| `09` | TV2 | Kiểm tra kiến thức và phân tích phần còn yếu                          | CÓ AI (tùy chọn nháp câu hỏi)                        | Thêm guard `halfLifeDays > 0`, `minSamples >= 1`, `wSum > 0`                                                                                 |
| `10` | TV2 | Biên soạn, chia sẻ và tải gói ôn tập                                  | Không AI · Gói học liệu mới                          | **Bảo toàn hiệu chỉnh trước đó** + đồng bộ `SCHEMA_V2.md` & API/Contract                                                                     |
| `11` | TV3 | Phân tích đề bài và xây dựng kế hoạch đồ án                           | CÓ AI (Edge + Gemini Free)                           | Thêm `idempotencyKey` khi promote yêu cầu thành task                                                                                         |
| `12` | TV3 | Phân công và cân đối khối lượng công việc                             | Không AI · Nâng cấp F3.06/F3.15 + giữ cảnh báo F3.16 | **Bảo toàn hiệu chỉnh trước đó** + đồng bộ `SCHEMA_V2.md` & API/Contract                                                                     |
| `13` | TV3 | Thực hiện, nộp sản phẩm và nghiệm thu task (Kanban)                   | Không AI · Gộp F3.07/F3.08/F3.12–F3.14/F3.18         | Sửa trạng thái giả `REOPENED_BY_LEADER` → chuyển hợp lệ về `IN_PROGRESS`/`CHANGES_REQUESTED`                                                 |
| `14` | TV3 | Tìm lịch họp và xác nhận tham gia                                     | Không AI · Nâng cấp F3.10                            | Bắt buộc `consented && complete` mới xét rảnh/bận (nếu thiếu → `UNKNOWN`)                                                                    |
| `15` | TV3 | Biên bản họp và theo dõi quyết định, đầu việc                         | CÓ AI (Edge + Gemini Free) · Thay vị trí F3.16       | **Bảo toàn hiệu chỉnh trước đó** + đồng bộ `SCHEMA_V2.md` & API/Contract                                                                     |
| `16` | TV4 | Phân tích kết quả học tập, mục tiêu điểm và mô phỏng GPA              | Không AI · Gộp F4.05/F4.06/F4.08–F4.11               | Vá chia 0 tại `maxPossibleGpa` & thêm cờ `alreadyAchieved` khi `neededAvg <= 0`                                                              |
| `17` | TV4 | Nhập và chuẩn hóa chương trình đào tạo từ tài liệu                    | CÓ AI (chỉ PDF/ảnh qua Edge)                         | Thêm kiểm tra chu trình tiên quyết (Kahn) trong `validateCurriculumDraft`                                                                    |
| `18` | TV4 | Đối chiếu tiến độ chương trình và điều kiện tốt nghiệp (Degree Audit) | Không AI · Nâng cấp F4.03/F4.04/F4.15                | **Nâng cấp lớn:** thay greedy bằng MRV constrained backtracking, thêm `equivalences[]`, phản chứng greedy                                    |
| `19` | TV4 | Biên soạn báo cáo học tập và tiến độ tốt nghiệp                       | Không AI · Nâng cấp F4.16 (thay vị trí F4.14)        | Thêm guard tách/scale khối đơn cao hơn 1 trang A4 tránh lặp vô hạn                                                                           |
| `20` | TV4 | Tự đánh giá rèn luyện và quản lý minh chứng hoạt động                 | Không AI · Nâng cấp F4.12/F4.13                      | Chặn điểm âm / NaN trước khi cộng trần rubric                                                                                                |
| `21` | TV5 | Đối chiếu CV với JD và phân tích khoảng cách kỹ năng                  | Không AI · Rule-based · Gộp F5.03–F5.05              | **Nâng cấp lớn:** 5 trạng thái, tái chuẩn hóa trọng số (bỏ `avgOr0`), `coverageRatio`, `missingRequiredCount`                                |
| `22` | TV5 | Lập lộ trình phát triển kỹ năng theo mục tiêu                         | Không AI · Nâng cấp F5.01/F5.02/F5.06/F5.07          | **Bổ sung:** Kahn cycle check cho `dependsOnMilestoneIds[]`, validation effort/stage, đủ vòng đời sync TV1                                   |
| `23` | TV5 | Tổng hợp cơ hội và đối chiếu điều kiện cá nhân                        | Không AI · Rule-based · Gộp F5.08–F5.12              | **Nâng cấp lớn:** dedup 2 tầng (`opportunitySourceMappings` → `canonicalOpportunityId`), bỏ title/deadline khỏi khóa, thêm `UNVERIFIED_RULE` |
| `24` | TV5 | Quản lý quá trình ứng tuyển và chuẩn bị hồ sơ                         | Không AI · Gộp F5.13/F5.14                           | **Nâng cấp lớn:** `internalCalendarSyncConsent = false` mặc định, tách biệt OS `READ_CALENDAR`, đủ vòng đời tạo/sửa/hủy/xóa/tắt              |
| `25` | TV5 | Xây dựng CV và portfolio từ minh chứng thực tế                        | Không AI · Nâng cấp F5.15/F5.16                      | **Nâng cấp lớn:** transaction `draftRevision` + `cvCounters` + `cvOps[requestId]`, khôi phục bất biến                                        |

---

## 3. Ma trận 250/250 tiêu chí (25 nghiệp vụ × 10 tiêu chí)

Thống kê trung thực trên 250 ô: **221 `ĐẠT`** _(đạt mức **tài liệu thiết kế** — chỉ riêng TV1 `01` và một phần TV3 `12/13` có bằng chứng chạy Emulator local trên `origin/develop @ 6460d7a`)_ · **19 `ĐẠT-ĐK`** (phụ thuộc PoC hạ tầng/thư viện) · **10 `CHƯA XÁC MINH`** (chờ chạy thực tế cloud/AI/thiết bị). _(Không tự quy đổi sang % hoàn thành code sản phẩm.)_ Tổng: **250/250**.

| Nghiệp vụ    | C1. Mục tiêu/Actor | C2. Luồng/Ngoại lệ | C3. UI/5 States | C4. Rules/State | C5. Thuật toán/Biên | C6. Schema V2  | C7. API/SDK       | C8. Thư viện/Reuse | C9. Contract chéo | C10. Test/Demo                      |
| ------------ | ------------------ | ------------------ | --------------- | --------------- | ------------------- | -------------- | ----------------- | ------------------ | ----------------- | ----------------------------------- |
| **01** (TV1) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Emulator local)                |
| **02** (TV1) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **03** (TV1) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **04** (TV1) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT               | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | CHƯA XÁC MINH (Thiết bị/Nguồn thật) |
| **05** (TV1) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT               | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | CHƯA XÁC MINH (Thiết bị/Nguồn thật) |
| **06** (TV2) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | CHƯA XÁC MINH (Cloud/AI PoC)        |
| **07** (TV2) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT                                 |
| **08** (TV2) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | CHƯA XÁC MINH (Cloud/AI PoC)        |
| **09** (TV2) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | ĐẠT                                 |
| **10** (TV2) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | CHƯA XÁC MINH (Cloud/AI PoC)        |
| **11** (TV3) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | CHƯA XÁC MINH (Cloud/AI PoC)        |
| **12** (TV3) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **13** (TV3) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | CHƯA XÁC MINH (Cloud/AI PoC)        |
| **14** (TV3) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **15** (TV3) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT                | ĐẠT               | CHƯA XÁC MINH (Cloud/AI PoC)        |
| **16** (TV4) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **17** (TV4) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | ĐẠT                                 |
| **18** (TV4) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **19** (TV4) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT                                 |
| **20** (TV4) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | CHƯA XÁC MINH (Thiết bị/Nguồn thật) |
| **21** (TV5) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **22** (TV5) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **23** (TV5) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT (Draft V2) | ĐẠT-ĐK (PoC Edge) | ĐẠT-ĐK (PoC Lib)   | ĐẠT               | CHƯA XÁC MINH (Thiết bị/Nguồn thật) |
| **24** (TV5) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |
| **25** (TV5) | ĐẠT                | ĐẠT                | ĐẠT             | ĐẠT             | ĐẠT                 | ĐẠT            | ĐẠT               | ĐẠT                | ĐẠT               | ĐẠT (Thiết kế/Logic)                |

---

## 4. Các lỗi đã phát hiện & 5. Các lỗi đã sửa

1. **`#uf-18` Degree Audit dùng greedy sai:** Gặp phản chứng `A:{M1,M2}, B:{M1}` bị thiếu 4TC giả → **đã thay bằng MRV constrained backtracking** + bảng `equivalences[]` + ví dụ phản chứng.
2. **`#uf-21` CV–JD Matching dùng `avgOr0` phạt oan nhóm rỗng:** JD không có Preferred bị tụt tối đa 70/100 → **đã đổi sang tái chuẩn hóa trọng số**, 5 trạng thái kỹ năng, `coverageRatio`, `missingRequiredCount`, trả `null` khi thiếu bao phủ.
3. **`#uf-22` Roadmap thiếu kiểm tra chu trình phụ thuộc:** → **đã thêm Kahn cycle check**, validation effort/stage và khóa sync vòng đời TV1.
4. **`#uf-23` Opportunity dedup chứa `title` & `deadlineDate`:** Dễ sinh bản trùng khi bài đổi tiêu đề/gia hạn → **đã đổi sang dedup 2 tầng** `opportunitySourceMappings/{sourceKey} → canonicalOpportunityId`, lưu `sourceLinks[]`, `deadlineHistory[]`, phân biệt `INSUFFICIENT_DATA` vs `UNVERIFIED_RULE`.
5. **`#uf-24` Application sync lịch tự động thiếu consent rõ ràng:** → **đã đặt mặc định `internalCalendarSyncConsent = false`**, tách khỏi Android `READ_CALENDAR`, đủ vòng đời tạo/sửa/hủy/xóa/tắt công tắc.
6. **`#uf-25` CV/Portfolio race condition khi tạo version đồng thời:** → **đã bổ sung Firestore transaction** kiểm `draftRevision` (`409 REVISION_CONFLICT`), tăng `cvCounters`, ledger `cvOps[requestId]` và non-destructive restore.
7. **Các lỗi biên nhỏ ở 13 nghiệp vụ khác:** vá `#uf-01` (overnight/timezone), `#uf-02` (`risk=0` & filter `OPEN`), `#uf-05` (idempotent convert), `#uf-06` (tách 2 khóa & không atomic cross-service), `#uf-07` (null-safe standalone note), `#uf-09` (guard `halfLifeDays`/`wSum`), `#uf-11` (idempotent promote), `#uf-13` (xóa trạng thái giả `REOPENED_BY_LEADER`), `#uf-14` (check `complete`), `#uf-16` (div0 & `alreadyAchieved`), `#uf-17` (Kahn prereq cycle), `#uf-19` (khối vượt trang A4), `#uf-20` (chặn điểm âm/NaN).
8. **Lỗi tài liệu & UI trước đó:** đã sửa sạch UTF-8 mojibake toàn bộ file `.md`, sửa lỗi Flexbox `<p class="callout">` vỡ chữ cột dọc, gỡ `<details class="v31-archive">` để hiển thị trực tiếp toàn bộ 43 ảnh & section gốc dưới bố cục V2-First.

---

## 6. Các file & section đã thay đổi

- **Mới:** `docs/schema/SCHEMA_V2.md`, `docs/reports/UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md`
- **Cập nhật đặc tả nghiệp vụ:** `members/tv1-academic.html`, `tv2-learning.html`, `tv3-project.html`, `tv4-performance.html`, `tv5-career.html`
- **Đồng bộ kiến trúc/API/contract/schema:** `docs/UNIFLOW_ENGINEERING_V2.html`, `docs/UNIFLOW_PLAN_CURRENT.html`, `docs/schema/README.md` + 9 file schema v0, `docs/api/README.md`, `docs/development/CONTRACT_MATRIX.md`, `docs/architecture/DECISIONS.md`, `docs/development/DEFINITION_OF_READY.md`, `DEFINITION_OF_DONE.md`, `START_HERE.md`, `tv1..tv5.md`, `README.md`, `index.html`.

---

## 7. Tóm tắt Schema V2 hiện hành

Xem chi tiết đầy đủ tại [SCHEMA_V2.md](../schema/SCHEMA_V2.md), bao gồm đủ 17 thành phần bắt buộc và cả 11 đồng bộ trọng tâm: `studyBlocks`/`planVersion` (`03`), `externalEvents` tombstone (`04`), `excerptCheckStatus`/`claimSupportStatus` (`08`), `reserveStableSnapshotId` (`10`), `capacityHours: number|null` (`12`), `stableActionId` (`15`), `degreeAudits`/`equivalences` (`18`), `coverageRatio` (`21`), `opportunitySourceMappings` (`23`), `internalCalendarSyncConsent` (`24`), `cvDrafts/cvCounters/cvOps/cvVersions` (`25`).

## 8. API & Contract đã đồng bộ

- 12 nhóm endpoint Edge đề xuất trong [UNIFLOW_ENGINEERING_V2.html#api-contracts](../UNIFLOW_ENGINEERING_V2.html#api-contracts) đã đồng bộ `reserveStableSnapshotId`, `stableActionId`, `excerptCheckStatus`, `opportunitySourceMappings`, `409 REVISION_CONFLICT`.
- 11 luồng liên phân hệ trong [UNIFLOW_PLAN_CURRENT.html#contracts](../UNIFLOW_PLAN_CURRENT.html#contracts) ghi đủ 12 yếu tố (Producer, Consumer, Source of Truth, ID, Ownership, Consent, Quyền, C/U/D, Revoke, Dedup, Lỗi, Nghiệm thu).
- Giữ đúng nguyên tắc: không tạo API thừa nếu Firestore SDK + Rules xử lý được; không giả định transaction nguyên tử xuyên Firestore–Supabase.

---

## 9. Kết quả kiểm tra thuật toán (Node.js dry-run — phân biệt rõ mức kiểm chứng)

> **Lưu ý trung thực:** Các kiểm thử bên dưới chạy bằng **Node.js dry-run**, KHÔNG phải Kotlin unit test trong dự án Android.
>
> - **Nhóm A — Khớp trực tiếp logic pseudocode hiện hành:** `02, 12, 14, 16, 18 (OPTIMAL + HEURISTIC_FALLBACK_BOUNDED), 21, 22`.
> - **Nhóm B — Mô phỏng rút gọn (chưa chạy trên Firestore/Edge thật):** `23` (chỉ kiểm tính bất biến `sourceKey`), `25` (mô phỏng optimistic lock trong bộ nhớ).
> - **Nhóm C — Chỉ kiểm tra bằng đọc tĩnh (chưa có test chạy):** `01, 03, 04, 05, 06, 07, 08, 09, 10, 11, 13, 15, 17, 19, 20, 24`.

| STT | Test case                                                                                     | Nhóm | Kết quả  |
| --- | --------------------------------------------------------------------------------------------- | ---- | -------- |
| 1   | `02`: `remaining=0 & free=0` → `risk=0`                                                       | A    | **PASS** |
| 2   | `02`: `cumulativeShortfall` bỏ qua `DONE/CANCELLED`                                           | A    | **PASS** |
| 3   | `12`: `capacityHours` đủ 4 nhánh (`null`, `<0`, `0`, `>0`)                                    | A    | **PASS** |
| 4   | `14`: `consented=true & complete=false` → `UNKNOWN`                                           | A    | **PASS** |
| 5   | `16`: `maxPossibleGpa` guard `0/0`, `neededAvg <= 0`                                          | A    | **PASS** |
| 6   | `18`: **Phản chứng greedy** (`A:{M1,M2}, B:{M1}` → `OPTIMAL`, 2/2 khối, 8/8TC)                | A    | **PASS** |
| 7   | `18`: **Chạm trần `maxExpandedStates`** → trả nghiệm hợp lệ kèm `HEURISTIC_FALLBACK_BOUNDED`  | A    | **PASS** |
| 8   | `21`: Không có Preferred → tái chuẩn hóa Required = `100/100`                                 | A    | **PASS** |
| 9   | `21`: Chuẩn `Required(1.0, 0.6) + Preferred(0.0)` → `56/100`                                  | A    | **PASS** |
| 10  | `21`: Bao phủ 0.25 < 0.50 → `INSUFFICIENT_DATA`, `score=null`                                 | A    | **PASS** |
| 11  | `21`: Thiếu Required dù khớp Preferred → `missingRequired=1`                                  | A    | **PASS** |
| 12  | `22`: Kahn phát hiện chu trình `A↔B` vs hợp lệ `A→B`                                          | A    | **PASS** |
| 13  | `23`: `sourceKey` bất biến khi đổi URL UTM / title / deadline                                 | B    | **PASS** |
| 14  | `25`: `draftRevision` chặn ghi đè (`REVISION_CONFLICT`), retry cùng `requestId` trả đúng `v2` | B    | **PASS** |

**Tổng: `14/14 PASS` (Node.js dry-run).**

---

## 10. Kết quả đối chiếu 74/74 mã cũ v3.1 (đã kiểm tra ngữ nghĩa)

Đã đối chiếu chéo tự động giữa `docs/UNIFLOW_PLAN_CURRENT.html#legacy-map` và `#scope-legacy-map` trên cả 5 trang `members/tv1..tv5.html`: **74/74 mã cũ**, **0 sai lệch href/đích**. Đủ 4 mã loại bỏ (`F3.11`, `F3.17`, `F4.07`, `F5.17`) và 3 mã thay thế (`F1.06 → 04`, `F3.16 → 15` kèm giữ cảnh báo phụ trợ tại `12`, `F4.14 → 19`).

### Đính chính hình ảnh & bố cục HTML (Freeze check)

- **3 ảnh không tham chiếu trong `verify_site.py` (`43/46`):** `uniflow-assets/tải xuống.svg` (3.001 B), `tải xuống (1).svg` (4.736 B), `tải xuống (2).svg` (2.990 B) là file SVG tải thử sót lại từ đợt tạo sơ đồ cũ; không trang HTML nào dùng tới, **không phải ảnh hỏng hay thiếu**. Giữ nguyên theo giới hạn phạm vi; có thể dọn trong chore PR riêng.
- **Lý do bỏ `details.v31-archive`:** Theo yêu cầu trực tiếp của người dùng/Tech Lead ngày 21/12/2026 để **giữ hiển thị trực tiếp toàn bộ 43 ảnh/mockup và section cũ** bên dưới thanh phân tách `.v31-divider`, không ẩn/đóng. Bố cục **V2-First** vẫn được giữ nguyên (nội dung 25 nghiệp vụ nằm ngay đầu trang).

---

## 11. Đánh giá workload 5 thành viên

| TV              | Mức tải kỹ thuật                                                                     | Rủi ro chính                                            | Đề xuất hỗ trợ                                                      |
| --------------- | ------------------------------------------------------------------------------------ | ------------------------------------------------------- | ------------------------------------------------------------------- |
| **TV1** (Khoa)  | **Cao** (cả Foundation, 01–05, Widget/Wallpaper, ICS/MSAL)                           | Phụ thuộc OEM thiết bị thật & OAuth tenant Graph        | Chốt ICS file/Calendar Provider trước, MSAL làm sau PoC             |
| **TV2** (An)    | **Cao** (Supabase Storage private, Web Upload tĩnh, AI 08–09, Pack revoke 10)        | Cross-service consistency & PDF text extraction license | PoC 1 cùng TV1 trước; ưu tiên chọn parser không GPL/AGPL            |
| **TV3** (Nam)   | **Rất cao** (Port Callable → Edge, ACL nhóm, DAG, Kanban versioning, AI 11/15)       | Chuyển transport từ Firebase Callable sang Deno/Edge    | Tái sử dụng trực tiếp `validation.ts`, TV1 hỗ trợ PoC transaction   |
| **TV4** (Hoàng) | **Trung bình–Cao** (MRV Degree Audit, Report Builder A4, CameraX, AI 17)             | Quy chế học vụ HCMUS chưa xác minh đầy đủ               | Tách rõ `UNKNOWN_RULE`, làm nhánh CSV offline trước PDF/ảnh AI      |
| **TV5** (Đạt)   | **Trung bình–Cao** (Cron nguồn, dedup 2 tầng, rule-based matching, transactional CV) | Nguồn crawl thay đổi HTML hoặc bị chặn                  | Ưu tiên 2 nguồn trường nhẹ (CTSV/FIT) + luôn có nhập tay/share link |

---

## 12. 5 kịch bản Demo end-to-end liên thông

1. **Lập kế hoạch & lịch ngoài (TV4→TV1):** Đổi tên môn học (TV4) → TV1 giữ nguyên ID, thêm cuộc họp trùng lớp (`01`) → hủy 1 buổi riêng → tạo deadline 6h vs 3h rảnh (`02`) → Time Blocking preview (`03`) → ghi nhanh & wallpaper privacy mode (`05`).
2. **Học tập & chia sẻ an toàn 2 tài khoản (TV2→TV1):** Tài khoản A upload PDF từ web tĩnh Firebase Hosting → đọc & gắn ghi chú trang nguồn trên Android (`06–07`) → hỏi AI Tutor xem `EXCERPT_FOUND` (`08`, kèm demo fallback `429`) → làm quiz tạo gap `WEAK` vs `INSUFFICIENT_DATA` đẩy lịch ôn sang TV1 (`09`) → share Study Pack cho B → revoke B → B nhận `403` (`10`).
3. **Đồ án nhóm chuẩn nghiệm thu (TV1→TV3→TV5):** Dán đề bài gợi ý yêu cầu có duyệt (`11`) → check workload `null/0/>0` & chặn chu trình DAG (`12`) → nộp bài v1 bị yêu cầu sửa, nộp v2 duyệt `DONE` (`13`) → tìm lịch họp free/busy opt-in có thành viên `UNKNOWN` (`14`) → biên bản tạo task idempotent với `stableActionId` (`15`) → đẩy minh chứng sang TV5.
4. **Học vụ trung thực (TV4):** Nhập điểm `null` vs `0.0`, thử mục tiêu bất khả thi (`16`) → import CSV có lỗi trùng mã/chu trình tiên quyết rồi sửa (`17`) → Degree Audit giải phản chứng greedy đạt 8/8TC (`18`) → Report Builder xuất A4 lặp header có nhãn `[MÔ PHỎNG]` & disclaimer (`19`) → minh chứng rèn luyện chống cộng trùng (`20`).
5. **Nghề nghiệp không AI (TV4+TV3→TV5→TV1):** Đối chiếu CV–JD không có nhóm Preferred đạt 100/100 & thiếu Required được cảnh báo (`21`) → tạo roadmap có kiểm tra chu trình Kahn (`22`) → cơ hội gia hạn giữ 1 ID, tắt consent TV4 trả `INSUFFICIENT_DATA` (`23`) → đặt phỏng vấn khi consent lịch = `false` (TV1 không nhận), bật consent & đổi giờ 1 lần (`24`) → 2 thiết bị cùng lưu CV nhận `409 REVISION_CONFLICT` (`25`).

---

## 13. Các PoC chưa chạy & 14. Quyết định cần Trưởng nhóm xác nhận

**7 PoC CHƯA CHẠY:** (1) Firebase JWT ↔ Supabase Edge ↔ private Storage + Web Upload 2 tài khoản (TV1+TV2); (2) Project Command Callable → Edge transaction (TV3+TV1); (3) Gemini Free Tier qua Edge + citation + fallback `429` (TV2+TV3+TV4); (4) Moodle ICS / Outlook Graph / Calendar Provider (TV1); (5) Glance Widget & Lock-screen Wallpaper trên máy thật (TV1); (6) Adapter RSS/API/HTML nhẹ CTSV/FIT + Cron (TV5); (7) Xác nhận quy chế học vụ HCMUS chính thức (TV4).

**Quyết định chờ Trưởng nhóm:** (1) Chọn Edge Middleware (ưu tiên) hay Third-Party Auth + RLS sau PoC 1; (2) Chọn 1 HTTP stack duy nhất (`OkHttp/Retrofit` hoặc `Ktor`); (3) Chốt hạn mức sản phẩm (MIME/size, số trang PDF/AI call, TTL signed URL, purge cache offline khi revoke, giữ snapshot khi xóa nguồn); (4) Quy tắc reviewer độc lập bắt buộc cho `13` hay có ngoại lệ nhóm 1 người.

## 15. Các vấn đề còn tồn tại

- Toàn bộ 7 PoC cloud/thiết bị vẫn `CHƯA CHẠY`.
- `D:\UniFlow` vẫn đang đứng ở nhánh cũ `feature/tv1-academic @ d77bbf0` với nhiều file docs chưa commit; còn 14 worktree phân tán.
- Mã nguồn trên `origin/develop` vẫn còn mock/in-memory tại TV2, TV4, TV5; TV3 còn phụ thuộc Firebase Callable Emulator.
- `scripts/verify_site.py` vẫn kiểm tra theo 74 mã cũ v3.1 (chưa cập nhật — nằm ngoài phạm vi nhiệm vụ chỉ sửa tài liệu).

## 16. Chứng cứ Git diff

- **0 thay đổi** ở mã nguồn sản phẩm và cấu hình: `android/`, `functions/`, `backend/`, `firebase/`, `web-upload/`, `scripts/`, `assets/css/` (không tính 2 file log JVM crash untracked `android/hs_err_pid20232.log`, `android/replay_pid20232.log` có sẵn từ trước).
- **Lưu ý minh bạch về `assets/js/search.js`:** file chỉ mục tìm kiếm tĩnh của website tài liệu (đã bổ sung từ đợt Vòng 2 để hỗ trợ tìm `01–25`), không phải code ứng dụng sản phẩm.
- **Đính chính cuối (Final Freeze):** đã sửa 5 link fragment không tồn tại tới `SCHEMA_V2.md` (`#tv4-18`, `#tv5-21`, `#tv5-23`, `#tv5-24`, `#tv5-25`) và đồng bộ `allocationStatus` / `maxExpandedStates` / `maxTimeMs` ở mục 9 và 15 của `#uf-18` trong `members/tv4-performance.html`.

## 17. Kết luận Final Documentation Freeze

- **Phạm vi nghiệp vụ:** **`LOCKED`** (5 thành viên, 5 phân hệ, 25 nghiệp vụ `01–25`, AI chỉ tại `08, 09, 11, 15, 17`).
- **Đặc tả triển khai:** **`READY`** (đủ 15 mục/nghiệp vụ, `SCHEMA_V2.md` đồng đều cả 25/25 mục, API Edge, 11 luồng contract đủ 12 yếu tố, giới hạn & fallback cho MRV backtracking `18`).
- **PoC kỹ thuật (7/7):** **`PENDING`** (tất cả đều `CHƯA CHẠY`).
- **Nghiệm thu sản phẩm:** **`NOT READY`** (còn mock/in-memory ở TV2/TV4/TV5, callable TV3 chưa chuyển Edge, chưa kiểm thử cloud/thiết bị thật).
- **Chính sách khóa:** Không mở thêm vòng audit mới nếu chưa phát hiện lỗi thiết kế nghiêm trọng; chuyển thẳng sang dọn Git/worktree và chạy 7 PoC thực tế.
