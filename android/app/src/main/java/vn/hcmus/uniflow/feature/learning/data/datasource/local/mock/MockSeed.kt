package vn.hcmus.uniflow.feature.learning.data.datasource.local.mock

import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryType
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet
import vn.hcmus.uniflow.feature.learning.domain.model.Semester
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState

data class MockQuizProgressRecord(
    val ownerUid: String,
    val courseId: String,
    val completedQuestions: Int,
    val totalQuestions: Int,
)

object MockSeed {
    private const val BASE_TIME_MS = 1_764_000_000_000L
    private const val DAY_MS = 86_400_000L

    val semesters: List<Semester> = listOf(
        Semester(semesterId = "sem_2025_2026_1", name = "HK1 2025-2026"),
        Semester(semesterId = "sem_2025_2026_2", name = "HK2 2025-2026"),
    )

    val courses: List<CourseItem> = listOf(
        CourseItem(
            courseId = "course_csc13009",
            semesterId = "sem_2025_2026_1",
            code = "CSC13009",
            title = "Phát triển ứng dụng di động",
        ),
        CourseItem(
            courseId = "course_csc13002",
            semesterId = "sem_2025_2026_1",
            code = "CSC13002",
            title = "Nhập môn công nghệ phần mềm",
        ),
        CourseItem(
            courseId = "course_csc14003",
            semesterId = "sem_2025_2026_1",
            code = "CSC14003",
            title = "Cơ sở trí tuệ nhân tạo",
        ),
        CourseItem(
            courseId = "course_csc10008",
            semesterId = "sem_2025_2026_1",
            code = "CSC10008",
            title = "Mạng máy tính",
        ),
    )

    fun findCourseById(courseId: String): CourseItem? =
        courses.firstOrNull { it.courseId == courseId }

    val documents: List<DocumentItem> = listOf(
        // course_csc13009: 5 READY for An + non-READY (PENDING/FAILED/DELETING) + 1 READY of OTHER_UID
        seedDoc(
            id = "doc_001",
            courseId = "course_csc13009",
            fileName = "Chuong_01_Jetpack_Compose.pdf",
            mimeType = "application/pdf",
            sizeBytes = 2_450_000L,
            status = DocumentStatus.READY,
            dayOffset = 1,
        ),
        seedDoc(
            id = "doc_002",
            courseId = "course_csc13009",
            fileName = "So_do_Navigation_Flow.png",
            mimeType = "image/png",
            sizeBytes = 640_500L,
            status = DocumentStatus.READY,
            dayOffset = 3,
        ),
        seedDoc(
            id = "doc_003",
            courseId = "course_csc13009",
            fileName = "Ghi_chu_StateFlow_Coroutines.txt",
            mimeType = "text/plain",
            sizeBytes = 18_400L,
            status = DocumentStatus.READY,
            dayOffset = 5,
        ),
        seedDoc(
            id = "doc_004",
            courseId = "course_csc13009",
            fileName = "De_cuong_Do_an_Nhom08.docx",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            sizeBytes = 1_120_000L,
            status = DocumentStatus.READY,
            dayOffset = 6,
        ),
        seedDoc(
            id = "doc_005",
            courseId = "course_csc13009",
            fileName = "Bai_tap_Thuc_hanh_Tuan04.pdf",
            mimeType = "application/pdf",
            sizeBytes = 3_980_000L,
            status = DocumentStatus.READY,
            dayOffset = 8,
        ),
        seedDoc(
            id = "doc_101",
            courseId = "course_csc13009",
            fileName = "Upload_Dang_Cho.pdf",
            mimeType = "application/pdf",
            sizeBytes = 500_000L,
            status = DocumentStatus.PENDING,
            dayOffset = 9,
        ),
        seedDoc(
            id = "doc_102",
            courseId = "course_csc13009",
            fileName = "Upload_Bi_Loi.pdf",
            mimeType = "application/pdf",
            sizeBytes = 420_000L,
            status = DocumentStatus.FAILED,
            dayOffset = 9,
        ),
        seedDoc(
            id = "doc_103",
            courseId = "course_csc13009",
            fileName = "Tai_lieu_Dang_Xoa.txt",
            mimeType = "text/plain",
            sizeBytes = 4_096L,
            status = DocumentStatus.DELETING,
            dayOffset = 9,
        ),
        seedDoc(
            id = "doc_104",
            ownerUid = MockSession.OTHER_UID,
            courseId = "course_csc13009",
            fileName = "Tai_lieu_Nguoi_Khac.pdf",
            mimeType = "application/pdf",
            sizeBytes = 890_000L,
            status = DocumentStatus.READY,
            dayOffset = 7,
        ),

        // course_csc13002: 4 READY for An + 1 PENDING
        seedDoc(
            id = "doc_008",
            courseId = "course_csc13002",
            fileName = "Clean_Architecture_Slide.pdf",
            mimeType = "application/pdf",
            sizeBytes = 4_200_000L,
            status = DocumentStatus.READY,
            dayOffset = 2,
        ),
        seedDoc(
            id = "doc_009",
            courseId = "course_csc13002",
            fileName = "UseCase_Diagram_Sprint1.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 920_000L,
            status = DocumentStatus.READY,
            dayOffset = 4,
        ),
        seedDoc(
            id = "doc_010",
            courseId = "course_csc13002",
            fileName = "Checklist_Review_PR.txt",
            mimeType = "text/plain",
            sizeBytes = 12_300L,
            status = DocumentStatus.READY,
            dayOffset = 6,
        ),
        seedDoc(
            id = "doc_011",
            courseId = "course_csc13002",
            fileName = "Bao_cao_Giua_ky_SE.pptx",
            mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            sizeBytes = 5_400_000L,
            status = DocumentStatus.READY,
            dayOffset = 7,
        ),
        seedDoc(
            id = "doc_201",
            courseId = "course_csc13002",
            fileName = "Ban_nhap_Dang_Tai.pdf",
            mimeType = "application/pdf",
            sizeBytes = 310_000L,
            status = DocumentStatus.PENDING,
            dayOffset = 8,
        ),

        // course_csc14003: 3 READY for An + 1 FAILED
        seedDoc(
            id = "doc_012",
            courseId = "course_csc14003",
            fileName = "Thuat_toan_A_Star_va_Heuristic.pdf",
            mimeType = "application/pdf",
            sizeBytes = 1_850_000L,
            status = DocumentStatus.READY,
            dayOffset = 1,
        ),
        seedDoc(
            id = "doc_013",
            courseId = "course_csc14003",
            fileName = "Bang_gia_tri_Minimax.png",
            mimeType = "image/png",
            sizeBytes = 512_000L,
            status = DocumentStatus.READY,
            dayOffset = 3,
        ),
        seedDoc(
            id = "doc_014",
            courseId = "course_csc14003",
            fileName = "Du_lieu_Mau_Bayes.csv",
            mimeType = "text/csv",
            sizeBytes = 42_500L,
            status = DocumentStatus.READY,
            dayOffset = 5,
        ),
        seedDoc(
            id = "doc_301",
            courseId = "course_csc14003",
            fileName = "Loi_Tai_Len_AI.pdf",
            mimeType = "application/pdf",
            sizeBytes = 256_000L,
            status = DocumentStatus.FAILED,
            dayOffset = 6,
        ),

        // course_csc10008: 0 READY for An (only FAILED & DELETING to verify Empty state)
        seedDoc(
            id = "doc_401",
            courseId = "course_csc10008",
            fileName = "Slide_TCP_IP_Loi.pdf",
            mimeType = "application/pdf",
            sizeBytes = 750_000L,
            status = DocumentStatus.FAILED,
            dayOffset = 2,
        ),
        seedDoc(
            id = "doc_402",
            courseId = "course_csc10008",
            fileName = "Wireshark_Log_Dang_Xoa.txt",
            mimeType = "text/plain",
            sizeBytes = 15_000L,
            status = DocumentStatus.DELETING,
            dayOffset = 3,
        ),
    )

    val notes: List<NoteItem> = listOf(
        seedNote(
            id = "note_001",
            courseId = "course_csc13009",
            documentId = "doc_001",
            title = "Tổng hợp Jetpack Compose & StateFlow",
            content = """
                # Jetpack Compose Cơ bản
                ## Quy tắc UDF
                - UI chỉ nhận **UiState** và gửi **UiEvent** lên *ViewModel*.
                - Dùng `collectAsStateWithLifecycle()` để an toàn vòng đời.
                1. Loading (shimmer)
                2. Success
                3. Empty / Error

                ```kotlin
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                ```
            """.trimIndent(),
            dayOffset = 8,
        ),
        seedNote(
            id = "note_002",
            courseId = "course_csc13009",
            documentId = "doc_002",
            title = "Luồng điều hướng giữa 2.1, 2.2 và Viewer",
            content = """
                ## Navigation Flow
                - Từ **My Courses** chạm thẻ môn sang `learning/courses/{courseId}/documents`.
                - Từ **Document Library** mở Viewer qua `learning/documents/{documentId}`.
                - Luôn truyền *courseId* làm khóa chính, không dùng tên môn.
            """.trimIndent(),
            dayOffset = 6,
        ),
        seedNote(
            id = "note_003",
            courseId = "course_csc13009",
            documentId = null,
            title = "Checklist ôn tập Coroutines & Mutex",
            content = """
                ### Ghi chú tự do
                - Offload đọc ghi file sang `Dispatchers.IO`.
                - Dùng `Mutex` bảo vệ **PdfRenderer** vì chỉ mở 1 trang mỗi lúc.
                - Không dùng `runTest` khi chưa có `kotlinx-coroutines-test`.
            """.trimIndent(),
            dayOffset = 4,
        ),
        seedNote(
            id = "note_004",
            courseId = "course_csc13009",
            documentId = "doc_003",
            title = "Ghi chú vòng đời Cache & FileProvider",
            content = """
                - File tải về lưu tại `cacheDir/documents/<documentId>/`.
                - Giữ trang hiện tại và mức zoom trong **SavedStateHandle**.
            """.trimIndent(),
            dayOffset = 2,
        ),
        seedNote(
            id = "note_005",
            ownerUid = MockSession.OTHER_UID,
            courseId = "course_csc13009",
            documentId = "doc_104",
            title = "Ghi chú riêng tư của user khác",
            content = "Nội dung này không bao giờ được hiển thị cho mock_uid_an.",
            dayOffset = 9,
        ),
        seedNote(
            id = "note_006",
            courseId = "course_csc13002",
            documentId = "doc_008",
            title = "Nguyên tắc Clean Architecture",
            content = """
                ## 3 tầng chính
                1. **Domain**: model thuần, interface repository, use case.
                2. **Data**: Fake / Remote data source.
                3. **UI**: Composable stateless + ViewModel.
            """.trimIndent(),
            dayOffset = 5,
        ),
        seedNote(
            id = "note_007",
            courseId = "course_csc13002",
            documentId = null,
            title = "Quy trình review Pull Request nhóm",
            content = "- Tạo nhánh nhỏ theo feature.\n- Chạy `./gradlew assembleDebug testDebugUnitTest` trước khi mở PR.",
            dayOffset = 3,
        ),
        seedNote(
            id = "note_008",
            courseId = "course_csc10008",
            documentId = "doc_401",
            title = "Tóm tắt tầng Giao vận TCP/UDP",
            content = """
                ## So sánh nhanh
                - **TCP**: hướng kết nối, đảm bảo thứ tự và tin cậy.
                - **UDP**: không kết nối, độ trễ thấp.
            """.trimIndent(),
            dayOffset = 4,
        ),
    )

    val quizProgress: List<MockQuizProgressRecord> = listOf(
        MockQuizProgressRecord(MockSession.DEFAULT_UID, "course_csc13009", completedQuestions = 8, totalQuestions = 10),
        MockQuizProgressRecord(MockSession.DEFAULT_UID, "course_csc13002", completedQuestions = 3, totalQuestions = 6),
        // totalQuestions = 0 verifies no divide-by-zero -> returns null ("Chưa có")
        MockQuizProgressRecord(MockSession.DEFAULT_UID, "course_csc10008", completedQuestions = 0, totalQuestions = 0),
    )

    val flashcardSets: List<FlashcardSet> = listOf(
        FlashcardSet(
            setId = "fc_set_001",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            documentId = "doc_001",
            title = "Jetpack Compose & UDF",
            cards = listOf(
                FlashcardItem(
                    cardId = "fc_001_1",
                    front = "UDF (Unidirectional Data Flow) trong Compose là gì?",
                    back = "State chảy xuống UI, Event chảy ngược lên ViewModel để cập nhật State.",
                    status = FlashcardStatus.KNOWN,
                ),
                FlashcardItem(
                    cardId = "fc_001_2",
                    front = "Vì sao nên dùng collectAsStateWithLifecycle() thay vì collectAsState()?",
                    back = "Tự động dừng thu thập Flow khi UI vào background, tiết kiệm tài nguyên và tránh rò rỉ.",
                    status = FlashcardStatus.KNOWN,
                ),
                FlashcardItem(
                    cardId = "fc_001_3",
                    front = "SavedStateHandle dùng để làm gì trong ViewModel?",
                    back = "Giữ lại dữ liệu nhẹ (draft, trang hiện tại) khi xoay màn hình hoặc bị process death.",
                    status = FlashcardStatus.REVIEW,
                ),
                FlashcardItem(
                    cardId = "fc_001_4",
                    front = "LaunchedEffect khác gì với SideEffect?",
                    back = "LaunchedEffect chạy coroutine khi key đổi; SideEffect chạy đồng bộ sau mỗi lần recomposition thành công.",
                    status = FlashcardStatus.NEW,
                ),
            ),
            createdAt = BASE_TIME_MS + 4 * DAY_MS,
            updatedAt = BASE_TIME_MS + 7 * DAY_MS,
        ),
        FlashcardSet(
            setId = "fc_set_002",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            documentId = "doc_002",
            title = "Coroutines & Lưu trữ tệp",
            cards = listOf(
                FlashcardItem(
                    cardId = "fc_002_1",
                    front = "Dispatcher nào nên dùng cho đọc/ghi file và render PDF?",
                    back = "Dispatchers.IO để không chặn Main Thread.",
                    status = FlashcardStatus.KNOWN,
                ),
                FlashcardItem(
                    cardId = "fc_002_2",
                    front = "Giới hạn quan trọng của Android PdfRenderer là gì?",
                    back = "Chỉ mở được một PdfRenderer.Page tại một thời điểm và cần đồng bộ bằng Mutex.",
                    status = FlashcardStatus.REVIEW,
                ),
                FlashcardItem(
                    cardId = "fc_002_3",
                    front = "Chọn file trên Android nên dùng cơ chế nào?",
                    back = "Storage Access Framework (SAF / OpenDocument) để không cần xin quyền đọc toàn bộ bộ nhớ.",
                    status = FlashcardStatus.NEW,
                ),
            ),
            createdAt = BASE_TIME_MS + 3 * DAY_MS,
            updatedAt = BASE_TIME_MS + 6 * DAY_MS,
        ),
        FlashcardSet(
            setId = "fc_set_other",
            ownerUid = MockSession.OTHER_UID,
            courseId = "course_csc13009",
            documentId = null,
            title = "Bộ thẻ riêng tư của user khác",
            cards = listOf(
                FlashcardItem(
                    cardId = "fc_other_1",
                    front = "Mặt trước riêng tư",
                    back = "Không được hiển thị cho mock_uid_an",
                ),
            ),
            createdAt = BASE_TIME_MS + 5 * DAY_MS,
            updatedAt = BASE_TIME_MS + 5 * DAY_MS,
        ),
        FlashcardSet(
            setId = "fc_set_003",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13002",
            documentId = "doc_008",
            title = "Clean Architecture cơ bản",
            cards = listOf(
                FlashcardItem(
                    cardId = "fc_003_1",
                    front = "Tầng Domain phụ thuộc vào tầng nào?",
                    back = "Không phụ thuộc vào UI hay Data/Framework; chỉ chứa model thuần, interface và use case.",
                    status = FlashcardStatus.KNOWN,
                ),
                FlashcardItem(
                    cardId = "fc_003_2",
                    front = "Lợi ích của Contract Test dạng abstract class là gì?",
                    back = "Đảm bảo bản Fake và bản Firebase/Remote tuân thủ cùng một hành vi nghiệp vụ.",
                    status = FlashcardStatus.NEW,
                ),
            ),
            createdAt = BASE_TIME_MS + 2 * DAY_MS,
            updatedAt = BASE_TIME_MS + 5 * DAY_MS,
        ),
    )

    val quizSets: List<QuizSet> = listOf(
        QuizSet(
            quizId = "quiz_001",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            documentId = "doc_001",
            title = "Ôn tập Jetpack Compose & StateFlow",
            questions = listOf(
                QuizQuestion(
                    questionId = "q_001_1",
                    type = QuizQuestionType.MCQ,
                    question = "Trong kiến trúc UDF của UniFlow, Composable nên tương tác với dữ liệu như thế nào?",
                    options = listOf(
                        "Nhận UiState bất biến và gửi UiEvent lên ViewModel",
                        "Gọi trực tiếp Repository trong Composable",
                        "Lưu toàn bộ dữ liệu trong biến static global",
                        "Cập nhật trực tiếp MutableStateFlow từ UI",
                    ),
                    correctAnswer = "Nhận UiState bất biến và gửi UiEvent lên ViewModel",
                    explanation = "UDF yêu cầu UI chỉ hiển thị UiState và đẩy UiEvent lên ViewModel xử lý.",
                    topic = "UDF & Kiến trúc",
                    sourceRef = "Slide Chương 1 - Trang 12",
                ),
                QuizQuestion(
                    questionId = "q_001_2",
                    type = QuizQuestionType.TRUE_FALSE,
                    question = "PdfRenderer cho phép mở đồng thời nhiều trang để render song song mà không cần đồng bộ.",
                    options = listOf("Đúng", "Sai"),
                    correctAnswer = "Sai",
                    explanation = "Android PdfRenderer chỉ cho phép mở 1 trang tại một thời điểm; mở đồng thời sẽ ném IllegalStateException.",
                    topic = "Document Viewer",
                    sourceRef = "Android Docs - PdfRenderer",
                ),
                QuizQuestion(
                    questionId = "q_001_3",
                    type = QuizQuestionType.MCQ,
                    question = "Hàm nào giúp thu thập StateFlow an toàn theo vòng đời Activity/Fragment trong Compose?",
                    options = listOf(
                        "collectAsStateWithLifecycle()",
                        "runBlocking()",
                        "rememberCoroutineScope()",
                        "launchIn(GlobalScope)",
                    ),
                    correctAnswer = "collectAsStateWithLifecycle()",
                    explanation = "collectAsStateWithLifecycle() tự dừng collect khi lifecycle xuống dưới STARTED.",
                    topic = "Jetpack Compose",
                ),
                QuizQuestion(
                    questionId = "q_001_4",
                    type = QuizQuestionType.TRUE_FALSE,
                    question = "Thư viện tài liệu chính chỉ nên hiển thị các tài liệu có trạng thái READY.",
                    options = listOf("Đúng", "Sai"),
                    correctAnswer = "Đúng",
                    explanation = "Các trạng thái PENDING, FAILED, DELETING không hiển thị trong danh sách tài liệu chính.",
                    topic = "Quản lý tài liệu",
                ),
            ),
            createdAt = BASE_TIME_MS + 4 * DAY_MS,
            updatedAt = BASE_TIME_MS + 7 * DAY_MS,
        ),
        QuizSet(
            quizId = "quiz_002",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            documentId = "doc_002",
            title = "Navigation & Offline Notes",
            questions = listOf(
                QuizQuestion(
                    questionId = "q_002_1",
                    type = QuizQuestionType.MCQ,
                    question = "Khi truyền môn học qua Navigation route, nên dùng khóa nào?",
                    options = listOf(
                        "courseId ổn định",
                        "Tên môn học tiếng Việt",
                        "Chỉ số vị trí trong danh sách",
                    ),
                    correctAnswer = "courseId ổn định",
                    explanation = "Luôn dùng courseId làm khóa chính vì tên môn có thể thay đổi hoặc trùng.",
                    topic = "Navigation",
                ),
                QuizQuestion(
                    questionId = "q_002_2",
                    type = QuizQuestionType.TRUE_FALSE,
                    question = "Khi đang ngoại tuyến, ghi chú tạo mới cần hiển thị trạng thái chờ đồng bộ (PENDING_SYNC).",
                    options = listOf("Đúng", "Sai"),
                    correctAnswer = "Đúng",
                    explanation = "UI phải phân biệt rõ giữa PENDING_SYNC và CONFIRMED cho người dùng.",
                    topic = "Smart Notes",
                ),
            ),
            createdAt = BASE_TIME_MS + 5 * DAY_MS,
            updatedAt = BASE_TIME_MS + 6 * DAY_MS,
        ),
        QuizSet(
            quizId = "quiz_other",
            ownerUid = MockSession.OTHER_UID,
            courseId = "course_csc13009",
            documentId = null,
            title = "Quiz riêng tư của user khác",
            questions = listOf(
                QuizQuestion(
                    questionId = "q_other_1",
                    type = QuizQuestionType.TRUE_FALSE,
                    question = "Câu hỏi riêng tư",
                    options = listOf("Đúng", "Sai"),
                    correctAnswer = "Đúng",
                    explanation = "Không hiển thị cho user khác.",
                    topic = "Riêng tư",
                ),
            ),
            createdAt = BASE_TIME_MS + 5 * DAY_MS,
            updatedAt = BASE_TIME_MS + 5 * DAY_MS,
        ),
        QuizSet(
            quizId = "quiz_003",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13002",
            documentId = "doc_008",
            title = "Kiểm tra Clean Architecture",
            questions = listOf(
                QuizQuestion(
                    questionId = "q_003_1",
                    type = QuizQuestionType.TRUE_FALSE,
                    question = "Tầng Domain trong Clean Architecture không nên import trực tiếp SDK Firebase.",
                    options = listOf("Đúng", "Sai"),
                    correctAnswer = "Đúng",
                    explanation = "Domain chỉ giữ model thuần và interface repository để dễ test và thay thế nguồn dữ liệu.",
                    topic = "Clean Architecture",
                ),
                QuizQuestion(
                    questionId = "q_003_2",
                    type = QuizQuestionType.MCQ,
                    question = "Mục đích của idempotency theo requestId khi lưu lịch sử là gì?",
                    options = listOf(
                        "Tránh ghi trùng bản ghi khi client retry cùng một yêu cầu",
                        "Tăng tốc độ render giao diện Compose",
                        "Mã hóa mật khẩu người dùng",
                    ),
                    correctAnswer = "Tránh ghi trùng bản ghi khi client retry cùng một yêu cầu",
                    explanation = "Cùng một requestId gửi lặp lại sẽ chỉ tạo duy nhất 1 bản ghi.",
                    topic = "Thiết kế hệ thống",
                ),
            ),
            createdAt = BASE_TIME_MS + 3 * DAY_MS,
            updatedAt = BASE_TIME_MS + 5 * DAY_MS,
        ),
    )

    val quizAttempts: List<QuizAttempt> = listOf(
        QuizAttempt(
            attemptId = "attempt_seed_001",
            requestId = "req_seed_quiz_001",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            quizId = "quiz_001",
            quizTitle = "Ôn tập Jetpack Compose & StateFlow",
            answers = mapOf(
                "q_001_1" to "Nhận UiState bất biến và gửi UiEvent lên ViewModel",
                "q_001_2" to "Sai",
                "q_001_3" to "collectAsStateWithLifecycle()",
                "q_001_4" to "Sai",
            ),
            correctCount = 4,
            wrongCount = 1,
            unansweredCount = 0,
            totalQuestions = 5,
            scorePercent = 80,
            durationSeconds = 95L,
            completedAt = BASE_TIME_MS + 7 * DAY_MS,
        ),
        QuizAttempt(
            attemptId = "attempt_seed_002",
            requestId = "req_seed_quiz_002",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13002",
            quizId = "quiz_003",
            quizTitle = "Kiểm tra Clean Architecture",
            answers = mapOf(
                "q_003_1" to "Đúng",
                "q_003_2" to "Tăng tốc độ render giao diện Compose",
            ),
            correctCount = 1,
            wrongCount = 1,
            unansweredCount = 0,
            totalQuestions = 2,
            scorePercent = 50,
            durationSeconds = 42L,
            completedAt = BASE_TIME_MS + 5 * DAY_MS,
        ),
        QuizAttempt(
            attemptId = "attempt_seed_other",
            requestId = "req_seed_other",
            ownerUid = MockSession.OTHER_UID,
            courseId = "course_csc13009",
            quizId = "quiz_other",
            quizTitle = "Quiz riêng tư của user khác",
            answers = mapOf("q_other_1" to "Đúng"),
            correctCount = 1,
            wrongCount = 0,
            unansweredCount = 0,
            totalQuestions = 1,
            scorePercent = 100,
            durationSeconds = 12L,
            completedAt = BASE_TIME_MS + 8 * DAY_MS,
        ),
    )

    val learningHistory: List<LearningHistoryEntry> = listOf(
        LearningHistoryEntry(
            entryId = "hist_001",
            requestId = "req_seed_quiz_001",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            type = LearningHistoryType.QUIZ_COMPLETED,
            title = "Hoàn thành quiz: Ôn tập Jetpack Compose & StateFlow",
            summary = "Đúng 4/5 câu (80%) trong 01:35",
            scorePercent = 80,
            createdAt = BASE_TIME_MS + 7 * DAY_MS,
        ),
        LearningHistoryEntry(
            entryId = "hist_002",
            requestId = "req_seed_note_001",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            type = LearningHistoryType.NOTE_CREATED,
            title = "Tạo ghi chú: Tổng hợp Jetpack Compose & StateFlow",
            summary = "Liên kết tài liệu doc_001",
            scorePercent = null,
            createdAt = BASE_TIME_MS + 8 * DAY_MS,
        ),
        LearningHistoryEntry(
            entryId = "hist_003",
            requestId = "req_seed_fc_001",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            type = LearningHistoryType.FLASHCARD_REVIEWED,
            title = "Ôn tập bộ thẻ: Jetpack Compose & UDF",
            summary = "Đã nhớ 2/4 thẻ",
            scorePercent = 50,
            createdAt = BASE_TIME_MS + 6 * DAY_MS,
        ),
        LearningHistoryEntry(
            entryId = "hist_004",
            requestId = "req_seed_quiz_002",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13002",
            type = LearningHistoryType.QUIZ_COMPLETED,
            title = "Hoàn thành quiz: Kiểm tra Clean Architecture",
            summary = "Đúng 1/2 câu (50%) trong 00:42",
            scorePercent = 50,
            createdAt = BASE_TIME_MS + 5 * DAY_MS,
        ),
        LearningHistoryEntry(
            entryId = "hist_other",
            requestId = "req_seed_hist_other",
            ownerUid = MockSession.OTHER_UID,
            courseId = "course_csc13009",
            type = LearningHistoryType.QUIZ_COMPLETED,
            title = "Lịch sử riêng tư của user khác",
            summary = "Không hiển thị cho mock_uid_an",
            scorePercent = 100,
            createdAt = BASE_TIME_MS + 9 * DAY_MS,
        ),
    )

    private fun seedNote(
        id: String,
        courseId: String,
        documentId: String?,
        title: String,
        content: String,
        dayOffset: Int,
        ownerUid: String = MockSession.DEFAULT_UID,
    ): NoteItem {
        val timestamp = BASE_TIME_MS + dayOffset * DAY_MS
        return NoteItem(
            noteId = id,
            ownerUid = ownerUid,
            courseId = courseId,
            documentId = documentId,
            title = title,
            content = content,
            syncState = SyncState.CONFIRMED,
            createdAt = timestamp,
            updatedAt = timestamp,
            version = 1,
        )
    }

    private fun seedDoc(
        id: String,
        courseId: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        status: DocumentStatus,
        dayOffset: Int,
        ownerUid: String = MockSession.DEFAULT_UID,
    ): DocumentItem {
        val ext = fileName.substringAfterLast('.', "bin")
        val timestamp = BASE_TIME_MS + dayOffset * DAY_MS
        return DocumentItem(
            documentId = id,
            ownerUid = ownerUid,
            courseId = courseId,
            fileName = fileName,
            storagePath = "users/$ownerUid/documents/$id/original.$ext",
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            status = status,
            createdAt = timestamp,
            updatedAt = timestamp,
        )
    }
}
