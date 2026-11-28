package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState

/**
 * Reusable contract test suite for [LearningRepository] (Smart Notes + counts).
 * Subclasses provide Fake now and Firebase implementation later.
 */
abstract class LearningRepositoryContractTest {

    protected val primaryUid: String = "mock_uid_an"
    protected val otherUid: String = "mock_uid_other"
    protected val courseId: String = "course_csc13009"

    protected abstract fun createRepository(initialNotes: List<NoteItem>): LearningRepository

    protected abstract fun setCurrentUid(uid: String)

    @After
    open fun resetSession() {
        setCurrentUid(primaryUid)
    }

    @Test
    fun `observeNotes hides other users and pendingDelete items`() = runBlocking {
        val repo = createRepository(
            listOf(
                sampleNote("n1", primaryUid, pendingDelete = false),
                sampleNote("n_del", primaryUid, pendingDelete = true),
                sampleNote("n_other", otherUid, pendingDelete = false),
            )
        )
        val notes = repo.observeNotes(courseId).first().getOrThrow()
        assertEquals(listOf("n1"), notes.map { it.noteId })
        assertEquals(1, repo.observeNoteCount(courseId).first().getOrThrow())
    }

    @Test
    fun `upsertNote is idempotent by noteId and increments version on update`() = runBlocking {
        val repo = createRepository(emptyList())
        val note = sampleNote("n_idem", primaryUid)

        val created = repo.upsertNote(note).getOrThrow()
        assertEquals(1, created.version)

        val updated = repo.upsertNote(note.copy(title = "Đã sửa")).getOrThrow()
        assertEquals(2, updated.version)
        assertEquals(1, repo.observeNotes(courseId).first().getOrThrow().size)
    }

    @Test
    fun `other user direct get, upsert, and delete are denied with PERMISSION_DENIED`() = runBlocking {
        val repo = createRepository(listOf(sampleNote("n1", primaryUid)))
        setCurrentUid(otherUid)

        assertEquals(
            LearningErrorCode.PERMISSION_DENIED,
            (repo.getNote("n1").exceptionOrNull() as LearningException).code,
        )
        assertEquals(
            LearningErrorCode.PERMISSION_DENIED,
            (repo.upsertNote(sampleNote("n1", primaryUid)).exceptionOrNull() as LearningException).code,
        )
        assertEquals(
            LearningErrorCode.PERMISSION_DENIED,
            (repo.deleteNote("n1").exceptionOrNull() as LearningException).code,
        )
    }

    protected fun sampleNote(
        id: String,
        ownerUid: String,
        course: String = courseId,
        pendingDelete: Boolean = false,
        syncState: SyncState = SyncState.CONFIRMED,
    ) = NoteItem(
        noteId = id,
        ownerUid = ownerUid,
        courseId = course,
        documentId = null,
        title = "Tiêu đề $id",
        content = "Nội dung $id",
        syncState = syncState,
        pendingDelete = pendingDelete,
        createdAt = 1000L,
        updatedAt = 1000L,
    )
}
