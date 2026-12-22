# UniFlow — đặc tả kế hoạch đã chốt

Tài liệu đầu vào cho Codex, không phải xác nhận đã triển khai. Android native Kotlin/Jetpack Compose; 5 phân hệ, mỗi phân hệ 5 nghiệp vụ. Dashboard, login, settings, notification và hạ tầng không tính riêng. Đối chiếu tên thành viên và ID cũ với repository, không suy đoán.

## TV1 — Kế hoạch
1. **Thời khóa biểu và xung đột:** lịch lặp có hiệu lực, ngoại lệ từng buổi, học bù/hủy/đổi phòng, phát hiện overlap, lịch ngày/tuần/tháng, OCR có review. Demo thêm cuộc họp trùng lớp và sửa riêng một buổi.
2. **Deadline và workload:** thời lượng còn lại, ưu tiên có giải thích, so sánh với giờ rảnh trước hạn, cảnh báo thiếu thời gian, biểu đồ tải, chuyển sang lập lịch. Demo 6 giờ việc nhưng chỉ 3 giờ rảnh.
3. **Time blocking:** tìm khoảng rảnh, chia phiên, heuristic theo hạn/ưu tiên, khóa/di chuyển, preview/xác nhận, lập lại lịch, báo việc không xếp được.
4. **Kết nối lịch ngoài:** Calendar Provider, Moodle ICS, Outlook qua lịch thiết bị hoặc Microsoft Graph OAuth nếu được cấp quyền; preview, chống trùng theo nguồn/ID, cập nhật/hủy, trạng thái sync, ngắt kết nối; một chiều, phân biệt import ICS và subscription. Không đọc dữ liệu riêng/token app khác.
5. **Lịch ngoài app và ghi nhanh:** chọn nội dung, nền/màu/bố cục, preview, wallpaper khóa dạng ảnh, widget home, ghi nhanh qua app/widget/notification action phù hợp rồi xác nhận thành deadline/sự kiện/nhắc việc. Không hứa ô nhập trên lock screen mọi máy; mở khóa khi cần, ẩn dữ liệu riêng. Kiểm thử thiết bị thực.

## TV2 — Học tập
6. **Workspace tài liệu app/web:** upload cùng tài khoản, môn/topic/tag, hash chống trùng, phiên bản, progress/retry, reader lưu vị trí, tải offline, phân biệt xóa cache/cloud, dung lượng. Web tĩnh tối giản chỉ hỗ trợ upload/quản lý cần thiết.
7. **Ghi chú liên kết nguồn:** môn/topic/file/trang, chưa hiểu/cần xem lại/đã rõ, mở đúng nguồn, tổng hợp và chuyển vào gói ôn.
8. **AI tutor và tự giải thích:** hỏi đáp theo tài liệu, nguồn/trang kiểm chứng được, người học tự trình bày cách giải, phản hồi đúng/thiếu/nhầm có căn cứ, sửa lại và lưu lịch sử; không giả chấm chính thức. UI reader/chat và đối chiếu câu trả lời.
9. **Kiểm tra và knowledge gap:** câu hỏi thủ công/AI có review, làm bài, lịch sử, lời giải, phân tích theo topic, phân biệt thiếu dữ liệu, luyện lại và chuyển lịch ôn TV1. Flashcard/spaced repetition chỉ phụ trợ.
10. **Gói ôn tập và chia sẻ:** chọn tài liệu/notes/quiz/thẻ, tổ chức, preview, quyền người/nhóm, snapshot phiên bản, nhận và tải offline, thu hồi truy cập tương lai; không chia sẻ lịch sử cá nhân mặc định hoặc hứa thu hồi bản tải.

## TV3 — Đồ án
11. **Phân tích đề và kế hoạch:** AI trích yêu cầu/tiêu chí, review, milestone/task/deliverable, truy vết nguồn, không tự phân công.
12. **Phân công và workload:** capacity cùng kỳ, effort còn lại, phụ thuộc task, cảnh báo quá tải/bị chặn, preview đổi người/hạn, lịch sử; không đánh giá đóng góp chỉ bằng số task.
13. **Kanban và nghiệm thu:** quyền chuyển trạng thái, nộp file/link có phiên bản, reviewer checklist, yêu cầu sửa/nộp lại/phê duyệt, Done sau nghiệm thu; liên kết deadline và minh chứng.
14. **Lịch họp:** chia sẻ free/busy có đồng ý, giao khoảng thời gian, phân biệt chưa rõ, bình chọn/xác nhận/đổi lịch, đồng bộ lịch cá nhân, link họp nhập tay.
15. **Biên bản và quyết định:** nhập nội dung họp, AI gợi ý quyết định/action items, review xác nhận, chuyển task có người/hạn, theo dõi quyết định thay thế/chưa thực hiện. Không bắt buộc ghi âm hay lấy âm thanh app khác.

## TV4 — Học vụ
16. **Phân tích điểm và mô phỏng GPA:** gộp hai nghiệp vụ cũ; trọng số, điểm thiếu khác 0, điểm cần đạt và khả thi, nhiều kịch bản, GPA kỳ/tích lũy/tối đa, học cải thiện theo quy chế, tách điểm thật/mô phỏng, tín chỉ GPA khác tín chỉ tích lũy. UI slider/bảng dự kiến/so sánh; chuyển mục tiêu học TV1.
17. **Nhập chương trình đào tạo:** SAF chọn CSV/PDF/ảnh; CSV offline theo schema, AI PDF/ảnh qua backend; draft mã môn/tên/tín chỉ/kỳ/khối/tiên quyết nếu có nguồn; validation trùng/thiếu/sai, review, phiên bản ngành/khóa, lưu nguồn. Không tự suy diễn quy chế.
18. **Degree audit:** đối chiếu môn bắt buộc/tự chọn/nhóm tín chỉ, không tính trùng, đạt/chưa đạt/chưa rõ, giải thích và việc còn thiếu. Đồ thị tiên quyết chỉ phụ trợ nếu có dữ liệu, kiểm tra chu trình; không khôi phục đăng ký học phần độc lập.
19. **Biên soạn báo cáo học tập:** chọn kỳ/nội dung, rà dữ liệu thiếu, chọn biểu đồ/nhận xét, preview/chỉnh/phân trang/lưu phiên bản, in và chia sẻ PDF A4; đánh dấu mô phỏng, không giả bảng điểm chính thức. Không chỉ nút export.
20. **Rèn luyện và minh chứng:** rubric/giới hạn, gắn hoạt động, CameraX/chọn ảnh, nén/preview/timestamp tùy chọn, kiểm tra thiếu điểm/minh chứng và cộng trùng, gợi ý hoạt động TV5; tách tự đánh giá/chính thức. Timestamp không chứng minh xác thực.

## TV5 — Phát triển
21. **CV–JD matching:** nhập CV/JD, review trích xuất, chuẩn hóa kỹ năng bắt buộc/ưu tiên, có minh chứng/tự khai/chưa tìm thấy/chưa rõ, ma trận/biểu đồ/giải thích điểm phù hợp, chuyển gap thành mục tiêu. Không phải xác suất tuyển dụng; rule-based.
22. **Roadmap kỹ năng:** chọn gap, template chỉnh được, giai đoạn/thứ tự/đầu ra, effort/hạn, chuyển TV1, minh chứng và đánh giá lại; tick xong không đồng nghĩa thành thạo.
23. **Cơ hội và eligibility:** nguồn trường/khoa ưu tiên 2–3 nguồn, API/RSS/HTML nhẹ được phép, nhập tay/link, chuẩn hóa/chống trùng/hết hạn, lọc, đối chiếu GPA/tín chỉ/rèn luyện/kỹ năng/chứng chỉ, đạt/chưa đạt/chưa rõ, URL và lastChecked. TopCV/ITviec cần PoC quyền truy cập; Facebook trước mắt share link/nội dung. Không vượt hạn chế.
24. **Application lifecycle:** checklist theo cơ hội, phiên bản CV/minh chứng, kiểm tra thiếu, chuẩn bị/đã nộp/phỏng vấn/kết quả, timeline, deadline/phỏng vấn sang TV1; không tự nộp.
25. **CV/portfolio minh chứng:** chọn sản phẩm nghiệm thu TV3, xác nhận đóng góp, gắn skill/evidence, template, chọn nội dung công khai, phiên bản theo vị trí, preview/kiểm tra thiếu/xuất, gắn application; private mặc định.

## Quyết định loại bỏ
Bỏ chuyên cần, study execution/weekly review, project risk độc lập, semester registration planner độc lập; gộp điểm và GPA; spaced repetition/flashcard, OCR, notification, export đơn lẻ là phụ trợ. Không chatbot chung, crawler không giới hạn, Buy Me a Coffee. Không thêm tính năng thứ 26.

## Hạ tầng và bảo mật
Firebase Auth + Firestore Spark; Supabase Storage Free private lưu bytes; Firestore metadata (owner, object path, MIME, size, hash, version, status, references); Supabase Edge Functions backend AI/quyền/chia sẻ/nguồn; Supabase Cron tác vụ nhỏ; Gemini Developer API free tier; Firebase Hosting tĩnh; cache Android riêng. Không Blaze, không billing/deploy trong nhiệm vụ tài liệu. APK gọi cloud HTTPS không cần PC bật; quota/pause/network có thể làm gián đoạn, không bảo đảm miễn phí vô hạn. Kiểm chứng quota, model và điều khoản chính thức khi triển khai; không bịa số. Không dùng Firebase Functions triển khai trên Spark. Emulator chỉ dev.

Firebase JWT phải xác minh issuer/audience/signature/expiry; PoC tích hợp Firebase Auth với Supabase, mapping uid và claims/RLS nếu cần; nếu dùng backend trung gian phải kiểm quyền trước mọi thao tác. Firestore rules không tự áp dụng cho Storage. Secret/service role/Gemini key chỉ server; không đưa service account JSON vào APK/web/repo. Signed URL ngắn hạn, không lưu như URL vĩnh viễn; revoke không thu hồi file tải hoặc URL chưa hết hạn. Upload pending→ready/failed, retry idempotent, cleanup orphan, không giả transaction xuyên dịch vụ. Giới hạn MIME/size/quota, quyền cá nhân/nhóm, xóa/cache riêng, không public bucket. Web và app cùng identity/contract.

API đề xuất (tên chưa chốt): upload intent/finalize, download authorization, share/revoke, AI extract/tutor/quiz/assignment/minutes, opportunity refresh/list. Mỗi API mô tả auth, request/response, lỗi 401/403/429/timeout, validation, idempotency, rate limit, retry; không triển khai lúc này. AI chỉ TV2/3/4; review bắt buộc, giới hạn trang/token, nguồn, fallback nhập tay, không gửi CV/điểm thật nhạy cảm lên free tier khi chưa kiểm điều khoản. Cron adapter nguồn, chống trùng, lastChecked, backoff; đề xuất 1–2 lần/ngày, không cam kết nguồn chưa PoC.

## Thư viện và API Android — đề xuất cần đối chiếu dependency hiện có
| Nhóm | Công cụ ứng viên | Lý do và phần nhóm tự làm |
|---|---|---|
| UI | Compose Material3, Navigation Compose | component/navigation; nhóm thiết kế flow, state và interaction |
| State/async | ViewModel, Coroutines, Flow | lifecycle, IO; nhóm xử lý state, retry và domain |
| Network | Retrofit/OkHttp hoặc Ktor (chọn stack hiện có), kotlinx.serialization | HTTP/JSON; nhóm viết contract, auth, mapping, lỗi |
| Cloud | Firebase SDK, Supabase SDK hoặc REST | auth/database/storage; nhóm viết quyền, repository, sync |
| Offline | Room nếu cần dữ liệu có cấu trúc, DataStore cho settings, app-private files | tránh hai nguồn chuẩn; nhóm quản lý cache/conflict |
| Background | WorkManager, NotificationCompat, channels | công việc trì hoãn được, không bảo đảm đúng phút; quyền Android 13+, deep link |
| Lịch ngoài | CalendarContract, SAF, parser ICS như ical4j nếu tương thích, MSAL/Graph | quyền lịch, OAuth consent; nhóm viết dedup/update/mapping; Moodle feed nếu trường bật |
| Widget/lock | Glance/AppWidget, WallpaperManager, Bitmap/Canvas | render wallpaper, widget; nhóm thiết kế preview/quick capture; không dùng overlay/accessibility để lách khóa |
| File | SAF/OpenDocument, FileProvider, Sharesheet | chọn/chia sẻ file có quyền, không xin all-files access |
| PDF | PdfRenderer hoặc viewer phù hợp, PdfDocument/PrintedPdfDocument, PrintManager | render/in; nhóm làm pagination, report builder, source anchors |
| Camera/OCR | CameraX, ML Kit Text Recognition nếu cần | camera/OCR; nhóm validation, crop/nén và review |
| Chart | Compose Canvas hoặc Vico nếu tương thích | render; nhóm tính số liệu, scenario, accessibility |
| Test | JUnit, coroutine test, Compose UI test | nhóm viết case nghiệp vụ/quyền/tích hợp |

Không mặc định thêm tất cả thư viện. Kiểm tra Gradle/version catalog, minSdk, license, maintenance, kích thước APK, offline, chi phí, compatibility; ghi đã dùng/đề xuất/cần PoC, lý do không tự viết và phần nhóm tự viết. Không sửa dependency. Thuật toán nhóm tự làm: interval overlap/intersection, scheduling heuristic, priority, GPA, degree audit, skill matching, eligibility, dependency validation. Không tự viết crypto/OAuth/PDF engine.

## Liên thông và UI
Course/Semester dùng chung; điểm rủi ro→kế hoạch/tài liệu; quiz gap→lịch ôn; task→deadline; free/busy→meeting→minutes→task; accepted contribution→portfolio→CV–JD; GPA/conduct/skills→eligibility; opportunity→hoạt động rèn luyện; application/interview→calendar. Mỗi contract ghi owner/source of truth, ID, read/write quyền, update/delete/retry/dedup và test. Không tạo ID song song.
Navigation: Kế hoạch / Học tập / Đồ án / Học vụ / Phát triển. Dashboard tổng hợp không tính core. Tiếng Việt, mobile-first, không mã F/P0 trên UI. Design system chung (token màu semantic, typography, spacing, radius, icon, app bar, sheet, form, chart, dark mode), touch target phù hợp, không chỉ màu, loading/empty/error/offline/permission/success. Calendar/time grid, reader, quiz, Kanban, GPA simulator, degree audit, matrix, pipeline phù hợp nghiệp vụ; không đồng loạt list+Add.

## Nghiệm thu và triển khai
Mỗi feature phải có nhu cầu/user story, actor, input/output, flow, rules, edge cases, màn hình tương tác, persistence, quyền, contract, MVP/non-goals, reuse có căn cứ, acceptance Given/When/Then và demo. Không coi mock là hoàn thành. Test logic và tích hợp. Phỏng vấn 8–12 sinh viên là đề xuất kiểm chứng nhu cầu, chưa thực hiện.
Thứ tự: đặc tả → PoC → design system/wireframe → contract → luồng liên thông → 25 nghiệp vụ → test/polish/demo. PoC: Firebase→private Storage hai tài khoản, share/revoke, AI quota, Moodle/Outlook nguồn thật, một nguồn cơ hội, wallpaper/widget thiết bị thật, web upload. Không đánh dấu thành công trước test. Không tự đặt deadline.

Các thành viên có thể đề xuất phương án nghiệp vụ, UI/UX hoặc kỹ thuật tốt hơn với trưởng nhóm để xem xét bổ sung và điều chỉnh. Đề xuất cần nêu nhu cầu, lợi ích, phạm vi, tính khả thi và ảnh hưởng dữ liệu, tiến độ, phân hệ. Thay đổi đã thống nhất phải cập nhật kế hoạch và contract chung; không tự đổi phạm vi.
