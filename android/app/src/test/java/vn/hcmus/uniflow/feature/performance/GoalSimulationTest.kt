package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.SimulateGraduationUseCase

class GoalSimulationTest {

    private val simulateUseCase = SimulateGraduationUseCase()

    @Test
    fun `TC-TV4-01 feasible graduation goal returns required average 3_89`() {
        val completedCredits = 80
        val currentQualityPoints = 80 * 3.42
        val result = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.60,
            totalRequiredCredits = 130,
            currentQualityPoints = currentQualityPoints,
            gpaCredits = completedCredits
        )

        assertTrue(result.isFeasible)
        assertEquals(50, result.remainingCredits)
        assertEquals(3.89, result.requiredAverage, 0.01)
    }

    @Test
    fun `TC-TV4-02 infeasible graduation goal when required average exceeds 4_0`() {
        val completedCredits = 100
        val currentQualityPoints = 100 * 2.80
        val result = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.60,
            totalRequiredCredits = 130,
            currentQualityPoints = currentQualityPoints,
            gpaCredits = completedCredits
        )

        assertFalse(result.isFeasible)
        assertEquals(30, result.remainingCredits)
        assertTrue(result.requiredAverage > 4.0)
    }

    @Test
    fun `failed course with score counts in gpaCredits but not earnedCredits on fake seed`() = runBlocking {
        val repo = FakePerformanceRepository()
        val courses = repo.observeCourses().first()
        val attempts = repo.observeCourseAttempts().first()
        val goal = GraduationGoal(
            classification = GraduationClassification.GOOD,
            targetGpa = 3.20,
            totalRequiredCredits = 138
        )

        val result = simulateUseCase.simulateForCourses(courses, attempts, goal)

        assertEquals(2.63, result.currentGpa, 0.01)
        assertEquals(16, result.gpaCredits)
        assertEquals(12, result.earnedCredits)
        assertEquals(126, result.remainingCredits)
        assertEquals(3.17, result.requiredAverage, 0.01)
        assertTrue(result.isFeasible)
    }

    @Test
    fun `retaking failed course or improving passed course never double-counts credits`() {
        val courses = listOf(
            Course("c1", "CSC10001", "Nhập môn lập trình", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c2", "CSC10002", "Kỹ thuật lập trình", 4, "HK2", 2, true, KnowledgeBlock.FOUNDATION)
        )
        val attempts = listOf(
            CourseAttempt("a1", "u1", "c1", score10 = 3.0, score4 = 0.0, isPassed = false, status = CourseStatus.FAILED),
            CourseAttempt("a2", "u1", "c1", score10 = 8.5, score4 = 4.0, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a3", "u1", "c2", score10 = 6.5, score4 = 2.5, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a4", "u1", "c2", score10 = 8.0, score4 = 3.5, isPassed = true, status = CourseStatus.PASSED)
        )
        val goal = GraduationGoal(
            classification = GraduationClassification.GOOD,
            targetGpa = 3.20,
            totalRequiredCredits = 16
        )

        val result = simulateUseCase.simulateForCourses(courses, attempts, goal)
        assertEquals(3.75, result.currentGpa, 0.01)
        assertEquals(8, result.gpaCredits)
        assertEquals(8, result.earnedCredits)
        assertEquals(8, result.remainingCredits)
        assertTrue(result.isFeasible)
    }

    @Test
    fun `zero remaining credits checks current GPA against target`() {
        val feasible = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.20,
            totalRequiredCredits = 130,
            currentQualityPoints = 130 * 3.30,
            gpaCredits = 130,
            earnedCredits = 130
        )
        assertTrue(feasible.isFeasible)
        assertEquals(0, feasible.remainingCredits)
        assertEquals(0.0, feasible.requiredAverage, 0.01)

        val infeasible = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.60,
            totalRequiredCredits = 130,
            currentQualityPoints = 130 * 3.30,
            gpaCredits = 130,
            earnedCredits = 130
        )
        assertFalse(infeasible.isFeasible)
        assertEquals(0, infeasible.remainingCredits)
    }

    @Test
    fun `handles zero-over-zero guard, maxPossibleGpa, and alreadyAchieved`() {
        val empty = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.20,
            totalRequiredCredits = 0,
            currentQualityPoints = 0.0,
            gpaCredits = 0,
            earnedCredits = 0
        )
        assertNull(empty.nullableCurrentGpa)
        assertNull(empty.maxPossibleGpa)

        val alreadyMet = simulateUseCase.calculateRequiredAverage(
            targetGpa = 2.00,
            totalRequiredCredits = 100,
            currentQualityPoints = 80 * 3.80,
            gpaCredits = 80,
            earnedCredits = 80
        )
        assertTrue(alreadyMet.alreadyAchieved)
        assertTrue(alreadyMet.isFeasible)
        assertEquals(0.0, alreadyMet.requiredAverage, 0.01)
        assertEquals(3.84, alreadyMet.maxPossibleGpa!!, 0.01)
    }
}
