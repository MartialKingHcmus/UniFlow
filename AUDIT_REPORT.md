# UniFlow Developer Handbook — AUDIT REPORT

> **Báo cáo lịch sử (Baseline v3.1).** Kế hoạch hiện hành gồm 5 phân hệ, 25 nghiệp vụ (`01–25`) xem tại [UNIFLOW_PLAN_CURRENT.html](docs/UNIFLOW_PLAN_CURRENT.html) và [UNIFLOW_ENGINEERING_V2.html](docs/UNIFLOW_ENGINEERING_V2.html).

> Historical website audit. Current repository readiness and implementation state: [REPOSITORY_READINESS_REPORT.md](REPOSITORY_READINESS_REPORT.md).

## Cập nhật phân công

Theo quyết định mới của nhóm: **TV2 – Huỳnh Vĩnh An (24120162)** phụ trách AI Learning & Document Management, gồm Web Upload, file storage và các trách nhiệm dùng chung gắn với TV2; **TV3 – Nguyễn Quốc Nam (24120098)** phụ trách Project & Team Management và các trách nhiệm gắn với TV3. Giữ nguyên mã phân hệ, Feature ID, Screen ID, package, đường dẫn và hình minh họa. Markdown v3.1 và search index đã cập nhật đồng bộ. Report cũ được giữ nguyên để lưu lịch sử, không dùng làm phân công hiện hành.

## Phạm vi và nguồn

Đối chiếu 6 trang trong UniFlow.zip với Markdown v3.1 được cung cấp trước đó và proposal gốc (Group 08, TabToCode, CSC13009). Giữ thiết kế 6 trang, không thay đổi app Android hoặc backend thật. Các đề xuất mới không phải quy chế hay quyết định đã được xác nhận.

## Kết quả thay đổi

- Khôi phục thông tin nhóm, phạm vi, 4 AI pipeline, fallback, quy tắc chung, owner đề xuất, M0–M6 10 tuần và checkpoint 28/11/2026 theo baseline.
- Giữ 74 Feature ID và 25 màn hình; sửa thứ tự và đặc tả TV3 theo baseline, bổ sung Input/Output/Acceptance cho 74 tính năng và ma trận test đề xuất.
- Sửa ưu tiên kép và bộ lọc, search index gồm đủ 74 Feature ID và 25 màn hình; tổng số mục tìm kiếm 166.
- TV1: lịch lặp, thuật toán ôn tập không AI, OCR/scanner fallback, free/busy opt-in và nhắc nhở.
- TV2: Web Upload P0, PENDING/READY/FAILED/DELETING, Storage + metadata, retry/cleanup và quyền; PDF AI có giới hạn và fallback riêng.
- TV3: ma trận quyền đề xuất, membership, poll, review, Kanban và delivery; không dùng AI phân công tự động.
- TV4: công thức GPA chưa làm tròn, tách earned/GPA credits, rule theo khóa, không AI trong MVP.
- TV5: polling theo nguồn, GUID/URL, cursor sau lưu, outbox/retry, eligibility 3 trạng thái, ứng tuyển và privacy.
- Bổ sung 43 ảnh từ bộ baseline trước đó vì ZIP mới không chứa chúng; bổ sung MD và report cũ để link nội bộ mở được. Giữ ảnh hiện có, tạo thêm flow bằng HTML/CSS, không tạo mockup ảnh mới.
- Cải thiện in, code copy, lưu theme/checklist và responsive CSS.

## Kiểm tra tĩnh (đã chạy)

| Trang | Feature ID | Screens | P0 | P1 | P2 |
|---|---:|---:|---:|---:|---:|
| index.html | 0 | 0 | 0 | 0 | 0 |
| tv1-academic.html | 11 | 5 | 6 | 4 | 1 |
| tv2-learning.html | 12 | 5 | 8 | 4 | 1 |
| tv3-project.html | 18 | 5 | 8 | 11 | 1 |
| tv4-performance.html | 16 | 5 | 8 | 8 | 0 |
| tv5-career.html | 17 | 5 | 10 | 6 | 3 |

Tổng 74 ID duy nhất, 25 màn hình duy nhất; một tính năng có thể có nhiều mức ưu tiên nên số đếm P0/P1/P2 không cộng thành 74. 43 ảnh được tham chiếu và tồn tại. Không phát hiện ID HTML trùng hoặc đường dẫn nội bộ/anchor bị thiếu trong 6 trang. `node --check` cho tất cả JS: PASS. Không kiểm tra URL bên ngoài.

## Kiểm tra trình duyệt (Not verified)

Chromium/Playwright đã được gọi nhưng môi trường chặn cả localhost, file:// và URL test với ERR_BLOCKED_BY_ADMINISTRATOR. Do đó chưa xác nhận giao diện render, tương tác Search/Filter, Lightbox, copy, theme, menu mobile, print và console runtime. Không báo Passed cho các kiểm thử này. Chưa thực thi Firebase, Gemini, crawler hay Kotlin mẫu; các tiêu chí nghiệp vụ trong website là kế hoạch kiểm thử, không phải kết quả.

## Quyết định còn mở

XML/Compose, model Gemini sau PoC, Blaze/billing owner, nguồn crawler và quyền thu thập, quy chế HCMUS theo khóa, schema/rules, Tech Lead/backend owner và deadline cần nhóm xác nhận. Generator Python trong scripts/ cũ chưa được đồng bộ với HTML sửa; không chạy lại chúng để ghi đè các trang. Patch này chỉ cập nhật sản phẩm handbook và tài nguyên, không cập nhật generator.

## Ma trận truy vết Feature ID và màn hình

| Feature ID | Tên | Priority | Màn hình |
|---|---|---|---|
| F1.01 | Academic Dashboard | P0 | 1.1 |
| F1.02 | Timetable Management | P0 | 1.2 |
| F1.03 | Timetable OCR Import | P1 | 1.2 |
| F1.04 | Academic Calendar | P0 | 1.1, 1.3 |
| F1.05 | Deadline Management | P0 | 1.1, 1.4 |
| F1.06 | Announcement Scanner | P1 | 1.4 |
| F1.07 | Schedule Conflict Detection | P0 | 1.2, 1.3 |
| F1.08 | Smart Study Schedule | P1 | 1.5 |
| F1.09 | Exam Preparation Planner | P1 | 1.5 |
| F1.10 | Schedule Widget | P2 | 1.3 |
| F1.11 | Smart Reminder | P0 | 1.1, 1.3, 1.4 |
| F2.01 | My Courses | P0 | 2.1 |
| F2.02 | Document Library | P0 | 2.1, 2.2 |
| F2.03 | Cloud File Upload | P0 | 2.2 |
| F2.04 | Cross-device Web Upload | P0 | 2.2 |
| F2.05 | Document Viewer | P0 | 2.2 |
| F2.06 | AI Course Tutor | P1 | 2.3 |
| F2.07 | AI Document Summary | P1 | 2.4 |
| F2.08 | Smart Notes | P0 | 2.4 |
| F2.09 | AI Quiz Generation | P1 | 2.5 |
| F2.10 | Flashcards | P0 thủ công/P1 AI | 2.5 |
| F2.11 | Knowledge Gap Analysis | P2 | 2.5 |
| F2.12 | Learning History | P0 cơ bản | 2.5 |
| F3.01 | Project Management | P0 | 3.1 |
| F3.02 | Team Management | P0 | 3.2 |
| F3.03 | Project Invitation | P0 | 3.2 |
| F3.04 | Assignment Analyzer | P1 | 3.3 |
| F3.05 | Project Planner | P1 | 3.3 |
| F3.06 | Smart Task Allocation | P0 thủ công/P1 rule | 3.3 |
| F3.07 | Kanban Task Board | P0 | 3.4 |
| F3.08 | Task Detail Management | P0 | 3.4 |
| F3.09 | Milestone & Timeline | P0 | 3.5 |
| F3.10 | Smart Meeting Scheduler | P1 | 3.2 |
| F3.11 | Team Discussion | P1 | 3.4 |
| F3.12 | Project Resource Management | P1 | 3.4, 3.5 |
| F3.13 | Task Submission & Review | P1 | 3.4 |
| F3.14 | Team Progress Dashboard | P0 | 3.1 |
| F3.15 | Member Workload Tracking | P1 | 3.1 |
| F3.16 | Project Risk Detection | P1 | 3.1 |
| F3.17 | Project Progress Report | P1 CSV/P2 PDF | 3.1 |
| F3.18 | Final Submission Checklist | P1 | 3.5 |
| F4.01 | Curriculum Management | P0 | 4.1 |
| F4.02 | Curriculum Import | P1 | 4.1 |
| F4.03 | Academic Roadmap | P0 | 4.1 |
| F4.04 | Course Prerequisite Management | P1 | 4.1 |
| F4.05 | Course Result Management | P0 | 4.2 |
| F4.06 | Course Assessment Management | P0 | 4.2 |
| F4.07 | Syllabus Analyzer | Hoãn AI/P1 nhập tay | 4.2 |
| F4.08 | Target Course Score Calculator | P1 | 4.2 |
| F4.09 | GPA Tracking | P0 | 4.3 |
| F4.10 | Graduation Goal Simulator | P0 | 4.3 |
| F4.11 | Grade Scenario Simulation | P1 | 4.3 |
| F4.12 | Conduct Score Management | P0 | 4.4 |
| F4.13 | Activity Evidence Management | P1 | 4.4 |
| F4.14 | Semester Registration Planner | P1 | 4.5 |
| F4.15 | Graduation Progress Tracker | P0 | 4.5 |
| F4.16 | Academic Performance Report | P1 | 4.5 |
| F5.01 | Career Explorer | P0 | 5.1 |
| F5.02 | Career Goal Management | P0 | 5.1 |
| F5.03 | Personal Skill Profile | P0 | 5.1 |
| F5.04 | Job Description Analyzer | P0 thủ công/P2 AI | 5.1 |
| F5.05 | Skill Gap Analysis | P1 | 5.1 |
| F5.06 | Personalized Career Roadmap | P1 | 5.2 |
| F5.07 | Skill Progress Tracking | P1 | 5.2 |
| F5.08 | Student Opportunity Hub | P0 | 5.3 |
| F5.09 | Automated Opportunity Collection | P1 PoC | 5.3 |
| F5.10 | Opportunity Import | P0 thủ công/P2 AI | 5.3 |
| F5.11 | Opportunity Recommendation | P1 | 5.3 |
| F5.12 | Eligibility Checker | P1 | 5.4 |
| F5.13 | Application Workspace | P0 | 5.4 |
| F5.14 | Application Tracking | P0 | 5.4 |
| F5.15 | Project Portfolio | P0 | 5.5 |
| F5.16 | Certificate & Achievement Management | P0 | 5.5 |
| F5.17 | Opportunity Contribution | P2 | 5.3 |

## Danh sách màn hình

| Màn hình | Trang |
|---|---|
| Screen 1.1 Academic Dashboard | tv1-academic.html |
| Screen 1.2 Timetable & OCR Import | tv1-academic.html |
| Screen 1.3 Academic Calendar | tv1-academic.html |
| Screen 1.4 Deadline & Announcement Center | tv1-academic.html |
| Screen 1.5 Smart Study & Exam Planner | tv1-academic.html |
| Screen 2.1 My Courses | tv2-learning.html |
| Screen 2.2 Document Library & Upload | tv2-learning.html |
| Screen 2.3 AI Course Tutor | tv2-learning.html |
| Screen 2.4 AI Summary & Smart Notes | tv2-learning.html |
| Screen 2.5 Quiz, Flashcards & Learning Progress | tv2-learning.html |
| Screen 3.1 Project Workspace & Progress Dashboard | tv3-project.html |
| Screen 3.2 Team Management & Meeting Scheduler | tv3-project.html |
| Screen 3.3 Assignment Analyzer & Task Allocation | tv3-project.html |
| Screen 3.4 Kanban Board & Task Detail | tv3-project.html |
| Screen 3.5 Milestone, Timeline & Project Delivery | tv3-project.html |
| Screen 4.1 Academic Roadmap & Curriculum | tv4-performance.html |
| Screen 4.2 Course Results & Assessment | tv4-performance.html |
| Screen 4.3 GPA & Graduation Goal Simulator | tv4-performance.html |
| Screen 4.4 Conduct Score & Evidence Management | tv4-performance.html |
| Screen 4.5 Semester Planner & Graduation Progress | tv4-performance.html |
| Screen 5.1 Career Profile & Skill Gap Analysis | tv5-career.html |
| Screen 5.2 Personalized Career Roadmap | tv5-career.html |
| Screen 5.3 Student Opportunity Hub | tv5-career.html |
| Screen 5.4 Eligibility & Application Workspace | tv5-career.html |
| Screen 5.5 Portfolio & Achievements | tv5-career.html |

## File thay đổi hoặc mới

- `AUDIT_REPORT.md`
- `README_AUDIT.md`
- `UniFlow_Project_Scope_and_Development_Guide_v3.1.md`
- `assets/css/documentation.css`
- `assets/css/responsive.css`
- `assets/js/main.js`
- `assets/js/search.js`
- `assets/js/theme.js`
- `docs/reports/UniFlow_KeHoach_PhanCong_NhiemVu.html`
- `index.html`
- `members/tv1-academic.html`
- `members/tv2-learning.html`
- `members/tv3-project.html`
- `members/tv4-performance.html`
- `members/tv5-career.html`
- `static_verification.json`
- `uniflow-assets/`: 43 ảnh PNG khôi phục từ bộ baseline.
