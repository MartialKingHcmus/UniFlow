package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase

class GpaCalculationTest {

    private val gpaUseCase = CalculateGpaUseCase()

    @Test
    fun `score10 converts accurately to score4 and letter grade`() {
        assertEquals(4.0 to "A", gpaUseCase.toScore4AndLetter(8.5))
        assertEquals(3.5 to "B+", gpaUseCase.toScore4AndLetter(8.0))
        assertEquals(3.0 to "B", gpaUseCase.toScore4AndLetter(7.2))
        assertEquals(2.5 to "C+", gpaUseCase.toScore4AndLetter(6.5))
        assertEquals(2.0 to "C", gpaUseCase.toScore4AndLetter(5.5))
        assertEquals(1.5 to "D+", gpaUseCase.toScore4AndLetter(5.0))
        assertEquals(1.0 to "D", gpaUseCase.toScore4AndLetter(4.0))
        assertEquals(0.0 to "F", gpaUseCase.toScore4AndLetter(3.9))
    }

    @Test
    fun `weighted score10 calculates accurately when weights sum to 100`() {
        val items = listOf(
            AssessmentScore("Quá trình", 30.0, 8.0),
            AssessmentScore("Giữa kỳ", 20.0, 7.5),
            AssessmentScore("Cuối kỳ", 50.0, 9.0)
        )
        assertTrue(gpaUseCase.hasValidWeights(items))
        assertEquals(8.4, gpaUseCase.calculateWeightedScore10(items)!!, 0.01)
    }

    @Test
    fun `weighted score10 returns null when weights do not sum to 100 or score missing`() {
        val invalidWeights = listOf(
            AssessmentScore("Quá trình", 30.0, 8.0),
            AssessmentScore("Cuối kỳ", 50.0, 9.0)
        )
        assertFalse(gpaUseCase.hasValidWeights(invalidWeights))
        assertNull(gpaUseCase.calculateWeightedScore10(invalidWeights))

        val missingScore = listOf(
            AssessmentScore("Quá trình", 50.0, 8.0),
            AssessmentScore("Cuối kỳ", 50.0, null)
        )
        assertNull(gpaUseCase.calculateWeightedScore10(missingScore))
    }

    @Test
    fun `cumulative GPA uses best attempt when retaking a failed course`() {
        val courses = listOf(
            Course("c1", "CSC10001", "Nhập môn lập trình", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c2", "MTH10001", "Vi tích phân 1", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.GENERAL)
        )
        val attempts = listOf(
            CourseAttempt("at1", "u1", "c1", score10 = 3.0, score4 = 0.0, letterGrade = "F", isPassed = false),
            CourseAttempt("at2", "u1", "c1", score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true),
            CourseAttempt("at3", "u1", "c2", score10 = 7.0, score4 = 3.0, letterGrade = "B", isPassed = true)
        )

        assertEquals(3.5, gpaUseCase.calculateCumulativeGpa(courses, attempts), 0.01)
        assertEquals(7.75, gpaUseCase.calculateCumulativeGpaScale10(courses, attempts), 0.01)
    }

    @Test
    fun `excludes non-GPA courses and computes semester GPA`() {
        val courses = listOf(
            Course("c1", "CSC10001", "Nhập môn lập trình", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c2", "PE001", "Giáo dục thể chất", 2, "HK1", 1, true, KnowledgeBlock.GENERAL),
            Course("c3", "CSC10002", "Kỹ thuật lập trình", 4, "HK2", 2, true, KnowledgeBlock.FOUNDATION)
        )
        val attempts = listOf(
            CourseAttempt("at1", "u1", "c1", score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true, countsTowardGpa = true),
            CourseAttempt("at2", "u1", "c2", score10 = 9.0, score4 = 4.0, letterGrade = "A", isPassed = true, countsTowardGpa = false),
            CourseAttempt("at3", "u1", "c3", score10 = 7.0, score4 = 3.0, letterGrade = "B", isPassed = true, countsTowardGpa = true)
        )

        assertEquals(4.0, gpaUseCase.calculateSemesterGpa(courses, attempts, "HK1"), 0.01)
        assertEquals(3.0, gpaUseCase.calculateSemesterGpa(courses, attempts, "HK2"), 0.01)
        assertEquals(3.5, gpaUseCase.calculateCumulativeGpa(courses, attempts), 0.01)
    }

    @Test
    fun `needed average distinguishes null vs 0 and detects infeasible target`() {
        val emptyAssessments = listOf(
            AssessmentScore("GK", 40.0, null),
            AssessmentScore("CK", 60.0, null)
        )
        assertNull(gpaUseCase.calculatePartialWeightedScore10(emptyAssessments))
        val targetFromEmpty = gpaUseCase.calculateNeededAverageForTarget(emptyAssessments, targetScore10 = 8.0)
        assertNull(targetFromEmpty.currentWeighted)
        assertEquals(8.0, targetFromEmpty.neededAverage!!, 0.01)
        assertTrue(targetFromEmpty.isFeasible)

        val gk6 = listOf(
            AssessmentScore("GK", 40.0, 6.0),
            AssessmentScore("CK", 60.0, null)
        )
        val infeasible = gpaUseCase.calculateNeededAverageForTarget(gk6, targetScore10 = 9.0)
        assertFalse(infeasible.isFeasible)
        assertEquals(11.0, infeasible.neededAverage!!, 0.01)
        assertEquals(8.4, infeasible.maxAchievable!!, 0.01)

        val zeroScore = listOf(
            AssessmentScore("GK", 40.0, 0.0),
            AssessmentScore("CK", 60.0, null)
        )
        val fromZero = gpaUseCase.calculateNeededAverageForTarget(zeroScore, targetScore10 = 6.0)
        assertEquals(0.0, fromZero.currentWeighted!!, 0.001)
        assertEquals(10.0, fromZero.neededAverage!!, 0.01)
        assertTrue(fromZero.isFeasible)
    }

    @Test
    fun `retake policy BEST vs LATEST and scenario simulation do not mutate real attempts`() {
        val courses = listOf(
            Course("c1", "CSC10001", "NMLT", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        )
        val attempts = listOf(
            CourseAttempt("a1", "u1", "c1", score10 = 8.5, score4 = 4.0, attemptNumber = 1, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a2", "u1", "c1", score10 = 7.0, score4 = 3.0, attemptNumber = 2, isPassed = true, status = CourseStatus.PASSED)
        )

        assertEquals(4.0, gpaUseCase.calculateNullableCumulativeGpa(courses, attempts, RetakePolicy.BEST)!!, 0.01)
        assertEquals(3.0, gpaUseCase.calculateNullableCumulativeGpa(courses, attempts, RetakePolicy.LATEST)!!, 0.01)
        assertNull(gpaUseCase.calculateNullableCumulativeGpa(courses, emptyList()))

        val sim = gpaUseCase.simulateScenarioGpa(
            courses = courses,
            realAttempts = listOf(CourseAttempt("a_f", "u1", "c1", score10 = 3.0, score4 = 0.0, attemptNumber = 1, isPassed = false)),
            courseScoreOverrides4 = mapOf("c1" to 3.5),
            retakePolicy = RetakePolicy.BEST
        )
        assertEquals(3.5, sim!!, 0.01)
    }
}

