package vn.hcmus.uniflow.feature.learning.data.datasource.local.mock

import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.Semester

data class MockNoteRecord(
    val noteId: String,
    val ownerUid: String,
    val courseId: String,
)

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

    val notes: List<MockNoteRecord> = listOf(
        MockNoteRecord("note_001", MockSession.DEFAULT_UID, "course_csc13009"),
        MockNoteRecord("note_002", MockSession.DEFAULT_UID, "course_csc13009"),
        MockNoteRecord("note_003", MockSession.DEFAULT_UID, "course_csc13009"),
        MockNoteRecord("note_004", MockSession.DEFAULT_UID, "course_csc13009"),
        MockNoteRecord("note_005", MockSession.OTHER_UID, "course_csc13009"),
        MockNoteRecord("note_006", MockSession.DEFAULT_UID, "course_csc13002"),
        MockNoteRecord("note_007", MockSession.DEFAULT_UID, "course_csc13002"),
        MockNoteRecord("note_008", MockSession.DEFAULT_UID, "course_csc10008"),
    )

    val quizProgress: List<MockQuizProgressRecord> = listOf(
        MockQuizProgressRecord(MockSession.DEFAULT_UID, "course_csc13009", completedQuestions = 8, totalQuestions = 10),
        MockQuizProgressRecord(MockSession.DEFAULT_UID, "course_csc13002", completedQuestions = 3, totalQuestions = 6),
        // totalQuestions = 0 verifies no divide-by-zero -> returns null ("Chưa có")
        MockQuizProgressRecord(MockSession.DEFAULT_UID, "course_csc10008", completedQuestions = 0, totalQuestions = 0),
    )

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
