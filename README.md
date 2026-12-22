# UniFlow — Group 08 TabToCode

CSC13009 Mobile Application Development · Năm học 2026 · Trường ĐH Khoa học Tự nhiên, ĐHQG-HCM.

UniFlow là ứng dụng Android native (Kotlin / Jetpack Compose) dành cho sinh viên. Kế hoạch hiện hành gồm **5 phân hệ, 25 nghiệp vụ cốt lõi (`01–25`)** (`Business Scope: LOCKED`, `Implementation Specification: READY`, `Technical PoC: PENDING`, `Product Acceptance: NOT READY`).

## Tài liệu chính (V2 Frozen)

- [Tổng quan & phân công (Handbook)](index.html)
- [Scope đã chốt (25 nghiệp vụ)](docs/UNIFLOW_SCOPE.md)
- [Kế hoạch hiện hành, roadmap, PoC & ánh xạ 74 mã cũ](docs/UNIFLOW_PLAN_CURRENT.html)
- [Kiến trúc kỹ thuật, API, thư viện & thuật toán V2](docs/UNIFLOW_ENGINEERING_V2.html)
- [Schema V2 thống nhất (chuẩn dữ liệu hiện hành)](docs/schema/SCHEMA_V2.md)
- [Báo cáo kiểm toán cuối 21/12/2026](docs/reports/UNIFLOW_FINAL_AUDIT_REPORT_2026-12-21.md)
- [Implementation Context AS-IS → V2](docs/reports/implementation-context/UNIFLOW_IMPLEMENTATION_CONTEXT.md) · [Gap Matrix 25 nghiệp vụ](docs/reports/implementation-context/UNIFLOW_V2_FEATURE_GAP_MATRIX.md) · [Transition Roadmap](docs/reports/implementation-context/UNIFLOW_V2_TRANSITION_ROADMAP.md) · [Evidence Index](docs/reports/implementation-context/UNIFLOW_CONTEXT_EVIDENCE_INDEX.md)
- [Hướng dẫn bắt đầu cho thành viên](docs/development/START_HERE.md) · [Ownership Matrix](docs/development/TEAM_OWNERSHIP.md) · [Documentation Index](docs/README.md) · [Contributing](CONTRIBUTING.md)

Trang thành viên: [TV1 — Kế hoạch (`01–05`)](members/tv1-academic.html) · [TV2 — Học tập (`06–10`)](members/tv2-learning.html) · [TV3 — Đồ án (`11–15`)](members/tv3-project.html) · [TV4 — Học vụ (`16–20`)](members/tv4-performance.html) · [TV5 — Phát triển (`21–25`)](members/tv5-career.html).

Võ Minh Khoa (TV1) là **Tech Lead** và owner Shared Foundation / Firebase Foundation.

## Xem website tài liệu cục bộ

```powershell
git clone https://github.com/MartialKingHcmus/UniFlow.git
cd UniFlow
python -m http.server 8000
```

Mở `http://localhost:8000` (hoặc mở trực tiếp `index.html`). Các generator Python cũ thuộc baseline v3.1 đã được lưu trữ, không dùng để ghi đè website hiện hành. Chạy `python scripts/verify_site.py` để kiểm tra tham chiếu tĩnh (lưu ý script vẫn kiểm theo bộ 74 mã cũ v3.1).

## Hiện trạng mã nguồn & Android / Firebase local

- **Baseline tích hợp (`origin/develop`, commit `6460d7a`):** 1 Android app module gồm 5 feature package (Kotlin, Compose/Material 3, MVVM), `minSdk = 24`, `targetSdk = 36`, `compileSdk = 37`, `SessionCoordinator`, Firebase Auth/Firestore/Functions/Storage SDK, Timetable Firestore + Conflict Detection (TV1), `MyCourses`/`DocumentLibrary` mock (TV2), `ProjectScreen` + callable Functions (TV3), GPA/Progress/Conduct mock (TV4), Career in-memory (TV5). Xem [Consistency Audit](docs/reports/REPOSITORY_CONSISTENCY_AUDIT.md) và [Android ADR](docs/architecture/ADR-001-android-ui.md).
- **Kế hoạch cloud mục tiêu V2 (không nâng Blaze):** Firebase Authentication + Cloud Firestore **Spark** + **Supabase Storage Free (private)** + **Supabase Edge Functions & Cron** + **Gemini Developer API Free Tier** (chỉ tại `08, 09, 11, 15, 17`) + Firebase Hosting tĩnh cho Web Upload. Tất cả 7 PoC kỹ thuật hiện ở trạng thái `PENDING`.
- **Chạy local hiện hành:** Xem [Firebase foundation guide](docs/development/FIREBASE_FOUNDATION.md), [TV3 MVP guide](docs/development/TV3_MVP.md), [UI settings](docs/development/UI_SETTINGS.md), [Cloud testing](docs/development/CLOUD_TESTING.md). Tạo debug fixture bằng `node firebase/tests/write-demo-google-services.mjs` từ thư mục gốc; build/test Android từ `android/` bằng `.\gradlew.bat assembleDebug testDebugUnitTest`. Functions dùng Node 22 (`npm ci`, `npm run build`, `npm test` trong `functions/`).

## Quy trình làm việc & đóng góp

Tạo branch công việc từ `develop` và gửi PR về `develop` theo [Git workflow](docs/development/GIT_WORKFLOW.md) và [shared evidence report](docs/reports/pr-evidence/index.html).

## Tài liệu lịch sử

[Baseline v3.1](UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [báo cáo readiness](REPOSITORY_READINESS_REPORT.md) và [báo cáo tiến độ 21/12/2026](BAO_CAO_TIEN_DO_UNIFLOW_2026-12-21.md) được giữ lại để truy vết lịch sử. Không coi mock, prototype chưa merge hay PoC chưa chạy là hoàn tất.
