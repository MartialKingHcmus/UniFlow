# UNIFLOW — PROJECT SCOPE & DEVELOPMENT GUIDE

> **Tài liệu lịch sử (Baseline v3.1).** [Scope hiện hành](docs/UNIFLOW_SCOPE.md), [kế hoạch hiện hành](docs/UNIFLOW_PLAN_CURRENT.html) và [đặc tả kỹ thuật V2](docs/UNIFLOW_ENGINEERING_V2.html) thay thế phạm vi 74 mã, nền tảng triển khai Firebase Blaze và cách đánh mã nghiệp vụ của bản này. Giữ lại để truy vết và tra cứu kỹ thuật cũ.

**KHOA CÔNG NGHỆ THÔNG TIN — TRƯỜNG ĐẠI HỌC KHOA HỌC TỰ NHIÊN**  
**CSC13009 – Mobile Application Development**  
**Group ID:** 08 | **Group name:** TabToCode  
**Phiên bản:** Baseline v3.1 — bổ sung bộ minh họa UI và luồng xử lý (phạm vi v3.0 giữ nguyên)  
**Tên đề tài:** UniFlow – AI-Powered Academic Management and Student Development Platform  
**Định vị:** From University to Career

> Tài liệu này là phạm vi nghiệp vụ và hướng dẫn phát triển thống nhất cho 5 thành viên, thay thế các phân hệ cũ trong proposal và bản kế hoạch HTML v2.1 khi có mâu thuẫn. Các chi tiết đánh dấu **đề xuất**, **P1/P2**, hoặc **PoC** chưa phải cam kết đã triển khai. Không hiểu danh sách tính năng là yêu cầu phải hoàn thành tất cả ở cùng mức độ. Chưa kiểm tra repository, chưa chạy thử crawler, AI hoặc Firebase của nhóm.

## Hướng dẫn xem hình minh họa

Bộ ảnh được lưu trong `uniflow-assets/`, cùng cấp với file Markdown. Các hình được nhúng bằng đường dẫn tương đối, có thể xem trực tiếp trong GitHub hoặc Markdown Preview. Mỗi phân hệ có một ảnh tổng hợp năm màn hình và link tới từng màn hình ở độ phân giải gốc. Hai ảnh reference Web Upload và Opportunity Hub là ảnh mẫu đã gửi trong cuộc trao đổi; các mockup còn lại được dựng lại theo nghiệp vụ đã chốt, không phải ảnh chụp app đã triển khai. Dữ liệu, trạng thái, lịch, điểm và hồ sơ trong ảnh chỉ là ví dụ. UI tham khảo, không bổ sung tính năng bắt buộc ngoài phạm vi bảng P0–P2; mã màn hình phụ dùng lại màn hình chính tương ứng. Các luồng minh họa bổ trợ sơ đồ Mermaid và hướng dẫn gốc.

> Khi chia sẻ qua GitHub hoặc máy khác, giữ nguyên thư mục `uniflow-assets/` cạnh file Markdown. Không chỉ copy riêng file MD nếu muốn xem ảnh.

## Mục lục

- [1. Thông tin nhóm và định hướng](#1-thông-tin-nhóm-và-định-hướng)
- [2. Nguyên tắc phạm vi và AI](#2-nguyên-tắc-phạm-vi-và-ai)
- [3. TV1 — Academic Planner](#3-tv1--võ-minh-khoa--academic-planner--smart-schedule)
- [4. TV2 — AI Learning](#4-tv2--huỳnh-vĩnh-an--ai-learning--document-management)
- [5. TV3 — Project Management](#5-tv3--nguyễn-quốc-nam--project--team-management)
- [6. TV4 — Academic Performance](#6-tv4--trương-lê-vũ-hoàng--academic-performance--graduation-planning)
- [7. TV5 — Student Growth](#7-tv5--trần-tiến-đạt--student-growth--career-development)
- [8. Hệ thống và công nghệ dùng chung](#8-hệ-thống-và-công-nghệ-dùng-chung)
- [9. File storage và Web Upload](#9-file-storage-và-web-upload)
- [10. Data contract và tích hợp](#10-data-contract-và-tích-hợp)
- [11. Quy chuẩn source code và Git](#11-quy-chuẩn-source-code-và-git)
- [12. Kế hoạch, kiểm thử và nghiệm thu](#12-kế-hoạch-kiểm-thử-và-nghiệm-thu)
- [13. Thay đổi, quyết định còn mở và tài liệu tham khảo](#13-thay-đổi-quyết-định-còn-mở-và-tài-liệu-tham-khảo)

## 1. Thông tin nhóm và định hướng

### 1.1. Thành viên

| TV | MSSV | Họ tên | Package sở hữu | Phân hệ |
|---|---|---|---|---|
| TV1 | 24120194 | Võ Minh Khoa | `feature/academic` | Academic Planner & Smart Schedule |
| TV2 | 24120162 | Huỳnh Vĩnh An | `feature/learning` | AI Learning & Document Management |
| TV3 | 24120098 | Nguyễn Quốc Nam | `feature/project` | Project & Team Management |
| TV4 | 24120056 | Trương Lê Vũ Hoàng | `feature/performance` | Academic Performance & Graduation Planning |
| TV5 | 24120284 | Trần Tiến Đạt | `feature/career` | Student Growth & Career Development |

### 1.2. Project Introduction

Sinh viên thường phải dùng nhiều công cụ riêng biệt để quản lý lịch học, deadline, tài liệu, đồ án nhóm, kết quả học tập và cơ hội phát triển nghề nghiệp. Thông tin bị phân tán, khó theo dõi và dễ bỏ sót. UniFlow là ứng dụng Android native tập trung những nghiệp vụ này vào một hệ thống có dữ liệu liên kết giữa các phân hệ. AI chỉ hỗ trợ các tác vụ xử lý nội dung phi cấu trúc, không thay thế những thuật toán và công thức thông thường.

### 1.3. Năm nhóm vấn đề đã thống nhất

| Nhóm | Vấn đề chính | Giá trị sản phẩm |
|---|---|---|
| 1. Academic Planner | Không kiểm soát được lịch học, thi, deadline và thời gian ôn tập | Biết hôm nay cần làm gì và lập được kế hoạch học |
| 2. AI Learning | Tài liệu rải rác giữa laptop, điện thoại; khó tìm, đọc hiểu và ôn tập | Upload đa thiết bị, quản lý tài liệu và trợ lý học tập |
| 3. Project & Team | Khó phân tích đề bài, phân công, tìm lịch họp và theo dõi tiến độ | Quản lý đồ án từ nhận đề đến nghiệm thu, nộp bài |
| 4. Academic Performance | Không biết còn thiếu tín chỉ, điểm cần đạt để hướng tới bằng Giỏi/Xuất sắc, điểm rèn luyện | Theo dõi kết quả từng môn, lộ trình và mô phỏng tốt nghiệp |
| 5. Student Growth | Không biết thiếu kỹ năng gì; bỏ lỡ học bổng, cuộc thi, nghiên cứu, thực tập | Hồ sơ năng lực, roadmap, cơ hội và quản lý hồ sơ đăng ký |

**Minh họa liên kết dữ liệu của năm phân hệ**

![Liên kết dữ liệu giữa năm phân hệ UniFlow](uniflow-assets/flow-overall.png)

*[Xem hình gốc](uniflow-assets/flow-overall.png)*

### 1.4. Ranh giới chung

- 5 phân hệ, mỗi thành viên sở hữu 5 màn hình nghiệp vụ chính: tổng cộng 25 màn hình. Một màn hình chính có thể có tab, dialog, form chi tiết hoặc màn hình con; không đếm màn hình tĩnh để đủ chỉ tiêu.
- Authentication, notifications, storage, AI backend, Web Upload và Buy Me a Coffee là hạ tầng/chức năng dùng chung, không tính vào 25 màn hình.
- 74 tính năng trong danh mục baseline trước khi tinh giản AI được giữ làm mã truy vết F1.01–F5.17 bên dưới; một số được chuyển phương án hoặc hoãn. Không phải 74 cam kết MVP.
- HCMUS là phạm vi thử nghiệm cho dữ liệu học vụ và cơ hội. Không cam kết kết nối cổng sinh viên, Moodle, mạng xã hội hoặc đăng ký học phần/nộp bài tự động.
- Không xây nền tảng mạng xã hội, nền tảng tuyển dụng, full web app hay hệ thống LMS thay thế nhà trường.

## 2. Nguyên tắc phạm vi và AI

### 2.1. Mức độ ưu tiên

- **P0:** lõi hoạt động độc lập, ưu tiên hoàn thành và kiểm thử trước.
- **P1:** điểm nhấn, triển khai sau khi P0 chạy ổn; các luồng AI phải qua PoC.
- **P2:** mở rộng nếu còn thời gian; không chặn nghiệm thu MVP.
- **Bỏ/hoãn:** không triển khai trong MVP. Nếu đổi phạm vi phải thống nhất nhóm.

### 2.2. Bốn nhóm nghiệp vụ Generative AI dùng chung

| Luồng | Chủ trì đề xuất | Input / Output | Độ khó | Quyết định |
|---|---|---|---|---|
| Information Extraction | TV1, TV5 tái sử dụng | Text/ảnh → sự kiện, deadline, trường dữ liệu | Trung bình | P1, giới hạn loại thông báo |
| Document Assistant | TV2 | Một PDF/text → tóm tắt, trả lời có căn cứ | Trung bình–cao | P1, không xây RAG hoàn chỉnh |
| Learning Generator | TV2 | Một tài liệu → quiz/flashcards JSON | Trung bình | P1, dùng một pipeline |
| Project Analyzer & Meeting Minutes | TV3 | Đề bài → yêu cầu/task; transcript → biên bản nháp | Trung bình | P1, hai tác vụ dùng chung backend AI, người dùng duyệt trước khi lưu |

Google ML Kit OCR là nhận diện văn bản trên thiết bị, tách khỏi bốn nhóm Generative AI. Không yêu cầu mô hình huấn luyện riêng, vector database, embedding pipeline, reranking hay AI agent tự hành. Không yêu cầu mỗi thành viên phải có AI.

**Nguyên tắc dự phòng bắt buộc:** mọi chức năng có AI phải có luồng nhập/sửa thủ công hoặc chức năng cơ bản không phụ thuộc AI. *(Nếu không giải quyết được bằng AI, tham khảo phương án thay thế bên dưới hoặc tìm phương án khác phù hợp hơn; thống nhất với nhóm trước khi đổi phạm vi.)*

**Minh họa phạm vi AI và phương án thay thế trước khi bổ sung biên bản họp TV3**

![Bốn luồng AI chính và phương án dự phòng](uniflow-assets/flow-ai-fallback.png)

*[Xem hình gốc](uniflow-assets/flow-ai-fallback.png)*

### 2.3. Kiến trúc AI dùng chung

- Dùng một nhà cung cấp Gemini API, ưu tiên một model dòng Flash hỗ trợ các modality cần thiết sau khi chạy thử; chưa khóa model cụ thể. Không tự tích hợp thêm nhiều AI riêng lẻ.
- Android gọi callable Cloud Functions; backend xác thực UID, kiểm tra quyền tài liệu, quota, MIME, kích thước và timeout. API key nằm trong Secret Manager/server-side, không trong APK hoặc web.
- `geminiClient.ts` là adapter chung. Mỗi use case có prompt, JSON schema và validator riêng; cấu hình model, version prompt và giới hạn tập trung.
- Structured Output chỉ đảm bảo định dạng theo khả năng API, không đảm bảo nội dung chính xác. Kiểm tra logic ngày giờ, trường bắt buộc, enum, tỷ trọng, trích dẫn; không suy diễn dữ liệu thiếu. Trả `null`/unknown và yêu cầu xác nhận.
- Human-in-the-loop: AI tạo bản nháp, người dùng xem nguồn, chỉnh sửa và xác nhận trước khi tạo deadline, task hoặc lưu quiz. AI không được tự thực thi nghiệp vụ.
- Tài liệu là dữ liệu không đáng tin cậy; không thực hiện chỉ dẫn trong file, không cho model tùy ý truy cập nguồn khác hoặc ghi DB. Không đưa bảng điểm, CCCD, chứng chỉ hay thông tin riêng tư sang AI tự động.
- Giới hạn đề xuất ban đầu: tối đa 10 MB/50 trang PDF cho AI, 1 tài liệu/phiên, 5–20 câu quiz/lần, 15–20 lượt AI/người/ngày (điều chỉnh theo chi phí và PoC). Đây không phải giới hạn chính thức của Gemini. File lưu trữ có thể có giới hạn khác.
- Lưu kết quả đã xác nhận; cache theo UID/quyền, hash phiên bản tài liệu, tác vụ, prompt/model version khi thích hợp. Không gửi AI mỗi lần mở màn hình; chỉ gọi khi người dùng yêu cầu.
- Có loading, timeout, retry có giới hạn, lỗi quota, nút hủy/thử lại và fallback. Không tự động chuyển sang nhà cung cấp AI khác khi chưa kiểm tra bảo mật, chi phí và chất lượng.

### 2.4. PoC chọn model và kiểm thử AI

Chuẩn bị bộ mẫu nhỏ gồm đề bài thật đã loại dữ liệu nhạy cảm, PDF có chữ/bảng/ảnh, thông báo rõ/mơ hồ. Đánh giá tỷ lệ parse hợp lệ, độ đúng trường dữ liệu, thiếu/sai thông tin, độ đúng câu hỏi/đáp án và nguồn, latency, token/chi phí. Đề xuất mỗi luồng có 10–20 mẫu đại diện và mẫu ngoại lệ; ngưỡng chấp nhận do nhóm thống nhất. Nếu chất lượng không đạt thì thu hẹp định dạng/input, dùng parser hoặc chuyển sang fallback; không tăng số lượng model chỉ để cố giải quyết mọi trường hợp.

---

## 3. TV1 — Võ Minh Khoa — Academic Planner & Smart Schedule

**Package:** `feature/academic`  
**Mục tiêu:** quản lý lịch học, lịch thi, deadline, nhắc nhở, kế hoạch học và ôn thi cá nhân. C05 Exam Preparation Planner thuộc nhóm này.

### 3.1. Phạm vi tính năng

| ID | Tính năng | Ưu tiên | Hướng xử lý |
|---|---|---|---|
| F1.01 | Academic Dashboard | P0 | Query sự kiện hôm nay, lịch tiếp theo, task cá nhân, deadline gần |
| F1.02 | Timetable Management | P0 | CRUD ca học, học kỳ, môn, thứ, phòng, ngày hiệu lực |
| F1.03 | Timetable OCR Import | P1 | CameraX/Photo Picker + ML Kit OCR; parser theo mẫu TKB HCMUS, preview |
| F1.04 | Academic Calendar | P0 | Ngày/tuần/tháng; lọc loại sự kiện; liên kết deadline nhóm, thi và lịch họp |
| F1.05 | Deadline Management | P0 | CRUD, priority, trạng thái hoàn thành, liên kết môn |
| F1.06 | Announcement Scanner | P1 | Gemini extraction từ text/ảnh; lịch thi, nghỉ học, đổi phòng, học bù và deadline |
| F1.07 | Schedule Conflict Detection | P0 | So sánh khoảng thời gian; cảnh báo trước lưu |
| F1.08 | Smart Study Schedule | P1 | Thuật toán ưu tiên, không cần AI |
| F1.09 | Exam Preparation Planner | P1 | Chia thời lượng ôn theo lịch thi, chương, tiến độ và thời gian rảnh |
| F1.10 | Schedule Widget | P2 | Home screen widget; lock screen phụ thuộc thiết bị |
| F1.11 | Smart Reminder | P0 | Notification cục bộ, liên kết reminder engine chung |

### 3.2. Năm màn hình và cấu trúc

| Màn hình | Thành phần UI và thao tác chính | Dữ liệu / kết quả |
|---|---|---|
| 1.1 Academic Dashboard | Lịch hôm nay, ca kế tiếp, deadline, exam countdown, quick add | `scheduleEvents`, `deadlines`, task được giao; mở chi tiết |
| 1.2 Timetable & OCR Import | Danh sách TKB, form ca học, chọn ảnh, preview/sửa OCR | `courses`, `scheduleEvents`; tạo/sửa/xóa ca |
| 1.3 Academic Calendar | Day/week/month, bộ lọc, chi tiết sự kiện, cảnh báo trùng | Sự kiện cá nhân/nhóm được phép; đăng ký lịch |
| 1.4 Deadline & Announcement Center | Danh sách hạn nộp, form, ảnh/text scanner, xác nhận | `deadlines`, `scheduleEvents`; nhắc nhở tương ứng |
| 1.5 Smart Study & Exam Planner | Chọn kỳ thi, chương, thời lượng, lịch rảnh, kế hoạch và checklist | `studyPlans`, `studySessions`; đưa lịch ôn vào Calendar |

**Bộ mockup tham khảo dành cho TV1 — 5 màn hình Android chính**

![TV1 — Tổng hợp năm màn hình](uniflow-assets/tv1-overview.png)

*[Xem hình gốc](uniflow-assets/tv1-overview.png)*

**Link từng màn hình:**

- [1.1. Academic Dashboard](uniflow-assets/tv1-1.png)
- [1.2. Timetable & OCR Import](uniflow-assets/tv1-2.png)
- [1.3. Academic Calendar](uniflow-assets/tv1-3.png)
- [1.4. Deadline & Announcement Center](uniflow-assets/tv1-4.png)
- [1.5. Smart Study & Exam Planner](uniflow-assets/tv1-5.png)

### 3.3. Giải pháp xử lý và hướng dẫn

**TKB OCR:** chọn ảnh → OCR text + bounding boxes → gom dòng/cột theo mẫu → map môn/thứ/tiết/phòng → kiểm tra giờ hợp lệ và trùng → preview → lưu. MVP chỉ cam kết mẫu đơn giản; ảnh mờ, nhiều cơ sở, bảng gộp ô cần người dùng sửa. Có thể dùng Gemini chuẩn hóa nếu PoC tốt, không bắt buộc.

*(Nếu OCR/AI không giải quyết được, tham khảo nhập TKB thủ công, import CSV hoặc parser theo một mẫu cố định; có thể tìm phương án khác.)*

**Announcement Scanner:** người dùng dán nội dung/chọn ảnh → OCR khi cần → gọi `extractInformation` với schema `title`, `courseIdHint`, `eventType`, `date`, `startAt`, `endAt`, `deadline`, `sourceText` → cảnh báo dữ liệu thiếu/mơ hồ → xác nhận. Không tự áp ngày cho cụm “tuần sau” nếu không đủ bối cảnh; không tự hủy lịch cũ. Đổi phòng/đổi lịch phải liên kết ca được người dùng chọn và chỉ sửa ca bị ảnh hưởng.

*(Nếu AI không giải quyết được, tham khảo trích xuất ngày giờ bằng regex với định dạng rõ, form nhập nhanh và giữ ảnh/nội dung gốc, hoặc tìm phương án khác.)*

**Lập lịch không AI:** sử dụng khoảng thời gian nửa mở `[start, end)`; trùng khi `startA < endB && startB < endA`. Tạo free slots bằng cách lấy thời gian có thể học trừ các khoảng bận. Sắp xếp nhiệm vụ theo ngày thi/deadline, priority và giờ cần làm; chia thành block 30–90 phút có thể sửa. Không nhồi lịch khi thiếu thời gian: hiện số giờ chưa phân bổ, yêu cầu người dùng điều chỉnh. Có thể dùng earliest-deadline-first/greedy; không cam kết tối ưu toàn cục.

**Exam Planner C05:** input gồm ngày thi, danh sách chương, thời lượng dự kiến, độ tự tin/chapter status, thời gian rảnh; output là checklist và các study session. Kết quả quiz TV2 hỗ trợ ưu tiên chương yếu, không tự khẳng định đã thành thạo. Replan khi lịch thi thay đổi hoặc người dùng bỏ lỡ buổi học.

**Reminder:** WorkManager cho tác vụ trì hoãn được; không đảm bảo đúng từng giây. Nếu thật sự cần giờ chính xác, xem AlarmManager và quyền exact alarm trên thiết bị; có fallback nhắc gần đúng. Xin POST_NOTIFICATIONS khi cần, hủy/lập lại reminder khi sửa deadline, xử lý reboot/timezone. Widget chỉ đọc dữ liệu đã lưu, không gọi AI.

### 3.4. Tích hợp và nghiệm thu

- TV4 sở hữu môn học/học kỳ chuẩn; TV1 không tạo bảng môn riêng. TV3 cung cấp deadline task và lịch họp cho thành viên có quyền. TV5 cung cấp deadline cơ hội/lịch phỏng vấn đã lưu. TV2 cung cấp tiến độ quiz khi có.
- Test P0: CRUD TKB, lịch lặp, trùng giờ, deadline quá hạn, sửa/xóa lịch hủy nhắc cũ, dữ liệu rỗng/offline. P1: ảnh rõ/mờ, lịch sai/thiếu ngày, kế hoạch không đủ thời gian.
- Demo: thêm môn/ca học, tạo deadline → Calendar/Dashboard cập nhật; lập lịch ôn từ các chương cần học. Scanner/OCR chỉ demo nếu đạt PoC.

---

## 4. TV2 — Huỳnh Vĩnh An — AI Learning & Document Management

**Package:** `feature/learning`  
**Mục tiêu:** lưu trữ tài liệu theo môn, upload từ Android/laptop, đọc tài liệu và hỗ trợ học bằng AI. Thay hoàn toàn Google Drive bằng Cloud Storage; Google Sign-In vẫn giữ cho xác thực.

### 4.1. Phạm vi tính năng

| ID | Tính năng | Ưu tiên | Hướng xử lý |
|---|---|---|---|
| F2.01 | My Courses | P0 | Không gian học tập theo `courseId` TV4; liên kết tài liệu |
| F2.02 | Document Library | P0 | Danh mục, tìm theo tên/tag/môn, sắp xếp, metadata |
| F2.03 | Cloud File Upload | P0 | Android SAF + Firebase Storage SDK |
| F2.04 | Cross-device Web Upload | P0 | Web đơn giản, cùng Auth/Firestore/Storage |
| F2.05 | Document Viewer | P0 | PDF/ảnh/text; download/mở Office bằng app hỗ trợ |
| F2.06 | AI Course Tutor | P1 | Hỏi đáp một tài liệu được chọn, không RAG nâng cao |
| F2.07 | AI Document Summary | P1 | Tóm tắt chương/chủ đề trong tài liệu |
| F2.08 | Smart Notes | P0 | CRUD ghi chú, lưu summary đã duyệt |
| F2.09 | AI Quiz Generation | P1 | Sinh quiz JSON, preview/sửa trước lưu |
| F2.10 | Flashcards | P0 thủ công/P1 AI | CRUD bộ thẻ; dùng chung Learning Generator |
| F2.11 | Knowledge Gap Analysis | P2 | Thống kê câu sai theo tag/chủ đề, không AI |
| F2.12 | Learning History | P0 cơ bản | Lưu ghi chú, quiz attempts, kết quả; lịch sử AI tùy chọn |

### 4.2. Năm màn hình

| Màn hình | Thành phần UI / thao tác | Dữ liệu / kết quả |
|---|---|---|
| 2.1 My Courses | Danh sách môn học theo kỳ, số file, tiến độ, mở workspace | `courses`, `documents`, `learningHistory` |
| 2.2 Document Library & Upload | Chọn file, progress, retry, preview, download, rename, delete, lọc | `documents`, Storage; web upload đồng bộ |
| 2.3 AI Course Tutor | Chọn một file, nhập câu hỏi, trả lời và nguồn/trang nếu kiểm chứng | `documentId`, kết quả AI, lịch sử tùy chọn |
| 2.4 AI Summary & Smart Notes | Tóm tắt, tạo/sửa ghi chú, liên kết tài liệu | `notes`, `summaries` |
| 2.5 Quiz, Flashcards & Learning Progress | Tạo/chỉnh quiz, làm bài, chấm, bộ thẻ, kết quả | `quizSets`, `quizAttempts`, `flashcardSets`, review history |

**Bộ mockup tham khảo dành cho TV2 — 5 màn hình Android chính**

![TV2 — Tổng hợp năm màn hình](uniflow-assets/tv2-overview.png)

*[Xem hình gốc](uniflow-assets/tv2-overview.png)*

**Link từng màn hình:**

- [2.1. My Courses](uniflow-assets/tv2-1.png)
- [2.2. Document Library & Upload](uniflow-assets/tv2-2.png)
- [2.3. AI Course Tutor](uniflow-assets/tv2-3.png)
- [2.4. AI Summary & Smart Notes](uniflow-assets/tv2-4.png)
- [2.5. Quiz, Flashcards & Learning Progress](uniflow-assets/tv2-5.png)

### 4.3. Giải pháp lưu file và xử lý tài liệu

TV2 chủ trì tích hợp Storage SDK và Web Upload; thiết kế `FileRepository` chung để TV3/4/5 tái sử dụng. Chi tiết tại mục 9. Firestore không lưu binary/Base64. Upload trực tiếp từ thiết bị lên Storage, backend chỉ xử lý nghiệp vụ cần thiết và AI.

| Định dạng | Upload / lưu | Đọc | AI MVP |
|---|---|---|---|
| PDF | Có | Viewer Android, tải về | P1 ưu tiên |
| JPG/PNG | Có | Image viewer | P1 OCR/ảnh giới hạn |
| TXT | Có | Text viewer | P1 |
| DOCX/PPTX | Có | Mở bằng ứng dụng ngoài nếu có | Hoãn; chuyển PDF |
| XLSX/CSV | Có nếu cần | Mở ngoài; CSV cho import chuyên biệt | Không |
| ZIP | P2 tùy nhu cầu | Download | Không |

**Document Assistant không RAG:** Android gửi `documentId` + question/mode → callable function xác minh quyền → đọc bytes từ Storage → gửi PDF hoặc text giới hạn vào Gemini → trả answer/summary → lưu khi người dùng xác nhận. Một PDF/phiên, không cam kết tìm kiếm ngữ nghĩa toàn thư viện hay nguồn hoàn hảo. Có thể đưa trang đoạn trích nếu model trả về và kiểm tra được; nếu không thì nêu không xác minh được. Không dùng public download URL để bypass quyền.

*(Nếu AI hỏi đáp PDF không giải quyết được, tham khảo trích xuất text theo trang bằng thư viện phù hợp, tìm từ khóa/BM25 đơn giản rồi gửi đoạn được chọn, hoặc chỉ giữ viewer, tìm kiếm và ghi chú; có thể tìm phương án khác. Không bắt buộc triển khai vector DB/RAG.)*

**Summary & Notes:** tóm tắt từ nội dung được chọn; user sửa trước khi lưu. *(Nếu AI tóm tắt không giải quyết được, tham khảo nhập ghi chú thủ công theo mẫu/chương hoặc copy đoạn quan trọng, hoặc tìm phương án khác.)*

**Quiz/Flashcards:** JSON gồm `type`, `question`, `options`, `correctAnswer`, `explanation`, `topic`, `sourceRef`; xác thực đáp án nằm trong options, không trùng, không lưu câu lỗi. Tạo 5–20 câu/lần. MVP chấm MCQ/true-false bằng rule; câu tự luận tự đối chiếu đáp án mẫu, không dùng AI chấm điểm bắt buộc. Flashcard gồm front/back/topic; lưu known/review status. Tỷ lệ sai theo topic = số câu sai / số câu đã làm của topic (hiển thị số mẫu, không suy diễn nếu ít dữ liệu).

*(Nếu AI sinh quiz/thẻ không giải quyết được, tham khảo tạo câu hỏi/thẻ thủ công, import CSV theo template hoặc dùng bộ câu hỏi mẫu, hoặc tìm phương án khác.)*

### 4.4. Tích hợp và nghiệm thu

- TV4 cung cấp courseId và semesterId; TV1 dùng tài liệu/quiz để lập lịch ôn. TV3 dùng FileRepository cho tài liệu dự án và đề bài. TV4/5 dùng để lưu minh chứng/chứng chỉ.
- P0 test upload từ laptop rồi đọc điện thoại cùng UID, khác UID không truy cập được, lỗi giữa upload và lưu metadata, retry, xóa file, offline, file sai loại/quá dung lượng.
- P1 test PDF có chữ/bảng/ảnh, câu hỏi ngoài tài liệu, quiz JSON lỗi, API timeout/quota, không gửi file của user khác. Demo một PDF → mở viewer → ghi chú/quiz/hỏi đáp nếu PoC đạt.

---

## 5. TV3 — Nguyễn Quốc Nam — Project & Team Management

**Package:** `feature/project`  
**Mục tiêu:** hợp nhất Project Workspace, Team Collaboration và Team Progress; quản lý dự án từ nhận đề, phân công, họp nhóm, theo dõi tiến độ, nộp sản phẩm. C03 Smart Meeting Scheduler thuộc nhóm này.

### 5.1. Phạm vi tính năng

| ID | Tính năng | Ưu tiên | Hướng xử lý |
|---|---|---|---|
| F3.01 | Project Management | P0 | CRUD dự án, tên, mô tả, môn, deadline tổng |
| F3.02 | Team Management | P0 | Owner/leader/member, quyền theo dự án |
| F3.03 | Project Invitation | P0 | Mã mời hết hạn; yêu cầu join, duyệt/từ chối |
| F3.04 | Assignment Analyzer | P1 | AI đọc đề bài, trích xuất yêu cầu, sản phẩm cần nộp |
| F3.05 | Project Planner | P1 | Gộp F3.04: bản nháp task, checklist, milestone |
| F3.06 | Smart Task Allocation | P0 thủ công/P1 rule | Trưởng nhóm phân công; gợi ý theo vai trò, thời lượng, tải hiện tại, không AI |
| F3.07 | Kanban Task Board | P0 | To Do, In Progress, Review, Done, Blocked |
| F3.08 | Task Detail Management | P0 | CRUD mô tả, assignee, priority, checklist, deadline, lịch sử |
| F3.09 | Milestone & Timeline | P0 | Cột mốc, task liên kết, % tiến độ; timeline đơn giản |
| F3.10 | Smart Meeting Scheduler | P1 | Giao khoảng rảnh, vote, xác nhận lịch và mở link Google Meet do nhóm cung cấp |
| F3.11 | Team Discussion & AI Meeting Minutes | P1 văn bản/P2 tự động hóa | Bình luận theo task, tạo biên bản nháp từ transcript, duyệt trước khi chia sẻ. P2 thử nhập transcript từ Meet hoặc chuyển bản ghi được phép sử dụng thành văn bản |
| F3.12 | Project Resource Management | P1 | FileRepository, link GitHub, tài nguyên gắn dự án/task |
| F3.13 | Task Submission & Review | P1 | Nộp file/link, review, yêu cầu chỉnh sửa, duyệt |
| F3.14 | Team Progress Dashboard | P0 | Thống kê trạng thái task, overdue, tiến độ |
| F3.15 | Member Workload Tracking | P1 | Tổng task/estimated hours, không xếp hạng đóng góp |
| F3.16 | Project Risk Detection | P1 | Rule-based, không AI |
| F3.17 | Project Progress Report | P1 CSV/P2 PDF | Tổng hợp từ dữ liệu, xuất report; không AI diễn giải bắt buộc |
| F3.18 | Final Submission Checklist | P1 | Checklist theo yêu cầu đề bài; xác nhận đã nộp ngoài app |

### 5.2. Năm màn hình

| Màn hình | Thành phần UI / thao tác | Dữ liệu / kết quả |
|---|---|---|
| 3.1 Project Workspace & Progress Dashboard | Danh sách dự án, tạo/sửa, progress, overdue, workload/report tab | `projects`, `tasks`, `milestones`, report |
| 3.2 Team Management & Meeting Scheduler | Members/roles, invite, slot rảnh, vote, lịch họp, mở Meet và duyệt biên bản | `projectMembers`, `invites`, `meetingPolls`, `meetings`, `meetingMinutes` |
| 3.3 Assignment Analyzer & Task Allocation | Upload/dán đề, bản nháp task hoặc nhập tay, chọn assignee, deadline, estimated hours | `requirements`, `taskDrafts`; commit vào task/milestone |
| 3.4 Kanban Board & Task Detail | Kanban, lọc, task detail, comment, attachment, review | `tasks`, `taskComments`, `submissions`, `activityLogs` |
| 3.5 Milestone, Timeline & Project Delivery | Cột mốc, timeline, checklist nộp bài, file/link kết quả | `milestones`, `deliverables`, `projectResources` |

**Bộ mockup tham khảo dành cho TV3 — 5 màn hình Android chính**

![TV3 — Tổng hợp năm màn hình](uniflow-assets/tv3-overview.png)

*[Xem hình gốc](uniflow-assets/tv3-overview.png)*

**Link từng màn hình:**

- [3.1. Project Workspace & Progress Dashboard](uniflow-assets/tv3-1.png)
- [3.2. Team Management & Meeting Scheduler](uniflow-assets/tv3-2.png)
- [3.3. Assignment Analyzer & Task Allocation](uniflow-assets/tv3-3.png)
- [3.4. Kanban Board & Task Detail](uniflow-assets/tv3-4.png)
- [3.5. Milestone, Timeline & Project Delivery](uniflow-assets/tv3-5.png)

**Minh họa màn hình con: nộp sản phẩm và nghiệm thu task (3.4)**

![Task submission và review](uniflow-assets/detail-task-review.png)

*[Xem hình gốc](uniflow-assets/detail-task-review.png)*

**Luồng nhận đề bài đến nghiệm thu**

![Luồng phân tích đề bài, phân công, Kanban và nghiệm thu](uniflow-assets/flow-project.png)

*[Xem hình gốc](uniflow-assets/flow-project.png)*

### 5.3. Hướng xử lý

**Phân tích đề và phân công:** input đề PDF/text/ảnh, deadline, số người, vai trò tự khai báo, giờ dự kiến. AI chỉ trích xuất `requirements[]`, `deliverables[]`, `suggestedTasks[]` và liên kết nguồn. Hiện màn hình bản nháp; trưởng nhóm chỉnh tên, mô tả, estimate, assignee, deadline; xác nhận tạo batch có giới hạn và chống tạo trùng. Không dựa vào AI để đánh giá năng lực/công bằng. Nếu có gợi ý phân công, lọc theo vai trò/skill tự khai báo, so sánh giờ còn khả dụng và giờ đã giao; người dùng tự chọn nếu thiếu dữ liệu.

*(Nếu AI phân tích đề bài không giải quyết được, tham khảo form nhập yêu cầu, template WBS theo loại đồ án, checklist và chia task thủ công; có thể tìm phương án khác. Không cần nhiều AI riêng cho planner, allocation và risk.)*

**Smart Meeting Scheduler C03:** lấy khoảng bận/rảnh do thành viên tự nhập hoặc đồng ý chia sẻ từ TV1; chỉ chia sẻ free/busy, không công khai tên môn hoặc lịch riêng. Chọn ngày và duration → giao tập free intervals → lọc khoảng đủ dài → nếu không có slot 5/5, hiện slot có nhiều người nhất kèm số người → tạo poll → xác nhận → thêm lịch chung và gửi notification. Dữ liệu rỗng/không chia sẻ là unknown, không mặc định rảnh. MVP có thể chọn giờ và poll thủ công trước.

**Biên bản họp AI (F3.11):** Owner/Leader gắn link Google Meet vào lịch đã xác nhận (F3.10). Trước khi ghi âm, phiên âm hoặc gửi nội dung sang AI, thông báo mục đích và lấy sự đồng ý của người tham gia. Nếu có quyền, người tổ chức bật phiên âm hoặc ghi bản họp trong Meet. Google Meet hỗ trợ tạo transcript độc lập với bản ghi. [Tài liệu Google Meet](https://developers.google.com/workspace/meet/api/guides/artifacts)

- **P1:** Sau cuộc họp, Owner/Leader dán transcript hoặc ghi chú. Backend kiểm tra quyền và trả bản nháp gồm **chủ đề thảo luận, vấn đề còn mở, quyết định đã chốt, việc cần làm**. Người phụ trách sửa và xác nhận trước khi thành viên dự án xem được. Nếu chưa chốt người phụ trách hoặc hạn, để trống và ghi chưa xác định. Có thể soạn biên bản tay khi không có transcript hoặc AI lỗi. Việc tạo task từ biên bản cần thao tác xác nhận riêng.
- **P2:** Thử nhập transcript qua Meet API khi cấu hình Workspace và quyền OAuth cho phép. Nếu chỉ có bản ghi được phép sử dụng, thử chuyển âm thanh thành văn bản ở backend rồi đưa vào cùng luồng duyệt. Chỉ mở sau khi kiểm tra tiếng Việt, quyền, quota và cơ chế xóa tệp tạm. Mặc định chỉ lưu biên bản đã duyệt trong UniFlow. Ghi âm diễn ra trong Meet với quyền của người tổ chức. [Schema đề xuất](docs/schema/projects-and-tasks.md#biên-bản-họp-f311--đề-xuất) · [API đề xuất](docs/api/README.md#tv3-meeting-minutes--proposed)

**Kanban và review:** `status` độc lập với `overdue`; task chưa Done và `dueAt < now` thì quá hạn. Blocked dùng reason/comment thay SOS. Review: thành viên nộp file/link → Review → người có quyền duyệt → Done; yêu cầu sửa → In Progress, lưu nhận xét và phiên bản. `completedAt` set theo server timestamp khi Done, lưu lịch sử khi mở lại; không cho thành viên tự nâng quyền. Nếu review chưa làm, P0 cho cập nhật trạng thái có quyền rõ.

**Tiến độ:**

```text
progress = doneTaskCount / activeTaskCount * 100
milestoneProgress = doneTasksInMilestone / activeTasksInMilestone * 100
isOverdue = status != DONE && dueAt != null && dueAt < now
isLateCompletion = completedAt > dueAt
```

Khi chưa có task, hiển thị chưa có dữ liệu thay chia cho 0. Tính số task đã hủy ngoài mẫu số theo quy ước chung. `dueAt` thay đổi phải log lịch sử; nếu cần báo cáo đúng hạn so với hạn gốc thì lưu originalDueAt. Không dùng số task, thời gian online hoặc giờ estimate để kết luận đóng góp cá nhân.

**Rule-based risk:** ví dụ task quá hạn, task Blocked, milestone gần hạn còn nhiều task, task chưa giao người, tổng estimated hours vượt giờ còn khả dụng đã khai báo. Hiện lý do/rule, không dự đoán ngày hoàn thành chính xác. Report tổng hợp dữ liệu có mốc thời gian, CSV trước PDF; activity feed là log tích hợp vào workspace, không màn hình xã hội riêng.

**Final Submission Checklist:** nhập yêu cầu từ đề bài hoặc thủ công; gắn deliverable với task/file, check quy tắc tên file và xác nhận đã nộp. Không tự nộp Moodle hoặc khẳng định giảng viên đã nhận.

### 5.4. Tích hợp và nghiệm thu

- TV1 cung cấp lịch rảnh khi có đồng ý và hiển thị deadline/lịch họp đã xác nhận. TV2 cung cấp upload/read file. TV5 chỉ lấy dữ liệu dự án người dùng được phép đưa vào Portfolio và do họ xác nhận. TV4 cung cấp courseId liên kết đồ án.
- P0 test tạo dự án, 2 tài khoản join, quyền khác nhau, task realtime, deadline/milestone, không cho user ngoài nhóm đọc dữ liệu. P1 test không có lịch rảnh chung, invite hết hạn, review bị từ chối, task quá hạn và batch tạo trùng.
- F3.11 kiểm tra Owner/Leader tạo và duyệt, thành viên chỉ đọc bản đã duyệt, tài khoản ngoài dự án bị từ chối, transcript thiếu quyết định không sinh quyết định giả, dữ liệu thiếu owner/deadline giữ trống, AI lỗi vẫn lưu được biên bản tay.
- Demo: tạo nhóm → giao task → cập nhật trên hai thiết bị → tiến độ đổi. Khi P1 sẵn sàng, mở Meet từ lịch họp → dán transcript tiếng Việt → sửa và duyệt biên bản → thành viên khác đọc.
- **Cân tải:** TV3 có nhiều nghiệp vụ nhất; ưu tiên bỏ chat realtime đầy đủ, giảm export PDF, timeline đơn giản. Backend invite/notification và FileRepository cần hỗ trợ dùng chung. Không thêm lại Presence, SOS, Pomodoro.

---

## 6. TV4 — Trương Lê Vũ Hoàng — Academic Performance & Graduation Planning

**Package:** `feature/performance`  
**Mục tiêu:** gộp nhóm A (kết quả/yêu cầu môn học) và B (lộ trình/tín chỉ/tốt nghiệp). Lưu kết quả từng môn và điểm rèn luyện nhiều học kỳ; tính mức GPA cần đạt cho bằng Giỏi/Xuất sắc. Đây là phân hệ mới thay `feature/collaboration`.

### 6.1. Phạm vi tính năng

| ID | Tính năng | Ưu tiên | Hướng xử lý |
|---|---|---|---|
| F4.01 | Curriculum Management | P0 | CRUD chương trình theo ngành/khóa; bắt buộc/tự chọn, tín chỉ |
| F4.02 | Curriculum Import | P1 | CSV template hoặc nhập tay, bỏ AI import trong MVP |
| F4.03 | Academic Roadmap | P0 | Môn theo kỳ, trạng thái planned/studying/passed/failed |
| F4.04 | Course Prerequisite Management | P1 | Đồ thị có hướng, phân biệt tiên quyết/học trước/song hành nếu hỗ trợ |
| F4.05 | Course Result Management | P0 | Lưu điểm từng môn, điểm chữ, tín chỉ, lần học, kết quả |
| F4.06 | Course Assessment Management | P0 | Điểm thành phần, tỷ trọng, yêu cầu bài tập/môn học |
| F4.07 | Syllabus Analyzer | Hoãn AI/P1 nhập tay | Người dùng nhập tỷ trọng/điều kiện từ đề cương |
| F4.08 | Target Course Score Calculator | P1 | Công thức tính điểm còn thiếu |
| F4.09 | GPA Tracking | P0 | GPA học kỳ, tích lũy, lịch sử |
| F4.10 | Graduation Goal Simulator | P0 | GPA trung bình cần đạt trên tín chỉ còn lại |
| F4.11 | Grade Scenario Simulation | P1 | What-if điểm từng môn, học lại/cải thiện theo quy chế |
| F4.12 | Conduct Score Management | P0 | Điểm rèn luyện tự đánh giá/chính thức, học kỳ, xếp loại |
| F4.13 | Activity Evidence Management | P1 | Hoạt động và file minh chứng, liên kết TV5 |
| F4.14 | Semester Registration Planner | P1 | Lập phương án đăng ký; tín chỉ, tiên quyết, trùng lịch |
| F4.15 | Graduation Progress Tracker | P0 | Tín chỉ đạt, nhóm môn còn thiếu, điều kiện khác chưa xác minh |
| F4.16 | Academic Performance Report | P1 | Biểu đồ GPA, điểm rèn luyện, kết quả theo kỳ |

### 6.2. Năm màn hình

| Màn hình | UI / nghiệp vụ | Dữ liệu / kết quả |
|---|---|---|
| 4.1 Academic Roadmap & Curriculum | Chọn ngành/khóa, danh sách môn/nhóm tín chỉ, import CSV, prerequisite | `curricula`, `curriculumCourses`, `semesters`, `courses` |
| 4.2 Course Results & Assessment | Điểm môn, điểm thành phần, tỷ trọng, lần học, mục tiêu điểm | `courseAttempts`, `assessmentItems`, `gradeRules` |
| 4.3 GPA & Graduation Goal Simulator | GPA kỳ/tích lũy, mục tiêu, điểm cần đạt, kịch bản từng môn | Tính từ kết quả; lưu `graduationGoals`/scenario tùy chọn |
| 4.4 Conduct Score & Evidence Management | Lịch sử rèn luyện, form tự đánh giá/chính thức, upload minh chứng | `conductRecords`, `activities`, `documents` |
| 4.5 Semester Planner & Graduation Progress | Môn dự kiến, kiểm tra điều kiện, tín chỉ còn thiếu, biểu đồ | `semesterPlans`, dữ liệu curriculum/result |

**Bộ mockup tham khảo dành cho TV4 — 5 màn hình Android chính**

![TV4 — Tổng hợp năm màn hình](uniflow-assets/tv4-overview.png)

*[Xem hình gốc](uniflow-assets/tv4-overview.png)*

**Link từng màn hình:**

- [4.1. Academic Roadmap & Curriculum](uniflow-assets/tv4-1.png)
- [4.2. Course Results & Assessment](uniflow-assets/tv4-2.png)
- [4.3. GPA & Graduation Goal Simulator](uniflow-assets/tv4-3.png)
- [4.4. Conduct Score & Evidence Management](uniflow-assets/tv4-4.png)
- [4.5. Semester Planner & Graduation Progress](uniflow-assets/tv4-5.png)

**Minh họa màn hình con: tính điểm mục tiêu từng môn (4.2)**

![Target Course Score Calculator](uniflow-assets/detail-grade-target.png)

*[Xem hình gốc](uniflow-assets/detail-grade-target.png)*

### 6.3. Hướng xử lý — không dùng Generative AI trong MVP

**Dữ liệu chuẩn:** phân biệt môn trong chương trình (`catalogCourseId`) và lần học của cá nhân (`courseId`/`attemptId`), mã môn có thể lặp theo kỳ. TV4 quản lý contract môn/học kỳ dùng chung. Lưu `credits`, `countsTowardGpa`, điểm số, điểm hệ 4/điểm chữ, trạng thái, ngày/kỳ, quy tắc quy đổi. Không tính hai lần môn học lại nếu quy chế chỉ lấy một kết quả. Không quy đổi hệ 10 sang hệ 4 bằng phép chia tùy tiện.

**Tính điểm thành phần:** tổng tỷ trọng phải hợp lệ. Điểm dự kiến = tổng `weight * score`. Điểm trung bình còn cần = `(target - accumulatedWeightedScore) / remainingWeight`; nếu không còn trọng số thì trả kết quả hiện có, nếu vượt thang điểm thì báo không khả thi. Tách điểm chưa có khỏi điểm 0; xét điều kiện điểm liệt nếu người dùng cấu hình.

**GPA:** `GPA = sum(credit_i * gradePoint_i) / sum(credit_i)` đối với các lần học đủ điều kiện tính GPA. Tổng tín chỉ tốt nghiệp và tín chỉ tính GPA có thể khác nhau.

**Graduation Goal Simulator:**

```text
requiredAverage = (targetGPA * totalGpaCredits - currentGPA * completedGpaCredits)
                  / remainingGpaCredits
remainingGpaCredits = totalGpaCredits - completedGpaCredits
```

Giả định điểm đã học giữ nguyên và các tín chỉ còn lại đều tính GPA. Nên dùng tổng quality points từ từng môn để giảm sai số làm tròn. Ví dụ minh họa: đã có 80/130 tín chỉ tính GPA, GPA 3.42, còn 50 tín chỉ → để đạt GPA 3.60 cần trung bình 3.888; để đạt GPA 3.20 cần 2.848. Kết quả > 4 thì không đạt mục tiêu chỉ với môn còn lại; nếu hết tín chỉ thì kiểm tra GPA hiện tại, không chia 0. Cho nhập điểm dự kiến từng môn và tính lại theo tín chỉ; không tự đổi lịch sử điểm chính thức.

Mục tiêu tham chiếu thang 4: Xuất sắc 3.60, Giỏi 3.20, Khá 2.50 theo khung quy chế đại học được thảo luận; không hardcode như áp dụng mọi trường/khóa. Cần kiểm tra quy chế HCMUS hiện hành, điều kiện học lại/hạ hạng, kỷ luật và yêu cầu tốt nghiệp trước khi tích hợp quy tắc. UI phải ghi **ước tính về GPA**, không xác nhận chắc chắn hạng bằng. Tín chỉ không tính GPA, học cải thiện và các trường hợp chuyển điểm cần cấu hình hoặc đánh dấu chưa hỗ trợ.

**Rèn luyện:** lưu theo kỳ, điểm tự đánh giá và điểm chính thức tách riêng, tiêu chí/xếp loại theo quy chế, minh chứng ảnh/PDF; tính trung bình theo phương pháp đã cấu hình. Không tự cộng vào GPA hoặc kết luận xếp hạng tốt nghiệp. TV5 liên kết một activity/evidence thay vì lưu trùng.

**Đăng ký học phần:** nhập môn dự kiến, kiểm tra tổng tín chỉ, điều kiện tiên quyết, trùng giờ (TV1). Đồ thị prerequisite dùng DFS phát hiện cycle; điều kiện phức tạp như OR, song hành, tín chỉ tối thiểu cần rule được cấu hình. Không tự đăng ký trên portal. Cảnh báo dữ liệu thiếu thì unknown, không kết luận đủ điều kiện.

*(Nếu việc tự động nhập đề cương/bảng điểm/chương trình bằng AI không giải quyết được, tham khảo CSV template, nhập từng môn/điểm thủ công hoặc danh mục mẫu đã kiểm tra, hoặc tìm phương án khác. Phần GPA, rèn luyện và kiểm tra tín chỉ không cần AI.)*

### 6.4. Tích hợp và nghiệm thu

- TV4 là owner nghiệp vụ `courses`, `semesters`, kết quả và quy chế; cung cấp repository/data contract cho TV1/2/3. TV5 chỉ đọc GPA/rèn luyện/tín chỉ do user cho phép để đối chiếu cơ hội; không gửi bảng điểm lên AI tự động.
- P0 test GPA theo tín chỉ khác nhau, điểm chưa có, rớt/học lại theo rule, 0 tín chỉ, mục tiêu vượt 4, không còn tín chỉ, CRUD điểm rèn luyện. Test nhập CSV sai/duplicate khi làm P1.
- Demo nhập kết quả nhiều kỳ → GPA/tiến độ tự cập nhật → mô phỏng hạng bằng → lưu điểm rèn luyện và minh chứng.

---
## 7. TV5 — Trần Tiến Đạt — Student Growth & Career Development

**Package:** `feature/career`  
**Mục tiêu:** kết hợp Career & Skill Roadmap với Student Opportunity & Campus Life. Sinh viên quản lý năng lực, theo dõi học bổng/cuộc thi/nghiên cứu/trao đổi/hoạt động/thực tập, chuẩn bị hồ sơ và lưu thành tích. Thay `feature/progress`; tiến độ đồ án đã chuyển sang TV3.

### 7.1. Phạm vi tính năng

| ID | Tính năng | Ưu tiên | Hướng xử lý |
|---|---|---|---|
| F5.01 | Career Explorer | P0 | Danh mục nghề nghiệp mẫu, có thể tự thêm vị trí |
| F5.02 | Career Goal Management | P0 | CRUD mục tiêu nghề nghiệp, thời hạn, trạng thái |
| F5.03 | Personal Skill Profile | P0 | Kỹ năng tự khai báo, mức độ và minh chứng |
| F5.04 | Job Description Analyzer | P0 thủ công/P2 AI | Lưu JD/link, nhập skill; tùy chọn tái sử dụng extraction |
| F5.05 | Skill Gap Analysis | P1 | Chuẩn hóa và đối chiếu tập skill, không AI |
| F5.06 | Personalized Career Roadmap | P1 | Roadmap mẫu và tùy chỉnh, không AI tạo tự do |
| F5.07 | Skill Progress Tracking | P1 | Checklist/mục tiêu, liên kết deadline TV1 |
| F5.08 | Student Opportunity Hub | P0 | Danh mục, tìm kiếm, lọc, lưu cơ hội, mở nguồn gốc |
| F5.09 | Automated Opportunity Collection | P1 PoC | RSS/HTML polling định kỳ 1–2 nguồn được phép, mở rộng P2 |
| F5.10 | Opportunity Import | P0 thủ công/P2 AI | URL/text/ảnh/PDF, nhập trường dữ liệu; tùy chọn dùng extraction chung |
| F5.11 | Opportunity Recommendation | P1 | Bộ lọc theo ngành, năm học, loại, sở thích, deadline |
| F5.12 | Eligibility Checker | P1 | So sánh dữ liệu điều kiện đã xác nhận với GPA/rèn luyện/tín chỉ/skill |
| F5.13 | Application Workspace | P0 | Checklist hồ sơ, file/link, deadline, lịch phỏng vấn |
| F5.14 | Application Tracking | P0 | Saved, Preparing, Applied, Interview, Accepted/Rejected, Withdrawn hoặc trạng thái tương ứng |
| F5.15 | Project Portfolio | P0 | Dự án cá nhân/đồ án, vai trò, mô tả, minh chứng, link GitHub |
| F5.16 | Certificate & Achievement Management | P0 | Chứng chỉ, giải thưởng, hoạt động, minh chứng, ngày cấp |
| F5.17 | Opportunity Contribution | P2 | Đóng góp thông báo, kiểm duyệt trước công khai |

### 7.2. Năm màn hình

| Màn hình | Thành phần UI / thao tác | Dữ liệu / kết quả |
|---|---|---|
| 5.1 Career Profile & Skill Gap Analysis | Career goal, skill profile, JD input, đối chiếu | `careerGoals`, `skills`, `jobDescriptions` |
| 5.2 Personalized Career Roadmap | Chọn roadmap mẫu, sửa thứ tự, checklist, deadline | `roadmaps`, `roadmapItems`; lịch TV1 |
| 5.3 Student Opportunity Hub | Feed, search, category, bookmark, chi tiết/link nguồn, import | `opportunities`, `opportunitySources`, `savedOpportunities` |
| 5.4 Eligibility & Application Workspace | Điều kiện, trạng thái đáp ứng/thiếu/chưa biết, checklist, hồ sơ, trạng thái | `applications`, `requirements`, metadata file |
| 5.5 Portfolio & Achievements | Dự án, chứng chỉ, giải thưởng, hoạt động, minh chứng | `portfolioItems`, `certificates`, `activities` |

**Bộ mockup tham khảo dành cho TV5 — 5 màn hình Android chính**

![TV5 — Tổng hợp năm màn hình](uniflow-assets/tv5-overview.png)

*[Xem hình gốc](uniflow-assets/tv5-overview.png)*

**Link từng màn hình:**

- [5.1. Career Profile & Skill Gap Analysis](uniflow-assets/tv5-1.png)
- [5.2. Personalized Career Roadmap](uniflow-assets/tv5-2.png)
- [5.3. Student Opportunity Hub](uniflow-assets/tv5-3.png)
- [5.4. Eligibility & Application Workspace](uniflow-assets/tv5-4.png)
- [5.5. Portfolio & Achievements](uniflow-assets/tv5-5.png)

**Ảnh reference Opportunity Hub từ cuộc trao đổi**

![Opportunity Hub — mẫu giao diện đã gửi](uniflow-assets/opportunity-reference.png)

*[Xem hình gốc](uniflow-assets/opportunity-reference.png)*

**Màn hình con: import cơ hội (5.3)**

![Import Opportunity](uniflow-assets/detail-opportunity-import.png)

*[Xem hình gốc](uniflow-assets/detail-opportunity-import.png)*

**Màn hình con: checklist hồ sơ (5.4)**

![Application Checklist](uniflow-assets/detail-application-checklist.png)

*[Xem hình gốc](uniflow-assets/detail-application-checklist.png)*

### 7.3. Career — xử lý không phụ thuộc AI

- Danh mục mẫu: AI Engineer, Cloud Engineer, Software Engineer, Business Analyst, Data Analyst, Cybersecurity và các vị trí người dùng tự tạo. Không coi danh mục mẫu là chuẩn tuyển dụng cập nhật. Mỗi role có skill ID, tên, yêu cầu/mức độ, tài nguyên/link tùy chọn, thứ tự học; user chỉnh sửa.
- Skill profile: user tự xác nhận kỹ năng, mức độ, liên kết môn đã học, task/dự án, chứng chỉ. Không mặc định đã thành thạo kỹ năng chỉ vì có điểm môn học. Portfolio chỉ đưa nội dung người dùng có quyền và đồng ý công khai; mặc định riêng tư.
- Skill gap: chuẩn hóa tên skill/alias (ví dụ `js`/`javascript`), tách yêu cầu bắt buộc/ưu tiên. So sánh kỹ năng yêu cầu với hồ sơ; nếu thiếu mức độ hoặc minh chứng thì unknown/cần bổ sung. `matchRate = matchedRequiredSkills / totalRequiredSkills` khi mẫu số > 0; ghi rõ đây là độ khớp danh sách khai báo, không phải xác suất trúng tuyển.
- Roadmap: chọn template theo role, cho thêm/xóa/sửa mục và milestone, xác nhận prerequisite đơn giản, deadline và tiến độ. Ưu tiên kỹ năng thiếu theo yêu cầu user; liên kết lịch học tự chọn với TV1. Không để AI tự xây kế hoạch nhiều tháng hay bắt buộc AI cập nhật liên tục.
- JD: lưu link, nội dung, công ty, vị trí, ngày lưu; user nhập danh sách kỹ năng. *(Nếu AI trích xuất JD không giải quyết được, tham khảo nhập kỹ năng thủ công từ JD hoặc dùng từ điển/keyword matcher rồi cho xác nhận, hoặc tìm phương án khác.)*
- Application Tracker: theo dõi hồ sơ/ứng tuyển do user tự cập nhật; lịch phỏng vấn, deadline và checklist. Không tự tìm, gửi CV hay ứng tuyển; không xây job board/scraping LinkedIn. Portfolio có thể gợi ý mô tả theo task thực tế bằng template; AI viết CV/portfolio hoãn.

### 7.4. Student Opportunity — phạm vi dữ liệu thực tế

Các loại chính: Scholarship (học bổng), Competition (cuộc thi/Hackathon), Research (nghiên cứu), Exchange (trao đổi), Student Activity (workshop, tình nguyện, seminar), Internship (thực tập). MVP có thể bắt đầu từ học bổng và thông báo CNTT, không bắt buộc đủ tất cả loại từ nguồn tự động ngay ngày đầu.

| Nguồn ứng viên | Loại dữ liệu | Địa chỉ | Trạng thái |
|---|---|---|---|
| CTSV HCMUS | Học bổng, hoạt động, thông báo | https://ctsv.hcmus.edu.vn/category/hoc-bong | Ưu tiên PoC |
| Khoa CNTT HCMUS | Seminar, cuộc thi, nghiên cứu, tuyển dụng | https://www.fit.hcmus.edu.vn/ | Ưu tiên PoC |
| HCMUS | Sự kiện, chương trình | https://hcmus.edu.vn/ | Mở rộng |
| ĐHQG-HCM | Cơ hội liên trường | https://vnuhcm.edu.vn/ | Mở rộng |
| Đoàn–Hội, khoa, doanh nghiệp | Hoạt động, cuộc thi, thực tập | Kênh chính thức được phép | Mở rộng |
| Người dùng/admin | URL, nội dung, ảnh/PDF thông báo | Import thủ công | Fallback P0 |

Danh sách trên là nguồn ứng viên từ thảo luận; chưa xác nhận RSS/API, robots.txt, điều khoản sử dụng, HTML selector, quyền sao chép, hoặc chạy thử Node.js. Không ghi các học bổng năm 2026 như đang mở nếu chưa kiểm tra. Tôn trọng robots.txt, điều khoản, rate limit; ưu tiên API/RSS nếu có, không vượt đăng nhập/chặn truy cập, không thu thập danh sách sinh viên nhận học bổng hoặc dữ liệu cá nhân không cần thiết. Hiển thị tiêu đề, mô tả ngắn, nguồn/link và ngày cập nhật; không sao chép nguyên bài không có quyền.

### 7.5. Giải pháp thông báo đã được thành viên đề xuất

Ý tưởng gốc: kiểm tra `pubDate` của một/nhiều bài; nếu `pubDate > lastCheckedDate` thì xác định tin mới; cập nhật `lastCheckedDate` và link mới nhất để debug; gửi lên channel (mỗi server một channel).

**Áp dụng cho UniFlow:** polling + incremental synchronization, chuyển đích chính từ channel bên ngoài sang Firestore Opportunity Hub và FCM; nếu nhóm muốn tiếp tục Discord/channel nội bộ thì đó là adapter tùy chọn, không bắt buộc và không cần AI. Phân biệt FCM topic (người đăng ký nhận push), Android Notification Channel (cài đặt loại thông báo trên thiết bị), và channel của server chat bên ngoài.

```mermaid
flowchart TD
    A[RSS hoặc HTML công khai được phép] --> B[Cloud Scheduler / Scheduled Function]
    B --> C[Source adapter: title, link, pubDate]
    C --> D[Chuẩn hóa GUID hoặc URL, loại trùng]
    D --> E[Firestore: opportunities và sync state]
    E --> F[Android Opportunity Hub]
    E --> G[Outbox / Notification event]
    G --> H[FCM topic hoặc token phù hợp]
    G -. tùy chọn .-> I[Channel server ngoài]
```

**Tại sao không chỉ dựa pubDate?** Có bài cùng thời gian đăng, bài được cập nhật/gán ngày cũ, nguồn không có ngày, lỗi giữa lúc cập nhật mốc và ghi DB, hoặc hai lần job chạy chồng nhau. RSS cũng có thể thiếu `guid`/`pubDate`. Cần ID bài ổn định, mốc riêng từng nguồn và retry.

Ví dụ metadata nguồn (dữ liệu minh họa, không phải kết quả crawl):

```json
{
  "sourceId": "hcmus_ctsv_scholarship",
  "type": "HTML",
  "url": "https://ctsv.hcmus.edu.vn/category/hoc-bong",
  "defaultCategory": "SCHOLARSHIP",
  "enabled": true,
  "crawlIntervalHours": 12,
  "lastCheckedAt": null,
  "latestPublishedAt": null,
  "latestArticleUrl": null,
  "lastSuccessfulAt": null,
  "parserType": "HCMUS_CTSV",
  "etag": null,
  "lastModified": null
}
```

Ví dụ bản ghi cơ hội tối thiểu:

```json
{
  "id": "deterministic-id",
  "sourceId": "hcmus_ctsv_scholarship",
  "title": "Thông báo học bổng (ví dụ)",
  "category": "SCHOLARSHIP",
  "canonicalUrl": "https://example.com/notice",
  "publishedAt": null,
  "deadlineAt": null,
  "deadlineDate": null,
  "summary": "Mô tả ngắn",
  "verificationStatus": "PENDING_REVIEW",
  "sourceUpdatedAt": null,
  "contentHash": null
}
```

**Pseudocode triển khai:**

```text
for source in enabledSources:
    acquire short-lived lease for source (avoid overlapping runs)
    try:
        fetch feed/list with timeout, polite rate limit, conditional headers if supported
        parse recent items; normalize dates/time zone, title, link, category
        for item in recent items (do not skip solely because pubDate <= cursor):
            key = stable source GUID or normalized canonical URL
            upsert using deterministic ID / transaction
            if new and publishable: create durable notification event once
            if changed: update content/version, mark review if necessary
        after successful persistence: update latestPublishedAt, latestArticleUrl,
            lastSuccessfulAt, lastCheckedAt and HTTP metadata
    except error:
        log error; preserve successful cursor; retry with backoff
    finally:
        release lease

process pending notification events separately:
    send FCM to subscribed audience
    record result; retry failures (best-effort delivery, dedupe using eventId)
```

- Initial sync: lấy N bài gần đây có giới hạn để seed dữ liệu, tránh gửi hàng loạt thông báo cũ. Có thể chạy 06:00/18:00 theo Asia/Ho_Chi_Minh (đề xuất 2 lần/ngày); tần suất theo nguồn/chi phí.
- `lastCheckedAt` là thời điểm job kiểm tra, `latestPublishedAt` là mốc ngày đăng; không dùng lẫn. Quét một cửa sổ bài gần đây để nhận diện bài backdated/same timestamp. URL/GUID ổn định chống trùng trong cùng nguồn; nếu trùng xuyên nguồn, dùng title/organizer/deadline hoặc canonical URL để gợi ý merge, không tự gộp mơ hồ.
- Chỉ cập nhật cursor thành công sau khi lưu. Notification outbox giúp không mất bài khi FCM lỗi; FCM không đảm bảo exactly-once, client có thể dedupe bằng eventId. Nếu source có nhiều trang, giới hạn và ghi checkpoint; không tuyên bố đảm bảo thu thập toàn bộ.
- Ngày đăng/hạn đăng ký thiếu thì để `null`; nếu chỉ có ngày không có giờ thì giữ date-only, không bịa 23:59. Tính hết hạn theo độ chính xác và quy tắc nguồn; trường hợp không biết thì hiển thị chưa xác định. Lưu thời điểm kiểm tra gần nhất, link đăng ký đã kiểm chứng, phiên bản nội dung. Nếu deadline sửa, cập nhật và nhắc người đã lưu khi xác minh được.
- Phân loại từ danh mục nguồn (`SCHOLARSHIP`, `RESEARCH`...), không gọi Gemini cho toàn bộ bài. Dữ liệu đã review hoặc từ nguồn tin cậy đáp ứng policy mới được công khai; admin có thể sửa/xóa/ẩn và đánh dấu hết hạn.
- Công nghệ: `onSchedule` Firebase Functions + Cloud Scheduler, Node.js/TypeScript, RSS parser nếu có, Fetch/Axios + Cheerio cho HTML tĩnh, schema validation (Zod hoặc tương đương), Firestore, FCM. Mỗi nguồn một adapter. Không triển khai headless browser/crawler phức tạp trong MVP.

**Sơ đồ minh họa quy trình polling, lưu dữ liệu và gửi thông báo**

![Luồng polling và FCM thông báo cơ hội](uniflow-assets/flow-opportunity.png)

*[Xem hình gốc](uniflow-assets/flow-opportunity.png)*

### 7.6. Import, Eligibility và quản lý cơ hội

- **Fallback dữ liệu P0:** user dán URL, nội dung, ảnh hoặc PDF; form nhập tên, category, nguồn, ngày, deadline, điều kiện. Lưu cá nhân ngay nếu hợp lệ. Admin seed một danh mục nguồn chính thức có ngày kiểm tra. Không phụ thuộc crawler để demo.
- Android Share Intent có thể nhận text/link/ảnh do user chia sẻ; không cần tích hợp Facebook/Zalo API. Đóng góp công khai (P2) cần trạng thái `PRIVATE`, `PENDING_REVIEW`, `APPROVED` hoặc `REJECTED`; admin kiểm nguồn, URL, spam/lừa đảo, PII. Nếu backend nhận URL để fetch, giới hạn allowlist nguồn, chặn địa chỉ nội bộ, redirect nguy hiểm và file quá lớn (SSRF protection).
- AI import/đọc điều kiện chỉ tùy chọn on-demand dùng lại Information Extraction của TV1. Không yêu cầu pipeline AI riêng. *(Nếu AI không giải quyết được việc đọc poster/thông báo/điều kiện, tham khảo form nhập liệu, OCR + người dùng xác nhận, parser cho trường rõ ràng, hoặc tìm phương án khác.)*
- Eligibility: lưu điều kiện có cấu trúc do admin/user xác nhận, ví dụ `minGPA`, `scale`, `minConduct`, `yearIn`, `majorIn`, `requiredSkills`, `requiredCertificates`, `requiredDocuments`. Đối chiếu dữ liệu TV4/TV5 với đúng kỳ, thang điểm và thời hạn chứng chỉ. Ba trạng thái `MET`, `NOT_MET`, `UNKNOWN`; optional tách riêng. Điều kiện định tính (hoàn cảnh, bài luận...) để user tự kiểm. Không quy đổi học lực Khá sang GPA tùy tiện, không xác suất nhận học bổng. Hiện nguồn và yêu cầu chính thức để người dùng kiểm lại.
- Recommendation: lọc theo category, ngành, năm học, sở thích, trạng thái mở và điều kiện đã biết; sắp theo deadline/ngày đăng. Không dùng ML recommender hoặc AI tự tìm Internet trong MVP. Có thể hiện lý do gợi ý, không loại bỏ cơ hội có dữ liệu chưa rõ.
- Application: checklist giấy tờ, deadline, file/minh chứng hoặc tham chiếu; lưu trạng thái ứng tuyển, lịch phỏng vấn, kết quả. Không tự đăng ký/nộp hồ sơ. CCCD/thẻ sinh viên và tài liệu định danh không upload mặc định; nếu cần, user giữ cục bộ hoặc chỉ đánh dấu đã chuẩn bị. Lưu điểm rèn luyện/hoạt động liên kết TV4, thành tích liên kết Portfolio, không nhân bản file.
- Teammate/Research Matching, tìm đội Hackathon: ý tưởng mở rộng P2/ngoài MVP do cần cộng đồng và moderation; có thể dùng tính năng mời thành viên TV3 nếu đã biết đồng đội. Không xây mạng xã hội riêng.

### 7.7. PoC, tích hợp và nghiệm thu

1. Kiểm tra quyền truy cập và RSS/API/HTML của một nguồn CTSV; lấy danh sách bài thực tế nếu được phép.
2. Chạy adapter lấy title/link/pubDate, lưu Firestore, chống trùng khi chạy lại; xử lý cùng ngày/thiếu ngày.
3. Hiển thị danh sách Android, filter/bookmark, mở link gốc; sau đó thử scheduler và FCM. Nếu không được phép hoặc parser không ổn, giữ import/admin seed làm luồng chính, không cam kết crawling.
4. Tích hợp dữ liệu GPA/rèn luyện TV4 (user đồng ý), lịch/deadline TV1, file TV2, Portfolio từ TV3.
5. Test JD/skill gap thiếu dữ liệu, source lỗi/timeout, bài trùng, bài hết hạn, bài update, job chồng nhau, retry FCM, quyền hồ sơ riêng tư.
6. Demo P0: import thông báo có nguồn → lọc/lưu → checklist hồ sơ → đặt deadline → lưu thành tích. Demo crawler nếu PoC đạt. Career: chọn mục tiêu → nhập skill/JD → đối chiếu → tạo roadmap.

**Cân tải TV5:** ưu tiên opportunity feed/import và profile/portfolio cơ bản. Roadmap mẫu, eligibility và một nguồn crawler là P1; đa nguồn, AI import, moderation công khai nâng cao là P2. Không bắt một người vừa xây AI phức tạp, crawler Internet, social matching và job board.

---

## 8. Hệ thống và công nghệ dùng chung

### 8.1. Stack đề xuất

| Tầng | Công nghệ / quyết định |
|---|---|
| Android | Kotlin, Coroutines, Flow/StateFlow, MVVM + Repository |
| UI | Proposal ghi XML; HTML v2.1 ghi Compose. Tech Lead phải chốt một hướng trước khi code; cấu trúc bên dưới hỗ trợ cả hai. Không tự ý trộn framework |
| Auth | Firebase Authentication, email/password, Google Sign-In, forgot password, logout, profile |
| Database | Cloud Firestore, realtime listener cho dữ liệu cần đồng bộ |
| File | Cloud Storage for Firebase, metadata Firestore |
| Backend | Cloud Functions for Firebase (Node.js/TypeScript), không cần Express/VPS riêng chạy 24/7 |
| Scheduler | Cloud Scheduler + scheduled functions |
| AI | Một Gemini client/server-side, model chọn sau PoC |
| OCR | CameraX, ML Kit Text Recognition, SAF/Photo Picker |
| Web Upload | HTML/JS hoặc React tối giản, Firebase Hosting |
| Push | Firebase Cloud Messaging |
| Local | Firestore offline cache; Room nếu có nhu cầu local rõ ràng; DataStore cho preferences |
| Widget | Android App Widget / Glance nếu phù hợp với stack; P2 |
| Donation | VietQR, SePay webhook, P2 sau MVP |

### 8.2. Có cần xây backend riêng không?

Firebase là BaaS. Vẫn cần viết logic backend đáng tin cậy nhưng dùng Cloud Functions là đủ cho MVP. Không chuyển toàn bộ CRUD qua REST API hoặc tự xây file server nếu SDK và Security Rules giải quyết được.

```mermaid
flowchart LR
    A[Android / Kotlin] --> Auth[Firebase Auth]
    W[Web Upload / Hosting] --> Auth
    A --> DB[Firestore SDK + Rules]
    W --> DB
    A --> ST[Storage SDK + Rules]
    W --> ST
    A --> CF[Callable Cloud Functions]
    CF --> DB
    CF --> ST
    CF --> AI[Gemini API]
    S[Cloud Scheduler] --> CF
    CF --> Feed[RSS / nguồn HTML được phép]
    CF --> FCM[Firebase Cloud Messaging]
    FCM --> A
    P[SePay webhook - P2] --> CF
```

| Client có thể xử lý trực tiếp qua Firebase SDK/rules | Backend Functions nên xử lý |
|---|---|
| Đăng nhập, CRUD dữ liệu cá nhân, đọc feed công khai, upload/download file, query task theo quyền | AI, crawler, FCM, admin/moderation, webhook, quota, invite/role thay đổi cần transaction, cleanup file/metadata |
| Tính GPA, phát hiện trùng lịch, dựng kế hoạch cá nhân, thống kê UI | Nghiệp vụ cần xác minh quyền/consistency hoặc không tin dữ liệu client (payment, membership, public publish) |

Cloud Functions Admin SDK có thể bỏ qua Security Rules; phải tự kiểm tra auth, project membership, role và owner ở mỗi endpoint. App Check hỗ trợ hạn chế lạm dụng, không thay Authentication/authorization. Không tin `ownerUid`/`role` do client gửi. Timestamps quan trọng dùng server timestamp. Callable functions trả lỗi có mã, không lộ stack trace hoặc secrets.

**Sơ đồ kiến trúc Firebase tổng quan**

![Kiến trúc Firebase serverless và phân chia lưu trữ](uniflow-assets/flow-firebase.png)

*[Xem hình gốc](uniflow-assets/flow-firebase.png)*

### 8.3. Hệ thống Auth và Profile

- Register, Login, Google Sign-In (Credential Manager nếu phù hợp), Logout, Forgot Password, User Profile, onboarding tùy chọn. Dữ liệu hồ sơ gồm tên, ảnh, trường, ngành, khóa, timezone, preferences; giới hạn thông tin không cần thiết.
- TV1/Tech Lead điều phối Auth theo bản kế hoạch gốc. Không dùng Google Drive OAuth scope; Google Login chỉ xác thực. Đồng bộ web/mobile phải dùng cùng Firebase project và tài khoản/UID; nếu email/password và Google tạo hai tài khoản, xử lý link account theo luồng Firebase an toàn.
- Quyền hệ thống: user, moderator/admin (server-managed claims hoặc cơ chế được bảo vệ); quyền project là membership/role riêng, không nhầm với admin toàn hệ thống.

### 8.4. Notification Center & Reminder Engine

- Trung tâm thông báo: list, unread/read, mark all read, xóa/ẩn, deep link đến màn hình có quyền. Loại: lịch học, thi, deadline, lịch ôn, invite/task/review/meeting, cơ hội mới/đổi deadline, hồ sơ/phỏng vấn; payment thành công nếu triển khai.
- Kênh Android đề xuất: `academic_reminders`, `project_tasks`, `project_meetings`, `student_opportunities`, `application_reminders`, `support_payments` (tùy chọn). Bỏ `sos_alerts`, presence/focus; không bắt buộc `team_chat` riêng.
- FCM cho sự kiện server; topic chỉ cho thông tin công khai, dữ liệu dự án/cá nhân gửi theo token user có quyền. Không đặt nội dung điểm số/hồ sơ nhạy cảm vào push lock screen mặc định. Lưu unread state trong Firestore; push có thể mất/trùng, không phải source of truth.
- Reminder cá nhân dùng local scheduler, định danh ổn định theo event/offset; kiểm tra quyền Android 13+ và policy exact alarms, reschedule khi dữ liệu đổi. WorkManager không bảo đảm nhắc chính xác từng giây; AlarmManager chỉ khi hợp lệ và được cấp quyền.
- Cài đặt thời gian nhắc 24h/1h hoặc 30 phút trước ca học là default đề xuất, user chỉnh. Không đảm bảo lock-screen widget trên mọi thiết bị; chỉ home widget nếu có thời gian, lock screen theo hệ điều hành và cài đặt user.

### 8.5. Buy Me a Coffee — giữ nhưng sau MVP

Tính năng tự nguyện ủng hộ để hỗ trợ chi phí vận hành, không cam kết miễn phí vĩnh viễn. Không khóa chức năng cốt lõi sau thanh toán. Đề xuất 5 màn hình bổ sung theo HTML gốc: Support, Coffee QR, Payment Status, Supporter Wall (kèm lịch sử), Admin Support Management; không tính vào 25 màn hình.

- User chọn số tiền/lời nhắn, đồng ý hoặc không công khai tên → backend tạo `supportIntent` và mã duy nhất `UFCF-...` → VietQR chứa tài khoản nhận, số tiền, mã tham chiếu → SePay webhook → kiểm tra giao dịch → cập nhật trạng thái → thông báo.
- Không xác định giao dịch ủng hộ chỉ theo số tiền. Phải match mã tham chiếu chính xác, tài khoản nhận, chiều tiền vào, số tiền và intent phù hợp; giao dịch cá nhân không liên quan bỏ qua/không công khai. Đúng mã sai tiền hoặc tiền đến muộn thì `CHECKING` để đối soát; không tự đánh dấu PAID. Không giả định tiền đến sau expiry bị mất.
- Trạng thái: PENDING, PAID, EXPIRED, CHECKING; client không có quyền tự ghi PAID. Idempotency theo ID giao dịch SePay và transaction; mã unique được tạo server-side. Xác minh webhook theo phương thức xác thực **chính thức được cấu hình và kiểm thử** của SePay (HMAC nếu tích hợp thực tế hỗ trợ/cấu hình); không hardcode một header/thuật toán chưa xác minh. Dùng secret riêng, retry và log không chứa thông tin ngân hàng nhạy cảm.
- Collection `supportIntents` và `bankTransactions` (admin-only); supporter wall chỉ hiển thị người opt-in, không lộ số tài khoản. Test mode/giả lập hợp lệ trước giao dịch thật. Nếu chưa có thời gian, chỉ giữ ý tưởng P2 và không triển khai webhook.

### 8.6. Chi phí, môi trường và bảo mật

Cloud Storage for Firebase hiện yêu cầu Blaze (từ 03/02/2026 theo tài liệu Firebase); deploy Functions và chạy dịch vụ cloud cũng cần cấu hình billing phù hợp. Blaze là pay-as-you-go; không phải phí thuê bao cố định, và có thể phát sinh phí. Không mặc định mọi vùng bucket có cùng hạn mức free. Gemini tính phí/quota riêng theo model/tier. Nguồn chính thức ở mục 13.

- Một dự án Firebase cho nhóm/dev, tách prod hoặc emulator khi có thể; tài khoản billing do nhóm thống nhất người chịu trách nhiệm. Không cấp Owner cho tất cả nếu không cần.
- Cài budget alerts, quotas/AI per-user rate limit, maxInstances/timeout, giới hạn kích thước và số file, phân trang/cache, tránh listener vô hạn; budget alert không tự chặn phát sinh chi phí. Không tự động gửi toàn bộ tài liệu lên AI. Không log file content, token, bảng điểm, secret.
- Ước lượng minh họa: 20 người × 15 file × 4 MB = 1.2 GB dung lượng file gốc (chưa gồm phiên bản, tải xuống, metadata, API). Dung lượng đề xuất mỗi tài khoản phải chốt sau PoC; giới hạn AI 10 MB/50 trang khác với giới hạn lưu trữ.
- Nếu không được dùng Blaze, cần quyết định lại stack: object storage thay thế (ví dụ Supabase Storage sau khi kiểm tra chi phí/quyền tích hợp) và môi trường backend/scheduler phù hợp, hoặc demo qua emulator/manual import. Không tự động chuyển dịch vụ khi chưa thống nhất.

---

## 9. File storage và Web Upload

### 9.1. Phân chia lưu trữ và quyền sở hữu

- **Firestore:** metadata, quan hệ course/project, status, access control, timestamps. Giới hạn kích thước document; không lưu file binary/Base64.
- **Cloud Storage:** bytes PDF, ảnh, văn bản, file Office và minh chứng. Lưu `storagePath` thay URL download công khai lâu dài. Chỉ dùng link chia sẻ có chủ đích, không cấp public read cho file cá nhân.
- **Android cache:** tải file vào app-private cache để đọc; hạn chế giữ bản sao nhạy cảm, dọn cache khi logout/đổi tài khoản. Storage Access Framework chọn file từ thiết bị; không cần quyền đọc toàn bộ ổ đĩa. PDF viewer dùng file tải cục bộ; Office mở qua app hỗ trợ với FileProvider/URI permission khi cần.

```text
Storage bucket/
  users/{uid}/documents/{documentId}/original.pdf
  users/{uid}/certificates/{documentId}/...
  users/{uid}/conduct-evidence/{documentId}/...
  users/{uid}/portfolio/{documentId}/...
  projects/{projectId}/resources/{documentId}/...
  projects/{projectId}/submissions/{submissionId}/{versionId}/...
```

Metadata đề xuất:

```json
{
  "documentId": "doc_001",
  "ownerUid": "uid_123",
  "courseId": "course_001",
  "projectId": null,
  "fileName": "Chapter_04.pdf",
  "storagePath": "users/uid_123/documents/doc_001/original.pdf",
  "mimeType": "application/pdf",
  "sizeBytes": 4404019,
  "visibility": "PRIVATE",
  "status": "READY",
  "version": 1
}
```

### 9.2. Upload trực tiếp — Android và laptop

1. Đăng nhập Firebase Auth, chọn môn hoặc dự án có quyền.
2. Sinh documentId; kiểm tra tên/MIME/kích thước; tạo metadata PENDING theo contract chung.
3. Android dùng `putFile(uri)` hoặc SDK phù hợp; web dùng `uploadBytesResumable`. Hiển thị progress/cancel/retry.
4. Khi upload thành công, xác minh trạng thái/metadata và chuyển READY (client/rules chặt hoặc function xác minh server tùy mức triển khai). Chỉ hiển thị READY trong thư viện chính. Không tin MIME do client khai báo khi backend phân tích; kiểm signature/size thực tế.
5. Firestore listener/query đồng bộ với thiết bị cùng UID. Tải file qua SDK theo quyền.
6. Upload lỗi giữ FAILED hoặc dọn PENDING; retry idempotent. Storage và Firestore không có transaction chung, cần cleanup orphan file/metadata bằng job hoặc thao tác đối soát. Xóa file và metadata phải có trạng thái DELETING/retry; không xóa file khi còn reference hợp lệ nếu có cơ chế dùng chung.

Web Upload chỉ cần login/logout, chọn môn, kéo thả file, tiến độ, thông báo thành công/lỗi và danh sách file đã upload; không cần full web app. Firebase Hosting phục vụ web tĩnh; Firebase SDK dùng cùng project. Web có rules giống Android, không nhúng Gemini/SePay secret.

**Ảnh reference Web Upload — TV2 Huỳnh Vĩnh An**

![UniFlow Web Upload — giao diện mẫu đã gửi](uniflow-assets/web-upload-reference.png)

*[Xem hình gốc](uniflow-assets/web-upload-reference.png)*

Giao diện này là yêu cầu tham khảo cho trang web upload laptop F2.04 (P0), không phải một màn hình Android trong 25 màn hình chính. Các chức năng yêu cầu đã nêu ở trên; không cần xây đầy đủ UniFlow trên web.

**Minh họa đồng bộ laptop → Android**

![Luồng tải tài liệu từ laptop lên Firebase và đọc trên Android](uniflow-assets/flow-upload.png)

*[Xem hình gốc](uniflow-assets/flow-upload.png)*

### 9.3. Kiểm soát quyền

- File cá nhân: chỉ owner UID đọc/ghi; file dự án: chỉ thành viên có quyền, upload/delete theo role và ownership. Dùng Storage Rules đối chiếu membership Firestore khi phù hợp và test chi phí; không dựa trên việc biết URL. Không cho client thay owner/projectId tùy ý.
- Metadata Firestore và Storage path thống nhất; rules giới hạn đường dẫn, dung lượng, content type, trường bất biến; backend xác thực lại trước AI và kiểm quyền kể cả khi dùng Admin SDK.
- Không cấp quyền toàn bucket, không dùng rules `allow read, write: if true` khi deploy. Tách dữ liệu public opportunities khỏi bảng điểm, hồ sơ, token, giao dịch riêng tư.
- Tài liệu có thể được chia sẻ sang nhiều phân hệ bằng reference `documentId` thay vì nhân bản bytes; kiểm quyền từng lần truy cập. Chứng minh quyền bằng test tài khoản A/B và thành viên ngoài dự án.

### 9.4. Khi AI cần đọc file đã upload

Android gửi `documentId`, `operation`, `question` hoặc options → Cloud Function xác minh user/quyền → tải file trong giới hạn → gửi PDF/text qua Gemini API theo cách model hỗ trợ → validate output → trả preview → user lưu Firestore. Không gửi lại toàn bộ file từ điện thoại mỗi lần; không lưu binary trong Firestore hoặc công khai URL để AI tải. Nếu dùng Gemini Files API thì quản lý vòng đời file và xóa khi không cần, không coi đó là lưu trữ lâu dài. Nếu input vượt giới hạn, yêu cầu chọn chương/trang hoặc chuyển sang text ngắn.

---

**Minh họa luồng đọc file đã upload và gọi AI**

![Luồng xử lý file qua Cloud Functions và Gemini](uniflow-assets/flow-ai.png)

*[Xem hình gốc](uniflow-assets/flow-ai.png)*

## 10. Data contract và tích hợp

### 10.1. Quy tắc dữ liệu

Firestore là NoSQL; danh sách sau là **logical collections/ownership**, chưa phải schema triển khai cuối cùng. Tech Lead và các owner chốt path, subcollection, index và DTO trước khi code. Ví dụ có thể lưu dữ liệu cá nhân dưới `users/{uid}/...` và dữ liệu nhóm dưới `projects/{projectId}/...`; không nhân bản dữ liệu chỉ vì module khác nhau. Tất cả ID là string ổn định, thời điểm dùng Firestore Timestamp/UTC và timezone hiển thị, ngày không có giờ lưu date-only rõ ràng. `createdAt`, `updatedAt`, `ownerUid`, `schemaVersion` khi cần; enum thống nhất uppercase hoặc quy ước chung.

| Domain / logical collection | Owner | Consumers / mục đích |
|---|---|---|
| `users`, `userPreferences` | Core Auth/TV1 + Tech Lead | Mọi module |
| `semesters`, `curricula`, `curriculumCourses`, `courses`, `courseAttempts`, `assessmentItems`, `gradeRules`, `semesterPlans`, `graduationGoals` | TV4 | TV1/2/3 tham chiếu courseId; TV5 đọc kết quả khi được phép |
| `conductRecords`, `activities`, evidence references | TV4 (activity contract chung TV5) | TV5 eligibility/portfolio |
| `scheduleEvents`, `deadlines`, `studyPlans`, `studySessions` | TV1 | TV3 free/busy, TV5 lịch đăng ký, TV2 ôn tập |
| `documents`, `notes`, `summaries`, `quizSets`, `quizAttempts`, `flashcardSets`, `learningHistory` | TV2 | TV1/3/4/5 qua FileRepository và learning contract |
| `projects`, `projectMembers`, `invites`, `tasks`, `milestones`, `taskComments`, `submissions`, `deliverables`, `meetingPolls`, `meetings`, `meetingMinutes`, `activityLogs` | TV3 | TV1 lịch/deadline, TV5 portfolio. Biên bản dành riêng cho thành viên dự án |
| `careerGoals`, `skills`, `jobDescriptions`, `roadmaps`, `roadmapItems`, `portfolioItems`, `certificates` | TV5 | TV3 phân công tùy opt-in; TV1 lịch học kỹ năng |
| `opportunitySources`, `opportunities`, `opportunitySubmissions`, `savedOpportunities`, `applications`, `userOpportunityPreferences`, `crawlLogs` | TV5 | TV1 reminders; TV4/5 eligibility; admin kiểm duyệt |
| `notifications`, `deviceTokens`, `notificationOutbox` | Core notification/backend | Tất cả, theo quyền |
| `aiUsage`, `supportIntents`, `bankTransactions` | Backend/Core | Server-only write, client chỉ đọc dữ liệu được phép |

### 10.2. Contract giữa phân hệ

| Contract | Bên cung cấp | Bên sử dụng | Quy tắc |
|---|---|---|---|
| Course/semester lookup | TV4 | TV1, TV2, TV3 | Dùng courseId, không lấy tên môn làm khóa; môn học chung một nguồn |
| Schedule/free-busy | TV1 | TV3 | Chia sẻ có đồng ý, chỉ khoảng bận/rảnh cần thiết |
| Calendar event integration | TV1 | TV3, TV5 | Dùng sourceType/sourceId; cập nhật không tạo trùng, xóa liên kết đúng quyền |
| FileRepository | TV2 | TV3, TV4, TV5 | upload/get/download/delete theo DocumentRef và access context |
| Learning progress | TV2 | TV1 | Kết quả topic/attempt, không suy diễn năng lực |
| Project summary / task events | TV3 | TV1, TV5 | Chỉ dữ liệu user có quyền; Portfolio do user xác nhận |
| Academic eligibility snapshot | TV4 | TV5 | GPA đúng kỳ/thang, credits, conduct, thiếu dữ liệu = unknown; opt-in |
| Activity/evidence link | TV4 + TV5 | Hai module | Cùng activityId/documentId, không nhân bản file |
| Notification / deep link | Core | Tất cả | eventId, type, entityId, audience; kiểm quyền khi mở |
| AI extraction/client | Backend + TV1/TV2/TV3 | TV5 tùy chọn | Schema version, operation, auth, quota; fallback |

Ví dụ DTO minh họa (chốt lại sau thiết kế schema):

```kotlin
data class CourseRef(val courseId: String, val semesterId: String, val title: String)
data class DocumentRef(val documentId: String, val storagePath: String)
data class BusyInterval(val startEpochMs: Long, val endEpochMs: Long)
data class LinkedEventRef(val sourceType: String, val sourceId: String)
```

Không cho module import implementation/UI nội bộ của module khác; dùng interface/DTO public ở contract/core. Có fake repository để code song song trước khi backend/schema hoàn tất. Khi thay đổi contract, tạo PR được owner liên quan review, cập nhật version/migration/test. Firestore offline cache không thay thế việc xác thực write; trạng thái pending sync cần phân biệt với confirmed. Room nếu dùng là cache có policy đồng bộ rõ, tránh hai source of truth.

### 10.3. Cloud Functions contract đề xuất

| Function | Input chính | Xử lý / Output | Owner đề xuất |
|---|---|---|---|
| `extractInformation` | text hoặc documentId, mode | Validate → draft JSON; không tự lưu event | TV1 + backend |
| `documentAssistant` | documentId, mode, question | Answer/summary + source hints | TV2 + backend |
| `generateLearningContent` | documentId, mode, count | Quiz/flashcard draft | TV2 + backend |
| `analyzeAssignment` | documentId/text, deadline context | Requirements/tasks draft | TV3 + backend |
| `draftMeetingMinutes` / `publishMeetingMinutes` (đề xuất) | projectId, meetingId, transcript hoặc biên bản đã duyệt | Bản nháp AI / bản đã công bố cho thành viên | TV3 + backend |
| `createInvite` / `respondInvite` | projectId, invite/requestId | Xác minh role/transaction | TV3 |
| `syncOpportunities` | scheduler/source config | Fetch/upsert/outbox | TV5 |
| `dispatchNotifications` | eventId / trigger | Gửi FCM theo audience | Core/backend |
| `cleanupDocuments` | scheduler hoặc documentId | Xử lý orphan/deleting | TV2/backend |
| `createSupportIntent` / `sepayWebhook` | amount/ref hoặc webhook | Server verify, idempotent payment | Backend owner (P2) |

Contract lỗi chung: `UNAUTHENTICATED`, `PERMISSION_DENIED`, `INVALID_ARGUMENT`, `NOT_FOUND`, `RESOURCE_EXHAUSTED`, `UNAVAILABLE` hoặc mã Firebase tương ứng; Android map ra thông báo dễ hiểu. Với mutation có thể retry, dùng requestId/idempotency key khi cần. Không trả secret hoặc chi tiết lỗi nội bộ.

---
## 11. Quy chuẩn source code và Git

### 11.1. Cấu trúc repository đề xuất

Giữ nguyên package ownership từ kế hoạch gốc đối với TV1–3; đổi `collaboration` → `performance`, `progress` → `career` sau khi thống nhất migration. Đây là layout mục tiêu, không giả định repo hiện tại đã có các module Gradle độc lập. Có thể dùng package trong một app module để giảm overhead.

```text
UniFlow/
├── android/
│   ├── app/                         # Entry point, root navigation, DI
│   ├── core/
│   │   ├── auth/
│   │   ├── common/                  # Result, error, validators, date/time
│   │   ├── contracts/               # DTO, public interfaces
│   │   ├── database/                # Firestore, optional Room
│   │   ├── storage/                 # Shared FileRepository contract
│   │   ├── notification/
│   │   ├── ai/                      # Callable function wrapper
│   │   └── designsystem/
│   └── feature/
│       ├── academic/                # Khoa
│       ├── learning/                # An
│       ├── project/                 # Nam
│       ├── performance/             # Hoàng
│       └── career/                  # Đạt
├── functions/
│   ├── src/
│   │   ├── core/                    # auth guards, validators, errors, config
│   │   ├── ai/
│   │   │   ├── geminiClient.ts
│   │   │   ├── extractInformation.ts
│   │   │   ├── documentAssistant.ts
│   │   │   ├── generateLearningContent.ts
│   │   │   └── analyzeAssignment.ts
│   │   ├── project/
│   │   ├── opportunity/
│   │   │   ├── crawlers/            # base, RSS, HCMUS-specific adapters
│   │   │   ├── fetchFeed.ts
│   │   │   ├── detectNewArticles.ts
│   │   │   └── syncOpportunities.ts
│   │   ├── storage/
│   │   ├── notification/
│   │   ├── payment/                 # P2
│   │   └── index.ts
│   ├── test/
│   └── package.json
├── web-upload/
├── docs/                            # ERD, use cases, contracts, setup, decisions
├── firestore.rules
├── firestore.indexes.json
├── storage.rules
├── firebase.json
├── .gitignore
└── README.md
```

### 11.2. Cấu trúc từng feature (áp dụng 5 thành viên)

```text
feature/<domain>/
├── ui/
│   ├── <screen>/
│   │   ├── <Name>Screen.kt          # Compose, nếu chọn Compose
│   │   ├── <Name>ViewModel.kt
│   │   ├── <Name>UiState.kt
│   │   └── <Name>UiEvent.kt
│   └── navigation/
├── domain/
│   ├── model/
│   ├── repository/                  # Interfaces nội bộ/public phù hợp
│   └── usecase/                     # Logic nghiệp vụ phức tạp, unit-testable
├── data/
│   ├── datasource/                  # Firebase/local SDK
│   ├── dto/
│   ├── mapper/
│   └── repository/                  # Implementations
└── tests/                           # Theo layout src/test, src/androidTest thực tế
```

Nếu dùng XML: thay `Screen.kt` bằng Fragment/Activity phù hợp, layout trong `res/layout`, ViewBinding và RecyclerView/ListAdapter nếu cần. Giữ cùng ViewModel/UiState/Repository; điều hướng theo Navigation Component tương ứng. Nếu Compose: stateless Composable nhận state và callback, collect state lifecycle-aware, root graph do Tech Lead ghép. Không dùng `Screen.kt` và XML đồng thời chỉ vì tài liệu liệt kê cả hai.

Luồng chuẩn: UI event → ViewModel → UseCase/Repository → DataSource/Firebase → domain result → UiState → UI. Không gọi Firestore, Room hoặc AI trực tiếp từ Composable/Fragment. Tính GPA, conflict, risk, eligibility bằng hàm thuần có unit test, không giấu trong UI.

**Mọi màn hình phải có:** Loading, Success, Empty, Error (kèm retry/action thích hợp); xử lý permission denied/offline, validation và loading riêng cho upload/AI. Không dùng màn hình static-only. Có accessibility cơ bản, font scale, contrast, keyboard, dark/light thống nhất, không hiển thị dữ liệu test như dữ liệu thật.

### 11.3. Quyền sở hữu file dùng chung

| File/package | Owner đề xuất | Quy tắc |
|---|---|---|
| `feature/academic`, `feature/learning`, `feature/project`, `feature/performance`, `feature/career` | TV1–5 tương ứng | Không sửa nội bộ module người khác nếu chưa thống nhất |
| MainActivity, RootNavGraph, DI root, Manifest | Tech Lead (nhóm chỉ định) | Các TV gửi route/permission/dependency request; Tech Lead tích hợp |
| Gradle, settings, version catalog, Firebase config | Tech Lead | Không tự thêm thư viện/chỉnh version chung |
| Design system/theme/common contracts | Tech Lead + owner nghiệp vụ | Thay đổi qua PR; thông báo consumer |
| Core Auth | TV1/Tech Lead điều phối | Theo kế hoạch cũ, cần xác nhận phân công cuối |
| Core Storage / Web Upload | TV2 chủ trì đề xuất | API dùng chung; TV3/4/5 góp test |
| Course/semester data contracts | TV4 chủ trì đề xuất | Các TV review trước khi đổi schema |
| AI client, callable base, secrets, functions index | Backend/Tech Lead do nhóm chỉ định | Mỗi owner viết handler nghiệp vụ của mình, không tự đổi client chung |
| Crawler và nguồn | TV5 | Không tự thay rules toàn app |
| Rules/indexes/notification/payment | Core/backend owner do nhóm chỉ định | Review ít nhất một owner liên quan; test emulator |

Không hiểu phân công trên là bổ nhiệm Tech Lead hoặc backend owner đã xác nhận; nhóm cần chọn người. 5 màn hình không có nghĩa khối lượng bằng nhau. TV3/TV5 có tải nghiệp vụ/backend lớn; chia sẻ hạ tầng và giảm P1/P2 nếu quá tải.

### 11.4. Git Flow và PR

- `main`: bản release ổn định. `develop`: tích hợp. Khóa cả hai nhánh nếu cấu hình GitHub hỗ trợ; không push trực tiếp. Mỗi màn hình/chức năng rẽ branch từ `develop`, ví dụ `feature/tv1-khoa-timetable`, `feature/tv2-nam-document-upload`, `feature/tv3-an-kanban`, `feature/tv4-hoang-gpa-simulator`, `feature/tv5-dat-opportunity-feed`.
- Commit theo Conventional Commits: `feat(academic): add timetable editor`, `feat(learning): implement file upload`, `fix(project): prevent duplicate invite`, `test(performance): verify weighted GPA`, `docs(core): update shared schema`.
- Đồng bộ `develop` vào branch của mình, xử lý conflict local, build/test rồi tạo PR lên `develop`. Ít nhất một thành viên khác review, owner file chung review khi ảnh hưởng. PR ghi mục tiêu, phạm vi, thay đổi schema/config, cách kiểm tra, kết quả và vấn đề còn lại. Với thay đổi UI, cập nhật màn hình, tính năng, SHA và kết quả trong mục của mình tại `docs/reports/pr-evidence/index.html`. Commit ảnh chụp app đang chạy trong `docs/reports/pr-evidence/images/tvN/` và dẫn link báo cáo trong PR. Mockup dùng để tham khảo thiết kế. [Hướng dẫn minh chứng](docs/development/PR_UI_EVIDENCE.md). Không force push nhánh dùng chung.

```bash
# Tạo nhánh mới
 git switch develop
 git pull --ff-only origin develop
 git switch -c feature/tv4-hoang-gpa-simulator
# Sau khi code/commit, trước PR
 git fetch origin
 git merge origin/develop
# Chạy tại thư mục Gradle root; Windows dùng gradlew.bat
 ./gradlew assembleDebug
 ./gradlew testDebugUnitTest
 git push -u origin feature/tv4-hoang-gpa-simulator
```

**Checklist trước merge (bắt buộc):**

- [ ] Build thành công, unit test liên quan pass, chạy emulator/máy thật không crash.
- [ ] Đúng package ownership; file chung có owner duyệt.
- [ ] Không commit API key Gemini, SePay secret, service account JSON, token, `.env`, `local.properties`, `.gradle/`, `build/`, file người dùng hoặc tài liệu có dữ liệu cá nhân.
- [ ] Không phá navigation/theme; màn hình có Loading/Success/Empty/Error.
- [ ] Không đổi schema/enum/ID/contract tùy tiện; rules và index cập nhật/test nếu cần.
- [ ] Kiểm tra permission, input validation, offline/error/fallback, privacy và cross-account.
- [ ] Không log tài liệu/điểm số/token; không phát sinh AI call ngoài ý muốn.
- [ ] README/setup hoặc tài liệu liên quan đã cập nhật. PR có cách kiểm tra, kết quả và mục minh chứng trong báo cáo chung nếu thay đổi UI.
- [ ] Ít nhất một người review; không merge khi CI/build lỗi.

**Conflict protocol:** không Accept All Ours/Theirs. Xác định file và owner, liên hệ người liên quan, ghép từng đoạn logic, kiểm tra cả hai feature, chạy build/test lại trước khi hoàn tất merge. Mục tiêu giảm conflict, không thể đảm bảo tuyệt đối không có conflict.

---

## 12. Kế hoạch, kiểm thử và nghiệm thu

### 12.1. Milestones cập nhật từ bản HTML gốc

Các tuần M0–M6 dưới đây là trình tự kế hoạch tham chiếu từ HTML v2.1, không phải ngày bắt đầu mới hay trạng thái hoàn thành đã xác minh. Điều chỉnh theo thời gian còn lại và code thực tế.

| Mốc | Nội dung | Đầu ra |
|---|---|---|
| M0 – Requirement & Architecture (tuần 1 trong kế hoạch gốc) | Chốt 25 màn hình, P0/P1/P2, UI XML/Compose, use cases, ERD/logical schema, contracts, branch ownership, Firebase project/billing | Skeleton + contract chung để phát triển song song |
| M1 – Core Application & Auth (tuần 2) | Auth, root navigation/theme, Firebase emulator/project, rules, notification skeleton, functions skeleton, fake repositories | App chạy và login được, test account |
| M2 – Personal Study & Documents (tuần 3–4) | TV1 lịch/deadline, TV2 library/upload/web, TV4 course/semester contract; PoC AI/OCR | TKB + file laptop/mobile; dữ liệu chung hoạt động |
| M3 – Project & Academic Performance (tuần 5–6) | TV3 team/Kanban/milestone/progress, TV4 kết quả/GPA/rèn luyện; TV5 career/opportunity data skeleton | P0 task realtime, GPA và tiến độ tín chỉ |
| M4 – Student Growth & Cross-module Integration (tuần 7–8) | TV5 profile/portfolio/feed/import, PoC crawler; TV1 exam planner, TV3 lịch họp và biên bản từ transcript, TV2 AI tùy PoC; FCM và liên kết dữ liệu | 5 phân hệ P0 liên thông, P1 chọn lọc |
| M5 – System Integration (tuần 9) | Rules, quota, lỗi file, notifications, báo cáo cơ bản; widget/SePay chỉ nếu P0 ổn | Build tích hợp và test quyền |
| M6 – QA, Polish & Final Presentation (tuần 10) | Kiểm thử 25 màn hình, ngoại lệ, dữ liệu demo rõ nhãn, README, APK, báo cáo/slide | Release ứng dụng và demo hoàn chỉnh |

### 12.2. Checkpoint 28/11/2026 (từ kế hoạch gốc)

Bản HTML ghi báo cáo tiến độ và demo bắt buộc cả 5 thành viên vào **28/11/2026**. Mỗi người 5–10 phút: demo thực tế những gì đã làm, báo cáo mức hoàn thành trên 5 màn hình và kế hoạch tiếp theo. Không giả định đã hoàn thành gì; với thay đổi phạm vi, nêu rõ tính năng cũ được giữ/chuyển/bỏ, phần có thể tái sử dụng và phần chưa làm. Nếu lịch đã đổi thì nhóm cập nhật theo thông báo chính thức.

Mẫu báo cáo từng TV:

```text
TV / feature:
5 màn hình phụ trách:
P0 đã hoàn thành / đang làm / chưa làm:
Demo thực tế (branch/build):
PoC AI hoặc crawler (nếu phụ trách):
Vấn đề và dependency đang thiếu:
Phương án fallback:
Kế hoạch tiếp theo và owner hỗ trợ:
```

### 12.3. Ma trận nghiệm thu MVP

| Kịch bản | Owner chính | Điều kiện đạt |
|---|---|---|
| Login, logout, user khác không đọc dữ liệu riêng | Core/TV1 | Auth hoạt động, rules deny đúng |
| Tạo môn và học kỳ, lịch, deadline | TV4 + TV1 | Dùng chung courseId, Calendar/Dashboard cập nhật |
| Upload từ laptop, đọc bằng Android | TV2 | Cùng UID thấy file, khác UID bị chặn; có progress/error |
| Lưu ghi chú, làm quiz/thẻ thủ công | TV2 | App vẫn dùng được khi AI lỗi; P1 chỉ demo AI đã test |
| Hai tài khoản cùng làm dự án | TV3 | Join đúng quyền, task realtime, progress đúng, overdue độc lập status |
| GPA, mục tiêu Giỏi/Xuất sắc, rèn luyện | TV4 | Công thức đúng và nêu giả định, lưu lịch sử |
| Career profile, import cơ hội, checklist | TV5 | Lưu/đọc, mở nguồn gốc, deadline, portfolio; không phụ thuộc crawler |
| Polling thông báo (P1) | TV5/backend | Nguồn được phép, không tạo trùng khi chạy lại, lưu cursor sau thành công |
| Exam planner / meeting scheduler (P1) | TV1/TV3 | Không trùng lịch; báo thiếu slot/unknown, xác nhận trước lưu |
| Biên bản họp (P1) | TV3 | Transcript tiếng Việt → bản nháp → người có quyền duyệt → thành viên đọc. AI lỗi vẫn soạn tay |
| AI draft (P1) | TV1/2/3 | Có validate, preview, sửa tay, quota/fallback |
| Donation (P2) | Backend | Sandbox/giả lập, mã duy nhất, webhook verified/idempotent, không lộ PII |

### 12.4. Kiểm thử hệ thống bắt buộc

- Unit test cho các hàm tính GPA, mục tiêu, tín chỉ, conflict interval, free-slot, progress/risk, eligibility, normalization/dedup; fixture kết quả biết trước.
- Integration test Firebase Emulator Suite cho rules, query, quyền user/project/admin và mutation. Test upload PENDING/FAILED/READY, orphan, file sai MIME và retry; test AI mock trước live API.
- UI test hoặc checklist manual cho 25 màn hình, 4 UI states, back navigation, rotate/lifecycle, font scale, offline/mạng chậm, API timeout và quyền bị từ chối.
- Test dữ liệu tiếng Việt/Unicode, timezone, deadline chỉ có ngày, cùng timestamp, trường null, cập nhật dữ liệu nhiều thiết bị, listener cleanup, duplicate action.
- Demo dữ liệu minh họa ghi rõ; không dùng bảng điểm, hồ sơ, giao dịch thật của người khác. Không tự cam kết kết quả AI/crawler/chi phí trước khi đo.
- README ghi hướng dẫn build, Firebase setup, emulator, web/functions deploy (owner), cấu hình local/secret bằng placeholder, cách chạy test và phạm vi đã hoàn thành.

### 12.5. Ánh xạ kiến thức môn học

Tham chiếu các chủ đề từ kế hoạch HTML: Kotlin/OOP/Coroutines; Android lifecycle, MVVM/ViewModel; controls/resources/preferences; list-based UI và JSON/XML; Compose nếu nhóm chọn; Room/SQLite khi có use case local; Webservices, Firebase Auth/Firestore/FCM. Không khẳng định mọi nội dung đều đã triển khai hoặc bắt buộc dùng cả XML lẫn Compose.

---

## 13. Thay đổi, quyết định còn mở và tài liệu tham khảo

### 13.1. Changelog so với proposal và HTML cũ

| Nội dung | Baseline mới |
|---|---|
| Google Drive Integration / OAuth Drive | Bỏ; Cloud Storage + Web Upload; Google Sign-In vẫn giữ |
| Team Collaboration & Focus và Team Progress & Tracking | Hợp nhất vào Project & Team Management |
| Presence, SOS, Group Focus/Pomodoro, Group Study Room | Bỏ hoàn toàn; Blocked/comment và họp nhóm thay thế đúng nhu cầu |
| Team chat realtime đầy đủ | Bình luận theo task và biên bản họp. F3.11 thêm bản nháp AI từ transcript ở P1 và thử tự động nhập/phiên âm ở P2 |
| Team Calendar / Quick Poll | C03 Smart Meeting Scheduler, tìm giao lịch rảnh, vote và mở link Meet đã gắn |
| Smart Schedule | C05 Exam Preparation Planner, thuật toán không AI |
| AI planner/allocation/risk nhiều bước | Một Assignment Analyzer bản nháp, rule-based phân công/risk |
| RAG đa tài liệu/vector database | Bỏ MVP; hỏi đáp/tóm tắt một tài liệu hoặc fallback thủ công |
| Nhóm vấn đề A + B | Một phân hệ Academic Performance & Graduation Planning |
| GPA/hạng bằng/tín chỉ/rèn luyện | Lưu từng môn, mô phỏng, lưu điểm và minh chứng từng kỳ |
| Career Roadmap + Student Opportunity | Một phân hệ Student Growth & Career Development |
| AI thu thập/đề xuất cơ hội hàng loạt | RSS/HTML polling, lọc theo rule, import thủ công; AI on-demand tùy chọn |
| Backend Node.js server riêng | Firebase Cloud Functions TypeScript; SDK cho CRUD/upload |
| Buy Me a Coffee | Giữ P2, SePay/VietQR, xác minh webhook server-side |
| Widget lock screen | Hoãn/thiết bị hỗ trợ; không cam kết tương thích mọi máy |
| Các ý tưởng case khác | Missed class/attendance, cross-project workload, campus matching, AI CV, crawler đa nguồn không phải phân hệ độc lập; hoãn hoặc tích hợp nhỏ nếu còn thời gian |

### 13.2. Các quyết định cần nhóm xác nhận trước khi code/deploy

| Vấn đề | Trạng thái / việc cần làm |
|---|---|
| XML hay Compose | Hai tài liệu cũ mâu thuẫn. Chốt một stack; hướng dẫn giữ cả phương án tương thích, chưa tự quyết thay nhóm |
| Firebase Blaze | Chọn billing owner, region, budget, quota; xác nhận chi phí và fallback nếu không bật được |
| Model Gemini | Chạy PoC trên dữ liệu thật đã loại PII, chọn model hỗ trợ file/structured output; không khóa tên model khi chưa test |
| Crawler | Kiểm RSS/API, quyền/robots.txt, selector và test trên môi trường deploy; fallback manual/import là P0 |
| Quy chế học vụ | Xác minh quy chế HCMUS và khóa tuyển sinh, điểm chữ/học lại/điểm rèn luyện/hạ hạng tốt nghiệp |
| Data contract và rules | Chốt path/DTO/index/ownership; kiểm quyền trước tích hợp module |
| Tech Lead/backend owner | Nhóm chỉ định; phân bổ hỗ trợ TV3/TV5, không đánh giá cân tải chỉ bằng số màn hình |
| Donation/SePay | Chỉ triển khai P2 sau xác minh API/webhook/billing, test mode và quyền bảo mật |
| Lịch triển khai | Checkpoint gốc 28/11/2026; xác minh lại deadline và trạng thái repo thực tế |

### 13.3. Tài liệu tham khảo chính thức

Nguồn nội bộ: Project Proposal do nhóm cung cấp trong chat; `UniFlow_KeHoach_PhanCong_NhiemVu.html` v2.1 (ma trận thành viên, quy tắc Git, code ownership, cấu trúc feature, milestone); các quyết định và hướng giải quyết thống nhất trong cuộc trao đổi. Baseline này ưu tiên nội dung mới nhất khi mâu thuẫn, ghi rõ các hướng triển khai còn đề xuất. Các URL dưới đây dùng để tra cứu khi triển khai; không hàm ý mọi API đã được thử nghiệm.

**Android/Kotlin:**

- [Android Architecture](https://developer.android.com/topic/architecture)
- [Kotlin Documentation](https://kotlinlang.org/docs/home.html)
- [Android Views](https://developer.android.com/develop/ui/views) / [Jetpack Compose](https://developer.android.com/develop/ui/compose)
- [CameraX](https://developer.android.com/training/camerax) / [ML Kit Text Recognition](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
- [Storage Access Framework](https://developer.android.com/guide/topics/providers/document-provider)
- [Room](https://developer.android.com/training/data-storage/room) / [DataStore](https://developer.android.com/topic/libraries/architecture/datastore)
- [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) / [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms)
- [Glance Widgets](https://developer.android.com/develop/ui/compose/glance) / [App Links](https://developer.android.com/training/app-links)

**Firebase:**

- [Authentication Android](https://firebase.google.com/docs/auth/android/start)
- [Cloud Firestore](https://firebase.google.com/docs/firestore) / [Transactions](https://firebase.google.com/docs/firestore/manage-data/transactions) / [Quotas](https://firebase.google.com/docs/firestore/quotas)
- [Cloud Storage Android Upload](https://firebase.google.com/docs/storage/android/upload-files) / [Web Upload](https://firebase.google.com/docs/storage/web/upload-files)
- [Storage Security Rules](https://firebase.google.com/docs/storage/security) / [Firestore Security Rules](https://firebase.google.com/docs/firestore/security/get-started)
- [Cloud Storage billing changes / Blaze](https://firebase.google.com/docs/storage/faqs-storage-changes-announced-sept-2024)
- [Cloud Functions](https://firebase.google.com/docs/functions/) / [Callable Functions](https://firebase.google.com/docs/functions/callable) / [Schedule Functions](https://firebase.google.com/docs/functions/schedule-functions)
- [Firebase Hosting](https://firebase.google.com/docs/hosting) / [FCM](https://firebase.google.com/docs/cloud-messaging/android/client)
- [App Check](https://firebase.google.com/docs/app-check) / [Local Emulator Suite](https://firebase.google.com/docs/emulator-suite) / [Pricing](https://firebase.google.com/pricing)

**AI và nguồn cơ hội:**

- [Gemini API](https://ai.google.dev/gemini-api/docs) / [Document Processing](https://ai.google.dev/gemini-api/docs/document-processing) / [Structured Output](https://ai.google.dev/gemini-api/docs/structured-output) / [Pricing](https://ai.google.dev/gemini-api/docs/pricing)
- [Cheerio](https://cheerio.js.org/docs/intro) / [RSS 2.0 Specification](https://www.rssboard.org/rss-specification)
- [CTSV HCMUS](https://ctsv.hcmus.edu.vn/) / [Danh mục học bổng](https://ctsv.hcmus.edu.vn/category/hoc-bong) / [Khoa CNTT HCMUS](https://www.fit.hcmus.edu.vn/) / [HCMUS](https://hcmus.edu.vn/) / [ĐHQG-HCM](https://vnuhcm.edu.vn/)
- Quy chế đào tạo đại học: Thông tư 08/2021/TT-BGDĐT và quy chế hiện hành của trường/khóa. Cần tra văn bản chính thức trước khi triển khai quy tắc xếp hạng; tài liệu này chỉ đưa ví dụ mô phỏng GPA.

**Donation:**

- [SePay Webhook](https://developer.sepay.vn/vi/sepay-webhooks) / [VietQR](https://vietqr.io/)

---

**Kết luận:** UniFlow phải hoạt động được khi AI hoặc crawler không khả dụng. Ưu tiên dữ liệu đúng, quyền truy cập an toàn, luồng nghiệp vụ hoàn chỉnh và năm phân hệ liên thông; AI, crawling, widget và thanh toán là điểm nhấn có giới hạn, không phải lý do để làm quá tải đồ án.


---

## Phụ lục — Danh mục bộ hình minh họa

Tất cả ảnh nằm trong thư mục `uniflow-assets/`. Link mở từng ảnh đã gắn tại đúng mục phụ trách. Bộ này gồm 25 mockup màn hình Android, 5 ảnh tổng hợp phân hệ, 4 mockup màn hình con, 7 sơ đồ xử lý và 2 ảnh reference từ chat. Không có ảnh nào là xác nhận tính năng đã chạy.
