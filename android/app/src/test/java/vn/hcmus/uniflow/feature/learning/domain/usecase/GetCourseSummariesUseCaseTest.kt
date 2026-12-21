package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

class GetCourseSummariesUseCaseTest {

    @After
    fun tearDown() {
        MockSession.reset()
    }

    private fun createUseCase(behavior: FakeBehavior = FakeBehavior(delayMs = 0L)): GetCourseSummariesUseCase {
        return GetCourseSummariesUseCase(
            courseRepository = FakeCourseRepository(behaviorProvider = { behavior }),
            documentRepository = FakeDocumentRepository(behaviorProvider = { behavior }),
            learningRepository = FakeLearningRepository(behaviorProvider = { behavior }),
        )
    }

    @Test
    fun `loads READY document counts, notes, and safe quiz progress for semester 1`() = runBlocking {
        val result = createUseCase().invoke("sem_2025_2026_1").first()
        assertTrue(result.isSuccess)

        val summaries = result.getOrThrow().associateBy { it.course.courseId }
        assertEquals(4, summaries.size)

        // csc13009: 5 READY docs (PENDING/FAILED/DELETING/other UID excluded), 4 notes, 80% quiz
        val mobile = summaries.getValue("course_csc13009")
        assertEquals(5, mobile.documentCount)
        assertEquals(4, mobile.noteCount)
        assertEquals(80, mobile.quizProgressPercent)

        // csc14003: 3 READY docs, no quiz record -> null ("Chưa có")
        val ai = summaries.getValue("course_csc14003")
        assertEquals(3, ai.documentCount)
        assertEquals(0, ai.noteCount)
        assertNull(ai.quizProgressPercent)

        // csc10008: 0 READY docs, 1 note, 0/0 quiz -> null without dividing by 0
        val network = summaries.getValue("course_csc10008")
        assertEquals(0, network.documentCount)
        assertEquals(1, network.noteCount)
        assertNull(network.quizProgressPercent)
    }

    @Test
    fun `empty semester returns empty list`() = runBlocking {
        val result = createUseCase().invoke("sem_2025_2026_2").first()
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun `blank semesterId returns INVALID_ARGUMENT`() = runBlocking {
        val result = createUseCase().invoke("  ").first()
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as LearningException
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, error.code)
    }

    @Test
    fun `failLoad returns UNAVAILABLE`() = runBlocking {
        val result = createUseCase(FakeBehavior(failLoad = true, delayMs = 0L))
            .invoke("sem_2025_2026_1")
            .first()
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as LearningException
        assertEquals(LearningErrorCode.UNAVAILABLE, error.code)
    }

    @Test
    fun `other user session returns PERMISSION_DENIED`() = runBlocking {
        MockSession.currentUid = MockSession.OTHER_UID
        val result = createUseCase().invoke("sem_2025_2026_1").first()
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as LearningException
        assertEquals(LearningErrorCode.PERMISSION_DENIED, error.code)
    }

    @Test
    fun `blank user session returns UNAUTHENTICATED`() = runBlocking {
        MockSession.currentUid = ""
        val result = createUseCase().invoke("sem_2025_2026_1").first()
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as LearningException
        assertEquals(LearningErrorCode.UNAUTHENTICATED, error.code)
    }
}
