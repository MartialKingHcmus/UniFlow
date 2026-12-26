package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseEquivalence
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlockRule
import vn.hcmus.uniflow.feature.performance.domain.model.UnknownRuleItem
import vn.hcmus.uniflow.feature.performance.domain.usecase.DegreeAuditUseCase

class DegreeAuditTest {

    private val useCase = DegreeAuditUseCase()

    @Test
    fun `solves greedy counterexample optimally M2 to A and M1 to B achieving both blocks`() {
        val m1 = Course("c_m1", "M1", "Môn chung M1", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        val m2 = Course("c_m2", "M2", "Môn riêng M2", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        val curriculum = CurriculumVersion(
            id = "cv1",
            major = "CNTT",
            cohort = "K24",
            versionNumber = 1,
            blocks = listOf(
                KnowledgeBlockRule("A", "Khối A", KnowledgeBlock.FOUNDATION, requiredCredits = 4, strictCap = true, eligibleCourseCodes = listOf("M1", "M2")),
                KnowledgeBlockRule("B", "Khối B", KnowledgeBlock.SPECIALIZED, requiredCredits = 4, strictCap = true, eligibleCourseCodes = listOf("M1"))
            ),
            items = listOf(m1, m2)
        )
        val attempts = listOf(
            CourseAttempt("a1", "u1", "c_m1", score10 = 8.0, score4 = 3.5, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a2", "u1", "c_m2", score10 = 8.5, score4 = 4.0, isPassed = true, status = CourseStatus.PASSED)
        )

        val report = useCase.solveDegreeAudit(curriculum, listOf(m1, m2), attempts, totalRequiredCredits = 8)

        assertEquals(AuditAllocationStatus.OPTIMAL, report.allocationStatus)
        assertEquals("A", report.allocationResult["M2"])
        assertEquals("B", report.allocationResult["M1"])
        assertTrue(report.blockSummaries.all { it.status == BlockAuditStatus.PASSED })
        assertEquals(8, report.totalEarnedCredits)
    }

    @Test
    fun `deduplicates equivalent courses and marks overflow beyond strictCap as UNMATCHED`() {
        val oldC = Course("c_old", "CSC101", "Lập trình cũ", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        val newC = Course("c_new", "CSC101E", "Lập trình mới", 4, "HK2", 2, true, KnowledgeBlock.FOUNDATION)
        val extra = Course("c_extra", "CSC999", "Tự chọn thêm", 4, "HK3", 3, false, KnowledgeBlock.ELECTIVE)

        val curriculum = CurriculumVersion(
            id = "cv2",
            major = "CNTT",
            cohort = "K24",
            versionNumber = 1,
            equivalences = listOf(CourseEquivalence("eq_csc101", listOf("CSC101", "CSC101E"))),
            blocks = listOf(
                KnowledgeBlockRule("A", "Cơ sở", KnowledgeBlock.FOUNDATION, requiredCredits = 4, strictCap = true, eligibleCourseCodes = listOf("CSC101", "CSC101E", "CSC999"))
            ),
            items = listOf(oldC, newC, extra)
        )
        val attempts = listOf(
            CourseAttempt("a1", "u1", "c_old", score10 = 7.0, score4 = 3.0, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a2", "u1", "c_new", score10 = 8.5, score4 = 4.0, isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a3", "u1", "c_extra", score10 = 8.0, score4 = 3.5, isPassed = true, status = CourseStatus.PASSED)
        )

        val report = useCase.solveDegreeAudit(
            curriculum = curriculum,
            courses = listOf(oldC, newC, extra),
            realAttempts = attempts,
            totalRequiredCredits = 8,
            externalUnknownRules = listOf(UnknownRuleItem("lang_cert", "Chuẩn Ngoại ngữ", "Chưa xác nhận chứng chỉ trường"))
        )

        // CSC101 and CSC101E share equivalence group -> counted only once (total 8TC across group + CSC999)
        assertEquals(8, report.totalEarnedCredits)
        assertEquals(4, report.blockSummaries.first().earnedCredits)
        assertEquals("UNMATCHED", report.allocationResult["CSC999"])
        assertEquals(1, report.unknownRules.size)
    }

    @Test
    fun `respects maxExpandedStates budget returning HEURISTIC_FALLBACK_BOUNDED and handles 50 courses cleanly`() {
        val courses = (1..20).map { i ->
            Course("c_$i", "C$i", "Môn $i", 4, "HK1", 1, false, KnowledgeBlock.ELECTIVE)
        }
        val attempts = courses.map { c ->
            CourseAttempt("a_${c.id}", "u1", c.id, score10 = 8.0, score4 = 3.5, isPassed = true, status = CourseStatus.PASSED)
        }
        val curriculum = CurriculumVersion(
            id = "cv_bound",
            major = "CNTT",
            cohort = "K24",
            versionNumber = 1,
            blocks = listOf(
                KnowledgeBlockRule("B1", "Tự chọn 1", KnowledgeBlock.ELECTIVE, requiredCredits = 16, strictCap = true, eligibleCourseCodes = courses.map { it.code }),
                KnowledgeBlockRule("B2", "Tự chọn 2", KnowledgeBlock.SPECIALIZED, requiredCredits = 16, strictCap = true, eligibleCourseCodes = courses.map { it.code }),
                KnowledgeBlockRule("B3", "Chờ xác nhận GDQP", KnowledgeBlock.GENERAL, requiredCredits = 4, hasUnknownRule = true)
            ),
            items = courses
        )

        val bounded = useCase.solveDegreeAudit(
            curriculum = curriculum,
            courses = courses,
            realAttempts = attempts,
            totalRequiredCredits = 80,
            maxExpandedStates = 3
        )
        assertEquals(AuditAllocationStatus.HEURISTIC_FALLBACK_BOUNDED, bounded.allocationStatus)
        assertTrue(bounded.blockSummaries.any { it.status == BlockAuditStatus.UNKNOWN_RULE })

        // Stress test 50 courses with default 20_000 state budget
        val largeCourses = (1..50).map { i ->
            val block = if (i % 2 == 0) KnowledgeBlock.FOUNDATION else KnowledgeBlock.SPECIALIZED
            Course("lc_$i", "LC$i", "Môn lớn $i", 3, "HK${(i % 8) + 1}", (i % 8) + 1, true, block)
        }
        val largeAttempts = largeCourses.map {
            CourseAttempt("la_${it.id}", "u1", it.id, score10 = 8.0, score4 = 3.5, isPassed = true, status = CourseStatus.PASSED)
        }
        val largeReport = useCase.solveDegreeAudit(null, largeCourses, largeAttempts, totalRequiredCredits = 150)
        assertEquals(AuditAllocationStatus.OPTIMAL, largeReport.allocationStatus)
        assertEquals(150, largeReport.totalEarnedCredits)
    }
}
