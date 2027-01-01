package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.mapper.FirestorePerformanceMapper
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductUiState
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductViewModel
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapUiState
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapViewModel

class FirestorePerformanceMapperTest {

    @Test
    fun `courseToMap and semesterToMap satisfy TV1-TV3 shared academic reference contracts`() {
        val course = Course(
            id = "c_csc13009",
            code = " csc13009 ",
            name = " Phát triển ứng dụng di động ",
            credits = 4,
            semester = " HK1_2026_2027 ",
            semesterNumber = 5,
            isRequired = true,
            knowledgeBlock = KnowledgeBlock.SPECIALIZED
        )
        val cMap = FirestorePerformanceMapper.courseToMap(course)
        assertEquals("CSC13009", cMap["code"])
        assertEquals("CSC13009", cMap["courseCode"])
        assertEquals("Phát triển ứng dụng di động", cMap["courseName"])
        assertEquals("HK1_2026_2027", cMap["semesterId"])
        assertEquals(4, cMap["credits"])

        // Exact v0 seed from firebase/tests/emulator-smoke.mjs:92-94 (no `code` field, only `courseCode`).
        val v0Seed = mapOf<String, Any?>(
            "semesterId" to "demo-semester",
            "courseCode" to "CSC1000",
            "courseName" to "Môn demo",
            "credits" to 3L,
            "status" to "STUDYING"
        )
        val parsedV0 = FirestorePerformanceMapper.mapCourse("demo-course-1", v0Seed)
        assertNotNull(parsedV0)
        assertEquals("demo-course-1", parsedV0?.id)
        assertEquals("CSC1000", parsedV0?.code)
        assertEquals("Môn demo", parsedV0?.name)
        assertEquals("demo-semester", parsedV0?.semester)
        assertEquals(3, parsedV0?.credits)

        val sMap = FirestorePerformanceMapper.semesterToMap("HK1_2026_2027", 5)
        assertEquals("HK1 2026 2027", sMap["label"])
        assertEquals(5, sMap["order"])

        val roundTrip = FirestorePerformanceMapper.mapCourse("c_csc13009", cMap)
        assertEquals("CSC13009", roundTrip?.code)
        assertEquals("Phát triển ứng dụng di động", roundTrip?.name)
        assertEquals("HK1_2026_2027", roundTrip?.semester)
    }

    @Test
    fun `attemptToMap writes exact canonical SCHEMA_V2 fields without legacy keys`() {
        val studyingAttempt = CourseAttempt(
            id = "att_1",
            userId = "u1",
            courseId = "c_csc13009",
            score10 = null,
            score4 = null,
            letterGrade = null,
            isPassed = false,
            countsTowardGpa = false,
            countsAsEarned = false,
            attemptNumber = 1,
            status = CourseStatus.STUDYING,
            assessments = listOf(
                AssessmentScore("Quá trình", 30.0, 8.0),
                AssessmentScore("Cuối kỳ", 70.0, null)
            ),
            semesterId = "HK1_2026_2027",
            credits = 4
        )

        val v2 = FirestorePerformanceMapper.attemptToMap(studyingAttempt)
        assertEquals("c_csc13009", v2["courseId"])
        assertEquals("HK1_2026_2027", v2["semesterId"])
        assertEquals(4, v2["credits"])
        assertNull(v2["finalScore10"])
        assertNull(v2["grade4"])
        assertEquals(false, v2["countsInGpa"])
        assertEquals(false, v2["countsAsEarned"])
        assertEquals("IN_PROGRESS", v2["status"])
        assertEquals(1, v2["attemptNumber"])

        @Suppress("UNCHECKED_CAST")
        val components = v2["components"] as List<Map<String, Any?>>
        assertEquals(2, components.size)
        assertEquals("Quá trình", components[0]["name"])
        assertEquals(30.0, components[0]["weight"])
        assertEquals(8.0, components[0]["score"])
        assertNull(components[1]["score"])

        // Legacy V1 keys MUST NOT be written.
        assertFalse(v2.containsKey("score10"))
        assertFalse(v2.containsKey("score4"))
        assertFalse(v2.containsKey("countsTowardGpa"))
        assertFalse(v2.containsKey("assessments"))
        assertFalse(v2.containsKey("userId"))
        assertFalse(v2.containsKey("isPassed"))

        val plannedMap = FirestorePerformanceMapper.attemptToMap(studyingAttempt.copy(status = CourseStatus.PLANNED))
        assertEquals("IN_PROGRESS", plannedMap["status"])

        val passedMap = FirestorePerformanceMapper.attemptToMap(
            studyingAttempt.copy(score10 = 8.65, score4 = 4.0, letterGrade = "A", isPassed = true, countsTowardGpa = true, countsAsEarned = true, status = CourseStatus.PASSED)
        )
        assertEquals("PASSED", passedMap["status"])
        assertEquals(8.65, passedMap["finalScore10"])
        assertEquals(4.0, passedMap["grade4"])

        val failedMap = FirestorePerformanceMapper.attemptToMap(
            studyingAttempt.copy(score10 = 3.0, score4 = 0.0, letterGrade = "F", isPassed = false, countsTowardGpa = true, countsAsEarned = false, status = CourseStatus.FAILED)
        )
        assertEquals("FAILED", failedMap["status"])
    }

    @Test
    fun `mapAttempt dual-reads canonical V2 and legacy V1 schemas`() {
        val canonicalData = mapOf<String, Any?>(
            "courseId" to "c_csc13009",
            "semesterId" to "HK1_2026_2027",
            "credits" to 4L,
            "finalScore10" to 8.5,
            "grade4" to 4.0,
            "letterGrade" to "A",
            "countsInGpa" to true,
            "countsAsEarned" to true,
            "status" to "PASSED",
            "attemptNumber" to 2L,
            "components" to listOf(
                mapOf("name" to "Quá trình", "weight" to 30.0, "score" to 8.0),
                mapOf("name" to "Cuối kỳ", "weight" to 70.0, "score" to 8.7)
            )
        )
        val parsedV2 = FirestorePerformanceMapper.mapAttempt("att_v2", "u1", canonicalData)
        assertNotNull(parsedV2)
        assertEquals("HK1_2026_2027", parsedV2?.semesterId)
        assertEquals(4, parsedV2?.credits)
        assertEquals(8.5, parsedV2?.score10!!, 0.001)
        assertEquals(4.0, parsedV2.score4!!, 0.001)
        assertTrue(parsedV2.isPassed)
        assertTrue(parsedV2.countsTowardGpa)
        assertTrue(parsedV2.countsAsEarned)
        assertEquals(CourseStatus.PASSED, parsedV2.status)
        assertEquals(2, parsedV2.attemptNumber)
        assertEquals(2, parsedV2.assessments.size)
        assertEquals(30.0, parsedV2.assessments[0].weightPercent, 0.001)
        assertEquals(8.0, parsedV2.assessments[0].score10!!, 0.001)

        val legacyData = mapOf<String, Any?>(
            "courseId" to "demo-course-1",
            "score10" to 6.5,
            "score4" to 2.5,
            "countsTowardGpa" to true,
            "status" to "STUDYING",
            "assessments" to listOf(
                mapOf("name" to "Giữa kỳ", "weightPercent" to 40.0, "score10" to 6.5),
                mapOf("name" to "Cuối kỳ", "weightPercent" to 60.0, "score10" to null)
            )
        )
        val parsedLegacy = FirestorePerformanceMapper.mapAttempt("att_v1", "u1", legacyData)
        assertNotNull(parsedLegacy)
        assertEquals("demo-course-1", parsedLegacy?.courseId)
        assertEquals("", parsedLegacy?.semesterId)
        assertEquals(0, parsedLegacy?.credits)
        assertEquals(6.5, parsedLegacy?.score10!!, 0.001)
        assertEquals(2.5, parsedLegacy.score4!!, 0.001)
        assertTrue(parsedLegacy.countsTowardGpa)
        assertFalse(parsedLegacy.isPassed)
        assertEquals(CourseStatus.STUDYING, parsedLegacy.status)
        assertEquals(2, parsedLegacy.assessments.size)
        assertEquals(40.0, parsedLegacy.assessments[0].weightPercent, 0.001)
        assertEquals(6.5, parsedLegacy.assessments[0].score10!!, 0.001)
        assertNull(parsedLegacy.assessments[1].score10)
    }

    @Test
    fun `RoadmapViewModel uses canonical ID and surfaces persistence failures without fake success`() = runBlocking {
        var capturedCourse: Course? = null
        val failingRepo = object : PerformanceRepository {
            private val courses = MutableStateFlow(
                listOf(Course("c_csc10001", "CSC10001", "NMLT", 4, "HK1", 1))
            )
            override fun observeCourses(): Flow<List<Course>> = courses
            override suspend fun addCourse(course: Course): Boolean {
                capturedCourse = course
                throw IllegalStateException("PERMISSION_DENIED: Firestore blocked")
            }
            override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> = emptyMap()
            override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = flowOf(emptyList())
            override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) = Unit
            override suspend fun addRetakeAttempt(courseId: String) = Unit
            override fun observeGraduationGoal(): Flow<GraduationGoal> = flowOf(GraduationGoal())
            override suspend fun updateGraduationGoal(goal: GraduationGoal) = Unit
            override fun observeConductRecords(): Flow<List<ConductRecord>> = flowOf(emptyList())
            override suspend fun saveConductRecord(record: ConductRecord) = Unit
            override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> = flowOf(emptyList())
            override suspend fun saveConductEntry(entry: ConductEntry) = Unit
            override suspend fun deleteConductEntry(termId: String, entryId: String) = Unit
            override fun observeScenarios(): Flow<List<GpaScenario>> = flowOf(emptyList())
            override suspend fun saveScenario(scenario: GpaScenario) = Unit
            override suspend fun deleteScenario(scenarioId: String) = Unit
            override fun observeGradingPolicy(): Flow<GradingPolicy> = flowOf(GradingPolicy())
            override suspend fun updateGradingPolicy(policy: GradingPolicy) = Unit
            override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> = flowOf(emptyList())
            override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) {
                throw IllegalStateException("PERMISSION_DENIED: Curriculum blocked")
            }
            override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = flowOf(null)
            override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) = Unit
            override fun observeReportVersions(): Flow<List<ReportVersion>> = flowOf(emptyList())
            override suspend fun saveReportVersion(version: ReportVersion) = Unit
        }

        val vm = RoadmapViewModel(failingRepo, Dispatchers.Unconfined)
        vm.addCourse("csc14005", "Xử lý ảnh", "4", "6", true, KnowledgeBlock.SPECIALIZED)

        assertEquals("c_csc14005", capturedCourse?.id)
        val state = vm.uiState.first() as RoadmapUiState.Success
        assertNull(state.data.feedbackMessage)
        assertEquals("PERMISSION_DENIED: Firestore blocked", state.data.validationError)

        // Commit draft must keep draft open and surface error honestly when saveCurriculumVersion fails.
        vm.loadSampleCsvDraft()
        vm.commitImportDraft("CNTT", "K24")
        val afterImport = vm.uiState.first() as RoadmapUiState.Success
        assertNotNull(afterImport.data.importDraft)
        assertNull(afterImport.data.feedbackMessage)
        assertEquals("PERMISSION_DENIED: Curriculum blocked", afterImport.data.validationError)
        vm.dispose()
    }

    @Test
    fun `ConductViewModel reports persistence failure without fake success`() = runBlocking {
        val failingRepo = object : PerformanceRepository {
            override fun observeCourses(): Flow<List<Course>> = flowOf(emptyList())
            override suspend fun addCourse(course: Course): Boolean = false
            override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> = emptyMap()
            override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = flowOf(emptyList())
            override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) = Unit
            override suspend fun addRetakeAttempt(courseId: String) = Unit
            override fun observeGraduationGoal(): Flow<GraduationGoal> = flowOf(GraduationGoal())
            override suspend fun updateGraduationGoal(goal: GraduationGoal) = Unit
            override fun observeConductRecords(): Flow<List<ConductRecord>> = flowOf(emptyList())
            override suspend fun saveConductRecord(record: ConductRecord) {
                throw IllegalStateException("PERMISSION_DENIED: conductTerms")
            }
            override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> = flowOf(emptyList())
            override suspend fun saveConductEntry(entry: ConductEntry) {
                throw IllegalStateException("PERMISSION_DENIED: conductEntries")
            }
            override suspend fun deleteConductEntry(termId: String, entryId: String) = Unit
            override fun observeScenarios(): Flow<List<GpaScenario>> = flowOf(emptyList())
            override suspend fun saveScenario(scenario: GpaScenario) = Unit
            override suspend fun deleteScenario(scenarioId: String) = Unit
            override fun observeGradingPolicy(): Flow<GradingPolicy> = flowOf(GradingPolicy())
            override suspend fun updateGradingPolicy(policy: GradingPolicy) = Unit
            override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> = flowOf(emptyList())
            override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) = Unit
            override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = flowOf(null)
            override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) = Unit
            override fun observeReportVersions(): Flow<List<ReportVersion>> = flowOf(emptyList())
            override suspend fun saveReportVersion(version: ReportVersion) = Unit
        }

        val vm = ConductViewModel(repository = failingRepo, dispatcher = Dispatchers.Unconfined)
        vm.saveSelfAssessment("HK1_2027_2028", "30", "26", "28")
        val state = vm.uiState.first() as ConductUiState.Success
        assertNull(state.data.feedbackMessage)
        assertEquals("PERMISSION_DENIED: conductTerms", state.data.validationError)

        vm.addRubricEntry("c1_1", "Test entry", "", "5", false)
        val afterEntry = vm.uiState.first() as ConductUiState.Success
        assertNull(afterEntry.data.feedbackMessage)
        assertEquals("PERMISSION_DENIED: conductEntries", afterEntry.data.validationError)
        vm.dispose()
    }

    @Test
    fun `V2 mappers satisfy PR 30 firestore rules field contracts`() {
        val scenarioMap = FirestorePerformanceMapper.scenarioToMap(
            GpaScenario("sc_1", "Giả lập", mapOf("c1" to 4.5), simulatedGpa = 3.8, createdAtEpochMs = -5L)
        )
        assertEquals(3.8, scenarioMap["simulatedGpa"])
        assertEquals(0L, scenarioMap["createdAtEpochMs"])
        @Suppress("UNCHECKED_CAST")
        assertEquals(4.0, (scenarioMap["courseScoreOverrides4"] as Map<String, Double>)["c1"])

        val policyMap = FirestorePerformanceMapper.policyToMap(
            GradingPolicy(
                retakePolicy = RetakePolicy.LATEST,
                verifiedWithUniversity = false,
                scaleTable = GradingPolicy.hcmusDraftScaleTable()
            )
        )
        assertEquals("LATEST", policyMap["retakePolicy"])
        assertEquals(false, policyMap["verifiedWithUniversity"])
        // Strictly subset of PR #30 validGradingPolicy allowed keys (updatedAt added by repo).
        assertTrue(setOf("scaleTable", "retakePolicy", "verifiedWithUniversity").containsAll(policyMap.keys))
        val parsedPolicy = FirestorePerformanceMapper.mapPolicy("default", policyMap)
        assertEquals(RetakePolicy.LATEST, parsedPolicy.retakePolicy)
        assertFalse(parsedPolicy.verifiedWithUniversity)
        assertEquals(GradingPolicy.hcmusDraftScaleTable(), parsedPolicy.scaleTable)

        val goalMap = FirestorePerformanceMapper.goalToMap(GraduationGoal(targetGpa = 5.0, totalRequiredCredits = 0))
        assertEquals(4.0, goalMap["targetGpa"])
        assertEquals(1, goalMap["totalRequiredCredits"])

        val reportMap = FirestorePerformanceMapper.reportVersionToMap(
            ReportVersion(
                id = "r1",
                title = "  ",
                fromSemester = "",
                toSemester = "",
                includedSections = emptyList(),
                includeSimulation = true,
                pageCount = 0,
                versionNumber = 0,
                createdAtEpochMs = 100L
            )
        )
        @Suppress("UNCHECKED_CAST")
        val range = reportMap["semesterRange"] as Map<String, String>
        assertEquals("ALL", range["fromSemesterId"])
        assertEquals("ALL", range["toSemesterId"])
        assertEquals(1, reportMap["pageCount"])
        assertEquals(1, reportMap["versionNumber"])
        assertEquals(listOf(ReportSectionKind.GPA_SUMMARY.name), reportMap["includedSections"])

        val auditMap = FirestorePerformanceMapper.degreeAuditToMap(
            DegreeAuditReport(
                id = "a1",
                curriculumVersionId = "",
                allocationStatus = AuditAllocationStatus.OPTIMAL,
                allocationResult = mapOf("CSC1000" to "blk_foundation"),
                blockSummaries = emptyList(),
                unknownRules = emptyList(),
                missingMandatoryCourses = emptyList(),
                totalEarnedCredits = 0,
                totalRequiredCredits = 138,
                computedAtEpochMs = 200L
            )
        )
        assertEquals("constrained-mrv-v2", auditMap["algorithmVersion"])
        assertEquals("default_v1", auditMap["curriculumVersionId"])

        val curriculumMap = FirestorePerformanceMapper.curriculumVersionToMap(
            CurriculumVersion(
                id = "cv_1",
                major = "CNTT",
                cohort = "K24",
                versionNumber = 1,
                sourceType = CurriculumSourceType.CSV,
                items = listOf(Course("demo-course-1", "CSC1000", "Môn demo", 3, "demo-semester", 1))
            )
        )
        assertEquals(1, (curriculumMap["items"] as List<*>).size)
    }
}
