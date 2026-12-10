raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
"""
TV2 Page Generator: AI Learning & Document Management
Member: Nguyễn Quốc Nam (24120098)
Package: feature/learning
Includes dedicated Web Upload Specification & Architecture
"""

import os
from build_docs_site import render_html_page, ROOT_DIR, MEMBERS_DIR
from generate_member_pages import render_screen_card

def generate_tv2_page():
    toc_items = [
        {"id": "member-overview", "title": "A. Tổng quan TV2"},
        {"id": "features-list", "title": "B. Danh mục tính năng (12)"},
        {"id": "screens-spec", "title": "C. Đặc tả 5 màn hình Android"},
        {"id": "web-upload-guide", "title": "D. Web Upload – UI & Hướng dẫn"},
        {"id": "implementation-guide", "title": "E. Hướng dẫn kỹ thuật & File Storage"},
        {"id": "ai-fallback", "title": "F. AI Feasibility & Fallback"},
        {"id": "module-structure", "title": "G. Cấu trúc Package & Files"},
        {"id": "data-contracts", "title": "H. Data Model & Integration"},
        {"id": "checklist", "title": "I. Implementation Checklist"},
        {"id": "testing", "title": "J. Test Cases & Nghiệm thu"}
    ]

    screens_html = ""
    # Screen 2.1
    screens_html += render_screen_card(
        screen_num="2.1",
        screen_name="My Courses",
        priority="P0 – MVP",
        feature_ids=["F2.01", "F2.02"],
        thumb_img="tv2-1.png",
        req_html="Không gian học tập được phân theo từng môn học trong học kỳ hiện tại (lấy danh sách `courses` từ TV4). Hiển thị số lượng tài liệu đã tải lên, số ghi chú, tiến độ ôn tập quiz và lối tắt mở thư viện tài liệu.",
        impl_html="<strong>Data Source:</strong> Collection <code>courses</code> (TV4) kết hợp query đếm <code>documents</code> theo <code>courseId</code>.<br><strong>Repository:</strong> <code>CourseRepository</code>, <code>DocumentRepository</code>.<br><strong>UI Components:</strong> Course Grid Cards, Semester Chip Selector, Search bar.",
        states=["Loading (Shimmer Cards)", "Success (Course List)", "Empty (Chưa đăng ký môn nào)", "Error"],
        flow_steps=["Chọn Học kỳ", "Load Danh sách môn học", "Đếm số tài liệu theo môn", "Mở Workspace môn học"],
        checklist_items=[
            "Đồng bộ chính xác danh sách môn học từ phân hệ TV4",
            "Hiển thị đúng số lượng tài liệu và ghi chú đã upload của từng môn",
            "Chạm vào môn học chuyển hướng mượt mà đến Screen 2.2 Thư viện tài liệu",
            "Hỗ trợ tìm kiếm nhanh theo tên môn hoặc mã học phần"
        ]
    )

    # Screen 2.2
    screens_html += render_screen_card(
        screen_num="2.2",
        screen_name="Document Library & Upload",
        priority="P0 – MVP",
        feature_ids=["F2.02", "F2.03", "F2.04", "F2.05"],
        thumb_img="tv2-2.png",
        req_html="Quản lý tài liệu học tập, upload từ Android và đồng bộ tài liệu từ laptop. Sinh viên có thể chọn tải file trực tiếp qua Storage Access Framework (SAF) hoặc xem tài liệu vừa được đồng bộ tức thì từ laptop qua trang Web Upload.",
        impl_html="<strong>Implementation:</strong><br>• Firebase Storage SDK<br>• Firestore Metadata (collection <code>documents</code>)<br>• MVVM Repository Pattern",
        states=["Loading", "Empty", "Error", "Success"],
        flow_steps=["Select File", "Upload", "Metadata", "Sync App"],
        checklist_items=[
            "Upload thành công từ laptop",
            "Đồng bộ tài liệu trên Android",
            "Kiểm tra quyền truy cập file",
            "Hỗ trợ chọn tệp từ Android qua Storage Access Framework (SAF)",
            "Xem trực tiếp PDF bằng PdfRenderer"
        ]
    )

    # Screen 2.3
    screens_html += render_screen_card(
        screen_num="2.3",
        screen_name="AI Course Tutor",
        priority="P1 – Phân hệ nâng cao",
        feature_ids=["F2.06"],
        thumb_img="tv2-3.png",
        req_html="Trợ lý gia sư hỏi đáp học tập. Sinh viên chọn một tài liệu PDF cụ thể và nhập câu hỏi thắc mắc. Gemini AI phân tích nội dung tệp và trả lời giải thích chi tiết, kèm trích dẫn số trang tài liệu liên quan.",
        impl_html="<strong>Kiến trúc:</strong> Android gửi <code>documentId</code> + prompt lên Cloud Function <code>askDocumentTutor</code>.<br><strong>Quy tắc:</strong> Giới hạn trong phạm vi 1 tài liệu được chọn, không tìm kiếm ngữ nghĩa toàn thư viện.<br><strong>Security:</strong> Cloud Function kiểm tra quyền sở hữu trước khi đọc byte từ Storage.",
        states=["Loading (AI Thinking Indicator)", "Success (Answer + Page Citation)", "Empty (Gợi ý câu hỏi mẫu)", "Error (AI Quota Exceeded / Fallback)"],
        flow_steps=["Chọn 1 tài liệu", "Nhập câu hỏi thắc mắc", "Cloud Function gọi Gemini API", "Nhận câu trả lời & Số trang"],
        checklist_items=[
            "Chỉ cho phép hỏi đáp trên 1 tài liệu sinh viên đã chọn (bảo vệ quota)",
            "Phản hồi hiển thị định dạng Markdown rõ ràng, dễ đọc công thức",
            "Có nút lưu câu trả lời hữu ích vào Ghi chú thông minh (Smart Notes)",
            "Hiển thị thông báo khi AI lỗi kèm gợi ý đọc lại trang tài liệu liên quan"
        ]
    )

    # Screen 2.4
    screens_html += render_screen_card(
        screen_num="2.4",
        screen_name="AI Summary & Smart Notes",
        priority="P0 (Notes) / P1 (AI Summary)",
        feature_ids=["F2.07", "F2.08"],
        thumb_img="tv2-4.png",
        req_html="Quản lý ghi chú cá nhân và tóm tắt tài liệu tự động. Sinh viên có thể tự viết ghi chú theo cú pháp Markdown hoặc kích hoạt tính năng tóm tắt chương cốt lõi bằng Gemini AI và lưu lại bản tóm tắt đã chỉnh sửa.",
        impl_html="<strong>Firestore:</strong> Collection <code>notes</code> gắn với <code>userId</code> và <code>courseId</code>.<br><strong>AI Backend:</strong> Cloud Function <code>summarizeDocument</code> trả về bullet points tóm tắt.<br><strong>UI:</strong> Trình soạn thảo văn bản hỗ trợ định dạng danh sách, in đậm, code block.",
        states=["Loading", "Success (Note Editor)", "Empty (Chưa có ghi chú)", "Error"],
        flow_steps=["Chọn tài liệu", "Bấm Yêu cầu Tóm tắt", "AI sinh bản nháp tóm tắt", "Người dùng chỉnh sửa", "Lưu vào Smart Notes"],
        checklist_items=[
            "CRUD ghi chú cá nhân hoạt động mượt mà cả khi offline (Room cache)",
            "Tính năng Tóm tắt trả về các ý chính theo định dạng danh sách gạch đầu dòng",
            "Sinh viên có thể chỉnh sửa tự do bản tóm tắt trước khi bấm Lưu chính thức",
            "Liên kết ghi chú trực tiếp với tài liệu gốc tương ứng"
        ]
    )

    # Screen 2.5
    screens_html += render_screen_card(
        screen_num="2.5",
        screen_name="Quiz, Flashcards & Learning Progress",
        priority="P0 (Thủ công) / P1 (AI Quiz)",
        feature_ids=["F2.09", "F2.10", "F2.11", "F2.12"],
        thumb_img="tv2-5.png",
        req_html="Luyện tập củng cố kiến thức. Hỗ trợ sinh câu hỏi trắc nghiệm tự động (Quiz) từ tài liệu bài giảng bằng Gemini AI, bộ thẻ ghi nhớ (Flashcards lật 2 mặt) và thống kê lịch sử làm bài để nhận diện phần kiến thức còn hổng.",
        impl_html="<strong>AI Schema:</strong> Gemini trả về JSON mảng <code>quizQuestions[]</code> gồm câu hỏi, 4 phương án, đáp án đúng và giải thích.<br><strong>Thống kê:</strong> Lưu <code>quizAttempts</code> vào Firestore để tính tỷ lệ đúng theo từng tag chủ đề.",
        states=["Loading (Generating Quiz)", "Success (Interactive Quiz / Flashcards)", "Empty (Chưa có bộ câu hỏi)", "Error"],
        flow_steps=["Chọn bài giảng", "AI sinh bộ 5-10 câu hỏi", "Sinh viên làm bài trắc nghiệm", "Chấm điểm & Hiển thị giải thích"],
        checklist_items=[
            "AI sinh câu hỏi trắc nghiệm chuẩn JSON 4 phương án (A, B, C, D) kèm đáp án đúng",
            "Giao diện làm quiz trực quan, có đếm giờ và giải thích chi tiết sau khi nộp bài",
            "Bộ thẻ Flashcard hỗ trợ thao tác chạm lật mặt trước/sau mượt mà",
            "Lưu kết quả làm bài vào Learning History để phục vụ ôn tập"
        ]
    )

    content = f"""
    <!-- A. MEMBER OVERVIEW -->
    <section class="doc-section" id="member-overview">
      <div class="member-header">
        <div class="member-avatar-badge tv2">02</div>
        <div class="member-meta">
          <div style="font-size: 0.8rem; font-weight: 700; color: var(--color-tv2); text-transform: uppercase; letter-spacing: 0.05em;">
            MEMBER WORKSPACE · TV2
          </div>
          <h1>AI Learning & Document Management</h1>
          <div class="member-details-row">
            <span><strong>Nguyễn Quốc Nam</strong> · MSSV: <code>24120098</code></span>
            <span>·</span>
            <span class="package-pill">package vn.hcmus.uniflow.feature.learning</span>
          </div>
        </div>
      </div>

      <!-- Quick Nav Pills -->
      <div class="member-nav-pills">
        <a href="#member-overview" class="pill-btn active">Overview</a>
        <a href="#features-list" class="pill-btn">Features (12)</a>
        <a href="#screens-spec" class="pill-btn">5 Screens Spec</a>
        <a href="#web-upload-guide" class="pill-btn" style="border-color: var(--color-tv2); color: var(--color-tv2-light);">★ Web Upload Guide</a>
        <a href="#implementation-guide" class="pill-btn">Implementation</a>
        <a href="#ai-fallback" class="pill-btn">AI & Fallback</a>
        <a href="#module-structure" class="pill-btn">Folder Structure</a>
        <a href="#testing" class="pill-btn">Testing</a>
      </div>

      <div class="callout callout-info">
        <div class="callout-icon">📚</div>
        <div class="callout-body">
          <div class="callout-title">Mục tiêu nghiệp vụ của TV2</div>
          <p style="margin: 0;">
            Xây dựng không gian tài liệu và tự học thông minh cho sinh viên.
            Giải quyết điểm nghẽn chuyển tài liệu từ máy tính sang điện thoại thông qua <strong>Web Upload kéo thả trên laptop</strong>,
            kết hợp <strong>trợ lý học tập Gemini AI</strong> (hỏi đáp tài liệu không cần RAG phức tạp, sinh tóm tắt chương, bộ thẻ flashcards và đề thi trắc nghiệm).
          </p>
        </div>
      </div>

      <!-- Diagram Overview -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>TV2 — Bộ mockup tổng hợp 5 màn hình Android chính</span>
          <span class="badge badge-confirmed">UI Overview</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Tổng hợp 5 màn hình Android chính của phân hệ AI Learning (TV2)">
          <img src="../uniflow-assets/tv2-overview.png" alt="TV2 Tổng hợp 5 màn hình">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="11" cy="11" r="8"></circle>
              <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
              <line x1="11" y1="8" x2="11" y2="14"></line>
              <line x1="8" y1="11" x2="14" y2="11"></line>
            </svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 4.1: Toàn bộ 5 màn hình chính TV2: (2.1) My Courses ➔ (2.2) Document Library ➔ (2.3) AI Tutor ➔ (2.4) Smart Notes ➔ (2.5) Quiz & Flashcards.
        </div>
      </div>
    </section>

    <!-- B. FEATURES LIST -->
    <section class="doc-section" id="features-list">
      <div class="doc-section-title">
        <span>B. Danh mục 12 Tính năng nghiệp vụ (Baseline v3.1)</span>
        <span class="badge" style="background: var(--color-tv2-bg); color: var(--color-tv2);">12 Features</span>
      </div>

      <!-- Filter Bar -->
      <div class="feature-filters-bar">
        <div class="filter-btn-group">
          <button class="filter-btn active" data-filter="all">Tất cả (12)</button>
          <button class="filter-btn" data-filter="P0">P0 – MVP (7)</button>
          <button class="filter-btn" data-filter="P1">P1 – Nâng cao (4)</button>
          <button class="filter-btn" data-filter="P2">P2 – Mở rộng (1)</button>
        </div>
        <div class="feature-search-box">
          <span class="feature-search-icon">🔍</span>
          <input type="text" id="feature-search-input" class="feature-search-input" placeholder="Lọc theo mã F2.xx hoặc tên...">
        </div>
      </div>

      <div class="table-responsive">
        <table class="doc-table">
          <thead>
            <tr>
              <th style="width: 90px;">Mã</th>
              <th>Tên tính năng</th>
              <th style="width: 100px;">Ưu tiên</th>
              <th>Mô tả nghiệp vụ & Hướng xử lý đề xuất</th>
              <th>Data Source</th>
            </tr>
          </thead>
          <tbody>
            <tr class="feature-row" data-priority="P0" id="f2-01">
              <td><code>F2.01</code></td>
              <td><strong>My Courses</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Không gian học tập theo môn học (`courseId` từ TV4); liên kết tài liệu, ghi chú và thống kê tiến độ học tập.</td>
              <td><code>courses</code>, <code>documents</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-02">
              <td><code>F2.02</code></td>
              <td><strong>Document Library</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Danh mục tài liệu học tập: phân loại theo môn, tìm kiếm theo tên/tag, sắp xếp theo ngày cập nhật, quản lý metadata.</td>
              <td><code>documents</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-03">
              <td><code>F2.03</code></td>
              <td><strong>Cloud File Upload</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Tải tệp từ Android qua Storage Access Framework (SAF) kết hợp Firebase Storage SDK; hiển thị % tiến trình upload.</td>
              <td>Firebase Storage</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-04">
              <td><code>F2.04</code></td>
              <td><strong>Cross-device Web Upload</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Trang web hỗ trợ kéo thả tệp từ laptop; dùng chung Firebase Auth và đồng bộ tức thì sang thư viện Android.</td>
              <td>Firebase Hosting & Web SDK</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-05">
              <td><code>F2.05</code></td>
              <td><strong>Document Viewer</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Trình xem tài liệu PDF, hình ảnh, văn bản trực tiếp trong ứng dụng; hỗ trợ mở tệp Office bằng ứng dụng bên ngoài.</td>
              <td>Android PdfRenderer / Intent</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f2-06">
              <td><code>F2.06</code></td>
              <td><strong>AI Course Tutor</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Hỏi đáp nội dung trên 1 tài liệu PDF được chọn bằng Gemini API; trả về câu trả lời kèm trích dẫn số trang kiểm chứng. Không dùng RAG.</td>
              <td>Cloud Functions, Gemini API</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f2-07">
              <td><code>F2.07</code></td>
              <td><strong>AI Document Summary</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Tự động tóm tắt các chương, chủ đề cốt lõi trong tài liệu bài giảng thành các gạch đầu dòng xúc tích.</td>
              <td>Gemini API Structured Output</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-08">
              <td><code>F2.08</code></td>
              <td><strong>Smart Notes</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>CRUD ghi chú cá nhân, hỗ trợ định dạng danh sách và lưu lại bản tóm tắt AI đã được người dùng chỉnh sửa.</td>
              <td><code>notes</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f2-09">
              <td><code>F2.09</code></td>
              <td><strong>AI Quiz Generation</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Sinh bộ 5-10 câu hỏi trắc nghiệm JSON (4 phương án, đáp án đúng, giải thích) từ tài liệu để kiểm tra kiến thức.</td>
              <td>Gemini API (JSON Mode)</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-10">
              <td><code>F2.10</code></td>
              <td><strong>Flashcards</strong></td>
              <td><span class="badge badge-p0">P0 (Manual) / P1 (AI)</span></td>
              <td>Bộ thẻ ghi nhớ khái niệm lật 2 mặt; hỗ trợ tạo thẻ thủ công (P0) hoặc sinh tự động từ tài liệu học tập (P1).</td>
              <td><code>flashcardSets</code></td>
            </tr>
            <tr class="feature-row" data-priority="P2" id="f2-11">
              <td><code>F2.11</code></td>
              <td><strong>Knowledge Gap Analysis</strong></td>
              <td><span class="badge badge-p2">P2</span></td>
              <td>Thống kê các câu hỏi trắc nghiệm làm sai theo tag/chủ đề để chỉ ra phần kiến thức sinh viên cần ôn luyện thêm. Không dùng AI.</td>
              <td>Client-side Statistics</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f2-12">
              <td><code>F2.12</code></td>
              <td><strong>Learning History</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Lưu trữ lịch sử các phiên học tập, lần làm quiz, điểm số đạt được và ghi chú đã tạo.</td>
              <td><code>learningHistory</code></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- C. SCREENS SPECIFICATION -->
    <section class="doc-section" id="screens-spec">
      <div class="doc-section-title">
        <span>C. Đặc tả chi tiết 5 Màn hình Android chính</span>
        <span class="badge badge-p0">5 Screens</span>
      </div>
      <p>
        Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV2:
      </p>

      {screens_html}
    </section>

    <!-- D. WEB UPLOAD SPECIFICATION -->
    <section class="doc-section" id="web-upload-guide">
      <div class="doc-section-title">
        <span>D. Web Upload – UI Specification & Implementation Guide</span>
        <span class="badge badge-confirmed">Cross-device Architecture</span>
      </div>

      <p>
        <strong>Web Upload</strong> là sản phẩm bổ trợ được xây dựng bằng HTML/JS thuần và deploy trên <strong>Firebase Hosting</strong>.
        Công cụ này giúp sinh viên ngồi trước laptop kéo thả nhanh giáo trình PDF và slide bài giảng vào hệ thống mà không cần cắm cáp kết nối hay gửi qua tin nhắn.
      </p>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Giao diện tham khảo Web Upload trên trình duyệt Laptop</span>
          <span class="badge badge-confirmed">Web Mockup</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Giao diện Web Upload: Sinh viên chọn môn học, kéo thả file PDF và xem tiến trình upload trực tiếp">
          <img src="../uniflow-assets/web-upload-reference.png" alt="Giao diện Web Upload laptop">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="11" cy="11" r="8"></circle>
              <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
              <line x1="11" y1="8" x2="11" y2="14"></line>
              <line x1="8" y1="11" x2="14" y2="11"></line>
            </svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 4.2: Giao diện Web Upload: Dropzone kéo thả tệp, bộ chọn môn học, danh sách tệp vừa tải lên kèm nút Hủy/Thử lại và trạng thái đồng bộ Firestore.
        </div>
      </div>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Sơ đồ luồng dữ liệu Web Upload đồng bộ sang Android</span>
          <span class="badge badge-confirmed">Sync Pipeline</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Luồng đồng bộ: Laptop upload file lên Cloud Storage và ghi metadata vào Firestore, Android app tự động lắng nghe qua SnapshotListener">
          <img src="../uniflow-assets/flow-upload.png" alt="Sơ đồ luồng Web Upload">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="11" cy="11" r="8"></circle>
              <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
              <line x1="11" y1="8" x2="11" y2="14"></line>
              <line x1="8" y1="11" x2="14" y2="11"></line>
            </svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 4.3: Luồng kỹ thuật Web Upload: (1) Laptop gửi file lên Firebase Storage ➔ (2) Nhận storagePath ➔ (3) Ghi document metadata vào Firestore ➔ (4) Ứng dụng Android realtime sync qua SnapshotListener.
        </div>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">Cấu trúc thư mục mã nguồn Web Upload (<code>web-upload/</code>)</div>
        <div class="folder-tree-card">
          <div class="folder-tree-header">
            <span class="title">📁 web-upload/</span>
            <button class="btn-copy-code" data-copy="#code-tree-web">Copy cấu trúc</button>
          </div>
          <pre class="folder-tree-body" id="code-tree-web"><code>web-upload/
├── index.html                           # Giao diện chính: Dropzone, Course select, File list
├── css/
│   └── style.css                        # Giao diện hiện đại tối giản theo Design System UniFlow
├── js/
│   ├── firebase-config.js               # Khởi tạo Firebase App (Auth, Firestore, Storage)
│   ├── auth.js                          # Xử lý đăng nhập Google / Email Password
│   └── uploader.js                      # Logic kéo thả, đo tiến trình %, ghi metadata Firestore
└── firebase.json                        # Cấu hình Firebase Hosting deploy</code></pre>
        </div>
      </div>
    </section>

    <!-- E. IMPLEMENTATION GUIDE & AI PIPELINE -->
    <section class="doc-section" id="implementation-guide">
      <div class="doc-section-title">
        <span>E. Hướng dẫn kỹ thuật & Pipeline AI Assistant</span>
        <span class="badge badge-confirmed">Architecture Flow</span>
      </div>

      <p>
        Để gọi AI hỏi đáp trên file PDF mà không làm rò rỉ API Key và không tải lại toàn bộ file từ Android, hệ thống áp dụng luồng <strong>Cloud Function Backend Proxy</strong>:
      </p>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Quy trình gọi AI Document Assistant qua Cloud Functions</span>
          <span class="badge badge-confirmed">Secure AI Pipeline</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Quy trình xử lý AI: Android chỉ gửi documentId, Cloud Function kiểm tra quyền, đọc file từ Storage và gọi Gemini API an toàn">
          <img src="../uniflow-assets/flow-ai.png" alt="Sơ đồ xử lý AI TV2">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="11" cy="11" r="8"></circle>
              <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
              <line x1="11" y1="8" x2="11" y2="14"></line>
              <line x1="8" y1="11" x2="14" y2="11"></line>
            </svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 4.4: Bảo mật AI: Android không gọi trực tiếp Gemini API. Android gửi request tới Cloud Function ➔ Backend kiểm tra quyền sở hữu tệp trong Firestore ➔ Đọc buffer từ Storage ➔ Gọi Gemini API ➔ Trả kết quả JSON về cho Android.
        </div>
      </div>
    </section>

    <!-- F. AI FEASIBILITY & FALLBACK -->
    <section class="doc-section" id="ai-fallback">
      <div class="doc-section-title">
        <span>F. Đánh giá tính khả thi AI & Phương án Fallback</span>
        <span class="badge badge-warning">AI Guardrails</span>
      </div>

      <div class="callout callout-ai-fallback">
        <div class="callout-icon">🤖</div>
        <div class="callout-body">
          <div class="callout-title">Chức năng AI: F2.06 AI Course Tutor & F2.09 AI Quiz Generation</div>
          <p>
            <strong>Mục đích:</strong> Hỗ trợ hỏi đáp tài liệu và sinh đề trắc nghiệm ôn tập tự động.<br>
            <strong>Phạm vi kiểm soát:</strong> Chỉ chạy trên 1 tài liệu PDF mà người dùng chọn; giới hạn tối đa 15-20 trang đầu hoặc đoạn văn bản được chọn để tiết kiệm token và tránh timeout.<br>
            <strong>Rủi ro:</strong> PDF dạng scan ảnh không có text layer, tài liệu quá dài vượt context window, hoặc hết hạn mức Gemini free quota.
          </p>
          <div class="callout-title" style="margin-top: 0.5rem; color: #a855f7;">Phương án Fallback bắt buộc không dùng AI:</div>
          <p style="margin: 0;">
            <em>(Nếu không giải quyết được bằng AI, sinh viên có thể tự nhập ghi chú thủ công bằng Markdown Editor (Smart Notes) hoặc tạo câu hỏi trắc nghiệm thủ công cho bộ thẻ Flashcards; không phụ thuộc vào AI để hoàn thành tính năng P0; thống nhất với nhóm trước khi đổi phạm vi.)</em>
          </p>
        </div>
      </div>
    </section>

    <!-- G. MODULE & FOLDER STRUCTURE -->
    <section class="doc-section" id="module-structure">
      <div class="doc-section-title">
        <span>G. Cấu trúc Package & Thư mục triển khai</span>
        <span class="badge badge-confirmed">Target Structure</span>
      </div>

      <div class="folder-tree-card">
        <div class="folder-tree-header">
          <span class="title">📁 feature/learning/</span>
          <button class="btn-copy-code" data-copy="#code-tree-tv2">Copy cấu trúc</button>
        </div>
        <pre class="folder-tree-body" id="code-tree-tv2"><code>android/app/src/main/java/vn/hcmus/uniflow/feature/learning/
├── ui/
│   ├── course/
│   │   ├── MyCoursesScreen.kt           # Màn hình 2.1 My Courses
│   │   └── MyCoursesViewModel.kt
│   ├── document/
│   │   ├── DocumentLibraryScreen.kt     # Màn hình 2.2 Thư viện tài liệu
│   │   ├── DocumentViewModel.kt
│   │   ├── DocumentViewerScreen.kt      # Trình xem PDF nội bộ
│   │   └── component/UploadProgressDialog.kt
│   ├── tutor/
│   │   ├── AiCourseTutorScreen.kt       # Màn hình 2.3 Hỏi đáp AI Tutor
│   │   └── AiTutorViewModel.kt
│   ├── note/
│   │   ├── SmartNotesScreen.kt          # Màn hình 2.4 Ghi chú & Tóm tắt
│   │   ├── NoteEditorScreen.kt
│   │   └── SmartNotesViewModel.kt
│   ├── quiz/
│   │   ├── QuizFlashcardScreen.kt       # Màn hình 2.5 Quiz & Flashcards
│   │   ├── QuizPlayScreen.kt
│   │   └── QuizViewModel.kt
│   └── navigation/
│       └── LearningNavGraph.kt          # Điều hướng nội bộ TV2
├── domain/
│   ├── model/
│   │   ├── DocumentItem.kt              # Entity tài liệu học tập
│   │   ├── NoteItem.kt                  # Entity ghi chú
│   │   └── QuizQuestion.kt              # Entity câu hỏi trắc nghiệm
│   └── repository/
│       ├── DocumentRepository.kt        # Interface quản lý tài liệu
│       └── LearningRepository.kt        # Interface ghi chú & quiz
├── data/
│   ├── datasource/
│   │   ├── DocumentStorageDataSource.kt # Upload Firebase Storage
│   │   └── LearningFirestoreDataSource.kt
│   └── repository/
│       ├── DocumentRepositoryImpl.kt
│       └── LearningRepositoryImpl.kt
└── tests/
    └── QuizScoreCalculationTest.kt      # Unit test chấm điểm quiz</code></pre>
      </div>
    </section>

    <!-- H. DATA CONTRACTS -->
    <section class="doc-section" id="data-contracts">
      <div class="doc-section-title">
        <span>H. Data Model & Liên kết phân hệ</span>
        <span class="badge badge-confirmed">Data Schema</span>
      </div>

      <div class="table-responsive">
        <table class="doc-table">
          <thead>
            <tr>
              <th>Collection</th>
              <th>Document Schema</th>
              <th>Quyền truy cập & Liên kết</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><code>documents</code></td>
              <td>
                <code>id</code>: String<br>
                <code>userId</code>: String (Owner)<br>
                <code>courseId</code>: String (Ref TV4)<br>
                <code>fileName</code>: String<br>
                <code>fileSize</code>: Long<br>
                <code>fileType</code>: "application/pdf" | "image/png"<br>
                <code>storagePath</code>: "users/{{uid}}/docs/{{fileId}}"<br>
                <code>uploadedFrom</code>: "ANDROID" | "WEB_UPLOAD"<br>
                <code>uploadedAt</code>: Timestamp
              </td>
              <td>
                <strong>Owner:</strong> Chỉ chủ tài khoản mới được upload và đọc.<br>
                <strong>Security Rules:</strong> <code>request.auth.uid == resource.data.userId</code>.<br>
                <strong>Tái sử dụng:</strong> TV3 có thể liên kết tài liệu đồ án, TV4/TV5 liên kết file minh chứng.
              </td>
            </tr>
            <tr>
              <td><code>notes</code></td>
              <td>
                <code>id</code>: String<br>
                <code>userId</code>: String<br>
                <code>courseId</code>: String<br>
                <code>documentId</code>: String?<br>
                <code>title</code>: String<br>
                <code>contentMarkdown</code>: String<br>
                <code>isAiGenerated</code>: Boolean<br>
                <code>updatedAt</code>: Timestamp
              </td>
              <td>
                Lưu trữ ghi chú cá nhân của sinh viên, hỗ trợ đồng bộ Room local cache.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- I. CHECKLIST -->
    <section class="doc-section" id="checklist">
      <div class="doc-section-title">
        <span>I. Implementation Checklist theo giai đoạn</span>
        <span class="badge badge-p0">Checklist</span>
      </div>

      <div class="checklist-group">
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_1" class="checklist-checkbox">
          <label for="tv2_chk_1" class="checklist-label"><strong>[P0] Setup:</strong> Hoàn thiện skeleton package <code>feature/learning</code> và kết nối vào <code>RootNavGraph.kt</code>.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_2" class="checklist-checkbox">
          <label for="tv2_chk_2" class="checklist-label"><strong>[P0] Web Upload:</strong> Xây dựng trang HTML/JS kéo thả file, kết nối Firebase Hosting và test upload từ laptop.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_3" class="checklist-checkbox">
          <label for="tv2_chk_3" class="checklist-label"><strong>[P0] Android Upload:</strong> Tích hợp Android SAF tải file PDF lên Firebase Storage và ghi metadata Firestore.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_4" class="checklist-checkbox">
          <label for="tv2_chk_4" class="checklist-label"><strong>[P0] Document Viewer:</strong> Hiển thị nội dung tệp PDF trong app Android không bị tràn bộ nhớ.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_5" class="checklist-checkbox">
          <label for="tv2_chk_5" class="checklist-label"><strong>[P0] Smart Notes:</strong> CRUD ghi chú cá nhân hoạt động mượt mà cả khi offline.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_6" class="checklist-checkbox">
          <label for="tv2_chk_6" class="checklist-label"><strong>[P1] AI Document Tutor:</strong> Cloud Function gọi Gemini API hỏi đáp trên 1 tài liệu PDF.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv2_chk_7" class="checklist-checkbox">
          <label for="tv2_chk_7" class="checklist-label"><strong>[P1] AI Quiz Generator:</strong> Sinh đề trắc nghiệm JSON chuẩn 4 phương án từ bài giảng.</label>
        </div>
      </div>
    </section>

    <!-- J. TESTING -->
    <section class="doc-section" id="testing">
      <div class="doc-section-title">
        <span>J. Test Cases & Tiêu chuẩn nghiệm thu</span>
        <span class="badge badge-confirmed">QA Matrix</span>
      </div>

      <div class="table-responsive">
        <table class="doc-table">
          <thead>
            <tr>
              <th>Mã TC</th>
              <th>Kịch bản kiểm thử</th>
              <th>Đầu vào (Input)</th>
              <th>Kết quả mong đợi (Expected Result)</th>
              <th>Loại test</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><code>TC-TV2-01</code></td>
              <td>Kéo thả file PDF từ laptop qua Web Upload</td>
              <td>Tệp <code>Slide_Chuong_01.pdf</code> dung lượng 5MB</td>
              <td>Upload thành công lên Storage, Firestore tạo metadata, Android app lập tức hiển thị file trong danh sách</td>
              <td>E2E Test</td>
            </tr>
            <tr>
              <td><code>TC-TV2-02</code></td>
              <td>Mất mạng trong khi đang upload file trên Android</td>
              <td>Bật chế độ máy bay khi thanh tiến trình đang chạy ở 45%</td>
              <td>Hiển thị trạng thái "Lỗi mạng", xuất hiện nút "Thử lại (Retry)" để tiếp tục upload khi có mạng</td>
              <td>Network Test</td>
            </tr>
            <tr>
              <td><code>TC-TV2-03</code></td>
              <td>Hỏi đáp AI Tutor với file PDF hợp lệ</td>
              <td>Câu hỏi: "Định lý 1 trong chương 2 phát biểu như thế nào?"</td>
              <td>Cloud Function trả về định lý chính xác kèm trích dẫn số trang tương ứng</td>
              <td>AI Integration Test</td>
            </tr>
            <tr>
              <td><code>TC-TV2-04</code></td>
              <td>Truy cập file của người dùng khác trái phép</td>
              <td>Truy vấn tài liệu có <code>userId != currentUser.uid</code></td>
              <td>Firebase Security Rules chặn với mã lỗi <code>PERMISSION_DENIED (403)</code></td>
              <td>Security Test</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
    """

    full_html = render_html_page(
        title="TV2 – Nguyễn Quốc Nam · AI Learning",
        active_key="tv2",
        content_html=content,
        toc_items=toc_items,
        is_member_page=True
    )

    out_path = os.path.join(MEMBERS_DIR, 'tv2-learning.html')
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write(full_html)
    print(f"Generated: {out_path} ({len(full_html)} bytes)")

if __name__ == '__main__':
    generate_tv2_page()
