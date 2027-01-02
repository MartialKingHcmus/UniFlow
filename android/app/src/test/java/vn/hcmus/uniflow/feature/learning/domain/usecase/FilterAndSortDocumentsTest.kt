package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentFilter
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentSort
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus

class FilterAndSortDocumentsTest {

    private val docs = listOf(
        doc("d1", "Bài giảng Chương 1.pdf", "application/pdf", 500_000L, 1000L, DocumentStatus.READY),
        doc("d2", "Ảnh bảng ghi chú.png", "image/png", 1_500_000L, 3000L, DocumentStatus.READY),
        doc("d3", "Tóm tắt tuần 2.txt", "text/plain", 20_000L, 2000L, DocumentStatus.READY),
        doc("d4", "Đang tải lên.pdf", "application/pdf", 900_000L, 5000L, DocumentStatus.PENDING),
        doc("d5", "Tải lỗi.pdf", "application/pdf", 900_000L, 6000L, DocumentStatus.FAILED),
        doc("d6", "Đang xóa.txt", "text/plain", 10_000L, 7000L, DocumentStatus.DELETING),
    )

    @Test
    fun `excludes non-READY documents`() {
        val result = filterAndSortDocuments(docs, "", DocumentFilter.ALL, DocumentSort.NEWEST)
        assertEquals(listOf("d2", "d3", "d1"), result.map { it.documentId })
        assertTrue(result.none { it.status != DocumentStatus.READY })
    }

    @Test
    fun `filters by document type`() {
        assertEquals(
            listOf("d1"),
            filterAndSortDocuments(docs, "", DocumentFilter.PDF, DocumentSort.NEWEST).map { it.documentId },
        )
        assertEquals(
            listOf("d2"),
            filterAndSortDocuments(docs, "", DocumentFilter.IMAGE, DocumentSort.NEWEST).map { it.documentId },
        )
        assertEquals(
            listOf("d3"),
            filterAndSortDocuments(docs, "", DocumentFilter.TEXT, DocumentSort.NEWEST).map { it.documentId },
        )
    }

    @Test
    fun `searches Vietnamese file names with and without diacritics`() {
        assertEquals(
            listOf("d1"),
            filterAndSortDocuments(docs, "chương", DocumentFilter.ALL, DocumentSort.NEWEST).map { it.documentId },
        )
        assertEquals(
            listOf("d3"),
            filterAndSortDocuments(docs, "tom tat", DocumentFilter.ALL, DocumentSort.NEWEST).map { it.documentId },
        )
        assertEquals(
            listOf("d2"),
            filterAndSortDocuments(docs, "ANH BANG", DocumentFilter.ALL, DocumentSort.NEWEST).map { it.documentId },
        )
    }

    @Test
    fun `sorts by newest, oldest, name ascending, and size descending`() {
        assertEquals(
            listOf("d2", "d3", "d1"),
            filterAndSortDocuments(docs, "", DocumentFilter.ALL, DocumentSort.NEWEST).map { it.documentId },
        )
        assertEquals(
            listOf("d1", "d3", "d2"),
            filterAndSortDocuments(docs, "", DocumentFilter.ALL, DocumentSort.OLDEST).map { it.documentId },
        )
        assertEquals(
            listOf("d2", "d1", "d3"),
            filterAndSortDocuments(docs, "", DocumentFilter.ALL, DocumentSort.SIZE_DESC).map { it.documentId },
        )
        assertEquals(
            listOf("d2", "d1", "d3"),
            filterAndSortDocuments(docs, "", DocumentFilter.ALL, DocumentSort.NAME_ASC).map { it.documentId },
        )
    }

    private fun doc(
        id: String,
        name: String,
        mime: String,
        size: Long,
        createdAt: Long,
        status: DocumentStatus,
    ): DocumentItem = DocumentItem(
        documentId = id,
        ownerUid = "mock_uid_an",
        courseId = "course_csc13009",
        fileName = name,
        storagePath = "users/mock_uid_an/documents/$id/original",
        mimeType = mime,
        sizeBytes = size,
        status = status,
        createdAt = createdAt,
        updatedAt = createdAt,
    )
}
