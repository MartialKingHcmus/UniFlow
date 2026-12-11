# -*- coding: utf-8 -*-

GIT_RULES_HTML = """
        <!-- PARALLEL DEVELOPMENT & GIT MERGE RULES SECTION -->
        <div class="section" id="quy-tac-git">
            <div class="section-header">
                <h3 class="section-title">
                    <span>🔀 Quy Tắc Chung Phát Triển Song Song & Merge Code (Tránh Conflict Tuyệt Đối)</span>
                </h3>
                <span class="section-tag" style="background:#fee2e2; color:#b91c1c;">Bắt buộc tuân thủ 100%</span>
            </div>

            <!-- Warning Callout -->
            <div class="callout callout-danger">
                <div class="callout-icon">🚨</div>
                <div class="callout-body">
                    <h4>Mục Tiêu Tối Thượng: 5 Thành Viên Code Độc Lập Mà Không Giẫm Chân Lên Nhau</h4>
                    <p>Trong một dự án gồm 5 thành viên (<strong>Khoa, Nam, An, Hoàng, Đạt</strong>) với hơn 25 màn hình và nhiều tích hợp dịch vụ, nếu không có quy chuẩn kiến trúc và kỷ luật Git nghiêm ngặt, việc tích hợp code sẽ trở thành thảm họa với hàng trăm dòng conflict. Bộ quy tắc dưới đây được thiết kế để phân lập hoàn toàn không gian làm việc của từng người.</p>
                </div>
            </div>

            <!-- 1. Package Ownership Architecture -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">1. Kiến Trúc Phân Lập Package (Package Ownership Architecture)</h4>
                <p style="font-size: 13px; color: var(--text-muted); margin-bottom: 14px;">
                    Mỗi thành viên độc quyền sở hữu và chỉ viết code bên trong package tính năng của mình. Tuyệt đối không tạo file hoặc sửa code bên trong package của thành viên khác.
                </p>
                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px;">
                    <div style="background: #f8fafc; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 12px;">
                        <span class="badge badge-package">feature/academic</span><br>
                        <strong style="color: var(--primary);">Võ Minh Khoa (TV1)</strong><br>
                        <span style="font-size: 11.5px; color: var(--text-muted);">Lịch học, TKB, Calendar, Deadline cá nhân, Widget</span>
                    </div>
                    <div style="background: #f8fafc; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 12px;">
                        <span class="badge badge-package">feature/learning</span><br>
                        <strong style="color: var(--secondary);">Nguyễn Quốc Nam (TV2)</strong><br>
                        <span style="font-size: 11.5px; color: var(--text-muted);">Môn học, Google Drive, AI Tutor RAG, Summary, Quiz</span>
                    </div>
                    <div style="background: #f8fafc; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 12px;">
                        <span class="badge badge-package">feature/project</span><br>
                        <strong style="color: #4f46e5;">Huỳnh Vĩnh An (TV3)</strong><br>
                        <span style="font-size: 11.5px; color: var(--text-muted);">Dự án, Thành viên, Kanban Task Board, Milestone</span>
                    </div>
                    <div style="background: #f8fafc; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 12px;">
                        <span class="badge badge-package">feature/collaboration</span><br>
                        <strong style="color: #059669;">Trương Lê Vũ Hoàng (TV4)</strong><br>
                        <span style="font-size: 11.5px; color: var(--text-muted);">Team Chat, Presence, Pomodoro Focus, SOS, Feed</span>
                    </div>
                    <div style="background: #f8fafc; border: 1px solid var(--border); border-radius: var(--radius-md); padding: 12px;">
                        <span class="badge badge-package">feature/progress</span><br>
                        <strong style="color: #d97706;">Trần Tiến Đạt (TV5)</strong><br>
                        <span style="font-size: 11.5px; color: var(--text-muted);">Dashboard tiến độ, Member Overview, Export Báo cáo</span>
                    </div>
                </div>
            </div>

            <!-- 2. Code Owner Matrix -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">2. Ma Trận Quyền Quản Lý File Dùng Chung (Code Owner Matrix)</h4>
                <div class="table-responsive">
                    <table>
                        <thead>
                            <tr>
                                <th>File / Thư mục dự án</th>
                                <th style="width: 160px;">Người sở hữu chính (Owner)</th>
                                <th>Quy tắc can thiệp của các thành viên khác</th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr>
                                <td><code>MainActivity.kt</code>, <code>RootNavGraph.kt</code></td>
                                <td><span class="badge badge-role">Tech Lead</span></td>
                                <td>Mỗi thành viên chỉ cung cấp hàm extension Navigation của feature mình (VD: <code>fun NavGraphBuilder.academicNavGraph()</code>). Tech Lead là người duy nhất ghép nhánh vào RootNavGraph.</td>
                            </tr>
                            <tr>
                                <td><code>build.gradle.kts</code>, <code>settings.gradle.kts</code>, <code>libs.versions.toml</code></td>
                                <td><span class="badge badge-role">Tech Lead</span></td>
                                <td>Tuyệt đối không tự ý thêm thư viện ngoài vào file build. Nếu cần thêm thư viện (như MPAndroidChart, ML Kit), phải gửi yêu cầu để Tech Lead duyệt và bổ sung vào Version Catalog chung.</td>
                            </tr>
                            <tr>
                                <td><code>AndroidManifest.xml</code></td>
                                <td><span class="badge badge-role">Tech Lead</span></td>
                                <td>Chỉ Tech Lead khai báo Permissions và Activities/Services chính. Thành viên khai báo Activity phụ thì thông báo Tech Lead merge.</td>
                            </tr>
                            <tr>
                                <td><code>core/designsystem/</code> (Theme, Color, Type, Components)</td>
                                <td><span class="badge badge-role">Tech Lead</span></td>
                                <td>Tập trung toàn bộ Color Palette, Typography và các nút bấm Composable dùng chung. Thành viên chỉ đọc và sử dụng; muốn sửa style phải thống nhất.</td>
                            </tr>
                            <tr>
                                <td><code>core/auth/</code> (Authentication Repository, User State)</td>
                                <td><span class="badge badge-role">Khoa / Tech Lead</span></td>
                                <td>Quản lý trạng thái đăng nhập và thông tin phiên làm việc của người dùng hiện tại.</td>
                            </tr>
                            <tr>
                                <td><code>backend/</code> (Node.js API, SePay Webhook, Gemini Key)</td>
                                <td><span class="badge badge-role">Thành viên Backend</span></td>
                                <td>Quản lý toàn bộ Webhook SePay và các endpoint gọi Gemini AI server-side.</td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- 3. Branch Strategy (Git Flow) -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">3. Chiến Lược Nhánh Chuẩn Hóa (Git Flow Strategy)</h4>
                <div class="flow-steps">
                    <div class="flow-step" style="border: 2px solid #ef4444;"><span class="flow-step-num" style="background:#ef4444;">1</span> <strong>main</strong>: Phiên bản release ổn định, sẵn sàng nghiệm thu</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step" style="border: 2px solid #3b82f6;"><span class="flow-step-num" style="background:#3b82f6;">2</span> <strong>develop</strong>: Nhánh tích hợp chính của cả 5 thành viên</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">3</span> <strong>feature/tvX-ten-chuc-nang</strong>: Nhánh làm việc độc lập rẽ từ develop</div>
                </div>

                <div class="callout callout-warning" style="margin-top: 14px;">
                    <div class="callout-icon">⚠️</div>
                    <div class="callout-body">
                        <h4>3 Nguyên Tắc Bất Di Bất Dịch Về Nhánh:</h4>
                        <ol style="margin-left: 18px; margin-top: 4px;">
                            <li><strong>Tuyệt đối KHÔNG commit hoặc push code trực tiếp lên <code>main</code> và <code>develop</code></strong>. Cả 2 nhánh này đều được khóa (Protected Branches) trên GitHub.</li>
                            <li><strong>Mỗi màn hình / chức năng tạo 1 branch riêng rẽ từ <code>develop</code></strong>:
                                <div style="margin: 4px 0;"><code>feature/tv1-khoa-academic-timetable</code>, <code>feature/tv2-nam-ai-rag-tutor</code>, <code>feature/tv3-an-kanban-board</code>, <code>feature/tv4-hoang-group-chat</code>, <code>feature/tv5-dat-progress-dashboard</code>.</div>
                            </li>
                            <li><strong>Chỉ tích hợp thông qua Pull Request (PR)</strong> sau khi đã tự merge <code>develop</code> vào nhánh của mình ở local và giải quyết hết conflict.</li>
                        </ol>
                    </div>
                </div>
            </div>

            <!-- 4. Code Architecture Rules within each Feature -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">4. Quy Chuẩn Kiến Trúc Mã Nguồn (Clean Architecture / MVVM)</h4>
                <p style="font-size: 13px; color: var(--text-muted); margin-bottom: 12px;">
                    Bên trong package của mình, mỗi thành viên phải tuân thủ phân tách các tầng rõ ràng để code dễ test, dễ đọc và không chồng chéo logic:
                </p>
                <pre><code>// Cấu trúc thư mục chuẩn bên trong mỗi feature:
feature/academic/ (hoặc feature/learning, feature/project, feature/collaboration, feature/progress)
├── ui/
│   ├── TimetableScreen.kt          // Composable UI (Stateless, chỉ nhận State và phát Event)
│   ├── TimetableViewModel.kt       // ViewModel xử lý logic (StateFlow, Coroutines)
│   └── TimetableUiState.kt         // Data class mô tả 4 trạng thái: Loading, Success, Empty, Error
├── data/
│   ├── repository/AcademicRepositoryImpl.kt
│   └── datasource/AcademicLocalDataSource.kt
└── domain/
    └── model/TimetableItem.kt</code></pre>

                <div class="callout callout-info" style="margin-top: 12px;">
                    <div class="callout-icon">💡</div>
                    <div class="callout-body">
                        <h4>Nguyên Tắc Bắt Buộc Trong Composable:</h4>
                        <ul style="margin-left: 18px; margin-top: 4px;">
                            <li><strong>Tuyệt đối không gọi Firestore hoặc Room trực tiếp trong Composable</strong>: Mọi tương tác dữ liệu phải thông qua ViewModel và Repository.</li>
                            <li><strong>Đầy đủ 4 UI States</strong>: Mọi màn hình đều phải có giao diện xử lý cho: <em>Loading (Shimmer/Progress)</em>, <em>Success (Hiển thị dữ liệu)</em>, <em>Empty (Chưa có dữ liệu, kèm nút thêm mới)</em> và <em>Error (Có thông báo lỗi và nút Thử lại)</em>.</li>
                        </ul>
                    </div>
                </div>
            </div>

            <!-- 5. Commit & PR Guidelines -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">5. Quy Ước Commit (Conventional Commits) & Quy Trình Pull Request</h4>
                <p style="font-size: 13px; color: var(--text-muted); margin-bottom: 10px;">
                    Áp dụng chuẩn Conventional Commits giúp cả nhóm đọc lịch sử Git rõ ràng và dễ dàng đối chiếu:
                </p>
                <div style="background: #0f172a; color: #e2e8f0; padding: 12px 16px; border-radius: var(--radius-md); font-family: 'JetBrains Mono', monospace; font-size: 12px; margin-bottom: 14px;">
                    feat(academic): add timetable ocr scanner screen<br>
                    feat(learning): implement gemini file rag tutor<br>
                    fix(project): fix duplicate task assignment on member change<br>
                    refactor(core): extract common notification channels<br>
                    docs(api): update firestore schema for coffee payment<br>
                    test(progress): add unit tests for overdue calculation logic
                </div>

                <div style="font-weight: 700; font-size: 13px; color: var(--dark); margin-bottom: 8px;">🔄 5 Bước Chuẩn Thực Hiện Pull Request:</div>
                <div class="flow-steps">
                    <div class="flow-step"><span class="flow-step-num">1</span> Code xong trong feature branch</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">2</span> <code>git pull origin develop</code> về local</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">3</span> Xử lý conflict tại máy mình & Chạy test</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">4</span> Tạo PR lên <code>develop</code> kèm kết quả kiểm tra và minh chứng</div>
                    <span class="flow-arrow">➔</span>
                    <div class="flow-step"><span class="flow-step-num">5</span> 1 Thành viên khác review ➔ Merge</div>
                </div>
            </div>

            <!-- 6. Pre-merge Checklist (10 Points) -->
            <div class="member-block">
                <h4 style="font-size: 15px; font-weight: 700; color: var(--dark); margin-bottom: 12px;">6. Checklist 10 Điểm Bắt Buộc Kiểm Tra Trước Khi Merge:</h4>
                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 10px; font-size: 12.5px;">
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>✅</span> <strong>1. Build thành công:</strong> <code>./gradlew assembleDebug</code> chạy pass 100%.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>🔒</span> <strong>2. Không lộ Secret:</strong> Tuyệt đối không commit API Key, SePay Secret.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>📁</span> <strong>3. Đúng Package:</strong> Không chứa file sửa đổi nằm ngoài package của mình.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>🚫</span> <strong>4. .gitignore chuẩn:</strong> Không commit <code>local.properties</code>, <code>.gradle/</code>, <code>build/</code>.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>🧭</span> <strong>5. Navigation toàn vẹn:</strong> Không làm vỡ route điều hướng của các màn hình khác.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>🗄️</span> <strong>6. Schema nhất quán:</strong> Không tự ý đổi tên trường database dùng chung.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>🎨</span> <strong>7. Đủ 4 UI States:</strong> Có màn hình Loading, Success, Empty, Error đầy đủ.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>📱</span> <strong>8. Test thiết bị:</strong> Nếu thay đổi UI, chạy thử luồng liên quan trên máy ảo hoặc máy thật.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>👁️</span> <strong>9. Review chéo:</strong> Có ít nhất 1 thành viên khác xem và đồng ý PR.
                    </div>
                    <div style="background: white; border: 1px solid var(--border); padding: 10px 14px; border-radius: 6px; display: flex; align-items: center; gap: 8px;">
                        <span>📝</span> <strong>10. Minh chứng PR:</strong> Ghi các bước và kết quả kiểm tra. Nếu đổi UI, cập nhật mục của mình tại <code>docs/reports/pr-evidence/index.html</code> và commit ảnh chụp app thật trong <code>docs/reports/pr-evidence/images/tvN/</code>. Với PR không đổi UI, kèm kết quả test.
                    </div>
                </div>
            </div>

            <!-- 7. Conflict Resolution Protocol -->
            <div class="member-block" style="border: 1.5px solid #fca5a5; background: #fff5f5;">
                <h4 style="font-size: 15px; font-weight: 700; color: #991b1b; margin-bottom: 12px;">7. Giao Thức Xử Lý Conflict (Conflict Resolution Protocol)</h4>
                <div class="callout callout-danger" style="margin-top: 0;">
                    <div class="callout-icon">⛔</div>
                    <div class="callout-body">
                        <h4 style="color: #7f1d1d;">NGHIÊM CẤM TỰ Ý BẤM "ACCEPT ALL OURS" HOẶC "ACCEPT ALL THEIRS"</h4>
                        <p>Hành động ghi đè mù quáng toàn bộ code của người khác sẽ xóa mất công sức của đồng đội và làm sập ứng dụng. Khi gặp conflict trong quá trình rebase hoặc merge develop, bắt buộc thực hiện theo quy trình 5 bước:</p>
                    </div>
                </div>
                <ol style="margin-left: 20px; font-size: 13px; color: #334155; line-height: 1.6;">
                    <li><strong>Bước 1:</strong> Mở giao diện Git Resolve Conflicts trong Android Studio để định vị chính xác từng file và từng dòng bị conflict.</li>
                    <li><strong>Bước 2:</strong> Đối chiếu với <em>Ma Trận Quyền Quản Lý File (Mục 2)</em> để xác định ai là Owner của file bị conflict.</li>
                    <li><strong>Bước 3:</strong> <strong>Bắt buộc liên hệ trực tiếp với Owner của file đó</strong> (gọi điện, nhắn tin nhóm hoặc ngồi trực tiếp cùng nhau) để thảo luận xem đoạn code nào cần giữ lại.</li>
                    <li><strong>Bước 4:</strong> Ghép logic thủ công từng đoạn code với sự thống nhất của cả hai người.</li>
                    <li><strong>Bước 5:</strong> Sau khi hoàn tất merge, chạy lệnh <code>./gradlew assembleDebug</code> và chạy thử ứng dụng. Chỉ khi ứng dụng khởi động thành công và không có lỗi mới được phép commit hoàn tất merge.</li>
                </ol>
            </div>
        </div>
"""
