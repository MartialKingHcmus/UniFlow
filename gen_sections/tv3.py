# -*- coding: utf-8 -*-

TV3_HTML = """
        <!-- MEMBER 3 SECTION -->
        <div class="member-block" id="tv3">
            <div class="member-header">
                <div class="member-meta">
                    <div class="member-avatar" style="background: linear-gradient(135deg, #4f46e5, #7c3aed);">03</div>
                    <div class="member-info">
                        <h3>
                            <span>Thành viên 3 – Huỳnh Vĩnh An</span>
                            <span class="badge badge-package">package: feature/project</span>
                        </h3>
                        <p><strong>Phân hệ: Project Workspace & Task Management</strong> – Chịu trách nhiệm kiến trúc làm việc nhóm: Quản lý dự án, thành viên, bảng Kanban Task, chi tiết công việc và các cột mốc Milestone.</p>
                    </div>
                </div>
                <div>
                    <span class="badge badge-p0">Team Backbone (Schema Owner)</span>
                </div>
            </div>

            <!-- Member Deadline Checkpoint -->
            <div class="deadline-banner">
                <div>
                    <div class="deadline-date">
                        <span class="deadline-badge">⏰ DEADLINE 28/11/2026</span>
                        <span>Báo Cáo Tiến Độ Phân Hệ Project & Tasks (Huỳnh Vĩnh An)</span>
                    </div>
                    <div class="deadline-sub-text">
                        <strong>Nội dung bắt buộc:</strong> Trình bày & DEMO các màn hình đã làm (Project Dashboard, Tạo dự án, Mời thành viên qua mã/link, Bảng Kanban 5 cột chuyển trạng thái, Task Detail & Milestone) và nêu rõ kế hoạch hoàn thiện tiếp theo.
                    </div>
                </div>
                <span class="badge badge-p0">Bắt buộc Demo</span>
            </div>

            <div class="screens-grid">
                <!-- Screen 1 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">4.1. Project Dashboard & Creation</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tổng quan danh sách tất cả các dự án nhóm đang tham gia (Grid / List view với % tiến độ, số thành viên, deadline tổng thể).</li>
                            <li>Tạo dự án mới: Nhập tên dự án, mô tả, chọn môn học liên kết (từ TV2), thời gian bắt đầu và deadline tổng thể.</li>
                            <li>Lưu trữ (Archive) dự án khi hoàn thành; ghim (Pin) dự án quan trọng lên đầu màn hình.</li>
                            <li><strong>Project Resource Links (Tính năng nâng cao):</strong> Gắn trực tiếp link Thư mục Google Drive chung và GitHub Repository vào trang chủ dự án.</li>
                            <li><strong>Project Templates:</strong> Cho phép tạo dự án nhanh từ mẫu có sẵn (Đồ án môn học, Bài tập lớn, Seminar).</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý nghiệp vụ:</div>
                            User tạo dự án ➔ Sinh <code>projectId</code> ➔ Lưu <code>projects</code> ➔ Tự động thêm người tạo vào <code>projectMembers</code> với vai trò <code>LEADER</code> ➔ Mở trực tiếp Project Workspace.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> projects, projectMembers, courses</span>
                        <span><strong>Tech:</strong> Compose, StateFlow, Firestore Realtime</span>
                    </div>
                </div>

                <!-- Screen 2 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">4.2. Team Management & Invitation</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Quản lý danh sách thành viên trong nhóm kèm ảnh đại diện, vai trò (Trưởng nhóm / Thành viên).</li>
                            <li>Mời thành viên đa phương thức: Gửi lời mời qua Email/Username, tạo <strong>Mã mời dự án (Project Code 6 ký tự)</strong> hoặc tạo <strong>Deep Link liên kết mời</strong>.</li>
                            <li>Cơ chế phân quyền chặt chẽ: Chỉ Trưởng nhóm (Leader) mới có quyền duyệt thành viên mới, chuyển nhượng quyền leader hoặc xóa thành viên khỏi nhóm.</li>
                            <li>Hiển thị trạng thái lời mời đang chờ duyệt (Pending Invitations).</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý mời thành viên:</div>
                            Leader tạo Invite Code / Link ➔ Thành viên nhập mã hoặc bấm link ➔ Kiểm tra hợp lệ ➔ Thêm bản ghi <code>projectMembers</code> ➔ Bắn thông báo FCM cho cả nhóm qua Notification Center.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> projectMembers, projectInvitations, users</span>
                        <span><strong>Tech:</strong> Firestore Transactions, Dynamic Deep Links, FCM</span>
                    </div>
                </div>

                <!-- Screen 3 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">4.3. Project Task Board (Kanban 5 Cột)</span>
                            <span class="badge badge-p0">P0 - Cốt lõi</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Bảng quản lý công việc Kanban tương tác cao với 5 trạng thái chuẩn hóa: <code>TO DO</code>, <code>IN PROGRESS</code>, <code>REVIEW</code>, <code>DONE</code>, <code>BLOCKED</code>.</li>
                            <li>Kéo thả hoặc chuyển cột nhanh giữa các trạng thái nhiệm vụ; đồng bộ thời gian thực cho tất cả thành viên trong nhóm.</li>
                            <li>Khi chuyển sang <code>BLOCKED</code>, hệ thống bắt buộc nhập lý do bị chặn để các thành viên khác kịp thời hỗ trợ (liên kết với phân hệ SOS của TV4).</li>
                            <li>Bộ lọc đa năng: Lọc task theo thành viên phụ trách (Assignee), theo cột mốc Milestone, mức độ ưu tiên hoặc nhãn gắn thẻ (Labels).</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Kanban:</div>
                            Lắng nghe Snapshot Firestore của collection <code>tasks</code> theo <code>projectId</code> ➔ Nhóm task theo <code>status</code> ➔ Cập nhật trạng thái kèm ghi nhận lịch sử vào <code>taskStatusLogs</code> ➔ Thông báo UI tức thì.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> tasks, taskStatusLogs, projectMembers</span>
                        <span><strong>Tech:</strong> Compose Drag & Drop / Gesture, Firestore Snapshot</span>
                    </div>
                </div>

                <!-- Screen 4 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">4.4. Task Detail & Deadline Management</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tạo và chỉnh sửa chi tiết nhiệm vụ: Tiêu đề, mô tả định dạng Markdown, người phụ trách, độ ưu tiên (Low, Medium, High, Urgent), hạn nộp chính xác (<code>dueAt</code>).</li>
                            <li>Checklist việc nhỏ cần làm (Sub-tasks checklist) tích chọn tiến độ từng việc.</li>
                            <li><strong>Task Dependency (Tính năng nâng cao):</strong> Thiết lập quan hệ phụ thuộc (Task A phải hoàn thành xong trước khi Task B có thể chuyển sang In Progress).</li>
                            <li><strong>Task Comments:</strong> Trao đổi, thảo luận trực tiếp ngay bên dưới từng nhiệm vụ cụ thể.</li>
                            <li>Lịch sử minh bạch: Ghi nhận thời điểm tạo, người cập nhật và các lần thay đổi deadline vào <code>taskStatusLogs</code>.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý nghiệp vụ:</div>
                            Chỉ Assignee hoặc Leader mới có quyền chuyển status ➔ Kiểm tra điều kiện dependency ➔ Cập nhật <code>tasks</code> ➔ Ghi log ➔ Gửi thông báo nhắc deadline tự động trước 24 giờ và 1 giờ.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> tasks, taskComments, taskStatusLogs</span>
                        <span><strong>Tech:</strong> Firestore, WorkManager, Compose Markdown</span>
                    </div>
                </div>

                <!-- Screen 5 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">4.5. Milestone & Project Timeline</span>
                            <span class="badge badge-p1">P1 - Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Quản lý các giai đoạn / cột mốc lớn của dự án (Ví dụ: M1 Phân tích, M2 Thiết kế & Code, M3 Tích hợp, M4 Kiểm thử).</li>
                            <li>Đặt ngày bắt đầu, hạn chót deadline milestone; liên kết các task thuộc milestone tương ứng.</li>
                            <li>Tự động tính toán tiến độ hoàn thành của milestone theo công thức: <code>Progress % = (Số task Done / Tổng số task) × 100%</code>.</li>
                            <li>Hiển thị Timeline trực quan theo dạng Gantt Chart thu nhỏ thể hiện thứ tự nối tiếp giữa các giai đoạn.</li>
                            <li><strong>AI Project Planner / Subtask Breakdown (Tính năng nâng cao):</strong> AI phân tích đề bài đồ án để tự động đề xuất danh sách Milestone và phân rã các Task con chi tiết.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Milestone:</div>
                            Truy vấn <code>milestones</code> ➔ Kết nối bảng <code>tasks</code> theo <code>milestoneId</code> ➔ Tính tỷ lệ hoàn thành ➔ Cảnh báo trực quan nếu milestone gần đến hạn mà còn nhiều task chưa Done.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> milestones, tasks, projects</span>
                        <span><strong>Tech:</strong> Compose Canvas (Timeline), StateFlow</span>
                    </div>
                </div>
            </div>

            <!-- AI Feasibility & Tech Guide Box for TV3 -->
            <div class="ai-dedicated-box">
                <div class="ai-box-badge">🤖 Đánh Giá Khả Thi AI & Hướng Dẫn Triển Khai – Huỳnh Vĩnh An (TV3)</div>
                <div class="ai-title">
                    <span>Phân Hệ AI: AI Project Planner & Subtask Breakdown (WBS Generator)</span>
                    <span class="badge badge-ai-high">Độ Khả Thi: Khá Cao | Phức Tạp: Trung Bình</span>
                </div>

                <div class="ai-grid">
                    <div class="ai-card">
                        <div class="ai-card-title">1. Phân Tích Nghiệp Vụ & Khả Thi</div>
                        <p><strong>Nghiệp vụ:</strong> Khi bắt đầu đồ án mới, sinh viên thường lúng túng không biết chia nhỏ công việc thành những giai đoạn và task cụ thể nào.</p>
                        <p style="margin-top: 6px;"><strong>Khả năng AI:</strong> Mô hình ngôn ngữ lớn (LLM) cực kỳ xuất sắc trong việc phân tích đề bài đặc tả phần mềm để lập cấu trúc phân rã công việc (WBS – Work Breakdown Structure).</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">2. Luồng Xử Lý Dữ Liệu (Workflow)</div>
                        <ol style="padding-left: 14px;">
                            <li>Trưởng nhóm nhập Tên đồ án, Mô tả yêu cầu, Deadline tổng thể và Số lượng thành viên nhóm.</li>
                            <li>Backend gọi Gemini với Structured Output sinh JSON chứa: Danh sách Milestones ➔ Mỗi milestone chứa các Tasks đề xuất, thời gian dự kiến và phụ thuộc.</li>
                            <li>Giao diện hiển thị cây công việc xem trước (Preview WBS).</li>
                            <li><strong>Trưởng nhóm chỉnh sửa, phân công người làm và xác nhận</strong> ➔ Hệ thống tạo hàng loạt (Batch write) vào Firestore.</li>
                        </ol>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">3. Quy Tắc Vàng Kiểm Soát AI (Human-in-the-Loop)</div>
                        <p><strong>Tuyệt đối không để AI tự ý giao việc:</strong> AI chỉ đóng vai trò gợi ý cơ cấu công việc. Chỉ Trưởng nhóm là người có thẩm quyền quyết định phân công ai làm task nào.</p>
                        <p style="margin-top: 6px;"><strong>Ước lượng thời gian:</strong> AI gợi ý mốc thời gian dựa trên deadline tổng, nhưng người dùng có thể kéo thả điều chỉnh lại ngày kết thúc cho từng task.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">4. Tài Liệu Hướng Dẫn & Mẫu Schema</div>
                        <p>Tham khảo tài liệu chính thức về Structured Outputs:</p>
                        <a href="https://ai.google.dev/gemini-api/docs/structured-output" target="_blank" class="ai-doc-link">📖 Gemini Structured Output (Defining JSON Schemas)</a>
                        <a href="https://github.com/googleapis/js-genai" target="_blank" class="ai-doc-link">💻 GitHub: Google Gen AI SDK for Node.js</a>
                        <a href="https://firebase.google.com/docs/firestore/manage-data/transactions" target="_blank" class="ai-doc-link">📖 Firestore Batch Writes & Transactions</a>
                    </div>
                </div>
            </div>
        </div>
"""
