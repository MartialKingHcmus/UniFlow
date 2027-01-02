package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.flow.first
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.ConductAuditWarningCode
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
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
import vn.hcmus.uniflow.feature.performance.ui.assessment.AssessmentUiState
import vn.hcmus.uniflow.feature.performance.ui.assessment.AssessmentViewModel
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductUiState
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductViewModel
import vn.hcmus.uniflow.feature.performance.ui.planner.ProgressUiState
import vn.hcmus.uniflow.feature.performance.ui.planner.ProgressViewModel
import vn.hcmus.uniflow.feature.performance.ui.report.ReportViewModel
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapUiState
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapViewModel
import vn.hcmus.uniflow.feature.performance.ui.simulator.SimulatorUiState
import vn.hcmus.uniflow.feature.performance.ui.simulator.SimulatorViewModel

class PerformanceViewModelTest {

    private class ToggleableFailingRepository(
        private val delegate: PerformanceRepository = FakePerformanceRepository(),
        var shouldFail: Boolean = false,
        var emptyAttemptsOverride: Boolean = false
    ) : PerformanceRepository {
        private fun <T> guard(block: () -> Flow<T>): Flow<T> =
            if (shouldFail) flow { throw RuntimeException("Offline error") } else block()

        override fun observeCourses(): Flow<List<Course>> = guard { delegate.observeCourses() }
        override suspend fun addCourse(course: Course): Boolean = delegate.addCourse(course)
        override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> =
            delegate.upsertCoursesReconciled(courses)
        override fun observeCourseAttempts(): Flow<List<CourseAttempt>> =
            if (shouldFail) flow { throw RuntimeException("Offline error") }
            else if (emptyAttemptsOverride) flow { emit(emptyList()) }
            else delegate.observeCourseAttempts()

        override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) =
            delegate.saveAssessments(attemptId, assessments)

        override suspend fun addRetakeAttempt(courseId: String) = delegate.addRetakeAttempt(courseId)
        override fun observeGraduationGoal(): Flow<GraduationGoal> = guard { delegate.observeGraduationGoal() }
        override suspend fun updateGraduationGoal(goal: GraduationGoal) = delegate.updateGraduationGoal(goal)
        override fun observeConductRecords(): Flow<List<ConductRecord>> = guard { delegate.observeConductRecords() }
        override suspend fun saveConductRecord(record: ConductRecord) = delegate.saveConductRecord(record)
        override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> =
            guard { delegate.observeConductEntries(termId) }

        override suspend fun saveConductEntry(entry: ConductEntry) = delegate.saveConductEntry(entry)
        override suspend fun deleteConductEntry(termId: String, entryId: String) =
            delegate.deleteConductEntry(termId, entryId)

        override fun observeScenarios(): Flow<List<GpaScenario>> = guard { delegate.observeScenarios() }
        override suspend fun saveScenario(scenario: GpaScenario) = delegate.saveScenario(scenario)
        override suspend fun deleteScenario(scenarioId: String) = delegate.deleteScenario(scenarioId)
        override fun observeGradingPolicy(): Flow<GradingPolicy> = guard { delegate.observeGradingPolicy() }
        override suspend fun updateGradingPolicy(policy: GradingPolicy) = delegate.updateGradingPolicy(policy)
        override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> =
            guard { delegate.observeCurriculumVersions() }

        override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) =
            delegate.saveCurriculumVersion(version, replaceCourses)

        override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> =
            guard { delegate.observeLatestDegreeAudit() }

        override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) =
            delegate.saveDegreeAuditSnapshot(report)

        override fun observeReportVersions(): Flow<List<ReportVersion>> =
            guard { delegate.observeReportVersions() }

        override suspend fun saveReportVersion(version: ReportVersion) =
            delegate.saveReportVersion(version)
    }

    @Test
    fun `roadmap viewModel handles error retry and sample CSV draft commit`() = runBlocking {
        val repo = ToggleableFailingRepository(shouldFail = true)
        val vm = RoadmapViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            assertTrue(vm.uiState.value is RoadmapUiState.Error)

            repo.shouldFail = false
            vm.retry()
            assertTrue(vm.uiState.value is RoadmapUiState.Success)

            vm.loadSampleCsvDraft()
            val draft = (vm.uiState.value as RoadmapUiState.Success).data.importDraft
            assertNotNull(draft)
            assertTrue(draft!!.validation.canCommit)

            vm.commitImportDraft(major = "CNTT", cohort = "K24")
            val after = (vm.uiState.value as RoadmapUiState.Success).data
            assertEquals(null, after.importDraft)
            assertEquals(1, after.curriculumVersions.size)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `assessment viewModel covers empty init, weight validation, save and error retry`() = runBlocking {
        val repo = ToggleableFailingRepository(shouldFail = false, emptyAttemptsOverride = true)
        val vm = AssessmentViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            val emptyState = vm.uiState.value as AssessmentUiState.Empty
            assertTrue(emptyState.availableCourseCount > 0)

            vm.initializeMissingAttempts()
            repo.emptyAttemptsOverride = false
            vm.retry()
            val loaded = vm.uiState.value as AssessmentUiState.Success
            assertTrue(loaded.data.rows.isNotEmpty())

            val firstId = loaded.data.rows.first().attempt.id
            vm.saveAssessmentDraft(
                attemptId = firstId,
                names = listOf("Quá trình", "Cuối kỳ"),
                weightInputs = listOf("40", "40"),
                scoreInputs = listOf("8", "9")
            )
            assertNotNull((vm.uiState.value as AssessmentUiState.Success).data.validationError)

            vm.saveAssessmentDraft(
                attemptId = firstId,
                names = listOf("Quá trình", "Cuối kỳ"),
                weightInputs = listOf("40", "60"),
                scoreInputs = listOf("8", "9")
            )
            assertEquals(null, (vm.uiState.value as AssessmentUiState.Success).data.validationError)

            repo.shouldFail = true
            vm.retry()
            assertTrue(vm.uiState.value is AssessmentUiState.Error)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `simulator viewModel keeps real GPA isolated when managing scenarios and policy`() = runBlocking {
        val repo = ToggleableFailingRepository(shouldFail = true)
        val vm = SimulatorViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            assertTrue(vm.uiState.value is SimulatorUiState.Error)

            repo.shouldFail = false
            vm.retry()
            val initial = (vm.uiState.value as SimulatorUiState.Success).data
            val realGpaBefore = initial.simulation.currentGpa
            val initialScenarioCount = initial.scenarios.size
            val courseId = initial.courses.first().id

            vm.createScenario("Học lại thử", courseId, 4.0)
            val afterAdd = (vm.uiState.value as SimulatorUiState.Success).data
            assertEquals(initialScenarioCount + 1, afterAdd.scenarios.size)
            assertEquals(realGpaBefore, afterAdd.simulation.currentGpa, 0.001)

            vm.selectRetakePolicy(RetakePolicy.LATEST)
            assertEquals(RetakePolicy.LATEST, (vm.uiState.value as SimulatorUiState.Success).data.gradingPolicy.retakePolicy)

            val createdId = afterAdd.scenarios.first { it.name == "Học lại thử" }.id
            vm.deleteScenario(createdId)
            assertEquals(initialScenarioCount, (vm.uiState.value as SimulatorUiState.Success).data.scenarios.size)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `progress viewModel applies and clears manual block overrides and recovers from error`() = runBlocking {
        val repo = ToggleableFailingRepository(shouldFail = true)
        val vm = ProgressViewModel(
            repository = repo,
            dispatcher = Dispatchers.Unconfined,
            computeDispatcher = Dispatchers.Unconfined
        )
        try {
            assertTrue(vm.uiState.value is ProgressUiState.Error)

            repo.shouldFail = false
            vm.retry()
            val success = vm.uiState.value as ProgressUiState.Success
            val code = success.degreeAudit!!.allocationResult.keys.first()
            val targetBlockId = success.degreeAudit!!.blockSummaries.first().blockId

            vm.setManualBlockOverride(code, targetBlockId)
            val overridden = vm.uiState.value as ProgressUiState.Success
            assertEquals(targetBlockId, overridden.manualOverrides[code])

            vm.clearManualOverrides()
            val reset = vm.uiState.value as ProgressUiState.Success
            assertTrue(reset.manualOverrides.isEmpty())
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `conduct viewModel validates negative points, flags missing evidence and deletes entry`() = runBlocking {
        val repo = ToggleableFailingRepository(shouldFail = true)
        val vm = ConductViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            assertTrue(vm.uiState.value is ConductUiState.Error)

            repo.shouldFail = false
            vm.retry()
            val initial = (vm.uiState.value as ConductUiState.Success).data
            val baseCount = initial.entries.size

            vm.addRubricEntry("c1_1", "Sai điểm", "", "-2", false)
            assertNotNull((vm.uiState.value as ConductUiState.Success).data.validationError)

            vm.addRubricEntry("c1_2", "Hội thảo kỹ năng", "act_ws_1", "4", false)
            val afterAdd = (vm.uiState.value as ConductUiState.Success).data
            assertEquals(baseCount + 1, afterAdd.entries.size)
            assertTrue(afterAdd.computation!!.warnings.any { it.code == ConductAuditWarningCode.MISSING_EVIDENCE })

            val newId = afterAdd.entries.first { it.title == "Hội thảo kỹ năng" }.id
            vm.deleteEntry(newId)
            assertEquals(baseCount, (vm.uiState.value as ConductUiState.Success).data.entries.size)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `report viewModel supports 5-step navigation, simulation toggle and version save`() = runBlocking {
        val repo = FakePerformanceRepository()
        val vm = ReportViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            assertEquals(1, vm.uiState.value.currentStep)
            vm.nextStep()
            assertEquals(2, vm.uiState.value.currentStep)
            vm.setStep(5)
            assertEquals(5, vm.uiState.value.currentStep)

            vm.toggleSection(ReportSectionKind.COMMENTARY)
            assertTrue(ReportSectionKind.COMMENTARY in vm.uiState.value.includedSections)

            vm.setIncludeSimulation(true)
            assertTrue(vm.uiState.value.includeSimulation)
            assertTrue(vm.uiState.value.document!!.includeSimulation)

            vm.saveReportVersion()
            assertEquals(1, vm.uiState.value.savedVersions.size)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `performanceContainer returns fake repository when signed out`() {
        assertSame(FakePerformanceRepository.instance, PerformanceContainer.repositoryFor(null))
        assertSame(FakePerformanceRepository.instance, PerformanceContainer.repositoryFor("   "))
    }

    @Test
    fun `report viewModel catches repository error, blocks save, and recovers on retry`() = runBlocking {
        val delegate = FakePerformanceRepository()
        val repo = ToggleableFailingRepository(delegate = delegate, shouldFail = true)
        val vm = ReportViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            val errorState = vm.uiState.value
            assertNotNull(errorState.errorMessage)
            assertNull(errorState.document)

            // Saving while in error state MUST be blocked (no stale snapshot persisted).
            vm.saveReportVersion()
            assertTrue(delegate.observeReportVersions().first().isEmpty())

            repo.shouldFail = false
            vm.retry()
            val recovered = vm.uiState.value
            assertNull(recovered.errorMessage)
            assertNotNull(recovered.document)
            assertTrue(recovered.document!!.pages.isNotEmpty())
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `gradingPolicy BEST vs LATEST stays consistent across simulator 4_3, progress 4_5, and report 4_6`() = runBlocking {
        val course = Course("c_1", "CSC10001", "NMLT", 4, "HK1_2026_2027", 1)
        val attempt1Passed = CourseAttempt(
            id = "att_1",
            userId = "u1",
            courseId = "c_1",
            score10 = 8.5,
            score4 = 4.0,
            letterGrade = "A",
            isPassed = true,
            countsTowardGpa = true,
            countsAsEarned = true,
            attemptNumber = 1,
            status = CourseStatus.PASSED,
            semesterId = "HK1_2026_2027",
            credits = 4
        )
        val attempt2Failed = CourseAttempt(
            id = "att_2",
            userId = "u1",
            courseId = "c_1",
            score10 = 3.0,
            score4 = 0.0,
            letterGrade = "F",
            isPassed = false,
            countsTowardGpa = true,
            countsAsEarned = false,
            attemptNumber = 2,
            status = CourseStatus.FAILED,
            semesterId = "HK1_2026_2027",
            credits = 4
        )
        val coursesFlow = kotlinx.coroutines.flow.MutableStateFlow(listOf(course))
        val attemptsFlow = kotlinx.coroutines.flow.MutableStateFlow(listOf(attempt1Passed, attempt2Failed))
        val policyFlow = kotlinx.coroutines.flow.MutableStateFlow(GradingPolicy(retakePolicy = RetakePolicy.BEST))
        val repo = object : PerformanceRepository {
            override fun observeCourses(): Flow<List<Course>> = coursesFlow
            override suspend fun addCourse(course: Course): Boolean = false
            override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> = emptyMap()
            override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = attemptsFlow
            override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) = Unit
            override suspend fun addRetakeAttempt(courseId: String) = Unit
            override fun observeGraduationGoal(): Flow<GraduationGoal> = kotlinx.coroutines.flow.flowOf(GraduationGoal())
            override suspend fun updateGraduationGoal(goal: GraduationGoal) = Unit
            override fun observeConductRecords(): Flow<List<ConductRecord>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveConductRecord(record: ConductRecord) = Unit
            override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveConductEntry(entry: ConductEntry) = Unit
            override suspend fun deleteConductEntry(termId: String, entryId: String) = Unit
            override fun observeScenarios(): Flow<List<GpaScenario>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveScenario(scenario: GpaScenario) = Unit
            override suspend fun deleteScenario(scenarioId: String) = Unit
            override fun observeGradingPolicy(): Flow<GradingPolicy> = policyFlow
            override suspend fun updateGradingPolicy(policy: GradingPolicy) { policyFlow.value = policy }
            override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) = Unit
            override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = kotlinx.coroutines.flow.flowOf(null)
            override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) = Unit
            override fun observeReportVersions(): Flow<List<ReportVersion>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveReportVersion(version: ReportVersion) = Unit
        }

        val simVm = SimulatorViewModel(repo, dispatcher = Dispatchers.Unconfined)
        val progVm = ProgressViewModel(
            repository = repo,
            dispatcher = Dispatchers.Unconfined,
            computeDispatcher = Dispatchers.Unconfined
        )
        val repVm = ReportViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            // BEST -> 4.0 GPA, 4 earned credits across 4.3, 4.5, and 4.6
            val simBest = (simVm.uiState.value as SimulatorUiState.Success).data.simulation
            val progBest = progVm.uiState.value as ProgressUiState.Success
            val repBestSummary = repVm.uiState.value.document!!.pages
                .flatMap { it.blocks }
                .filterIsInstance<vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock.SummaryCardBlock>()
                .flatMap { it.lines }
            assertEquals(4.0, simBest.currentGpa, 0.01)
            assertEquals(4.0, progBest.summary.cumulativeGpa, 0.01)
            assertEquals(4, progBest.summary.earnedCredits)
            assertEquals(4, progBest.degreeAudit?.totalEarnedCredits)
            assertTrue(repBestSummary.any { it.contains("4.0 / 4.00") })
            assertTrue(repBestSummary.any { it.contains("4 / 138 TC") })

            // Switch to LATEST -> 0.0 GPA, 0 earned credits across 4.3, 4.5, and 4.6
            policyFlow.value = GradingPolicy(retakePolicy = RetakePolicy.LATEST)
            val simLatest = (simVm.uiState.value as SimulatorUiState.Success).data.simulation
            val progLatest = progVm.uiState.value as ProgressUiState.Success
            val repLatestSummary = repVm.uiState.value.document!!.pages
                .flatMap { it.blocks }
                .filterIsInstance<vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock.SummaryCardBlock>()
                .flatMap { it.lines }
            assertEquals(0.0, simLatest.currentGpa, 0.01)
            assertEquals(0.0, progLatest.summary.cumulativeGpa, 0.01)
            assertEquals(0, progLatest.summary.earnedCredits)
            assertEquals(0, progLatest.degreeAudit?.totalEarnedCredits)
            assertTrue(repLatestSummary.any { it.contains("0.0 / 4.00") })
            assertTrue(repLatestSummary.any { it.contains("0 / 138 TC") })
            assertEquals(RetakePolicy.LATEST, repVm.uiState.value.activeRetakePolicy)
        } finally {
            simVm.dispose()
            progVm.dispose()
            repVm.dispose()
        }
    }

    @Test
    fun `report viewModel live preview recomputes when attempts change after saving an audit snapshot`() = runBlocking {
        val repo = FakePerformanceRepository()
        val staleAudit = DegreeAuditReport(
            id = "audit_old_snapshot",
            curriculumVersionId = "cv_1",
            allocationStatus = AuditAllocationStatus.OPTIMAL,
            allocationResult = emptyMap(),
            blockSummaries = emptyList(),
            unknownRules = emptyList(),
            missingMandatoryCourses = emptyList(),
            totalEarnedCredits = 4,
            totalRequiredCredits = 138,
            computedAtEpochMs = 1L
        )
        repo.saveDegreeAuditSnapshot(staleAudit)

        val vm = ReportViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            val beforeSummary = vm.uiState.value.document!!.pages
                .flatMap { it.blocks }
                .filterIsInstance<vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock.SummaryCardBlock>()
                .flatMap { it.lines }
            // Seeded fake repo has 3 passed 4-credit courses = 12 TC (NOT stale 4 TC!).
            assertTrue(beforeSummary.any { it.contains("12 / 138 TC") })
            assertEquals("audit_old_snapshot", vm.uiState.value.savedAuditSnapshot?.id)

            // Now pass att_5 (c_mad, 4 credits) -> live preview must rise to 16 TC while historical snapshot stays 4 TC.
            repo.saveAssessments(
                "att_5",
                listOf(
                    AssessmentScore("Quá trình", 30.0, 9.0),
                    AssessmentScore("Giữa kỳ", 20.0, 8.5),
                    AssessmentScore("Cuối kỳ", 50.0, 9.0)
                )
            )
            val afterSummary = vm.uiState.value.document!!.pages
                .flatMap { it.blocks }
                .filterIsInstance<vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock.SummaryCardBlock>()
                .flatMap { it.lines }
            assertTrue(afterSummary.any { it.contains("16 / 138 TC") })
            assertEquals(4, vm.uiState.value.savedAuditSnapshot?.totalEarnedCredits)
        } finally {
            vm.dispose()
        }
    }

    @Test
    fun `switching scaleTable preset recomputes live preview across 4_3 4_5 4_6 without mutating persisted attempts or snapshots`() = runBlocking {
        val course = Course("c_1", "CSC10001", "NMLT", 4, "HK1_2026_2027", 1)
        val attempt45 = CourseAttempt(
            id = "att_45",
            userId = "u1",
            courseId = "c_1",
            score10 = 4.5,
            score4 = 1.0,
            letterGrade = "D",
            isPassed = true,
            countsTowardGpa = true,
            countsAsEarned = true,
            attemptNumber = 1,
            status = CourseStatus.PASSED,
            semesterId = "HK1_2026_2027",
            credits = 4
        )
        val savedSnapshot = DegreeAuditReport(
            id = "audit_saved_moet",
            curriculumVersionId = "cv_1",
            allocationStatus = AuditAllocationStatus.OPTIMAL,
            allocationResult = mapOf("CSC10001" to "blk_foundation"),
            blockSummaries = emptyList(),
            unknownRules = emptyList(),
            missingMandatoryCourses = emptyList(),
            totalEarnedCredits = 4,
            totalRequiredCredits = 138,
            computedAtEpochMs = 1L
        )
        val coursesFlow = kotlinx.coroutines.flow.MutableStateFlow(listOf(course))
        val attemptsFlow = kotlinx.coroutines.flow.MutableStateFlow(listOf(attempt45))
        val policyFlow = kotlinx.coroutines.flow.MutableStateFlow(
            GradingPolicy(scaleTable = GradingPolicy.defaultMoetScaleTable(), verifiedWithUniversity = false)
        )
        val snapshotFlow = kotlinx.coroutines.flow.MutableStateFlow<DegreeAuditReport?>(savedSnapshot)
        val repo = object : PerformanceRepository {
            override fun observeCourses(): Flow<List<Course>> = coursesFlow
            override suspend fun addCourse(course: Course): Boolean = false
            override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> = emptyMap()
            override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = attemptsFlow
            override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) = Unit
            override suspend fun addRetakeAttempt(courseId: String) = Unit
            override fun observeGraduationGoal(): Flow<GraduationGoal> = kotlinx.coroutines.flow.flowOf(GraduationGoal())
            override suspend fun updateGraduationGoal(goal: GraduationGoal) = Unit
            override fun observeConductRecords(): Flow<List<ConductRecord>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveConductRecord(record: ConductRecord) = Unit
            override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveConductEntry(entry: ConductEntry) = Unit
            override suspend fun deleteConductEntry(termId: String, entryId: String) = Unit
            override fun observeScenarios(): Flow<List<GpaScenario>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveScenario(scenario: GpaScenario) = Unit
            override suspend fun deleteScenario(scenarioId: String) = Unit
            override fun observeGradingPolicy(): Flow<GradingPolicy> = policyFlow
            override suspend fun updateGradingPolicy(policy: GradingPolicy) { policyFlow.value = policy }
            override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) = Unit
            override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = snapshotFlow
            override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) { snapshotFlow.value = report }
            override fun observeReportVersions(): Flow<List<ReportVersion>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun saveReportVersion(version: ReportVersion) = Unit
        }

        val simVm = SimulatorViewModel(repo, dispatcher = Dispatchers.Unconfined)
        val progVm = ProgressViewModel(
            repository = repo,
            dispatcher = Dispatchers.Unconfined,
            computeDispatcher = Dispatchers.Unconfined
        )
        val repVm = ReportViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        try {
            // Under MOET draft (>= 4.0 pass): 4.5 -> 1.0 GPA, 4 earned credits
            val simMoet = (simVm.uiState.value as SimulatorUiState.Success).data.simulation
            val progMoet = progVm.uiState.value as ProgressUiState.Success
            val repMoetSummary = repVm.uiState.value.document!!.pages
                .flatMap { it.blocks }
                .filterIsInstance<vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock.SummaryCardBlock>()
                .flatMap { it.lines }
            assertEquals(1.0, simMoet.currentGpa, 0.01)
            assertEquals(4, simMoet.earnedCredits)
            assertEquals(1.0, progMoet.summary.cumulativeGpa, 0.01)
            assertEquals(4, progMoet.summary.earnedCredits)
            assertTrue(repMoetSummary.any { it.contains("1.0 / 4.00") })
            assertTrue(repMoetSummary.any { it.contains("4 / 138 TC") })

            // Switch to HCMUS draft (>= 5.0 pass) via SimulatorViewModel: preview drops to 0.0 / 0 TC
            simVm.selectScalePreset(vn.hcmus.uniflow.feature.performance.domain.model.GradingScalePreset.HCMUS_PASS_5_0)
            val simHcmus = (simVm.uiState.value as SimulatorUiState.Success).data.simulation
            val progHcmus = progVm.uiState.value as ProgressUiState.Success
            val repHcmusSummary = repVm.uiState.value.document!!.pages
                .flatMap { it.blocks }
                .filterIsInstance<vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock.SummaryCardBlock>()
                .flatMap { it.lines }
            assertEquals(0.0, simHcmus.currentGpa, 0.01)
            assertEquals(0, simHcmus.earnedCredits)
            assertEquals(0.0, progHcmus.summary.cumulativeGpa, 0.01)
            assertEquals(0, progHcmus.summary.earnedCredits)
            assertEquals(0, progHcmus.degreeAudit?.totalEarnedCredits)
            assertTrue(repHcmusSummary.any { it.contains("0.0 / 4.00") })
            assertTrue(repHcmusSummary.any { it.contains("0 / 138 TC") })

            // Persisted attempt AND saved snapshot MUST stay untouched!
            val persistedAttempt = attemptsFlow.value.single()
            assertEquals(1.0, persistedAttempt.score4!!, 0.01)
            assertEquals("D", persistedAttempt.letterGrade)
            assertTrue(persistedAttempt.isPassed)
            assertEquals(4, snapshotFlow.value?.totalEarnedCredits)
            assertEquals(false, policyFlow.value.verifiedWithUniversity)
            // Draft preset label propagates to both 4.5 ProgressViewModel and 4.6 ReportViewModel,
            // and ReportViewModel separates raw saved baseline (1.0 / 4 TC) from draft preview (0.0 / 0 TC)!
            assertTrue(progHcmus.gradingPolicy.presetDisplayLabel().contains("DỰ THẢO"))
            assertTrue(repVm.uiState.value.activeGradingPolicy.presetDisplayLabel().contains("DỰ THẢO"))
            assertTrue(repHcmusSummary.any { it.contains("GPA ước tính theo thang điểm dự thảo") })
            assertTrue(repHcmusSummary.any { it.contains("Số gốc đã lưu") && it.contains("1.0") && it.contains("4 TC") })
            assertTrue(repHcmusSummary.any { it.contains("DỰ THẢO") })
            assertTrue(repVm.uiState.value.missingItems.any { it.code == "UNVERIFIED_GRADING_POLICY" })
        } finally {
            simVm.dispose()
            progVm.dispose()
            repVm.dispose()
        }
    }
}
