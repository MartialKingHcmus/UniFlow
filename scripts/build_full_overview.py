raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
# -*- coding: utf-8 -*-
"""
Builder for scripts/generate_overview_page.py
Produces complete index.html compliant with UniFlow Baseline v3.1 and final audit requirements.
"""

import sys

content = r'''"""
Generator for index.html (Project Overview)
Full Baseline v3.1 content, shared contracts, architecture, and diagrams
Audit and Correction Edition - Group 08: TabToCode
"""

import os
from build_docs_site import render_html_page, ROOT_DIR

def generate_index_html():
    toc_items = [
        {"id": "project-info", "title": "1. Thông tin dự án"},
        {"id": "product-overview", "title": "2. Tổng quan sản phẩm & Priority"},
        {"id": "team-overview", "title": "3. Phân công 5 thành viên"},
        {"id": "project-scope", "title": "4. Phạm vi, DoD & Nghiệm thu MVP"},
        {"id": "shared-architecture", "title": "5. Kiến trúc hệ thống chung"},
        {"id": "shared-ai", "title": "6. Chiến lược AI & Fallback"},
        {"id": "shared-storage", "title": "7. Lưu trữ tệp & Web Upload"},
        {"id": "shared-contracts", "title": "8. Shared Data Contracts"},
        {"id": "repo-structure", "title": "9. Cấu trúc Repository"},
        {"id": "dev-rules", "title": "10. Quy tắc phát triển"},
        {"id": "git-workflow", "title": "11. Quy trình Git & PR"},
        {"id": "milestones", "title": "12. Kế hoạch, Milestones & Checkpoint"},
        {"id": "risks-refs", "title": "13. Quyết định mở & Tham khảo"}
    ]

    content = """
    <!-- HERO SECTION (Target Wireframe Layout) -->
    <div class="overview-hero" style="margin-bottom: 2.5rem; padding-bottom: 2rem; border-bottom: 1px solid var(--border-default);">
      <div style="font-size: 0.85rem; color: var(--text-muted); margin-bottom: 0.5rem; font-weight: 500;">
        Documentation / Overview
      </div>
      <h1 style="font-size: 2.25rem; font-weight: 800; letter-spacing: -0.03em; margin-bottom: 0.5rem; color: var(--text-main);">
        Project Overview
      </h1>
      <p style="font-size: 1.05rem; color: var(--text-secondary); margin-bottom: 1.75rem;">
        Architecture, planning and development guidelines.
      </p>

      <!-- Stat Cards (5 Members · 25 Screens · 74 Features) -->
      <div class="stats-grid" style="margin: 0 0 2rem;">
        <div class="stat-card">
          <div class="stat-number" style="color: var(--accent-brand);">5</div>
          <div class="stat-label">Members</div>
        </div>
        <div class="stat-card">
          <div class="stat-number" style="color: var(--color-tv2);">25</div>
          <div class="stat-label">Screens</div>
        </div>
        <div class="stat-card">
          <div class="stat-number" style="color: #10b981;">74</div>
          <div class="stat-label">Features</div>
        </div>
      </div>

      <!-- Team Assignment Quick List -->
      <div style="margin-bottom: 2rem;">
        <div style="font-size: 1.1rem; font-weight: 700; color: var(--text-main); margin-bottom: 0.85rem;">
          Team Assignment
        </div>
        <div class="assignment-list" style="margin-top: 0;">
          <a href="members/tv1-academic.html" class="assignment-card tv1">
            <div class="assignment-info">
              <div class="assignment-title">Academic Planner</div>
              <div class="assignment-sub">5 main screens · TV1: Võ Minh Khoa</div>
            </div>
            <div class="assignment-arrow" style="font-size: 1.4rem; color: var(--text-muted);">›</div>
          </a>

          <a href="members/tv2-learning.html" class="assignment-card tv2">
            <div class="assignment-info">
              <div class="assignment-title">AI Learning</div>
              <div class="assignment-sub">5 main screens · TV2: Nguyễn Quốc Nam</div>
            </div>
            <div class="assignment-arrow" style="font-size: 1.4rem; color: var(--text-muted);">›</div>
          </a>

          <a href="members/tv3-project.html" class="assignment-card tv3">
            <div class="assignment-info">
              <div class="assignment-title">Project Management</div>
              <div class="assignment-sub">5 main screens · TV3: Huỳnh Vĩnh An</div>
            </div>
            <div class="assignment-arrow" style="font-size: 1.4rem; color: var(--text-muted);">›</div>
          </a>

          <a href="members/tv4-performance.html" class="assignment-card tv4">
            <div class="assignment-info">
              <div class="assignment-title">Academic Performance</div>
              <div class="assignment-sub">5 main screens · TV4: Trương Lê Vũ Hoàng</div>
            </div>
            <div class="assignment-arrow" style="font-size: 1.4rem; color: var(--text-muted);">›</div>
          </a>

          <a href="members/tv5-career.html" class="assignment-card tv5">
            <div class="assignment-info">
              <div class="assignment-title">Student Growth</div>
              <div class="assignment-sub">5 main screens · TV5: Trần Tiến Đạt</div>
            </div>
            <div class="assignment-arrow" style="font-size: 1.4rem; color: var(--text-muted);">›</div>
          </a>
        </div>
      </div>

      <!-- Shared Architecture Banner -->
      <div>
        <div style="font-size: 1.1rem; font-weight: 700; color: var(--text-main); margin-bottom: 0.85rem;">
          Shared Architecture
        </div>
        <div class="shared-arch-banner" style="margin: 0; background-color: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-lg); padding: 1.5rem; text-align: center;">
          <div class="arch-flow-icons" style="display: flex; align-items: center; justify-content: center; gap: 1rem; font-size: 1.5rem; margin-bottom: 0.5rem; color: var(--accent-brand);">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="2" width="14" height="20" rx="2" ry="2"></rect><line x1="12" y1="18" x2="12.01" y2="18"></line></svg>
            <span style="color: var(--text-muted); font-size: 1.1rem;">→</span>
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 10h-1.26A8 8 0 1 0 9 20h9a5 5 0 0 0 0-10z"></path></svg>
            <span style="color: var(--text-muted); font-size: 1.1rem;">→</span>
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><ellipse cx="12" cy="5" rx="9" ry="3"></ellipse><path d="M21 12c0 1.66-4 3-9 3s-9-1.34-9-3"></path><path d="M3 5v14c0 1.66 4 3 9 3s9-1.34 9-3V5"></path></svg>
          </div>
          <div class="arch-flow-text" style="font-size: 0.9rem; color: var(--text-secondary); font-weight: 500;">
            Android · Firebase · Shared Data
          </div>
        </div>
      </div>
    </div>

    <!-- 1. PROJECT INFO -->
    <section class="doc-section" id="project-info">
      <div style="margin-bottom: 1.5rem;">
        <span class="badge" style="background: var(--accent-brand-bg); color: var(--accent-brand); margin-bottom: 0.5rem;">
          CSC13009 – Mobile Application Development · Group 08: TabToCode
        </span>
        <h1 style="font-size: 2.5rem; margin-bottom: 0.5rem; letter-spacing: -0.03em;">UniFlow Developer Handbook</h1>
        <p style="font-size: 1.15rem; color: var(--text-secondary); max-width: 800px; margin-bottom: 1rem;">
          Hệ sinh thái hỗ trợ học tập toàn diện cho sinh viên đại học — <strong>From University to Career</strong>.
          Tài liệu đặc tả kiến trúc, phạm vi nghiệp vụ và hướng dẫn triển khai chuẩn hóa theo <strong>Baseline v3.1</strong>.
        </p>
      </div>

      <div class="callout callout-info">
        <div class="callout-icon">ℹ️</div>
        <div class="callout-body">
          <div class="callout-title">Thông tin học phần & Nhóm thực hiện chính thức</div>
          <p style="margin: 0;">
            <strong>Môn học:</strong> CSC13009 – Mobile Application Development (Phát triển Ứng dụng Di động) · <strong>Khoa:</strong> Công nghệ Thông tin - HCMUS.<br>
            <strong>Group ID:</strong> 08 | <strong>Group Name:</strong> TabToCode | <strong>Dự án:</strong> UniFlow.<br>
            <strong>Phiên bản tài liệu:</strong> Baseline v3.1 (Cập nhật 27/11/2026) — Nguồn thông tin chính thức duy nhất về kiến trúc và phạm vi.<br>
            <strong>Tech Lead:</strong> Chịu trách nhiệm kiến trúc tổng thể, hợp đồng dữ liệu dùng chung (Data Contracts), Firebase project/billing và quy trình Git review.
          </p>
        </div>
      </div>

      <div style="margin-top: 1.5rem;">
        <h3>Mục tiêu dự án, Đối tượng người dùng & Ranh giới hệ thống</h3>
        <p>
          Sinh viên đại học khối ngành STEM / Công nghệ Thông tin thường xuyên phải sử dụng nhiều công cụ phân mảnh (Google Calendar, Notion, Zalo, Trello, Excel, Facebook Groups) để quản lý lịch trình, đồ án, tài liệu và điểm số. UniFlow tập trung toàn bộ các nghiệp vụ này vào một ứng dụng Android native duy nhất, kết nối cơ sở dữ liệu chung thời gian thực trên Cloud Firestore.
        </p>
        <p>
          <strong>Ranh giới hệ thống (System Boundaries):</strong> UniFlow là ứng dụng hỗ trợ học tập và phát triển kỹ năng cá nhân. Ứng dụng <em>không</em> thay thế hệ thống Cổng thông tin đào tạo (Portal) của trường đại học, <em>không</em> can thiệp vào cơ sở dữ liệu điểm chính thức, và <em>không</em> xây dựng mạng xã hội chat thời gian thực phức tạp hay nền tảng tuyển dụng khép kín trong MVP.
        </p>
      </div>
    </section>

    <!-- 2. PRODUCT OVERVIEW & STATS -->
    <section class="doc-section" id="product-overview">
      <div class="doc-section-title">
        <span>2. Tổng quan sản phẩm & Priority Matrix</span>
        <span class="badge badge-confirmed">Baseline v3.1</span>
      </div>

      <p>
        UniFlow giải quyết triệt để 5 nhóm vấn đề thực tế của sinh viên trong suốt 4 năm học:
      </p>

      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 1rem; margin-bottom: 1.5rem;">
        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--color-tv1); margin-bottom: 0.5rem;">1. Quản lý thời gian & Lịch trình</h4>
          <p style="font-size: 0.875rem; margin: 0;">Lịch học, quét TKB bằng OCR, quét thông báo dời lịch/nghỉ học, phát hiện trùng lịch và gợi ý giờ học thông minh.</p>
        </div>
        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--color-tv2); margin-bottom: 0.5rem;">2. Tài liệu & Trợ lý học tập</h4>
          <p style="font-size: 0.875rem; margin: 0;">Thư viện môn học, kéo thả tài liệu từ laptop lên Web Upload, hỏi đáp tài liệu, sinh tóm tắt, flashcards và quiz ôn thi.</p>
        </div>
        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--color-tv3); margin-bottom: 0.5rem;">3. Quản lý đồ án & Nhóm</h4>
          <p style="font-size: 0.875rem; margin: 0;">Không gian làm việc nhóm, phân tích đề bài đồ án, bảng Kanban, tìm giờ họp chung và theo dõi tiến độ nộp bài.</p>
        </div>
        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--color-tv4); margin-bottom: 0.5rem;">4. Kết quả & Mục tiêu tốt nghiệp</h4>
          <p style="font-size: 0.875rem; margin: 0;">Theo dõi lộ trình đào tạo, đồ thị môn tiên quyết, tính điểm cần đạt, mô phỏng GPA tốt nghiệp Giỏi/Xuất sắc và điểm rèn luyện.</p>
        </div>
        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--color-tv5); margin-bottom: 0.5rem;">5. Phát triển kỹ năng & Nghề nghiệp</h4>
          <p style="font-size: 0.875rem; margin: 0;">Lộ trình sự nghiệp, đối chiếu kỹ năng với JD tuyển dụng, cổng thu thập học bổng/việc làm và quản lý hồ sơ ứng tuyển.</p>
        </div>
      </div>

      <!-- Data Flow Diagram -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>Sơ đồ liên kết dữ liệu và luồng phối hợp giữa 5 phân hệ</span>
          <span class="badge badge-confirmed">Data Flow Architecture</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Sơ đồ luồng dữ liệu tổng thể kết nối 5 phân hệ UniFlow">
          <img src="uniflow-assets/flow-overall.png" alt="Sơ đồ liên kết 5 phân hệ UniFlow">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line><line x1="11" y1="8" x2="11" y2="14"></line><line x1="8" y1="11" x2="14" y2="11"></line></svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 1.1: Luồng dữ liệu xuyên suốt giữa 5 phân hệ: Môn học (TV4) ➔ Lịch học & Lịch thi (TV1) ➔ Tài liệu & Ghi chú (TV2) ➔ Đồ án môn học & Nhóm (TV3) ➔ Kỹ năng & Hồ sơ việc làm (TV5).
        </div>
      </div>

      <!-- Priority Matrix & Dual Priority Explanation -->
      <div style="margin-top: 2rem;">
        <h3>Ma trận mức độ ưu tiên & Cơ chế tính toán Dual-Priority</h3>
        <p>
          UniFlow xác định chính xác <strong>74 Feature IDs (F1.01 đến F5.17)</strong>. Nhằm tối ưu hóa tiến độ làm đồ án theo phương pháp Agile/Scrum, các tính năng phức tạp được phân chia thành 2 pha triển khai rõ rệt (<strong>Dual-Priority</strong>):
        </p>

        <div class="table-responsive">
          <table class="data-table">
            <thead>
              <tr>
                <th>Feature ID</th>
                <th>Tên tính năng</th>
                <th>Phân hệ</th>
                <th>Mức ưu tiên Pha 1</th>
                <th>Mức ưu tiên Pha 2</th>
                <th>Giải thích phương thức triển khai</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td><code>F2.10</code></td>
                <td>Flashcards</td>
                <td>TV2 – Learning</td>
                <td><span class="badge badge-p0">P0 – Thủ công</span></td>
                <td><span class="badge badge-p1">P1 – AI sinh tự động</span></td>
                <td>P0 hoàn thành CRUD bộ thẻ học thủ công; P1 tích hợp Gemini sinh thẻ tự động từ PDF.</td>
              </tr>
              <tr>
                <td><code>F3.06</code></td>
                <td>Smart Task Allocation</td>
                <td>TV3 – Project</td>
                <td><span class="badge badge-p0">P0 – Thủ công</span></td>
                <td><span class="badge badge-p1">P1 – Rule-based</span></td>
                <td>P0 trưởng nhóm kéo thả giao việc; P1 gợi ý phân bổ dựa trên thời lượng và tải công việc hiện tại.</td>
              </tr>
              <tr>
                <td><code>F3.17</code></td>
                <td>Project Progress Report</td>
                <td>TV3 – Project</td>
                <td><span class="badge badge-p1">P1 – Xuất CSV</span></td>
                <td><span class="badge badge-p2">P2 – Xuất PDF</span></td>
                <td>P1 xuất bảng dữ liệu tiến độ định dạng CSV; P2 thiết kế template báo cáo đồ án dạng PDF.</td>
              </tr>
              <tr>
                <td><code>F5.04</code></td>
                <td>Job Description Analyzer</td>
                <td>TV5 – Career</td>
                <td><span class="badge badge-p0">P0 – Thủ công</span></td>
                <td><span class="badge badge-p2">P2 – AI trích xuất</span></td>
                <td>P0 lưu link JD và nhập danh sách kỹ năng tay; P2 tùy chọn gọi Information Extraction trích xuất kỹ năng.</td>
              </tr>
              <tr>
                <td><code>F5.10</code></td>
                <td>Opportunity Import</td>
                <td>TV5 – Career</td>
                <td><span class="badge badge-p0">P0 – Thủ công</span></td>
                <td><span class="badge badge-p2">P2 – AI trích xuất</span></td>
                <td>P0 form nhập thông tin học bổng/việc làm thủ công; P2 dùng AI hỗ trợ đọc từ poster ảnh hoặc link web.</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="callout callout-info" style="margin-top: 1rem;">
          <div class="callout-icon">📊</div>
          <div class="callout-body">
            <div class="callout-title">Quy tắc đếm số lượng tính năng trên Website & Bộ lọc</div>
            <p style="margin: 0;">
              • <strong>Tổng số định danh tính năng (Unique IDs):</strong> Đúng <strong>74 tính năng</strong>.<br>
              • <strong>Khi tính theo từng cấp độ ưu tiên:</strong> Các tính năng lưỡng mức được đếm trong cả hai bộ lọc tương ứng để đảm bảo khi sinh viên lọc P0 thì vẫn thấy pha thủ công, và khi lọc P1/P2 thì thấy pha nâng cao.<br>
              • <strong>Số lượng theo phân hệ:</strong> TV1 (11) · TV2 (12) · TV3 (18) · TV4 (16) · TV5 (17). Bộ lọc trên thanh công cụ được tính toán động (dynamic JavaScript counting), không hardcode.
            </p>
          </div>
        </div>
      </div>
    </section>

    <!-- 3. TEAM ASSIGNMENT OVERVIEW -->
    <section class="doc-section" id="team-overview">
      <div class="doc-section-title">
        <span>3. Phân công trách nhiệm 5 thành viên</span>
        <span class="badge" style="background: var(--bg-surface-elevated); color: var(--text-muted);">TabToCode Roster</span>
      </div>

      <p>
        Mỗi thành viên làm chủ độc lập một package tính năng (feature package) và chịu trách nhiệm thiết kế 5 màn hình Android chính, kết nối Cloud Firestore, Cloud Functions và viết unit test cho các thuật toán nghiệp vụ tương ứng:
      </p>

      <div class="assignment-list">
        <!-- TV1 -->
        <a href="members/tv1-academic.html" class="assignment-card tv1">
          <div class="assignment-info">
            <div class="assignment-title" style="display: flex; align-items: center; gap: 0.5rem;">
              <span>Academic Planner & Smart Schedule</span>
              <span class="package-pill">feature/academic</span>
            </div>
            <div class="assignment-sub">
              <strong>Võ Minh Khoa</strong> (MSSV: 24120194) · Trọng tâm: ML Kit OCR thời khóa biểu, Gemini Announcement Scanner, thuật toán xếp lịch rảnh, cảnh báo trùng lịch và Exam Preparation Planner (C05).
            </div>
          </div>
          <div class="assignment-meta">
            <span class="assignment-badge">5 màn hình · 11 tính năng</span>
            <span class="assignment-arrow">→</span>
          </div>
        </a>

        <!-- TV2 -->
        <a href="members/tv2-learning.html" class="assignment-card tv2">
          <div class="assignment-info">
            <div class="assignment-title" style="display: flex; align-items: center; gap: 0.5rem;">
              <span>AI Learning & Document Management</span>
              <span class="package-pill">feature/learning</span>
            </div>
            <div class="assignment-sub">
              <strong>Nguyễn Quốc Nam</strong> (MSSV: 24120098) · Trọng tâm: Web Upload kéo thả từ laptop (M2 - P0), Firebase Storage SDK, FileRepository dùng chung, Gemini Document Assistant (Tóm tắt & Quiz JSON) và Smart Notes.
            </div>
          </div>
          <div class="assignment-meta">
            <span class="assignment-badge">5 màn hình · 12 tính năng</span>
            <span class="assignment-arrow">→</span>
          </div>
        </a>

        <!-- TV3 -->
        <a href="members/tv3-project.html" class="assignment-card tv3">
          <div class="assignment-info">
            <div class="assignment-title" style="display: flex; align-items: center; gap: 0.5rem;">
              <span>Project & Team Management</span>
              <span class="package-pill">feature/project</span>
            </div>
            <div class="assignment-sub">
              <strong>Huỳnh Vĩnh An</strong> (MSSV: 24120162) · Trọng tâm: Phân tích đề bài đồ án bằng Gemini (P1 draft), bảng công việc Kanban, ma trận quyền Owner/Leader/Member, thuật toán tìm lịch họp chung và duyệt bài tập nhóm.
            </div>
          </div>
          <div class="assignment-meta">
            <span class="assignment-badge">5 màn hình · 18 tính năng</span>
            <span class="assignment-arrow">→</span>
          </div>
        </a>

        <!-- TV4 -->
        <a href="members/tv4-performance.html" class="assignment-card tv4">
          <div class="assignment-info">
            <div class="assignment-title" style="display: flex; align-items: center; gap: 0.5rem;">
              <span>Academic Performance & Graduation Planning</span>
              <span class="package-pill">feature/performance</span>
            </div>
            <div class="assignment-sub">
              <strong>Trương Lê Vũ Hoàng</strong> (MSSV: 24120056) · Trọng tâm: Đồ thị môn tiên quyết, tính GPA tích lũy, công thức tính điểm thi cần đạt, mô phỏng tốt nghiệp Giỏi/Xuất sắc và quản lý điểm rèn luyện. <em>(Chiến lược: Tuyệt đối không dùng Generative AI).</em>
            </div>
          </div>
          <div class="assignment-meta">
            <span class="assignment-badge">5 màn hình · 16 tính năng</span>
            <span class="assignment-arrow">→</span>
          </div>
        </a>

        <!-- TV5 -->
        <a href="members/tv5-career.html" class="assignment-card tv5">
          <div class="assignment-info">
            <div class="assignment-title" style="display: flex; align-items: center; gap: 0.5rem;">
              <span>Student Growth & Career Development</span>
              <span class="package-pill">feature/career</span>
            </div>
            <div class="assignment-sub">
              <strong>Trần Tiến Đạt</strong> (MSSV: 24120284) · Trọng tâm: Đối chiếu kỹ năng với JD, kiến trúc thu thập cơ hội học bổng/việc làm từ website trường (Crawler PoC), kiểm tra điều kiện ứng tuyển (Eligibility Checker) và portfolio cá nhân.
            </div>
          </div>
          <div class="assignment-meta">
            <span class="assignment-badge">5 màn hình · 17 tính năng</span>
            <span class="assignment-arrow">→</span>
          </div>
        </a>
      </div>
    </section>

    <!-- 4. PROJECT SCOPE & MVP ACCEPTANCE -->
    <section class="doc-section" id="project-scope">
      <div class="doc-section-title">
        <span>4. Phạm vi dự án, Definition of Done & Ma trận nghiệm thu MVP</span>
        <span class="badge badge-p0">Scope Definition</span>
      </div>

      <p>
        Danh mục 74 tính năng là <strong>baseline truy vết nghiệp vụ toàn diện</strong>, không đồng nghĩa cả 74 tính năng phải hoàn thành ở cùng một mức độ trong MVP. Nhóm áp dụng phân tầng phạm vi chặt chẽ:
      </p>

      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 1rem; margin-bottom: 1.5rem;">
        <div style="border-left: 4px solid var(--color-p0); padding-left: 1rem;">
          <h4 style="color: var(--color-p0);">Phạm vi MVP (Bắt buộc hoàn thành)</h4>
          <p style="font-size: 0.85rem; color: var(--text-secondary);">
            Bao gồm 35 tính năng cốt lõi (P0): Đăng nhập, TKB và lịch học cá nhân, thư viện tài liệu & Web Upload từ laptop, tạo đồ án và bảng Kanban thời gian thực, tính GPA và đồ thị môn tiên quyết, hồ sơ kỹ năng và nhập cơ hội học bổng thủ công.
          </p>
        </div>
        <div style="border-left: 4px solid var(--color-p1); padding-left: 1rem;">
          <h4 style="color: var(--color-p1);">Phạm vi P1 (Điểm nhấn đồ án)</h4>
          <p style="font-size: 0.85rem; color: var(--text-secondary);">
            Bao gồm 34 tính năng điểm nhấn sau khi P0 ổn định: OCR thời khóa biểu, trích xuất thông báo dời lịch, trợ lý hỏi đáp PDF, sinh quiz JSON, phân tích đề bài đồ án nháp, tìm lịch họp nhóm, crawler học bổng trường (PoC).
          </p>
        </div>
        <div style="border-left: 4px solid var(--color-p2); padding-left: 1rem;">
          <h4 style="color: var(--color-p2);">Phạm vi P2 (Mở rộng nếu dư thời gian)</h4>
          <p style="font-size: 0.85rem; color: var(--text-secondary);">
            Bao gồm 5 tính năng: Android Home Widget (F1.10), Xuất báo cáo đồ án PDF (F3.17), AI trích xuất JD tự động (F5.04), AI import cơ hội (F5.10), và cổng ủng hộ Buy Me a Coffee (F5.17). Không chặn nghiệm thu đồ án.
          </p>
        </div>
      </div>

      <!-- Removed Features Callout -->
      <div class="callout callout-warning">
        <div class="callout-icon">🚫</div>
        <div class="callout-body">
          <div class="callout-title">Các tính năng chính thức LOẠI BỎ khỏi đồ án (Out of Scope)</div>
          <p style="margin: 0; font-size: 0.875rem;">
            Theo thống nhất trong Baseline v3.1, các tính năng sau đã bị loại bỏ hoàn toàn khỏi mã nguồn và tài liệu:
            <br>• <strong>Google Drive Integration / OAuth Drive Scope:</strong> Bỏ; thay bằng Cloud Storage for Firebase + Web Upload trực tiếp từ laptop.
            <br>• <strong>Member Live Presence & SOS Alerts:</strong> Bỏ; trạng thái làm việc nhóm được theo dõi qua cột Kanban (In Progress, Blocked) và bình luận task.
            <br>• <strong>Group Focus Session (Pomodoro nhóm) & Group Study Room:</strong> Bỏ; tập trung vào bảng Kanban và công cụ tìm lịch họp nhóm thông minh.
            <br>• <strong>Hệ thống Team Chat thời gian thực phức tạp:</strong> Thu gọn thành thảo luận theo từng task/biên bản họp, không clone lại Messenger/Zalo.
            <br>• <strong>Hệ thống RAG nâng cao đa tài liệu & Vector Database:</strong> Bỏ trong MVP; chỉ xử lý hỏi đáp trên 1 tài liệu PDF được chọn cụ thể.
          </p>
        </div>
      </div>

      <!-- Definition of Done (DoD) -->
      <div style="margin-top: 1.5rem;">
        <h3>Definition of Done (DoD) chuẩn hóa</h3>
        <ul style="font-size: 0.9rem; line-height: 1.7; color: var(--text-secondary);">
          <li>✅ Mã nguồn viết bằng Kotlin tuân thủ Clean Architecture (MVVM, Repository Pattern, UI State/Event tách bạch).</li>
          <li>✅ Không hardcode chuỗi ký tự hiển thị (dùng <code>strings.xml</code>) và không hardcode API Key trong source code.</li>
          <li>✅ Có đầy đủ Unit Test cho các thuật toán logic (tính GPA, kiểm tra trùng lịch, tìm lịch họp, kiểm tra điều kiện học bổng).</li>
          <li>✅ Mọi thao tác ghi/đọc dữ liệu Firestore và Storage đều có Security Rules bảo vệ, không cho phép truy cập trái phép.</li>
          <li>✅ Đã kiểm tra đủ 4 trạng thái giao diện chuẩn: <strong>Loading, Empty, Error, Success</strong>.</li>
          <li>✅ Đã kiểm thử phương án dự phòng (Fallback): Ứng dụng vẫn hoạt động bình thường bằng dữ liệu/nhập tay khi AI hoặc mạng gặp sự cố.</li>
        </ul>
      </div>

      <!-- MVP Acceptance Matrix (Section 12.3) -->
      <div style="margin-top: 1.5rem;">
        <h3>Ma trận nghiệm thu MVP (Baseline v3.1 - Mục 12.3)</h3>
        <div class="table-responsive">
          <table class="data-table">
            <thead>
              <tr>
                <th>Kịch bản kiểm thử</th>
                <th>Phân hệ chủ trì</th>
                <th>Điều kiện nghiệm thu đạt yêu cầu</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td>Đăng nhập, đăng xuất, phân quyền bảo mật dữ liệu riêng</td>
                <td>Core / TV1</td>
                <td>Auth hoạt động chuẩn xác; Security Rules từ chối truy cập chéo giữa 2 tài khoản khác nhau.</td>
              </tr>
              <tr>
                <td>Tạo môn, học kỳ, lịch học và deadline cá nhân</td>
                <td>TV4 + TV1</td>
                <td>Dùng chung <code>courseId</code>; hiển thị chính xác trên Lịch tuần và Dashboard.</td>
              </tr>
              <tr>
                <td>Upload tài liệu từ laptop, đọc tức thì trên Android</td>
                <td>TV2 (Web Upload)</td>
                <td>Cùng tài khoản thấy file ngay lập tức; hiển thị thanh tiến trình; khác tài khoản bị chặn.</td>
              </tr>
              <tr>
                <td>Lưu ghi chú môn học, làm quiz và ôn thẻ flashcard thủ công</td>
                <td>TV2</td>
                <td>Ứng dụng hoạt động trơn tru ngay cả khi tắt mạng hoặc khi quota Gemini AI bị lỗi.</td>
              </tr>
              <tr>
                <td>Hai tài khoản cùng cộng tác đồ án, kéo thả Kanban</td>
                <td>TV3</td>
                <td>Gia nhập nhóm bằng mã invite đúng quyền; task realtime cập nhật; thuộc tính Overdue độc lập với status.</td>
              </tr>
              <tr>
                <td>Tính GPA tích lũy, mô phỏng tốt nghiệp Giỏi, điểm rèn luyện</td>
                <td>TV4</td>
                <td>Công thức toán học chính xác 100%, không sai số làm tròn sớm, lưu lịch sử từng kỳ.</td>
              </tr>
              <tr>
                <td>Hồ sơ sinh viên, đối chiếu kỹ năng, lưu cơ hội học bổng</td>
                <td>TV5</td>
                <td>Lưu và đọc dữ liệu mượt mà, mở link gốc bài viết; không phụ thuộc vào tiến độ của crawler.</td>
              </tr>
              <tr>
                <td>Polling tin tức học bổng tự động (P1 PoC)</td>
                <td>TV5 / Backend</td>
                <td>Lấy tin từ nguồn được phép, không tạo trùng bài viết khi chạy lại, lưu checkpoint sau khi ghi DB thành công.</td>
              </tr>
              <tr>
                <td>Tìm lịch ôn thi & Tìm lịch họp nhóm (P1)</td>
                <td>TV1 / TV3</td>
                <td>Không bị trùng lịch hiện tại; hiển thị cảnh báo khi thiếu khoảng thời gian rảnh; người dùng xác nhận trước khi lưu.</td>
              </tr>
              <tr>
                <td>Trợ lý AI tạo bản nháp (P1)</td>
                <td>TV1 / TV2 / TV3</td>
                <td>Bản nháp hiển thị rõ nguồn; người dùng xem và chỉnh sửa trước khi xác nhận lưu vào Firestore.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- 5. SHARED SYSTEM ARCHITECTURE -->
    <section class="doc-section" id="shared-architecture">
      <div class="doc-section-title">
        <span>5. Kiến trúc hệ thống chung & Core Components</span>
        <span class="badge badge-confirmed">System Architecture</span>
      </div>

      <p>
        UniFlow được thiết kế theo mô hình <strong>Backend-as-a-Service (BaaS)</strong> sử dụng nền tảng Google Firebase kết hợp Cloud Functions. Hệ thống không yêu cầu duy trì một máy chủ riêng chạy 24/7, giúp tối ưu hóa chi phí và giảm thiểu tải vận hành cho nhóm sinh viên:
      </p>

      <!-- Architecture Flow Diagram -->
      <div class="diagram-card">
        <div class="diagram-header">
          <span>Sơ đồ kiến trúc tương tác Backend & BaaS</span>
          <span class="badge badge-confirmed">Firebase Architecture</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Kiến trúc tổng thể giữa Android, Web Upload, Firebase BaaS và Cloud Functions">
          <img src="uniflow-assets/flow-firebase.png" alt="Kiến trúc Firebase UniFlow">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line><line x1="11" y1="8" x2="11" y2="14"></line><line x1="8" y1="11" x2="14" y2="11"></line></svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 5.1: Android App và Web Upload tương tác trực tiếp với Firebase Auth, Firestore và Storage thông qua SDK và Security Rules. Các tác vụ cần bảo vệ secret (Gemini API, Webhook, Crawler) được ủy quyền cho Callable Cloud Functions.
        </div>
      </div>

      <!-- Mermaid Diagram for Backend Routing -->
      <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-lg); padding: 1.5rem; margin: 1.5rem 0;">
        <h4 style="margin-bottom: 1rem;">Sơ đồ luồng phân định trách nhiệm Client vs Cloud Functions</h4>
        <pre class="mermaid">
flowchart LR
    A[Android Native Client] --> Auth[Firebase Auth]
    W[Web Upload Client] --> Auth
    A --> DB[(Cloud Firestore + Rules)]
    W --> DB
    A --> ST[(Cloud Storage + Rules)]
    W --> ST
    A --> CF[Callable Cloud Functions]
    CF --> DB
    CF --> ST
    CF --> AI[Google Gemini API]
    SCH[Cloud Scheduler] --> CF
    CF --> Feed[RSS / Web Crawling PoC]
    CF --> FCM[Firebase Cloud Messaging]
    FCM --> A
    SP[SePay Webhook - P2] --> CF
        </pre>
      </div>

      <!-- 5.1 Authentication & Profile -->
      <div style="margin-top: 2rem;">
        <h3>5.1. Authentication và User Profile dùng chung</h3>
        <p>
          Hệ thống xác thực người dùng được quản lý tập trung qua Firebase Authentication, cung cấp cơ chế đăng nhập bằng Email/Password và Google Sign-In (qua Android Credential Manager).
        </p>
        <ul style="font-size: 0.875rem; line-height: 1.6; color: var(--text-secondary);">
          <li><strong>Đồng bộ Web và Mobile:</strong> Android App và trang Web Upload bắt buộc phải sử dụng chung một Firebase Project và chung một tài khoản đăng nhập (cùng <code>uid</code>) để đảm bảo tài liệu tải lên từ laptop lập tức hiển thị trên điện thoại.</li>
          <li><strong>Không dùng Google Drive Scope:</strong> Google Sign-In chỉ sử dụng duy nhất quyền lấy thông tin định danh cơ bản (Email, Display Name, Avatar), tuyệt đối không xin quyền Google Drive OAuth.</li>
          <li><strong>User Profile Schema:</strong> Thông tin hồ sơ được lưu tại <code>users/{uid}</code> gồm: <code>uid</code>, <code>email</code>, <code>displayName</code>, <code>photoUrl</code>, <code>studentId</code>, <code>university</code>, <code>faculty</code>, <code>cohort</code>, <code>major</code>, <code>createdAt</code>, <code>updatedAt</code>.</li>
        </ul>
      </div>

      <!-- 5.2 Notification Center & Reminder Engine -->
      <div style="margin-top: 2rem;">
        <h3>5.2. Notification Center & Reminder Engine</h3>
        <p>
          Hệ thống thông báo phân biệt rõ ràng giữa thông báo đẩy từ server (FCM) và thông báo nhắc nhở cục bộ (Local Alarms):
        </p>
        <div class="table-responsive">
          <table class="data-table">
            <thead>
              <tr>
                <th>Notification Channel (Android O+)</th>
                <th>Mục đích sử dụng</th>
                <th>Cơ chế kích hoạt</th>
                <th>Quy tắc hiển thị</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td><code>academic_reminders</code></td>
                <td>Nhắc ca học, lịch thi, hạn nộp bài tập cá nhân</td>
                <td>Local AlarmManager / WorkManager</td>
                <td>Mặc định trước 24h và 30 phút; user chỉnh được</td>
              </tr>
              <tr>
                <td><code>project_tasks</code></td>
                <td>Được gán task mới, task chuyển trạng thái In Review, quá hạn</td>
                <td>Cloud Functions ➔ FCM</td>
                <td>Gửi trực tiếp đến token thiết bị của Assignee</td>
              </tr>
              <tr>
                <td><code>project_meetings</code></td>
                <td>Mời bình chọn lịch họp, chốt thời gian họp nhóm</td>
                <td>Cloud Functions ➔ FCM</td>
                <td>Gửi đến toàn bộ thành viên trong dự án</td>
              </tr>
              <tr>
                <td><code>student_opportunities</code></td>
                <td>Phát hiện học bổng mới, việc làm mới phù hợp profile</td>
                <td>Crawler Cloud Functions ➔ FCM Topic</td>
                <td>Người dùng đăng ký topic <code>opportunities_public</code></td>
              </tr>
              <tr>
                <td><code>application_reminders</code></td>
                <td>Nhắc lịch phỏng vấn, hạn chót nộp hồ sơ xin việc</td>
                <td>Local AlarmManager</td>
                <td>Chỉ lưu và nhắc cục bộ trên máy người dùng</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p style="font-size: 0.85rem; color: var(--text-muted); margin-top: 0.5rem;">
          * Lưu ý kỹ thuật: Trên Android 13+ (API 33), ứng dụng phải yêu cầu quyền <code>POST_NOTIFICATIONS</code> lúc runtime. Với lịch nhắc giờ chính xác, sử dụng <code>AlarmManager.setExactAndAllowWhileIdle()</code> khi có quyền <code>SCHEDULE_EXACT_ALARM</code>; với nhắc nhở thông thường dùng <code>WorkManager</code>.
        </p>
      </div>

      <!-- 5.3 Root Navigation & Shared Design Tokens -->
      <div style="margin-top: 2rem;">
        <h3>5.3. Root Navigation & Design Tokens dùng chung</h3>
        <p>
          Toàn bộ ứng dụng sử dụng cấu trúc điều hướng thống nhất gồm 5 Tab chính ở thanh Bottom Navigation tương ứng với 5 phân hệ:
          <br><code>1. Planner (TV1)</code> · <code>2. Learning (TV2)</code> · <code>3. Projects (TV3)</code> · <code>4. Performance (TV4)</code> · <code>5. Career (TV5)</code>.
          <br>Màu sắc nhận diện được quản lý bằng Design Tokens: <strong>Teal (TV1)</strong>, <strong>Indigo (TV2)</strong>, <strong>Blue (TV3)</strong>, <strong>Amber (TV4)</strong>, và <strong>Purple (TV5)</strong>.
        </p>
      </div>

      <!-- 5.4 Shared Repository Interfaces -->
      <div style="margin-top: 2rem;">
        <h3>5.4. Shared Repository Interfaces</h3>
        <p>
          Để các phân hệ phát triển song song mà không xung đột mã nguồn, nhóm quy định các interface chung tại package <code>core/domain/repository/</code>:
        </p>
        <div class="code-block-card">
          <div class="code-header">
            <span>Kotlin · FileRepository & ScheduleRepository Interface</span>
          </div>
          <pre><code>// 1. Quản lý tệp tài nguyên dùng chung giữa TV2, TV3, TV4, TV5
interface FileRepository {
    suspend fun uploadFile(uri: Uri, path: String, metadata: DocumentMetadata): Result&lt;DocumentRef&gt;
    suspend fun getFileDownloadUrl(storagePath: String): Result&lt;String&gt;
    suspend fun deleteFile(storagePath: String, documentId: String): Result&lt;Unit&gt;
}

// 2. Tra cứu môn học và lịch rảnh giữa TV1, TV3, TV4
interface ScheduleSharedRepository {
    suspend fun getFreeBusyIntervals(userId: String, startDate: LocalDate, endDate: LocalDate): Result&lt;List&lt;TimeInterval&gt;&gt;
    suspend fun registerExternalEvent(event: ExternalCalendarEvent): Result&lt;String&gt;
}</code></pre>
        </div>
      </div>

      <!-- 5.5 Callable Cloud Functions Contracts -->
      <div style="margin-top: 2rem;">
        <h3>5.5. Callable Cloud Functions Contracts</h3>
        <p>
          Mọi yêu cầu gửi lên Cloud Functions đều phải là <strong>HTTPS Callable Functions</strong> đã được Firebase SDK tự động gắn Token xác thực. Backend bắt buộc kiểm tra các điều kiện:
        </p>
        <ul style="font-size: 0.875rem; line-height: 1.6; color: var(--text-secondary);">
          <li>Xác thực <code>context.auth.uid</code> hợp lệ trước khi thực hiện bất kỳ truy vấn nào.</li>
          <li>Kiểm tra quyền sở hữu đối với tài liệu hoặc quyền thành viên trong dự án trước khi đọc Storage.</li>
          <li>Kiểm tra hạn ngạch (Rate Limit): Tối đa 15–20 lượt gọi AI cho mỗi người dùng trong 1 ngày nhằm kiểm soát chi phí.</li>
          <li>Giới hạn thời gian xử lý (Timeout) 60 giây và cấu hình <code>maxInstances</code> để tránh phát sinh chi phí đột biến.</li>
        </ul>
      </div>

      <!-- 5.6 Firebase Security Rules & Emulator -->
      <div style="margin-top: 2rem;">
        <h3>5.6. Firebase Security Rules & Firebase Emulator Suite</h3>
        <p>
          Bảo mật dữ liệu tuyệt đối dựa trên Security Rules, không phụ thuộc vào client:
          <br>• Dữ liệu cá nhân (TKB, điểm số, hồ sơ cá nhân): Chỉ người sở hữu (<code>request.auth.uid == resource.data.ownerUid</code>) mới có quyền đọc và ghi.
          <br>• Dữ liệu dự án nhóm: Chỉ thành viên có tên trong danh sách <code>projectMembers</code> của đồ án mới được quyền xem task và tài liệu của nhóm.
          <br>• Trong quá trình lập trình, nhóm sử dụng <strong>Firebase Local Emulator Suite</strong> để chạy thử Firestore, Auth, Storage và Functions trên máy tính mà không làm tốn chi phí trên cloud.
        </p>
      </div>

      <!-- 5.7 Firebase Blaze Plan & Quota Management -->
      <div style="margin-top: 2rem;">
        <h3>5.7. Chi phí vận hành, Gói Blaze & Quản lý hạn mức (Không cam kết $0/tháng)</h3>
        <div class="callout callout-warning">
          <div class="callout-icon">⚠️</div>
          <div class="callout-body">
            <div class="callout-title">Quy định về Gói Firebase Blaze & Quản lý rủi ro chi phí</div>
            <p style="margin: 0; font-size: 0.875rem;">
              <strong>Không cam kết chi phí $0/tháng:</strong> Kể từ ngày 03/02/2026, Cloud Storage for Firebase bắt buộc dự án phải kích hoạt gói <strong>Blaze (Pay-as-you-go)</strong> để tạo bucket và deploy Cloud Functions. Mặc dù Firebase và Google Cloud có hạn mức miễn phí hàng tháng (Free Tier), chi phí vẫn có thể phát sinh nếu vượt hạn mức hoặc bị gọi lặp vô hạn.
              <br><br>
              <strong>Biện pháp kiểm soát chi phí bắt buộc:</strong>
              <br>1. Thiết lập <strong>Budget Alert</strong> ở mức 5$ và 10$ trên Google Cloud Console (Lưu ý: Budget Alert chỉ gửi email cảnh báo chứ không tự động ngắt kết nối hệ thống).
              <br>2. Cấu hình <code>maxInstances: 5</code> cho tất cả các Cloud Functions để ngăn chặn việc tự động nhân rộng số lượng container khi bị tấn công request.
              <br>3. Không bao giờ lưu file nhị phân trực tiếp trong Firestore; giới hạn kích thước tệp upload tối đa 25MB trên Storage và tối đa 10MB/50 trang cho các tác vụ gửi sang Gemini AI.
            </p>
          </div>
        </div>
      </div>

      <!-- 5.8 Buy Me a Coffee P2 -->
      <div style="margin-top: 2rem;">
        <h3>5.8. Tính năng mở rộng: Buy Me a Coffee (P2 sau MVP)</h3>
        <p>
          Tính năng tự nguyện ủng hộ nhằm hỗ trợ chi phí duy trì dự án, tuyệt đối không khóa các chức năng học tập cốt lõi của sinh viên sau bức tường phí.
        </p>
        <ul style="font-size: 0.875rem; line-height: 1.6; color: var(--text-secondary);">
          <li><strong>Cơ chế tạo giao dịch:</strong> Người dùng chọn số tiền ủng hộ (10k, 20k, 50k) ➔ Backend tạo <code>supportIntent</code> với mã giao dịch duy nhất <code>UFCF-XXXXXX</code> ➔ Hiển thị VietQR chứa đúng mã tham chiếu và số tiền.</li>
          <li><strong>Xác thực Webhook an toàn:</strong> Tích hợp SePay webhook. Backend đối soát chính xác mã tham chiếu, tài khoản nhận, số tiền và tính chất idempotent để tránh cộng trùng giao dịch. Client tuyệt đối không có quyền tự đổi trạng thái thành <code>PAID</code>.</li>
          <li><strong>Trạng thái giao dịch:</strong> <code>PENDING</code> ➔ <code>PAID</code> / <code>EXPIRED</code> / <code>CHECKING</code> (nếu chuyển sai số tiền hoặc tiền đến muộn để Admin đối soát thủ công).</li>
        </ul>
      </div>
    </section>

    <!-- 6. SHARED AI STRATEGY -->
    <section class="doc-section" id="shared-ai">
      <div class="doc-section-title">
        <span>6. Chiến lược AI, Fallback & Giới hạn tài nguyên</span>
        <span class="badge badge-p1">AI Architecture</span>
      </div>

      <p>
        UniFlow áp dụng nguyên tắc <strong>AI tối giản và thực dụng</strong>: Chỉ sử dụng AI cho các tác vụ xử lý nội dung văn bản phi cấu trúc mà thuật toán truyền thống không giải quyết được. Tuyệt đối không lạm dụng AI cho việc tính điểm, xếp lịch hay quản trị hệ thống.
      </p>

      <!-- 4 AI Pipelines Table -->
      <div class="table-responsive">
        <table class="data-table">
          <thead>
            <tr>
              <th>Tên Pipeline AI</th>
              <th>Phân hệ chủ trì</th>
              <th>Đầu vào (Input)</th>
              <th>Đầu ra có cấu trúc (Output)</th>
              <th>Mức ưu tiên</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><strong>1. Information Extraction</strong></td>
              <td>TV1 (Lịch) & TV5 (Cơ hội)</td>
              <td>Đoạn thông báo text hoặc ảnh chụp màn hình</td>
              <td>JSON: <code>title, eventType, date, startAt, endAt, location, deadline</code></td>
              <td><span class="badge badge-p1">P1</span> (PoC Required)</td>
            </tr>
            <tr>
              <td><strong>2. Document Assistant</strong></td>
              <td>TV2 (AI Learning)</td>
              <td>1 file PDF tài liệu học tập được chọn</td>
              <td>Markdown: Câu trả lời chi tiết + Trích dẫn số trang tài liệu liên quan</td>
              <td><span class="badge badge-p1">P1</span> (PoC Required)</td>
            </tr>
            <tr>
              <td><strong>3. Learning Generator</strong></td>
              <td>TV2 (AI Learning)</td>
              <td>Nội dung 1 chương tài liệu PDF/Text</td>
              <td>JSON: Bộ câu hỏi Quiz trắc nghiệm + Bộ thẻ Flashcard song ngữ</td>
              <td><span class="badge badge-p1">P1</span> (PoC Required)</td>
            </tr>
            <tr>
              <td><strong>4. Project Analyzer</strong></td>
              <td>TV3 (Project)</td>
              <td>Văn bản đề bài đồ án / Syllabus môn học</td>
              <td>JSON: Danh sách yêu cầu kỹ thuật + Dự thảo task chia giai đoạn</td>
              <td><span class="badge badge-p1">P1</span> (PoC Required)</td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Strict Scope Callout -->
      <div class="callout callout-info" style="margin-top: 1.5rem;">
        <div class="callout-icon">📌</div>
        <div class="callout-body">
          <div class="callout-title">Ranh giới phạm vi AI của từng thành viên</div>
          <p style="margin: 0; font-size: 0.875rem;">
            • <strong>TV4 — Tuyệt đối không dùng Generative AI:</strong> Toàn bộ thuật toán tính GPA, mô phỏng mục tiêu tốt nghiệp và kiểm tra tiên quyết sử dụng 100% công thức toán học và duyệt đồ thị tất định (deterministic).
            <br>• <strong>TV5 — Không xây dựng Pipeline AI riêng:</strong> Phân hệ của TV5 sử dụng luồng nhập dữ liệu thủ công làm P0; khi cần trích xuất JD tuyển dụng thì tái sử dụng chung pipeline Information Extraction của TV1.
            <br>• <strong>Google ML Kit OCR chạy trên thiết bị (On-Device):</strong> Nhận diện văn bản trên ảnh bằng thư viện ML Kit độc lập, không tiêu tốn quota Gemini AI.
          </p>
        </div>
      </div>

      <!-- AI Fallback Diagram -->
      <div class="diagram-card" style="margin-top: 2rem;">
        <div class="diagram-header">
          <span>Sơ đồ kiến trúc 4 luồng AI chính và cơ chế dự phòng (Fallback)</span>
          <span class="badge badge-confirmed">Fallback Architecture</span>
        </div>
        <div class="diagram-image-wrapper" data-lightbox data-caption="Cơ chế dự phòng Fallback khi Gemini API gặp sự cố hoặc hết hạn ngạch">
          <img src="uniflow-assets/flow-ai-fallback.png" alt="Sơ đồ AI Fallback UniFlow">
          <div class="zoom-overlay-hint">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line><line x1="11" y1="8" x2="11" y2="14"></line><line x1="8" y1="11" x2="14" y2="11"></line></svg>
            Click để phóng to ảnh
          </div>
        </div>
        <div class="diagram-caption">
          Hình 6.1: Mọi chức năng AI đều có phương án dự phòng thủ công (Manual Input / Rule-based) tương ứng, đảm bảo người dùng vẫn hoàn thành được nghiệp vụ khi AI lỗi.
        </div>
      </div>

      <!-- Mandatory Fallback Note -->
      <div class="callout callout-warning" style="margin-top: 1.5rem;">
        <div class="callout-icon">💡</div>
        <div class="callout-body">
          <div class="callout-title">Nguyên tắc dự phòng bắt buộc (Baseline v3.1 - Mục 2.2)</div>
          <p style="margin: 0; font-size: 0.875rem; font-style: italic;">
            *(Nếu không giải quyết được bằng AI, tham khảo phương án thay thế bên dưới hoặc tìm phương án khác phù hợp hơn; thống nhất với nhóm trước khi đổi phạm vi.)*
          </p>
        </div>
      </div>

      <!-- Model Selection Guidelines -->
      <div style="margin-top: 2rem;">
        <h3>Hướng dẫn lựa chọn Model AI & Kiểm thử đầu ra (PoC Guidelines)</h3>
        <ul style="font-size: 0.875rem; line-height: 1.7; color: var(--text-secondary);">
          <li><strong>Không khóa cứng model:</strong> Chưa chốt cố định tên model Gemini cụ thể (như gemini-1.5-flash hay gemini-2.5-flash) trước khi chạy thử nghiệm PoC trên dữ liệu thực tế của đồ án.</li>
          <li><strong>Tiêu chí đánh giá qua PoC:</strong> Đánh giá dựa trên 4 chỉ số: <em>Độ trễ phản hồi (&lt; 5s)</em>, <em>Tỷ lệ tuân thủ Structured Output JSON schema (&gt; 95%)</em>, <em>Mức tiêu hao quota</em> và <em>Độ chính xác của trích dẫn trang tài liệu</em>.</li>
          <li><strong>Validation & Human-in-the-loop:</strong> Mọi kết quả do AI sinh ra chỉ là <strong>dự thảo (Draft)</strong>. Hệ thống bắt buộc phải hiển thị màn hình Review để người dùng xác nhận hoặc sửa đổi trước khi lưu vào Firestore. Không cho phép AI tự động thực thi các nghiệp vụ xóa, giao việc hay thay đổi lịch chính thức.</li>
        </ul>
      </div>
    </section>

    <!-- 7. SHARED FILE STORAGE & WEB UPLOAD -->
    <section class="doc-section" id="shared-storage">
      <div class="doc-section-title">
        <span>7. Lưu trữ tệp & Hợp đồng Web Upload dùng chung</span>
        <span class="badge badge-confirmed">Storage Specification</span>
      </div>

      <p>
        Hệ thống phân tách ranh giới dữ liệu rõ ràng giữa Firebase Storage (lưu byte tệp gốc) và Cloud Firestore (lưu thông tin mô tả metadata):
      </p>

      <div class="code-block-card">
        <div class="code-header">
          <span>Cấu trúc đường dẫn tệp trên Cloud Storage</span>
        </div>
        <pre><code>Storage bucket/
  users/{uid}/documents/{documentId}/original.pdf       // Tài liệu học tập cá nhân (TV2)
  users/{uid}/certificates/{documentId}/...             // Chứng chỉ, bằng khen (TV5)
  users/{uid}/conduct-evidence/{documentId}/...         // Minh chứng điểm rèn luyện (TV4)
  users/{uid}/portfolio/{documentId}/...                // Dự án cá nhân, CV (TV5)
  projects/{projectId}/resources/{documentId}/...       // Tài liệu chung của đồ án nhóm (TV3)
  projects/{projectId}/submissions/{submissionId}/...   // File nộp bài kiểm tra/nghiệm thu task (TV3)</code></pre>
      </div>

      <!-- Standardized Document Metadata Schema -->
      <div style="margin-top: 1.5rem;">
        <h3>Hợp đồng Metadata tài liệu chuẩn hóa dùng chung (Document Metadata Contract)</h3>
        <p>
          Mọi tệp tài liệu được tải lên từ Android hoặc Web Upload đều phải tạo một bản ghi metadata trong collection <code>documents</code> với cấu trúc chuẩn sau:
        </p>

        <div class="table-responsive">
          <table class="data-table">
            <thead>
              <tr>
                <th>Trường (Field)</th>
                <th>Kiểu dữ liệu</th>
                <th>Mô tả & Ràng buộc</th>
                <th>Trạng thái hợp đồng</th>
              </tr>
            </thead>
            <tbody>
              <tr><td><code>documentId</code></td><td>String</td><td>ID duy nhất của tài liệu (tạo tự động bằng Firestore ID)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>ownerUid</code></td><td>String</td><td>UID của người dùng sở hữu tệp (khớp với Firebase Auth UID)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>courseId</code></td><td>String | null</td><td>Mã học phần môn học liên quan (tham chiếu từ TV4)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>projectId</code></td><td>String | null</td><td>Mã đồ án liên quan (nếu là tài liệu của nhóm TV3)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>fileName</code></td><td>String</td><td>Tên tệp hiển thị (ví dụ: <code>Chuong_01_Tong_Quan.pdf</code>)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>storagePath</code></td><td>String</td><td>Đường dẫn chính xác trong Storage bucket (không lưu public URL)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>mimeType</code></td><td>String</td><td>Định dạng tệp: <code>application/pdf</code>, <code>image/png</code>, <code>text/plain</code></td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>sizeBytes</code></td><td>Number</td><td>Dung lượng tệp tính bằng bytes (giới hạn tối đa 25MB)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>status</code></td><td>String</td><td>Trạng thái tệp: <code>PENDING</code> ➔ <code>READY</code> ➔ <code>FAILED</code></td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>createdAt</code></td><td>Timestamp</td><td>Thời điểm tải lên (UTC)</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>updatedAt</code></td><td>Timestamp</td><td>Thời điểm cập nhật metadata gần nhất</td><td><span class="badge badge-confirmed">Chính thức</span></td></tr>
              <tr><td><code>visibility</code></td><td>String</td><td><code>PRIVATE</code> (mặc định) hoặc <code>PROJECT_SHARED</code></td><td><span class="badge badge-proposed">Đề xuất</span></td></tr>
              <tr><td><code>pageCount</code></td><td>Number</td><td>Số trang PDF (cập nhật sau khi client đọc tệp)</td><td><span class="badge badge-poc">PoC Required</span></td></tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Error Handling & Edge Cases for Storage -->
      <div style="margin-top: 1.5rem;">
        <h3>Xử lý các tình huống lỗi và góc cạnh (Storage Edge Cases)</h3>
        <ul style="font-size: 0.875rem; line-height: 1.7; color: var(--text-secondary);">
          <li><strong>Upload thất bại / Mất kết nối mạng:</strong> Trạng thái chuyển thành <code>FAILED</code>; hiển thị nút Thử lại (Retry) với khả năng tiếp tục phiên upload (Resumable Upload) mà không tải lại từ đầu.</li>
          <li><strong>Người dùng chủ động hủy (User Cancel):</strong> Gọi phương thức <code>uploadTask.cancel()</code>, xóa ngay metadata <code>PENDING</code> trên Firestore để tránh tạo tệp rác.</li>
          <li><strong>Tệp mồ côi (Orphaned Files):</strong> Nếu upload Storage thành công nhưng ghi Firestore thất bại, Scheduled Cloud Function hàng tuần sẽ quét các tệp trong Storage không có metadata Firestore tương ứng để tự động dọn dẹp.</li>
          <li><strong>Bảo vệ truy cập trái phép:</strong> Security Rules kiểm tra nghiêm ngặt <code>request.auth.uid == resource.data.ownerUid</code>. Tuyệt đối không sinh public download URL vĩnh viễn cho tài liệu học tập cá nhân.</li>
        </ul>
      </div>
    </section>

    <!-- 8. SHARED DATA CONTRACTS -->
    <section class="doc-section" id="shared-contracts">
      <div class="doc-section-title">
        <span>8. Hợp đồng dữ liệu & Tích hợp liên phân hệ (Data Contracts)</span>
        <span class="badge badge-confirmed">Data Contracts</span>
      </div>

      <p>
        Bảng phân định quyền sở hữu dữ liệu (Ownership) của từng phân hệ trên Cloud Firestore theo chuẩn Baseline v3.1 - Mục 10.1:
      </p>

      <div class="table-responsive">
        <table class="data-table">
          <thead>
            <tr>
              <th>Logical Collection / Domain</th>
              <th>Phân hệ sở hữu (Owner)</th>
              <th>Phân hệ sử dụng (Consumers)</th>
              <th>Mục đích nghiệp vụ</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><code>users</code>, <code>userPreferences</code></td>
              <td>Core / TV1 + Tech Lead</td>
              <td>Tất cả các phân hệ</td>
              <td>Hồ sơ cá nhân, cài đặt giao diện, timezone</td>
            </tr>
            <tr>
              <td><code>semesters</code>, <code>courses</code>, <code>curricula</code>, <code>curriculumCourses</code>, <code>courseAttempts</code>, <code>gradeRules</code>, <code>graduationGoals</code></td>
              <td>TV4 – Academic Performance</td>
              <td>TV1, TV2, TV3, TV5</td>
              <td>Nguồn dữ liệu môn học duy nhất; tra cứu <code>courseId</code> cho Lịch học, Thư viện và Đồ án môn</td>
            </tr>
            <tr>
              <td><code>scheduleEvents</code>, <code>timetableSlots</code>, <code>deadlines</code>, <code>studyPlans</code>, <code>studySessions</code></td>
              <td>TV1 – Academic Planner</td>
              <td>TV3, TV5, TV2</td>
              <td>Lịch học, lịch bận phục vụ thuật toán tìm giờ họp nhóm TV3; hạn nộp bài tập; kế hoạch ôn thi</td>
            </tr>
            <tr>
              <td><code>documents</code>, <code>notes</code>, <code>summaries</code>, <code>quizSets</code>, <code>quizAttempts</code>, <code>flashcardSets</code></td>
              <td>TV2 – AI Learning</td>
              <td>TV1, TV3, TV4, TV5</td>
              <td>Thư viện tệp, tài nguyên học tập, tiến độ làm bài trắc nghiệm; cung cấp FileRepository chung</td>
            </tr>
            <tr>
              <td><code>projects</code>, <code>projectMembers</code>, <code>invites</code>, <code>tasks</code>, <code>milestones</code>, <code>taskComments</code>, <code>submissions</code>, <code>meetingPolls</code>, <code>meetings</code></td>
              <td>TV3 – Project Management</td>
              <td>TV1, TV5</td>
              <td>Không gian đồ án nhóm, phân công task, hạn chót nộp bài đưa vào Lịch TV1, minh chứng đưa vào Portfolio TV5</td>
            </tr>
            <tr>
              <td><code>careerGoals</code>, <code>skills</code>, <code>jobDescriptions</code>, <code>roadmaps</code>, <code>portfolioItems</code></td>
              <td>TV5 – Student Growth</td>
              <td>TV3, TV1</td>
              <td>Kỹ năng sinh viên phục vụ gợi ý phân công task; lộ trình học kỹ năng</td>
            </tr>
            <tr>
              <td><code>opportunitySources</code>, <code>opportunities</code>, <code>applications</code>, <code>crawlLogs</code></td>
              <td>TV5 – Student Growth</td>
              <td>TV1, TV4</td>
              <td>Học bổng, việc làm từ website trường; nhắc hạn nộp đơn; snapshot kết quả học tập để check điều kiện</td>
            </tr>
            <tr>
              <td><code>conductRecords</code>, <code>activities</code></td>
              <td>TV4 – Academic Performance</td>
              <td>TV5 – Student Growth</td>
              <td>Quản lý điểm rèn luyện và minh chứng hoạt động sinh viên</td>
            </tr>
            <tr>
              <td><code>notifications</code>, <code>deviceTokens</code>, <code>notificationOutbox</code></td>
              <td>Core Notification / Backend</td>
              <td>Tất cả các phân hệ</td>
              <td>Trung tâm thông báo trong app và token gửi push notification FCM</td>
            </tr>
            <tr>
              <td><code>aiUsage</code>, <code>supportIntents</code>, <code>bankTransactions</code></td>
              <td>Backend / Admin</td>
              <td>Client chỉ đọc dữ liệu của mình</td>
              <td>Theo dõi hạn ngạch gọi AI và lịch sử ủng hộ đồ án (Server-only write)</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 9. REPOSITORY STRUCTURE -->
    <section class="doc-section" id="repo-structure">
      <div class="doc-section-title">
        <span>9. Cấu trúc Repository & Mã nguồn chuẩn hóa</span>
        <span class="badge" style="background: var(--bg-surface-elevated); color: var(--text-muted);">Folder Tree</span>
      </div>

      <p>
        Cấu trúc repository phân tách theo mô hình nhiều module độc lập (Multi-module / Package-by-feature):
      </p>

      <div class="folder-tree-card">
        <div class="folder-tree-header">
          <span>Cấu trúc mã nguồn UniFlow</span>
          <button class="btn-copy-code" data-copy="#repo-tree-code" title="Copy cấu trúc cây">Copy tree</button>
        </div>
        <div class="folder-tree-body" id="repo-tree-code">UniFlow/
├── android/                             # Ứng dụng Android Native (Kotlin)
│   ├── app/src/main/java/vn/hcmus/uniflow/
│   │   ├── core/                        # Thành phần dùng chung (Auth, Network, DB, Common UI)
│   │   │   ├── data/
│   │   │   ├── domain/repository/       # FileRepository, ScheduleSharedRepository interfaces
│   │   │   └── ui/theme/                # Design Tokens, Typography, Colors
│   │   ├── feature/
│   │   │   ├── academic/                # Package TV1 (Khoa) - Lịch học & TKB
│   │   │   ├── learning/                # Package TV2 (Nam) - Tài liệu & AI Học tập
│   │   │   ├── project/                 # Package TV3 (An) - Đồ án & Nhóm
│   │   │   ├── performance/             # Package TV4 (Hoàng) - Điểm số & GPA
│   │   │   └── career/                  # Package TV5 (Đạt) - Sự nghiệp & Cơ hội
│   └── build.gradle.kts
├── backend/                             # Firebase Cloud Functions (Node.js/TypeScript)
│   ├── functions/src/
│   │   ├── ai/                          # geminiClient.ts adapter & prompts validator
│   │   ├── crawler/                     # Opportunity crawler script & parser
│   │   ├── notifications/               # FCM push dispatcher
│   │   └── webhook/                     # SePay donation webhook receiver (P2)
├── web/                                 # Web Upload tĩnh dành cho laptop (HTML/JS)
│   └── public/                          # Triển khai lên Firebase Hosting
├── docs/                                # Tài liệu kỹ thuật, sơ đồ kiến trúc
│   └── UniFlow_Project_Scope_and_Development_Guide_v3.1.md
├── index.html                           # Developer Handbook Overview (Trang này)
└── members/                             # 5 trang đặc tả kỹ thuật chi tiết của 5 thành viên</div>
      </div>
    </section>

    <!-- 10. DEVELOPMENT RULES -->
    <section class="doc-section" id="dev-rules">
      <div class="doc-section-title">
        <span>10. Quy tắc phát triển mã nguồn & Clean Architecture</span>
        <span class="badge badge-confirmed">Code Quality</span>
      </div>

      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 1rem;">
        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--accent-brand); margin-bottom: 0.5rem;">Kiến trúc 3 tầng (Clean Architecture)</h4>
          <p style="font-size: 0.85rem; color: var(--text-secondary); margin: 0;">
            • <strong>Data Layer:</strong> Data Source (Firestore/Storage SDK) + Entity / DTO + Mapper.<br>
            • <strong>Domain Layer:</strong> Business Models + Repository Interfaces + UseCases độc lập với Android framework.<br>
            • <strong>UI Layer:</strong> ViewModel quản lý <code>StateFlow&lt;UiState&gt;</code> và tiếp nhận <code>UiEvent</code> từ người dùng.
          </p>
        </div>

        <div style="background: var(--bg-surface); border: 1px solid var(--border-default); border-radius: var(--radius-md); padding: 1.25rem;">
          <h4 style="color: var(--color-p0); margin-bottom: 0.5rem;">Xử lý 4 trạng thái UI bắt buộc</h4>
          <p style="font-size: 0.85rem; color: var(--text-secondary); margin: 0;">
            Mọi màn hình đều phải thể hiện rõ:
            <br>1. <code>Loading</code>: Shimmer hoặc vòng xoay tiến trình rõ ràng.
            <br>2. <code>Empty</code>: Hình minh họa và nút hướng dẫn thêm mới khi chưa có dữ liệu.
            <br>3. <code>Error</code>: Thông báo lỗi thân thiện kèm nút Thử lại (Retry).
            <br>4. <code>Success</code>: Dữ liệu hiển thị đầy đủ và cập nhật tức thì.
          </p>
        </div>
      </div>
    </section>

    <!-- 11. GIT WORKFLOW & PULL REQUESTS -->
    <section class="doc-section" id="git-workflow">
      <div class="doc-section-title">
        <span>11. Quy trình Git, Nhánh & Pull Request (PR)</span>
        <span class="badge" style="background: var(--bg-surface-elevated); color: var(--text-muted);">Git Guidelines</span>
      </div>

      <p>
        Nhóm 08 (TabToCode) áp dụng mô hình phân nhánh chuẩn GitFlow rút gọn:
      </p>

      <pre class="mermaid">
gitGraph
   commit id: "Initial Skeleton"
   branch develop
   checkout develop
   commit id: "Setup Core & CI"
   branch feature/academic
   checkout feature/academic
   commit id: "feat(tv1): timetable crud"
   checkout develop
   branch feature/learning
   checkout feature/learning
   commit id: "feat(tv2): web upload p0"
   checkout feature/academic
   commit id: "feat(tv1): calendar week view"
   checkout develop
   merge feature/academic id: "PR #2: Merge TV1"
   checkout develop
   merge feature/learning id: "PR #3: Merge TV2"
   checkout main
   merge develop id: "Release v1.0 MVP" tag: "v1.0"
      </pre>

      <ul style="font-size: 0.875rem; line-height: 1.7; color: var(--text-secondary); margin-top: 1rem;">
        <li><code>main</code>: Nhánh phát hành chính thức, luôn trong trạng thái ổn định và sẵn sàng demo. Được bảo vệ (Protected Branch).</li>
        <li><code>develop</code>: Nhánh tích hợp chung của cả 5 thành viên trước khi đưa vào bản release.</li>
        <li><code>feature/&lt;tên-phân-hệ&gt;</code>: Nhánh làm việc riêng của từng thành viên (<code>feature/academic</code>, <code>feature/learning</code>, <code>feature/project</code>, <code>feature/performance</code>, <code>feature/career</code>).</li>
        <li><strong>Conventional Commits:</strong> Tuân thủ tiền tố: <code>feat:</code>, <code>fix:</code>, <code>docs:</code>, <code>test:</code>, <code>refactor:</code>, <code>chore:</code>.</li>
      </ul>
    </section>

    <!-- 12. MILESTONES & 28/11 CHECKPOINT -->
    <section class="doc-section" id="milestones">
      <div class="doc-section-title">
        <span>12. Kế hoạch triển khai 10 tuần & Checkpoint 28/11/2026</span>
        <span class="badge badge-confirmed">Roadmap M0–M6</span>
      </div>

      <p>
        Trình tự kế hoạch 10 tuần chuẩn hóa từ Baseline v3.1 - Mục 12.1:
      </p>

      <div class="table-responsive">
        <table class="data-table">
          <thead>
            <tr>
              <th>Mốc (Milestone)</th>
              <th>Thời gian</th>
              <th>Nội dung trọng tâm</th>
              <th>Đầu ra bàn giao (Deliverables)</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><strong>M0 – Requirement & Architecture</strong></td>
              <td>Tuần 1</td>
              <td>Chốt 25 màn hình, P0/P1/P2, ERD logic, Data Contracts, cấu hình Firebase và phân chia package</td>
              <td>Skeleton project, Contract interface chung để 5 thành viên code song song</td>
            </tr>
            <tr>
              <td><strong>M1 – Core Application & Auth</strong></td>
              <td>Tuần 2</td>
              <td>Firebase Authentication, Root Navigation, Shared Design System, Security Rules cơ bản, fake repository</td>
              <td>App chạy đăng nhập được, tài khoản kiểm thử hoạt động</td>
            </tr>
            <tr>
              <td><strong>M2 – Personal Study & Documents</strong></td>
              <td>Tuần 3–4</td>
              <td>TV1 lịch & deadline; <strong>TV2 Thư viện & Web Upload P0 từ laptop</strong>; TV4 môn học; PoC AI/OCR</td>
              <td>TKB hoạt động, tài liệu kéo thả từ laptop hiển thị ngay trên điện thoại</td>
            </tr>
            <tr>
              <td><strong>M3 – Project & Performance</strong></td>
              <td>Tuần 5–6</td>
              <td>TV3 đồ án nhóm, bảng Kanban, cột mốc; TV4 kết quả học tập, tính GPA, điểm rèn luyện</td>
              <td>Kéo thả task realtime, biểu đồ GPA và lộ trình môn tiên quyết</td>
            </tr>
            <tr>
              <td><strong>M4 – Growth & Integration</strong></td>
              <td>Tuần 7–8</td>
              <td>TV5 hồ sơ kỹ năng, PoC crawler học bổng; TV1 tìm lịch thi; TV3 tìm lịch họp nhóm; liên thông dữ liệu</td>
              <td>5 phân hệ P0 kết nối mượt mà qua cơ sở dữ liệu chung</td>
            </tr>
            <tr>
              <td><strong>M5 – System Integration</strong></td>
              <td>Tuần 9</td>
              <td>Tối ưu Security Rules, kiểm tra quota AI, thông báo push FCM, xử lý ngoại lệ tệp và mạng</td>
              <td>Build tích hợp kiểm thử quyền truy cập chéo và lỗi ngoại lệ</td>
            </tr>
            <tr>
              <td><strong>M6 – QA, Polish & Final Presentation</strong></td>
              <td>Tuần 10</td>
              <td>Kiểm thử toàn bộ 25 màn hình, tài liệu README, xuất file APK phát hành, chuẩn bị slide demo</td>
              <td>Bản release hoàn chỉnh sẵn sàng thuyết trình và bảo vệ đồ án</td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Checkpoint 28/11/2026 -->
      <div class="callout callout-info" style="margin-top: 1.5rem;">
        <div class="callout-icon">🎯</div>
        <div class="callout-body">
          <div class="callout-title">Checkpoint báo cáo tiến độ và demo ngày 28/11/2026 (Tham chiếu tài liệu gốc)</div>
          <p style="font-size: 0.875rem; margin-bottom: 0.5rem;">
            Theo kế hoạch tham chiếu, toàn bộ 5 thành viên thực hiện báo cáo ngắn (5–10 phút/người) để demo trực tiếp mã nguồn trên branch/build thực tế và giải trình về các tính năng P0 đã đạt được. Mẫu báo cáo quy định:
          </p>
          <pre style="background: var(--bg-surface-elevated); padding: 0.75rem; border-radius: var(--radius-sm); font-size: 0.8rem; margin: 0; color: var(--text-main);">
TV / Feature package:
5 màn hình phụ trách:
P0 đã hoàn thành / đang làm / chưa làm:
Demo thực tế (nhánh Git / build APK):
PoC AI hoặc Crawler (nếu phụ trách):
Vấn đề kỹ thuật & Dependency đang vướng:
Phương án dự phòng (Fallback):
Kế hoạch sprint tiếp theo:</pre>
        </div>
      </div>
    </section>

    <!-- 13. OPEN DECISIONS & REFERENCES -->
    <section class="doc-section" id="risks-refs">
      <div class="doc-section-title">
        <span>13. Các quyết định cần xác nhận & Tài liệu tham khảo</span>
        <span class="badge badge-proposed">Pending Decisions</span>
      </div>

      <p>
        Danh mục 9 vấn đề kỹ thuật nhóm cần họp thống nhất trước khi bước vào giai đoạn code sâu (Baseline v3.1 - Mục 13.2):
      </p>

      <div class="table-responsive">
        <table class="data-table">
          <thead>
            <tr>
              <th>Vấn đề</th>
              <th>Thực trạng hiện tại</th>
              <th>Hành động cần làm của nhóm</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><strong>1. XML Layouts hay Jetpack Compose</strong></td>
              <td>Proposal ghi XML, kế hoạch v2.1 ghi Compose</td>
              <td>Tech Lead và cả nhóm chốt 1 hướng duy nhất; không tự ý trộn lẫn framework gây xung đột dependencies.</td>
            </tr>
            <tr>
              <td><strong>2. Tài khoản Billing Firebase Blaze</strong></td>
              <td>Cloud Storage & Functions yêu cầu gói Blaze</td>
              <td>Chọn thành viên sở hữu thẻ thanh toán, thiết lập ngân sách cảnh báo 5$, cấu hình giới hạn quota rate limit.</td>
            </tr>
            <tr>
              <td><strong>3. Lựa chọn Model Gemini AI</strong></td>
              <td>Chưa khóa cứng model trước khi thử nghiệm</td>
              <td>Chạy PoC đo lường tốc độ và chất lượng JSON schema trên <code>gemini-1.5-flash</code> hoặc <code>gemini-2.5-flash</code>.</td>
            </tr>
            <tr>
              <td><strong>4. Quyền Crawler website trường</strong></td>
              <td>Website CTSV & FIT HCMUS có thể thay đổi cấu trúc</td>
              <td>Kiểm tra <code>robots.txt</code>, kiểm tra RSS feed thực tế; luôn giữ luồng nhập thủ công làm P0 cứu cánh.</td>
            </tr>
            <tr>
              <td><strong>5. Xác minh Quy chế học vụ HCMUS</strong></td>
              <td>Cách tính điểm chữ, học lại, hạ hạng bằng</td>
              <td>Kiểm tra chính xác quy chế tín chỉ của trường theo khóa tuyển sinh; UI hiển thị rõ là "Ước tính GPA".</td>
            </tr>
            <tr>
              <td><strong>6. Chốt Data Contracts & Subcollections</strong></td>
              <td>Quy định path Firestore và DTO Kotlin</td>
              <td>Tech Lead phê duyệt DTO chung trước khi các thành viên viết logic Repository.</td>
            </tr>
            <tr>
              <td><strong>7. Phân bổ hỗ trợ kỹ thuật</strong></td>
              <td>TV3 (18 features) và TV5 (17 features) có khối lượng lớn</td>
              <td>Phân bổ các thành viên khác hỗ trợ review hoặc chia sẻ viết logic backend Cloud Functions.</td>
            </tr>
            <tr>
              <td><strong>8. Cổng thanh toán SePay (Buy Me a Coffee)</strong></td>
              <td>Tính năng mở rộng P2 sau khi hoàn thành MVP</td>
              <td>Chỉ triển khai sau khi đã kiểm tra an toàn webhook và đăng ký tài khoản SePay test mode.</td>
            </tr>
            <tr>
              <td><strong>9. Lịch báo cáo chính thức</strong></td>
              <td>Mốc tham chiếu 28/11/2026</td>
              <td>Cập nhật theo thông báo lịch bảo vệ và nộp bài chính thức của giảng viên bộ môn.</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div style="margin-top: 1.5rem;">
        <h4>Tài liệu tham khảo chính thức</h4>
        <ul style="font-size: 0.85rem; line-height: 1.7; color: var(--text-secondary);">
          <li>Android Guide: <a href="https://developer.android.com/topic/architecture" target="_blank">Guide to App Architecture</a></li>
          <li>Firebase Documentation: <a href="https://firebase.google.com/docs" target="_blank">Firebase Docs (Auth, Firestore, Storage, Functions)</a></li>
          <li>Google GenAI SDK: <a href="https://ai.google.dev/docs" target="_blank">Google Gemini API Reference</a></li>
          <li>Google ML Kit: <a href="https://developers.google.com/ml-kit/vision/text-recognition/v2/android" target="_blank">Text Recognition on Android</a></li>
        </ul>
      </div>
    </section>
    """

    full_html = render_html_page(
        title="Project Overview & Development Guide",
        active_key="overview",
        content_html=content,
        toc_items=toc_items,
        is_member_page=False
    )

    out_path = os.path.join(ROOT_DIR, 'index.html')
    with open(out_path, 'w', encoding='utf-8') as f:
        f.write(full_html)

    print(f"Generated: {out_path} ({len(full_html.encode('utf-8'))} bytes)")

if __name__ == '__main__':
    generate_index_html()
'''

with open('scripts/generate_overview_page.py', 'w', encoding='utf-8') as f:
    f.write(content)

print("Successfully written scripts/generate_overview_page.py")
