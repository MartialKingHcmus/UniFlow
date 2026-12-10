raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
"""
TV4 Page Generator: Academic Performance & Graduation Planning
Member: Trương Lê Vũ Hoàng (24120056)
Package: feature/performance
Strict Non-AI Rule in MVP: 100% Deterministic Mathematical Formulas
"""

import os
from build_docs_site import render_html_page, ROOT_DIR, MEMBERS_DIR
from generate_member_pages import render_screen_card

def generate_tv4_page():
    toc_items = [
        {"id": "member-overview", "title": "A. Tổng quan TV4"},
        {"id": "features-list", "title": "B. Danh mục tính năng (16)"},
        {"id": "screens-spec", "title": "C. Đặc tả 5 màn hình Android"},
        {"id": "formulas-guide", "title": "D. Công thức Toán học & Quy chế GPA"},
        {"id": "implementation-guide", "title": "E. Hướng dẫn kỹ thuật & Đồ thị tiên quyết"},
        {"id": "non-ai-strategy", "title": "F. Chiến lược Không dùng Generative AI"},
        {"id": "module-structure", "title": "G. Cấu trúc Package & Files"},
        {"id": "data-contracts", "title": "H. Data Model & Integration"},
        {"id": "checklist", "title": "I. Implementation Checklist"},
        {"id": "testing", "title": "J. Test Cases & Nghiệm thu"}
    ]

    screens_html = ""
    # Screen 4.1
    screens_html += render_screen_card(
        screen_num="4.1",
        screen_name="Academic Roadmap & Curriculum",
        priority="P0 – MVP",
        feature_ids=["F4.01", "F4.02", "F4.03", "F4.04"],
        thumb_img="tv4-1.png",
        req_html="Quản lý chương trình đào tạo theo ngành và khóa học. Hiển thị danh mục môn học phân bổ theo 8 học kỳ chuẩn, phân loại tín chỉ Bắt buộc / Tự chọn, và hiển thị trạng thái môn học (Đã học, Đang học, Chưa học, Rớt môn).",
        impl_html="<strong>Firestore:</strong> Collection <code>curricula</code> và <code>curriculumCourses</code>.<br><strong>Đồ thị môn học:</strong> Biểu diễn danh sách môn tiên quyết (Prerequisites), môn học trước và môn song hành.<br><strong>Import:</strong> Hỗ trợ nhập file CSV mẫu danh sách môn học.",
        states=["Loading (Shimmer Roadmap)", "Success (Curriculum Tree)", "Empty (Chưa chọn ngành học)", "Error"],
        flow_steps=["Chọn Ngành học & Khóa", "Load Khung chương trình", "Kiểm tra môn tiên quyết", "Xem lộ trình từng kỳ"],
        checklist_items=[
            "Hiển thị đúng tổng số tín chỉ tích lũy yêu cầu theo ngành (ví dụ: 130 - 140 tín chỉ)",
            "Phân biệt rõ ràng giữa môn Bắt buộc và Tự chọn chuyên ngành",
            "Cảnh báo đỏ khi sinh viên muốn học môn nâng cao nhưng chưa qua môn tiên quyết",
            "Cập nhật trạng thái môn học tức thì sau khi có kết quả thi"
        ]
    )

    # Screen 4.2
    screens_html += render_screen_card(
        screen_num="4.2",
        screen_name="Course Results & Assessment",
        priority="P0 – MVP",
        feature_ids=["F4.05", "F4.06", "F4.07", "F4.08"],
        thumb_img="tv4-2.png",
        req_html="Nhập và quản lý điểm số thành phần từng môn học (Quá trình, Bài tập, Giữa kỳ, Thực hành, Cuối kỳ) kèm tỷ trọng % tương ứng. Tính toán điểm tổng kết theo thang điểm 10, quy đổi sang thang điểm 4 và điểm chữ (A, B+, B, C, D, F).",
        impl_html="<strong>Entity:</strong> <code>courseAttempts</code>, <code>assessmentItems</code>.<br><strong>Công thức:</strong> <code>FinalScore = sum(weight_i * score_i)</code>.<br><strong>Tính điểm cần đạt:</strong> Tính chính xác điểm thi cuối kỳ cần đạt để đạt mục tiêu điểm môn (A, B).",
        states=["Loading", "Success (Grade Sheet)", "Empty (Chưa có điểm môn này)", "Error"],
        flow_steps=["Chọn Môn học", "Nhập điểm thành phần & Tỷ trọng", "Tính điểm tổng kết", "Quy đổi thang điểm 4 & Chữ"],
        checklist_items=[
            "Kiểm tra tổng tỷ trọng các bài kiểm tra thành phần phải bằng 100%",
            "Quy đổi chuẩn xác sang thang điểm 4 theo quy chế đào tạo tín chỉ",
            "Công cụ tính điểm thi cuối kỳ cần đạt hoạt động chính xác",
            "Hỗ trợ quản lý nhiều lần học (học cải thiện hoặc học lại khi rớt môn)"
        ]
    )

    # Screen 4.3
    screens_html += render_screen_card(
        screen_num="4.3",
        screen_name="GPA & Graduation Goal Simulator",
        priority="P0 (GPA) / P1 (Simulator)",
        feature_ids=["F4.09", "F4.10", "F4.11"],
        thumb_img="tv4-3.png",
        req_html="Theo dõi biểu đồ biến thiên GPA qua các học kỳ và bộ công cụ mô phỏng tốt nghiệp (Graduation Goal Simulator). Sinh viên chọn mục tiêu xếp loại tốt nghiệp (Xuất sắc >= 3.60, Giỏi >= 3.20, Khá >= 2.50), hệ thống tính toán GPA trung bình cần đạt cho các tín chỉ còn lại.",
        impl_html="<strong>Công thức Simulator:</strong> <code>requiredAverage = (targetGPA * totalCredits - currentQualityPoints) / remainingCredits</code>.<br><strong>What-if:</strong> Cho phép sinh viên giả định thử nghiệm điểm số các môn sắp tới hoặc cải thiện các môn điểm D, F để xem tác động lên GPA tích lũy.",
        states=["Loading", "Success (GPA Dashboard & Simulator)", "Empty", "Error"],
        flow_steps=["Xem GPA kỳ & Tích lũy", "Chọn Mục tiêu (Giỏi/Xuất sắc)", "Hệ thống tính điểm cần đạt", "Cảnh báo tính khả thi"],
        checklist_items=[
            "Tính chính xác GPA tích lũy dựa trên số tín chỉ có tính điểm GPA",
            "Mô phỏng mục tiêu tốt nghiệp đưa ra điểm trung bình cần đạt chính xác đến 2 chữ số thập phân",
            "Cảnh báo đỏ 'Mục tiêu không khả thi' nếu điểm cần đạt vượt quá 4.0",
            "Cho phép mô phỏng kịch bản học cải thiện các môn điểm thấp"
        ]
    )

    # Screen 4.4
    screens_html += render_screen_card(
        screen_num="4.4",
        screen_name="Conduct Score & Evidence",
        priority="P0 – MVP",
        feature_ids=["F4.12", "F4.13"],
        thumb_img="tv4-4.png",
        req_html="Quản lý điểm rèn luyện sinh viên theo từng học kỳ (độc lập hoàn toàn với điểm học tập GPA). Hỗ trợ form tự đánh giá theo các tiêu chí (Ý thức học tập, Ý thức cộng đồng, Hoạt động phong trào) và tải lên hình ảnh/tệp minh chứng giấy chứng nhận.",
        impl_html="<strong>Firestore:</strong> Collection <code>conductRecords</code> và <code>activities</code>.<br><strong>File Storage:</strong> Tải ảnh minh chứng chứng nhận hoạt động qua Firebase Storage.<br><strong>Xếp loại:</strong> Xuất sắc (>= 90), Tốt (80 - 89), Khá (65 - 79), Trung bình (50 - 64).",
        states=["Loading", "Success (Conduct History)", "Empty (Chưa có điểm rèn luyện)", "Error"],
        flow_steps=["Chọn Học kỳ", "Điền form tự đánh giá", "Đính kèm file minh chứng", "Lưu điểm rèn luyện"],
        checklist_items=[
            "Quản lý lịch sử điểm rèn luyện qua các kỳ học rõ ràng",
            "Phân loại rèn luyện chuẩn theo quy chế nhà trường (Xuất sắc, Tốt, Khá, Trung bình)",
            "Đính kèm tệp minh chứng hoạt động tải lên Firebase Storage an toàn",
            "Cung cấp dữ liệu điểm rèn luyện cho TV5 phục vụ kiểm tra điều kiện học bổng"
        ]
    )

    # Screen 4.5
    screens_html += render_screen_card(
        screen_num="4.5",
        screen_name="Semester Planner & Progress",
        priority="P0 (Progress) / P1 (Planner)",
        feature_ids=["F4.14", "F4.15", "F4.16"],
        thumb_img="tv4-5.png",
        req_html="Lập kế hoạch đăng ký môn học kỳ tiếp theo và theo dõi tiến độ tốt nghiệp tổng thể. Kiểm tra tự động số tín chỉ tối đa cho phép đăng ký, kiểm tra điều kiện môn tiên quyết và hiển thị tỷ lệ % hoàn thành chương trình đào tạo theo từng khối kiến thức.",
        impl_html="<strong>Data Aggregation:</strong> Đối chiếu giữa <code>curriculumCourses</code> và <code>courseAttempts</code>.<br><strong>Validation:</strong> Chặn đăng ký nếu môn tiên quyết chưa đạt (grade &lt; 1.0).<br><strong>UI:</strong> Biểu đồ thanh tiến độ % tín chỉ tích lũy và danh sách nhóm môn còn thiếu.",
        states=["Loading", "Success (Progress Overview)", "Empty", "Error"],
        flow_steps=["Chọn danh sách môn dự kiến", "Kiểm tra điều kiện tiên quyết & số tín chỉ", "Lưu phương án đăng ký", "Xem % tiến độ tốt nghiệp"],
        checklist_items=[
            "Kiểm tra tự động điều kiện tiên quyết trước khi đưa môn vào phương án đăng ký",
            "Đo lường chính xác tỷ lệ % tín chỉ hoàn thành theo từng khối kiến thức",
            "Liệt kê danh sách các môn bắt buộc còn nợ chưa hoàn thành",
            "Cung cấp danh sách môn học đã đăng ký cho TV1 để sắp xếp thời khóa biểu"
        ]
    )

    content = f"""
    <!-- A. MEMBER OVERVIEW -->
    <section class="doc-section" id="member-overview">
      <div class="member-header">
        <div class="member-avatar-badge tv4">04</div>
        <div class="member-meta">
          <div style="font-size: 0.8rem; font-weight: 700; color: var(--color-tv4); text-transform: uppercase; letter-spacing: 0.05em;">
            MEMBER WORKSPACE · TV4
          </div>
          <h1>Academic Performance & Graduation Planning</h1>
          <div class="member-details-row">
            <span><strong>Trương Lê Vũ Hoàng</strong> · MSSV: <code>24120056</code></span>
            <span>·</span>
            <span class="package-pill">package vn.hcmus.uniflow.feature.performance</span>
          </div>
        </div>
      </div>

      <!-- Quick Nav Pills -->
      <div class="member-nav-pills">
        <a href="#member-overview" class="pill-btn active">Overview</a>
        <a href="#features-list" class="pill-btn">Features (16)</a>
        <a href="#screens-spec" class="pill-btn">5 Screens Spec</a>
        <a href="#formulas-guide" class="pill-btn" style="border-color: var(--color-tv4); color: var(--color-tv4-light);">★ GPA Formulas Guide</a>
        <a href="#non-ai-strategy" class="pill-btn">Non-AI Strategy</a>
        <a href="#module-structure" class="pill-btn">Folder Structure</a>
        <a href="#data-contracts" class="pill-btn">Data Contracts</a>
        <a href="#testing" class="pill-btn">Testing</a>
      </div>

      <div class="callout callout-info">
        <div class="callout-icon">🎯</div>
        <div class="callout-body">
          <div class="callout-title">Mục tiêu nghiệp vụ của TV4</div>
          <p style="margin: 0;">
            Giúp sinh viên nắm rõ lộ trình đào tạo, chủ động tính toán điểm số cần đạt ở các bài thi và <strong>mô phỏng kịch bản GPA để tốt nghiệp đúng hạn với tấm bằng Giỏi / Xuất sắc</strong>.
            Quản lý độc lập kết quả học tập và điểm rèn luyện, đóng vai trò <strong>trung tâm cung cấp dữ liệu môn học (`courses`) cho TV1, TV2, TV3</strong> và dữ liệu học vụ cho <strong>TV5 kiểm tra điều kiện ứng tuyển học bổng</strong>.
          </p>
        </div>
      </div>

      <!-- Diagram Overview -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>TV4 — Bộ mockup tổng hợp 5 màn hình Android chính</span>
          <span class="badge badge-confirmed">UI Overview</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Tổng hợp 5 màn hình Android chính của phân hệ Academic Performance (TV4)">
          <img src="../uniflow-assets/tv4-overview.png" alt="TV4 Tổng hợp 5 màn hình">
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
          Hình 6.1: Toàn bộ 5 màn hình chính TV4: (4.1) Academic Roadmap ➔ (4.2) Course Results ➔ (4.3) GPA Simulator ➔ (4.4) Conduct Score ➔ (4.5) Semester Planner.
        </div>
      </div>
    </section>

    <!-- B. FEATURES LIST -->
    <section class="doc-section" id="features-list">
      <div class="doc-section-title">
        <span>B. Danh mục 16 Tính năng nghiệp vụ (Baseline v3.1)</span>
        <span class="badge" style="background: var(--color-tv4-bg); color: var(--color-tv4);">16 Features</span>
      </div>

      <!-- Filter Bar -->
      <div class="feature-filters-bar">
        <div class="filter-btn-group">
          <button class="filter-btn active" data-filter="all">Tất cả (16)</button>
          <button class="filter-btn" data-filter="P0">P0 – MVP (7)</button>
          <button class="filter-btn" data-filter="P1">P1 – Nâng cao (9)</button>
        </div>
        <div class="feature-search-box">
          <span class="feature-search-icon">🔍</span>
          <input type="text" id="feature-search-input" class="feature-search-input" placeholder="Lọc theo mã F4.xx hoặc tên...">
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
            <tr class="feature-row" data-priority="P0" id="f4-01">
              <td><code>F4.01</code></td>
              <td><strong>Curriculum Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Quản lý chương trình đào tạo theo ngành/khóa; bắt buộc/tự chọn, số tín chỉ, khối kiến thức.</td>
              <td><code>curricula</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-02">
              <td><code>F4.02</code></td>
              <td><strong>Curriculum Import</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Nhập khung chương trình từ file CSV mẫu hoặc nhập tay. Không dùng AI import trong MVP.</td>
              <td>CSV Parser</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-03">
              <td><code>F4.03</code></td>
              <td><strong>Academic Roadmap</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Lộ trình môn học theo 8 học kỳ; trạng thái planned/studying/passed/failed trực quan.</td>
              <td><code>curriculumCourses</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-04">
              <td><code>F4.04</code></td>
              <td><strong>Course Prerequisite Management</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Đồ thị có hướng biểu diễn môn tiên quyết, môn học trước và môn song hành. Cảnh báo vi phạm.</td>
              <td>Directed Graph Logic</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-05">
              <td><code>F4.05</code></td>
              <td><strong>Course Result Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Lưu điểm từng môn, điểm chữ, số tín chỉ, lần học, trạng thái đạt/không đạt. Quản lý học lại.</td>
              <td><code>courseAttempts</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-06">
              <td><code>F4.06</code></td>
              <td><strong>Course Assessment Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Điểm thành phần (Quá trình, Giữa kỳ, Thực hành, Cuối kỳ) kèm tỷ trọng % tương ứng.</td>
              <td><code>assessmentItems</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-07">
              <td><code>F4.07</code></td>
              <td><strong>Syllabus Analyzer</strong></td>
              <td><span class="badge badge-p1">P1 (Thủ công)</span></td>
              <td>Người dùng nhập tỷ trọng và điều kiện thi từ đề cương môn học. Hoãn AI trích xuất trong MVP.</td>
              <td>Manual Form</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-08">
              <td><code>F4.08</code></td>
              <td><strong>Target Course Score Calculator</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Công thức toán học tính điểm thi cuối kỳ còn thiếu để đạt mục tiêu môn học (A, B+).</td>
              <td>Formula Engine</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-09">
              <td><code>F4.09</code></td>
              <td><strong>GPA Tracking</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Tính toán chính xác GPA học kỳ và GPA tích lũy theo thang điểm 4 và thang điểm 10.</td>
              <td>Quality Points Sum</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-10">
              <td><code>F4.10</code></td>
              <td><strong>Graduation Goal Simulator</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Tính GPA trung bình cần đạt trên tổng số tín chỉ còn lại để đạt hạng Giỏi / Xuất sắc.</td>
              <td>Formula Simulator</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-11">
              <td><code>F4.11</code></td>
              <td><strong>Grade Scenario Simulation</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Mô phỏng kịch bản What-if: thay đổi giả định điểm môn sắp tới hoặc cải thiện môn điểm thấp.</td>
              <td>Scenario Engine</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-12">
              <td><code>F4.12</code></td>
              <td><strong>Conduct Score Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Quản lý điểm rèn luyện tự đánh giá và chính thức theo học kỳ, xếp loại theo quy chế.</td>
              <td><code>conductRecords</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-13">
              <td><code>F4.13</code></td>
              <td><strong>Activity Evidence Management</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Quản lý hoạt động phong trào và tệp ảnh/PDF minh chứng rèn luyện. Liên kết với TV5.</td>
              <td><code>activities</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-14">
              <td><code>F4.14</code></td>
              <td><strong>Semester Registration Planner</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Lập phương án đăng ký môn kỳ tới: kiểm tra giới hạn tín chỉ, môn tiên quyết, trùng lịch.</td>
              <td>Registration Validator</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f4-15">
              <td><code>F4.15</code></td>
              <td><strong>Graduation Progress Tracker</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Theo dõi số tín chỉ tích lũy, các nhóm môn còn thiếu và tiến độ đạt chuẩn đầu ra.</td>
              <td>Progress Aggregator</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f4-16">
              <td><code>F4.16</code></td>
              <td><strong>Academic Performance Report</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Biểu đồ trực quan diễn tiến GPA, điểm rèn luyện và kết quả tích lũy qua các học kỳ.</td>
              <td>Charts & Summary</td>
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
        Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV4:
      </p>

      {screens_html}
    </section>

    <!-- D. FORMULAS GUIDE -->
    <section class="doc-section" id="formulas-guide">
      <div class="doc-section-title">
        <span>D. Công thức Toán học & Quy chế Đào tạo tín chỉ</span>
        <span class="badge badge-confirmed">Deterministic Math</span>
      </div>

      <p>
        Tất cả các tính toán học vụ trong UniFlow đều được bảo đảm tính chính xác tuyệt đối thông qua các công thức toán học chính thức:
      </p>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Chi tiết Màn hình Tính Điểm cần đạt & Mô phỏng Mục tiêu tốt nghiệp</span>
          <span class="badge badge-confirmed">UI Detail Reference</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Chi tiết màn hình Target Score Calculator: Sinh viên nhập mục tiêu điểm chữ, hệ thống tự tính điểm thi cần đạt">
          <img src="../uniflow-assets/detail-grade-target.png" alt="Chi tiết tính điểm cần đạt TV4">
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
          Hình 6.2: Giao diện tính điểm thi cần đạt: Hiển thị các điểm thành phần đã có, tỷ trọng còn lại và mức điểm thi cuối kỳ bắt buộc phải đạt để chạm mốc mục tiêu.
        </div>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">1. Công thức tính GPA tích lũy chuẩn</div>
        <p>
          Điểm trung bình chung tích lũy (GPA) được tính bằng tổng tích số giữa số tín chỉ môn học và điểm số theo thang điểm 4 của môn đó, chia cho tổng số tín chỉ tích lũy:
        </p>
        <div class="folder-tree-card">
          <div class="folder-tree-header">
            <span class="title">GPA Formula Implementation</span>
            <button class="btn-copy-code" data-copy="#code-gpa-formula">Copy code</button>
          </div>
          <pre class="folder-tree-body" id="code-gpa-formula"><code>// GPA = sum(credit_i * gradePoint_i) / sum(credit_i)
fun calculateGpa(courses: List&lt;CourseAttempt&gt;): Double {{
    val eligible = courses.filter {{ it.countsTowardGpa &amp;&amp; it.gradePoint != null }}
    val totalCredits = eligible.sumOf {{ it.credits }}
    if (totalCredits == 0) return 0.0
    val totalQualityPoints = eligible.sumOf {{ it.credits * it.gradePoint!! }}
    return (totalQualityPoints / totalCredits).round(2)
}}</code></pre>
        </div>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">2. Công thức Graduation Goal Simulator</div>
        <p>
          Tính điểm trung bình cần đạt trên toàn bộ các tín chỉ còn lại để chạm mục tiêu GPA tốt nghiệp:
        </p>
        <div class="folder-tree-card">
          <div class="folder-tree-header">
            <span class="title">Graduation Goal Simulator Formula</span>
            <button class="btn-copy-code" data-copy="#code-grad-sim">Copy code</button>
          </div>
          <pre class="folder-tree-body" id="code-grad-sim"><code>fun calculateRequiredAverage(
    targetGpa: Double,
    totalGpaCredits: Int,
    currentQualityPoints: Double,
    completedGpaCredits: Int
): SimulationResult {{
    val remainingCredits = totalGpaCredits - completedGpaCredits
    if (remainingCredits &lt;= 0) {{
        val currentGpa = currentQualityPoints / completedGpaCredits
        return SimulationResult(isFeasible = currentGpa &gt;= targetGpa, requiredAverage = 0.0)
    }}
    val targetTotalPoints = targetGpa * totalGpaCredits
    val pointsNeeded = targetTotalPoints - currentQualityPoints
    val requiredAvg = pointsNeeded / remainingCredits

    return if (requiredAvg &gt; 4.0) {{
        SimulationResult(isFeasible = false, requiredAverage = requiredAvg.round(2)) // Báo không khả thi
    }} else {{
        SimulationResult(isFeasible = true, requiredAverage = maxOf(0.0, requiredAvg).round(2))
    }}
}}</code></pre>
        </div>
      </div>
    </section>

    <!-- E. IMPLEMENTATION GUIDE -->
    <section class="doc-section" id="implementation-guide">
      <div class="doc-section-title">
        <span>E. Hướng dẫn kỹ thuật & Đồ thị môn tiên quyết</span>
        <span class="badge badge-confirmed">Graph Logic</span>
      </div>

      <p>
        Mối quan hệ môn học được mô hình hóa dưới dạng <strong>Directed Acyclic Graph (DAG)</strong>:
      </p>
      <ul>
        <li><strong>Môn tiên quyết (Prerequisite):</strong> Sinh viên <em>bắt buộc phải qua môn A</em> (Điểm hệ 4 &gt;= 1.0) mới được đăng ký môn B.</li>
        <li><strong>Môn học trước (Pre-course):</strong> Sinh viên phải từng học môn A (có điểm thi, không bắt buộc phải qua) mới được học môn B.</li>
        <li><strong>Môn song hành (Co-requisite):</strong> Môn A và môn B có thể đăng ký cùng trong một học kỳ.</li>
      </ul>
    </section>

    <!-- F. NON-AI STRATEGY -->
    <section class="doc-section" id="non-ai-strategy">
      <div class="doc-section-title">
        <span>F. Chiến lược Nghiêm ngặt: Không dùng Generative AI trong MVP</span>
        <span class="badge badge-confirmed">No AI in MVP</span>
      </div>

      <div class="callout callout-warning">
        <div class="callout-icon">⚖️</div>
        <div class="callout-body">
          <div class="callout-title">Quyết định kiến trúc chính thức của TV4</div>
          <p style="margin: 0;">
            1. <strong>Độ chính xác tuyệt đối:</strong> Điểm số, GPA và điều kiện tốt nghiệp của sinh viên là dữ liệu nhạy cảm, không được phép có sai số hoặc "ảo giác" (hallucination) từ mô hình ngôn ngữ lớn.<br>
            2. <strong>100% Thuật toán toán học:</strong> Toàn bộ các bài toán tính điểm, mô phỏng GPA, kiểm tra môn tiên quyết đều sử dụng công thức toán học và cấu trúc dữ liệu thuần túy (Pure Kotlin).<br>
            3. <strong>Tính năng Syllabus Analyzer:</strong> Hoãn trích xuất AI trong giai đoạn MVP; sinh viên tự nhập tỷ trọng điểm theo form hướng dẫn đơn giản.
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
          <span class="title">📁 feature/performance/</span>
          <button class="btn-copy-code" data-copy="#code-tree-tv4">Copy cấu trúc</button>
        </div>
        <pre class="folder-tree-body" id="code-tree-tv4"><code>android/app/src/main/java/vn/hcmus/uniflow/feature/performance/
├── ui/
│   ├── roadmap/
│   │   ├── AcademicRoadmapScreen.kt     # Màn hình 4.1 Khung CTĐT & Lộ trình
│   │   └── RoadmapViewModel.kt
│   ├── assessment/
│   │   ├── CourseResultsScreen.kt       # Màn hình 4.2 Nhập điểm thành phần
│   │   └── AssessmentViewModel.kt
│   ├── simulator/
│   │   ├── GpaSimulatorScreen.kt        # Màn hình 4.3 GPA & Mục tiêu tốt nghiệp
│   │   └── SimulatorViewModel.kt
│   ├── conduct/
│   │   ├── ConductScoreScreen.kt        # Màn hình 4.4 Điểm rèn luyện & Minh chứng
│   │   └── ConductViewModel.kt
│   ├── planner/
│   │   ├── SemesterPlannerScreen.kt     # Màn hình 4.5 Kế hoạch đăng ký môn
│   │   └── PlannerViewModel.kt
│   └── navigation/
│       └── PerformanceNavGraph.kt       # Điều hướng nội bộ TV4
├── domain/
│   ├── model/
│   │   ├── Course.kt                    # Entity môn học dùng chung
│   │   ├── CourseAttempt.kt             # Entity lần học và điểm số
│   │   └── GraduationGoal.kt            # Entity mục tiêu tốt nghiệp
│   └── usecase/
│       ├── CalculateGpaUseCase.kt       # UseCase tính GPA học kỳ/tích lũy
│       ├── SimulateGraduationUseCase.kt # UseCase mô phỏng điểm cần đạt
│       └── ValidatePrerequisiteUseCase.kt # UseCase kiểm tra môn tiên quyết
└── tests/
    ├── GpaCalculationTest.kt            # Unit test hơn 20 test case tính điểm
    └── PrerequisiteGraphTest.kt         # Unit test kiểm tra đồ thị môn học</code></pre>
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
              <td><code>courses</code></td>
              <td>
                <code>id</code>: String<br>
                <code>code</code>: String (Mã môn: CSC10001)<br>
                <code>name</code>: String (Tên môn)<br>
                <code>credits</code>: Int (Số tín chỉ: 4)<br>
                <code>semester</code>: String (HK1_2026_2027)
              </td>
              <td>
                <strong>TV4 là Owner chính:</strong> Quản lý danh mục môn học. TV1 (TKB), TV2 (Tài liệu) và TV3 (Đồ án) liên kết qua <code>courseId</code>.
              </td>
            </tr>
            <tr>
              <td><code>courseAttempts</code></td>
              <td>
                <code>id</code>: String<br>
                <code>userId</code>: String<br>
                <code>courseId</code>: String<br>
                <code>score10</code>: Double?<br>
                <code>score4</code>: Double?<br>
                <code>letterGrade</code>: String? ("A", "B+", "F")<br>
                <code>isPassed</code>: Boolean<br>
                <code>countsTowardGpa</code>: Boolean
              </td>
              <td>
                Lưu trữ lịch sử học tập cá nhân; cung cấp cho <strong>TV5 Eligibility Checker</strong> đối chiếu điều kiện GPA xin học bổng.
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
          <input type="checkbox" id="tv4_chk_1" class="checklist-checkbox">
          <label for="tv4_chk_1" class="checklist-label"><strong>[P0] Setup:</strong> Hoàn thiện skeleton package <code>feature/performance</code> và kết nối vào <code>RootNavGraph.kt</code>.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv4_chk_2" class="checklist-checkbox">
          <label for="tv4_chk_2" class="checklist-label"><strong>[P0] Course Contract:</strong> Tạo collection <code>courses</code> dùng chung cho toàn bộ dự án.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv4_chk_3" class="checklist-checkbox">
          <label for="tv4_chk_3" class="checklist-label"><strong>[P0] GPA Calculator:</strong> Triển khai thuật toán tính GPA tích lũy thang 4 và 10 kèm bộ Unit Test.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv4_chk_4" class="checklist-checkbox">
          <label for="tv4_chk_4" class="checklist-label"><strong>[P0] Goal Simulator:</strong> Hoàn thành công cụ mô phỏng điểm trung bình cần đạt cho các tín chỉ còn lại (Màn hình 4.3).</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv4_chk_5" class="checklist-checkbox">
          <label for="tv4_chk_5" class="checklist-label"><strong>[P0] Conduct Score:</strong> Quản lý điểm rèn luyện sinh viên theo từng kỳ học (Màn hình 4.4).</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv4_chk_6" class="checklist-checkbox">
          <label for="tv4_chk_6" class="checklist-label"><strong>[P1] Prerequisite Graph:</strong> Kiểm tra ràng buộc môn tiên quyết khi lập kế hoạch đăng ký môn.</label>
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
              <td><code>TC-TV4-01</code></td>
              <td>Mô phỏng GPA đạt mục tiêu khả thi</td>
              <td>Đã có 80/130 tín chỉ, GPA 3.42, mục tiêu Xuất sắc 3.60 trên 50 tín chỉ còn lại</td>
              <td>Hệ thống trả về điểm trung bình cần đạt: <strong>3.89</strong> (Khả thi, hiển thị nhãn xanh)</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV4-02</code></td>
              <td>Mô phỏng GPA mục tiêu không khả thi</td>
              <td>Đã có 100/130 tín chỉ, GPA 2.80, mục tiêu Xuất sắc 3.60 trên 30 tín chỉ còn lại</td>
              <td>Điểm cần đạt &gt; 4.0 ➔ Báo đỏ "Mục tiêu không khả thi trong số tín chỉ còn lại"</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV4-03</code></td>
              <td>Tính điểm thi cuối kỳ cần đạt</td>
              <td>Điểm quá trình 8.0 (30%), Giữa kỳ 7.0 (20%), Cuối kỳ (50%), Mục tiêu điểm A (8.5)</td>
              <td>Điểm thi cuối kỳ cần đạt = (8.5 - 3.8) / 0.5 = <strong>9.4</strong></td>
              <td>Formula Test</td>
            </tr>
            <tr>
              <td><code>TC-TV4-04</code></td>
              <td>Kiểm tra môn tiên quyết chưa đạt</td>
              <td>Đăng ký môn "Cấu trúc dữ liệu" nhưng môn "Nhập môn lập trình" có điểm F (0.0)</td>
              <td>Hệ thống chặn không cho đưa vào kế hoạch đăng ký và hiện cảnh báo vi phạm tiên quyết</td>
              <td>Logic Test</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
    """

    full_html = render_html_page(
        title="TV4 – Trương Lê Vũ Hoàng · Academic Performance",
        active_key="tv4",
        content_html=content,
        toc_items=toc_items,
        is_member_page=True
    )

    out_path = os.path.join(MEMBERS_DIR, 'tv4-performance.html')
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write(full_html)
    print(f"Generated: {out_path} ({len(full_html)} bytes)")

if __name__ == '__main__':
    generate_tv4_page()
