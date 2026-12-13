package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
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
            totalGpaCredits = 130,
            currentQualityPoints = currentQualityPoints,
            completedGpaCredits = completedCredits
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
            totalGpaCredits = 130,
            currentQualityPoints = currentQualityPoints,
            completedGpaCredits = completedCredits
        )

        assertFalse(result.isFeasible)
        assertEquals(30, result.remainingCredits)
        assertTrue(result.requiredAverage > 4.0)
    }

    @Test
    fun `simulates graduation feasibility from courses and attempts`() {
        val courses = listOf(
            Course("c1", "CSC10001", "Nhập môn lập trình", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c2", "CSC10002", "Kỹ thuật lập trình", 4, "HK2", 2, true, KnowledgeBlock.FOUNDATION)
        )
        val attempts = listOf(
            CourseAttempt("at1", "u1", "c1", score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true),
            CourseAttempt("at2", "u1", "c2", score10 = 7.0, score4 = 3.0, letterGrade = "B", isPassed = true)
        )
        val goal = GraduationGoal(
            classification = GraduationClassification.GOOD,
            targetGpa = 3.20,
            totalRequiredCredits = 16
        )

        val result = simulateUseCase.simulateForCourses(courses, attempts, goal)
        assertEquals(3.5, result.currentGpa, 0.01)
        assertEquals(8, result.completedCredits)
        assertEquals(8, result.remainingCredits)
        assertTrue(result.isFeasible)
        assertEquals(2.9, result.requiredAverage, 0.01)
    }

    @Test
    fun `zero remaining credits checks current GPA against target`() {
        val feasible = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.20,
            totalGpaCredits = 130,
            currentQualityPoints = 130 * 3.30,
            completedGpaCredits = 130
        )
        assertTrue(feasible.isFeasible)
        assertEquals(0, feasible.remainingCredits)

        val infeasible = simulateUseCase.calculateRequiredAverage(
            targetGpa = 3.60,
            totalGpaCredits = 130,
            currentQualityPoints = 130 * 3.30,
            completedGpaCredits = 130
        )
        assertFalse(infeasible.isFeasible)
    }
}

