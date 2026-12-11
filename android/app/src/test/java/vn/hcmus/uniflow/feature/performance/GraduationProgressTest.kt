package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateProgressUseCase

class GraduationProgressTest {

    private val useCase = CalculateProgressUseCase()

    @Test
    fun `summarizes earned credits, block progress, and remaining required courses`() {
        val courses = listOf(
            Course("c1", "MTH10001", "Vi tích phân 1", 4, "HK1", 1, true, KnowledgeBlock.GENERAL),
            Course("c2", "CSC10001", "Nhập môn lập trình", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c3", "CSC10004", "CTDL & GT", 4, "HK3", 3, true, KnowledgeBlock.FOUNDATION),
            Course("c4", "CSC13009", "Di động", 4, "HK5", 5, false, KnowledgeBlock.ELECTIVE)
        )
        val attempts = listOf(
            CourseAttempt("a1", "u1", "c1", score10 = 7.0, score4 = 3.0, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a2", "u1", "c2", score10 = 3.0, score4 = 0.0, isPassed = false, status = CourseStatus.FAILED),
            CourseAttempt("a3", "u1", "c2", score10 = 8.5, score4 = 4.0, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a4", "u1", "c3", score10 = 3.5, score4 = 0.0, isPassed = false, status = CourseStatus.FAILED)
        )

        val summary = useCase.summarize(courses, attempts, totalRequiredCredits = 16)

        assertEquals(8, summary.earnedCredits)
        assertEquals(0.5f, summary.overallPercent, 0.01f)
        assertEquals(1, summary.remainingRequiredCourses.size)
        assertEquals("c3", summary.remainingRequiredCourses.first().id)

        val foundation = summary.blockProgress.first { it.block == KnowledgeBlock.FOUNDATION }
        assertEquals(4, foundation.earnedCredits)
        assertEquals(8, foundation.requiredCredits)
        assertEquals(0.5f, foundation.progressPercent, 0.01f)
    }
}
