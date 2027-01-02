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
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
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

    @Test
    fun `configurable scaleTable switches pass threshold between MOET 4_0 and HCMUS draft 5_0`() = runBlocking {
        val moet = GradingPolicy.defaultMoetScaleTable()
        val hcmus = GradingPolicy.hcmusDraftScaleTable()

        // 4.5 passes under MOET (D / 1.0) but fails under HCMUS draft (F / 0.0).
        assertEquals(1.0 to "D", gpaUseCase.toScore4AndLetter(4.5, moet))
        assertTrue(gpaUseCase.isPassingScore(4.5, moet))
        assertEquals(0.0 to "F", gpaUseCase.toScore4AndLetter(4.5, hcmus))
        assertFalse(gpaUseCase.isPassingScore(4.5, hcmus))

        // 5.0 passes as D+ (1.5) and 9.2 maps to A+ (4.0) under HCMUS draft.
        assertEquals(1.5 to "D+", gpaUseCase.toScore4AndLetter(5.0, hcmus))
        assertTrue(gpaUseCase.isPassingScore(5.0, hcmus))
        assertEquals(4.0 to "A+", gpaUseCase.toScore4AndLetter(9.2, hcmus))

        // FakePerformanceRepository honors active GradingPolicy.scaleTable in saveAssessments.
        val repo = FakePerformanceRepository(gpaUseCase)
        repo.updateGradingPolicy(GradingPolicy(scaleTable = hcmus, verifiedWithUniversity = false))
        repo.saveAssessments(
            "att_1",
            listOf(
                AssessmentScore("Quá trình", 40.0, 4.5),
                AssessmentScore("Cuối kỳ", 60.0, 4.5)
            )
        )
        val updated = repo.observeCourseAttempts().first().first { it.id == "att_1" }
        assertEquals(4.5, updated.score10!!, 0.01)
        assertEquals(0.0, updated.score4!!, 0.01)
        assertEquals("F", updated.letterGrade)
        assertEquals(CourseStatus.FAILED, updated.status)
        assertFalse(updated.isPassed)
        assertFalse(updated.countsAsEarned)

        // projectAttemptsWithScale recomputes read-only copy without mutating original attempt.
        val originalMoet = CourseAttempt(
            id = "att_moet",
            userId = "u1",
            courseId = "c1",
            score10 = 4.5,
            score4 = 1.0,
            letterGrade = "D",
            isPassed = true,
            countsTowardGpa = true,
            countsAsEarned = true,
            status = CourseStatus.PASSED
        )
        val projected = gpaUseCase.projectAttemptsWithScale(listOf(originalMoet), hcmus).single()
        assertEquals(0.0, projected.score4!!, 0.01)
        assertEquals("F", projected.letterGrade)
        assertFalse(projected.isPassed)
        assertFalse(projected.countsAsEarned)
        assertEquals(CourseStatus.FAILED, projected.status)
        // Original stays immutable.
        assertEquals(1.0, originalMoet.score4!!, 0.01)
        assertTrue(originalMoet.isPassed)
    }

    @Test
    fun `projectAttemptsWithScale and saveAssessments preserve countsAsEarned false on passed non-earned courses`() = runBlocking {
        val gdtc = Course("c_gdtc", "PE001", "Giáo dục thể chất", 2, "HK1", 1, true, KnowledgeBlock.GENERAL)
        val nonEarnedPassed = CourseAttempt(
            id = "att_gdtc",
            userId = "u1",
            courseId = "c_gdtc",
            score10 = 8.0,
            score4 = 3.5,
            letterGrade = "B+",
            isPassed = true,
            countsTowardGpa = false,
            countsAsEarned = false,
            status = CourseStatus.PASSED
        )

        for (scale in listOf(GradingPolicy.defaultMoetScaleTable(), GradingPolicy.hcmusDraftScaleTable())) {
            val projected = gpaUseCase.projectAttemptsWithScale(listOf(nonEarnedPassed), scale).single()
            assertTrue(projected.isPassed)
            assertEquals(CourseStatus.PASSED, projected.status)
            assertFalse("Non-earned passed course must stay countsAsEarned=false", projected.countsAsEarned)
            assertEquals(0, gpaUseCase.calculateEarnedCredits(listOf(gdtc), listOf(projected)))
        }

        // Repository saveAssessments must also preserve countsAsEarned=false when updating an already-excluded passed attempt.
        val repo = FakePerformanceRepository(gpaUseCase)
        repo.saveAssessments(
            "att_1",
            listOf(
                AssessmentScore("Quá trình", 50.0, 9.0),
                AssessmentScore("Cuối kỳ", 50.0, 9.0)
            )
        )
        val att1Before = repo.observeCourseAttempts().first().first { it.id == "att_1" }
        assertTrue(att1Before.countsAsEarned)

        val field = FakePerformanceRepository::class.java.getDeclaredField("attemptsFlow").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(repo) as kotlinx.coroutines.flow.MutableStateFlow<List<CourseAttempt>>
        flow.value = flow.value.map {
            if (it.id == "att_1") {
                it.copy(
                    countsAsEarned = false,
                    countsTowardGpa = false,
                    gpaEligible = false,
                    earnedCreditEligible = false
                )
            } else it
        }

        repo.saveAssessments(
            "att_1",
            listOf(
                AssessmentScore("Quá trình", 50.0, 8.5),
                AssessmentScore("Cuối kỳ", 50.0, 8.5)
            )
        )
        val att1After = repo.observeCourseAttempts().first().first { it.id == "att_1" }
        assertTrue(att1After.isPassed)
        assertFalse("saveAssessments must preserve countsAsEarned=false", att1After.countsAsEarned)
    }

    @Test
    fun `eligibility stays independent across passed to failed to passed transitions and never locks normal failures`() = runBlocking {
        val repo = FakePerformanceRepository(gpaUseCase)
        // Add a non-GPA, non-earned course (e.g. GDTC/GDQP).
        val peCourse = Course(
            id = "c_pe001",
            code = "PE001",
            name = "Giáo dục thể chất",
            credits = 2,
            semester = "HK1_2026_2027",
            semesterNumber = 1,
            knowledgeBlock = KnowledgeBlock.GENERAL,
            countsInGpa = false,
            countsTowardEarnedCredits = false
        )
        assertTrue(repo.addCourse(peCourse))
        repo.addRetakeAttempt("c_pe001")
        val peAttId = repo.observeCourseAttempts().first().first { it.courseId == "c_pe001" }.id

        // passed (8.0) -> failed (3.0) -> passed (8.5): flags MUST remain false throughout!
        repo.saveAssessments(peAttId, listOf(AssessmentScore("Quá trình", 40.0, 8.0), AssessmentScore("Cuối kỳ", 60.0, 8.0)))
        val pePassed1 = repo.observeCourseAttempts().first().first { it.id == peAttId }
        assertTrue(pePassed1.isPassed)
        assertFalse(pePassed1.countsTowardGpa)
        assertFalse(pePassed1.countsAsEarned)
        assertFalse(pePassed1.gpaEligible)
        assertFalse(pePassed1.earnedCreditEligible)

        repo.saveAssessments(peAttId, listOf(AssessmentScore("Quá trình", 40.0, 3.0), AssessmentScore("Cuối kỳ", 60.0, 3.0)))
        val peFailed = repo.observeCourseAttempts().first().first { it.id == peAttId }
        assertFalse(peFailed.isPassed)
        assertFalse(peFailed.countsTowardGpa)
        assertFalse(peFailed.countsAsEarned)

        repo.saveAssessments(peAttId, listOf(AssessmentScore("Quá trình", 40.0, 8.5), AssessmentScore("Cuối kỳ", 60.0, 8.5)))
        val pePassed2 = repo.observeCourseAttempts().first().first { it.id == peAttId }
        assertTrue(pePassed2.isPassed)
        assertFalse(pePassed2.countsTowardGpa)
        assertFalse(pePassed2.countsAsEarned)

        // Non-GPA but earned-eligible course (P/NP style): countsTowardGpa stays false while countsAsEarned follows pass/fail.
        val pnpCourse = Course(
            id = "c_pnp101",
            code = "PNP101",
            name = "Thực tập định hướng",
            credits = 2,
            semester = "HK1_2026_2027",
            semesterNumber = 1,
            knowledgeBlock = KnowledgeBlock.GENERAL,
            countsInGpa = false,
            countsTowardEarnedCredits = true
        )
        assertTrue(repo.addCourse(pnpCourse))
        repo.addRetakeAttempt("c_pnp101")
        val pnpAttId = repo.observeCourseAttempts().first().first { it.courseId == "c_pnp101" }.id
        repo.saveAssessments(pnpAttId, listOf(AssessmentScore("Quá trình", 50.0, 7.0), AssessmentScore("Cuối kỳ", 50.0, 7.0)))
        val pnpPass1 = repo.observeCourseAttempts().first().first { it.id == pnpAttId }
        assertFalse(pnpPass1.countsTowardGpa)
        assertTrue(pnpPass1.countsAsEarned)
        repo.saveAssessments(pnpAttId, listOf(AssessmentScore("Quá trình", 50.0, 2.0), AssessmentScore("Cuối kỳ", 50.0, 2.0)))
        val pnpFail = repo.observeCourseAttempts().first().first { it.id == pnpAttId }
        assertFalse(pnpFail.countsTowardGpa)
        assertFalse(pnpFail.countsAsEarned)
        repo.saveAssessments(pnpAttId, listOf(AssessmentScore("Quá trình", 50.0, 8.0), AssessmentScore("Cuối kỳ", 50.0, 8.0)))
        val pnpPass2 = repo.observeCourseAttempts().first().first { it.id == pnpAttId }
        assertFalse(pnpPass2.countsTowardGpa)
        assertTrue(pnpPass2.countsAsEarned)

        // Normal failed attempt (4.5 saved under HCMUS >= 5.0) projected under MOET (>= 4.0) MUST flip countsAsEarned=true!
        val normalFailed = CourseAttempt(
            id = "att_normal_45",
            userId = "u1",
            courseId = "c_norm",
            score10 = 4.5,
            score4 = 0.0,
            letterGrade = "F",
            isPassed = false,
            countsTowardGpa = true,
            countsAsEarned = false,
            status = CourseStatus.FAILED
        )
        val projectedMoet = gpaUseCase.projectAttemptsWithScale(
            listOf(normalFailed),
            GradingPolicy.defaultMoetScaleTable()
        ).single()
        assertTrue(projectedMoet.isPassed)
        assertTrue(projectedMoet.countsTowardGpa)
        assertTrue("Normal failed attempt must NOT be blanket-locked to countsAsEarned=false", projectedMoet.countsAsEarned)
    }
}

