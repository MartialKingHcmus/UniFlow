raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
"""
TV3 Page Generator: Project & Team Management
Member: Huỳnh Vĩnh An (24120162)
Package: feature/project
"""

import os
from build_docs_site import render_html_page, ROOT_DIR, MEMBERS_DIR
from generate_member_pages import render_screen_card

def generate_tv3_page():
    toc_items = [
        {"id": "member-overview", "title": "A. Tổng quan TV3"},
        {"id": "features-list", "title": "B. Danh mục tính năng (18)"},
        {"id": "screens-spec", "title": "C. Đặc tả 5 màn hình Android"},
        {"id": "task-review-flow", "title": "D. Quy trình Nộp bài & Duyệt Task"},
        {"id": "implementation-guide", "title": "E. Hướng dẫn kỹ thuật & Thuật toán"},
        {"id": "ai-fallback", "title": "F. AI Feasibility & Fallback"},
        {"id": "module-structure", "title": "G. Cấu trúc Package & Files"},
        {"id": "data-contracts", "title": "H. Data Model & Integration"},
        {"id": "checklist", "title": "I. Implementation Checklist"},
        {"id": "testing", "title": "J. Test Cases & Nghiệm thu"}
    ]

    screens_html = ""
    # Screen 3.1
    screens_html += render_screen_card(
        screen_num="3.1",
        screen_name="Project Workspace & Team",
        priority="P0 – MVP",
        feature_ids=["F3.01", "F3.02", "F3.03"],
        thumb_img="tv3-1.png",
        req_html="Không gian quản lý dự án đồ án môn học. Cho phép sinh viên tạo dự án mới, quản lý danh sách thành viên (Owner, Leader, Member), tạo mã mời có thời hạn (6 chữ số) và duyệt/từ chối yêu cầu tham gia nhóm.",
        impl_html="<strong>Firestore:</strong> Collection <code>projects</code> và subcollection <code>projectMembers</code>.<br><strong>Phân quyền:</strong> Chỉ Leader/Owner mới có quyền phê duyệt thành viên hoặc đổi thông tin dự án.<br><strong>Security:</strong> Mã mời sinh ngẫu nhiên kèm trường <code>expireAt</code>.",
        states=["Loading", "Success (Project Dashboard)", "Empty (Chưa tham gia dự án)", "Error"],
        flow_steps=["Tạo dự án mới", "Sinh mã mời nhóm", "Thành viên nhập mã", "Leader duyệt tham gia"],
        checklist_items=[
            "Tạo dự án thành công và tự động gán người tạo làm Leader",
            "Mã mời nhóm tự động hết hạn sau 48h hoặc do Leader làm mới",
            "Phân quyền chính xác: Member chỉ được xem và làm task, không được xóa dự án",
            "Liên kết đồ án trực tiếp với môn học tương ứng từ TV4"
        ]
    )

    # Screen 3.2
    screens_html += render_screen_card(
        screen_num="3.2",
        screen_name="Assignment Analyzer & Planner",
        priority="P1 – Phân hệ nâng cao",
        feature_ids=["F3.04", "F3.05", "F3.06"],
        thumb_img="tv3-2.png",
        req_html="Phân tích đề bài đồ án và lập kế hoạch công việc. Sinh viên tải lên file PDF đề bài hoặc dán yêu cầu, Gemini AI trích xuất danh sách sản phẩm cần nộp (Deliverables) và gợi ý cây công việc bản nháp (Draft WBS) để trưởng nhóm chỉnh sửa trước khi tạo task chính thức.",
        impl_html="<strong>AI Backend:</strong> Cloud Function <code>analyzeAssignment</code> gọi Gemini 1.5/2.0 với JSON Schema.<br><strong>Output:</strong> <code>requirements[]</code>, <code>deliverables[]</code>, <code>suggestedTasks[]</code>.<br><strong>Quy tắc:</strong> Tuyệt đối không tự động phân công hoặc chấm điểm năng lực thành viên bằng AI.",
        states=["Loading (AI Reading PDF...)", "Success (Draft WBS Preview)", "Empty", "Error (Fallback to Manual WBS)"],
        flow_steps=["Tải PDF đề bài", "Cloud Function phân tích", "Hiển thị bản nháp WBS", "Leader chỉnh sửa & phê duyệt", "Tạo Batch Task"],
        checklist_items=[
            "AI trích xuất chính xác các mốc nộp bài và tiêu chí đánh giá trong đề bài",
            "Giao diện cho phép Leader sửa tên task, thời lượng dự kiến và người nhận trước khi tạo",
            "Ngăn chặn tạo trùng lặp task khi chạy lại tính năng phân tích",
            "Cung cấp template WBS mẫu cho các loại đồ án CNTT (Mobile, Web, AI)"
        ]
    )

    # Screen 3.3
    screens_html += render_screen_card(
        screen_num="3.3",
        screen_name="Kanban Task Board & Task Detail",
        priority="P0 – MVP",
        feature_ids=["F3.07", "F3.08", "F3.11", "F3.12"],
        thumb_img="tv3-3.png",
        req_html="Bảng công việc trực quan theo phương pháp Kanban gồm 5 cột trạng thái: To Do, In Progress, Review, Done, Blocked. Chạm vào task để mở màn hình chi tiết quản lý checklist công việc nhỏ, thảo luận comment, tệp đính kèm và hạn nộp.",
        impl_html="<strong>Firestore:</strong> Collection <code>tasks</code> với query lọc theo <code>projectId</code> và sắp xếp theo <code>status</code>.<br><strong>UI:</strong> Jetpack Compose HorizontalPager kết hợp LazyColumn cho từng cột trạng thái.<br><strong>Real-time:</strong> Lắng nghe thay đổi qua SnapshotListener để cập nhật bảng tức thì khi có thành viên kéo task.",
        states=["Loading (Shimmer Board)", "Success (5-Column Kanban)", "Empty (Cột không có task)", "Error"],
        flow_steps=["Xem bảng Kanban", "Kéo/Chuyển trạng thái task", "Mở Task Detail", "Cập nhật Checklist & File nộp"],
        checklist_items=[
            "Hiển thị đầy đủ 5 cột trạng thái chuẩn: To Do, In Progress, Review, Done, Blocked",
            "Thành viên chỉ được chuyển task của mình sang Review khi đã nộp sản phẩm",
            "Checklist con trong task cập nhật thanh tiến trình % hoàn thành tự động",
            "Bình luận (Comments) trong task hiển thị theo thứ tự thời gian thực"
        ]
    )

    # Screen 3.4
    screens_html += render_screen_card(
        screen_num="3.4",
        screen_name="Smart Meeting Scheduler",
        priority="P1 – Phân hệ nâng cao",
        feature_ids=["F3.09", "F3.10"],
        thumb_img="tv3-4.png",
        req_html="Tìm lịch họp nhóm thông minh và theo dõi mốc tiến độ (Milestone Timeline). Thuật toán tự động đối chiếu các khoảng thời gian rảnh giữa các thành viên (được chia sẻ từ TV1) và đề xuất các khung giờ họp tối ưu nhất mà không làm lộ lịch học cá nhân.",
        impl_html="<strong>Thuật toán:</strong> Pure Kotlin Algorithm C03 giao tập các khoảng rảnh (Interval Intersection).<br><strong>Bảo mật:</strong> Chỉ chia sẻ trạng thái rảnh/bận (Free/Busy), không công khai tên môn học hay sự kiện riêng tư.<br><strong>Đầu ra:</strong> Tạo sự kiện họp nhóm tự động đồng bộ sang Calendar của TV1.",
        states=["Loading (Calculating Overlaps)", "Success (Proposed Slots)", "Empty (Không tìm thấy giờ rảnh chung 100%)", "Error"],
        flow_steps=["Chọn Ngày & Thời lượng họp", "Giao các khoảng rảnh", "Đề xuất khung giờ họp", "Bỏ phiếu / Xác nhận", "Đồng bộ Calendar"],
        checklist_items=[
            "Tìm chính xác các khung giờ rảnh chung có đầy đủ tất cả thành viên",
            "Nếu không có giờ rảnh 100%, đề xuất khung giờ có nhiều người rảnh nhất kèm danh sách người bận",
            "Xác nhận lịch họp tự động gửi thông báo đến các thành viên trong nhóm",
            "Timeline đồ án hiển thị rõ ràng các mốc nộp bài quan trọng"
        ]
    )

    # Screen 3.5
    screens_html += render_screen_card(
        screen_num="3.5",
        screen_name="Team Progress & Risk Detection",
        priority="P0 (Dashboard) / P1 (Risk)",
        feature_ids=["F3.14", "F3.15", "F3.16", "F3.17", "F3.18"],
        thumb_img="tv3-5.png",
        req_html="Bảng điều khiển tiến độ đồ án và cảnh báo rủi ro trễ hạn. Thống kê tỷ lệ hoàn thành task, khối lượng công việc phân bổ giữa các thành viên (số task/giờ ước tính) và kích hoạt cảnh báo đỏ khi có task quan trọng sắp trễ hạn bằng thuật toán quy tắc.",
        impl_html="<strong>Phát hiện rủi ro:</strong> Rule-based Algorithm (không dùng AI để đảm bảo khách quan).<br><strong>Quy tắc cảnh báo:</strong> Task còn &lt; 48h nhưng trạng thái vẫn là To Do, hoặc số task quá hạn &gt; 2.<br><strong>Công bằng:</strong> Không xếp hạng hay phán xét năng lực chủ quan của thành viên.",
        states=["Loading", "Success (Progress Charts)", "Empty (Chưa có dữ liệu tiến độ)", "Error"],
        flow_steps=["Thống kê trạng thái task", "Đo lường tiến độ % đồ án", "Chạy Rule kiểm tra rủi ro", "Hiển thị cảnh báo đỏ"],
        checklist_items=[
            "Biểu đồ phân bổ trạng thái task (Done, In Progress, Overdue) chính xác",
            "Thống kê giờ làm việc dự kiến minh bạch, không phán xét năng lực",
            "Cảnh báo rủi ro kịp thời trước deadline đồ án ít nhất 3 ngày",
            "Checklist nộp bài cuối kỳ (Final Submission Checklist) đối chiếu đủ sản phẩm"
        ]
    )

    content = f"""
    <!-- A. MEMBER OVERVIEW -->
    <section class="doc-section" id="member-overview">
      <div class="member-header">
        <div class="member-avatar-badge tv3">03</div>
        <div class="member-meta">
          <div style="font-size: 0.8rem; font-weight: 700; color: var(--color-tv3); text-transform: uppercase; letter-spacing: 0.05em;">
            MEMBER WORKSPACE · TV3
          </div>
          <h1>Project & Team Management</h1>
          <div class="member-details-row">
            <span><strong>Huỳnh Vĩnh An</strong> · MSSV: <code>24120162</code></span>
            <span>·</span>
            <span class="package-pill">package vn.hcmus.uniflow.feature.project</span>
          </div>
        </div>
      </div>

      <!-- Quick Nav Pills -->
      <div class="member-nav-pills">
        <a href="#member-overview" class="pill-btn active">Overview</a>
        <a href="#features-list" class="pill-btn">Features (18)</a>
        <a href="#screens-spec" class="pill-btn">5 Screens Spec</a>
        <a href="#task-review-flow" class="pill-btn" style="border-color: var(--color-tv3); color: var(--color-tv3-light);">★ Task Review Flow</a>
        <a href="#implementation-guide" class="pill-btn">Algorithms & Meeting</a>
        <a href="#ai-fallback" class="pill-btn">AI Fallback</a>
        <a href="#module-structure" class="pill-btn">Folder Structure</a>
        <a href="#testing" class="pill-btn">Testing</a>
      </div>

      <div class="callout callout-info">
        <div class="callout-icon">👥</div>
        <div class="callout-body">
          <div class="callout-title">Mục tiêu nghiệp vụ của TV3</div>
          <p style="margin: 0;">
            Giải quyết triệt để vấn đề "làm việc nhóm kém hiệu quả", trễ deadline đồ án môn học và khó xếp lịch họp nhóm.
            Cung cấp <strong>bảng công việc Kanban thời gian thực</strong>, <strong>thuật toán tìm giờ họp chung thông minh</strong>,
            hỗ trợ phân tích đề bài đồ án bằng Gemini AI, và <strong>quy trình nộp bài & duyệt task chặt chẽ</strong> giữa Leader và Member.
          </p>
        </div>
      </div>

      <!-- Diagram Overview -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>TV3 — Bộ mockup tổng hợp 5 màn hình Android chính</span>
          <span class="badge badge-confirmed">UI Overview</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Tổng hợp 5 màn hình Android chính của phân hệ Project & Team Management (TV3)">
          <img src="../uniflow-assets/tv3-overview.png" alt="TV3 Tổng hợp 5 màn hình">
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
          Hình 5.1: Toàn bộ 5 màn hình chính TV3: (3.1) Project Workspace ➔ (3.2) Assignment Planner ➔ (3.3) Kanban Board ➔ (3.4) Meeting Scheduler ➔ (3.5) Team Progress & Risk.
        </div>
      </div>
    </section>

    <!-- B. FEATURES LIST -->
    <section class="doc-section" id="features-list">
      <div class="doc-section-title">
        <span>B. Danh mục 18 Tính năng nghiệp vụ (Baseline v3.1)</span>
        <span class="badge" style="background: var(--color-tv3-bg); color: var(--color-tv3);">18 Features</span>
      </div>

      <!-- Filter Bar -->
      <div class="feature-filters-bar">
        <div class="filter-btn-group">
          <button class="filter-btn active" data-filter="all">Tất cả (18)</button>
          <button class="filter-btn" data-filter="P0">P0 – MVP (7)</button>
          <button class="filter-btn" data-filter="P1">P1 – Nâng cao (10)</button>
          <button class="filter-btn" data-filter="P2">P2 – Mở rộng (1)</button>
        </div>
        <div class="feature-search-box">
          <span class="feature-search-icon">🔍</span>
          <input type="text" id="feature-search-input" class="feature-search-input" placeholder="Lọc theo mã F3.xx hoặc tên...">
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
            <tr class="feature-row" data-priority="P0" id="f3-01">
              <td><code>F3.01</code></td>
              <td><strong>Project Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>CRUD dự án đồ án: tên, mô tả, môn học liên kết (từ TV4), deadline tổng, trạng thái hoạt động.</td>
              <td><code>projects</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f3-02">
              <td><code>F3.02</code></td>
              <td><strong>Team Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Quản lý vai trò trong nhóm: Owner, Leader, Member; phân quyền thao tác trên task và dự án.</td>
              <td><code>projectMembers</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f3-03">
              <td><code>F3.03</code></td>
              <td><strong>Project Invitation</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Sinh mã mời nhóm 6 chữ số có thời hạn; hỗ trợ thành viên nhập mã xin vào nhóm và Leader phê duyệt.</td>
              <td><code>invitations</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-04">
              <td><code>F3.04</code></td>
              <td><strong>Assignment Analyzer</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Gemini đọc PDF đề bài đồ án, trích xuất danh sách yêu cầu kỹ thuật và sản phẩm cần nộp (Deliverables).</td>
              <td>Cloud Functions, Gemini API</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-05">
              <td><code>F3.05</code></td>
              <td><strong>Project Planner</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Tạo cây công việc bản nháp (Draft WBS) từ kết quả F3.04; Leader chỉnh sửa, phân bổ task trước khi lưu chính thức.</td>
              <td><code>tasks</code> (Draft Batch)</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-06">
              <td><code>F3.06</code></td>
              <td><strong>Smart Task Allocation</strong></td>
              <td><span class="badge badge-p0">P0 Thủ công / P1 Rule</span></td>
              <td>Trưởng nhóm phân công công việc; hệ thống gợi ý dựa trên kỹ năng tự khai báo và số giờ còn khả dụng. Không dùng AI.</td>
              <td>Rule-based Suggestion</td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f3-07">
              <td><code>F3.07</code></td>
              <td><strong>Kanban Task Board</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Bảng Kanban trực quan 5 cột: To Do, In Progress, Review, Done, Blocked. Đồng bộ trạng thái theo thời gian thực.</td>
              <td><code>tasks</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f3-08">
              <td><code>F3.08</code></td>
              <td><strong>Task Detail Management</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>CRUD chi tiết task: mô tả, người phụ trách, priority, checklist con, deadline, tệp đính kèm và lịch sử sửa đổi.</td>
              <td><code>tasks</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f3-09">
              <td><code>F3.09</code></td>
              <td><strong>Milestone & Timeline</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Quản lý các cột mốc quan trọng của đồ án, liên kết các task phụ thuộc và đo lường % tiến độ mốc.</td>
              <td><code>milestones</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-10">
              <td><code>F3.10</code></td>
              <td><strong>Smart Meeting Scheduler</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Giao tập các khoảng thời gian rảnh giữa các thành viên (từ TV1), tự động đề xuất khung giờ họp nhóm tối ưu nhất.</td>
              <td>Thuật toán C03 Interval Intersection</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-11">
              <td><code>F3.11</code></td>
              <td><strong>Team Discussion</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Kênh bình luận trực tiếp bên trong từng task để trao đổi giải pháp; không xây dựng chat app toàn diện.</td>
              <td><code>taskComments</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-12">
              <td><code>F3.12</code></td>
              <td><strong>Project Resource Management</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Quản lý tài nguyên dự án: liên kết link GitHub repository, tài liệu tham khảo Google Drive/Storage.</td>
              <td><code>projectResources</code></td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-13">
              <td><code>F3.13</code></td>
              <td><strong>Task Submission & Review</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Thành viên nộp link/file sản phẩm để chuyển task sang Review; Leader duyệt hoàn thành hoặc yêu cầu chỉnh sửa.</td>
              <td><code>taskSubmissions</code></td>
            </tr>
            <tr class="feature-row" data-priority="P0" id="f3-14">
              <td><code>F3.14</code></td>
              <td><strong>Team Progress Dashboard</strong></td>
              <td><span class="badge badge-p0">P0 – MVP</span></td>
              <td>Thống kê tổng quan tỷ lệ hoàn thành task, số task trễ hạn, tiến độ hoàn thành các mốc milestone.</td>
              <td>Client Aggregation</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-15">
              <td><code>F3.15</code></td>
              <td><strong>Member Workload Tracking</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Thống kê số lượng task và tổng giờ ước tính đã phân bổ cho từng thành viên; không xếp hạng năng lực cá nhân.</td>
              <td>Client Aggregation</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-16">
              <td><code>F3.16</code></td>
              <td><strong>Project Risk Detection</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Thuật toán quy tắc (Rule-based) cảnh báo nguy cơ trễ hạn khi task quan trọng chưa bắt đầu trước deadline &lt; 48h.</td>
              <td>Rule-based Engine</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-17">
              <td><code>F3.17</code></td>
              <td><strong>Project Progress Report</strong></td>
              <td><span class="badge badge-p1">P1 CSV / P2 PDF</span></td>
              <td>Xuất bảng tổng kết tiến độ công việc dạng CSV/PDF đơn giản phục vụ báo cáo cho giảng viên hướng dẫn.</td>
              <td>CSV Generator</td>
            </tr>
            <tr class="feature-row" data-priority="P1" id="f3-18">
              <td><code>F3.18</code></td>
              <td><strong>Final Submission Checklist</strong></td>
              <td><span class="badge badge-p1">P1</span></td>
              <td>Checklist đối chiếu toàn bộ các sản phẩm bắt buộc phải nộp theo đề bài trước ngày bảo vệ đồ án.</td>
              <td><code>submissionChecklists</code></td>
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
        Dưới đây là đặc tả kỹ thuật chi tiết của 5 màn hình chính thuộc phân hệ TV3:
      </p>

      {screens_html}
    </section>

    <!-- D. TASK REVIEW FLOW -->
    <section class="doc-section" id="task-review-flow">
      <div class="doc-section-title">
        <span>D. Quy trình Nộp bài & Duyệt Task Chặt chẽ</span>
        <span class="badge badge-confirmed">Workflow Spec</span>
      </div>

      <p>
        Để tránh tình trạng thành viên tự ý chuyển task sang <code>Done</code> khi chưa hoàn thành sản phẩm thật, UniFlow thiết lập quy trình kiểm duyệt 2 bước giữa Member và Leader:
      </p>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Chi tiết màn hình Nộp sản phẩm & Leader Phê duyệt</span>
          <span class="badge badge-confirmed">UI Detail Reference</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Quy trình Nộp sản phẩm & Review: Member đính kèm link/file kết quả, Leader kiểm tra và chọn Approve hoặc Request Changes">
          <img src="../uniflow-assets/detail-task-review.png" alt="Chi tiết nộp bài và duyệt task">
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
          Hình 5.2: Chi tiết màn hình Review: Member đính kèm link GitHub / file minh chứng ➔ Leader kiểm tra chất lượng ➔ Bấm <strong>Approve</strong> (chuyển sang Done) hoặc <strong>Request Changes</strong> kèm lý do (quay về In Progress).
        </div>
      </div>

      <div class="diagram-card">
        <div class="diagram-header">
          <span>Sơ đồ tổng thể luồng quản lý đồ án và cộng tác nhóm</span>
          <span class="badge badge-confirmed">Team Flow</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Luồng quản lý đồ án: Tạo dự án -> Mời thành viên -> Phân tích đề bài -> Kanban -> Lịch họp -> Nộp bài -> Nghiệm thu">
          <img src="../uniflow-assets/flow-project.png" alt="Sơ đồ luồng đồ án TV3">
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
          Hình 5.3: Chu trình làm việc nhóm trọn vẹn trong UniFlow: Từ khâu nhận đề bài đến ngày bảo vệ đồ án trước hội đồng.
        </div>
      </div>
    </section>

    <!-- E. IMPLEMENTATION GUIDE -->
    <section class="doc-section" id="implementation-guide">
      <div class="doc-section-title">
        <span>E. Hướng dẫn kỹ thuật & Thuật toán Smart Meeting</span>
        <span class="badge badge-confirmed">Engineering Guide</span>
      </div>

      <div class="doc-subsection">
        <div class="doc-subsection-title">Thuật toán tìm giờ họp chung C03 (Interval Intersection)</div>
        <p>
          Mỗi thành viên chia sẻ danh sách các khoảng thời gian rảnh trong ngày <code>FreeSlots_i = [[s_1, e_1], [s_2, e_2], ...]</code> được trích xuất từ phân hệ TV1.
        </p>
        <div class="folder-tree-card">
          <div class="folder-tree-header">
            <span class="title">Kotlin – Smart Meeting Intersection Algorithm</span>
            <button class="btn-copy-code" data-copy="#code-meeting">Copy code</button>
          </div>
          <pre class="folder-tree-body" id="code-meeting"><code>data class TimeInterval(val startMillis: Long, val endMillis: Long)

fun intersectTwoSlots(a: List&lt;TimeInterval&gt;, b: List&lt;TimeInterval&gt;): List&lt;TimeInterval&gt; {{
    val result = mutableListOf&lt;TimeInterval&gt;()
    var i = 0
    var j = 0
    while (i &lt; a.size &amp;&amp; j &lt; b.size) {{
        val start = maxOf(a[i].startMillis, b[j].startMillis)
        val end = minOf(a[i].endMillis, b[j].endMillis)
        if (start &lt; end) {{
            result.add(TimeInterval(start, end))
        }}
        if (a[i].endMillis &lt; b[j].endMillis) i++ else j++
    }}
    return result
}}

fun findGroupMeetingSlots(memberFreeSlots: List&lt;List&lt;TimeInterval&gt;&gt;, durationMinutes: Long): List&lt;TimeInterval&gt; {{
    if (memberFreeSlots.isEmpty()) return emptyList()
    var common = memberFreeSlots[0]
    for (idx in 1 until memberFreeSlots.size) {{
        common = intersectTwoSlots(common, memberFreeSlots[idx])
        if (common.isEmpty()) break
    }}
    val minDurationMillis = durationMinutes * 60 * 1000
    return common.filter {{ it.endMillis - it.startMillis &gt;= minDurationMillis }}
}}</code></pre>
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
          <div class="callout-title">Chức năng AI: F3.04 Assignment Analyzer</div>
          <p>
            <strong>Mục đích:</strong> Trích xuất sản phẩm nộp (Deliverables) và bản nháp task từ file PDF đề bài.<br>
            <strong>Phạm vi hạn chế:</strong> AI chỉ đóng vai trò trợ lý gợi ý (Drafting Assistant); không tự động tạo task chính thức khi Leader chưa xác nhận.<br>
            <strong>Tuyệt đối cấm:</strong> Không dùng AI để đánh giá năng lực, chấm điểm hay phân loại thành viên lười biếng/chăm chỉ.
          </p>
          <div class="callout-title" style="margin-top: 0.5rem; color: #a855f7;">Phương án Fallback bắt buộc không dùng AI:</div>
          <p style="margin: 0;">
            <em>(Nếu không giải quyết được bằng AI, hệ thống cung cấp sẵn các bộ Template WBS mẫu phân theo chuyên ngành: Đồ án Mobile App, Đồ án Web Fullstack, Đồ án Hệ điều hành/Mạng máy tính; Leader chỉ cần chọn template và chỉnh sửa tên task; thống nhất với nhóm trước khi đổi phạm vi.)</em>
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
          <span class="title">📁 feature/project/</span>
          <button class="btn-copy-code" data-copy="#code-tree-tv3">Copy cấu trúc</button>
        </div>
        <pre class="folder-tree-body" id="code-tree-tv3"><code>android/app/src/main/java/vn/hcmus/uniflow/feature/project/
├── ui/
│   ├── workspace/
│   │   ├── ProjectWorkspaceScreen.kt    # Màn hình 3.1 Quản lý đồ án & nhóm
│   │   ├── ProjectViewModel.kt
│   │   └── InvitationDialog.kt
│   ├── planner/
│   │   ├── AssignmentPlannerScreen.kt   # Màn hình 3.2 Phân tích đề & Draft WBS
│   │   └── PlannerViewModel.kt
│   ├── kanban/
│   │   ├── KanbanBoardScreen.kt         # Màn hình 3.3 Bảng Kanban & Task detail
│   │   ├── KanbanViewModel.kt
│   │   ├── TaskDetailScreen.kt
│   │   └── component/KanbanColumn.kt
│   ├── meeting/
│   │   ├── MeetingSchedulerScreen.kt    # Màn hình 3.4 Tìm giờ họp chung
│   │   └── MeetingViewModel.kt
│   ├── progress/
│   │   ├── TeamProgressScreen.kt        # Màn hình 3.5 Tiến độ & Cảnh báo rủi ro
│   │   └── ProgressViewModel.kt
│   └── navigation/
│       └── ProjectNavGraph.kt           # Điều hướng nội bộ TV3
├── domain/
│   ├── model/
│   │   ├── Project.kt                   # Entity dự án đồ án
│   │   ├── ProjectTask.kt               # Entity công việc
│   │   └── TeamMeeting.kt               # Entity cuộc họp nhóm
│   └── repository/
│       ├── ProjectRepository.kt
│       └── TaskRepository.kt
└── data/
    ├── datasource/
    │   ├── ProjectFirestoreDataSource.kt
    │   └── TaskFirestoreDataSource.kt
    └── repository/
        ├── ProjectRepositoryImpl.kt
        └── TaskRepositoryImpl.kt</code></pre>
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
              <td><code>projects</code></td>
              <td>
                <code>id</code>: String<br>
                <code>name</code>: String<br>
                <code>courseId</code>: String (Ref TV4)<br>
                <code>leaderId</code>: String<br>
                <code>memberIds</code>: List&lt;String&gt;<br>
                <code>dueAt</code>: Timestamp
              </td>
              <td>
                Chỉ Leader/Owner mới có quyền cập nhật thông tin dự án. Thành viên có trong <code>memberIds</code> có quyền đọc.
              </td>
            </tr>
            <tr>
              <td><code>tasks</code></td>
              <td>
                <code>id</code>: String<br>
                <code>projectId</code>: String<br>
                <code>title</code>: String<br>
                <code>assigneeId</code>: String?<br>
                <code>status</code>: "TODO"|"IN_PROGRESS"|"REVIEW"|"DONE"|"BLOCKED"<br>
                <code>dueAt</code>: Timestamp<br>
                <code>submissionUrl</code>: String?<br>
                <code>reviewComment</code>: String?
              </td>
              <td>
                <strong>TV1 Sync:</strong> Task có <code>dueAt</code> và <code>assigneeId == currentUser.uid</code> được tự động phản chiếu lên Academic Calendar của TV1.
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
          <input type="checkbox" id="tv3_chk_1" class="checklist-checkbox">
          <label for="tv3_chk_1" class="checklist-label"><strong>[P0] Setup:</strong> Hoàn thiện skeleton package <code>feature/project</code> và kết nối vào <code>RootNavGraph.kt</code>.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv3_chk_2" class="checklist-checkbox">
          <label for="tv3_chk_2" class="checklist-label"><strong>[P0] Kanban:</strong> Xây dựng bảng công việc Kanban 5 cột và thao tác kéo thả trạng thái.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv3_chk_3" class="checklist-checkbox">
          <label for="tv3_chk_3" class="checklist-label"><strong>[P0] Team Workspace:</strong> Quản lý danh sách thành viên và cơ chế mã mời nhóm 6 chữ số.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv3_chk_4" class="checklist-checkbox">
          <label for="tv3_chk_4" class="checklist-label"><strong>[P1] Meeting Scheduler:</strong> Triển khai thuật toán giao tập khoảng rảnh giữa các thành viên (Màn hình 3.4).</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv3_chk_5" class="checklist-checkbox">
          <label for="tv3_chk_5" class="checklist-label"><strong>[P1] Review Flow:</strong> Luồng nộp sản phẩm và Leader phê duyệt Approve / Request Changes.</label>
        </div>
        <div class="checklist-item">
          <input type="checkbox" id="tv3_chk_6" class="checklist-checkbox">
          <label for="tv3_chk_6" class="checklist-label"><strong>[P1] AI Assignment Analyzer:</strong> Cloud Function gọi Gemini trích xuất yêu cầu và bản nháp WBS.</label>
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
              <td><code>TC-TV3-01</code></td>
              <td>Tìm giờ họp chung khi có khung giờ rảnh 100%</td>
              <td>3 thành viên đều có khoảng rảnh [14:00 - 16:00] chiều thứ 7</td>
              <td>Thuật toán trả về slot [14:00 - 16:00], hiển thị nhãn "3/3 thành viên có mặt"</td>
              <td>Unit Test</td>
            </tr>
            <tr>
              <td><code>TC-TV3-02</code></td>
              <td>Member cố tình chuyển task sang Done mà không nộp bài</td>
              <td>Bấm chuyển trạng thái từ In Progress sang Done trực tiếp</td>
              <td>Hệ thống chặn lại, yêu cầu nộp link/file sản phẩm để chuyển sang Review trước</td>
              <td>Validation Test</td>
            </tr>
            <tr>
              <td><code>TC-TV3-03</code></td>
              <td>Mã mời nhóm hết hạn sau 48h</td>
              <td>Nhập mã mời được tạo từ 3 ngày trước</td>
              <td>Thông báo "Mã mời đã hết hạn, vui lòng liên hệ Leader để nhận mã mới"</td>
              <td>Security Test</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
    """

    full_html = render_html_page(
        title="TV3 – Huỳnh Vĩnh An · Project Management",
        active_key="tv3",
        content_html=content,
        toc_items=toc_items,
        is_member_page=True
    )

    out_path = os.path.join(MEMBERS_DIR, 'tv3-project.html')
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write(full_html)
    print(f"Generated: {out_path} ({len(full_html)} bytes)")

if __name__ == '__main__':
    generate_tv3_page()
