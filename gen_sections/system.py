# -*- coding: utf-8 -*-

SYSTEM_HTML = """
        <!-- SYSTEM FEATURES SECTION (SEPARATE) -->
        <div class="section" id="he-thong">
            <div class="section-header">
                <h3 class="section-title">
                    <span>⚙️ Phân Hệ Tính Năng Hệ Thống Dùng Chung (Mục Riêng Biệt)</span>
                </h3>
                <span class="section-tag" style="background:#f3e8ff; color:#7e22ce;">Không tính vào 25 màn hình chính</span>
            </div>

            <!-- Intro Callout -->
            <div class="callout callout-info">
                <div class="callout-icon">🏛️</div>
                <div class="callout-body">
                    <h4>Kiến Trúc Phân Hệ Dùng Chung</h4>
                    <p>Các tính năng dưới đây là nền tảng cốt lõi của toàn bộ ứng dụng UniFlow, phục vụ xuyên suốt cả 5 phân hệ của các thành viên. Các màn hình này không trừ vào định mức 5 màn hình chuyên biệt của mỗi người. Nhóm chỉ định <strong>Tech Lead / TV1 điều phối chính phần Auth</strong> và <strong>một thành viên phụ trách Backend Node.js cho Webhook SePay</strong> để đảm bảo phân quyền và bảo mật tuyệt đối.</p>
                </div>
            </div>

            <!-- SUBSECTION 1: BUY ME A COFFEE (IN-DEPTH) -->
            <div class="member-block" style="border: 2px solid #fde68a; background: linear-gradient(135deg, #fffdfa 0%, #fffbeb 100%);">
                <div class="member-header">
                    <div class="member-meta">
                        <div class="member-avatar" style="background: linear-gradient(135deg, #f59e0b, #d97706); font-size: 20px;">☕</div>
                        <div class="member-info">
                            <h3>
                                <span>Buy Me a Coffee – Tính Năng Ủng Hộ Nhà Phát Triển (SePay + VietQR)</span>
                                <span class="badge badge-p1">Tính năng sản phẩm độc lập</span>
                            </h3>
                            <p>Tạo nguồn động lực duy trì ứng dụng miễn phí, tích hợp cổng thanh toán VietQR động và xác nhận giao dịch tự động qua Webhook SePay.</p>
                        </div>
                    </div>
                    <div>
                        <span class="badge" style="background:#fef3c7; color:#b45309; border:1px solid #fde68a;">Fintech Integration</span>
                    </div>
                </div>

                <h4 style="font-size: 15px; font-weight: 700; color: #78350f; margin-bottom: 12px;">1. Bộ 5 Màn Hình Nghiệp Vụ Của Buy Me a Coffee:</h4>
                <div class="screens-grid">
                    <div class="screen-card">
                        <div class="screen-top">
                            <span class="screen-title">1. Support UniFlow</span>
                            <span class="badge badge-role">Màn hình khởi tạo</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Giới thiệu mục đích ứng dụng học tập miễn phí, phi lợi nhuận cho sinh viên.</li>
                            <li>Lựa chọn các mức ủng hộ định sẵn: <strong>20.000đ (1 ly đen đá)</strong>, <strong>50.000đ (1 ly bạc xỉu + bánh mì)</strong>, <strong>100.000đ (Duy trì server 1 tháng)</strong> hoặc nhập số tiền tùy tâm.</li>
                            <li>Nhập Tên hiển thị (Tự nguyện, mặc định là tên tài khoản hoặc chọn Ẩn danh).</li>
                            <li>Nhập Lời nhắn động viên gửi tới nhóm phát triển.</li>
                            <li>Tùy chọn: "Công khai trên Bức Tường Tri Ân" hoặc "Ủng hộ ẩn danh".</li>
                        </ul>
                    </div>

                    <div class="screen-card">
                        <div class="screen-top">
                            <span class="screen-title">2. Coffee Payment QR</span>
                            <span class="badge badge-role">Màn hình thanh toán</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tạo yêu cầu thanh toán (Support Intent) và hiển thị <strong>Mã VietQR động</strong> chuẩn Napas247.</li>
                            <li>Mã QR đã nhúng sẵn: Số tài khoản ngân hàng nhận, Số tiền chính xác và <strong>Mã chuyển khoản độc nhất</strong>.</li>
                            <li>Nút bấm tiện ích: "Sao chép Số tài khoản", "Sao chép Nội dung chuyển khoản", "Lưu ảnh QR vào máy".</li>
                            <li>Đồng hồ đếm ngược thời gian hiệu lực của mã QR (Mặc định 15 phút).</li>
                        </ul>
                    </div>

                    <div class="screen-card">
                        <div class="screen-top">
                            <span class="screen-title">3. Payment Status</span>
                            <span class="badge badge-role">Trạng thái thời gian thực</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Hiển thị 4 trạng thái giao dịch cập nhật tự động qua Firestore Snapshot listener:
                                <ul style="margin-left: 14px; margin-top: 4px;">
                                    <li>⏳ <strong>Đang chờ chuyển khoản (PENDING):</strong> Hiệu ứng radar chờ tiền vào.</li>
                                    <li>🎉 <strong>Thành công (PAID):</strong> Hiệu ứng pháo hoa chúc mừng, xác nhận đã nhận được cà phê.</li>
                                    <li>⌛ <strong>Hết hạn (EXPIRED):</strong> Mã thanh toán đã quá 15 phút chưa nhận được tiền.</li>
                                    <li>⚠️ <strong>Cần kiểm tra (CHECKING):</strong> Có giao dịch chuyển tiền nhưng sai số tiền.</li>
                                </ul>
                            </li>
                        </ul>
                    </div>

                    <div class="screen-card">
                        <div class="screen-top">
                            <span class="screen-title">4. Supporter Wall (Bức Tường Tri Ân)</span>
                            <span class="badge badge-role">Tri ân cộng đồng</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Danh sách vinh danh những người dùng đã ủng hộ cà phê cho UniFlow (chỉ hiện những bạn đồng ý công khai).</li>
                            <li>Hiển thị: Tên hiển thị, Lời nhắn gửi gắm, Thời gian ủng hộ và Huy hiệu người ủng hộ đặc biệt.</li>
                            <li><strong>Nguyên tắc bảo mật thông tin:</strong> Tuyệt đối không công khai số tài khoản, số dư hay bất kỳ dữ liệu ngân hàng cá nhân nào của người ủng hộ.</li>
                        </ul>
                    </div>

                    <div class="screen-card">
                        <div class="screen-top">
                            <span class="screen-title">5. Support Management (Quản Trị Nội Bộ)</span>
                            <span class="badge badge-role">Dành cho Admin/Dev</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Trang quản trị nội bộ dành riêng cho nhóm sinh viên phát triển: Xem tổng số tiền ủng hộ tích lũy.</li>
                            <li>Danh sách các giao dịch: Intent đang chờ, Giao dịch thành công, Giao dịch không khớp mã để đối soát.</li>
                            <li>Công cụ đối soát thủ công nếu có trường hợp sinh viên quên ghi mã chuyển khoản.</li>
                        </ul>
                    </div>
                </div>

                <!-- CRITICAL BUSINESS LOGIC: DISCRIMINATION OF COFFEE MONEY -->
                <div class="callout callout-danger" style="margin-top: 20px;">
                    <div class="callout-icon">🛡️</div>
                    <div class="callout-body">
                        <h4 style="color: #991b1b;">Nghiệp Vụ Quan Trọng Nhất: Phân Biệt Tiền Mời Cà Phê Với Các Khoản Chuyển Khoản Khác</h4>
                        <p>Tài khoản ngân hàng của lập trình viên có thể nhận nhiều khoản tiền khác nhau (bạn bè trả tiền cơm, gia đình chuyển tiền, thanh toán cá nhân...). <strong>Tuyệt đối KHÔNG BAO GIỜ dựa vào số tiền để xác định một giao dịch là mời cà phê!</strong></p>
                        <ul style="margin-left: 18px; margin-top: 6px;">
                            <li><strong>Quy ước Mã Thanh Toán Độc Nhất (Payment Code):</strong> Mỗi lần người dùng bấm ủng hộ, hệ thống sinh một mã giao dịch riêng biệt duy nhất:
                                <div style="margin: 6px 0;"><code>Tiền tố: UFCF</code> + <code>Hậu tố ngẫu nhiên: 8 ký tự chữ số</code> (Ví dụ: <strong>UFCF-A82X9K</strong> hoặc <strong>UFCF87654321</strong>).</div>
                            </li>
                            <li><strong>Cấu hình bộ lọc SePay Webhook:</strong> Cấu hình SePay chỉ bắt các giao dịch có chứa tiền tố <code>UFCF</code> và <code>transferType = "in"</code>. Mọi giao dịch chuyển khoản cá nhân không chứa mã <code>UFCF</code> sẽ được bỏ qua hoàn toàn, không kích hoạt webhook.</li>
                            <li><strong>Quy trình đối soát tự động tại Backend:</strong>
                                <ul style="margin-left: 16px; margin-top: 4px;">
                                    <li>✅ <strong>Giao dịch hợp lệ:</strong> Webhook gửi về ➔ Kiểm tra chữ ký HMAC-SHA256 ➔ Tìm thấy <code>supportIntent</code> khớp đúng <code>paymentCode</code>, đúng số tiền, trạng thái đang <code>PENDING</code> và chưa hết hạn ➔ Cập nhật trạng thái thành <code>PAID</code> ➔ Bắn thông báo về App.</li>
                                    <li>❌ <strong>Chuyển khoản cá nhân bên ngoài:</strong> Nội dung không có chữ <code>UFCF</code> ➔ Hệ thống bỏ qua, không ghi nhận mời cà phê.</li>
                                    <li>⚠️ <strong>Đúng mã nhưng sai số tiền:</strong> Chuyển trạng thái Intent sang <code>CHECKING</code> và lưu vào danh sách chờ kiểm tra thủ công.</li>
                                    <li>🔒 <strong>Chống xử lý trùng lặp (Idempotency):</strong> Dùng trường <code>sepayId</code> làm unique constraint trong database; nếu SePay gửi lại webhook lặp thì hệ thống không ghi nhận hai lần.</li>
                                </ul>
                            </li>
                        </ul>
                    </div>
                </div>

                <!-- Visual Steps -->
                <div style="margin: 16px 0;">
                    <div style="font-weight: 700; font-size: 13px; color: var(--dark); margin-bottom: 8px;">🔄 Sơ Đồ Luồng Xử Lý Thanh Toán SePay + VietQR:</div>
                    <div class="flow-steps">
                        <div class="flow-step"><span class="flow-step-num">1</span> User bấm ủng hộ</div>
                        <span class="flow-arrow">➔</span>
                        <div class="flow-step"><span class="flow-step-num">2</span> Backend tạo Intent & Sinh mã UFCF-xxxxx</div>
                        <span class="flow-arrow">➔</span>
                        <div class="flow-step"><span class="flow-step-num">3</span> App hiển thị VietQR động</div>
                        <span class="flow-arrow">➔</span>
                        <div class="flow-step"><span class="flow-step-num">4</span> User quét QR & Chuyển khoản</div>
                        <span class="flow-arrow">➔</span>
                        <div class="flow-step"><span class="flow-step-num">5</span> SePay bắn Webhook tới Backend</div>
                        <span class="flow-arrow">➔</span>
                        <div class="flow-step"><span class="flow-step-num">6</span> Backend xác thực HMAC & Khớp mã UFCF</div>
                        <span class="flow-arrow">➔</span>
                        <div class="flow-step"><span class="flow-step-num">7</span> Cập nhật PAID & Bắn FCM App</div>
                    </div>
                </div>

                <!-- Database Schema for Coffee -->
                <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px; margin-top: 14px;">
                    <div style="font-weight: 700; font-size: 12.5px; color: var(--dark); margin-bottom: 8px;">🗄️ Cấu Trúc Bảng Dữ Liệu Tính Năng Ủng Hộ (Firestore / MongoDB):</div>
                    <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 10px;">
                        <div style="background: #f8fafc; padding: 10px; border-radius: 6px; font-size: 11.5px;">
                            <strong>Collection: supportIntents</strong><br>
                            <code>id (PK)</code>, <code>paymentCode (UFCF-xxxx)</code>, <code>amount (20000)</code>, <code>status (PENDING/PAID/EXPIRED/CHECKING)</code>, <code>displayName</code>, <code>message</code>, <code>showPublicly (bool)</code>, <code>createdAt</code>, <code>expiresAt</code>, <code>paidAt</code>
                        </div>
                        <div style="background: #f8fafc; padding: 10px; border-radius: 6px; font-size: 11.5px;">
                            <strong>Collection: bankTransactions</strong><br>
                            <code>sepayId (Unique)</code>, <code>transferType (in)</code>, <code>accountNumber</code>, <code>transferAmount</code>, <code>content</code>, <code>referenceCode</code>, <code>receivedAt</code>, <code>matchedIntentId</code>
                        </div>
                    </div>
                </div>

                <!-- Docs Links -->
                <div style="margin-top: 14px;">
                    <span style="font-size: 12px; font-weight: 600; color: var(--dark);">📚 Tài liệu hướng dẫn tích hợp chính thức SePay:</span>
                    <div style="display: flex; flex-wrap: wrap; gap: 8px; margin-top: 6px;">
                        <a href="https://developer.sepay.vn/vi/sepay-webhooks" target="_blank" class="ai-doc-link">📖 SePay: Hướng dẫn tích hợp Webhook</a>
                        <a href="https://developer.sepay.vn/vi/sepay-webhooks/bao-mat" target="_blank" class="ai-doc-link">🔒 SePay: Xác thực bảo mật HMAC-SHA256 Webhook</a>
                        <a href="https://developer.sepay.vn/vi/tien-ich-khac/tao-qr-code" target="_blank" class="ai-doc-link">📖 SePay: Hướng dẫn tạo mã VietQR động</a>
                        <a href="https://developer.sepay.vn/vi/tien-ich-khac/test-mode/mo-phong-tao-ma-vietqr" target="_blank" class="ai-doc-link">🧪 SePay: Test Mode mô phỏng thanh toán VietQR</a>
                    </div>
                </div>
            </div>

            <!-- SUBSECTION 2: AUTHENTICATION & ACCOUNT -->
            <div class="member-block" style="margin-top: 24px;">
                <div class="member-header">
                    <div class="member-meta">
                        <div class="member-avatar" style="background: linear-gradient(135deg, #0284c7, #0369a1); font-size: 20px;">🔐</div>
                        <div class="member-info">
                            <h3>
                                <span>2. Authentication & Account Management</span>
                                <span class="badge badge-package">package: core/auth</span>
                            </h3>
                            <p>Hệ thống định danh người dùng sinh viên an toàn, hỗ trợ Google Sign-In và bảo mật thông tin cá nhân.</p>
                        </div>
                    </div>
                    <div>
                        <span class="badge badge-p0">P0 - Bắt Buộc</span>
                    </div>
                </div>

                <div class="screens-grid">
                    <div class="screen-card">
                        <div class="screen-top"><span class="screen-title">Welcome & Onboarding</span></div>
                        <p style="font-size: 12.5px; color: #475569;">Giới thiệu 3 giá trị cốt lõi của UniFlow với hiệu ứng lướt trang mượt mà trước khi vào màn hình đăng nhập.</p>
                    </div>
                    <div class="screen-card">
                        <div class="screen-top"><span class="screen-title">Sign In & Sign Up</span></div>
                        <p style="font-size: 12.5px; color: #475569;">Đăng nhập một chạm bằng <strong>Google Credential Manager</strong> (ưu tiên hàng đầu) hoặc Email/Password dự phòng. Khôi phục mật khẩu qua email tự động.</p>
                    </div>
                    <div class="screen-card">
                        <div class="screen-top"><span class="screen-title">User Profile & Settings</span></div>
                        <p style="font-size: 12.5px; color: #475569;">Đổi ảnh đại diện, cập nhật họ tên, MSSV, trường học, cấu hình múi giờ (mặc định Asia/Ho_Chi_Minh), quản lý các tài khoản đã liên kết.</p>
                    </div>
                </div>

                <div class="callout callout-warning">
                    <div class="callout-icon">⚠️</div>
                    <div class="callout-body">
                        <h4>Lưu Ý Kỹ Thuật Sống Còn: Phân Biệt Google Login và Google Drive Scope</h4>
                        <p>Đăng nhập Google Sign-In vào ứng dụng <strong>hoàn toàn không có quyền đọc Google Drive của sinh viên</strong>. Đăng nhập chỉ cấp quyền định danh cơ bản (Email, Tên, Avatar). Muốn truy cập file học tập trên Drive, phân hệ của TV2 bắt buộc phải kích hoạt phiên xin quyền OAuth 2.0 riêng biệt với scope tối thiểu <code>https://www.googleapis.com/auth/drive.file</code> khi người dùng nhấn chọn tài liệu.</p>
                    </div>
                </div>
            </div>

            <!-- SUBSECTION 3: NOTIFICATION CENTER & REMINDERS -->
            <div class="member-block" style="margin-top: 24px;">
                <div class="member-header">
                    <div class="member-meta">
                        <div class="member-avatar" style="background: linear-gradient(135deg, #e11d48, #be123c); font-size: 20px;">🔔</div>
                        <div class="member-info">
                            <h3>
                                <span>3. Notification Center & Reminder Engine</span>
                                <span class="badge badge-package">package: core/notification</span>
                            </h3>
                            <p>Trung tâm thông báo hợp nhất và động cơ nhắc hẹn cục bộ chính xác từng giây.</p>
                        </div>
                    </div>
                    <div>
                        <span class="badge badge-p0">P0 - Bắt Buộc</span>
                    </div>
                </div>

                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 16px;">
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 16px;">
                        <h4 style="font-size: 13.5px; font-weight: 700; color: var(--dark); margin-bottom: 8px;">📬 Trung Tâm Thông Báo (Notification Center Screen)</h4>
                        <ul style="font-size: 12.5px; color: #334155; line-height: 1.5; padding-left: 16px;">
                            <li>Lịch sử thông báo hợp nhất: Lịch học sắp tới, deadline cá nhân, hạn nộp đồ án nhóm.</li>
                            <li>Thông báo nhóm: Được mời vào dự án mới, được phân công task, task chuyển sang Blocked, tin nhắn mới, tín hiệu cứu trợ SOS.</li>
                            <li>Thông báo mời cà phê thành công từ SePay.</li>
                            <li>Đánh dấu đã đọc tất cả, xóa thông báo cũ.</li>
                        </ul>
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 16px;">
                        <h4 style="font-size: 13.5px; font-weight: 700; color: var(--dark); margin-bottom: 8px;">⚙️ Reminder Engine (WorkManager + Notification Channels)</h4>
                        <ul style="font-size: 12.5px; color: #334155; line-height: 1.5; padding-left: 16px;">
                            <li>Tạo 4 Notification Channels riêng biệt theo chuẩn Android 8.0+: <code>academic_reminders</code>, <code>project_tasks</code>, <code>team_chat</code>, <code>sos_alerts</code>.</li>
                            <li>Xin quyền người dùng <code>POST_NOTIFICATIONS</code> chuẩn Android 13+.</li>
                            <li>Sử dụng Android <code>WorkManager</code> lên lịch chính xác để phát âm thanh báo thức trước ca học 30 phút và trước deadline 24h / 1h ngay cả khi tắt ứng dụng.</li>
                        </ul>
                    </div>
                </div>
            </div>

            <!-- SUBSECTION 4: LOCK SCREEN SCHEDULE & APP WIDGET -->
            <div class="member-block" style="margin-top: 24px;">
                <div class="member-header">
                    <div class="member-meta">
                        <div class="member-avatar" style="background: linear-gradient(135deg, #4f46e5, #06b6d4); font-size: 20px;">📱</div>
                        <div class="member-info">
                            <h3>
                                <span>4. Lock Screen Schedule & Android Home Screen Widget</span>
                                <span class="badge badge-package">package: core/widget</span>
                            </h3>
                            <p>Tiện ích hiển thị ca học và deadline khẩn cấp ngay trên màn hình chính và màn hình khóa.</p>
                        </div>
                    </div>
                    <div>
                        <span class="badge badge-p1">P1 - Điểm Nhấn Độc Đáo</span>
                    </div>
                </div>

                <div class="callout callout-info">
                    <div class="callout-icon">🔍</div>
                    <div class="callout-body">
                        <h4>Phân Tích Kỹ Thuật Hiển Thị Lịch Trên Màn Hình Khóa (Lock Screen)</h4>
                        <p>Theo tài liệu chính thức của Google, tính năng Lock Screen Widgets phụ thuộc vào phiên bản Android và hãng sản xuất thiết bị (AOSP chỉ chính thức hỗ trợ lại lock-screen widget cho tablet và mobile từ phiên bản Android 16 QPR1+). Để đảm bảo ứng dụng chạy tốt 100% trên mọi dòng điện thoại hiện nay của sinh viên, nhóm triển khai đồng thời 2 giải pháp song song:</p>
                        <ul style="margin-left: 18px; margin-top: 4px;">
                            <li><strong>Giải pháp 1 – Android Home Screen Widget:</strong> Xây dựng bằng thư viện hiện đại <strong>Jetpack Glance</strong>, cho phép sinh viên kéo widget ra màn hình chính để xem ca học tiếp theo và deadline đếm ngược.</li>
                            <li><strong>Giải pháp 2 – Persistent Ongoing Notification (Màn hình khóa):</strong> Tạo một thông báo trạng thái cố định (Ongoing Notification) hiển thị tóm tắt lịch học hôm nay ngay trên màn hình khóa điện thoại, tương thích 100% từ Android 8 đến Android 15.</li>
                        </ul>
                    </div>
                </div>
            </div>

            <!-- SUBSECTION 5: OTHER COMMON UTILITIES -->
            <div class="member-block" style="margin-top: 24px;">
                <div class="member-header">
                    <div class="member-meta">
                        <div class="member-avatar" style="background: linear-gradient(135deg, #64748b, #475569); font-size: 20px;">🛠️</div>
                        <div class="member-info">
                            <h3>
                                <span>5. Các Tiện Ích Hạ Tầng Dùng Chung Khác</span>
                                <span class="badge badge-package">package: core/common</span>
                            </h3>
                            <p>Hạ tầng dùng chung đảm bảo trải nghiệm người dùng liền mạch và tin cậy.</p>
                        </div>
                    </div>
                </div>

                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 14px;">
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>🌗 Theme Sáng / Tối:</strong> Hỗ trợ Material 3 Dynamic Color, tự động thích ứng theo giao diện hệ thống của điện thoại.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>🔍 Tìm Kiếm Toàn Cục:</strong> Search Bar trung tâm tìm nhanh môn học, tài liệu, dự án, nhiệm vụ và sự kiện lịch.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>📦 Offline Cache & Đồng Bộ:</strong> Room Database lưu cache cục bộ; tự động đẩy dữ liệu lên Firestore khi có kết nối Internet trở lại.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>🔗 App Deep Links:</strong> Bấm link từ Zalo/Messenger mở thẳng vào trang chi tiết Dự án hoặc Lời mời tham gia nhóm.
                    </div>
                </div>
            </div>
        </div>
"""
