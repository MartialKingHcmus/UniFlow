raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
"""
TV1 Page Generator: Academic Planner & Smart Schedule
Member: Võ Minh Khoa (24120194)
Package: feature/academic
"""

import os
from build_docs_site import render_html_page, ROOT_DIR, MEMBERS_DIR
from generate_member_pages import render_screen_card

def generate_tv1_page():
    toc_items = [
        {"id": "member-overview", "title": "A. Tổng quan TV1"},
        {"id": "features-list", "title": "B. Danh mục tính năng (11)"},
        {"id": "screens-spec", "title": "C. Đặc tả 5 màn hình Android"},
        {"id": "implementation-guide", "title": "D. Hướng dẫn kỹ thuật & Thuật toán"},
        {"id": "ai-fallback", "title": "E. AI Feasibility & Fallback"},
        {"id": "module-structure", "title": "F. Cấu trúc Package & Files"},
        {"id": "data-contracts", "title": "G. Data Model & Integration"},
        {"id": "checklist", "title": "H. Implementation Checklist"},
        {"id": "testing", "title": "I. Test Cases & Nghiệm thu"},
        {"id": "references", "title": "J. Tài liệu kỹ thuật tham khảo"}
    ]

    screens_html = ""
    # Screen 1.1
    screens_html += render_screen_card(
        screen_num="1.1",
        screen_name="Academic Dashboard",
        priority="P0 – MVP",
        feature_ids=["F1.01", "F1.04", "F1.05", "F1.11"],
        thumb_img="tv1-1.png",
        req_html="Trung tâm điều khiển học tập cá nhân. Sinh viên mở ứng dụng mỗi buổi sáng để nắm bắt ca học hôm nay, đếm ngược ca học kế tiếp (phòng học, tòa nhà), danh sách deadline khẩn cấp trong 48h và đếm ngược kỳ thi quan trọng.",
        impl_html="<strong>Data Source:</strong> Collection <code>scheduleEvents</code>, <code>deadlines</code>, <code>courses</code>.<br><strong>Repository:</strong> <code>ScheduleRepository</code>, <code>DeadlineRepository</code>.<br><strong>Logic:</strong> Query sự kiện trong khoảng <code>[startOfDay, endOfDay)</code>; tính khoảng cách thời gian đến ca học gần nhất.",
        states=["Loading (Shimmer)", "Success (Data feed)", "Empty (Không có lịch hôm nay)", "Error (Network Retry)"],
        flow_steps=["Mở App", "Load Lịch hôm nay", "Query Deadline gần", "Hiển thị đếm ngược ca học"],
        checklist_items=[
            "Hiển thị chính xác ca học kế tiếp và phòng học tương ứng",
            "Đếm ngược kỳ thi gần nhất theo ngày thực tế",
            "Deadline hiển thị phân loại theo mức độ khẩn cấp (Hôm nay / Tuần này)",
            "Nút Quick Add cho phép thêm nhanh sự kiện hoặc deadline mới"
        ]
    )

    # Screen 1.2
    screens_html += render_screen_card(
        screen_num="1.2",
        screen_name="Timetable & OCR Import",
        priority="P0 (CRUD) / P1 (OCR)",
        feature_ids=["F1.02", "F1.03", "F1.07"],
        thumb_img="tv1-2.png",
        req_html="Quản lý thời khóa biểu tuần học kỳ. Hỗ trợ 2 chế độ: nhập thủ công từng môn/ca học và quét ảnh chụp màn hình thời khóa biểu cổng thông tin HCMUS bằng Google ML Kit OCR để tự động điền thông tin ca học.",
        impl_html="<strong>Công nghệ:</strong> CameraX / Android Photo Picker + <code>com.google.android.gms:play-services-mlkit-text-recognition</code>.<br><strong>Firestore:</strong> <code>scheduleEvents</code> gắn với <code>courseId</code>.<br><strong>Logic:</strong> Trích xuất Bounding Boxes, gom dòng/cột theo bảng TKB mẫu, cảnh báo trùng giờ trước khi lưu.",
        states=["Loading (Processing OCR)", "Success (Preview Form)", "Empty (Chưa có ca học)", "Error (Ảnh mờ / Không nhận diện được)"],
        flow_steps=["Chọn ảnh TKB", "ML Kit OCR trích xuất", "Parser dòng/cột", "Màn hình Preview & Sửa", "Lưu Firestore"],
        checklist_items=[
            "Nhận diện chính xác mẫu TKB chuẩn của trường HCMUS",
            "Màn hình Preview cho phép người dùng kiểm tra và sửa lỗi nhận diện trước khi lưu",
            "Tự động phát hiện trùng ca học và hiển thị cảnh báo đỏ",
            "Hỗ trợ CRUD ca học thủ công đầy đủ (thứ, tiết, phòng, giảng viên)"
        ]
    )

    # Screen 1.3
    screens_html += render_screen_card(
        screen_num="1.3",
        screen_name="Academic Calendar",
        priority="P0 – MVP",
        feature_ids=["F1.04", "F1.07", "F1.11"],
        thumb_img="tv1-3.png",
        req_html="Lịch học tập tổng hợp theo Ngày / Tuần / Tháng. Cho phép lọc hiển thị theo loại sự kiện (Lịch học chính khóa, Lịch thi, Lịch họp nhóm TV3, Deadline bài tập). Chạm vào ngày để xem chi tiết và phát hiện xung đột lịch.",
        impl_html="<strong>Thư viện đề xuất:</strong> <code>com.kizitonwose.calendar:compose</code> hoặc Custom Grid Compose.<br><strong>Data Contract:</strong> Hợp nhất <code>scheduleEvents</code> cá nhân và <code>teamMeetings</code> được duyệt từ TV3.<br><strong>Logic:</strong> So sánh khoảng thời gian <code>startA &lt; endB &amp;&amp; startB &lt; endA</code>.",
        states=["Loading", "Success (Calendar Grid)", "Empty (Ngày không có sự kiện)", "Error"],
        flow_steps=["Chọn chế độ xem (Tuần/Tháng)", "Lọc loại sự kiện", "Chọn ngày cụ thể", "Xem chi tiết sự kiện & Xung đột"],
        checklist_items=[
            "Chuyển đổi mượt mà giữa chế độ xem Ngày, Tuần, Tháng",
            "Bộ lọc đa chọn (Lịch học, Lịch thi, Deadline, Lịch họp nhóm)",
            "Hiển thị vạch cảnh báo đỏ khi có 2 sự kiện trùng giờ trong cùng ngày",
            "Đồng bộ sự kiện lịch họp nhóm từ phân hệ TV3"
        ]
    )

    # Screen 1.4
    screens_html += render_screen_card(
        screen_num="1.4",
        screen_name="Deadline & Announcement Center",
        priority="P0 (Deadline) / P1 (Scanner)",
        feature_ids=["F1.05", "F1.06", "F1.11"],
        thumb_img="tv1-4.png",
        req_html="Quản lý hạn chót bài tập và quét thông báo học vụ. Sinh viên có thể dán đoạn văn bản thông báo của khoa/giảng viên (hoặc chọn ảnh thông báo), Gemini AI tự động trích xuất lịch thi, lịch nghỉ học, dời phòng hoặc hạn nộp bài.",
        impl_html="<strong>AI Backend:</strong> Cloud Function <code>extractAnnouncement</code> gọi Gemini 1.5/2.0 với Structured JSON Output.<br><strong>Fallback:</strong> Regex phát hiện định dạng ngày giờ chuẩn <code>dd/MM/yyyy HH:mm</code>.<br><strong>Firestore:</strong> Lưu vào <code>deadlines</code> hoặc cập nhật ca học trong <code>scheduleEvents</code>.",
        states=["Loading (AI Scanner...)", "Success (Parsed Card)", "Empty (Hết deadline)", "Error (AI Fallback Form)"],
        flow_steps=["Dán Text/Chọn Ảnh", "Cloud Function Gemini API", "Structured Output Validation", "Preview xác nhận", "Tạo Deadline/Sự kiện"],
        checklist_items=[
            "AI trích xuất đúng: Tiêu đề, Loại sự kiện, Ngày giờ bắt đầu/kết thúc, Hạn nộp",
            "Bước Preview bắt buộc cho phép sinh viên xác nhận trước khi lưu",
            "Khi AI lỗi hoặc mất mạng, tự động hiển thị form nhập thủ công với text gốc",
            "Đánh dấu hoàn thành deadline và lọc theo trạng thái Đang làm / Hoàn thành"
        ]
    )

    # Screen 1.5
    screens_html += render_screen_card(
        screen_num="1.5",
        screen_name="Smart Study & Exam Planner",
        priority="P1 – Phân hệ nâng cao",
        feature_ids=["F1.08", "F1.09"],
        thumb_img="tv1-5.png",
        req_html="Lập kế hoạch tự học thông minh và ôn thi cuối kỳ. Thuật toán phân tích các khoảng thời gian rảnh giữa các ca học và deadline, đề xuất các slot học bài tập trung (Study Sessions) và phân bổ thời gian ôn thi theo số chương môn học.",
        impl_html="<strong>Thuật toán:</strong> Pure Kotlin Algorithm (không dùng AI) để đảm bảo tốc độ và độ tin cậy 100%.<br><strong>Input:</strong> Lịch thi, số chương ôn tập, tổng giờ ước tính, tập khoảng bận trong tuần.<br><strong>Output:</strong> Danh sách <code>studySessions</code> được đưa tự động vào Academic Calendar.",
        states=["Loading (Calculating)", "Success (Generated Roadmap)", "Empty (Chưa có kế hoạch ôn thi)", "Error"],
        flow_steps=["Chọn Môn & Ngày thi", "Nhập danh sách chương", "Thuật toán tìm giờ rảnh", "Tạo Study Sessions", "Thêm vào Calendar"],
        checklist_items=[
            "Thuật toán tìm khoảng rảnh loại trừ chính xác các ca học và lịch bận đã có",
            "Phân bổ thời lượng ôn tập đều đặn trước ngày thi ít nhất 7 ngày",
            "Cho phép sinh viên tick chọn hoàn thành từng chương đã ôn tập",
            "Tự động nhắc nhở khi đến phiên học bài đã lên lịch"
        ]
    )

    content = f"""
    <!-- A. MEMBER OVERVIEW -->
    <section class="doc-section" id="member-overview">
      <div class="member-header">
        <div class="member-avatar-badge tv1">01</div>
        <div class="member-meta">
          <div style="font-size: 0.8rem; font-weight: 700; color: var(--color-tv1); text-transform: uppercase; letter-spacing: 0.05em;">
            MEMBER WORKSPACE · TV1
          </div>
          <h1>Academic Planner & Smart Schedule</h1>
          <div class="member-details-row">
            <span><strong>Võ Minh Khoa</strong> · MSSV: <code>24120194</code></span>
            <span>·</span>
            <span class="package-pill">package vn.hcmus.uniflow.feature.academic</span>
          </div>
        </div>
      </div>

      <!-- Quick Nav Pills -->
      <div class="member-nav-pills">
        <a href="#member-overview" class="pill-btn active">Overview</a>
        <a href="#features-list" class="pill-btn">Features (11)</a>
        <a href="#screens-spec" class="pill-btn">5 Screens Spec</a>
        <a href="#implementation-guide" class="pill-btn">Implementation Guide</a>
        <a href="#ai-fallback" class="pill-btn">AI & Fallback</a>
        <a href="#module-structure" class="pill-btn">Folder Structure</a>
        <a href="#data-contracts" class="pill-btn">Data Contracts</a>
        <a href="#testing" class="pill-btn">Testing</a>
      </div>

      <div class="callout callout-info">
        <div class="callout-icon">🎯</div>
        <div class="callout-body">
          <div class="callout-title">Mục tiêu nghiệp vụ của TV1</div>
          <p style="margin: 0;">
            Giải quyết triệt để vấn đề quên lịch học, sót hạn nộp bài tập và xung đột thời gian biểu của sinh viên.
            Kết hợp nhận diện ảnh TKB bằng <strong>Google ML Kit OCR chạy On-device</strong>, quét thông báo dời lịch/nghỉ học bằng <strong>Gemini API</strong>, và sử dụng <strong>thuật toán giao khoảng thời gian</strong> để phát hiện trùng lịch và gợi ý lịch ôn thi thông minh.
          </p>
        </div>
      </div>

      <!-- Diagram Overview -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>TV1 — Bộ mockup tổng hợp 5 màn hình Android chính</span>
          <span class="badge badge-confirmed">UI Overview</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Tổng hợp 5 màn hình Android chính của phân hệ Academic Planner (TV1)">
          <img src="../uniflow-assets/tv1-overview.png" alt="TV1 Tổng hợp 5 màn hình">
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
          Hình 3.1: Toàn bộ 5 màn hình chính TV1: (1.1) Academic Dashboard ➔ (1.2) Timetable & OCR ➔ (1.3) Academic Calendar ➔ (1.4) Deadline Center ➔ (1.5) Smart Study Planner.
        </div>
      </div>
    </section>

    <!-- B. FEATURES LIST -->
    <section class="doc-section" id="features-list">
      <div class="doc-section-title">
        <span>B. Danh mục 11 Tính năng nghiệp vụ (Baseline v3.1)</span>
        <span class="badge" style="background: var(--color-tv1-bg); color: var(--color-tv1);">11 Features</span>
      </div>

      <!-- Filter Bar -->
      <div class="feature-filters-bar">
        <div class="filter-btn-group">
          <button class="filter-btn active" data-filter="all">Tất cả (11)</button>
          <button class="filter-btn" data-filter="P0">P0 – MVP (6)</button>
          <button class="filter-btn" data-filter="P1">P1 – Nâng cao (4)</button>
          <button class="filter-btn" data-filter="P2">P2 – Mở rộng (1)</button>
        </div>
        <div class="feature-search-box">
          <span class="feature-search-icon">🔍</span>
          <input type="text" id="feature-search-input" class="feature-search-input" placeholder="Lọc theo mã F1.xx hoặc tên...">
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
            <tr class="feature-row" data-priority="P0" id="f1-01">
              <td><code>F1.01</code></td>
              <td><strong>Academic Dashboard</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Màn hình tổng quan: hiển thị ca học hôm nay, đếm ngược ca học tiếp theo, danh sách deadline khẩn cấp trong 48h và đếm ngược kỳ thi gần nhất.</td>
              <td><code>scheduleEvents</code>, <code>deadlines</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f1-02">
              <td><code>F1.02</code></td>
              <td><strong>Timetable Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Quản lý thời khóa biểu học kỳ: CRUD ca học, thứ, tiết học, phòng học, giảng viên, tuần hiệu lực. Hỗ trợ hiển thị dạng lưới tuần.</td>
              <td><code>scheduleEvents</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f1-03">
              <td><code>F1.03</code></td>
              <td><strong>Timetable OCR Import</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Chụp hoặc tải ảnh TKB cổng thông tin HCMUS; sử dụng Google ML Kit Text Recognition trích xuất text, ánh xạ sang ca học và cho phép preview trước khi lưu.</td>
              <td>CameraX, ML Kit, <code>scheduleEvents</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f1-04">
              <td><code>F1.04</code></td>
              <td><strong>Academic Calendar</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Lịch học tập tổng hợp chế độ Ngày, Tuần, Tháng; lọc theo loại sự kiện; liên kết deadline, lịch thi và lịch họp nhóm được đồng bộ từ TV3.</td>
              <td><code>scheduleEvents</code>, <code>teamMeetings</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f1-05">
              <td><code>F1.05</code></td>
              <td><strong>Deadline Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>CRUD hạn chót bài tập, môn học liên kết, mức độ ưu tiên (Cao, Trung bình, Thấp), trạng thái Đang làm / Hoàn thành.</td>
              <td><code>deadlines</code>, <code>courses</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f1-06">
              <td><code>F1.06</code></td>
              <td><strong>Announcement Scanner</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Gemini API trích xuất lịch thi, nghỉ học, đổi phòng, học bù và deadline từ thông báo dạng text hoặc hình ảnh; có bước kiểm chứng bắt buộc.</td>
              <td>Cloud Functions, Gemini API</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f1-07">
              <td><code>F1.07</code></td>
              <td><strong>Schedule Conflict Detection</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Thuật toán so sánh khoảng thời gian <code>startA &lt; endB &amp;&amp; startB &lt; endA</code>; cảnh báo đỏ trước khi lưu sự kiện mới hoặc đăng ký lịch họp nhóm.</td>
              <td>Logic Client-side</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f1-08">
              <td><code>F1.08</code></td>
              <td><strong>Smart Study Schedule</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Thuật toán tìm các khoảng thời gian rảnh giữa các ca học và deadline để gợi ý các phiên tự học tập trung (Study Sessions). Không dùng AI.</td>
              <td>Thuật toán Interval Scheduling</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f1-09">
              <td><code>F1.09</code></td>
              <td><strong>Exam Preparation Planner</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Phân bổ thời lượng ôn thi theo ngày thi, số lượng chương, tiến độ thực tế và thời gian rảnh; tạo checklist ôn tập cho sinh viên.</td>
              <td><code>studyPlans</code></td>
            </tr>
            <tr class="feature-row" data-priority="P2" id="f1-10">
              <td><code>F1.10</code></td>
              <td><strong>Schedule Widget</strong></td>
              <td><span class="badge badge-p2">P2</span></td>
              <td>Android Home Screen AppWidget hiển thị ca học tiếp theo và deadline khẩn cấp mà không cần mở ứng dụng.</td>
              <td>Android Glance / AppWidgetProvider</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f1-11">
              <td><code>F1.11</code></td>
              <td><strong>Smart Reminder</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Nhắc nhở thông minh cục bộ bằng Android AlarmManager trước ca học 15 phút và trước deadline 24h/2h; kết nối hệ thống notification chung.</td>
              <td>AlarmManager, NotificationManager</td>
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
        Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV1 theo giao diện wireframe và các luồng xử lý:
      </p>

      {screens_html}
    </section>

    <!-- D. IMPLEMENTATION GUIDE & ALGORITHMS -->
    <section class="doc-section" id="implementation-guide">
      <div class="doc-section-title">
        <span>D. Hướng dẫn kỹ thuật & Thuật toán cốt lõi</span>
        <span class="badge badge-confirmed">Engineering Guide</span>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">1. Thuật toán phát hiện trùng lịch (Schedule Conflict Detection)</div>
        <p>
          Thời gian được biểu diễn dưới dạng khoảng nửa mở <code>[start, end)</code>. Hai sự kiện A và B bị xem là trùng giờ khi và chỉ khi:
        </p>
        <div class="folder-tree-card">
          <div class="folder-tree-header">
            <span class="title">Kotlin – Conflict Detection Algorithm</span>
            <button class="btn-copy-code" data-copy="#code-conflict">Copy code</button>
          </div>
          <pre class="folder-tree-body" id="code-conflict"><code>fun isTimeConflict(startA: Long, endA: Long, startB: Long, endB: Long): Boolean {{
    return startA &lt; endB &amp;&amp; startB &lt; endA
}}

fun findConflictingEvents(newEvent: Event, existingEvents: List&lt;Event&gt;): List&lt;Event&gt; {{
    return existingEvents.filter {{ existing -&gt;
        existing.id != newEvent.id &amp;&amp;
        existing.dayOfWeek == newEvent.dayOfWeek &amp;&amp;
        isTimeConflict(newEvent.startMillis, newEvent.endMillis, existing.startMillis, existing.endMillis)
    }}
}}</code></pre>
        </div>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">2. Thuật toán tìm khoảng rảnh (Free Time Slots Finder)</div>
        <p>
          Được dùng cho <strong>F1.08 Smart Study Schedule</strong> và cung cấp API khoảng rảnh cho <strong>TV3 Smart Meeting Scheduler</strong>:
        </p>
        <ol>
          <li>Xác định khung thời gian làm việc trong ngày (ví dụ từ 07:00 đến 21:00).</li>
          <li>Lấy toàn bộ các khoảng bận đã có trong ngày từ <code>scheduleEvents</code>, sắp xếp tăng dần theo <code>startMillis</code>.</li>
          <li>Gộp các khoảng bận trùng hoặc giao nhau thành danh sách các khoảng bận liên tục không chồng lấn.</li>
          <li>Tìm các khoảng hở giữa các khoảng bận liên tục; nếu độ dài khoảng hở <code>&gt;= minDurationMinutes</code> thì ghi nhận là một <code>FreeTimeSlot</code>.</li>
        </ol>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">3. Quy trình trích xuất TKB bằng ML Kit OCR (On-device)</div>
        <div class="flow-steps-row">
          <div class="flow-step-box">1. User chọn ảnh TKB</div>
          <div class="flow-step-arrow">➔</div>
          <div class="flow-step-box">2. ML Kit OCR TextBlocks</div>
          <div class="flow-step-arrow">➔</div>
          <div class="flow-step-box">3. Gom nhóm theo BoundingBox</div>
          <div class="flow-step-arrow">➔</div>
          <div class="flow-step-box">4. Parse Thứ/Tiết/Phòng</div>
          <div class="flow-step-arrow">➔</div>
          <div class="flow-step-box">5. Preview & Confirm</div>
        </div>
      </div>
    </section>

    <!-- E. AI FEASIBILITY & FALLBACK -->
    <section class="doc-section" id="ai-fallback">
      <div class="doc-section-title">
        <span>E. Đánh giá tính khả thi AI & Phương án Fallback</span>
        <span class="badge badge-warning">AI Guardrails</span>
      </div>

      <div class="callout callout-ai-fallback">
        <div class="callout-icon">🤖</div>
        <div class="callout-body">
          <div class="callout-title">Chức năng AI: F1.06 Announcement Scanner</div>
          <p>
            <strong>Mục đích:</strong> Trích xuất lịch thi, nghỉ học, dời phòng hoặc hạn nộp bài từ đoạn văn bản/hình ảnh thông báo.<br>
            <strong>Input:</strong> Plain text thông báo hoặc ảnh chụp thông báo.<br>
            <strong>JSON Schema Output:</strong> <code>{{ "title": String, "eventType": "EXAM"|"CANCELLED"|"ROOM_CHANGE"|"DEADLINE", "courseNameHint": String, "startAt": ISO8601, "endAt": ISO8601, "newRoom": String? }}</code>.<br>
            <strong>Rủi ro:</strong> Thông báo dùng ngôn ngữ tự nhiên mơ hồ (ví dụ "học bù vào tuần sau") khiến model đoán sai ngày nếu thiếu mốc thời gian gốc.
          </p>
          <div class="callout-title" style="margin-top: 0.5rem; color: #a855f7;">Phương án Fallback bắt buộc không dùng AI:</div>
          <p style="margin: 0;">
            <em>(Nếu không giải quyết được bằng AI, hệ thống tự động sử dụng biểu thức chính quy (Regex) quét các định dạng ngày giờ chuẩn như <code>dd/MM/yyyy</code>, <code>HH:mm</code> hoặc giữ nguyên văn bản gốc và mở Form nhập nhanh để người dùng tự xác nhận; thống nhất với nhóm trước khi đổi phạm vi.)</em>
          </p>
        </div>
      </div>
    </section>

    <!-- F. MODULE & FOLDER STRUCTURE -->
    <section class="doc-section" id="module-structure">
      <div class="doc-section-title">
        <span>F. Cấu trúc Package & Thư mục triển khai</span>
        <span class="badge badge-confirmed">Target Structure</span>
      </div>

      <div class="folder-tree-card">
        <div class="folder-tree-header">
          <span class="title">📁 feature/academic/</span>
          <button class="btn-copy-code" data-copy="#code-tree-tv1">Copy cấu trúc</button>
        </div>
        <pre class="folder-tree-body" id="code-tree-tv1"><code>android/app/src/main/java/vn/hcmus/uniflow/feature/academic/
├── ui/
│   ├── dashboard/
│   │   ├── AcademicDashboardScreen.kt   # Màn hình 1.1 Dashboard
│   │   ├── AcademicDashboardViewModel.kt
│   │   └── component/UpcomingScheduleCard.kt
│   ├── timetable/
│   │   ├── TimetableScreen.kt           # Màn hình 1.2 TKB & OCR
│   │   ├── TimetableViewModel.kt
│   │   ├── OcrImportDialog.kt
│   │   └── component/TimetableGrid.kt
│   ├── calendar/
│   │   ├── AcademicCalendarScreen.kt    # Màn hình 1.3 Lịch tổng hợp
│   │   ├── AcademicCalendarViewModel.kt
│   │   └── component/EventItemCard.kt
│   ├── deadline/
│   │   ├── DeadlineCenterScreen.kt      # Màn hình 1.4 Deadline & Thông báo
│   │   ├── DeadlineViewModel.kt
│   │   └── AnnouncementScanDialog.kt
│   ├── planner/
│   │   ├── SmartStudyPlannerScreen.kt   # Màn hình 1.5 Kế hoạch ôn thi
│   │   └── SmartStudyViewModel.kt
│   └── navigation/
│       └── AcademicNavGraph.kt          # Điều hướng nội bộ TV1
├── domain/
│   ├── model/
│   │   ├── ScheduleEvent.kt             # Entity ca học / lịch thi
│   │   ├── Deadline.kt                  # Entity hạn chót bài tập
│   │   └── StudySession.kt              # Entity phiên tự học
│   ├── repository/
│   │   ├── ScheduleRepository.kt        # Interface quản lý sự kiện
│   │   └── DeadlineRepository.kt        # Interface quản lý deadline
│   └── usecase/
│       ├── DetectConflictUseCase.kt     # UseCase kiểm tra trùng lịch
│       ├── ParseTimetableOcrUseCase.kt  # UseCase bóc tách TKB ML Kit
│       └── CalculateFreeSlotsUseCase.kt # UseCase tìm giờ rảnh
├── data/
│   ├── datasource/
│   │   ├── ScheduleFirestoreDataSource.kt
│   │   └── DeadlineFirestoreDataSource.kt
│   ├── mapper/
│   │   └── ScheduleMapper.kt
│   └── repository/
│       ├── ScheduleRepositoryImpl.kt
│       └── DeadlineRepositoryImpl.kt
└── tests/
    ├── ConflictDetectionTest.kt         # Unit test phát hiện trùng lịch
    └── FreeSlotsCalculationTest.kt      # Unit test thuật toán giờ rảnh</code></pre>
      </div>
    </section>

    <!-- G. DATA CONTRACTS -->
    <section class="doc-section" id="data-contracts">
      <div class="doc-section-title">
        <span>G. Data Model & Liên kết phân hệ</span>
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
              <td><code>scheduleEvents</code></td>
              <td>
                <code>id</code>: String<br>
                <code>userId</code>: String (Owner)<br>
                <code>courseId</code>: String? (Ref TV4)<br>
                <code>title</code>: String<br>
                <code>dayOfWeek</code>: Int (2..8)<br>
                <code>startMillis</code>: Long<br>
                <code>endMillis</code>: Long<br>
                <code>room</code>: String<br>
                <code>eventType</code>: "CLASS"|"EXAM"|"PERSONAL"
              </td>
              <td>
                <strong>Owner:</strong> Chỉ sinh viên sở hữu mới có quyền ghi.<br>
                <strong>Security Rules:</strong> <code>request.auth.uid == resource.data.userId</code>.<br>
                <strong>TV3 Integration:</strong> Chia sẻ tập khoảng rảnh (ẩn title) cho Smart Meeting Scheduler.
              </td>
            </tr>
            <tr>
              <td><code>deadlines</code></td>
              <td>
                <code>id</code>: String<br>
                <code>userId</code>: String<br>
                <code>courseId</code>: String?<br>
                <code>title</code>: String<br>
                <code>dueAt</code>: Timestamp<br>
                <code>priority</code>: "HIGH"|"MEDIUM"|"LOW"<br>
                <code>isCompleted</code>: Boolean<br>
                <code>sourceType</code>: "MANUAL"|"AI_SCAN"|"TV3_PROJECT"
              </td>
              <td>
                <strong>TV3 Integration:</strong> Nhận deadline các task đồ án nhóm được giao cho sinh viên này để hiển thị trên Academic Dashboard.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- H. CHECKLIST -->
    <section class="doc-section" id="checklist">
      <div class="doc-section-title">
        <span>H. Implementation Checklist theo giai đoạn</span>
        <span class="badge badge-p0">Checklist</span>
      </div>

      <div class="checklist-group">
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_1" class="checklist-checkbox">
          <label for="tv1_chk_1" class="checklist-label"><strong>[P0] Setup:</strong> Hoàn thiện skeleton package <code>feature/academic</code> và kết nối vào <code>RootNavGraph.kt</code>.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_2" class="checklist-checkbox">
          <label for="tv1_chk_2" class="checklist-label"><strong>[P0] Model:</strong> Khai báo Entity <code>ScheduleEvent</code>, <code>Deadline</code> và Firestore DTO.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_3" class="checklist-checkbox">
          <label for="tv1_chk_3" class="checklist-label"><strong>[P0] Core UI:</strong> Xây dựng giao diện Màn hình 1.1 Dashboard và Màn hình 1.2 Timetable (CRUD thủ công).</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_4" class="checklist-checkbox">
          <label for="tv1_chk_4" class="checklist-label"><strong>[P0] Conflict Logic:</strong> Triển khai hàm kiểm tra trùng lịch và cảnh báo khi lưu.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_5" class="checklist-checkbox">
          <label for="tv1_chk_5" class="checklist-label"><strong>[P1] OCR Import:</strong> Tích hợp Google ML Kit Text Recognition bóc tách ảnh TKB HCMUS.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_6" class="checklist-checkbox">
          <label for="tv1_chk_6" class="checklist-label"><strong>[P1] AI Scanner:</strong> Gọi Cloud Function trích xuất thông báo dời lịch / lịch thi bằng Gemini.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_7" class="checklist-checkbox">
          <label for="tv1_chk_7" class="checklist-label"><strong>[P1] Smart Study:</strong> Xây dựng thuật toán xếp lịch ôn thi theo giờ rảnh (Màn hình 1.5).</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv1_chk_8" class="checklist-checkbox">
          <label for="tv1_chk_8" class="checklist-label"><strong>[P0] Unit Test:</strong> Viết bộ kiểm thử Unit Test cho thuật toán phát hiện trùng lịch và tính giờ rảnh.</label>
        </div>
      </div>
    </section>

    <!-- I. TESTING -->
    <section class="doc-section" id="testing">
      <div class="doc-section-title">
        <span>I. Test Cases & Tiêu chuẩn nghiệm thu</span>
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
              <td><code>TC-TV1-01</code></td>
              <td>Phát hiện 2 ca học trùng giờ</td>
              <td>Ca 1: Thứ 2 [07:30 - 09:30], Ca 2: Thứ 2 [08:30 - 10:30]</td>
              <td>Hệ thống hiển thị cảnh báo đỏ "Xung đột lịch với môn X", không cho lưu trực tiếp</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV1-02</code></td>
              <td>2 ca học tiếp nối nhau</td>
              <td>Ca 1: [07:30 - 09:30], Ca 2: [09:30 - 11:30]</td>
              <td>Hợp lệ (không trùng vì <code>startB == endA</code>), lưu thành công</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV1-03</code></td>
              <td>Quét ảnh TKB định dạng chuẩn HCMUS</td>
              <td>Ảnh chụp TKB màn hình máy tính có đầy đủ cột Thứ, Tiết, Môn, Phòng</td>
              <td>ML Kit nhận diện đúng &gt;= 90% số môn, hiển thị Form Preview chính xác</td>
              <td>Integration Test</td>
            </tr>
            <tr>
              <td><code>TC-TV1-04</code></td>
              <td>Mất mạng khi lưu TKB</td>
              <td>Bật Airplane mode trên máy ảo Android và bấm Lưu ca học</td>
              <td>Hiển thị thông báo "Đã lưu offline, sẽ đồng bộ khi có mạng", không crash app</td>
              <td>Offline Test</td>
            </tr>
            <tr>
              <td><code>TC-TV1-05</code></td>
              <td>AI Scanner gặp thông báo không chứa ngày</td>
              <td>Đoạn văn bản thông báo: "Các em nhớ nộp bài tập lớn sớm nhé"</td>
              <td>Model trả về <code>date: null</code>, app mở form thủ công và yêu cầu người dùng tự chọn hạn chót</td>
              <td>AI Fallback Test</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- J. REFERENCES -->
    <section class="doc-section" id="references">
      <div class="doc-section-title">
        <span>J. Tài liệu kỹ thuật tham khảo chính thức</span>
        <span class="badge badge-confirmed">Official Docs</span>
      </div>

      <ul>
        <li><a href="https://developers.google.com/ml-kit/vision/text-recognition/v2/android" target="_blank">Google ML Kit Text Recognition v2 on Android ↗</a></li>
        <li><a href="https://developer.android.com/training/scheduling/alarms" target="_blank">Android AlarmManager Guide for Exact Reminders ↗</a></li>
        <li><a href="https://developer.android.com/training/data-storage/shared/photopicker" target="_blank">Android Photo Picker Guide ↗</a></li>
        <li><a href="https://firebase.google.com/docs/firestore/query-data/queries" target="_blank">Cloud Firestore Compound Queries & Indexing ↗</a></li>
      </ul>
    </section>
    """

    full_html = render_html_page(
        title="TV1 – Võ Minh Khoa · Academic Planner",
        active_key="tv1",
        content_html=content,
        toc_items=toc_items,
        is_member_page=True
    )

    out_path = os.path.join(MEMBERS_DIR, 'tv1-academic.html')
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write(full_html)
    print(f"Generated: {out_path} ({len(full_html)} bytes)")

if __name__ == '__main__':
    generate_tv1_page()
