package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem

class FilterNotesTest {

    private val notes = listOf(
        note("n1", "Tổng hợp Compose", "Dùng StateFlow cho UI", docId = "doc_001", updatedAt = 100L),
        note("n2", "Coroutines & Mutex", "Chạy PdfRenderer trên Dispatchers.IO", docId = "doc_002", updatedAt = 300L),
        note("n3", "Checklist ôn tập", "Ghi chú tự do không gắn file", docId = null, updatedAt = 200L),
        note("n4", "Ghi chú chờ xóa", "Đã xóa lúc offline", docId = "doc_001", updatedAt = 400L, pendingDelete = true),
    )

    @Test
    fun `excludes pendingDelete and sorts newest first`() {
        val result = filterNotes(notes, "", NoteFilter.All)
        assertEquals(listOf("n2", "n3", "n1"), result.map { it.noteId })
    }

    @Test
    fun `searches Vietnamese title and content with and without diacritics`() {
        assertEquals(listOf("n1"), filterNotes(notes, "tổng hợp", NoteFilter.All).map { it.noteId })
        assertEquals(listOf("n3"), filterNotes(notes, "tu do", NoteFilter.All).map { it.noteId })
        assertEquals(listOf("n2"), filterNotes(notes, "PDFRENDERER", NoteFilter.All).map { it.noteId })
    }

    @Test
    fun `filters by linked document or unlinked`() {
        assertEquals(listOf("n1"), filterNotes(notes, "", NoteFilter.ByDocument("doc_001")).map { it.noteId })
        assertEquals(listOf("n3"), filterNotes(notes, "", NoteFilter.Unlinked).map { it.noteId })
        assertTrue(filterNotes(notes, "khong_khop", NoteFilter.All).isEmpty())
    }

    private fun note(
        id: String,
        title: String,
        content: String,
        docId: String?,
        updatedAt: Long,
        pendingDelete: Boolean = false,
    ) = NoteItem(
        noteId = id,
        ownerUid = "mock_uid_an",
        courseId = "course_csc13009",
        documentId = docId,
        title = title,
        content = content,
        pendingDelete = pendingDelete,
        createdAt = updatedAt,
        updatedAt = updatedAt,
    )
}
