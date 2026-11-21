# -*- coding: utf-8 -*-

ROADMAP_HTML = """
        <!-- ROADMAP & MOBILE COURSE MAPPING SECTION -->
        <div class="section" id="milestones">
            <div class="section-header">
                <h3 class="section-title">
                    <span>📅 Lộ Trình Triển Khai (Milestones M0 - M6) & Checkpoint 28/11</span>
                </h3>
                <span class="section-tag">Kế hoạch phát triển nhóm</span>
            </div>

            <!-- Crucial Upcoming Checkpoint Card -->
            <div class="deadline-banner" style="margin-bottom: 24px;">
                <div>
                    <div class="deadline-date">
                        <span class="deadline-badge">🔴 CỘT MỐC QUAN TRỌNG NHẤT: 28/11/2026</span>
                        <span>BÁO CÁO TIẾN ĐỘ & DEMO GIỮA KỲ (5 THÀNH VIÊN)</span>
                    </div>
                    <div class="deadline-sub-text" style="font-size: 13px; margin-top: 4px;">
                        Mỗi thành viên (<strong>Võ Minh Khoa, Nguyễn Quốc Nam, Huỳnh Vĩnh An, Trương Lê Vũ Hoàng, Trần Tiến Đạt</strong>) có 5-10 phút để:
                        <ul style="margin-left: 18px; margin-top: 4px;">
                            <li>📱 <strong>Thực hiện DEMO trực tiếp</strong> trên máy ảo / máy thật những màn hình và tính năng đã code xong.</li>
                            <li>📋 <strong>Báo cáo tiến độ hoàn thành %</strong> so với định mức 5 màn hình của phân hệ mình.</li>
                            <li>🚀 <strong>Trình bày rõ ràng KẾ HOẠCH dự định làm tiếp theo</strong> để kịp tiến độ nghiệm thu cuối kỳ.</li>
                        </ul>
                    </div>
                </div>
                <div>
                    <span class="badge badge-p0" style="padding: 8px 14px; font-size: 12px;">Checkpoint Bắt Buộc</span>
                </div>
            </div>

            <!-- Milestones Grid -->
            <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 16px; margin-bottom: 28px;">
                <div class="screen-card" style="border-top: 4px solid #4f46e5;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 0: Requirement & Architecture</span>
                        <span class="badge badge-role">Tuần 1</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li>Chốt danh sách 25 màn hình chính + Phân hệ Hệ thống.</li>
                        <li>Thiết kế UI/UX trên Figma, vẽ Use Case Diagram và ERD Database.</li>
                        <li>Thống nhất cấu trúc Firestore Schema và REST API Contract với Backend.</li>
                        <li>Khởi tạo Git Repository, thiết lập các branch <code>main</code>, <code>develop</code>.</li>
                        <li>Phân chia Package và quyền Code Owner cho 5 thành viên (Khoa, Nam, An, Hoàng, Đạt).</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Sẵn sàng để cả 5 thành viên bắt đầu code song song.
                    </div>
                </div>

                <div class="screen-card" style="border-top: 4px solid #0284c7;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 1: Core Application & Auth</span>
                        <span class="badge badge-role">Tuần 2</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li>Hoàn thiện luồng Đăng nhập, Đăng ký, Google Sign-In với Firebase Auth.</li>
                        <li>Thiết lập Root Navigation và Compose Material 3 Theme chung của app.</li>
                        <li>Cấu hình Room Database cục bộ và kết nối Firestore Cloud.</li>
                        <li>Khởi tạo khung Notification skeleton và Backend Node.js cơ sở.</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Ứng dụng chạy được trên máy, các thành viên rẽ nhánh feature độc lập.
                    </div>
                </div>

                <div class="screen-card" style="border-top: 4px solid #0d9488;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 2: Personal Study & AI Learning</span>
                        <span class="badge badge-role">Tuần 3 - 4</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li><strong>Võ Minh Khoa (TV1):</strong> Lịch học, Quản lý TKB, OCR Import, Calendar, Deadline Center.</li>
                        <li><strong>Nguyễn Quốc Nam (TV2):</strong> Quản lý môn học (Courses), Liên kết Google Drive, AI Tutor RAG, Summary, Smart Quiz/Flashcards.</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Phân hệ học tập cá nhân và AI trên tài liệu hoạt động mượt mà.
                    </div>
                </div>

                <div class="screen-card" style="border-top: 4px solid #7c3aed;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 3: Team Project Management</span>
                        <span class="badge badge-role">Tuần 5 - 6</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li><strong>Huỳnh Vĩnh An (TV3):</strong> Tạo dự án, Mời thành viên qua mã/link, Bảng Kanban Task Board 5 cột, Chi tiết nhiệm vụ, Cột mốc Milestone.</li>
                        <li><strong>Trần Tiến Đạt (TV5):</strong> Bắt đầu đọc dữ liệu từ bảng Task của TV3 để dựng Dashboard tiến độ.</li>
                        <li><strong>Trương Lê Vũ Hoàng (TV4):</strong> Dựng khung giao diện Team Chat và Presence.</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Tạo được dự án nhóm, thêm bạn bè và phân chia quản lý task Kanban.
                    </div>
                </div>

                <div class="screen-card" style="border-top: 4px solid #10b981;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 4: Collaboration & Tracking</span>
                        <span class="badge badge-role">Tuần 7 - 8</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li><strong>Trương Lê Vũ Hoàng (TV4):</strong> Chat realtime, Hiện diện trực tuyến, Phòng Pomodoro Focus, Tín hiệu cứu trợ SOS, Activity Feed.</li>
                        <li><strong>Trần Tiến Đạt (TV5):</strong> Hoàn thiện Team Progress Dashboard, Member Task Overview, Deadline Tracking, Milestone Progress.</li>
                        <li>Tích hợp Firebase Cloud Messaging (FCM) thông báo tức thời.</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Nhóm sinh viên có thể làm việc, chat và theo dõi tiến độ đồ án trên cùng app.
                    </div>
                </div>

                <div class="screen-card" style="border-top: 4px solid #f59e0b;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 5: System Integration & Fintech</span>
                        <span class="badge badge-role">Tuần 9</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li>Tích hợp tính năng Buy Me a Coffee với SePay Webhook và VietQR động.</li>
                        <li>Hoàn thiện Android Home Screen Widget bằng Jetpack Glance và Lock Screen.</li>
                        <li>Kiểm tra toàn diện Firestore Security Rules và bảo mật Backend API Key.</li>
                        <li>TV5 hoàn thiện tính năng Xuất Báo Cáo đồ án định kỳ ra file PDF và CSV.</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Toàn bộ dịch vụ bên ngoài (Drive, SePay, Gemini, FCM, Widget) hoạt động trơn tru.
                    </div>
                </div>

                <div class="screen-card" style="border-top: 4px solid #ef4444; grid-column: 1 / -1;">
                    <div class="screen-top">
                        <span class="screen-title">Milestone 6: QA, Polish & Final Presentation</span>
                        <span class="badge badge-role">Tuần 10 (Nghiệm Thu)</span>
                    </div>
                    <ul class="screen-feature-list">
                        <li>Kiểm thử toàn diện 25 màn hình chính và các phân hệ hệ thống.</li>
                        <li>Test các luồng ngoại lệ: Mất mạng, ảnh OCR mờ, chuyển khoản sai số tiền, token hết hạn.</li>
                        <li>Tinh chỉnh giao diện mượt mà (UI/UX Polish), tối ưu hiệu năng và kích thước file APK.</li>
                        <li>Chuẩn bị bộ dữ liệu mẫu (Dummy Data) kịch bản demo thuyết trình trước Hội đồng Giảng viên.</li>
                    </ul>
                    <div style="background:#f1f5f9; padding: 6px 10px; border-radius: 4px; font-size: 11.5px; font-weight: 600; color: #334155;">
                        🎯 Đầu ra: Bản Build Release hoàn hảo, slide báo cáo và kịch bản demo sống động.
                    </div>
                </div>
            </div>

            <!-- Priority Matrix -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">📊 Ma Trận Ưu Tiên Triển Khai (Chống Quá Tải Nhóm)</h4>
                <div style="display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px;">
                    <div style="background: #fef2f2; border: 1px solid #fca5a5; border-radius: var(--radius-md); padding: 14px;">
                        <span class="badge badge-p0" style="margin-bottom: 8px;">P0 – Bắt buộc hoàn thành (MVP)</span>
                        <ul style="font-size: 12px; color: #7f1d1d; line-height: 1.5; padding-left: 14px;">
                            <li>Đăng nhập Firebase & Google Sign-In</li>
                            <li>Lịch học, TKB, Calendar, Deadline cá nhân (Khoa)</li>
                            <li>Quản lý môn học và Tài liệu Drive (Nam)</li>
                            <li>Tạo dự án nhóm, Mời thành viên (An)</li>
                            <li>Bảng Kanban Task Board 5 cột (An)</li>
                            <li>Cột mốc Milestone & Tiến độ % (An)</li>
                            <li>Cập nhật trạng thái và Deadline Tracking (Đạt)</li>
                            <li>Thông báo FCM và Nhắc nhở</li>
                        </ul>
                    </div>

                    <div style="background: #fffbeb; border: 1px solid #fde68a; border-radius: var(--radius-md); padding: 14px;">
                        <span class="badge badge-p1" style="margin-bottom: 8px;">P1 – Điểm nhấn tạo khác biệt</span>
                        <ul style="font-size: 12px; color: #78350f; line-height: 1.5; padding-left: 14px;">
                            <li>AI Deadline Scanner từ ảnh thông báo (Khoa)</li>
                            <li>AI Course Tutor (RAG trên bài giảng) (Nam)</li>
                            <li>AI Project Planner (WBS Generator) (An)</li>
                            <li>AI Project Risk Radar (Đạt)</li>
                            <li>Buy Me a Coffee với SePay + VietQR</li>
                            <li>Android Home Screen Widget (Glance)</li>
                            <li>Phiên làm việc tập trung Pomodoro nhóm (Hoàng)</li>
                            <li>Xuất báo cáo đồ án ra file PDF/CSV (Đạt)</li>
                        </ul>
                    </div>

                    <div style="background: #eef2ff; border: 1px solid #c7d2fe; border-radius: var(--radius-md); padding: 14px;">
                        <span class="badge badge-p2" style="margin-bottom: 8px;">P2 – Tính năng mở rộng (Nice-to-have)</span>
                        <ul style="font-size: 12px; color: #312e81; line-height: 1.5; padding-left: 14px;">
                            <li>OCR TKB bảng portal phức tạp cao</li>
                            <li>Lock Screen Widget (Android 16 QPR1+)</li>
                            <li>AI Quiz & Flashcards nâng cao</li>
                            <li>Liên kết GitHub Repository API</li>
                            <li>Quick Poll bình chọn giờ họp nhóm</li>
                            <li>Phòng học tập trung Group Study Room</li>
                        </ul>
                    </div>
                </div>
            </div>

            <!-- Mobile Course Knowledge Mapping -->
            <div class="member-block" style="margin-top: 24px;">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">🎓 Ánh Xạ Kiến Thức Môn Học Lập Trình Di Động Vào UniFlow</h4>
                <p style="font-size: 13px; color: var(--text-muted); margin-bottom: 12px;">
                    Đồ án UniFlow được thiết kế bám sát 100% nội dung chương trình học môn Lập trình Thiết bị Di động (Mobile Software Development), biến toàn bộ bài tập hàng tuần thành tính năng thực tế của sản phẩm:
                </p>
                <div class="table-responsive">
                    <table>
                        <thead>
                            <tr>
                                <th style="width: 80px;">Tuần học</th>
                                <th style="width: 200px;">Nội dung lý thuyết & thực hành</th>
                                <th>Ứng dụng trực tiếp vào UniFlow</th>
                                <th style="width: 160px;">Thành viên áp dụng</th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr>
                                <td><strong>Tuần 01</strong></td>
                                <td>Kotlin Syntax, OOP, Lambda, Android Component Introduction</td>
                                <td>Toàn bộ mã nguồn viết bằng 100% ngôn ngữ Kotlin, coroutines và functional programming.</td>
                                <td><span class="badge badge-package">Khoa, Nam, An, Hoàng, Đạt</span></td>
                            </tr>
                            <tr>
                                <td><strong>Tuần 02</strong></td>
                                <td>Activity Lifecycle, MVC / MVVM Pattern, ViewModel & UI State</td>
                                <td>Kiến trúc MVVM chuẩn hóa trên toàn app, quản lý vòng đời camera, countdown timer và lifecycle observer.</td>
                                <td><span class="badge badge-package">Khoa, Nam, An, Hoàng, Đạt</span></td>
                            </tr>
                            <tr>
                                <td><strong>Tuần 03</strong></td>
                                <td>ConstraintLayout, Basic Controls, Resources, Files & SharedPreferences</td>
                                <td>Giao diện màn hình đăng nhập, cài đặt theme, lưu cache tùy chọn người dùng qua Preferences DataStore.</td>
                                <td><span class="badge badge-package">Khoa, System</span></td>
                            </tr>
                            <tr>
                                <td><strong>Tuần 04</strong></td>
                                <td>List-based Widgets (RecyclerView), Xử lý XML & JSON data</td>
                                <td>Bảng Kanban task, danh sách môn học, chat message; xử lý parser dữ liệu JSON từ Gemini API và SePay.</td>
                                <td><span class="badge badge-package">Nam, An, Hoàng</span></td>
                            </tr>
                            <tr>
                                <td><strong>Tuần 05</strong></td>
                                <td>Jetpack Compose: Composable, Recomposition, Scaffold, LazyColumn, Navigation</td>
                                <td>Toàn bộ 100% giao diện 25 màn hình và hệ thống đều xây dựng bằng Declarative UI Jetpack Compose hiện đại.</td>
                                <td><span class="badge badge-package">Khoa, Nam, An, Hoàng, Đạt</span></td>
                            </tr>
                            <tr>
                                <td><strong>Tuần 06</strong></td>
                                <td>Local Database: Realm & SQLite / Room Persistence Library</td>
                                <td>Lưu trữ dữ liệu thời khóa biểu, môn học và task ngoại tuyến; cache dữ liệu để app chạy mượt khi offline.</td>
                                <td><span class="badge badge-package">Khoa, Nam, An</span></td>
                            </tr>
                            <tr>
                                <td><strong>Tuần 07</strong></td>
                                <td>Webservices, Retrofit, Firebase Auth, Firestore Realtime & Cloud Messaging</td>
                                <td>Đăng nhập Google Sign-In, đồng bộ realtime trạng thái task Kanban, chat nhóm và push notification FCM.</td>
                                <td><span class="badge badge-package">Khoa, Nam, An, Hoàng, Đạt</span></td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
"""
