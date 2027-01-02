package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

class AssessmentCalculationTest {

    @Test
    fun `saving complete weighted assessments updates score10, score4, letter and status`() = runBlocking {
        val repo = FakePerformanceRepository()
        val updated = listOf(
            AssessmentScore("Quá trình", 30.0, 8.0),
            AssessmentScore("Giữa kỳ", 20.0, 7.5),
            AssessmentScore("Cuối kỳ", 50.0, 9.0)
        )
        repo.saveAssessments("att_5", updated)

        val attempt = repo.observeCourseAttempts().first().first { it.id == "att_5" }
        assertEquals(8.4, attempt.score10!!, 0.01)
        assertEquals(3.5, attempt.score4!!, 0.01)
        assertEquals("B+", attempt.letterGrade)
        assertTrue(attempt.isPassed)
        assertTrue(attempt.countsTowardGpa)
        assertEquals(CourseStatus.PASSED, attempt.status)
    }

    @Test
    fun `saving incomplete assessments keeps attempt studying and excluded from GPA`() = runBlocking {
        val repo = FakePerformanceRepository()
        val incomplete = listOf(
            AssessmentScore("Quá trình", 30.0, 8.0),
            AssessmentScore("Giữa kỳ", 20.0, 7.5),
            AssessmentScore("Cuối kỳ", 50.0, null)
        )
        repo.saveAssessments("att_5", incomplete)

        val attempt = repo.observeCourseAttempts().first().first { it.id == "att_5" }
        assertNull(attempt.score10)
        assertFalse(attempt.isPassed)
        assertFalse(attempt.countsTowardGpa)
        assertEquals(CourseStatus.STUDYING, attempt.status)
    }

    @Test
    fun `addRetakeAttempt increments attemptNumber for course`() = runBlocking {
        val repo = FakePerformanceRepository()
        repo.addRetakeAttempt("c_ctdl")

        val attempts = repo.observeCourseAttempts().first().filter { it.courseId == "c_ctdl" }
        assertEquals(2, attempts.size)
        assertEquals(2, attempts.maxOf { it.attemptNumber })
        assertEquals(CourseStatus.STUDYING, attempts.last().status)
    }
}
