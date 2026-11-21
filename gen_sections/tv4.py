# -*- coding: utf-8 -*-

TV4_HTML = """
        <!-- MEMBER 4 SECTION -->
        <div class="member-block" id="tv4">
            <div class="member-header">
                <div class="member-meta">
                    <div class="member-avatar" style="background: linear-gradient(135deg, #10b981, #0d9488);">04</div>
                    <div class="member-info">
                        <h3>
                            <span>Thành viên 4 – Trương Lê Vũ Hoàng</span>
                            <span class="badge badge-package">package: feature/collaboration</span>
                        </h3>
                        <p><strong>Phân hệ: Team Collaboration & Focus</strong> – Chịu trách nhiệm môi trường tương tác thời gian thực: Kênh trao đổi nhóm, trạng thái hiện diện, phòng tập trung Pomodoro và tín hiệu cứu trợ SOS.</p>
                    </div>
                </div>
                <div>
                    <span class="badge badge-p0">Realtime & Social</span>
                </div>
            </div>

            <!-- Member Deadline Checkpoint -->
            <div class="deadline-banner">
                <div>
                    <div class="deadline-date">
                        <span class="deadline-badge">⏰ DEADLINE 28/11/2026</span>
                        <span>Báo Cáo Tiến Độ Phân Hệ Collaboration (Trương Lê Vũ Hoàng)</span>
                    </div>
                    <div class="deadline-sub-text">
                        <strong>Nội dung bắt buộc:</strong> Trình bày & DEMO các màn hình đã làm (Kênh Chat realtime đính kèm task/ảnh, Trạng thái hoạt động Presence, Phiên Pomodoro tập trung, Bắn & Nhận tín hiệu SOS, AI Chat Digest) và nêu rõ kế hoạch hoàn thiện tiếp theo.
                    </div>
                </div>
                <span class="badge badge-p0">Bắt buộc Demo</span>
            </div>

            <div class="screens-grid">
                <!-- Screen 1 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">5.1. Team Chat & Discussion</span>
                            <span class="badge badge-p0">P0 - Cốt lõi</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Kênh trao đổi thời gian thực phân theo từng dự án; hiển thị tin nhắn ngay lập tức không cần tải lại.</li>
                            <li>Hỗ trợ tin nhắn văn bản, emoji, tag tên thành viên (<code>@username</code>), trả lời theo ngữ cảnh (Reply thread).</li>
                            <li><strong>Trích dẫn nhiệm vụ (Task Citation):</strong> Cho phép đính kèm nhanh mã task vào tin nhắn để nhóm bấm vào xem chi tiết task ngay.</li>
                            <li>Gửi link tài liệu Google Drive, link GitHub hoặc hình ảnh lỗi chụp màn hình.</li>
                            <li>Phát thông báo đẩy (FCM Notification) khi có tin nhắn mới hoặc khi người dùng được nhắc tên.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Chat:</div>
                            Gửi tin ➔ Ghi vào Firestore <code>chatMessages</code> ➔ Snapshot Listener phân phối tức thì tới các máy đang mở chat ➔ Cloud Functions / Backend kích hoạt FCM tới các thành viên đang offline.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> chatMessages, users, projects</span>
                        <span><strong>Tech:</strong> Firestore Realtime Listeners, FCM, Compose LazyColumn</span>
                    </div>
                </div>

                <!-- Screen 2 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">5.2. Live Team Activity & Presence</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Hiển thị trực quan trạng thái làm việc thực tế của từng thành viên trong nhóm:
                                <ul style="margin-left: 14px; margin-top: 4px;">
                                    <li>🟢 <strong>Đang tập trung (Focusing):</strong> Đang trong phiên Pomodoro học tập.</li>
                                    <li>🔵 <strong>Sẵn sàng hỗ trợ (Available to Help):</strong> Đang rảnh, có thể nhận SOS.</li>
                                    <li>🟡 <strong>Đang bận (Busy):</strong> Có lịch học hoặc đang giải quyết việc riêng.</li>
                                    <li>🔴 <strong>Cần trợ giúp (Need Help / SOS):</strong> Đang gặp lỗi kỹ thuật cần hỗ trợ.</li>
                                </ul>
                            </li>
                            <li>Tự động ghi nhận thời điểm hoạt động gần nhất (Last seen / Heartbeat mechanism) dựa trên vòng đời ứng dụng Android Lifecycle.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Presence:</div>
                            App foreground ➔ Cập nhật <code>memberPresence</code> trạng thái ONLINE ➔ Khi người dùng chọn trạng thái ➔ Cập nhật trạng thái tức thời ➔ App background ➔ Đổi trạng thái sau timeout.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> memberPresence, users, projectMembers</span>
                        <span><strong>Tech:</strong> Android ProcessLifecycleOwner, Firestore Listeners</span>
                    </div>
                </div>

                <!-- Screen 3 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">5.3. Group Focus Session (Pomodoro Nhóm)</span>
                            <span class="badge badge-p1">P1 - Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Tổ chức các phiên làm việc tập trung đồng bộ cho các thành viên trong nhóm theo kỹ thuật Pomodoro (Mặc định 25 phút làm việc, 5 phút nghỉ ngơi).</li>
                            <li>Mỗi thành viên nhập mục tiêu cụ thể cần hoàn thành trước khi bắt đầu phiên.</li>
                            <li>Đồng bộ đồng hồ đếm ngược giữa các thành viên tham gia phiên học; hiệu ứng đếm giờ trực quan và âm thanh thông báo khi hết giờ.</li>
                            <li>Thống kê tổng số phiên tập trung và tổng số giờ làm việc nhóm tích lũy để khích lệ tinh thần đồng đội.</li>
                            <li><strong>Group Study Room (Tính năng nâng cao):</strong> Không gian phòng học yên tĩnh hiển thị danh sách các bạn đang cùng tập trung học.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Pomodoro:</div>
                            Leader khởi tạo phiên với <code>sessionStartTime</code> và <code>durationMinutes</code> ➔ Lưu <code>focusSessions</code> ➔ Các thành viên tham gia đồng bộ countdown theo server timestamp ➔ Hết giờ gửi notification kết thúc phiên.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> focusSessions, focusParticipants</span>
                        <span><strong>Tech:</strong> Coroutine Timer, Flow, Foreground Service</span>
                    </div>
                </div>

                <!-- Screen 4 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">5.4. SOS Collaboration (Cứu Trợ Kỹ Thuật)</span>
                            <span class="badge badge-p1">P1 - Điểm nhấn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Khi gặp lỗi khó hoặc bị tắc nghẽn công việc (Blocker), thành viên phát tín hiệu <strong>SOS Collaboration</strong>.</li>
                            <li>Phân loại chủ đề cầu cứu: Lập trình (Coding), Sửa lỗi (Debugging), Ý tưởng (Brainstorm), Rà soát code (Review).</li>
                            <li>Nhập mô tả lỗi, đính kèm ảnh chụp màn hình hoặc link GitHub commit đang lỗi.</li>
                            <li>Hệ thống phát thông báo khẩn cấp tới các thành viên đang ở trạng thái <em>"Sẵn sàng hỗ trợ"</em>.</li>
                            <li>Thành viên khác bấm "Nhận hỗ trợ" (Accept SOS) để mở ngay màn hình trao đổi xử lý trực tiếp.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý SOS:</div>
                            Tạo SOS ➔ Lưu Firestore <code>helpRequests</code> trạng thái OPEN ➔ FCM thông báo khẩn ➔ Bạn cùng nhóm nhấn "Nhận hỗ trợ" ➔ Đổi trạng thái IN_PROGRESS ➔ Mở kênh thảo luận SOS ➔ Đóng SOS khi giải quyết xong.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> helpRequests, chatMessages, notifications</span>
                        <span><strong>Tech:</strong> Firestore Transactions, FCM High Priority</span>
                    </div>
                </div>

                <!-- Screen 5 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">5.5. Project Activity Feed & Team Calendar</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li><strong>Project Activity Feed (Nhật ký dự án):</strong> Dòng thời gian ghi nhận tự động mọi sự kiện trong dự án (Thành viên tham gia, tạo task mới, chuyển trạng thái sang Done, dời deadline, phát SOS).</li>
                            <li><strong>Team Calendar:</strong> Lịch làm việc và lịch hẹn họp chung của nhóm; hiển thị thời gian rảnh chung để chọn giờ họp phù hợp.</li>
                            <li><strong>Quick Poll (Tính năng nâng cao):</strong> Tạo cuộc bình chọn nhanh trong nhóm (Chọn khung giờ họp, vote chốt công nghệ hoặc chọn màu thiết kế).</li>
                            <li><strong>Shared Notes:</strong> Không gian ghi chú chung lưu trữ các biên bản thảo luận ngắn của nhóm (Đã loại bỏ Voice Message theo yêu cầu để tinh gọn nghiệp vụ).</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Activity Feed:</div>
                            Bất kỳ hành động thay đổi nào từ TV3, TV4, TV5 đều bắn sự kiện vào <code>activityEvents</code> ➔ Màn hình hiển thị danh sách hoạt động theo thứ tự thời gian giảm dần với avatar và nội dung chi tiết.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> activityEvents, teamEvents, quickPolls, sharedNotes</span>
                        <span><strong>Tech:</strong> Compose LazyColumn, Firestore Listeners</span>
                    </div>
                </div>
            </div>

            <!-- AI Feasibility & Tech Guide Box for TV4 -->
            <div class="ai-dedicated-box">
                <div class="ai-box-badge">🤖 Đánh Giá Khả Thi AI & Hướng Dẫn Triển Khai – Trương Lê Vũ Hoàng (TV4)</div>
                <div class="ai-title">
                    <span>Phân Hệ AI: AI Chat Digest & Discussion Summary (Tối Ưu Thay Thế AI Meeting)</span>
                    <span class="badge badge-ai-high">Độ Khả Thi: Rất Cao | Phức Tạp: Thấp - Trung Bình</span>
                </div>

                <div class="ai-grid">
                    <div class="ai-card">
                        <div class="ai-card-title">1. Quyết Định Thiết Kế Thực Tế (Bỏ AI Meeting & Voice Message)</div>
                        <p><strong>Lý do bỏ AI Meeting & Voice Message:</strong> Xử lý ghi âm và voice message trên Android đòi hỏi cấp quyền RECORD_AUDIO phức tạp, nén file âm thanh lớn gây tốn băng thông, Speech-to-Text tiếng Việt kỹ thuật rất dễ nhận diện sai. Việc lược bỏ giúp nhóm tập trung hoàn thiện 100% trải nghiệm chat text thời gian thực.</p>
                        <p style="margin-top: 6px;"><strong>Giải pháp thay thế ưu việt – AI Chat Digest:</strong> Sinh viên trao đổi chủ yếu qua tin nhắn chat. AI tự động tóm tắt các luồng tin nhắn thảo luận trong ngày thành danh sách gạch đầu dòng rõ ràng.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">2. Luồng Xử Lý AI Chat Digest</div>
                        <ul style="padding-left: 14px;">
                            <li>Lấy danh sách tin nhắn văn bản từ <code>chatMessages</code> trong khoảng thời gian hoặc theo thread thảo luận.</li>
                            <li>Loại bỏ tin nhắn rác (icon, lời chào); gom nhóm văn bản thảo luận theo người gửi.</li>
                            <li>Gửi đoạn chat tới Gemini API với prompt yêu cầu trích xuất 3 mục: <strong>Quyết định đã thống nhất</strong>, <strong>Vấn đề còn tồn đọng</strong>, <strong>Công việc cần làm tiếp theo (Action items)</strong>.</li>
                            <li>Hiển thị bản tóm tắt ở đầu khung chat và cho phép lưu vào Ghi chú chung của nhóm.</li>
                        </ul>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">3. Khuyến Nghị Kỹ Thuật</div>
                        <p><strong>Xử lý bảo mật:</strong> Không gửi thông tin nhạy cảm của thành viên lên API. Chỉ gửi nội dung thảo luận học tập.</p>
                        <p style="margin-top: 6px;"><strong>Mô hình khuyến nghị:</strong> Dùng Gemini 1.5 Flash vì tốc độ xử lý dưới 1 giây và chi phí cực rẻ, rất phù hợp với nghiệp vụ tóm tắt văn bản chat ngắn.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">4. Tài Liệu Hướng Dẫn</div>
                        <p>Tài liệu chuẩn về Text Summarization & Chat:</p>
                        <a href="https://ai.google.dev/gemini-api/docs/text-generation" target="_blank" class="ai-doc-link">📖 Gemini API: Text Generation & Summarization Guide</a>
                        <a href="https://firebase.google.com/docs/firestore/query-data/listen" target="_blank" class="ai-doc-link">📖 Cloud Firestore: Realtime Snapshot Listeners</a>
                        <a href="https://firebase.google.com/docs/cloud-messaging/android/get-started" target="_blank" class="ai-doc-link">📖 Firebase Cloud Messaging (FCM) on Android</a>
                    </div>
                </div>
            </div>
        </div>
"""
