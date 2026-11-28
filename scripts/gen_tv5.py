raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
"""
TV5 Page Generator: Student Growth & Career Development
Member: Trần Tiến Đạt (24120284)
Package: feature/career
Includes detailed Opportunity Crawler Pipeline, Checkpoint Architecture & Eligibility Checker
"""

import os
from build_docs_site import render_html_page, ROOT_DIR, MEMBERS_DIR
from generate_member_pages import render_screen_card

def generate_tv5_page():
    toc_items = [
        {"id": "member-overview", "title": "A. Tổng quan TV5"},
        {"id": "features-list", "title": "B. Danh mục tính năng (17)"},
        {"id": "screens-spec", "title": "C. Đặc tả 5 màn hình Android"},
        {"id": "opportunity-crawler", "title": "D. Cổng cơ hội & Kiến trúc Crawler"},
        {"id": "eligibility-engine", "title": "E. Thuật toán Đối chiếu Điều kiện & Kỹ năng"},
        {"id": "ai-fallback", "title": "F. AI Feasibility & 5-Level Fallback"},
        {"id": "module-structure", "title": "G. Cấu trúc Package & Files"},
        {"id": "data-contracts", "title": "H. Data Model & Integration"},
        {"id": "checklist", "title": "I. Implementation Checklist"},
        {"id": "testing", "title": "J. Test Cases & Nghiệm thu"}
    ]

    screens_html = ""
    # Screen 5.1
    screens_html += render_screen_card(
        screen_num="5.1",
        screen_name="Career Profile & Skill Gap",
        priority="P0 (Profile) / P1 (Skill Gap)",
        feature_ids=["F5.01", "F5.02", "F5.03", "F5.04", "F5.05"],
        thumb_img="tv5-1.png",
        req_html="Hồ sơ định hướng nghề nghiệp và đối chiếu kỹ năng. Sinh viên chọn mục tiêu vị trí (ví dụ: Android Engineer, AI Engineer, Fullstack Web), tự đánh giá mức độ thành thạo các kỹ năng cốt lõi và dán nội dung mô tả công việc (JD) để đối chiếu tìm ra các kỹ năng còn thiếu.",
        impl_html="<strong>Thuật toán:</strong> Set Intersection & Difference đối chiếu tập kỹ năng chuẩn hóa (không dùng AI để đảm bảo minh bạch).<br><strong>Firestore:</strong> <code>skills</code>, <code>careerGoals</code>, <code>jobDescriptions</code>.<br><strong>Đầu ra:</strong> Danh sách kỹ năng đã đáp ứng (Match) và kỹ năng cần học thêm (Gap).",
        states=["Loading (Shimmer Profile)", "Success (Skill Radar & Gap List)", "Empty (Chưa khai báo kỹ năng)", "Error"],
        flow_steps=["Chọn Vị trí mục tiêu", "Khai báo kỹ năng hiện có", "Dán JD tuyển dụng", "Đối chiếu tập kỹ năng", "Hiển thị kỹ năng còn thiếu"],
        checklist_items=[
            "Danh mục kỹ năng mẫu ngành CNTT chuẩn hóa (Kotlin, Jetpack Compose, Firebase, Git, RESTful API)",
            "Thuật toán đối chiếu kỹ năng chính xác, phân loại rõ Đã có / Chưa có",
            "Lưu mục tiêu nghề nghiệp và thời hạn hoàn thành mục tiêu",
            "Cho phép gắn tệp chứng chỉ hoặc link GitHub chứng minh kỹ năng"
        ]
    )

    # Screen 5.2
    screens_html += render_screen_card(
        screen_num="5.2",
        screen_name="Personalized Career Roadmap",
        priority="P1 – Phân hệ nâng cao",
        feature_ids=["F5.06", "F5.07"],
        thumb_img="tv5-2.png",
        req_html="Lộ trình phát triển sự nghiệp cá nhân hóa. Hiển thị cây lộ trình các cột mốc kỹ năng cần tích lũy theo từng giai đoạn (Năm 1-2: Nền tảng lập trình; Năm 3: Chuyên sâu Android & Đồ án; Năm 4: Đi thực tập và hoàn thiện CV). Hỗ trợ gắn deadline vào Calendar của TV1.",
        impl_html="<strong>Lộ trình chuẩn:</strong> Sử dụng các template lộ trình được xây dựng sẵn từ chuyên gia và cố vấn học tập.<br><strong>Đồng bộ TV1:</strong> Mỗi cột mốc kỹ năng có hạn chót có thể đồng bộ sang <code>deadlines</code> của TV1.<br><strong>Tiến độ:</strong> Thanh tiến độ % hoàn thành các mục tiêu kỹ năng theo năm học.",
        states=["Loading", "Success (Roadmap Tree)", "Empty (Chưa chọn lộ trình)", "Error"],
        flow_steps=["Chọn Roadmap mẫu", "Tùy chỉnh thứ tự ưu tiên", "Tick chọn hoàn thành từng bước", "Đồng bộ deadline sang Lịch"],
        checklist_items=[
            "Lộ trình trực quan, phân nhánh rõ ràng theo từng giai đoạn học tập",
            "Sinh viên có thể tự thêm mục tiêu kỹ năng cá nhân vào lộ trình",
            "Checklist tiến độ lưu trữ trạng thái hoàn thành thời gian thực",
            "Tự động nhắc nhở khi sắp đến hạn chót đạt chứng chỉ / kỹ năng"
        ]
    )

    # Screen 5.3
    screens_html += render_screen_card(
        screen_num="5.3",
        screen_name="Student Opportunity Hub",
        priority="P0 (Feed/Search) / P1 (Crawler)",
        feature_ids=["F5.08", "F5.09", "F5.10", "F5.11"],
        thumb_img="tv5-3.png",
        req_html="Cổng tổng hợp cơ hội dành cho sinh viên: Học bổng khuyến khích, học bổng doanh nghiệp, cuộc thi Hackathon, hội thảo khoa học và tin tuyển dụng thực tập. Hỗ trợ tìm kiếm, lọc theo danh mục, lưu tin yêu thích và mở link bài gốc tại website trường.",
        impl_html="<strong>Backend Crawler:</strong> Cloud Scheduler kích hoạt cron job định kỳ 1 lần/ngày quét tin mới từ CTSV và FIT HCMUS.<br><strong>Firestore:</strong> Collection <code>opportunities</code> với các trường <code>title</code>, <code>category</code>, <code>deadline</code>, <code>sourceUrl</code>, <code>verified</code>.<br><strong>Lọc:</strong> Phân loại Học bổng, Cuộc thi, Nghiên cứu, Hội thảo, Việc làm.",
        states=["Loading (Feed Skeleton)", "Success (Opportunity Cards)", "Empty (Không có tin mới trong mục này)", "Error"],
        flow_steps=["Mở Hub cơ hội", "Chọn danh mục (Học bổng / Việc làm)", "Tìm kiếm & Lọc", "Lưu bài viết yêu thích", "Xem chi tiết & Mở link gốc"],
        checklist_items=[
            "Hiển thị tin học bổng và cuộc thi mới nhất có nguồn gốc xác thực từ nhà trường",
            "Đánh dấu thời hạn nộp hồ sơ rõ ràng kèm nhãn đếm ngược số ngày còn lại",
            "Lưu tin yêu thích (Bookmark) hoạt động ngoại tuyến mượt mà",
            "Nút 'Mở nguồn gốc' mở bài đăng chính thức trên trình duyệt an toàn"
        ]
    )

    # Screen 5.4
    screens_html += render_screen_card(
        screen_num="5.4",
        screen_name="Eligibility & Application",
        priority="P0 (Workspace) / P1 (Eligibility)",
        feature_ids=["F5.12", "F5.13", "F5.14"],
        thumb_img="tv5-4.png",
        req_html="Đối chiếu điều kiện ứng tuyển và không gian chuẩn bị hồ sơ. Tự động so sánh điều kiện của học bổng (GPA tối thiểu, Điểm rèn luyện, Tín chỉ tích lũy) với dữ liệu thực tế từ TV4 để báo trạng thái Đạt / Thiếu / Chưa đủ thông tin. Kèm checklist tài liệu hồ sơ (CV, Bảng điểm, Minh chứng).",
        impl_html="<strong>Engine:</strong> Thuật toán <code>EligibilityChecker</code> so sánh <code>requirements</code> với <code>userAcademicProfile</code> (TV4).<br><strong>Trạng thái hồ sơ:</strong> Saved ➔ Preparing ➔ Applied ➔ Interview ➔ Accepted / Rejected.<br><strong>Lịch phỏng vấn:</strong> Đẩy lịch phỏng vấn sang Academic Calendar của TV1.",
        states=["Loading", "Success (Eligibility Match + Checklist)", "Empty (Chưa ứng tuyển cơ hội nào)", "Error"],
        flow_steps=["Chọn Cơ hội muốn nộp", "Chạy kiểm tra điều kiện", "Hiển thị Đạt / Chưa đạt", "Quản lý Checklist hồ sơ", "Cập nhật trạng thái ứng tuyển"],
        checklist_items=[
            "Đối chiếu chính xác điều kiện GPA và Điểm rèn luyện với kết quả thực tế từ TV4",
            "Checklist chuẩn bị hồ sơ ứng tuyển (CV, Thư giới thiệu, Bảng điểm, Minh chứng)",
            "Theo dõi vòng đời ứng tuyển từ lúc chuẩn bị đến khi có kết quả phỏng vấn",
            "Đẩy hạn nộp hồ sơ và ngày phỏng vấn sang Calendar của TV1"
        ]
    )

    # Screen 5.5
    screens_html += render_screen_card(
        screen_num="5.5",
        screen_name="Portfolio & Achievements",
        priority="P0 – MVP",
        feature_ids=["F5.15", "F5.16", "F5.17"],
        thumb_img="tv5-5.png",
        req_html="Hồ sơ năng lực sinh viên (Student Portfolio). Tổng hợp các đồ án môn học tiêu biểu đã hoàn thành từ TV3 (kèm link GitHub, vai trò, công nghệ sử dụng), danh mục chứng chỉ trực tuyến, giải thưởng cuộc thi và giấy chứng nhận hoạt động rèn luyện.",
        impl_html="<strong>Firestore:</strong> Collection <code>portfolioItems</code>, <code>certificates</code>.<br><strong>Tích hợp:</strong> Liên kết tự động các đồ án có trạng thái Hoàn thành từ TV3.<br><strong>Đính kèm:</strong> Tải lên ảnh chụp chứng chỉ và giấy khen lưu trữ trên Firebase Storage.",
        states=["Loading", "Success (Portfolio Showcase)", "Empty (Chưa có dự án trong Portfolio)", "Error"],
        flow_steps=["Xem danh sách đồ án từ TV3", "Bấm 'Đưa vào Portfolio'", "Thêm link GitHub & Demo", "Upload ảnh chứng chỉ / giải thưởng"],
        checklist_items=[
            "Hiển thị danh sách đồ án môn học tiêu biểu kèm mô tả vai trò của sinh viên trong nhóm",
            "Gắn link GitHub repository và link video demo hoạt động tốt",
            "Quản lý danh mục chứng chỉ (IELTS, TOEIC, Coursera, AWS, Google Cloud)",
            "Xem ảnh chứng chỉ kích thước đầy đủ qua Lightbox an toàn"
        ]
    )

    content = f"""
    <!-- A. MEMBER OVERVIEW -->
    <section class="doc-section" id="member-overview">
      <div class="member-header">
        <div class="member-avatar-badge tv5">05</div>
        <div class="member-meta">
          <div style="font-size: 0.8rem; font-weight: 700; color: var(--color-tv5); text-transform: uppercase; letter-spacing: 0.05em;">
            MEMBER WORKSPACE · TV5
          </div>
          <h1>Student Growth & Career Development</h1>
          <div class="member-details-row">
            <span><strong>Trần Tiến Đạt</strong> · MSSV: <code>24120284</code></span>
            <span>·</span>
            <span class="package-pill">package vn.hcmus.uniflow.feature.career</span>
          </div>
        </div>
      </div>

      <!-- Quick Nav Pills -->
      <div class="member-nav-pills">
        <a href="#member-overview" class="pill-btn active">Overview</a>
        <a href="#features-list" class="pill-btn">Features (17)</a>
        <a href="#screens-spec" class="pill-btn">5 Screens Spec</a>
        <a href="#opportunity-crawler" class="pill-btn" style="border-color: var(--color-tv5); color: var(--color-tv5-light);">★ Opportunity Crawler Pipeline</a>
        <a href="#eligibility-engine" class="pill-btn">Eligibility Engine</a>
        <a href="#ai-fallback" class="pill-btn">5-Level Fallback</a>
        <a href="#module-structure" class="pill-btn">Folder Structure</a>
        <a href="#testing" class="pill-btn">Testing</a>
      </div>

      <div class="callout callout-info">
        <div class="callout-icon">🚀</div>
        <div class="callout-body">
          <div class="callout-title">Mục tiêu nghiệp vụ của TV5</div>
          <p style="margin: 0;">
            Đồng hành cùng sinh viên từ giảng đường đại học đến cánh cửa nghề nghiệp (<strong>From University to Career</strong>).
            Xây dựng <strong>Hồ sơ định hướng kỹ năng</strong>, <strong>Cổng thu thập học bổng & việc làm tự động từ website trường</strong>,
            bộ công cụ <strong>đối chiếu điều kiện ứng tuyển (Eligibility Checker)</strong> dựa trên kết quả GPA/rèn luyện thực tế từ TV4,
            và <strong>Portfolio năng lực sinh viên</strong> tổng hợp từ các đồ án môn học hoàn thành ở TV3.
          </p>
        </div>
      </div>

      <!-- Diagram Overview -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>TV5 — Bộ mockup tổng hợp 5 màn hình Android chính</span>
          <span class="badge badge-confirmed">UI Overview</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Tổng hợp 5 màn hình Android chính của phân hệ Student Growth (TV5)">
          <img src="../uniflow-assets/tv5-overview.png" alt="TV5 Tổng hợp 5 màn hình">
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
          Hình 7.1: Toàn bộ 5 màn hình chính TV5: (5.1) Career Profile ➔ (5.2) Career Roadmap ➔ (5.3) Opportunity Hub ➔ (5.4) Eligibility & Application ➔ (5.5) Portfolio.
        </div>
      </div>
    </section>

    <!-- B. FEATURES LIST -->
    <section class="doc-section" id="features-list">
      <div class="doc-section-title">
        <span>B. Danh mục 17 Tính năng nghiệp vụ (Baseline v3.1)</span>
        <span class="badge" style="background: var(--color-tv5-bg); color: var(--color-tv5);">17 Features</span>
      </div>

      <!-- Filter Bar -->
      <div class="feature-filters-bar">
        <div class="filter-btn-group">
          <button class="filter-btn active" data-filter="all">Tất cả (17)</button>
          <button class="filter-btn" data-filter="P0">P0 – MVP (8)</button>
          <button class="filter-btn" data-filter="P1">P1 – Nâng cao (8)</button>
          <button class="filter-btn" data-filter="P2">P2 – Mở rộng (1)</button>
        </div>
        <div class="feature-search-box">
          <span class="feature-search-icon">🔍</span>
          <input type="text" id="feature-search-input" class="feature-search-input" placeholder="Lọc theo mã F5.xx hoặc tên...">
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
            <tr class="feature-row" data-priority="P0" id="f5-01">
              <td><code>F5.01</code></td>
              <td><strong>Career Explorer</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Danh mục vị trí công việc mẫu ngành CNTT (Mobile, Web, Backend, AI, Data, DevOps); có thể tự thêm mục tiêu mới.</td>
              <td><code>careerPositions</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-02">
              <td><code>F5.02</code></td>
              <td><strong>Career Goal Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>CRUD mục tiêu nghề nghiệp cá nhân: vị trí mong muốn, thời hạn hoàn thành, mức lương kỳ vọng và trạng thái theo đuổi.</td>
              <td><code>careerGoals</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-03">
              <td><code>F5.03</code></td>
              <td><strong>Personal Skill Profile</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Hồ sơ kỹ năng tự khai báo, phân loại (Technical, Soft skills, Language), đánh giá mức độ thành thạo và liên kết minh chứng.</td>
              <td><code>skills</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-04">
              <td><code>F5.04</code></td>
              <td><strong>Job Description Analyzer</strong></td>
              <td><span class="badge badge-p0">P0 Thủ công / P2 AI</span></td>
              <td>Lưu trữ link bài tuyển dụng hoặc dán văn bản JD; nhập các kỹ năng yêu cầu để phục vụ đối chiếu khoảng cách kỹ năng.</td>
              <td><code>jobDescriptions</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f5-05">
              <td><code>F5.05</code></td>
              <td><strong>Skill Gap Analysis</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Thuật toán đối chiếu tập hợp kỹ năng chuẩn hóa giữa hồ sơ sinh viên và yêu cầu JD; chỉ ra kỹ năng còn thiếu. Không dùng AI.</td>
              <td>Set Difference Logic</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f5-06">
              <td><code>F5.06</code></td>
              <td><strong>Personalized Career Roadmap</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Lộ trình kỹ năng và chứng chỉ mẫu theo từng năm học; sinh viên tùy chỉnh thứ tự ưu tiên và tiến độ cá nhân.</td>
              <td><code>roadmaps</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f5-07">
              <td><code>F5.07</code></td>
              <td><strong>Skill Progress Tracking</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Checklist mục tiêu kỹ năng theo năm học; hỗ trợ gắn hạn chót hoàn thành sang lịch học tập của TV1.</td>
              <td><code>roadmapItems</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-08">
              <td><code>F5.08</code></td>
              <td><strong>Student Opportunity Hub</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Cổng thông tin tổng hợp: học bổng, việc làm, cuộc thi, hội thảo; tìm kiếm, lọc theo danh mục, lưu bookmark và xem link gốc.</td>
              <td><code>opportunities</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f5-09">
              <td><code>F5.09</code></td>
              <td><strong>Automated Opportunity Collection</strong></td>
              <td><span class="badge badge-p1">P1 PoC</span></td>
              <td>Cron job định kỳ thu thập thông tin bài viết từ các website trường được phép (CTSV, FIT HCMUS); quản lý checkpoint và chống trùng lặp.</td>
              <td>Cloud Scheduler & Node Crawler</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-10">
              <td><code>F5.10</code></td>
              <td><strong>Opportunity Import</strong></td>
              <td><span class="badge badge-p0">P0 Thủ công / P2 AI</span></td>
              <td>Nhập thông tin cơ hội từ link, văn bản hoặc ảnh/PDF; có thể tái sử dụng extraction pipeline dùng chung khi cần.</td>
              <td>Import Pipeline</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f5-11">
              <td><code>F5.11</code></td>
              <td><strong>Opportunity Recommendation</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Bộ lọc thông minh theo ngành học, năm thứ mấy, loại cơ hội và hạn chót nộp hồ sơ gần nhất. Không dùng AI.</td>
              <td>Filter Engine</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f5-12">
              <td><code>F5.12</code></td>
              <td><strong>Eligibility Checker</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Thuật toán so sánh điều kiện tuyển chọn (GPA, điểm rèn luyện, tín chỉ từ TV4) với yêu cầu cơ hội; báo Đạt / Thiếu / Cần xem xét.</td>
              <td>Rule Engine</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-13">
              <td><code>F5.13</code></td>
              <td><strong>Application Workspace</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Không gian chuẩn bị hồ sơ: checklist giấy tờ cần nộp (CV, Bảng điểm, Minh chứng), thời hạn chót và ghi chú lịch phỏng vấn.</td>
              <td><code>applications</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-14">
              <td><code>F5.14</code></td>
              <td><strong>Application Tracking</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Theo dõi trạng thái nộp đơn qua các vòng: Saved ➔ Preparing ➔ Applied ➔ Interview ➔ Accepted / Rejected.</td>
              <td>State Machine</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-15">
              <td><code>F5.15</code></td>
              <td><strong>Project Portfolio</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Trưng bày các đồ án môn học tiêu biểu đã hoàn thành từ TV3 (kèm link GitHub, vai trò, công nghệ sử dụng và mô tả đóng góp).</td>
              <td><code>portfolioItems</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f5-16">
              <td><code>F5.16</code></td>
              <td><strong>Certificate & Achievement Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Quản lý danh mục chứng chỉ ngoại ngữ, chứng chỉ chuyên môn, giải thưởng cuộc thi và giấy khen hoạt động phong trào.</td>
              <td><code>certificates</code></td>
            </tr>
            <tr class="feature-row" data-priority="P2" id="f5-17">
              <td><code>F5.17</code></td>
              <td><strong>Opportunity Contribution</strong></td>
              <td><span class="badge badge-p2">P2</span></td>
              <td>Cộng đồng sinh viên chia sẻ cơ hội mới; cần được trưởng nhóm hoặc ban quản trị kiểm duyệt trước khi hiển thị công khai.</td>
              <td>Moderation Queue</td>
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
        Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV5:
      </p>

      {screens_html}
    </section>

    <!-- D. OPPORTUNITY CRAWLER PIPELINE -->
    <section class="doc-section" id="opportunity-crawler">
      <div class="doc-section-title">
        <span>D. Cổng Cơ hội & Kiến trúc Crawler tự động</span>
        <span class="badge badge-confirmed">Data Pipeline Architecture</span>
      </div>

      <p>
        Hệ thống thu thập cơ hội (<strong>Student Opportunity Data Collection</strong>) giải quyết việc sinh viên bỏ lỡ các suất học bổng giá trị cao và cơ hội thực tập do thông báo bị trôi trên các trang web trường:
      </p>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Giao diện Cổng Cơ hội & Nguồn dữ liệu tham khảo</span>
          <span class="badge badge-confirmed">UI & Feed Reference</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Giao diện cổng cơ hội sinh viên: Lọc theo Học bổng, Cuộc thi, Việc làm kèm nguồn bài viết chính thức">
          <img src="../uniflow-assets/opportunity-reference.png" alt="Giao diện Opportunity Hub">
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
          Hình 7.2: Giao diện Opportunity Feed: Bộ lọc danh mục, nhãn thời hạn chót còn lại, huy hiệu nguồn xác thực (Verified) và nút Lưu yêu thích.
        </div>
      </div>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Sơ đồ Pipeline thu thập dữ liệu & Quản lý Checkpoint an toàn</span>
          <span class="badge badge-confirmed">Data Pipeline</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Kiến trúc Crawler: Cloud Scheduler định kỳ gọi Cloud Function, cào dữ liệu qua axios/cheerio, kiểm tra checkpoint chống trùng, lưu Firestore và cập nhật checkpoint">
          <img src="../uniflow-assets/flow-opportunity.png" alt="Sơ đồ kiến trúc Crawler TV5">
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
          Hình 7.3: Luồng hoạt động an toàn của Crawler: (1) Kiểm tra `lastCheckedDate` ➔ (2) Quét bài viết mới có `pubDate &gt; latestPublishedAt` ➔ (3) Bóc tách tiêu đề/link ➔ (4) Chống trùng bằng GUID/URL ➔ (5) Lưu Firestore thành công ➔ (6) Mới cập nhật Checkpoint.
        </div>
      </div>

      <div class="table-responsive">
        <table class="doc-table">
          <thead>
            <tr>
              <th>Nguồn thu thập</th>
              <th>Địa chỉ chính thức</th>
              <th>Loại dữ liệu</th>
              <th>Trạng thái triển khai</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><strong>Phòng CTSV HCMUS</strong></td>
              <td><code>https://ctsv.hcmus.edu.vn/category/hoc-bong</code></td>
              <td>Học bổng khuyến khích, học bổng doanh nghiệp, trợ cấp</td>
              <td><span class="badge badge-confirmed">Ưu tiên PoC chính</span></td>
            </tr>
            <tr>
              <td><strong>Khoa CNTT HCMUS</strong></td>
              <td><code>https://www.fit.hcmus.edu.vn/</code></td>
              <td>Seminar khoa học, cuộc thi học thuật, tin thực tập CNTT</td>
              <td><span class="badge badge-confirmed">Ưu tiên PoC chính</span></td>
            </tr>
            <tr>
              <td><strong>Người dùng / Admin</strong></td>
              <td>Nhập thủ công hoặc dán link bài viết</td>
              <td>Các cơ hội ngoài luồng tự động</td>
              <td><span class="badge badge-p0">Fallback P0 luôn có</span></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- E. ELIGIBILITY ENGINE -->
    <section class="doc-section" id="eligibility-engine">
      <div class="doc-section-title">
        <span>E. Thuật toán Đối chiếu Điều kiện & Kỹ năng</span>
        <span class="badge badge-confirmed">Deterministic Matching</span>
      </div>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Chi tiết màn hình Quản lý Checklist hồ sơ ứng tuyển</span>
          <span class="badge badge-confirmed">UI Detail Reference</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Giao diện Checklist hồ sơ ứng tuyển: CV, Bảng điểm, Thư giới thiệu, Chứng chỉ kèm trạng thái hoàn thành">
          <img src="../uniflow-assets/detail-application-checklist.png" alt="Chi tiết Application Checklist">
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
          Hình 7.4: Giao diện Application Checklist: Theo dõi đầy đủ các tài liệu cần chuẩn bị trước hạn nộp và lưu trữ file PDF tương ứng.
        </div>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">1. Thuật toán Eligibility Checker</div>
        <p>
          So sánh dữ liệu điều kiện đã xác thực của học bổng với hồ sơ học vụ lấy từ TV4:
        </p>
        <ul>
          <li><code>minGPA</code>: Nếu <code>userProfile.gpa4 &lt; req.minGPA</code> ➔ Báo <strong>Không đủ điều kiện (Thiếu điểm GPA)</strong>.</li>
          <li><code>minConductScore</code>: Nếu <code>userProfile.conductScore &lt; req.minConductScore</code> ➔ Báo <strong>Không đủ điều kiện (Thiếu điểm rèn luyện)</strong>.</li>
          <li><code>minCredits</code>: Nếu <code>userProfile.completedCredits &lt; req.minCredits</code> ➔ Báo <strong>Chưa tích lũy đủ tín chỉ</strong>.</li>
          <li>Nếu tất cả điều kiện đều thỏa mãn ➔ Báo <strong>Đủ điều kiện nộp hồ sơ (Match 100%)</strong>.</li>
        </ul>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">2. Thuật toán Skill Gap Analysis</div>
        <p>
          Sử dụng phép trừ tập hợp <code>RequiredSkills - UserSkills = GapSkills</code>. Toàn bộ danh mục kỹ năng được chuẩn hóa về dạng chữ thường không dấu và phân loại theo nhóm kỹ năng (Core Languages, Frameworks, Tools).
        </p>
      </div>
    </section>

    <!-- F. AI FEASIBILITY & 5-LEVEL FALLBACK -->
    <section class="doc-section" id="ai-fallback">
      <div class="doc-section-title">
        <span>F. Đánh giá tính khả thi AI & Phương án Fallback 5 Cấp độ</span>
        <span class="badge badge-warning">5-Level Fallback</span>
      </div>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Chi tiết Màn hình Import Cơ hội & Các phương án dự phòng</span>
          <span class="badge badge-confirmed">Import Fallback Detail</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Giao diện Import cơ hội: Hỗ trợ 5 phương án dự phòng từ Import URL, Quét ảnh, Tải PDF đến Nhập thủ công">
          <img src="../uniflow-assets/detail-opportunity-import.png" alt="Chi tiết Import Cơ hội TV5">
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
          Hình 7.5: Quy trình Import cơ hội linh hoạt: Nếu crawler tự động gặp lỗi hoặc website thay đổi cấu trúc, người dùng có 5 phương án thay thế để không bị gián đoạn.
        </div>
      </div>

      <div class="callout callout-ai-fallback">
        <div class="callout-icon">🛡️</div>
        <div class="callout-body">
          <div class="callout-title">Quy chuẩn Fallback 5 Cấp độ của TV5</div>
          <p style="margin: 0;">
            1. <strong>Cấp độ 1 (Crawler tự động):</strong> Cron job Cloud Functions cào tin tự động từ website trường.<br>
            2. <strong>Cấp độ 2 (Import URL):</strong> Người dùng dán trực tiếp đường link bài viết, backend tự fetch metadata OpenGraph.<br>
            3. <strong>Cấp độ 3 (Import Ảnh / Screenshot):</strong> Tải ảnh thông báo học bổng, dùng OCR trích xuất ngày giờ và điều kiện.<br>
            4. <strong>Cấp độ 4 (Import PDF):</strong> Tải file thông báo học bổng dạng PDF đính kèm.<br>
            5. <strong>Cấp độ 5 (Nhập thủ công P0):</strong> Điền trực tiếp tên học bổng, hạn nộp và link gốc vào Form nhập liệu.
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
          <span class="title">📁 feature/career/</span>
          <button class="btn-copy-code" data-copy="#code-tree-tv5">Copy cấu trúc</button>
        </div>
        <pre class="folder-tree-body" id="code-tree-tv5"><code>android/app/src/main/java/vn/hcmus/uniflow/feature/career/
├── ui/
│   ├── profile/
│   │   ├── CareerProfileScreen.kt       # Màn hình 5.1 Hồ sơ định hướng & Skill gap
│   │   └── CareerProfileViewModel.kt
│   ├── roadmap/
│   │   ├── CareerRoadmapScreen.kt       # Màn hình 5.2 Lộ trình kỹ năng cá nhân
│   │   └── CareerRoadmapViewModel.kt
│   ├── opportunity/
│   │   ├── OpportunityHubScreen.kt      # Màn hình 5.3 Cổng cơ hội sinh viên
│   │   ├── OpportunityDetailScreen.kt
│   │   ├── OpportunityImportDialog.kt
│   │   └── OpportunityViewModel.kt
│   ├── application/
│   │   ├── ApplicationWorkspaceScreen.kt# Màn hình 5.4 Đối chiếu & Checklist nộp đơn
│   │   └── ApplicationViewModel.kt
│   ├── portfolio/
│   │   ├── PortfolioScreen.kt           # Màn hình 5.5 Showcase đồ án & Chứng chỉ
│   │   └── PortfolioViewModel.kt
│   └── navigation/
│       └── CareerNavGraph.kt            # Điều hướng nội bộ TV5
├── domain/
│   ├── model/
│   │   ├── SkillItem.kt                 # Entity kỹ năng
│   │   ├── Opportunity.kt               # Entity học bổng/việc làm
│   │   ├── ApplicationItem.kt           # Entity hồ sơ ứng tuyển
│   │   └── PortfolioProject.kt          # Entity đồ án trưng bày
│   └── usecase/
│       ├── CheckEligibilityUseCase.kt   # UseCase đối chiếu điều kiện
│       └── AnalyzeSkillGapUseCase.kt    # UseCase phân tích khoảng cách kỹ năng
└── tests/
    ├── EligibilityMatchingTest.kt       # Unit test đối chiếu điều kiện GPA/ĐRL
    └── SkillGapAnalysisTest.kt          # Unit test trừ tập hợp kỹ năng</code></pre>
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
              <td><code>opportunities</code></td>
              <td>
                <code>id</code>: String<br>
                <code>title</code>: String<br>
                <code>category</code>: "SCHOLARSHIP"|"JOB"|"CONTEST"|"SEMINAR"<br>
                <code>sourceName</code>: "CTSV HCMUS" | "FIT HCMUS"<br>
                <code>sourceUrl</code>: String<br>
                <code>dueAt</code>: Timestamp<br>
                <code>minGPA</code>: Double?<br>
                <code>minConduct</code>: Int?<br>
                <code>verified</code>: Boolean
              </td>
              <td>
                Thu thập tự động từ Cloud Functions hoặc nhập thủ công. Công khai cho toàn bộ sinh viên đọc.
              </td>
            </tr>
            <tr>
              <td><code>applications</code></td>
              <td>
                <code>id</code>: String<br>
                <code>userId</code>: String (Owner)<br>
                <code>opportunityId</code>: String<br>
                <code>status</code>: "PREPARING"|"APPLIED"|"INTERVIEW"|"ACCEPTED"<br>
                <code>interviewAt</code>: Timestamp?<br>
                <code>checklist</code>: Map&lt;String, Boolean&gt;
              </td>
              <td>
                <strong>TV1 Sync:</strong> Nếu có <code>interviewAt</code> hoặc <code>dueAt</code>, tự động đồng bộ sang Academic Calendar của TV1.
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
          <input type="checkbox" id="tv5_chk_1" class="checklist-checkbox">
          <label for="tv5_chk_1" class="checklist-label"><strong>[P0] Setup:</strong> Hoàn thiện skeleton package <code>feature/career</code> và kết nối vào <code>RootNavGraph.kt</code>.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv5_chk_2" class="checklist-checkbox">
          <label for="tv5_chk_2" class="checklist-label"><strong>[P0] Opportunity Feed:</strong> Xây dựng giao diện hiển thị danh sách cơ hội, tìm kiếm và bộ lọc theo danh mục.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv5_chk_3" class="checklist-checkbox">
          <label for="tv5_chk_3" class="checklist-label"><strong>[P0] Portfolio:</strong> Trưng bày các đồ án môn học hoàn thành từ TV3 kèm link GitHub.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv5_chk_4" class="checklist-checkbox">
          <label for="tv5_chk_4" class="checklist-label"><strong>[P1] Crawler PoC:</strong> Xây dựng script Cloud Function thu thập tin tức từ <code>ctsv.hcmus.edu.vn</code> kèm quản lý Checkpoint an toàn.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv5_chk_5" class="checklist-checkbox">
          <label for="tv5_chk_5" class="checklist-label"><strong>[P1] Eligibility Engine:</strong> Thuật toán đối chiếu GPA và điểm rèn luyện với điều kiện học bổng (Màn hình 5.4).</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv5_chk_6" class="checklist-checkbox">
          <label for="tv5_chk_6" class="checklist-label"><strong>[P1] Skill Gap Analysis:</strong> Thuật toán đối chiếu kỹ năng hiện có với yêu cầu JD tuyển dụng.</label>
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
              <td><code>TC-TV5-01</code></td>
              <td>Đối chiếu điều kiện học bổng GPA đạt yêu cầu</td>
              <td>Sinh viên có GPA 3.65 (từ TV4), Học bổng yêu cầu GPA tối thiểu 3.60</td>
              <td>Eligibility Checker hiển thị nhãn xanh "Đủ điều kiện GPA", mở checklist nộp hồ sơ</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV5-02</code></td>
              <td>Đối chiếu điều kiện rèn luyện bị thiếu</td>
              <td>Sinh viên có ĐRL 78 (Khá), Học bổng yêu cầu ĐRL tối thiểu 80 (Tốt)</td>
              <td>Hiển thị nhãn vàng "Chưa đạt tiêu chí: Điểm rèn luyện cần >= 80"</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV5-03</code></td>
              <td>Crawler thu thập tin tức gặp lỗi mạng website trường</td>
              <td>Trang CTSV bị timeout hoặc trả về mã lỗi 503</td>
              <td>Crawler ghi log lỗi, giữ nguyên Checkpoint cũ, không crash Cloud Function và retry lần chạy sau</td>
              <td>Crawler Reliability Test</td>
            </tr>
            <tr>
              <td><code>TC-TV5-04</code></td>
              <td>Chống cào trùng lặp bài viết đã có</td>
              <td>Bài đăng đã tồn tại URL trong Firestore</td>
              <td>Crawler phát hiện URL đã có trong cache/checkpoint và bỏ qua, không ghi đè bài cũ</td>
              <td>Deduplication Test</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
    """

    full_html = render_html_page(
        title="TV5 – Trần Tiến Đạt · Student Growth",
        active_key="tv5",
        content_html=content,
        toc_items=toc_items,
        is_member_page=True
    )

    out_path = os.path.join(MEMBERS_DIR, 'tv5-career.html')
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write(full_html)
    print(f"Generated: {out_path} ({len(full_html)} bytes)")

if __name__ == '__main__':
    generate_tv5_page()
