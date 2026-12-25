package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.mapper.FirestorePerformanceMapper
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditSummary
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportMissingItem
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.model.UnknownRuleItem
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

class FirestorePerformanceMapperTest {

    @Test
    fun `courseToMap preserves shared CourseRef keys courseName and semesterId`() {
        val course = Course(
            id = "c_mad",
            code = "csc13009",
            name = "Phát triển ƯD di động",
            credits = 4,
            semester = "HK1_2026_2027",
            semesterNumber = 5,
            isRequired = false,
            knowledgeBlock = KnowledgeBlock.SPECIALIZED,
            prereqCodes = listOf("CSC10002", "CSC10006")
        )
        val raw = FirestorePerformanceMapper.courseToMap(course)

        assertEquals("Phát triển ƯD di động", raw["courseName"])
        assertEquals("HK1_2026_2027", raw["semesterId"])
        assertEquals("CSC13009", raw["code"])

        val roundTrip = FirestorePerformanceMapper.mapCourse("c_mad", raw)
        assertNotNull(roundTrip)
        assertEquals(course.copy(code = "CSC13009"), roundTrip)
    }

    @Test
    fun `attempt round-trip distinguishes null score from zero`() {
        val pending = CourseAttempt(
            id = "att_null",
            userId = "uid1",
            courseId = "c_mad",
            score10 = null,
            score4 = null,
            countsTowardGpa = false,
            countsAsEarned = true,
            status = CourseStatus.STUDYING,
            assessments = listOf(
                AssessmentScore("Quá trình", 40.0, 0.0),
                AssessmentScore("Cuối kỳ", 60.0, null)
            )
        )
        val mapped = FirestorePerformanceMapper.mapAttempt("att_null", "uid1", FirestorePerformanceMapper.attemptToMap(pending))
        assertNotNull(mapped)
        assertNull(mapped!!.score10)
        assertEquals(0.0, mapped.assessments[0].score10!!, 0.001)
        assertNull(mapped.assessments[1].score10)
    }

    @Test
    fun `scenario and grading policy round-trip safely`() {
        val scenario = GpaScenario("sc1", "What-if A", mapOf("c1" to 4.0, "c2" to 3.5), 3.75, 12345L)
        val mappedScenario = FirestorePerformanceMapper.mapScenario("sc1", FirestorePerformanceMapper.scenarioToMap(scenario))
        assertEquals(scenario, mappedScenario)

        val policy = GradingPolicy("default", RetakePolicy.LATEST, verifiedWithUniversity = true)
        val mappedPolicy = FirestorePerformanceMapper.mapPolicy("default", FirestorePerformanceMapper.policyToMap(policy))
        assertTrue(mappedPolicy.verifiedWithUniversity)
        assertEquals(RetakePolicy.LATEST, mappedPolicy.retakePolicy)
    }

    @Test
    fun `conductToMap includes SCHEMA_V2 rubricId, officialScore, maxTotal and version`() {
        val record = ConductRecord("cr_hk1", "HK1_2026_2027", 28, 25, 30)
        val raw = FirestorePerformanceMapper.conductToMap(record, officialScore = 81, version = 2)
        assertEquals("rubric_hcmus_v2", raw["rubricId"])
        assertEquals(83, raw["selfAssessedScore"])
        assertEquals(81, raw["officialScore"])
        assertEquals(100, raw["maxTotal"])
        assertEquals(2, raw["version"])
        assertEquals(record, FirestorePerformanceMapper.mapConduct("cr_hk1", raw))
    }

    @Test
    fun `degreeAudit round-trip preserves blockSummaries, unknownRules and missingMandatoryCourses`() {
        val missingCourse = Course("c_csdl", "CSC10006", "CSDL", 4, "HK2", 2, true, KnowledgeBlock.FOUNDATION)
        val report = DegreeAuditReport(
            id = "audit_1",
            curriculumVersionId = "cv_1",
            allocationStatus = AuditAllocationStatus.OPTIMAL,
            allocationResult = mapOf("CSC10001" to "blk_found"),
            blockSummaries = listOf(
                BlockAuditSummary("blk_found", "Cơ sở ngành", 4, 20, BlockAuditStatus.NOT_MET, listOf("CSC10001"), "Thiếu 16 TC")
            ),
            unknownRules = listOf(
                UnknownRuleItem("ur_eng", "Chuẩn ngoại ngữ", "Chưa có xác nhận")
            ),
            missingMandatoryCourses = listOf(missingCourse),
            totalEarnedCredits = 4,
            totalRequiredCredits = 138,
            computedAtEpochMs = 999L
        )
        val raw = FirestorePerformanceMapper.degreeAuditToMap(report)
        val mapped = FirestorePerformanceMapper.mapDegreeAudit("audit_1", raw)
        assertEquals(report, mapped)
    }

    @Test
    fun `reportVersion round-trip uses SCHEMA_V2 semesterRange and stays legacy compatible`() {
        val version = ReportVersion(
            id = "rep_1",
            title = "Báo cáo HK1",
            fromSemester = "HK1_2026_2027",
            toSemester = "HK2_2026_2027",
            includedSections = listOf(ReportSectionKind.GPA_SUMMARY, ReportSectionKind.DEGREE_AUDIT),
            includeSimulation = true,
            chartSelections = listOf(ReportChartKind.BLOCK_PROGRESS),
            commentary = "Kế hoạch ôn tập",
            missingDataSnapshot = listOf(ReportMissingItem("MISSING_GRADE:CSC10002", "Chưa có điểm")),
            pageCount = 2,
            versionNumber = 3,
            createdAtEpochMs = 555L
        )
        val raw = FirestorePerformanceMapper.reportVersionToMap(version)
        val range = raw["semesterRange"] as Map<*, *>
        assertEquals("HK1_2026_2027", range["fromSemesterId"])
        assertEquals("HK2_2026_2027", range["toSemesterId"])
        assertEquals(version, FirestorePerformanceMapper.mapReportVersion("rep_1", raw))

        // Legacy fallback without semesterRange map
        val legacyRaw = raw - "semesterRange"
        assertEquals(version, FirestorePerformanceMapper.mapReportVersion("rep_1", legacyRaw))
    }
}
