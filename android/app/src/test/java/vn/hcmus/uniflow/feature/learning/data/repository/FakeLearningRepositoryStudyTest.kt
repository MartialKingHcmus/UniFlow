package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryType
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt

class FakeLearningRepositoryStudyTest {
    private fun createRepo(
        uidProvider: () -> String = { MockSession.DEFAULT_UID },
    ): FakeLearningRepository = FakeLearningRepository(
        behaviorProvider = { FakeBehavior(delayMs = 0L, noteDelayMs = 0L) },
        uidProvider = uidProvider,
        clock = { 1_765_000_000_000L },
    )

    @Test
    fun `flashcard crud updates status and enforces owner permission`() = runBlocking {
        var currentUid = MockSession.DEFAULT_UID
        val repo = createRepo(uidProvider = { currentUid })

        val created = repo.upsertFlashcardSet(
            FlashcardSet(
                setId = "fc_new",
                ownerUid = currentUid,
                courseId = "course_csc13009",
                title = "New Set",
                cards = listOf(FlashcardItem("c1", "Front", "Back")),
                createdAt = 0L,
                updatedAt = 0L,
            )
        ).getOrThrow()

        val updated = repo.updateFlashcardStatus(created.setId, "c1", FlashcardStatus.KNOWN).getOrThrow()
        assertEquals(FlashcardStatus.KNOWN, updated.cards.first().status)

        // Other user cannot delete DEFAULT_UID's flashcard set
        currentUid = MockSession.OTHER_UID
        val denied = repo.deleteFlashcardSet(created.setId)
        assertTrue(denied.isFailure)
        assertEquals(LearningErrorCode.PERMISSION_DENIED, (denied.exceptionOrNull() as LearningException).code)

        currentUid = MockSession.DEFAULT_UID
        assertTrue(repo.deleteFlashcardSet(created.setId).isSuccess)
    }

    @Test
    fun `submitQuizAttempt is idempotent by requestId and updates quizProgressPercent`() = runBlocking {
        val repo = createRepo()
        val initialHistorySize = repo.observeLearningHistory("course_csc13009").first().getOrThrow().size

        val attempt = QuizAttempt(
            attemptId = "att_1",
            requestId = "req_idempotent_1",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            quizId = "quiz_001",
            quizTitle = "Quiz 1",
            answers = mapOf("q1" to "A"),
            correctCount = 4,
            wrongCount = 0,
            unansweredCount = 0,
            totalQuestions = 4,
            scorePercent = 100,
            durationSeconds = 30L,
            completedAt = 1_765_000_000_000L,
        )

        val firstSave = repo.submitQuizAttempt(attempt).getOrThrow()
        val duplicateSave = repo.submitQuizAttempt(attempt.copy(attemptId = "att_2")).getOrThrow()

        assertEquals(firstSave.attemptId, duplicateSave.attemptId)
        val attempts = repo.observeQuizAttempts("course_csc13009").first().getOrThrow()
        assertEquals(1, attempts.count { it.requestId == "req_idempotent_1" })

        val historyAfter = repo.observeLearningHistory("course_csc13009").first().getOrThrow()
        assertEquals(initialHistorySize + 1, historyAfter.size)

        // Screen 2.1 quizProgressPercent reflects latest attempt (100%)
        val progress = repo.observeQuizProgressPercent("course_csc13009").first().getOrThrow()
        assertEquals(100, progress)
    }

    @Test
    fun `recordHistory is idempotent by requestId and isolates users`() = runBlocking {
        val repo = createRepo()
        val entry = LearningHistoryEntry(
            entryId = "e1",
            requestId = "req_hist_unique",
            ownerUid = MockSession.DEFAULT_UID,
            courseId = "course_csc13009",
            type = LearningHistoryType.NOTE_CREATED,
            title = "Ghi chú test",
            summary = "Tóm tắt",
            createdAt = 1_765_000_000_000L,
        )

        repo.recordHistory(entry).getOrThrow()
        repo.recordHistory(entry.copy(entryId = "e2")).getOrThrow()

        val history = repo.observeLearningHistory("course_csc13009").first().getOrThrow()
        assertEquals(1, history.count { it.requestId == "req_hist_unique" })
        assertTrue(history.all { it.ownerUid == MockSession.DEFAULT_UID })
    }
}
