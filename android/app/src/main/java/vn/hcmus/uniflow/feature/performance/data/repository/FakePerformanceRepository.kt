package vn.hcmus.uniflow.feature.performance.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase

class FakePerformanceRepository(
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) : PerformanceRepository {

    private val coursesFlow = MutableStateFlow(seedCourses())
    private val attemptsFlow = MutableStateFlow(seedAttempts())
    private val goalFlow = MutableStateFlow(
        GraduationGoal(
            classification = GraduationClassification.GOOD,
            targetGpa = GraduationClassification.GOOD.minGpa,
            totalRequiredCredits = 138
        )
    )
    private val conductFlow = MutableStateFlow(seedConductRecords())
    private val conductEntriesFlow = MutableStateFlow(seedConductEntries())
    private val scenariosFlow = MutableStateFlow(seedScenarios())
    private val policyFlow = MutableStateFlow(GradingPolicy())
    private val curriculumVersionsFlow = MutableStateFlow<List<CurriculumVersion>>(emptyList())
    private val latestAuditFlow = MutableStateFlow<DegreeAuditReport?>(null)
    private val reportVersionsFlow = MutableStateFlow<List<ReportVersion>>(emptyList())

    override fun observeCourses(): Flow<List<Course>> = coursesFlow.asStateFlow()

    override suspend fun addCourse(course: Course): Boolean {
        val normalizedCode = CourseIdPolicy.normalizeCourseCode(course.code)
        if (coursesFlow.value.any { CourseIdPolicy.normalizeCourseCode(it.code) == normalizedCode }) {
            return false
        }
        val canonicalId = CourseIdPolicy.canonicalCourseId(normalizedCode)
        val occupant = coursesFlow.value.firstOrNull { it.id == canonicalId }
        if (occupant != null) {
            throw IllegalStateException(
                "Xung đột ID tài liệu '$canonicalId': đã thuộc về môn '${occupant.code}', không thể ghi bằng mã '$normalizedCode'."
            )
        }
        coursesFlow.update {
            it + course.copy(
                id = canonicalId,
                code = normalizedCode,
                name = course.name.trim(),
                semester = course.semester.trim()
            )
        }
        return true
    }

    override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> {
        if (courses.isEmpty()) return emptyMap()
        var resolvedMap: Map<String, String> = emptyMap()
        coursesFlow.update { current ->
            val reconciled = CourseIdPolicy.reconcileCoursesByCode(current, courses)
            resolvedMap = reconciled.codeToCourseId
            val updatedById = reconciled.resolvedCourses.associateBy { it.id }
            val merged = current.map { updatedById[it.id] ?: it }
            val existingIds = current.map { it.id }.toSet()
            val added = reconciled.resolvedCourses.filterNot { it.id in existingIds }
            merged + added
        }
        return resolvedMap
    }

    override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = attemptsFlow.asStateFlow()

    override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) {
        val scaleTable = policyFlow.value.scaleTable
        val weighted = gpaUseCase.calculateWeightedScore10(assessments)
        val converted = weighted?.let { gpaUseCase.toScore4AndLetter(it, scaleTable) }
        val courseById = coursesFlow.value.associateBy { it.id }
        attemptsFlow.update { list ->
            list.map { attempt ->
                if (attempt.id != attemptId) return@map attempt
                val course = courseById[attempt.courseId]
                val passed = weighted?.let { gpaUseCase.isPassingScore(it, scaleTable) } ?: false
                val effGpaEligible = (course?.countsInGpa ?: true) && attempt.gpaEligible
                val effEarnedEligible = (course?.countsTowardEarnedCredits ?: true) && attempt.earnedCreditEligible
                attempt.copy(
                    assessments = assessments,
                    score10 = weighted,
                    score4 = converted?.first,
                    letterGrade = converted?.second,
                    isPassed = passed,
                    countsTowardGpa = effGpaEligible && weighted != null,
                    countsAsEarned = effEarnedEligible && passed,
                    gpaEligible = effGpaEligible,
                    earnedCreditEligible = effEarnedEligible,
                    status = when {
                        weighted == null -> CourseStatus.STUDYING
                        passed -> CourseStatus.PASSED
                        else -> CourseStatus.FAILED
                    },
                    semesterId = course?.semester ?: attempt.semesterId,
                    credits = course?.credits ?: attempt.credits
                )
            }
        }
    }

    override suspend fun addRetakeAttempt(courseId: String) {
        val course = coursesFlow.value.firstOrNull { it.id == courseId }
        attemptsFlow.update { list ->
            val nextNumber = (list.filter { it.courseId == courseId }.maxOfOrNull { it.attemptNumber } ?: 0) + 1
            list + CourseAttempt(
                id = "att_${courseId}_$nextNumber",
                userId = "u_hoang",
                courseId = courseId,
                attemptNumber = nextNumber,
                status = CourseStatus.STUDYING,
                countsTowardGpa = false,
                countsAsEarned = false,
                gpaEligible = course?.countsInGpa ?: true,
                earnedCreditEligible = course?.countsTowardEarnedCredits ?: true,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, null),
                    AssessmentScore("Giữa kỳ", 20.0, null),
                    AssessmentScore("Cuối kỳ", 50.0, null)
                ),
                semesterId = course?.semester.orEmpty(),
                credits = course?.credits ?: 0
            )
        }
    }

    override fun observeGraduationGoal(): Flow<GraduationGoal> = goalFlow.asStateFlow()

    override suspend fun updateGraduationGoal(goal: GraduationGoal) {
        goalFlow.value = goal
    }

    override fun observeConductRecords(): Flow<List<ConductRecord>> = conductFlow.asStateFlow()

    override suspend fun saveConductRecord(record: ConductRecord) {
        conductFlow.update { list ->
            val exists = list.any { it.id == record.id }
            if (exists) list.map { if (it.id == record.id) record else it } else list + record
        }
    }

    override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> =
        conductEntriesFlow.map { all -> all.filter { it.termId == termId } }

    override suspend fun saveConductEntry(entry: ConductEntry) {
        conductEntriesFlow.update { current ->
            listOf(entry) + current.filterNot { it.id == entry.id }
        }
    }

    override suspend fun deleteConductEntry(termId: String, entryId: String) {
        conductEntriesFlow.update { current ->
            current.filterNot { it.termId == termId && it.id == entryId }
        }
    }

    override fun observeScenarios(): Flow<List<GpaScenario>> = scenariosFlow.asStateFlow()

    override suspend fun saveScenario(scenario: GpaScenario) {
        scenariosFlow.update { list ->
            val exists = list.any { it.id == scenario.id }
            if (exists) list.map { if (it.id == scenario.id) scenario else it } else list + scenario
        }
    }

    override suspend fun deleteScenario(scenarioId: String) {
        scenariosFlow.update { list -> list.filterNot { it.id == scenarioId } }
    }

    override fun observeGradingPolicy(): Flow<GradingPolicy> = policyFlow.asStateFlow()

    override suspend fun updateGradingPolicy(policy: GradingPolicy) {
        policyFlow.value = policy
    }

    override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> = curriculumVersionsFlow.asStateFlow()

    override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) {
        val reconciled = CourseIdPolicy.reconcileCoursesByCode(coursesFlow.value, version.items)
        val reconciledVersion = version.copy(items = reconciled.resolvedCourses)
        if (replaceCourses && reconciled.resolvedCourses.isNotEmpty()) {
            upsertCoursesReconciled(reconciled.resolvedCourses)
        }
        curriculumVersionsFlow.update { list ->
            listOf(reconciledVersion) + list.filterNot { it.id == reconciledVersion.id }
        }
    }

    override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = latestAuditFlow.asStateFlow()

    override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) {
        latestAuditFlow.value = report
    }

    override fun observeReportVersions(): Flow<List<ReportVersion>> = reportVersionsFlow.asStateFlow()

    override suspend fun saveReportVersion(version: ReportVersion) {
        reportVersionsFlow.update { current ->
            listOf(version) + current.filterNot { it.id == version.id }
        }
    }

    companion object {
        val instance: FakePerformanceRepository by lazy { FakePerformanceRepository() }

        private fun seedScenarios(): List<GpaScenario> = listOf(
            GpaScenario(
                id = "sc_retake_ctdl",
                name = "Cải thiện CTDL lên B+ (3.5)",
                courseScoreOverrides4 = mapOf("c_ctdl" to 3.5),
                simulatedGpa = 3.5,
                createdAtEpochMs = 1L
            )
        )

        private fun seedCourses(): List<Course> = listOf(
            Course("c_nmlt", "CSC10001", "Nhập môn lập trình", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c_vtp1", "MTH10001", "Vi tích phân 1", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.GENERAL),
            Course("c_ktlt", "CSC10002", "Kỹ thuật lập trình", 4, "HK2_2026_2027", 2, true, KnowledgeBlock.FOUNDATION),
            Course("c_trr", "MTH10004", "Toán rời rạc", 4, "HK2_2026_2027", 2, true, KnowledgeBlock.GENERAL),
            Course("c_ctdl", "CSC10004", "Cấu trúc dữ liệu & Giải thuật", 4, "HK1_2027_2028", 3, true, KnowledgeBlock.FOUNDATION),
            Course("c_csdl", "CSC10006", "Cơ sở dữ liệu", 4, "HK2_2027_2028", 4, true, KnowledgeBlock.FOUNDATION),
            Course("c_mad", "CSC13009", "Phát triển ứng dụng di động", 4, "HK1_2028_2029", 5, false, KnowledgeBlock.ELECTIVE),
            Course("c_se", "CSC13002", "Nhập môn Công nghệ phần mềm", 4, "HK1_2028_2029", 5, true, KnowledgeBlock.SPECIALIZED),
            Course("c_ai", "CSC14003", "Cơ sở trí tuệ nhân tạo", 4, "HK2_2028_2029", 6, true, KnowledgeBlock.SPECIALIZED),
            Course("c_da", "CSC13102", "Đồ án chuyên ngành", 4, "HK1_2029_2030", 7, true, KnowledgeBlock.GRADUATION),
            Course("c_kl", "CSC19001", "Khóa luận tốt nghiệp", 10, "HK2_2029_2030", 8, true, KnowledgeBlock.GRADUATION)
        )

        private fun seedAttempts(): List<CourseAttempt> = listOf(
            CourseAttempt(
                id = "att_1",
                userId = "u_hoang",
                courseId = "c_nmlt",
                score10 = 8.5,
                score4 = 4.0,
                letterGrade = "A",
                isPassed = true,
                attemptNumber = 1,
                status = CourseStatus.PASSED,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, 8.5),
                    AssessmentScore("Giữa kỳ", 20.0, 8.0),
                    AssessmentScore("Cuối kỳ", 50.0, 8.7)
                )
            ),
            CourseAttempt(
                id = "att_2",
                userId = "u_hoang",
                courseId = "c_vtp1",
                score10 = 7.2,
                score4 = 3.0,
                letterGrade = "B",
                isPassed = true,
                attemptNumber = 1,
                status = CourseStatus.PASSED,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, 7.0),
                    AssessmentScore("Giữa kỳ", 20.0, 7.0),
                    AssessmentScore("Cuối kỳ", 50.0, 7.4)
                )
            ),
            CourseAttempt(
                id = "att_3",
                userId = "u_hoang",
                courseId = "c_ktlt",
                score10 = 8.0,
                score4 = 3.5,
                letterGrade = "B+",
                isPassed = true,
                attemptNumber = 1,
                status = CourseStatus.PASSED,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, 8.0),
                    AssessmentScore("Giữa kỳ", 20.0, 7.5),
                    AssessmentScore("Cuối kỳ", 50.0, 8.2)
                )
            ),
            CourseAttempt(
                id = "att_4",
                userId = "u_hoang",
                courseId = "c_ctdl",
                score10 = 3.4,
                score4 = 0.0,
                letterGrade = "F",
                isPassed = false,
                attemptNumber = 1,
                status = CourseStatus.FAILED,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, 4.0),
                    AssessmentScore("Giữa kỳ", 20.0, 3.5),
                    AssessmentScore("Cuối kỳ", 50.0, 3.0)
                )
            ),
            CourseAttempt(
                id = "att_5",
                userId = "u_hoang",
                courseId = "c_mad",
                score10 = null,
                score4 = null,
                letterGrade = null,
                isPassed = false,
                countsTowardGpa = false,
                attemptNumber = 1,
                status = CourseStatus.STUDYING,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, 8.0),
                    AssessmentScore("Giữa kỳ", 20.0, 7.5),
                    AssessmentScore("Cuối kỳ", 50.0, null)
                )
            )
        )

        private fun seedConductRecords(): List<ConductRecord> = listOf(
            ConductRecord(
                id = "cr_hk1_2026",
                semesterCode = "HK1_2026_2027",
                studyScore = 28,
                communityScore = 25,
                movementScore = 30
            ),
            ConductRecord(
                id = "cr_hk2_2026",
                semesterCode = "HK2_2026_2027",
                studyScore = 30,
                communityScore = 28,
                movementScore = 34
            )
        )

        private fun seedConductEntries(): List<ConductEntry> = listOf(
            ConductEntry(
                id = "ce_1",
                termId = "HK1_2026_2027",
                criterionId = "c1_1",
                title = "Chuyên cần đầy đủ các môn HK1",
                points = 10.0,
                isOfficial = false
            ),
            ConductEntry(
                id = "ce_2",
                termId = "HK1_2026_2027",
                criterionId = "c2_1",
                title = "Không vi phạm quy chế thi",
                points = 15.0,
                isOfficial = false
            ),
            ConductEntry(
                id = "ce_3",
                termId = "HK1_2026_2027",
                criterionId = "c4_2",
                title = "Ngày hội hiến máu tình nguyện (TV5)",
                activityRefId = "act_hien_mau_2026",
                points = 8.0,
                isOfficial = false
            )
        )
    }
}
