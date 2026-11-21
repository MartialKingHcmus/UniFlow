# -*- coding: utf-8 -*-

TV5_HTML = """
        <!-- MEMBER 5 SECTION -->
        <div class="member-block" id="tv5">
            <div class="member-header">
                <div class="member-meta">
                    <div class="member-avatar" style="background: linear-gradient(135deg, #f59e0b, #ea580c);">05</div>
                    <div class="member-info">
                        <h3>
                            <span>Thành viên 5 – Trần Tiến Đạt</span>
                            <span class="badge badge-package">package: feature/progress</span>
                        </h3>
                        <p><strong>Phân hệ: Team Progress & Tracking</strong> – Chịu trách nhiệm trực quan hóa tiến độ dự án, theo dõi deadline minh bạch, biểu đồ thống kê và xuất báo cáo PDF/CSV.</p>
                    </div>
                </div>
                <div>
                    <span class="badge badge-p0">Analytics & Reporting</span>
                </div>
            </div>

            <!-- Member Deadline Checkpoint -->
            <div class="deadline-banner">
                <div>
                    <div class="deadline-date">
                        <span class="deadline-badge">⏰ DEADLINE 28/11/2026</span>
                        <span>Báo Cáo Tiến Độ Phân Hệ Progress & Tracking (Trần Tiến Đạt)</span>
                    </div>
                    <div class="deadline-sub-text">
                        <strong>Nội dung bắt buộc:</strong> Trình bày & DEMO các màn hình đã làm (Progress Dashboard tổng quan, Member Task Overview, Bảng Deadline Tracking, Milestone Progress, Bộ khung xuất Báo cáo PDF) và nêu rõ kế hoạch hoàn thiện tiếp theo.
                    </div>
                </div>
                <span class="badge badge-p0">Bắt buộc Demo</span>
            </div>

            <!-- Crucial Principle Callout -->
            <div class="callout callout-warning">
                <div class="callout-icon">⚖️</div>
                <div class="callout-body">
                    <h4>Nguyên Tắc Cốt Lõi: Đánh Giá Minh Bạch Khách Quan – Không Xếp Hạng</h4>
                    <p>Hệ thống của TV5 tuyệt đối <strong>không tính điểm năng lực (scoring), không xếp hạng thành viên (ranking) và không đánh giá chất lượng đóng góp chủ quan</strong>. Hệ thống chỉ ghi nhận dữ liệu thực tế: Trạng thái nhiệm vụ (To Do / In Progress / Done / Blocked) và thời điểm hoàn thành để phục vụ điều phối công việc hiệu quả và hỗ trợ lẫn nhau kịp thời.</p>
                </div>
            </div>

            <div class="screens-grid">
                <!-- Screen 1 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">6.1. Team Progress Dashboard</span>
                            <span class="badge badge-p0">P0 - Cốt lõi</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Bảng điều khiển trực quan tổng hợp toàn bộ tình trạng công việc của dự án: Tổng số task, số task theo từng trạng thái (To Do, In Progress, Review, Done, Blocked, Overdue).</li>
                            <li>Tỷ lệ hoàn thành tổng thể của dự án (<code>Progress % = Done / Total × 100%</code>).</li>
                            <li><strong>Biểu đồ hoàn thành công việc theo tuần (Weekly Velocity / Burndown Chart):</strong> Đo lường tốc độ hoàn thành task thực tế của cả nhóm qua từng tuần.</li>
                            <li>Bộ lọc đa chiều: Lọc xem thống kê theo từng thành viên hoặc theo từng cột mốc Milestone.</li>
                            <li><strong>AI Project Risk Radar (Tính năng cao cấp):</strong> Radar cảnh báo sớm các nguy cơ trễ hạn đồ án.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Dashboard:</div>
                            Đọc dữ liệu từ <code>tasks</code> và <code>milestones</code> (do TV3 quản lý) ➔ Thực hiện tính toán chỉ số bằng Kotlin Repository ➔ Render biểu đồ trên Compose Canvas ➔ Tự động cập nhật khi có task mới đổi trạng thái.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> tasks, milestones, taskStatusLogs</span>
                        <span><strong>Tech:</strong> Compose Canvas / MPAndroidChart, StateFlow</span>
                    </div>
                </div>

                <!-- Screen 2 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">6.2. Member Task Overview</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Bảng phân bổ công việc theo từng thành viên: Hiển thị số task được giao, số task đang làm, đã hoàn thành, quá hạn và số task đang bị Blocked.</li>
                            <li>Chạm vào từng thành viên để xem danh sách chi tiết các nhiệm vụ của người đó và tình trạng hiện tại.</li>
                            <li>Bộ lọc theo cột mốc Milestone và theo khoảng thời gian thực hiện.</li>
                            <li>Giúp trưởng nhóm và các thành viên dễ dàng phát hiện thành viên nào đang bị quá tải việc hoặc đang gặp khó khăn (Blocked) để kịp thời hỗ trợ chéo.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý nghiệp vụ:</div>
                            Lấy danh sách <code>projectMembers</code> ➔ Gom nhóm (Group by) <code>tasks</code> theo <code>assigneeUid</code> ➔ Đếm số lượng task theo từng <code>status</code> ➔ Kiểm tra deadline quá hạn ➔ Hiển thị danh thiếp công việc của từng thành viên.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> projectMembers, tasks, taskStatusLogs</span>
                        <span><strong>Tech:</strong> Compose LazyColumn, Flow Transformations</span>
                    </div>
                </div>

                <!-- Screen 3 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">6.3. Deadline Tracking</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Danh sách quản lý toàn bộ hạn nộp của dự án theo các mốc thời gian: Deadline hôm nay, Trong 7 ngày tới, Deadline đã quá hạn, Deadline đã hoàn thành.</li>
                            <li><strong>Quy tắc tính toán đúng hạn / trễ hạn minh bạch:</strong>
                                <ul style="margin-left: 14px; margin-top: 4px;">
                                    <li>Đúng hạn: <code>completedAt &lt;= dueAt</code></li>
                                    <li>Hoàn thành trễ: <code>completedAt &gt; dueAt</code></li>
                                    <li>Quá hạn: <code>dueAt &lt; now &amp;&amp; status != DONE</code></li>
                                </ul>
                            </li>
                            <li>Ghi nhận lịch sử nếu deadline bị gia hạn hoặc thay đổi trong <code>taskStatusLogs</code>.</li>
                            <li>Chạm vào để mở trực tiếp Task Detail (chuyển hướng sang màn hình của TV3).</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Deadline:</div>
                            Truy vấn <code>tasks</code> có <code>dueAt != null</code> ➔ So sánh với thời gian thực của hệ thống ➔ Phân loại vào 4 danh mục hạn nộp ➔ Hiển thị huy hiệu trạng thái màu sắc trực quan (Xanh lá, Vàng, Đỏ).
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> tasks, taskStatusLogs</span>
                        <span><strong>Tech:</strong> Date-time calculation, Compose AnimatedVisibility</span>
                    </div>
                </div>

                <!-- Screen 4 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">6.4. Milestone Progress Tracker</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Theo dõi tiến độ chi tiết của từng cột mốc lớn trong dự án.</li>
                            <li>Thống kê: Tổng số task thuộc milestone, số task Done, số task chưa hoàn thành và số task bị trễ hạn.</li>
                            <li>Tính toán tỷ lệ % hoàn thành tự động: <code>Progress = Done Tasks / Total Tasks × 100%</code>.</li>
                            <li>Cảnh báo thông minh: Cảnh báo nếu milestone sắp đến hạn (trong vòng 48 giờ) nhưng tỷ lệ hoàn thành còn thấp.</li>
                            <li>Hiển thị trực quan danh sách các task phụ thuộc (Dependency blockers) đang cản trở tiến độ của milestone.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Milestone:</div>
                            Truy vấn <code>milestones</code> ➔ Kết nối <code>tasks</code> theo <code>milestoneId</code> ➔ Tính toán tiến độ % ➔ Đánh giá mức độ khẩn cấp theo hạn nộp ➔ Hiển thị thanh tiến độ LinearProgressIndicator.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> milestones, tasks</span>
                        <span><strong>Tech:</strong> Compose Progress Indicators, StateFlow</span>
                    </div>
                </div>

                <!-- Screen 5 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">6.5. Project Progress Report & Export</span>
                            <span class="badge badge-p1">P1 - Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tự động tổng hợp báo cáo tiến độ đồ án hoàn chỉnh theo chu kỳ: Tuần, Tháng hoặc Toàn bộ dự án.</li>
                            <li>Nội dung báo cáo: Tổng quan dự án, tiến độ hoàn thành, thống kê task đúng hạn/trễ hạn, danh sách việc tồn đọng cần giải quyết gấp, phân bổ công việc theo thành viên.</li>
                            <li><strong>AI Report Interpreter:</strong> Sử dụng Gemini phân tích các số liệu thực tế đã tính toán để tự động viết phần nhận xét tiến độ, tóm lược điểm nghẽn và đề xuất kế hoạch tuần tới một cách khách quan.</li>
                            <li><strong>Xuất file PDF & CSV:</strong> Cho phép xuất tài liệu PDF đẹp mắt có biểu đồ hoặc file CSV số liệu để nộp báo cáo tiến độ định kỳ cho Giảng viên hướng dẫn.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Xuất Báo Cáo:</div>
                            Chọn khoảng thời gian ➔ Thu thập dữ liệu task & log ➔ Code tính toán toàn bộ số liệu chính xác ➔ Gửi số liệu cho Gemini viết lời nhận xét diễn giải ➔ Hiển thị màn hình xem trước (Preview) ➔ Người dùng duyệt ➔ Tạo file PDF/CSV bằng Android PdfDocument ➔ Mở hộp thoại Share/Lưu file.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> projectReports, tasks, milestones, taskStatusLogs</span>
                        <span><strong>Tech:</strong> Android PdfDocument, CSV Writer, Gemini API</span>
                    </div>
                </div>
            </div>

            <!-- AI Feasibility & Tech Guide Box for TV5 -->
            <div class="ai-dedicated-box">
                <div class="ai-box-badge">🤖 Đánh Giá Khả Thi AI & Hướng Dẫn Triển Khai – Trần Tiến Đạt (TV5)</div>
                <div class="ai-title">
                    <span>Phân Hệ AI: AI Project Risk Radar & AI Report Interpreter</span>
                    <span class="badge badge-ai-high">Độ Khả Thi: Rất Cao (Interpreter) / Khá - Cao (Risk Radar)</span>
                </div>

                <div class="ai-grid">
                    <div class="ai-card">
                        <div class="ai-card-title">1. Phân Tích Khả Thi Kỹ Thuật</div>
                        <p><strong>AI Project Risk Radar:</strong> Khả thi cao khi kết hợp giữa <em>Rule-based Engine</em> và <em>LLM Reasoning</em>. Tuyệt đối không để LLM tự đoán vu vơ. Thuật toán của ứng dụng sẽ tính toán các tín hiệu rủi ro khách quan (Task quá hạn, task bị Blocked > 3 ngày, milestone còn 2 ngày mà Done &lt; 50%). Sau đó gửi dữ liệu này cho Gemini để diễn giải nguyên nhân và gợi ý giải pháp điều chỉnh.</p>
                        <p style="margin-top: 6px;"><strong>AI Report Interpreter:</strong> Rất dễ triển khai vì toàn bộ số liệu thống kê đã được code tính toán chuẩn xác, LLM chỉ đóng vai trò trợ lý hành văn viết đoạn tổng kết chuyên nghiệp.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">2. Luồng Dữ Liệu Chi Tiết (Pipeline)</div>
                        <ol style="padding-left: 14px;">
                            <li>Android App / Backend tổng hợp dữ liệu Task và Milestone thành JSON rút gọn.</li>
                            <li>Tính toán chỉ số rủi ro: Điểm rủi ro = <code>f(overdueCount, blockedCount, milestoneRisk)</code>.</li>
                            <li>Gửi payload dữ liệu cho Gemini qua Backend API kèm system prompt định hướng.</li>
                            <li>Gemini trả về phân tích rủi ro có cấu trúc: <code>{ riskLevel: "HIGH", bottlenecks: [...], recommendations: [...] }</code>.</li>
                            <li>Hiển thị cảnh báo trực quan; <strong>người dùng tự quyết định hành động</strong>, AI không tự can thiệp thay đổi task hay hạn nộp.</li>
                        </ol>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">3. Khuyến Nghị Kỹ Thuật</div>
                        <ul style="padding-left: 14px;">
                            <li><strong>Không dùng AI để xếp hạng người:</strong> Nhắc lại trong prompt hệ thống không đưa ra nhận xét chê bai hoặc đánh giá cá nhân tiêu cực về năng lực thành viên.</li>
                            <li><strong>Tối ưu thư viện PDF:</strong> Sử dụng trực tiếp <code>android.graphics.pdf.PdfDocument</code> có sẵn trong Android SDK để vẽ trang báo cáo từ View/Canvas, không cần phụ thuộc vào thư viện bên ngoài nặng nề như iText.</li>
                        </ul>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">4. Tài Liệu Hướng Dẫn & Tham Khảo</div>
                        <p>Các tài liệu cần thiết để lập trình phân hệ này:</p>
                        <a href="https://ai.google.dev/gemini-api/docs/structured-output" target="_blank" class="ai-doc-link">📖 Gemini API: Structured Outputs with Pydantic / JSON Schema</a>
                        <a href="https://developer.android.com/reference/android/graphics/pdf/PdfDocument" target="_blank" class="ai-doc-link">📖 Android Developers: PdfDocument API Reference</a>
                        <a href="https://github.com/PhilJay/MPAndroidChart" target="_blank" class="ai-doc-link">💻 GitHub: MPAndroidChart – Android Charting Library</a>
                    </div>
                </div>
            </div>
        </div>
"""
