# -*- coding: utf-8 -*-

AI_MATRIX_HTML = """
        <!-- AI MATRIX & COMPREHENSIVE FEASIBILITY SECTION -->
        <div class="section" id="danh-gia-ai">
            <div class="section-header">
                <h3 class="section-title">
                    <span>🤖 Bảng Đánh Giá Mức Độ Khả Thi AI & Hướng Dẫn Kỹ Thuật Toàn Diện</span>
                </h3>
                <span class="section-tag">Tổng hợp 8 điểm chạm AI</span>
            </div>

            <div class="callout callout-info">
                <div class="callout-icon">🧭</div>
                <div class="callout-body">
                    <h4>Định Hướng Ứng Dụng AI Thực Tế Cho Sinh Viên</h4>
                    <p>Không đưa AI vào một cách tràn lan để làm màu đồ án. Mọi tính năng AI trong UniFlow đều giải quyết một bài toán học tập cụ thể, có <strong>Đầu vào (Input)</strong> rõ ràng, <strong>Luồng xử lý (Pipeline)</strong> được kiểm soát và <strong>Đầu ra (Output)</strong> có cấu trúc để hiển thị lên giao diện người dùng.</p>
                </div>
            </div>

            <!-- AI Master Feasibility Table -->
            <div class="table-responsive">
                <table>
                    <thead>
                        <tr>
                            <th>Tính năng AI</th>
                            <th style="width: 160px;">Phụ trách</th>
                            <th style="width: 110px;">Độ khả thi</th>
                            <th style="width: 110px;">Độ phức tạp</th>
                            <th>Mô hình / Công nghệ</th>
                            <th>Đầu vào (Input) & Đầu ra (Output)</th>
                            <th>Rủi ro chính & Giải pháp</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td><strong>1. OCR Thời khóa biểu</strong></td>
                            <td><span class="badge badge-package">Võ Minh Khoa</span></td>
                            <td><span class="badge badge-ai-fair">Khá</span></td>
                            <td><span class="badge badge-ai-med">Trung bình</span></td>
                            <td>Google ML Kit Text Recognition + Parser Kotlin + Gemini Fallback</td>
                            <td><strong>In:</strong> Ảnh chụp màn hình Portal<br><strong>Out:</strong> JSON lịch học theo thứ, tiết, phòng</td>
                            <td><strong>Rủi ro:</strong> Bảng có ô gộp, ảnh mờ.<br><strong>GP:</strong> ML Kit đọc chữ on-device, parser tọa độ, luôn cho người dùng xác nhận.</td>
                        </tr>
                        <tr>
                            <td><strong>2. AI Deadline Scanner</strong></td>
                            <td><span class="badge badge-package">Võ Minh Khoa</span></td>
                            <td><span class="badge badge-ai-high">Rất Cao</span></td>
                            <td><span class="badge badge-ai-high">Thấp - TB</span></td>
                            <td>Gemini 1.5 Flash (Structured Outputs)</td>
                            <td><strong>In:</strong> Ảnh/Văn bản thông báo môn học<br><strong>Out:</strong> JSON <code>{title, due_date, course}</code></td>
                            <td><strong>Rủi ro:</strong> Thông báo thiếu ngày tháng cụ thể.<br><strong>GP:</strong> Đặt confidence score và mở form edit cho sinh viên.</td>
                        </tr>
                        <tr>
                            <td><strong>3. AI Smart Planner</strong></td>
                            <td><span class="badge badge-package">Võ Minh Khoa</span></td>
                            <td><span class="badge badge-ai-fair">Khá</span></td>
                            <td><span class="badge badge-ai-med">Trung bình</span></td>
                            <td>Thuật toán ràng buộc + Gemini Prompting</td>
                            <td><strong>In:</strong> Khung giờ rảnh + Danh sách deadline<br><strong>Out:</strong> Lịch phân bổ khung giờ học bài</td>
                            <td><strong>Rủi ro:</strong> LLM tự tính lịch sai giờ.<br><strong>GP:</strong> Code tính toán khung giờ trống, LLM chỉ đóng vai trò gợi ý thứ tự ưu tiên.</td>
                        </tr>
                        <tr>
                            <td><strong>4. AI Course Tutor (RAG)</strong></td>
                            <td><span class="badge badge-package">Nguyễn Quốc Nam</span></td>
                            <td><span class="badge badge-ai-fair">Khá (Khó)</span></td>
                            <td><span class="badge badge-danger">Cao nhất</span></td>
                            <td>Gemini File API (File Search) / LlamaIndex + pgvector</td>
                            <td><strong>In:</strong> Câu hỏi sinh viên + File PDF slide<br><strong>Out:</strong> Câu trả lời kèm số trang trích dẫn</td>
                            <td><strong>Rủi ro:</strong> Chi phí token, độ trễ RAG.<br><strong>GP:</strong> Dùng Gemini File Search API của Google để giảm tải công sức dựng pipeline; cache vector.</td>
                        </tr>
                        <tr>
                            <td><strong>5. AI Summary & Notes</strong></td>
                            <td><span class="badge badge-package">Nguyễn Quốc Nam</span></td>
                            <td><span class="badge badge-ai-high">Rất Cao</span></td>
                            <td><span class="badge badge-ai-high">Thấp - TB</span></td>
                            <td>Gemini 1.5 Flash Text Generation</td>
                            <td><strong>In:</strong> Nội dung chương tài liệu học tập<br><strong>Out:</strong> Markdown tóm tắt, bullet points, thuật ngữ</td>
                            <td><strong>Rủi ro:</strong> Tóm tắt quá sơ sài hoặc bỏ sót công thức.<br><strong>GP:</strong> Thiết lập system prompt quy định cấu trúc tóm tắt chuyên ngành.</td>
                        </tr>
                        <tr>
                            <td><strong>6. Smart Quiz & Flashcards</strong></td>
                            <td><span class="badge badge-package">Nguyễn Quốc Nam</span></td>
                            <td><span class="badge badge-ai-high">Rất Cao</span></td>
                            <td><span class="badge badge-ai-med">Trung bình</span></td>
                            <td>Gemini Structured Output (JSON Schema)</td>
                            <td><strong>In:</strong> Văn bản bài giảng môn học<br><strong>Out:</strong> Bộ câu hỏi trắc nghiệm 4 đáp án & Thẻ Flashcards</td>
                            <td><strong>Rủi ro:</strong> AI sinh đáp án sai lệch.<br><strong>GP:</strong> Dùng JSON Schema nghiêm ngặt, cho phép sinh viên chỉnh sửa câu hỏi trước khi lưu.</td>
                        </tr>
                        <tr>
                            <td><strong>7. AI Project Planner (WBS)</strong></td>
                            <td><span class="badge badge-package">Huỳnh Vĩnh An</span></td>
                            <td><span class="badge badge-ai-high">Khá Cao</span></td>
                            <td><span class="badge badge-ai-med">Trung bình</span></td>
                            <td>Gemini 1.5 Flash (WBS Structured Prompt)</td>
                            <td><strong>In:</strong> Đề bài đồ án, deadline, số người<br><strong>Out:</strong> Cây Milestones, Tasks, Phụ thuộc</td>
                            <td><strong>Rủi ro:</strong> Thời gian dự kiến không thực tế.<br><strong>GP:</strong> Trưởng nhóm bắt buộc phê duyệt và điều chỉnh ngày trước khi tạo task.</td>
                        </tr>
                        <tr>
                            <td><strong>8. AI Chat Digest / Summary</strong></td>
                            <td><span class="badge badge-package">Trương Lê Vũ Hoàng</span></td>
                            <td><span class="badge badge-ai-high">Rất Cao</span></td>
                            <td><span class="badge badge-ai-high">Thấp - TB</span></td>
                            <td>Gemini 1.5 Flash Text Summarization</td>
                            <td><strong>In:</strong> Lịch sử tin nhắn trao đổi trong ngày<br><strong>Out:</strong> Tóm tắt quyết định, việc cần làm</td>
                            <td><strong>Rủi ro:</strong> Tin nhắn rời rạc, icon rác.<br><strong>GP:</strong> Lọc tin nhắn text có ý nghĩa trước khi gửi vào LLM.</td>
                        </tr>
                        <tr>
                            <td><strong>9. AI Project Risk Radar</strong></td>
                            <td><span class="badge badge-package">Trần Tiến Đạt</span></td>
                            <td><span class="badge badge-ai-high">Khá - Cao</span></td>
                            <td><span class="badge badge-ai-med">TB - Cao</span></td>
                            <td>Rule-based Engine + Gemini Reasoning</td>
                            <td><strong>In:</strong> Số task overdue, blocked, hạn milestone<br><strong>Out:</strong> Cảnh báo điểm nghẽn & Gợi ý giải pháp</td>
                            <td><strong>Rủi ro:</strong> Đưa ra phán đoán sai nếu thiếu số liệu.<br><strong>GP:</strong> Code tính toán số liệu rủi ro khách quan, Gemini chỉ diễn giải nguyên nhân.</td>
                        </tr>
                        <tr>
                            <td><strong>10. AI Report Interpreter</strong></td>
                            <td><span class="badge badge-package">Trần Tiến Đạt</span></td>
                            <td><span class="badge badge-ai-high">Rất Cao</span></td>
                            <td><span class="badge badge-ai-high">Thấp</span></td>
                            <td>Gemini 1.5 Flash Text Generation</td>
                            <td><strong>In:</strong> Bảng số liệu thống kê tiến độ nhóm<br><strong>Out:</strong> Đoạn nhận xét báo cáo tiến độ chuyên nghiệp</td>
                            <td><strong>Rủi ro:</strong> Dùng từ ngữ tiêu cực về cá nhân.<br><strong>GP:</strong> Khóa system prompt tập trung vào tiến độ chung của đồ án.</td>
                        </tr>
                    </tbody>
                </table>
            </div>

            <!-- AI Architecture Diagram Box -->
            <div class="member-block" style="margin-top: 24px;">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">🏗️ Mô Hình Kiến Trúc Triển Khai AI Bảo Mật Chuẩn Google:</h4>
                <div class="flow-steps">
                    <div class="flow-step"><span class="flow-step-num">1</span> <strong>Android Client:</strong> Chụp ảnh / Chọn File Drive / Nhập Prompt</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">2</span> <strong>Tiền xử lý cục bộ:</strong> ML Kit nhận diện text / SAF đọc stream</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">3</span> <strong>Backend API (Node.js):</strong> Xác thực Token, Giữ Gemini API Secret Key</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">4</span> <strong>Google Gemini API:</strong> Xử lý RAG / Sinh JSON Cấu Trúc</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">5</span> <strong>Kiểm duyệt & Lưu trữ:</strong> Preview trên App ➔ Ghi Firestore</div>
                </div>

                <div class="callout callout-danger" style="margin-top: 14px;">
                    <div class="callout-icon">🔒</div>
                    <div class="callout-body">
                        <h4>Nguyên Tắc An Ninh Bắt Buộc: Không Đặt Gemini API Key Trong Ứng Dụng Android</h4>
                        <p>File APK Android rất dễ bị dịch ngược (decompiled). <strong>Tuyệt đối không nhúng trực tiếp API Key của Google Gemini vào source code Kotlin hoặc file properties của Android</strong>. Toàn bộ các lượt gọi AI đều phải đi qua Backend Node.js / Express trung gian. Backend sẽ chịu trách nhiệm giữ bí mật API Key, kiểm soát xác thực người dùng và giới hạn số lượt gọi (Rate Limiting) để tránh cạn kiệt tài khoản.</p>
                    </div>
                </div>
            </div>

            <!-- Official Repositories & Guides -->
            <div class="member-block" style="margin-top: 24px;">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 14px;">📚 Danh Mục Nguồn Tài Liệu & Kho Mã Nguồn GitHub Chính Thức:</h4>
                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 14px;">
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>1. Google ML Kit Android</strong>
                        <p style="font-size: 12px; color: var(--text-muted); margin: 4px 0 8px;">Thư viện AI trên thiết bị của Google cho nhận diện văn bản (OCR) chạy offline siêu tốc.</p>
                        <a href="https://github.com/googlesamples/mlkit" target="_blank" class="ai-doc-link">💻 GitHub: Google ML Kit Samples</a>
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>2. Google Gen AI SDK</strong>
                        <p style="font-size: 12px; color: var(--text-muted); margin: 4px 0 8px;">SDK chính thức kết nối Gemini API, hỗ trợ sinh JSON có cấu trúc (Structured Outputs).</p>
                        <a href="https://github.com/googleapis/js-genai" target="_blank" class="ai-doc-link">💻 GitHub: Google Gen AI SDK</a>
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>3. Gemini Cookbook</strong>
                        <p style="font-size: 12px; color: var(--text-muted); margin: 4px 0 8px;">Kho mã mẫu đa dạng của Google hướng dẫn xử lý tài liệu PDF, phân tích ảnh và sinh code.</p>
                        <a href="https://github.com/google-gemini/gemini-cookbook" target="_blank" class="ai-doc-link">💻 GitHub: Gemini Cookbook</a>
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>4. LlamaIndex Framework</strong>
                        <p style="font-size: 12px; color: var(--text-muted); margin: 4px 0 8px;">Framework hàng đầu thế giới về xây dựng hệ thống RAG, chia chunk và chỉ mục dữ liệu học liệu.</p>
                        <a href="https://github.com/run-llama/llama_index" target="_blank" class="ai-doc-link">💻 GitHub: LlamaIndex Data Framework</a>
                    </div>
                    <div style="background: white; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 14px;">
                        <strong>5. pgvector Extension</strong>
                        <p style="font-size: 12px; color: var(--text-muted); margin: 4px 0 8px;">Lưu trữ vector embeddings và tìm kiếm tương đồng cosine trực tiếp trong cơ sở dữ liệu quan hệ.</p>
                        <a href="https://github.com/pgvector/pgvector" target="_blank" class="ai-doc-link">💻 GitHub: pgvector Vector Search</a>
                    </div>
                </div>
            </div>
        </div>
"""
