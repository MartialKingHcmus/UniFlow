package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepositoryContractTest

class FakeLearningRepositoryNotesTest : LearningRepositoryContractTest() {

    private var behavior = FakeBehavior(delayMs = 0L, noteDelayMs = 0L)

    override fun createRepository(initialNotes: List<NoteItem>): LearningRepository {
        return FakeLearningRepository(
            behaviorProvider = { behavior },
            initialNotes = initialNotes,
        )
    }

    override fun setCurrentUid(uid: String) {
        MockSession.currentUid = uid
    }

    @Test
    fun `offline edits mark PENDING_SYNC and syncPending promotes to CONFIRMED`() = runBlocking {
        behavior = behavior.copy(offline = true)
        val repo = createRepository(emptyList())

        val savedOffline = repo.upsertNote(sampleNote("n_off", primaryUid)).getOrThrow()
        assertEquals(SyncState.PENDING_SYNC, savedOffline.syncState)
        assertEquals(1, repo.observePendingSyncCount(courseId).first().getOrThrow())
        assertEquals(1, repo.observeNoteCount(courseId).first().getOrThrow())

        // While offline, syncPending fails
        assertTrue(repo.syncPending().isFailure)

        // Back online -> syncPending converts PENDING_SYNC to CONFIRMED
        behavior = behavior.copy(offline = false)
        assertEquals(1, repo.syncPending().getOrThrow())
        assertEquals(SyncState.CONFIRMED, repo.getNote("n_off").getOrThrow().syncState)
        assertEquals(0, repo.observePendingSyncCount(courseId).first().getOrThrow())
    }

    @Test
    fun `offline delete hides note, decrements 2_1 count, and finalizes on syncPending`() = runBlocking {
        behavior = behavior.copy(offline = true)
        val repo = createRepository(listOf(sampleNote("n_del_off", primaryUid)))

        assertTrue(repo.deleteNote("n_del_off").isSuccess)
        assertTrue(repo.observeNotes(courseId).first().getOrThrow().isEmpty())
        assertEquals(0, repo.observeNoteCount(courseId).first().getOrThrow())
        assertEquals(1, repo.observePendingSyncCount(courseId).first().getOrThrow())

        behavior = behavior.copy(offline = false)
        assertEquals(1, repo.syncPending().getOrThrow())
        assertEquals(0, repo.observePendingSyncCount(courseId).first().getOrThrow())
        assertEquals(
            LearningErrorCode.NOT_FOUND,
            (repo.getNote("n_del_off").exceptionOrNull() as LearningException).code,
        )
    }

    @Test
    fun `rejects note belonging to invalid courseId`() = runBlocking {
        val repo = createRepository(emptyList())
        val badCourse = repo.upsertNote(sampleNote("n_bad", primaryUid, course = "unknown_course"))
        assertTrue(badCourse.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (badCourse.exceptionOrNull() as LearningException).code)
    }
}
