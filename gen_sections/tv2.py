# -*- coding: utf-8 -*-

TV2_HTML = """
        <!-- MEMBER 2 SECTION -->
        <div class="member-block" id="tv2">
            <div class="member-header">
                <div class="member-meta">
                    <div class="member-avatar" style="background: linear-gradient(135deg, #0d9488, #0284c7);">02</div>
                    <div class="member-info">
                        <h3>
                            <span>Thành viên 2 – Nguyễn Quốc Nam</span>
                            <span class="badge badge-package">package: feature/learning</span>
                        </h3>
                        <p><strong>Phân hệ: AI Learning Space & Google Drive</strong> – Chịu trách nhiệm không gian môn học, tích hợp Google Drive và hệ thống trợ lý học tập AI (RAG, Tóm tắt, Quiz, Flashcards).</p>
                    </div>
                </div>
                <div>
                    <span class="badge badge-p0">AI Specialist</span>
                </div>
            </div>

            <!-- Member Deadline Checkpoint -->
            <div class="deadline-banner">
                <div>
                    <div class="deadline-date">
                        <span class="deadline-badge">⏰ DEADLINE 28/11/2026</span>
                        <span>Báo Cáo Tiến Độ Phân Hệ Learning (Nguyễn Quốc Nam)</span>
                    </div>
                    <div class="deadline-sub-text">
                        <strong>Nội dung bắt buộc:</strong> Trình bày & DEMO các màn hình đã làm (My Courses, Kết nối Drive chọn tài liệu, AI Tóm tắt / Tạo Quiz Flashcard, Khung gọi RAG Tutor) và nêu rõ kế hoạch hoàn thiện tiếp theo.
                    </div>
                </div>
                <span class="badge badge-p0">Bắt buộc Demo</span>
            </div>

            <div class="screens-grid">
                <!-- Screen 1 -->
                <div class="screen-card">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">3.1. My Courses</span>
                            <span class="badge badge-p0">P0 - MVP</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li>Quản lý toàn bộ môn học theo từng học kỳ (Tạo, sửa, xóa môn, mã môn, tên môn, giảng viên, màu nhận diện).</li>
                            <li>Liên kết môn học với lịch học thời khóa biểu và deadline bài tập của phân hệ TV1.</li>
                            <li>Truy cập không gian học tập riêng của từng môn: Kho tài liệu, Trợ lý AI, Ghi chú và Bộ câu hỏi trắc nghiệm.</li>
                            <li>Lưu trữ (Archive) các môn học đã hoàn thành; tìm kiếm nhanh môn học theo tên/mã môn.</li>
                            <li><strong>Course Sharing & Recently Opened:</strong> Cho phép chia sẻ liên kết môn học cho bạn bè trong nhóm và hiển thị tài liệu vừa mới truy cập gần nhất.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý nghiệp vụ:</div>
                            Khởi tạo môn học với <code>ownerUid</code> ➔ Lưu Firestore <code>courses</code> ➔ Gán colorId ➔ Lắng nghe Snapshot realtime ➔ Mở Course Space để chuyển tiếp vào Drive Resource hoặc AI Tutor.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> courses, courseResources, scheduleEvents</span>
                        <span><strong>Tech:</strong> Compose, MVVM, StateFlow, Firestore, Room</span>
                    </div>
                </div>

                <!-- Screen 2 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">3.2. Course Resource Library & Google Drive</span>
                            <span class="badge badge-p0">P0 - Cốt lõi</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li><strong>Kết nối Google Drive thông minh:</strong> Cho phép người dùng kết nối tài khoản Google và duyệt tài liệu học tập qua Storage Access Framework (SAF) hoặc Google Picker.</li>
                            <li><strong>Lưu trữ dạng tham chiếu (Reference):</strong> Lưu trữ <code>fileId</code>, tên file, định dạng MIME, link Drive; <em>không upload file vật lý lên server UniFlow</em> để tối ưu dung lượng và bảo mật.</li>
                            <li>Phân loại tài liệu khoa học theo môn học, chương học, loại tài liệu (Slide, Giáo trình, Đề thi cũ).</li>
                            <li>Gắn liên kết Thư mục Google Drive dùng chung của nhóm và GitHub Repository liên quan đến môn học.</li>
                            <li>Mở và đọc tài liệu tức thì thông qua Android Intent với các ứng dụng đọc PDF/Office có sẵn trên máy.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Google Drive:</div>
                            User kích hoạt Drive Picker ➔ Xin quyền OAuth tối thiểu <code>drive.file</code> ➔ Nhận metadata & URI ➔ Lưu Firestore <code>courseResources</code> ➔ Khi AI cần đọc: Backend stream file content bằng Service Account / User Token tạm thời để lập chỉ mục.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> courseResources, courses</span>
                        <span><strong>Tech:</strong> Google Drive API, SAF, Android Intent, OAuth2</span>
                    </div>
                </div>

                <!-- Screen 3 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">3.3. AI Course Tutor – RAG</span>
                            <span class="badge badge-p1">P1 - Điểm nhấn lớn</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li><strong>Hỏi đáp chuyên sâu theo tài liệu (RAG):</strong> Chatbot AI trả lời thắc mắc của sinh viên dựa trên chính tài liệu bài giảng PDF/Slide đã chọn.</li>
                            <li><strong>Trích dẫn nguồn và số trang (Citations):</strong> Mọi câu trả lời của AI đều chỉ rõ thông tin được trích xuất từ tài liệu nào, trang bao nhiêu để sinh viên dễ dàng đối chiếu.</li>
                            <li>Lưu lịch sử hội thoại hỏi đáp theo từng môn học để tiện xem lại quá trình tự ôn tập.</li>
                            <li>Gợi ý các câu hỏi thông minh liên quan dựa trên ngữ cảnh bài học đang thảo luận.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý RAG:</div>
                            User gửi câu hỏi ➔ Backend Node.js sinh query embedding ➔ Tìm kiếm vector top chunks liên quan trong tài liệu (hoặc dùng Gemini File Search API) ➔ Ghép ngữ cảnh vào Prompt ➔ Gemini sinh câu trả lời kèm citation ➔ Stream về app Android.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> courseResources, tutorChats, embeddings</span>
                        <span><strong>Tech:</strong> Gemini File Search / LlamaIndex, pgvector, Compose Chat</span>
                    </div>
                </div>

                <!-- Screen 4 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">3.4. AI Summary & Notes</span>
                            <span class="badge badge-p1">P1 - AI Năng suất</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li><strong>Tóm tắt tự động theo chương:</strong> Phân tích tài liệu bài giảng PDF dài thành bản tóm tắt súc tích, chia rõ từng phần.</li>
                            <li><strong>Rút trích ý chính & Thuật ngữ:</strong> Liệt kê bullet points các khái niệm trọng tâm, giải thích thuật ngữ chuyên ngành (Glossary).</li>
                            <li>Định dạng Markdown trực quan: Tiêu đề rõ ràng, in đậm công thức/từ khóa, hỗ trợ công thức toán học.</li>
                            <li>Cho phép sinh viên chỉnh sửa, bổ sung ghi chú cá nhân và lưu vào kho <code>courseNotes</code>.</li>
                            <li>Xuất ghi chú ra định dạng Markdown / PDF để in ấn hoặc chia sẻ cho các bạn trong nhóm.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý AI Tóm tắt:</div>
                            Chọn tài liệu ➔ Chọn mức độ tóm tắt (Ngắn gọn / Chi tiết / Chỉ lấy thuật ngữ) ➔ Gửi nội dung qua Backend ➔ Gemini xử lý tóm tắt cấu trúc ➔ Trả Markdown ➔ Preview Editor ➔ Người dùng hiệu chỉnh ➔ Lưu Firestore.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> courseNotes, courseResources</span>
                        <span><strong>Tech:</strong> Gemini 1.5 Flash / Pro, Markdown Renderer</span>
                    </div>
                </div>

                <!-- Screen 5 -->
                <div class="screen-card elevated">
                    <div>
                        <div class="screen-top">
                            <span class="screen-title">3.5. Smart Quiz & Flashcards</span>
                            <span class="badge badge-p1">P1 - AI Ôn luyện</span>
                        </div>
                        <ul class="screen-feature-list">
                            <li><strong>AI Sinh câu hỏi trắc nghiệm:</strong> Tự động tạo bộ đề trắc nghiệm (Multiple Choice) từ nội dung bài giảng gồm câu hỏi, 4 đáp án lựa chọn, đáp án đúng và lời giải thích cặn kẽ.</li>
                            <li><strong>AI Sinh Flashcards:</strong> Tạo bộ thẻ ghi nhớ thông minh (Mặt trước: Thuật ngữ/Định lý, Mặt sau: Định nghĩa, ví dụ minh họa).</li>
                            <li>Chế độ làm bài kiểm tra tính điểm thời gian thực, hiển thị lời giải thích ngay khi chọn đáp án.</li>
                            <li>Chế độ lật thẻ Flashcard (Spaced Repetition cơ bản) đánh dấu thẻ đã nhớ / chưa nhớ để ôn tập lại.</li>
                            <li>Người dùng có quyền chỉnh sửa, thêm hoặc xóa câu hỏi AI tạo ra trước khi lưu bộ đề.</li>
                        </ul>
                        <div class="screen-flow">
                            <div class="screen-flow-title">⚡ Luồng xử lý Quiz & Flashcard:</div>
                            Chọn chương học ➔ Chọn số lượng câu hỏi ➔ Prompt Gemini với JSON Schema chuẩn ➔ Nhận danh sách câu hỏi có cấu trúc ➔ Giao diện kiểm duyệt ➔ Lưu <code>quizzes</code> và <code>flashcards</code> trong Firestore.
                        </div>
                    </div>
                    <div class="screen-meta">
                        <span><strong>Data:</strong> quizzes, quizResults, flashcards</span>
                        <span><strong>Tech:</strong> Gemini Structured Output, Compose Animation</span>
                    </div>
                </div>
            </div>

            <!-- AI Feasibility & Tech Guide Box for TV2 -->
            <div class="ai-dedicated-box">
                <div class="ai-box-badge">🤖 Đánh Giá Khả Thi AI & Hướng Dẫn Triển Khai – Nguyễn Quốc Nam (TV2)</div>
                <div class="ai-title">
                    <span>Phân Hệ AI: RAG Course Tutor, AI Summary & Smart Quiz/Flashcards</span>
                    <span class="badge badge-ai-high">Độ Khả Thi: Rất Cao (Summary, Quiz) / Khá - Thử Thách (RAG)</span>
                </div>

                <div class="ai-grid">
                    <div class="ai-card">
                        <div class="ai-card-title">1. Đánh Giá Kiến Trúc RAG (Khó Nhất Dự Án)</div>
                        <p>Triển khai RAG trực tiếp trên di động là không khả thi. Bắt buộc xử lý qua Backend Server.</p>
                        <p style="margin-top: 6px;"><strong>Hướng 1 – Gemini File API (Khuyến nghị cho MVP):</strong> Sử dụng tính năng File Search của Google Gemini. Google tự động xử lý parsing PDF, chunking, embedding và semantic retrieval. Tiết kiệm 80% công sức dựng pipeline.</p>
                        <p style="margin-top: 6px;"><strong>Hướng 2 – LlamaIndex + pgvector:</strong> Tự dựng pipeline trên Node.js backend. Linh hoạt tùy chỉnh nhưng tốn công vận hành database vector và xử lý chunking.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">2. Khuyến Nghị Kỹ Thuật (Best Practices)</div>
                        <ul style="padding-left: 14px;">
                            <li><strong>Phạm vi OAuth Google Drive:</strong> Chỉ xin quyền <code>drive.file</code> (chỉ đọc file do người dùng chủ động chọn qua Picker), tuyệt đối không xin quyền <code>drive</code> toàn bộ gây e ngại bảo mật cho người dùng.</li>
                            <li><strong>Gemini Structured Output cho Quiz:</strong> Dùng thuộc tính <code>responseSchema</code> của Gemini SDK để ép kiểu JSON nghiêm ngặt cho Quiz và Flashcard, ngăn chặn lỗi vỡ cú pháp JSON.</li>
                            <li><strong>Cache tóm tắt:</strong> Lưu kết quả tóm tắt và câu hỏi quiz vào Firestore để tái sử dụng, tránh gọi lại API tốn quota.</li>
                        </ul>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">3. Rủi Ro Tiềm Ẩn & Giảm Thiểu</div>
                        <p><strong>Rủi ro:</strong> Tài liệu PDF scan dạng hình ảnh không có text layer khiến AI không đọc được; AI bị ảo giác (hallucination) tạo đáp án quiz sai lệch.</p>
                        <p style="margin-top: 6px;"><strong>Giải pháp:</strong> Bổ sung bước kiểm tra text layer của PDF trước khi nạp; luôn hiển thị cảnh báo sinh viên tự kiểm tra lại đáp án và cho phép chỉnh sửa bộ câu hỏi thủ công.</p>
                    </div>

                    <div class="ai-card">
                        <div class="ai-card-title">4. Tài Liệu Hướng Dẫn & Mã Nguồn Chính Thức</div>
                        <p>Bộ tài liệu bắt buộc nghiên cứu kỹ trước khi code:</p>
                        <a href="https://github.com/google-gemini/gemini-cookbook/blob/main/quickstarts/PDF_Analysis.ipynb" target="_blank" class="ai-doc-link">📖 Gemini Cookbook: PDF Document Processing</a>
                        <a href="https://ai.google.dev/gemini-api/docs/document-processing" target="_blank" class="ai-doc-link">📖 Gemini API: Working with Files & Documents</a>
                        <a href="https://github.com/run-llama/llama_index" target="_blank" class="ai-doc-link">💻 GitHub: LlamaIndex Data Framework for LLMs</a>
                        <a href="https://github.com/pgvector/pgvector" target="_blank" class="ai-doc-link">💻 GitHub: pgvector – Open-source Vector Similarity Search</a>
                        <a href="https://developer.android.com/guide/topics/providers/document-provider" target="_blank" class="ai-doc-link">📖 Android Storage Access Framework (SAF) Guide</a>
                    </div>
                </div>
            </div>
        </div>
"""
