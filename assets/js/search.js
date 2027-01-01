const UNIFLOW_SEARCH_INDEX = [
  {
    "title": "Kế hoạch hiện hành UniFlow (25 nghiệp vụ & Legacy Map)",
    "category": "V2 Plan",
    "url": "docs/UNIFLOW_PLAN_CURRENT.html",
    "desc": "Roadmap, PoC còn mở, hợp đồng liên phân hệ và bảng ánh xạ 74 mã v3.1 (F3.16: thay thế ở 15, giữ cảnh báo ở 12/13)."
  },
  {
    "title": "Kiến trúc Kỹ thuật V2 (Auth JWT, Storage, API Edge, Thư viện & Thuật toán)",
    "category": "V2 Eng",
    "url": "docs/UNIFLOW_ENGINEERING_V2.html",
    "desc": "Xác thực Firebase ID Token tại Supabase Edge, bucket private, signed URL TTL, 12 nhóm API, lộ trình chuyển Callable sang Edge, ma trận thư viện Gradle thực tế và pseudocode."
  },
  { "title": "01 · Thời khóa biểu và xung đột lịch", "category": "TV1 Core", "url": "members/tv1-academic.html#uf-01", "desc": "Lịch lặp theo tuần có hiệu lực, ngoại lệ từng buổi, học bù/nghỉ/đổi phòng, overlap nửa mở, OCR có review. Không AI." },
  { "title": "02 · Deadline, ưu tiên và khối lượng công việc", "category": "TV1 Core", "url": "members/tv1-academic.html#uf-02", "desc": "Tổng hợp deadline, giờ còn lại, so sánh giờ rảnh trước hạn, cảnh báo thiếu thời gian (shortfall), ưu tiên giải thích được. Không AI." },
  { "title": "03 · Lập kế hoạch học và Time blocking", "category": "TV1 Core", "url": "members/tv1-academic.html#uf-03", "desc": "Tìm slot rảnh, chia phiên nhỏ, heuristic EDF+Priority, khóa/di chuyển/từ chối phiên, preview diff và báo việc chưa xếp được." },
  { "title": "04 · Kết nối và đồng bộ lịch ngoài", "category": "TV1 Core", "url": "members/tv1-academic.html#uf-04", "desc": "Android Calendar Provider, Moodle ICS import/subscription, Outlook Graph/MSAL (PoC), chống trùng, xử lý đổi/hủy một chiều." },
  { "title": "05 · Lịch ngoài ứng dụng và ghi nhanh", "category": "TV1 Core", "url": "members/tv1-academic.html#uf-05", "desc": "Tùy chỉnh nội dung/nền/privacy mode, wallpaper màn khóa tĩnh, Glance widget và Quick Capture xác nhận thành event/deadline." },
  { "title": "06 · Workspace tài liệu học phần (App & Web)", "category": "TV2 Core", "url": "members/tv2-learning.html#uf-06", "desc": "Upload đồng bộ Android & web tĩnh Firebase Hosting, Supabase private Storage, SHA-256 chống trùng, version, offline cache phân vùng UID." },
  { "title": "07 · Ghi chú kiến thức liên kết tài liệu gốc", "category": "TV2 Core", "url": "members/tv2-learning.html#uf-07", "desc": "Ghi chú neo docId/version/page, trạng thái chưa hiểu/cần xem lại/đã rõ, jump-to-source và hàng đợi làm rõ." },
  { "title": "08 · Trợ lý tài liệu AI và tự giải thích", "category": "TV2 Core", "url": "members/tv2-learning.html#uf-08", "desc": "AI Tutor giới hạn theo khoảng trang chọn, kiểm chứng trích dẫn đối chiếu text gốc, self-explanation sửa lại lưu lịch sử. Có AI." },
  { "title": "09 · Kiểm tra kiến thức và Knowledge Gap", "category": "TV2 Core", "url": "members/tv2-learning.html#uf-09", "desc": "Quiz thủ công hoặc nháp AI có duyệt, phân tích yếu vs thiếu dữ liệu (INSUFFICIENT_DATA), recency decay, gửi lịch ôn TV1. Flashcard phụ trợ." },
  { "title": "10 · Biên soạn, chia sẻ và tải gói ôn tập", "category": "TV2 Core", "url": "members/tv2-learning.html#uf-10", "desc": "Study Pack snapshot bất biến, chia sẻ người/nhóm không lộ lịch sử làm bài, tải offline và thu hồi quyền truy cập tương lai." },
  { "title": "11 · Phân tích đề bài và kế hoạch đồ án", "category": "TV3 Core", "url": "members/tv3-project.html#uf-11", "desc": "AI gợi ý yêu cầu & tiêu chí nghiệm thu, bắt buộc duyệt, chuyển Milestone/Task/Deliverable kèm traceability matrix. Có AI." },
  { "title": "12 · Phân công và cân đối khối lượng công việc", "category": "TV3 Core", "url": "members/tv3-project.html#uf-12", "desc": "Capacity cùng kỳ, cảnh báo quá tải & trễ/bị chặn (phụ trợ F3.16), kiểm tra chu trình DAG Kahn và preview đổi người/hạn." },
  { "title": "13 · Kanban, nộp sản phẩm và nghiệm thu task", "category": "TV3 Core", "url": "members/tv3-project.html#uf-13", "desc": "State machine theo quyền, nộp file/link có phiên bản, reviewer checklist, chỉ Done sau duyệt và phát minh chứng sang TV5." },
  { "title": "14 · Tìm lịch họp và xác nhận tham gia", "category": "TV3 Core", "url": "members/tv3-project.html#uf-14", "desc": "Chia sẻ free/busy opt-in ẩn danh, xếp hạng khung giờ phân biệt UNKNOWN, bình chọn, đồng bộ TV1 và link họp tay." },
  { "title": "15 · Biên bản họp, quyết định và đầu việc", "category": "TV3 Core", "url": "members/tv3-project.html#uf-15", "desc": "AI gợi ý quyết định & action items, review, chuyển task idempotent chống trùng, theo dõi superseded. Thay vị trí F3.16." },
  { "title": "16 · Phân tích điểm, mục tiêu và mô phỏng GPA", "category": "TV4 Core", "url": "members/tv4-performance.html#uf-16", "desc": "Trọng số, phân biệt null != 0.0, điểm cần đạt & khả thi, nhiều kịch bản tách điểm thật, chính sách học lại cấu hình được." },
  { "title": "17 · Nhập và chuẩn hóa chương trình đào tạo", "category": "TV4 Core", "url": "members/tv4-performance.html#uf-17", "desc": "CSV offline theo schema, PDF/ảnh có AI qua Edge, validation trùng/thiếu, draft review và version ngành/khóa. Có AI." },
  { "title": "18 · Degree Audit và điều kiện tốt nghiệp", "category": "TV4 Core", "url": "members/tv4-performance.html#uf-18", "desc": "Phân bổ tín chỉ bắt buộc/tự chọn chống tính trùng, 3 trạng thái đạt/chưa đạt/chưa rõ và checklist còn thiếu." },
  { "title": "19 · Biên soạn báo cáo học tập (Report Builder)", "category": "TV4 Core", "url": "members/tv4-performance.html#uf-19", "desc": "Quy trình 5 bước chọn mục, rà thiếu dữ liệu, nhãn mô phỏng, phân trang A4 lặp header, lưu phiên bản & xuất/in PDF." },
  { "title": "20 · Tự đánh giá rèn luyện và minh chứng", "category": "TV4 Core", "url": "members/tv4-performance.html#uf-20", "desc": "Rubric cắt trần đa cấp, CameraX/SAF nén ảnh upload Edge, chống cộng trùng và tách tự đánh giá với điểm chính thức." },
  { "title": "21 · Đối chiếu CV–JD và khoảng cách kỹ năng", "category": "TV5 Core", "url": "members/tv5-career.html#uf-21", "desc": "Rule-based alias taxonomy không AI, review trích xuất, 4 trạng thái minh chứng và giải thích điểm phù hợp." },
  { "title": "22 · Lộ trình phát triển kỹ năng theo mục tiêu", "category": "TV5 Core", "url": "members/tv5-career.html#uf-22", "desc": "Roadmap template chỉnh sửa được, đồng bộ task sang TV1, tick xong chưa minh chứng không tự nâng thành thạo." },
  { "title": "23 · Tổng hợp cơ hội và eligibility 3 trạng thái", "category": "TV5 Core", "url": "members/tv5-career.html#uf-23", "desc": "Adapter RSS/API/HTML nhẹ (CTSV/FIT HCMUS) + Cron dedup/hết hạn + nhập tay/share link + đạt/chưa đạt/thiếu thông tin." },
  { "title": "24 · Quản lý quá trình ứng tuyển", "category": "TV5 Core", "url": "members/tv5-career.html#uf-24", "desc": "Application state machine, checklist thiếu, ghim phiên bản CV/chứng chỉ, timeline và đồng bộ phỏng vấn TV1." },
  { "title": "25 · Xây dựng CV và portfolio từ minh chứng", "category": "TV5 Core", "url": "members/tv5-career.html#uf-25", "desc": "Chọn sản phẩm DONE từ TV3 kèm xác nhận đóng góp cá nhân, mặc định private, versioning theo vị trí và xuất PDF." },
  {
    "title": "UniFlow Developer Handbook",
    "category": "General",
    "url": "index.html#project-info",
    "desc": "Đồ án Phát triển Ứng dụng Di động · Nhóm 08 UniFlow Developer Handbook Hệ sinh thái hỗ trợ học tập toàn diện cho sinh viên đại học — From University to Career . Tài liệu đặc tả kiế"
  },
  {
    "title": "2. Tổng quan sản phẩm Baseline v3.1",
    "category": "General",
    "url": "index.html#product-overview",
    "desc": "2. Tổng quan sản phẩm Baseline v3.1 UniFlow được xây dựng nhằm giải quyết triệt để 5 bài toán rời rạc mà sinh viên đại học (đặc biệt khối ngành STEM / Công nghệ Thông tin) thường x"
  },
  {
    "title": "3. Phân công trách nhiệm 5 thành viên Group Workspace",
    "category": "General",
    "url": "index.html#team-overview",
    "desc": "3. Phân công trách nhiệm 5 thành viên Group Workspace Mỗi thành viên làm chủ độc lập một package tính năng (feature package) và chịu trách nhiệm thiết kế 5 màn hình Android chính, "
  },
  {
    "title": "4. Phạm vi & Mức độ ưu tiên theo Baseline v3.1 Scope Rules",
    "category": "General",
    "url": "index.html#project-scope",
    "desc": "4. Phạm vi & Mức độ ưu tiên theo Baseline v3.1 Scope Rules 5 phân hệ, mỗi thành viên sở hữu 5 màn hình nghiệp vụ chính: tổng cộng 25 màn hình. Một màn hình chính có thể có tab, dia"
  },
  {
    "title": "5. Kiến trúc hệ thống chung Firebase BaaS",
    "category": "General",
    "url": "index.html#shared-architecture",
    "desc": "5. Kiến trúc hệ thống chung Firebase BaaS Tầng Công nghệ / quyết định Android Kotlin, Coroutines, Flow/StateFlow, MVVM + Repository UI Proposal ghi XML; HTML v2.1 ghi Compose. Tech"
  },
  {
    "title": "6. Chiến lược sử dụng AI & Phương án Fallback Strict AI Guardrails",
    "category": "General",
    "url": "index.html#shared-ai",
    "desc": "6. Chiến lược sử dụng AI & Phương án Fallback Strict AI Guardrails Luồng Chủ trì đề xuất Input / Output Độ khó Quyết định Information Extraction TV1, TV5 tái sử dụng Text/ảnh → sự "
  },
  {
    "title": "7. Lưu trữ tệp & Tích hợp Web Upload Multi-device Sync",
    "category": "General",
    "url": "index.html#shared-storage",
    "desc": "7. Lưu trữ tệp & Tích hợp Web Upload Multi-device Sync Firestore: metadata, quan hệ course/project, status, access control, timestamps. Giới hạn kích thước document; không lưu file"
  },
  {
    "title": "8. Shared Data Contracts & Integration Matrix Data Schemas",
    "category": "General",
    "url": "index.html#shared-contracts",
    "desc": "8. Shared Data Contracts & Integration Matrix Data Schemas Firestore là NoSQL; danh sách sau là logical collections/ownership , chưa phải schema triển khai cuối cùng. Tech Lead và "
  },
  {
    "title": "9. Cấu trúc Repository & Packages mục tiêu Clean Architecture",
    "category": "General",
    "url": "index.html#repo-structure",
    "desc": "9. Cấu trúc Repository & Packages mục tiêu Clean Architecture Giữ nguyên package ownership từ kế hoạch gốc đối với TV1–3; đổi collaboration → performance , progress → career sau kh"
  },
  {
    "title": "10. Quy tắc phát triển phần mềm bắt buộc Strict Rules",
    "category": "General",
    "url": "index.html#dev-rules",
    "desc": "10. Quy tắc phát triển phần mềm bắt buộc Strict Rules Copy code feature/<domain>/ ├── ui/ │ ├── <screen>/ │ │ ├── <Name>Screen.kt # Compose, nếu chọn Compose │ │ ├── <Name>ViewMode"
  },
  {
    "title": "11. Quy trình Git & Kiểm soát chất lượng (PR) Git Flow",
    "category": "General",
    "url": "index.html#git-workflow",
    "desc": "11. Quy trình Git & Kiểm soát chất lượng (PR) Git Flow main : bản release ổn định. develop : tích hợp. Khóa cả hai nhánh nếu cấu hình GitHub hỗ trợ; không push trực tiếp. Mỗi màn h"
  },
  {
    "title": "12. Kế hoạch Milestones (M0 - M6) Project Roadmap",
    "category": "General",
    "url": "index.html#milestones",
    "desc": "12. Kế hoạch Milestones (M0 - M6) Project Roadmap Các tuần M0–M6 dưới đây là trình tự kế hoạch tham chiếu từ HTML v2.1, không phải ngày bắt đầu mới hay trạng thái hoàn thành đã xác"
  },
  {
    "title": "13. Quản trị rủi ro & Tài liệu kỹ thuật Risk Management",
    "category": "General",
    "url": "index.html#risks-refs",
    "desc": "13. Quản trị rủi ro & Tài liệu kỹ thuật Risk Management Vấn đề Trạng thái / việc cần làm XML hay Compose Hai tài liệu cũ mâu thuẫn. Chốt một stack; hướng dẫn giữ cả phương án tương"
  },
  {
    "title": "Academic Planner & Smart Schedule",
    "category": "TV1",
    "url": "members/tv1-academic.html#member-overview",
    "desc": "01 MEMBER WORKSPACE · TV1 Academic Planner & Smart Schedule Võ Minh Khoa · MSSV: 24120194 · package vn.hcmus.uniflow.feature.academic Overview Features (11) 5 Screens Spec Implemen"
  },
  {
    "title": "B. Danh mục 11 Tính năng nghiệp vụ (Baseline v3.1) 11 Features",
    "category": "TV1",
    "url": "members/tv1-academic.html#features-list",
    "desc": "B. Danh mục 11 Tính năng nghiệp vụ (Baseline v3.1) 11 Features Tất cả (11) P0 – MVP (6) P1 – Nâng cao (4) P2 – Mở rộng (1) 🔍 Mã Tên tính năng Ưu tiên Mô tả nghiệp vụ & Hướng xử lý "
  },
  {
    "title": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens",
    "category": "TV1",
    "url": "members/tv1-academic.html#screens-spec",
    "desc": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV1 theo giao diện wireframe và các luồng xử lý: P0 – "
  },
  {
    "title": "D. Hướng dẫn kỹ thuật & Thuật toán cốt lõi Engineering Guide",
    "category": "TV1",
    "url": "members/tv1-academic.html#implementation-guide",
    "desc": "D. Hướng dẫn kỹ thuật & Thuật toán cốt lõi Engineering Guide TKB OCR: chọn ảnh → OCR text + bounding boxes → gom dòng/cột theo mẫu → map môn/thứ/tiết/phòng → kiểm tra giờ hợp lệ và"
  },
  {
    "title": "E. Đánh giá tính khả thi AI & Phương án Fallback AI Guardrails",
    "category": "TV1",
    "url": "members/tv1-academic.html#ai-fallback",
    "desc": "E. Đánh giá tính khả thi AI & Phương án Fallback AI Guardrails F1.06 — Information Extraction (P1): extractInformation nhận text/ảnh; schema title, eventType (EXAM/CANCELLED/ROOM_C"
  },
  {
    "title": "F. Cấu trúc Package & Thư mục triển khai Target Structure",
    "category": "TV1",
    "url": "members/tv1-academic.html#module-structure",
    "desc": "F. Cấu trúc Package & Thư mục triển khai Target Structure 📁 feature/academic/ Copy cấu trúc android/app/src/main/java/vn/hcmus/uniflow/feature/academic/ ├── ui/ │ ├── dashboard/ │ "
  },
  {
    "title": "G. Data Model & Liên kết phân hệ Data Schema",
    "category": "TV1",
    "url": "members/tv1-academic.html#data-contracts",
    "desc": "G. Data Model & Liên kết phân hệ Data Schema Nguồn chuẩn: Shared Data Contracts . Các tên dưới đây là logical collections, chưa khóa physical path. Domain / logical collection Owne"
  },
  {
    "title": "H. Implementation Checklist theo giai đoạn Checklist",
    "category": "TV1",
    "url": "members/tv1-academic.html#checklist",
    "desc": "H. Implementation Checklist theo giai đoạn Checklist [P0] Setup: Hoàn thiện skeleton package feature/academic và kết nối vào RootNavGraph.kt . [P0] Model: Khai báo Entity ScheduleE"
  },
  {
    "title": "I. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix",
    "category": "TV1",
    "url": "members/tv1-academic.html#testing",
    "desc": "I. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix Ma trận kiểm thử đề xuất theo Feature ID — chưa chạy trên Android/backend thật. Feature Input / tình huống Expected result F1.01 Ngà"
  },
  {
    "title": "J. Tài liệu kỹ thuật tham khảo chính thức Official Docs",
    "category": "TV1",
    "url": "members/tv1-academic.html#references",
    "desc": "J. Tài liệu kỹ thuật tham khảo chính thức Official Docs Nguồn tham khảo chính thức theo baseline · Markdown v3.1 . ML Kit · WorkManager · AlarmManager"
  },
  {
    "title": "F1.01 Academic Dashboard P0",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-01",
    "desc": "Query sự kiện hôm nay, lịch tiếp theo, task cá nhân, deadline gần Input / Output / Quy tắc / Nghiệm thu Input Ngày, UID Output Lịch và hạn gần Quy tắc & Acceptance (đề xuất kiểm th"
  },
  {
    "title": "F1.02 Timetable Management P0",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-02",
    "desc": "CRUD ca học, học kỳ, môn, thứ, phòng, ngày hiệu lực Input / Output / Quy tắc / Nghiệm thu Input Môn, giờ, ngày hiệu lực Output Ca học đã lưu Quy tắc & Acceptance (đề xuất kiểm thử)"
  },
  {
    "title": "F1.03 Timetable OCR Import P1",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-03",
    "desc": "CameraX/Photo Picker + ML Kit OCR; parser theo mẫu TKB HCMUS, preview Input / Output / Quy tắc / Nghiệm thu Input Ảnh TKB Output Bản nháp ca học Quy tắc & Acceptance (đề xuất kiểm "
  },
  {
    "title": "F1.04 Academic Calendar P0",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-04",
    "desc": "Ngày/tuần/tháng; lọc loại sự kiện; liên kết deadline nhóm, thi và lịch họp Input / Output / Quy tắc / Nghiệm thu Input Khoảng ngày, bộ lọc Output Lịch tổng hợp Quy tắc & Acceptance"
  },
  {
    "title": "F1.05 Deadline Management P0",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-05",
    "desc": "CRUD, priority, trạng thái hoàn thành, liên kết môn Input / Output / Quy tắc / Nghiệm thu Input Tên, hạn, courseId Output Deadline Quy tắc & Acceptance (đề xuất kiểm thử) Hạn date-"
  },
  {
    "title": "F1.06 Announcement Scanner P1",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-06",
    "desc": "Gemini extraction từ text/ảnh; lịch thi, nghỉ học, đổi phòng, học bù và deadline Input / Output / Quy tắc / Nghiệm thu Input Text/ảnh thông báo Output Draft sự kiện Quy tắc & Accep"
  },
  {
    "title": "F1.07 Schedule Conflict Detection P0",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-07",
    "desc": "So sánh khoảng thời gian; cảnh báo trước lưu Input / Output / Quy tắc / Nghiệm thu Input Hai khoảng thời gian Output Cảnh báo giao nhau Quy tắc & Acceptance (đề xuất kiểm thử) Hai "
  },
  {
    "title": "F1.08 Smart Study Schedule P1",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-08",
    "desc": "Thuật toán ưu tiên, không cần AI Input / Output / Quy tắc / Nghiệm thu Input Giờ bận, deadline, estimate Output Study blocks Quy tắc & Acceptance (đề xuất kiểm thử) Không vượt hạn;"
  },
  {
    "title": "F1.09 Exam Preparation Planner P1",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-09",
    "desc": "Chia thời lượng ôn theo lịch thi, chương, tiến độ và thời gian rảnh Input / Output / Quy tắc / Nghiệm thu Input Ngày thi, chương, giờ rảnh Output Kế hoạch ôn và checklist Quy tắc &"
  },
  {
    "title": "F1.10 Schedule Widget P2",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-10",
    "desc": "Home screen widget; lock screen phụ thuộc thiết bị Input / Output / Quy tắc / Nghiệm thu Input Lịch đã lưu Output Widget Quy tắc & Acceptance (đề xuất kiểm thử) Không có lịch → emp"
  },
  {
    "title": "F1.11 Smart Reminder P0",
    "category": "TV1 Feature",
    "url": "members/tv1-academic.html#f1-11",
    "desc": "Notification cục bộ, liên kết reminder engine chung Input / Output / Quy tắc / Nghiệm thu Input Event ID và giờ nhắc Output Thông báo Quy tắc & Acceptance (đề xuất kiểm thử) Sửa/xó"
  },
  {
    "title": "Screen 1.1 Academic Dashboard",
    "category": "TV1 Screen",
    "url": "members/tv1-academic.html#screen-1-1",
    "desc": "Features: F1.01 · F1.04 · F1.05 · F1.11"
  },
  {
    "title": "Screen 1.2 Timetable & OCR Import",
    "category": "TV1 Screen",
    "url": "members/tv1-academic.html#screen-1-2",
    "desc": "Features: F1.02 · F1.03 · F1.07"
  },
  {
    "title": "Screen 1.3 Academic Calendar",
    "category": "TV1 Screen",
    "url": "members/tv1-academic.html#screen-1-3",
    "desc": "Features: F1.04 · F1.07 · F1.10 · F1.11"
  },
  {
    "title": "Screen 1.4 Deadline & Announcement Center",
    "category": "TV1 Screen",
    "url": "members/tv1-academic.html#screen-1-4",
    "desc": "Features: F1.05 · F1.06 · F1.11"
  },
  {
    "title": "Screen 1.5 Smart Study & Exam Planner",
    "category": "TV1 Screen",
    "url": "members/tv1-academic.html#screen-1-5",
    "desc": "Features: F1.08 · F1.09"
  },
  {
    "title": "AI Learning & Document Management",
    "category": "TV2",
    "url": "members/tv2-learning.html#member-overview",
    "desc": "02 MEMBER WORKSPACE · TV2 AI Learning & Document Management Huỳnh Vĩnh An · MSSV: 24120162 · package vn.hcmus.uniflow.feature.learning Overview Features (12) 5 Screens Spec ★ Web"
  },
  {
    "title": "B. Danh mục 12 Tính năng nghiệp vụ (Baseline v3.1) 12 Features",
    "category": "TV2",
    "url": "members/tv2-learning.html#features-list",
    "desc": "B. Danh mục 12 Tính năng nghiệp vụ (Baseline v3.1) 12 Features Tất cả (12) P0 – MVP (8) P1 – Nâng cao (4) P2 – Mở rộng (1) 🔍 Mã Tên tính năng Ưu tiên Mô tả nghiệp vụ & Hướng xử lý "
  },
  {
    "title": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens",
    "category": "TV2",
    "url": "members/tv2-learning.html#screens-spec",
    "desc": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV2: P0 – MVP Screen 2.1 My Courses Features: F2.01 · "
  },
  {
    "title": "D. Web Upload – UI Specification & Implementation Guide Cross-device Architecture",
    "category": "TV2",
    "url": "members/tv2-learning.html#web-upload-guide",
    "desc": "D. Web Upload – UI Specification & Implementation Guide Cross-device Architecture Firestore: metadata, quan hệ course/project, status, access control, timestamps. Giới hạn kích thư"
  },
  {
    "title": "E. Hướng dẫn kỹ thuật & Pipeline AI Assistant Architecture Flow",
    "category": "TV2",
    "url": "members/tv2-learning.html#implementation-guide",
    "desc": "E. Hướng dẫn kỹ thuật & Pipeline AI Assistant Architecture Flow TV2 chủ trì tích hợp Storage SDK và Web Upload; thiết kế FileRepository chung để TV3/4/5 tái sử dụng. Chi tiết tại m"
  },
  {
    "title": "F. Đánh giá tính khả thi AI & Phương án Fallback AI Guardrails",
    "category": "TV2",
    "url": "members/tv2-learning.html#ai-fallback",
    "desc": "F. Đánh giá tính khả thi AI & Phương án Fallback AI Guardrails Bốn tác vụ UI, hai pipeline AI TV2 (P1): Tác vụ Kiểm tra PoC Phương án thay thế Tutor Câu hỏi ngoài tài liệu, nguồn/t"
  },
  {
    "title": "G. Cấu trúc Package & Thư mục triển khai Target Structure",
    "category": "TV2",
    "url": "members/tv2-learning.html#module-structure",
    "desc": "G. Cấu trúc Package & Thư mục triển khai Target Structure 📁 feature/learning/ Copy cấu trúc android/app/src/main/java/vn/hcmus/uniflow/feature/learning/ ├── ui/ │ ├── course/ │ │ ├"
  },
  {
    "title": "H. Data Model & Liên kết phân hệ Data Schema",
    "category": "TV2",
    "url": "members/tv2-learning.html#data-contracts",
    "desc": "H. Data Model & Liên kết phân hệ Data Schema Nguồn chuẩn: Shared Data Contracts . Các tên dưới đây là logical collections, chưa khóa physical path. Domain / logical collection Owne"
  },
  {
    "title": "I. Implementation Checklist theo giai đoạn Checklist",
    "category": "TV2",
    "url": "members/tv2-learning.html#checklist",
    "desc": "I. Implementation Checklist theo giai đoạn Checklist [P0] Setup: Hoàn thiện skeleton package feature/learning và kết nối vào RootNavGraph.kt . [P0] Web Upload: Xây dựng trang HTML/"
  },
  {
    "title": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix",
    "category": "TV2",
    "url": "members/tv2-learning.html#testing",
    "desc": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix Ma trận kiểm thử đề xuất theo Feature ID — chưa chạy trên Android/backend thật. Feature Input / tình huống Expected result F2.01 UID"
  },
  {
    "title": "Tài liệu tham khảo",
    "category": "TV2",
    "url": "members/tv2-learning.html#references",
    "desc": "Tài liệu tham khảo Nguồn tham khảo chính thức theo baseline · Markdown v3.1 . Storage Android · Storage Web · Gemini Document Processing"
  },
  {
    "title": "F2.01 My Courses P0",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-01",
    "desc": "Không gian học tập theo courseId TV4; liên kết tài liệu Input / Output / Quy tắc / Nghiệm thu Input UID, semesterId Output Danh sách môn Quy tắc & Acceptance (đề xuất kiểm thử) Dùn"
  },
  {
    "title": "F2.02 Document Library P0",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-02",
    "desc": "Danh mục, tìm theo tên/tag/môn, sắp xếp, metadata Input / Output / Quy tắc / Nghiệm thu Input CourseId, từ khóa Output Danh sách READY Quy tắc & Acceptance (đề xuất kiểm thử) File "
  },
  {
    "title": "F2.03 Cloud File Upload P0",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-03",
    "desc": "Android SAF + Firebase Storage SDK Input / Output / Quy tắc / Nghiệm thu Input URI, MIME, size Output File + metadata Quy tắc & Acceptance (đề xuất kiểm thử) Upload lỗi không chuyể"
  },
  {
    "title": "F2.04 Cross-device Web Upload P0",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-04",
    "desc": "Web đơn giản, cùng Auth/Firestore/Storage Input / Output / Quy tắc / Nghiệm thu Input UID, môn, file laptop Output File đồng bộ Android Quy tắc & Acceptance (đề xuất kiểm thử) Cùng"
  },
  {
    "title": "F2.05 Document Viewer P0",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-05",
    "desc": "PDF/ảnh/text; download/mở Office bằng app hỗ trợ Input / Output / Quy tắc / Nghiệm thu Input DocumentRef Output Viewer hoặc mở ngoài Quy tắc & Acceptance (đề xuất kiểm thử) File kh"
  },
  {
    "title": "F2.06 AI Course Tutor P1",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-06",
    "desc": "Hỏi đáp một tài liệu được chọn, không RAG nâng cao Input / Output / Quy tắc / Nghiệm thu Input PDF đã chọn, câu hỏi Output Answer + nguồn nếu xác minh Quy tắc & Acceptance (đề xuất"
  },
  {
    "title": "F2.07 AI Document Summary P1",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-07",
    "desc": "Tóm tắt chương/chủ đề trong tài liệu Input / Output / Quy tắc / Nghiệm thu Input PDF/trang đã chọn Output Summary draft Quy tắc & Acceptance (đề xuất kiểm thử) Chỉ lưu sau chỉnh sử"
  },
  {
    "title": "F2.08 Smart Notes P0",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-08",
    "desc": "CRUD ghi chú, lưu summary đã duyệt Input / Output / Quy tắc / Nghiệm thu Input CourseId, nội dung note Output Ghi chú Quy tắc & Acceptance (đề xuất kiểm thử) CRUD đúng UID, không m"
  },
  {
    "title": "F2.09 AI Quiz Generation P1",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-09",
    "desc": "Sinh quiz JSON, preview/sửa trước lưu Input / Output / Quy tắc / Nghiệm thu Input Tài liệu, số câu Output Quiz draft Quy tắc & Acceptance (đề xuất kiểm thử) Đáp án ngoài options → "
  },
  {
    "title": "F2.10 Flashcards P0 thủ công/P1 AI",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-10",
    "desc": "CRUD bộ thẻ; dùng chung Learning Generator Input / Output / Quy tắc / Nghiệm thu Input Front/back/topic Output Bộ thẻ, review Quy tắc & Acceptance (đề xuất kiểm thử) Tạo tay hoạt đ"
  },
  {
    "title": "F2.11 Knowledge Gap Analysis P2",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-11",
    "desc": "Thống kê câu sai theo tag/chủ đề, không AI Input / Output / Quy tắc / Nghiệm thu Input Quiz attempts + topic Output Thống kê sai Quy tắc & Acceptance (đề xuất kiểm thử) Không chia "
  },
  {
    "title": "F2.12 Learning History P0 cơ bản",
    "category": "TV2 Feature",
    "url": "members/tv2-learning.html#f2-12",
    "desc": "Lưu ghi chú, quiz attempts, kết quả; lịch sử AI tùy chọn Input / Output / Quy tắc / Nghiệm thu Input Quiz attempt/note Output Lịch sử Quy tắc & Acceptance (đề xuất kiểm thử) Lưu đú"
  },
  {
    "title": "Screen 2.1 My Courses",
    "category": "TV2 Screen",
    "url": "members/tv2-learning.html#screen-2-1",
    "desc": "Features: F2.01 · F2.02"
  },
  {
    "title": "Screen 2.2 Document Library & Upload",
    "category": "TV2 Screen",
    "url": "members/tv2-learning.html#screen-2-2",
    "desc": "Features: F2.02 · F2.03 · F2.04 · F2.05"
  },
  {
    "title": "Screen 2.3 AI Course Tutor",
    "category": "TV2 Screen",
    "url": "members/tv2-learning.html#screen-2-3",
    "desc": "Features: F2.06"
  },
  {
    "title": "Screen 2.4 AI Summary & Smart Notes",
    "category": "TV2 Screen",
    "url": "members/tv2-learning.html#screen-2-4",
    "desc": "Features: F2.07 · F2.08"
  },
  {
    "title": "Screen 2.5 Quiz, Flashcards & Learning Progress",
    "category": "TV2 Screen",
    "url": "members/tv2-learning.html#screen-2-5",
    "desc": "Features: F2.09 · F2.10 · F2.11 · F2.12"
  },
  {
    "title": "Project & Team Management",
    "category": "TV3",
    "url": "members/tv3-project.html#member-overview",
    "desc": "03 MEMBER WORKSPACE · TV3 Project & Team Management Nguyễn Quốc Nam · MSSV: 24120098 · package vn.hcmus.uniflow.feature.project Overview Features (18) 5 Screens Spec ★ Task Review Fl"
  },
  {
    "title": "B. Danh mục 18 Tính năng nghiệp vụ (Baseline v3.1) 18 Features",
    "category": "TV3",
    "url": "members/tv3-project.html#features-list",
    "desc": "B. Danh mục 18 Tính năng nghiệp vụ (Baseline v3.1) 18 Features Tất cả (18) P0 – MVP (8) P1 – Nâng cao (11) P2 – Mở rộng (1) 🔍 Mã Tên tính năng Ưu tiên Mô tả nghiệp vụ & Hướng xử lý"
  },
  {
    "title": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens",
    "category": "TV3",
    "url": "members/tv3-project.html#screens-spec",
    "desc": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV3: P0 – MVP Screen 3.1 Project Workspace & Progress "
  },
  {
    "title": "D. Quy trình Nộp bài & Duyệt Task Chặt chẽ Workflow Spec",
    "category": "TV3",
    "url": "members/tv3-project.html#task-review-flow",
    "desc": "D. Quy trình Nộp bài & Duyệt Task Chặt chẽ Workflow Spec Để tránh tình trạng thành viên tự ý chuyển task sang Done khi chưa hoàn thành sản phẩm thật, UniFlow thiết lập quy trình ki"
  },
  {
    "title": "E. Hướng dẫn kỹ thuật & Thuật toán Smart Meeting Engineering Guide",
    "category": "TV3",
    "url": "members/tv3-project.html#implementation-guide",
    "desc": "E. Hướng dẫn kỹ thuật & Thuật toán Smart Meeting Engineering Guide Phân tích đề và phân công: input đề PDF/text/ảnh, deadline, số người, vai trò tự khai báo, giờ dự kiến. AI chỉ tr"
  },
  {
    "title": "F. Đánh giá tính khả thi AI & Phương án Fallback AI Guardrails",
    "category": "TV3",
    "url": "members/tv3-project.html#ai-fallback",
    "desc": "F. Đánh giá tính khả thi AI & Phương án Fallback AI Guardrails Project Analyzer (P1) dùng chung Gemini client; đề bài → requirements/deliverables/suggestedTasks + nguồn → validate "
  },
  {
    "title": "G. Cấu trúc Package & Thư mục triển khai Target Structure",
    "category": "TV3",
    "url": "members/tv3-project.html#module-structure",
    "desc": "G. Cấu trúc Package & Thư mục triển khai Target Structure 📁 feature/project/ Copy cấu trúc feature/project/ ├── ui/ │ ├── workspace/ # 3.1 Progress, report │ ├── team/ # 3.2 Invite"
  },
  {
    "title": "H. Data Model & Liên kết phân hệ Data Schema",
    "category": "TV3",
    "url": "members/tv3-project.html#data-contracts",
    "desc": "H. Data Model & Liên kết phân hệ Data Schema Nguồn chuẩn: Shared Data Contracts . Các tên dưới đây là logical collections, chưa khóa physical path. Domain / logical collection Owne"
  },
  {
    "title": "I. Implementation Checklist theo giai đoạn Checklist",
    "category": "TV3",
    "url": "members/tv3-project.html#checklist",
    "desc": "I. Implementation Checklist theo giai đoạn Checklist [P0] Setup: Hoàn thiện skeleton package feature/project và kết nối vào RootNavGraph.kt . [P0] Kanban: Xây dựng bảng công việc K"
  },
  {
    "title": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix",
    "category": "TV3",
    "url": "members/tv3-project.html#testing",
    "desc": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix Ma trận kiểm thử đề xuất theo Feature ID — chưa chạy trên Android/backend thật. Feature Input / tình huống Expected result F3.01 Tên"
  },
  {
    "title": "Tài liệu tham khảo",
    "category": "TV3",
    "url": "members/tv3-project.html#references",
    "desc": "Tài liệu tham khảo Nguồn tham khảo chính thức theo baseline · Markdown v3.1 . Firestore transactions · Rules · Callable"
  },
  {
    "title": "F3.01 Project Management P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-01",
    "desc": "CRUD dự án, tên, mô tả, môn, deadline tổng Input / Output / Quy tắc / Nghiệm thu Input Tên, môn, deadline Output Project Quy tắc & Acceptance (đề xuất kiểm thử) Người ngoài không đ"
  },
  {
    "title": "F3.02 Team Management P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-02",
    "desc": "Owner/leader/member, quyền theo dự án Input / Output / Quy tắc / Nghiệm thu Input ProjectId, UID, role Output Membership Quy tắc & Acceptance (đề xuất kiểm thử) Member không tự nân"
  },
  {
    "title": "F3.03 Project Invitation P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-03",
    "desc": "Mã mời hết hạn; yêu cầu join, duyệt/từ chối Input / Output / Quy tắc / Nghiệm thu Input ProjectId, mã mời Output Join request Quy tắc & Acceptance (đề xuất kiểm thử) Mã hết hạn bị "
  },
  {
    "title": "F3.04 Assignment Analyzer P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-04",
    "desc": "AI đọc đề bài, trích xuất yêu cầu, sản phẩm cần nộp Input / Output / Quy tắc / Nghiệm thu Input Đề PDF/text Output Requirements draft Quy tắc & Acceptance (đề xuất kiểm thử) AI lỗi"
  },
  {
    "title": "F3.05 Project Planner P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-05",
    "desc": "Gộp F3.04: bản nháp task, checklist, milestone Input / Output / Quy tắc / Nghiệm thu Input Requirements, deadline Output Task/milestone draft Quy tắc & Acceptance (đề xuất kiểm thử"
  },
  {
    "title": "F3.06 Smart Task Allocation P0 thủ công/P1 rule",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-06",
    "desc": "Trưởng nhóm phân công; gợi ý theo vai trò, thời lượng, tải hiện tại, không AI Input / Output / Quy tắc / Nghiệm thu Input Task, assignee, estimate Output Phân công Quy tắc & Accept"
  },
  {
    "title": "F3.07 Kanban Task Board P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-07",
    "desc": "To Do, In Progress, Review, Done, Blocked Input / Output / Quy tắc / Nghiệm thu Input ProjectId, status Output Kanban realtime Quy tắc & Acceptance (đề xuất kiểm thử) Hai user có q"
  },
  {
    "title": "F3.08 Task Detail Management P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-08",
    "desc": "CRUD mô tả, assignee, priority, checklist, deadline, lịch sử Input / Output / Quy tắc / Nghiệm thu Input TaskId, fields Output Task detail Quy tắc & Acceptance (đề xuất kiểm thử) D"
  },
  {
    "title": "F3.09 Milestone & Timeline P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-09",
    "desc": "Cột mốc, task liên kết, % tiến độ; timeline đơn giản Input / Output / Quy tắc / Nghiệm thu Input Milestone, tasks Output Timeline/progress Quy tắc & Acceptance (đề xuất kiểm thử) K"
  },
  {
    "title": "F3.10 Smart Meeting Scheduler P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-10",
    "desc": "Giao khoảng rảnh, vote, xác nhận lịch và mở link Google Meet do nhóm cung cấp. Thiếu slot thì dùng poll thủ công."
  },
  {
    "title": "F3.11 Team Discussion & AI Meeting Minutes P1/P2",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-11",
    "desc": "Bình luận theo task và biên bản họp AI từ transcript, có duyệt trước khi chia sẻ. P2 thử nhập từ Google Meet hoặc chuyển bản ghi thành văn bản."
  },
  {
    "title": "F3.12 Project Resource Management P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-12",
    "desc": "FileRepository, link GitHub, tài nguyên gắn dự án/task Input / Output / Quy tắc / Nghiệm thu Input File/link, projectId Output Resource reference Quy tắc & Acceptance (đề xuất kiểm"
  },
  {
    "title": "F3.13 Task Submission & Review P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-13",
    "desc": "Nộp file/link, review, yêu cầu chỉnh sửa, duyệt Input / Output / Quy tắc / Nghiệm thu Input TaskId, file/link Output Submission + review Quy tắc & Acceptance (đề xuất kiểm thử) Mem"
  },
  {
    "title": "F3.14 Team Progress Dashboard P0",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-14",
    "desc": "Thống kê trạng thái task, overdue, tiến độ Input / Output / Quy tắc / Nghiệm thu Input Tasks, status Output Progress Quy tắc & Acceptance (đề xuất kiểm thử) Done/active; 0 task khô"
  },
  {
    "title": "F3.15 Member Workload Tracking P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-15",
    "desc": "Tổng task/estimated hours, không xếp hạng đóng góp Input / Output / Quy tắc / Nghiệm thu Input Assignee, estimates Output Workload Quy tắc & Acceptance (đề xuất kiểm thử) Không biế"
  },
  {
    "title": "F3.16 Project Risk Detection P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-16",
    "desc": "Rule-based, không AI Input / Output / Quy tắc / Nghiệm thu Input Task/milestone, now Output Risk reasons Quy tắc & Acceptance (đề xuất kiểm thử) Blocked/quá hạn cảnh báo đúng, khôn"
  },
  {
    "title": "F3.17 Project Progress Report P1 CSV/P2 PDF",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-17",
    "desc": "Tổng hợp từ dữ liệu, xuất report; không AI diễn giải bắt buộc Input / Output / Quy tắc / Nghiệm thu Input Project, khoảng thời gian Output CSV/PDF theo priority Quy tắc & Acceptanc"
  },
  {
    "title": "F3.18 Final Submission Checklist P1",
    "category": "TV3 Feature",
    "url": "members/tv3-project.html#f3-18",
    "desc": "Checklist theo yêu cầu đề bài; xác nhận đã nộp ngoài app Input / Output / Quy tắc / Nghiệm thu Input Deliverables, file refs Output Checklist nộp bài Quy tắc & Acceptance (đề xuất "
  },
  {
    "title": "Screen 3.1 Project Workspace & Progress Dashboard",
    "category": "TV3 Screen",
    "url": "members/tv3-project.html#screen-3-1",
    "desc": "Features: F3.01 · F3.14 · F3.15 · F3.16 · F3.17"
  },
  {
    "title": "Screen 3.2 Team Management & Meeting Scheduler",
    "category": "TV3 Screen",
    "url": "members/tv3-project.html#screen-3-2",
    "desc": "Features: F3.02 · F3.03 · F3.10 · F3.11. Lịch nhóm, Google Meet và duyệt biên bản."
  },
  {
    "title": "Screen 3.3 Assignment Analyzer & Task Allocation",
    "category": "TV3 Screen",
    "url": "members/tv3-project.html#screen-3-3",
    "desc": "Features: F3.04 · F3.05 · F3.06"
  },
  {
    "title": "Screen 3.4 Kanban Board & Task Detail",
    "category": "TV3 Screen",
    "url": "members/tv3-project.html#screen-3-4",
    "desc": "Features: F3.07 · F3.08 · F3.11 · F3.12 · F3.13"
  },
  {
    "title": "Screen 3.5 Milestone, Timeline & Project Delivery",
    "category": "TV3 Screen",
    "url": "members/tv3-project.html#screen-3-5",
    "desc": "Features: F3.09 · F3.12 · F3.18"
  },
  {
    "title": "Academic Performance & Graduation Planning",
    "category": "TV4",
    "url": "members/tv4-performance.html#member-overview",
    "desc": "04 MEMBER WORKSPACE · TV4 Academic Performance & Graduation Planning Trương Lê Vũ Hoàng · MSSV: 24120056 · package vn.hcmus.uniflow.feature.performance Overview Features (16) 5 Scr"
  },
  {
    "title": "B. Danh mục 16 Tính năng nghiệp vụ (Baseline v3.1) 16 Features",
    "category": "TV4",
    "url": "members/tv4-performance.html#features-list",
    "desc": "B. Danh mục 16 Tính năng nghiệp vụ (Baseline v3.1) 16 Features Tất cả (16) P0 – MVP (8) P1 – Nâng cao (8) 🔍 Mã Tên tính năng Ưu tiên Mô tả nghiệp vụ & Hướng xử lý đề xuất Data Sour"
  },
  {
    "title": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens",
    "category": "TV4",
    "url": "members/tv4-performance.html#screens-spec",
    "desc": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV4: P0 – MVP Screen 4.1 Academic Roadmap & Curriculum"
  },
  {
    "title": "D. Công thức Toán học & Quy chế Đào tạo tín chỉ Deterministic Math",
    "category": "TV4",
    "url": "members/tv4-performance.html#formulas-guide",
    "desc": "D. Công thức Toán học & Quy chế Đào tạo tín chỉ Deterministic Math Dữ liệu chuẩn: phân biệt môn trong chương trình ( catalogCourseId ) và lần học của cá nhân ( courseId / attemptId"
  },
  {
    "title": "E. Hướng dẫn kỹ thuật & Đồ thị môn tiên quyết Graph Logic",
    "category": "TV4",
    "url": "members/tv4-performance.html#implementation-guide",
    "desc": "E. Hướng dẫn kỹ thuật & Đồ thị môn tiên quyết Graph Logic TV4 là owner nghiệp vụ courses , semesters , kết quả và quy chế; cung cấp repository/data contract cho TV1/2/3. TV5 chỉ đọ"
  },
  {
    "title": "F. Chiến lược Nghiêm ngặt: Không dùng Generative AI trong MVP No AI in MVP",
    "category": "TV4",
    "url": "members/tv4-performance.html#non-ai-strategy",
    "desc": "F. Chiến lược Nghiêm ngặt: Không dùng Generative AI trong MVP No AI in MVP Không dùng Generative AI trong MVP. Nhập CSV/form; GPA, tín chỉ, rèn luyện và prerequisite bằng công thức"
  },
  {
    "title": "G. Cấu trúc Package & Thư mục triển khai Target Structure",
    "category": "TV4",
    "url": "members/tv4-performance.html#module-structure",
    "desc": "G. Cấu trúc Package & Thư mục triển khai Target Structure 📁 feature/performance/ Copy cấu trúc android/app/src/main/java/vn/hcmus/uniflow/feature/performance/ ├── ui/ │ ├── roadmap"
  },
  {
    "title": "H. Data Model & Liên kết phân hệ Data Schema",
    "category": "TV4",
    "url": "members/tv4-performance.html#data-contracts",
    "desc": "H. Data Model & Liên kết phân hệ Data Schema Nguồn chuẩn: Shared Data Contracts . Các tên dưới đây là logical collections, chưa khóa physical path. Domain / logical collection Owne"
  },
  {
    "title": "I. Implementation Checklist theo giai đoạn Checklist",
    "category": "TV4",
    "url": "members/tv4-performance.html#checklist",
    "desc": "I. Implementation Checklist theo giai đoạn Checklist [P0] Setup: Hoàn thiện skeleton package feature/performance và kết nối vào RootNavGraph.kt . [P0] Course Contract: Tạo collecti"
  },
  {
    "title": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix",
    "category": "TV4",
    "url": "members/tv4-performance.html#testing",
    "desc": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix Ma trận kiểm thử đề xuất theo Feature ID — chưa chạy trên Android/backend thật. Feature Input / tình huống Expected result F4.01 Ngà"
  },
  {
    "title": "Tài liệu tham khảo",
    "category": "TV4",
    "url": "members/tv4-performance.html#references",
    "desc": "Tài liệu tham khảo Nguồn tham khảo chính thức theo baseline · Markdown v3.1 . Kotlin · Quy chế HCMUS theo khóa cần kiểm chứng."
  },
  {
    "title": "F4.01 Curriculum Management P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-01",
    "desc": "CRUD chương trình theo ngành/khóa; bắt buộc/tự chọn, tín chỉ Input / Output / Quy tắc / Nghiệm thu Input Ngành, khóa, môn/tín chỉ Output Curriculum Quy tắc & Acceptance (đề xuất ki"
  },
  {
    "title": "F4.02 Curriculum Import P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-02",
    "desc": "CSV template hoặc nhập tay, bỏ AI import trong MVP Input / Output / Quy tắc / Nghiệm thu Input CSV hoặc form Output Danh sách môn nháp Quy tắc & Acceptance (đề xuất kiểm thử) Dòng "
  },
  {
    "title": "F4.03 Academic Roadmap P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-03",
    "desc": "Môn theo kỳ, trạng thái planned/studying/passed/failed Input / Output / Quy tắc / Nghiệm thu Input Curriculum, kỳ Output Roadmap Quy tắc & Acceptance (đề xuất kiểm thử) Môn học lại"
  },
  {
    "title": "F4.04 Course Prerequisite Management P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-04",
    "desc": "Đồ thị có hướng, phân biệt tiên quyết/học trước/song hành nếu hỗ trợ Input / Output / Quy tắc / Nghiệm thu Input Quan hệ prerequisite Output Cảnh báo Quy tắc & Acceptance (đề xuất "
  },
  {
    "title": "F4.05 Course Result Management P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-05",
    "desc": "Lưu điểm từng môn, điểm chữ, tín chỉ, lần học, kết quả Input / Output / Quy tắc / Nghiệm thu Input Course/attempt, điểm Output Kết quả từng lần học Quy tắc & Acceptance (đề xuất ki"
  },
  {
    "title": "F4.06 Course Assessment Management P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-06",
    "desc": "Điểm thành phần, tỷ trọng, yêu cầu bài tập/môn học Input / Output / Quy tắc / Nghiệm thu Input Điểm, weight Output Điểm thành phần Quy tắc & Acceptance (đề xuất kiểm thử) Tổng weig"
  },
  {
    "title": "F4.07 Syllabus Analyzer Hoãn AI/P1 nhập tay",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-07",
    "desc": "Người dùng nhập tỷ trọng/điều kiện từ đề cương Input / Output / Quy tắc / Nghiệm thu Input Đề cương, form Output Cơ cấu điểm Quy tắc & Acceptance (đề xuất kiểm thử) Nhập tay, xác n"
  },
  {
    "title": "F4.08 Target Course Score Calculator P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-08",
    "desc": "Công thức tính điểm còn thiếu Input / Output / Quy tắc / Nghiệm thu Input Mục tiêu, điểm đã biết Output Điểm còn cần Quy tắc & Acceptance (đề xuất kiểm thử) Weight còn lại 0 → khôn"
  },
  {
    "title": "F4.09 GPA Tracking P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-09",
    "desc": "GPA học kỳ, tích lũy, lịch sử Input / Output / Quy tắc / Nghiệm thu Input Attempts theo gradeRules Output GPA Quy tắc & Acceptance (đề xuất kiểm thử) Không có tín chỉ → chưa có GPA"
  },
  {
    "title": "F4.10 Graduation Goal Simulator P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-10",
    "desc": "GPA trung bình cần đạt trên tín chỉ còn lại Input / Output / Quy tắc / Nghiệm thu Input Quality points, tín chỉ GPA Output Required average Quy tắc & Acceptance (đề xuất kiểm thử) "
  },
  {
    "title": "F4.11 Grade Scenario Simulation P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-11",
    "desc": "What-if điểm từng môn, học lại/cải thiện theo quy chế Input / Output / Quy tắc / Nghiệm thu Input Điểm giả định Output GPA mô phỏng Quy tắc & Acceptance (đề xuất kiểm thử) Không sử"
  },
  {
    "title": "F4.12 Conduct Score Management P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-12",
    "desc": "Điểm rèn luyện tự đánh giá/chính thức, học kỳ, xếp loại Input / Output / Quy tắc / Nghiệm thu Input Kỳ, điểm tự đánh giá/chính thức Output Conduct record Quy tắc & Acceptance (đề x"
  },
  {
    "title": "F4.13 Activity Evidence Management P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-13",
    "desc": "Hoạt động và file minh chứng, liên kết TV5 Input / Output / Quy tắc / Nghiệm thu Input Activity, file ref Output Minh chứng Quy tắc & Acceptance (đề xuất kiểm thử) Không nhân file;"
  },
  {
    "title": "F4.14 Semester Registration Planner P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-14",
    "desc": "Lập phương án đăng ký; tín chỉ, tiên quyết, trùng lịch Input / Output / Quy tắc / Nghiệm thu Input Môn dự kiến, lịch, rules Output Cảnh báo đăng ký Quy tắc & Acceptance (đề xuất ki"
  },
  {
    "title": "F4.15 Graduation Progress Tracker P0",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-15",
    "desc": "Tín chỉ đạt, nhóm môn còn thiếu, điều kiện khác chưa xác minh Input / Output / Quy tắc / Nghiệm thu Input Curriculum, môn đạt Output Tín chỉ/điều kiện còn thiếu Quy tắc & Acceptanc"
  },
  {
    "title": "F4.16 Academic Performance Report P1",
    "category": "TV4 Feature",
    "url": "members/tv4-performance.html#f4-16",
    "desc": "Biểu đồ GPA, điểm rèn luyện, kết quả theo kỳ Input / Output / Quy tắc / Nghiệm thu Input Dữ liệu theo kỳ Output Biểu đồ Quy tắc & Acceptance (đề xuất kiểm thử) Kỳ thiếu dữ liệu khô"
  },
  {
    "title": "Screen 4.1 Academic Roadmap & Curriculum",
    "category": "TV4 Screen",
    "url": "members/tv4-performance.html#screen-4-1",
    "desc": "Features: F4.01 · F4.02 · F4.03 · F4.04"
  },
  {
    "title": "Screen 4.2 Course Results & Assessment",
    "category": "TV4 Screen",
    "url": "members/tv4-performance.html#screen-4-2",
    "desc": "Features: F4.05 · F4.06 · F4.07 · F4.08"
  },
  {
    "title": "Screen 4.3 GPA & Graduation Goal Simulator",
    "category": "TV4 Screen",
    "url": "members/tv4-performance.html#screen-4-3",
    "desc": "Features: F4.09 · F4.10 · F4.11"
  },
  {
    "title": "Screen 4.4 Conduct Score & Evidence Management",
    "category": "TV4 Screen",
    "url": "members/tv4-performance.html#screen-4-4",
    "desc": "Features: F4.12 · F4.13"
  },
  {
    "title": "Screen 4.5 Semester Planner & Graduation Progress",
    "category": "TV4 Screen",
    "url": "members/tv4-performance.html#screen-4-5",
    "desc": "Features: F4.14 · F4.15 · F4.16"
  },
  {
    "title": "Student Growth & Career Development",
    "category": "TV5",
    "url": "members/tv5-career.html#member-overview",
    "desc": "05 MEMBER WORKSPACE · TV5 Student Growth & Career Development Trần Tiến Đạt · MSSV: 24120284 · package vn.hcmus.uniflow.feature.career Overview Features (17) 5 Screens Spec ★ Oppor"
  },
  {
    "title": "B. Danh mục 17 Tính năng nghiệp vụ (Baseline v3.1) 17 Features",
    "category": "TV5",
    "url": "members/tv5-career.html#features-list",
    "desc": "B. Danh mục 17 Tính năng nghiệp vụ (Baseline v3.1) 17 Features Tất cả (17) P0 – MVP (10) P1 – Nâng cao (6) P2 – Mở rộng (3) 🔍 Mã Tên tính năng Ưu tiên Mô tả nghiệp vụ & Hướng xử lý"
  },
  {
    "title": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens",
    "category": "TV5",
    "url": "members/tv5-career.html#screens-spec",
    "desc": "C. Đặc tả chi tiết 5 Màn hình Android chính 5 Screens Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV5: P0 (Profile) / P1 (Skill Gap) Screen 5.1 Career P"
  },
  {
    "title": "D. Cổng Cơ hội & Kiến trúc Crawler tự động Data Pipeline Architecture",
    "category": "TV5",
    "url": "members/tv5-career.html#opportunity-crawler",
    "desc": "D. Cổng Cơ hội & Kiến trúc Crawler tự động Data Pipeline Architecture Các loại chính: Scholarship (học bổng), Competition (cuộc thi/Hackathon), Research (nghiên cứu), Exchange (tra"
  },
  {
    "title": "E. Thuật toán Đối chiếu Điều kiện & Kỹ năng Deterministic Matching",
    "category": "TV5",
    "url": "members/tv5-career.html#eligibility-engine",
    "desc": "E. Thuật toán Đối chiếu Điều kiện & Kỹ năng Deterministic Matching Fallback dữ liệu P0: user dán URL, nội dung, ảnh hoặc PDF; form nhập tên, category, nguồn, ngày, deadline, điều k"
  },
  {
    "title": "F. Đánh giá tính khả thi AI & Phương án Fallback 5 Cấp độ 5-Level Fallback",
    "category": "TV5",
    "url": "members/tv5-career.html#ai-fallback",
    "desc": "F. Đánh giá tính khả thi AI & Phương án Fallback 5 Cấp độ 5-Level Fallback TV5 không có pipeline AI riêng. JD và opportunity import P0 dùng form; P2 tùy chọn tái sử dụng Informatio"
  },
  {
    "title": "G. Cấu trúc Package & Thư mục triển khai Target Structure",
    "category": "TV5",
    "url": "members/tv5-career.html#module-structure",
    "desc": "G. Cấu trúc Package & Thư mục triển khai Target Structure 📁 feature/career/ Copy cấu trúc android/app/src/main/java/vn/hcmus/uniflow/feature/career/ ├── ui/ │ ├── profile/ │ │ ├── "
  },
  {
    "title": "H. Data Model & Liên kết phân hệ Data Schema",
    "category": "TV5",
    "url": "members/tv5-career.html#data-contracts",
    "desc": "H. Data Model & Liên kết phân hệ Data Schema Nguồn chuẩn: Shared Data Contracts . Các tên dưới đây là logical collections, chưa khóa physical path. Domain / logical collection Owne"
  },
  {
    "title": "I. Implementation Checklist theo giai đoạn Checklist",
    "category": "TV5",
    "url": "members/tv5-career.html#checklist",
    "desc": "I. Implementation Checklist theo giai đoạn Checklist [P0] Setup: Hoàn thiện skeleton package feature/career và kết nối vào RootNavGraph.kt . [P0] Opportunity Feed: Xây dựng giao di"
  },
  {
    "title": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix",
    "category": "TV5",
    "url": "members/tv5-career.html#testing",
    "desc": "J. Test Cases & Tiêu chuẩn nghiệm thu QA Matrix Ma trận kiểm thử đề xuất theo Feature ID — chưa chạy trên Android/backend thật. Feature Input / tình huống Expected result F5.01 Dan"
  },
  {
    "title": "Tài liệu tham khảo",
    "category": "TV5",
    "url": "members/tv5-career.html#references",
    "desc": "Tài liệu tham khảo Nguồn tham khảo chính thức theo baseline · Markdown v3.1 . Scheduled Functions · RSS · Cheerio"
  },
  {
    "title": "F5.01 Career Explorer P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-01",
    "desc": "Danh mục nghề nghiệp mẫu, có thể tự thêm vị trí Input / Output / Quy tắc / Nghiệm thu Input Danh mục hoặc mục tiêu tự nhập Output Career options Quy tắc & Acceptance (đề xuất kiểm "
  },
  {
    "title": "F5.02 Career Goal Management P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-02",
    "desc": "CRUD mục tiêu nghề nghiệp, thời hạn, trạng thái Input / Output / Quy tắc / Nghiệm thu Input Vị trí, thời hạn Output Career goal Quy tắc & Acceptance (đề xuất kiểm thử) CRUD đúng UI"
  },
  {
    "title": "F5.03 Personal Skill Profile P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-03",
    "desc": "Kỹ năng tự khai báo, mức độ và minh chứng Input / Output / Quy tắc / Nghiệm thu Input Skill, mức tự khai, evidence Output Skill profile Quy tắc & Acceptance (đề xuất kiểm thử) Khôn"
  },
  {
    "title": "F5.04 Job Description Analyzer P0 thủ công/P2 AI",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-04",
    "desc": "Lưu JD/link, nhập skill; tùy chọn tái sử dụng extraction Input / Output / Quy tắc / Nghiệm thu Input JD link/text, skill yêu cầu Output JD record Quy tắc & Acceptance (đề xuất kiểm"
  },
  {
    "title": "F5.05 Skill Gap Analysis P1",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-05",
    "desc": "Chuẩn hóa và đối chiếu tập skill, không AI Input / Output / Quy tắc / Nghiệm thu Input Hai tập skill chuẩn hóa Output Khớp/thiếu/chưa biết Quy tắc & Acceptance (đề xuất kiểm thử) J"
  },
  {
    "title": "F5.06 Personalized Career Roadmap P1",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-06",
    "desc": "Roadmap mẫu và tùy chỉnh, không AI tạo tự do Input / Output / Quy tắc / Nghiệm thu Input Roadmap mẫu, mục tiêu Output Roadmap tùy chỉnh Quy tắc & Acceptance (đề xuất kiểm thử) Khôn"
  },
  {
    "title": "F5.07 Skill Progress Tracking P1",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-07",
    "desc": "Checklist/mục tiêu, liên kết deadline TV1 Input / Output / Quy tắc / Nghiệm thu Input Roadmap item, deadline Output Tiến độ Quy tắc & Acceptance (đề xuất kiểm thử) Liên kết lịch bằ"
  },
  {
    "title": "F5.08 Student Opportunity Hub P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-08",
    "desc": "Danh mục, tìm kiếm, lọc, lưu cơ hội, mở nguồn gốc Input / Output / Quy tắc / Nghiệm thu Input Danh mục, filter Output Feed/bookmark Quy tắc & Acceptance (đề xuất kiểm thử) Mở nguồn"
  },
  {
    "title": "F5.09 Automated Opportunity Collection P1 PoC",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-09",
    "desc": "RSS/HTML polling định kỳ 1–2 nguồn được phép, mở rộng P2 Input / Output / Quy tắc / Nghiệm thu Input Source config, recent items Output Bản ghi + outbox Quy tắc & Acceptance (đề xu"
  },
  {
    "title": "F5.10 Opportunity Import P0 thủ công/P2 AI",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-10",
    "desc": "URL/text/ảnh/PDF, nhập trường dữ liệu; tùy chọn dùng extraction chung Input / Output / Quy tắc / Nghiệm thu Input URL/ảnh/PDF/text/form Output Private opportunity Quy tắc & Accepta"
  },
  {
    "title": "F5.11 Opportunity Recommendation P1",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-11",
    "desc": "Bộ lọc theo ngành, năm học, loại, sở thích, deadline Input / Output / Quy tắc / Nghiệm thu Input Ngành, năm, sở thích Output Gợi ý có lý do Quy tắc & Acceptance (đề xuất kiểm thử) "
  },
  {
    "title": "F5.12 Eligibility Checker P1",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-12",
    "desc": "So sánh dữ liệu điều kiện đã xác nhận với GPA/rèn luyện/tín chỉ/skill Input / Output / Quy tắc / Nghiệm thu Input Requirements, snapshot Output MET/NOT_MET/UNKNOWN Quy tắc & Accept"
  },
  {
    "title": "F5.13 Application Workspace P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-13",
    "desc": "Checklist hồ sơ, file/link, deadline, lịch phỏng vấn Input / Output / Quy tắc / Nghiệm thu Input Opportunity, checklist, ref Output Hồ sơ Quy tắc & Acceptance (đề xuất kiểm thử) Gi"
  },
  {
    "title": "F5.14 Application Tracking P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-14",
    "desc": "Saved, Preparing, Applied, Interview, Accepted/Rejected, Withdrawn hoặc trạng thái tương ứng Input / Output / Quy tắc / Nghiệm thu Input ApplicationId, status Output Lịch sử trạng "
  },
  {
    "title": "F5.15 Project Portfolio P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-15",
    "desc": "Dự án cá nhân/đồ án, vai trò, mô tả, minh chứng, link GitHub Input / Output / Quy tắc / Nghiệm thu Input Project summary, user confirmation Output Portfolio Quy tắc & Acceptance (đ"
  },
  {
    "title": "F5.16 Certificate & Achievement Management P0",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-16",
    "desc": "Chứng chỉ, giải thưởng, hoạt động, minh chứng, ngày cấp Input / Output / Quy tắc / Nghiệm thu Input Chứng chỉ, ngày, file ref Output Achievement Quy tắc & Acceptance (đề xuất kiểm "
  },
  {
    "title": "F5.17 Opportunity Contribution P2",
    "category": "TV5 Feature",
    "url": "members/tv5-career.html#f5-17",
    "desc": "Đóng góp thông báo, kiểm duyệt trước công khai Input / Output / Quy tắc / Nghiệm thu Input Submission, nguồn Output Moderation status Quy tắc & Acceptance (đề xuất kiểm thử) Privat"
  },
  {
    "title": "Screen 5.1 Career Profile & Skill Gap Analysis",
    "category": "TV5 Screen",
    "url": "members/tv5-career.html#screen-5-1",
    "desc": "Features: F5.01 · F5.02 · F5.03 · F5.04 · F5.05"
  },
  {
    "title": "Screen 5.2 Personalized Career Roadmap",
    "category": "TV5 Screen",
    "url": "members/tv5-career.html#screen-5-2",
    "desc": "Features: F5.06 · F5.07"
  },
  {
    "title": "Screen 5.3 Student Opportunity Hub",
    "category": "TV5 Screen",
    "url": "members/tv5-career.html#screen-5-3",
    "desc": "Features: F5.08 · F5.09 · F5.10 · F5.11 · F5.17"
  },
  {
    "title": "Screen 5.4 Eligibility & Application Workspace",
    "category": "TV5 Screen",
    "url": "members/tv5-career.html#screen-5-4",
    "desc": "Features: F5.12 · F5.13 · F5.14"
  },
  {
    "title": "Screen 5.5 Portfolio & Achievements",
    "category": "TV5 Screen",
    "url": "members/tv5-career.html#screen-5-5",
    "desc": "Features: F5.15 · F5.16"
  },
  {
    "title": "Development Readiness",
    "category": "General",
    "url": "index.html#development-readiness",
    "desc": "Canonical baseline; TV2 Huỳnh Vĩnh An Learning/Web Upload; TV3 Nguyễn Quốc Nam Project; Android and Functions skeleton; shared contracts and pending decisions"
  }
];
document.addEventListener('DOMContentLoaded', () => {
  // Setup Search Modal DOM if not present
  let searchBackdrop = document.getElementById('search-modal-backdrop');
  if (!searchBackdrop) {
    searchBackdrop = document.createElement('div');
    searchBackdrop.id = 'search-modal-backdrop';
    searchBackdrop.className = 'search-modal-backdrop';
    searchBackdrop.innerHTML = `
      <div class="search-modal" role="dialog" aria-modal="true">
        <div class="search-modal-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="color: var(--text-muted)">
            <circle cx="11" cy="11" r="8"></circle>
            <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
          </svg>
          <input type="text" id="global-search-input" class="search-input" placeholder="Tìm kiếm tính năng, mã Fx.xx, màn hình hoặc tài liệu... (ESC để đóng)" autocomplete="off">
          <span class="kbd-shortcut">ESC</span>
        </div>
        <div class="search-results-list" id="search-results-list"></div>
      </div>
    `;
    document.body.appendChild(searchBackdrop);
  }

  const searchInput = document.getElementById('global-search-input');
  const resultsContainer = document.getElementById('search-results-list');
  const triggerBtn = document.getElementById('search-trigger-btn');

  function openSearch() {
    searchBackdrop.classList.add('active');
    searchInput.value = '';
    renderSearchResults('');
    setTimeout(() => searchInput.focus(), 50);
  }

  function closeSearch() {
    searchBackdrop.classList.remove('active');
  }

  function renderSearchResults(query) {
    const q = query.trim().toLowerCase();
    const basePath = window.location.pathname.includes('/members/') ? '../' : '';

    const filtered = UNIFLOW_SEARCH_INDEX.filter(item => {
      if (!q) return true;
      return item.title.toLowerCase().includes(q) ||
             item.desc.toLowerCase().includes(q) ||
             item.category.toLowerCase().includes(q);
    }).sort((a,b) => Number(b.title.toLowerCase().startsWith(q))-Number(a.title.toLowerCase().startsWith(q))).slice(0, 30);

    if (filtered.length === 0) {
      resultsContainer.innerHTML = `
        <div style="padding: 2rem; text-align: center; color: var(--text-muted); font-size: 0.875rem;">
          Không tìm thấy kết quả nào phù hợp với "<strong>${escapeHtml(q)}</strong>"
        </div>`;
      return;
    }

    resultsContainer.innerHTML = filtered.map((item, idx) => {
      let targetUrl = item.url;
      if (basePath && !targetUrl.startsWith('members/') && targetUrl.startsWith('index.html')) {
        targetUrl = basePath + targetUrl;
      } else if (basePath && targetUrl.startsWith('members/')) {
        targetUrl = targetUrl.replace('members/', '');
      }

      return `
        <a href="${targetUrl}" class="search-result-item ${idx === 0 ? 'selected' : ''}">
          <div>
            <div class="search-result-title">
              <span>${highlightMatch(item.title, q)}</span>
            </div>
            <div style="font-size: 0.75rem; color: var(--text-muted); margin-top: 2px;">
              ${escapeHtml(item.desc)}
            </div>
          </div>
          <span class="badge" style="background: var(--bg-surface-elevated); color: var(--text-muted); font-size: 0.7rem;">${escapeHtml(item.category)}</span>
        </a>
      `;
    }).join('');
  }

  function highlightMatch(text, query) {
    if (!query) return escapeHtml(text);
    const regex = new RegExp(`(${query.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')})`, 'gi');
    return text.split(regex).map((part,i) => i % 2 ? '<mark>'+escapeHtml(part)+'</mark>' : escapeHtml(part)).join('');
  }

  function escapeHtml(str) {
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  triggerBtn?.addEventListener('click', openSearch);

  searchInput?.addEventListener('input', (e) => {
    renderSearchResults(e.target.value);
  });

  searchBackdrop?.addEventListener('click', (e) => {
    if (e.target === searchBackdrop) closeSearch();
  });

  document.addEventListener('keydown', (e) => {
    // Open on Ctrl+K or Cmd+K
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      searchBackdrop.classList.contains('active') ? closeSearch() : openSearch();
    }
    // Close on Escape
    if (e.key === 'Escape' && searchBackdrop.classList.contains('active')) {
      closeSearch();
    }
  });
});
