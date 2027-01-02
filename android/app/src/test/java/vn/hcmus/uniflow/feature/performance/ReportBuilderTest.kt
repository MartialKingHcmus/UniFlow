package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.usecase.BuildAcademicReportUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock

class ReportBuilderTest {

    private val useCase = BuildAcademicReportUseCase()

    @Test
    fun `30-row grade table paginates cleanly across A4 pages with repeated header and disclaimer`() {
        val courses = (1..32).map { i ->
            Course("c_$i", "CSC10$i", "Môn học tiếng Việt có dấu $i", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        }
        val attempts = courses.map { c ->
            CourseAttempt("a_${c.id}", "u1", c.id, score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true)
        }

        val doc = useCase.buildPaginatedReport(
            title = "Báo cáo học tập HK1",
            fromSemester = "HK1",
            toSemester = "HK4",
            includedSections = setOf(ReportSectionKind.GPA_SUMMARY, ReportSectionKind.COURSE_GRADES, ReportSectionKind.COMMENTARY),
            includeSimulation = true,
            chartSelections = setOf(ReportChartKind.SEMESTER_GPA_TREND),
            commentary = "Phấn đấu giữ GPA >= 3.5",
            courses = courses,
            attempts = attempts,
            audit = null,
            conductRecords = emptyList(),
            scenarios = listOf(GpaScenario("s1", "Kịch bản A", mapOf("c_1" to 4.0), simulatedGpa = 3.65))
        )

        assertTrue(doc.pages.size >= 2)
        val allTables = doc.pages.flatMap { it.blocks }.filterIsInstance<ReportLayoutBlock.TableChunkBlock>()
        assertTrue(allTables.any { it.title.contains("(tiếp)") && it.headers.contains("Mã môn") })
        assertTrue(allTables.any { it.isSimulation && it.title.contains("[MÔ PHỎNG]") })
        doc.pages.forEachIndexed { idx, page ->
            assertTrue(page.footerText.contains("Trang ${idx + 1}/${doc.pages.size}"))
            assertTrue(page.footerText.contains(BuildAcademicReportUseCase.OFFICIAL_DISCLAIMER))
        }
    }

    @Test
    fun `oversized commentary block splits safely without infinite loop and flags missing grades`() {
        val longText = (1..120).joinToString(" ") { "Nhận xét chi tiết học kỳ tiến độ tốt nghiệp." }
        val courses = listOf(Course("c1", "CSC13009", "Di động", 4, "HK5", 5, true, KnowledgeBlock.SPECIALIZED))
        val attempts = listOf(CourseAttempt("a1", "u1", "c1", score10 = null, score4 = null))

        val doc = useCase.buildPaginatedReport(
            title = "Báo cáo có thiếu điểm",
            fromSemester = "HK1",
            toSemester = "HK5",
            includedSections = setOf(ReportSectionKind.COMMENTARY),
            includeSimulation = false,
            chartSelections = emptySet(),
            commentary = longText,
            courses = courses,
            attempts = attempts,
            audit = null,
            conductRecords = emptyList(),
            scenarios = emptyList()
        )

        assertTrue(doc.pages.isNotEmpty())
        assertEquals(1, doc.missingItems.size)
        assertTrue(doc.missingItems.first().code.contains("CSC13009"))
    }

    @Test
    fun `report summary displays draft preset label when unverified and omits draft tag when verified`() {
        val courses = listOf(Course("c1", "CSC10001", "NMLT", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION))
        val attempts = listOf(CourseAttempt("a1", "u1", "c1", score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true))

        val draftPolicy = GradingPolicy(
            scaleTable = GradingPolicy.hcmusDraftScaleTable(),
            verifiedWithUniversity = false
        )
        val draftDoc = useCase.buildPaginatedReport(
            title = "Báo cáo dự thảo",
            fromSemester = "HK1",
            toSemester = "HK1",
            includedSections = setOf(ReportSectionKind.GPA_SUMMARY),
            includeSimulation = false,
            chartSelections = emptySet(),
            commentary = "",
            courses = courses,
            attempts = listOf(CourseAttempt("a1", "u1", "c1", score10 = 4.5, score4 = 0.0, letterGrade = "F", isPassed = false)),
            audit = null,
            conductRecords = emptyList(),
            scenarios = emptyList(),
            gradingPolicy = draftPolicy,
            rawAttempts = listOf(CourseAttempt("a1", "u1", "c1", score10 = 4.5, score4 = 1.0, letterGrade = "D", isPassed = true))
        )
        val draftLines = draftDoc.pages.flatMap { it.blocks }
            .filterIsInstance<ReportLayoutBlock.SummaryCardBlock>()
            .flatMap { it.lines }
        assertTrue(draftLines.any { it.contains("GPA ước tính theo thang điểm dự thảo") })
        assertFalse(draftLines.any { it.contains("GPA tích lũy thực tế") })
        assertTrue(draftLines.any { it.contains("Số gốc đã lưu") && it.contains("1.0") && it.contains("4 TC") })
        assertTrue(draftLines.any { it.contains("HCMUS") && it.contains("DỰ THẢO") })

        val draftMissing = useCase.computeCompletenessReview(courses, attempts, null, draftPolicy)
        assertTrue(draftMissing.any { it.code == "UNVERIFIED_GRADING_POLICY" })

        val verifiedPolicy = draftPolicy.copy(verifiedWithUniversity = true)
        val verifiedDoc = useCase.buildPaginatedReport(
            title = "Báo cáo chính thức",
            fromSemester = "HK1",
            toSemester = "HK1",
            includedSections = setOf(ReportSectionKind.GPA_SUMMARY),
            includeSimulation = false,
            chartSelections = emptySet(),
            commentary = "",
            courses = courses,
            attempts = attempts,
            audit = null,
            conductRecords = emptyList(),
            scenarios = emptyList(),
            gradingPolicy = verifiedPolicy
        )
        val verifiedLines = verifiedDoc.pages.flatMap { it.blocks }
            .filterIsInstance<ReportLayoutBlock.SummaryCardBlock>()
            .flatMap { it.lines }
        assertTrue(verifiedLines.any { it.contains("GPA tích lũy thực tế") })
        assertFalse(verifiedLines.any { it.contains("DỰ THẢO") })
    }
}
