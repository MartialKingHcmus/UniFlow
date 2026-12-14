package vn.hcmus.uniflow.feature.learning.data.datasource.local.mock

import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.Semester

enum class MockDocumentStatus {
    PENDING,
    READY,
    FAILED,
    DELETING,
}

data class MockDocumentRecord(
    val documentId: String,
    val ownerUid: String,
    val courseId: String,
    val status: MockDocumentStatus,
)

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

    val documents: List<MockDocumentRecord> = listOf(
        // course_csc13009: 3 READY for An (+ non-READY and other-UID records)
        MockDocumentRecord("doc_001", MockSession.DEFAULT_UID, "course_csc13009", MockDocumentStatus.READY),
        MockDocumentRecord("doc_002", MockSession.DEFAULT_UID, "course_csc13009", MockDocumentStatus.READY),
        MockDocumentRecord("doc_003", MockSession.DEFAULT_UID, "course_csc13009", MockDocumentStatus.READY),
        MockDocumentRecord("doc_004", MockSession.DEFAULT_UID, "course_csc13009", MockDocumentStatus.PENDING),
        MockDocumentRecord("doc_005", MockSession.DEFAULT_UID, "course_csc13009", MockDocumentStatus.FAILED),
        MockDocumentRecord("doc_006", MockSession.DEFAULT_UID, "course_csc13009", MockDocumentStatus.DELETING),
        MockDocumentRecord("doc_007", MockSession.OTHER_UID, "course_csc13009", MockDocumentStatus.READY),

        // course_csc13002: 2 READY for An
        MockDocumentRecord("doc_008", MockSession.DEFAULT_UID, "course_csc13002", MockDocumentStatus.READY),
        MockDocumentRecord("doc_009", MockSession.DEFAULT_UID, "course_csc13002", MockDocumentStatus.READY),
        MockDocumentRecord("doc_010", MockSession.DEFAULT_UID, "course_csc13002", MockDocumentStatus.PENDING),

        // course_csc14003: 1 READY for An
        MockDocumentRecord("doc_011", MockSession.DEFAULT_UID, "course_csc14003", MockDocumentStatus.READY),

        // course_csc10008: 0 READY for An (only FAILED)
        MockDocumentRecord("doc_012", MockSession.DEFAULT_UID, "course_csc10008", MockDocumentStatus.FAILED),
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
}
