# -*- coding: utf-8 -*-

TV1_HTML = """
        <!-- MEMBER 1 SECTION -->
        <div class="member-block" id="tv1">
            <div class="member-header">
                <div class="member-meta">
                    <div class="member-avatar">01</div>
                    <div class="member-info">
                        <h3>
                            <span>Thành viên 1 – Võ Minh Khoa</span>
                            <span class="badge badge-package">package: feature/academic</span>
                        </h3>
                        <p><strong>Phân hệ: Academic Planner & Smart Schedule</strong> – Chịu trách nhiệm toàn bộ hệ thống quản lý lịch học, thời khóa biểu, lịch thi, deadline cá nhân và hiển thị widget.</p>
                    </div>
                </div>
                <div>
                    <span class="badge badge-p0">Core Subsystem</span>
                </div>
            </div>

            <!-- Member Deadline Checkpoint -->
            <div class="deadline-banner">
                <div>
                    <div class="deadline-date">
                        <span class="deadline-badge">⏰ DEADLINE 28/11/2026</span>
                        <span>Báo Cáo Tiến Độ Phân Hệ Academic (Võ Minh Khoa)</span>
                    </div>
                    <div class="deadline-sub-text">
                        <strong>Nội dung bắt buộc:</strong> Trình bày & DEMO các màn hình đã làm (Dashboard, TKB thủ công/OCR, Calendar, Deadline Center) và nêu rõ kế hoạch hoàn thiện tiếp theo (Glance Widget, Smart Reminder).
                    </div>
                </div>
                <span class="badge badge-p0">Bắt buộc Demo</span>
            </div>

            <div class="screens-grid">
                <!-- Screen 1 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">2.1. Student Dashboard</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tổng quan lịch học hôm nay: Ca học tiếp theo, phòng học, thời gian bắt đầu và đếm ngược thời gian còn lại.</li>
                            <li>Tổng hợp deadline gần nhất và số lượng công việc học tập cần hoàn thành trong ngày.</li>
                            <li><strong>AI Daily Briefing:</strong> Tổng hợp nhanh các sự kiện và việc quan trọng trong ngày dạng bản tin ngắn gọn.</li>
                            <li><strong>Exam Countdown:</strong> Đếm ngược thời gian chính xác tới các kỳ thi quan trọng.</li>
                            <li>Quick Actions: Thêm nhanh lịch học, thêm deadline, mở thời khóa biểu.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý nghiệp vụ:</div>
                            Lấy dữ liệu từ Room/Firestore theo <code>ownerUid</code> ➔ Xác định ngày hiện tại theo timezone <code>Asia/Ho_Chi_Minh</code> ➔ Lọc sự kiện trong ngày ➔ Sắp xếp thời gian ➔ Hiển thị Dashboard trạng thái.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> users, courses, scheduleEvents, deadlines</span>
                        <span><strong>Tech:</strong> Compose, StateFlow, Room, Firestore</span>
                    </div>
                </div>

                <!-- Screen 2 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">2.2. Timetable Management & OCR Import</span>
                            <span class="badge badge-p1">P1 - AI / Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tạo, chỉnh sửa, xóa lịch học thủ công (Tên môn, thứ, tiết học, khung giờ, phòng học, cơ sở).</li>
                            <li>Chụp ảnh thời khóa biểu từ Portal sinh viên hoặc chọn ảnh có sẵn từ thư viện ảnh.</li>
                            <li><strong>OCR nhận diện văn bản:</strong> Sử dụng Google ML Kit Text Recognition chạy on-device.</li>
                            <li><strong>Parser & Gemini Fallback:</strong> Phân tích cấu trúc bảng (dòng, cột, thứ, tiết); dùng Gemini chuẩn hóa dữ liệu chưa rõ ràng.</li>
                            <li>Kiểm tra và cảnh báo lịch học bị trùng giờ; luôn cho người dùng xem trước và sửa trước khi lưu.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý OCR:</div>
                            CameraX / SAF chụp ảnh ➔ Tiền xử lý ảnh (xoay, tăng tương phản) ➔ ML Kit trích xuất text và bounding boxes ➔ Parser Kotlin gom nhóm theo cột/dòng ➔ Gọi Gemini JSON normalize nếu có trường lạ ➔ Preview Screen ➔ Người dùng xác nhận ➔ Lưu Room + Firestore.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> courses, scheduleEvents</span>
                        <span><strong>Tech:</strong> CameraX, ML Kit OCR, Gemini API, Room</span>
                    </div>
                </div>

                <!-- Screen 3 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">2.3. Academic Calendar</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Xem lịch học, lịch thi, deadline và sự kiện cá nhân theo 3 chế độ: Ngày, Tuần, Tháng.</li>
                            <li>Mã hóa màu sắc trực quan theo từng môn học được cấu hình trong <code>courses</code>.</li>
                            <li>Phát hiện và cảnh báo trực quan các khung giờ bị trùng lịch giữa các môn hoặc sự kiện.</li>
                            <li>Bộ lọc sự kiện: Lọc xem riêng Lịch học, Lịch thi, Deadline cá nhân hoặc Deadline đồ án.</li>
                            <li><strong>Calendar Export (Tính năng nâng cao):</strong> Cho phép xuất lịch học theo định dạng chuẩn <code>.ics</code> để đồng bộ với Google Calendar / Apple Calendar.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý nghiệp vụ:</div>
                            Truy vấn đồng thời <code>scheduleEvents</code> và <code>deadlines</code> trong khoảng thời gian đang xem ➔ Nhóm theo ngày ➔ Chạy thuật toán phát hiện trùng giờ <code>(startA &lt; endB &amp;&amp; endA &gt; startB)</code> ➔ Render calendar grid mượt mà.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> scheduleEvents, deadlines, courses</span>
                        <span><strong>Tech:</strong> Compose LazyVerticalGrid, Calendar math</span>
                    </div>
                </div>

                <!-- Screen 4 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">2.4. Deadline Center & AI Deadline Scanner</span>
                            <span class="badge badge-p1">P1 - AI / Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Quản lý danh sách deadline cá nhân theo trạng thái: Sắp đến hạn, Hôm nay, Quá hạn, Đã hoàn thành.</li>
                            <li>Tạo deadline thủ công: Tiêu đề, môn học, hạn nộp, mức độ ưu tiên, ghi chú.</li>
                            <li><strong>AI Deadline Scanner:</strong> Quét ảnh chụp thông báo môn học, slide bài tập, syllabus hoặc dán đoạn chat của giảng viên để tự động trích xuất deadline.</li>
                            <li>Trả về dữ liệu có cấu trúc JSON: Tên bài tập, ngày nộp, môn học, loại bài, độ tin cậy.</li>
                            <li>Đồng bộ tức thì vào Calendar và lên lịch thông báo nhắc hẹn trước 24 giờ và 1 giờ.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý AI Scanner:</div>
                            Người dùng dán text / chọn ảnh chụp ➔ Gửi prompt Structured Output đến Backend ➔ Gemini trích xuất JSON deadline ➔ Mở màn hình xác nhận ➔ Người dùng hiệu chỉnh ➔ Lưu vào Firestore <code>deadlines</code> ➔ Kích hoạt WorkManager nhắc nhở.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> deadlines, courses, notifications</span>
                        <span><strong>Tech:</strong> Gemini Structured Output, WorkManager</span>
                    </div>
                </div>

                <!-- Screen 5 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">2.5. Smart Schedule, Reminder & Widget</span>
                            <span class="badge badge-p1">P1 - Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li><strong>AI Smart Planner:</strong> Gợi ý phân bổ khung giờ học bài và làm bài tập dựa trên lịch rảnh giữa các ca học và mức độ gấp của deadline.</li>
                            <li><strong>Smart Reminder Engine:</strong> Thông báo cục bộ chính xác trước giờ học và giờ nộp bài bằng Android Notification Channel và WorkManager.</li>
                            <li><strong>Android Home Screen Widget (Jetpack Glance):</strong> Widget ngoài màn hình chính hiển thị ngay ca học kế tiếp, phòng học và deadline khẩn cấp nhất.</li>
                            <li><strong>Lock Screen Schedule Compatibility:</strong> Hỗ trợ hiển thị lịch học và deadline trên màn hình khóa (qua Ongoing Persistent Notification và chuẩn Lock Screen Widget của Android 16 QPR1+).</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Widget & Nhắc nhở:</div>
                            Dữ liệu Room thay đổi ➔ Phát broadcast <code>GlanceAppWidgetManager.update()</code> ➔ Cập nhật widget giao diện ➔ Đăng ký OneTimeWorkRequest với WorkManager để phát âm thanh thông báo đúng thời điểm.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> scheduleEvents, deadlines, userPreferences</span>
                        <span><strong>Tech:</strong> Jetpack Glance, WorkManager, NotificationManager</span>
                    </div>
                </div>
            </div>

            <!-- AI Feasibility & Tech Guide Box for TV1 -->
            <div class="ai-dedicated-box">
                <div class="ai-box-badge">🤖 Đánh Giá Khả Thi AI & Hướng Dẫn Triển Khai – Võ Minh Khoa (TV1)</div>
                <div class="ai-title">
                    <span>Phân Hệ AI: OCR Thời Khóa Biểu & AI Deadline Scanner</span>
                    <span class="badge badge-ai-high">Độ Khả Thi: Rất Cao (Scanner) / Khá (OCR)</span>
                </div>

                <div class="ai-grid">
                    <div class="ai-card">
                        <div class="ai-card-title">1. Phân Tích Kỹ Thuật & Khả Thi</div>
                        <p><strong>OCR Thời khóa biểu:</strong> Đọc chữ bằng ML Kit on-device đạt độ chính xác >95%, nhưng nhận diện cấu trúc ô gộp (merged cells) của bảng portal đại học là thách thức lớn nhất.</p>
                        <p style="margin-top: 6px;"><strong>AI Deadline Scanner:</strong> Rất khả thi và phù hợp hoàn hảo với LLM vì đầu vào là ngôn ngữ tự nhiên (text thông báo/ảnh) và đầu ra là JSON rõ ràng.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">2. Khuyến Nghị Triển Khai (Best Practices)</div>
                        <ul style="padding-left: 14px;">
                            <li><strong>Không gửi ảnh thô lên LLM đắt tiền:</strong> Sử dụng Google ML Kit Text Recognition trực tiếp trên thiết bị Android để nhận diện text và tọa độ khối chữ trước (chạy được cả offline, không tốn phí token).</li>
                            <li><strong>Bộ parser thông minh bằng Kotlin:</strong> Dùng thuật toán gom nhóm tọa độ dòng và cột để trích xuất Thứ, Tiết, Phòng học. Chỉ gọi Gemini hỗ trợ chuẩn hóa với các trường portal dị biệt.</li>
                            <li><strong>Luôn có bước Review:</strong> Bắt buộc đưa kết quả vào màn hình Preview để sinh viên kiểm tra trước khi ghi vào database.</li>
                        </ul>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">3. Rủi Ro & Giải Pháp Phòng Ngừa</div>
                        <p><strong>Rủi ro:</strong> Ảnh chụp màn hình máy tính bị sọc moiré, ảnh mờ, bảng bị chụp nghiêng góc.</p>
                        <p style="margin-top: 6px;"><strong>Giải pháp:</strong> Hướng dẫn người dùng crop ảnh đúng khung bảng trước khi OCR; hỗ trợ nhập fallback thủ công nhanh chóng chỉ với 1 click nếu OCR không khớp.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">4. Tài Liệu Hướng Dẫn & Mã Nguồn Chính Thức</div>
                        <p>Sử dụng các tài liệu chuẩn của Google để triển khai chính xác:</p>
                        <a href="https://developers.google.com/ml-kit/vision/text-recognition/v2/android" target="_blank" class="ai-doc-link">📖 Google ML Kit Text Recognition v2 Docs</a>
                        <a href="https://github.com/googlesamples/mlkit/tree/master/android/vision-quickstart" target="_blank" class="ai-doc-link">💻 GitHub: Google ML Kit Android Quickstart Samples</a>
                        <a href="https://ai.google.dev/gemini-api/docs/structured-output" target="_blank" class="ai-doc-link">📖 Gemini API: Structured Outputs (JSON Schema)</a>
                        <a href="https://developer.android.com/develop/ui/compose/glance" target="_blank" class="ai-doc-link">📖 Jetpack Glance: Building App Widgets with Compose</a>
                    </div>
                </div>
            </div>
        </div>
"""
