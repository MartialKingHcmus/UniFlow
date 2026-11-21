# -*- coding: utf-8 -*-

OVERVIEW_HTML = """
        <!-- Hero Section -->
        <div class="hero" id="tong-quan">
            <div class="hero-badge">UniFlow Architecture & Project Specification v2.1</div>
            <h2 class="hero-title">UniFlow – Smart Student Planner & Project Collaboration</h2>
            <p class="hero-subtitle">
                Ứng dụng Android thế hệ mới kết hợp toàn diện giữa <strong>quản lý học tập cá nhân</strong>, <strong>trợ lý AI thông minh trên tài liệu thực tế</strong> và <strong>không gian làm việc nhóm, đồ án chuyên sâu</strong>. Thiết kế chuẩn hóa cho 5 thành viên phát triển song song, giảm thiểu tối đa conflict khi tích hợp.
            </p>
            <div class="hero-stats">
                <div class="stat-card">
                    <div class="stat-num">5</div>
                    <div class="stat-label">Thành viên phụ trách</div>
                </div>
                <div class="stat-card">
                    <div class="stat-num">25 + 5</div>
                    <div class="stat-label">Màn hình (Chính + Bổ sung)</div>
                </div>
                <div class="stat-card">
                    <div class="stat-num">8</div>
                    <div class="stat-label">Điểm chạm AI thực tế</div>
                </div>
                <div class="stat-card">
                    <div class="stat-num">28/11</div>
                    <div class="stat-label">Hạn Demo Tiến Độ Toàn Nhóm</div>
                </div>
            </div>
        </div>

        <!-- Universal Progress Checkpoint Banner -->
        <div class="deadline-banner">
            <div>
                <div class="deadline-date">
                    <span class="deadline-badge">🔴 DEADLINE CHECKPOINT QUAN TRỌNG</span>
                    <span>28/11/2026 – Báo Cáo Tiến Độ & Demo Dự Án</span>
                </div>
                <div class="deadline-sub-text">
                    <strong>Yêu cầu bắt buộc áp dụng cho TẤT CẢ 5 THÀNH VIÊN:</strong> Báo cáo tiến độ phân hệ của mình, thực hiện <strong>DEMO trực tiếp những gì đã làm được</strong> và trình bày rõ ràng <strong>KẾ HOẠCH dự định triển khai tiếp theo</strong>.
                </div>
            </div>
            <div>
                <span class="badge badge-p0" style="font-size: 11.5px; padding: 6px 12px;">Bắt buộc 5/5 thành viên</span>
            </div>
        </div>

        <!-- 3 Value Pillars -->
        <div class="pillars-grid">
            <div class="pillar-card">
                <div class="pillar-icon study">📚</div>
                <h3 class="pillar-title">1. Study Management</h3>
                <p class="pillar-desc">Quản lý lịch học, thời khóa biểu, lịch thi, kho tài liệu học tập và deadline bài tập cá nhân tự động theo kỳ học.</p>
            </div>
            <div class="pillar-card">
                <div class="pillar-icon team">👥</div>
                <h3 class="pillar-title">2. Team Project Management</h3>
                <p class="pillar-desc">Quản lý bài tập lớn, seminar, đồ án nhóm: Thành viên, phân công task Kanban, cột mốc Milestone và theo dõi tiến độ minh bạch.</p>
            </div>
            <div class="pillar-card">
                <div class="pillar-icon prod">⚡</div>
                <h3 class="pillar-title">3. Student Productivity</h3>
                <p class="pillar-desc">Nâng tầm năng suất với AI trợ lý tài liệu RAG, OCR lịch học, widget màn hình khóa tiện lợi và phiên làm việc tập trung Pomodoro.</p>
            </div>
        </div>

        <!-- Design Principles Callout -->
        <div class="callout callout-info">
            <div class="callout-icon">💡</div>
            <div class="callout-body">
                <h4>Nguyên Tắc Thiết Kế Định Hướng Sản Phẩm Thực Tế</h4>
                <ul style="margin-left: 18px; margin-top: 4px;">
                    <li><strong>Mỗi thành viên 5 màn hình chính:</strong> Có luồng dữ liệu hai chiều thực tế (CRUD, Firestore/Room, UI State), không làm màn hình tĩnh hiển thị thông tin đơn thuần.</li>
                    <li><strong>Minh bạch tiến độ – Không chấm điểm chủ quan:</strong> Loại bỏ hoàn toàn cơ chế chấm điểm năng lực hay xếp hạng đóng góp cá nhân. Hệ thống chỉ ghi nhận trạng thái task thực tế (To Do/In Progress/Review/Done/Blocked) và thời điểm hoàn thành để báo cáo khách quan.</li>
                    <li><strong>Tích hợp Google Drive thông minh:</strong> Người dùng kết nối Drive và chọn file qua Storage Access Framework / Google Picker; UniFlow chỉ lưu tham chiếu (Metadata, File ID, Link) mà không cần xây dựng hệ thống upload/download file tốn kém tài nguyên.</li>
                    <li><strong>Human-in-the-loop AI:</strong> Mọi kết quả xử lý từ AI (OCR lịch học, trích xuất deadline, tóm tắt, đề xuất task WBS, tạo quiz) đều ở dạng Preview để người dùng kiểm tra và xác nhận trước khi lưu vào cơ sở dữ liệu.</li>
                </ul>
            </div>
        </div>

        <!-- Live Filter Box -->
        <div class="filter-box">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#64748b" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line></svg>
            <input type="text" id="taskSearchInput" class="filter-input" placeholder="Tìm kiếm nhanh thành viên (Khoa, Nam, An, Hoàng, Đạt), màn hình, nhiệm vụ, từ khóa AI (OCR, RAG, SePay)..." onkeyup="filterContent()">
        </div>

        <!-- Overview Matrix Table -->
        <div class="section">
            <div class="section-header">
                <h3 class="section-title">
                    <span>📋 Ma Trận Phân Công Tổng Quan 5 Thành Viên & Deadline 28/11</span>
                </h3>
                <span class="section-tag">25 Màn hình chính + Phân hệ Hệ thống</span>
            </div>

            <div class="table-responsive">
                <table>
                    <thead>
                        <tr>
                            <th style="width: 140px;">Thành viên</th>
                            <th style="width: 200px;">Phân hệ nghiệp vụ</th>
                            <th style="width: 140px;">Package sở hữu</th>
                            <th>5 Màn hình chính & Tính năng triển khai</th>
                            <th style="width: 170px;">Trọng tâm AI</th>
                            <th style="width: 140px;">Hạn chót Demo</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td>
                                <strong>Võ Minh Khoa</strong><br>
                                <span class="badge badge-package">TV1</span>
                            </td>
                            <td>
                                <strong>Academic Planner & Smart Schedule</strong><br>
                                <span class="badge badge-role">Lịch học cá nhân</span>
                            </td>
                            <td><span class="badge badge-package">feature/academic</span></td>
                            <td>
                                1. Student Dashboard<br>
                                2. Timetable Management & OCR Import<br>
                                3. Academic Calendar<br>
                                4. Deadline Center & AI Scanner<br>
                                5. Smart Schedule, Reminder & Widget<br>
                                <em>+ Daily Briefing, Exam Countdown, Lock Screen Widget</em>
                            </td>
                            <td>
                                <span class="badge badge-ai-fair">Khá</span> OCR Thời khóa biểu<br>
                                <span class="badge badge-ai-high">Cao</span> AI Deadline Scanner<br>
                                <span class="badge badge-ai-fair">Khá</span> AI Smart Planner
                            </td>
                            <td>
                                <span class="badge badge-p0">28/11/2026</span><br>
                                <span style="font-size:11px; color:#be123c; font-weight:600;">Demo + Kế hoạch</span>
                            </td>
                        </tr>
                        <tr>
                            <td>
                                <strong>Nguyễn Quốc Nam</strong><br>
                                <span class="badge badge-package">TV2</span>
                            </td>
                            <td>
                                <strong>AI Learning Space & Google Drive</strong><br>
                                <span class="badge badge-role">Tài liệu & Tự học</span>
                            </td>
                            <td><span class="badge badge-package">feature/learning</span></td>
                            <td>
                                1. My Courses<br>
                                2. Course Resource Library & Google Drive<br>
                                3. AI Course Tutor – RAG<br>
                                4. AI Summary & Notes<br>
                                5. Smart Quiz & Flashcards<br>
                                <em>+ Document Search, Course Sharing, Learning History</em>
                            </td>
                            <td>
                                <span class="badge badge-ai-fair">Khá</span> AI Course Tutor (RAG)<br>
                                <span class="badge badge-ai-high">Cao</span> AI Summary & Notes<br>
                                <span class="badge badge-ai-high">Cao</span> AI Smart Quiz & Flashcards
                            </td>
                            <td>
                                <span class="badge badge-p0">28/11/2026</span><br>
                                <span style="font-size:11px; color:#be123c; font-weight:600;">Demo + Kế hoạch</span>
                            </td>
                        </tr>
                        <tr>
                            <td>
                                <strong>Huỳnh Vĩnh An</strong><br>
                                <span class="badge badge-package">TV3</span>
                            </td>
                            <td>
                                <strong>Project Workspace & Task Management</strong><br>
                                <span class="badge badge-role">Nhóm & Kanban Task</span>
                            </td>
                            <td><span class="badge badge-package">feature/project</span></td>
                            <td>
                                1. Project Dashboard & Creation<br>
                                2. Team Management & Invitation<br>
                                3. Project Task Board (Kanban 5 cột)<br>
                                4. Task Detail & Deadline Management<br>
                                5. Milestone & Project Timeline<br>
                                <em>+ Task Dependency, Resource Links (Drive/GitHub), Comments</em>
                            </td>
                            <td>
                                <span class="badge badge-ai-high">Cao</span> AI Project Planner / Subtask Breakdown (WBS)
                            </td>
                            <td>
                                <span class="badge badge-p0">28/11/2026</span><br>
                                <span style="font-size:11px; color:#be123c; font-weight:600;">Demo + Kế hoạch</span>
                            </td>
                        </tr>
                        <tr>
                            <td>
                                <strong>Trương Lê Vũ Hoàng</strong><br>
                                <span class="badge badge-package">TV4</span>
                            </td>
                            <td>
                                <strong>Team Collaboration & Focus</strong><br>
                                <span class="badge badge-role">Cộng tác & Tập trung</span>
                            </td>
                            <td><span class="badge badge-package">feature/collaboration</span></td>
                            <td>
                                1. Team Chat & Discussion<br>
                                2. Live Team Activity & Presence<br>
                                3. Group Focus Session (Pomodoro Nhóm)<br>
                                4. SOS Collaboration<br>
                                5. Project Activity Feed & Team Calendar<br>
                                <em>+ Quick Poll, Shared Notes, Activity Audit (Đã bỏ Voice Message)</em>
                            </td>
                            <td>
                                <span class="badge badge-ai-high">Cao</span> AI Chat Digest / Discussion Summary (Thay thế AI Meeting)
                            </td>
                            <td>
                                <span class="badge badge-p0">28/11/2026</span><br>
                                <span style="font-size:11px; color:#be123c; font-weight:600;">Demo + Kế hoạch</span>
                            </td>
                        </tr>
                        <tr>
                            <td>
                                <strong>Trần Tiến Đạt</strong><br>
                                <span class="badge badge-package">TV5</span>
                            </td>
                            <td>
                                <strong>Team Progress & Tracking</strong><br>
                                <span class="badge badge-role">Tiến độ & Báo cáo</span>
                            </td>
                            <td><span class="badge badge-package">feature/progress</span></td>
                            <td>
                                1. Team Progress Dashboard<br>
                                2. Member Task Overview<br>
                                3. Deadline Tracking<br>
                                4. Milestone Progress Tracker<br>
                                5. Project Progress Report (PDF/CSV)<br>
                                <em>+ AI Risk Radar, Biểu đồ Burndown, Export Báo cáo</em>
                            </td>
                            <td>
                                <span class="badge badge-ai-high">Cao</span> AI Project Risk Radar<br>
                                <span class="badge badge-ai-high">Cao</span> AI Report Interpreter (Diễn giải số liệu)
                            </td>
                            <td>
                                <span class="badge badge-p0">28/11/2026</span><br>
                                <span style="font-size:11px; color:#be123c; font-weight:600;">Demo + Kế hoạch</span>
                            </td>
                        </tr>
                        <tr style="background: #faf5ff;">
                            <td>
                                <strong>TOÀN NHÓM</strong><br>
                                <span class="badge badge-package" style="background:#f3e8ff; color:#7e22ce;">System</span>
                            </td>
                            <td>
                                <strong>System Features & Core Infrastructure</strong><br>
                                <span class="badge badge-role" style="background:#f3e8ff; color:#7e22ce;">Hệ thống & Cà phê</span>
                            </td>
                            <td><span class="badge badge-package">core/*, backend/</span></td>
                            <td>
                                1. Buy Me a Coffee (5 màn hình: Support, VietQR, Status, Wall, Admin)<br>
                                2. Authentication & Account (Firebase Auth, Google Sign-In)<br>
                                3. Notification Center & Reminder Engine (FCM, Channels, WorkManager)<br>
                                4. Lock Screen Schedule & Android Glance Widget<br>
                                5. Common Navigation, Theme Dark/Light, Global Search, Offline Cache
                            </td>
                            <td>
                                Bảo mật API Key Server-side (Node.js Express), Quản lý Quota Gemini
                            </td>
                            <td>
                                <span class="badge badge-role">Tích hợp M5</span>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
"""
