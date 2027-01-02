package vn.hcmus.uniflow.feature.performance.ui.report

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.BuildAcademicReportUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.DegreeAuditUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModel(
    private val repository: PerformanceRepository,
    private val reportUseCase: BuildAcademicReportUseCase = BuildAcademicReportUseCase(),
    private val degreeAuditUseCase: DegreeAuditUseCase = DegreeAuditUseCase(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private data class DraftParams(
        val step: Int = 1,
        val title: String = "Báo cáo kết quả học tập & Tiến độ UniFlow",
        val fromSemester: String = "",
        val toSemester: String = "",
        val includedSections: Set<ReportSectionKind> = setOf(
            ReportSectionKind.GPA_SUMMARY,
            ReportSectionKind.COURSE_GRADES,
            ReportSectionKind.DEGREE_AUDIT,
            ReportSectionKind.CONDUCT_SCORE
        ),
        val includeSimulation: Boolean = false,
        val chartSelections: Set<ReportChartKind> = setOf(
            ReportChartKind.SEMESTER_GPA_TREND,
            ReportChartKind.BLOCK_PROGRESS
        ),
        val commentary: String = "",
        val previewPageIndex: Int = 0
    )

    private val draftFlow = MutableStateFlow(DraftParams())
    private val busyFlow = MutableStateFlow(false)
    private val statusFlow = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)
    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            retryTrigger.flatMapLatest {
                val coreFlow = combine(
                    repository.observeCourses(),
                    repository.observeCourseAttempts(),
                    repository.observeConductRecords(),
                    repository.observeScenarios(),
                    repository.observeGradingPolicy()
                ) { courses, attempts, conduct, scenarios, policy ->
                    CoreInputs(courses, attempts, conduct, scenarios, policy)
                }

                val curriculumAndSavedFlow = combine(
                    repository.observeCurriculumVersions(),
                    repository.observeLatestDegreeAudit(),
                    repository.observeReportVersions(),
                    draftFlow
                ) { versions, savedAudit, reportVersions, draft ->
                    ConfigInputs(versions, savedAudit, reportVersions, draft)
                }

                combine(coreFlow, curriculumAndSavedFlow, busyFlow, statusFlow) { core, cfg, isBusy, status ->
                    val semesters = core.courses
                        .sortedBy { it.semesterNumber }
                        .map { it.semester }
                        .distinct()
                    val fromSem = cfg.draft.fromSemester.ifBlank { semesters.firstOrNull() ?: "HK1" }
                    val toSem = cfg.draft.toSemester.ifBlank { semesters.lastOrNull() ?: fromSem }
                    val activeCurriculum = cfg.versions.maxByOrNull { it.versionNumber }
                    val activePolicy = core.policy.retakePolicy
                    // Always compute live preview audit from current data & policy (including active
                    // scaleTable) without mutating persisted attempts or historical snapshots.
                    val previewAttempts = gpaUseCase.projectAttemptsWithScale(core.attempts, core.policy.scaleTable, core.courses)
                    val liveAudit = degreeAuditUseCase.solveDegreeAudit(
                        curriculum = activeCurriculum,
                        courses = core.courses,
                        realAttempts = previewAttempts,
                        retakePolicyOverride = activePolicy
                    )

                    val missing = reportUseCase.computeCompletenessReview(
                        courses = core.courses,
                        attempts = previewAttempts,
                        audit = liveAudit,
                        policy = core.policy
                    )
                    val document = reportUseCase.buildPaginatedReport(
                        title = cfg.draft.title,
                        fromSemester = fromSem,
                        toSemester = toSem,
                        includedSections = cfg.draft.includedSections,
                        includeSimulation = cfg.draft.includeSimulation,
                        chartSelections = cfg.draft.chartSelections,
                        commentary = cfg.draft.commentary,
                        courses = core.courses,
                        attempts = previewAttempts,
                        audit = liveAudit,
                        conductRecords = core.conduct,
                        scenarios = core.scenarios,
                        retakePolicy = activePolicy,
                        gradingPolicy = core.policy,
                        rawAttempts = core.attempts
                    )
                    val safePageIdx = cfg.draft.previewPageIndex.coerceIn(0, (document.pages.size - 1).coerceAtLeast(0))

                    ReportUiState(
                        currentStep = cfg.draft.step,
                        title = cfg.draft.title,
                        fromSemester = fromSem,
                        toSemester = toSem,
                        availableSemesters = semesters,
                        includedSections = cfg.draft.includedSections,
                        includeSimulation = cfg.draft.includeSimulation,
                        chartSelections = cfg.draft.chartSelections,
                        commentary = cfg.draft.commentary,
                        missingItems = missing,
                        document = document,
                        previewPageIndex = safePageIdx,
                        savedVersions = cfg.reportVersions,
                        savedAuditSnapshot = cfg.savedAudit,
                        activeRetakePolicy = activePolicy,
                        activeGradingPolicy = core.policy,
                        isBusy = isBusy,
                        statusMessage = status,
                        errorMessage = null
                    )
                }.catch { err ->
                    emit(
                        ReportUiState(
                            currentStep = draftFlow.value.step,
                            title = draftFlow.value.title,
                            document = null,
                            savedVersions = emptyList(),
                            savedAuditSnapshot = null,
                            isBusy = false,
                            errorMessage = err.message ?: "Không thể tải dữ liệu báo cáo."
                        )
                    )
                }
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun retry() {
        retryTrigger.value += 1
    }

    fun setStep(step: Int) {
        draftFlow.update { it.copy(step = step.coerceIn(1, 5)) }
    }

    fun nextStep() = setStep(draftFlow.value.step + 1)

    fun prevStep() = setStep(draftFlow.value.step - 1)

    fun updateTitle(title: String) {
        draftFlow.update { it.copy(title = title) }
    }

    fun selectFromSemester(sem: String) {
        draftFlow.update { it.copy(fromSemester = sem) }
    }

    fun selectToSemester(sem: String) {
        draftFlow.update { it.copy(toSemester = sem) }
    }

    fun toggleSection(section: ReportSectionKind) {
        draftFlow.update { d ->
            val updated = if (section in d.includedSections) d.includedSections - section else d.includedSections + section
            d.copy(includedSections = updated, previewPageIndex = 0)
        }
    }

    fun setIncludeSimulation(include: Boolean) {
        draftFlow.update { d -> d.copy(includeSimulation = include, previewPageIndex = 0) }
    }

    fun toggleChart(chart: ReportChartKind) {
        draftFlow.update { d ->
            val updated = if (chart in d.chartSelections) d.chartSelections - chart else d.chartSelections + chart
            d.copy(chartSelections = updated, previewPageIndex = 0)
        }
    }

    fun updateCommentary(text: String) {
        draftFlow.update { it.copy(commentary = text) }
    }

    fun applyDefaultCommentaryTemplate() {
        val st = _uiState.value
        val sample = buildString {
            appendLine("Kế hoạch học tập tiếp theo:")
            appendLine("- Tiếp tục cải thiện các môn cơ sở còn dưới B và hoàn thành đúng lộ trình tín chỉ từng học kỳ.")
            if (st.missingItems.isNotEmpty()) {
                appendLine("- Lưu ý còn ${st.missingItems.size} mục dữ liệu cần bổ sung trước khi tổng hợp cuối kỳ.")
            }
        }.trim()
        draftFlow.update { it.copy(commentary = sample, includedSections = it.includedSections + ReportSectionKind.COMMENTARY) }
    }

    fun setPreviewPage(index: Int) {
        val maxIdx = (_uiState.value.document?.pages?.size ?: 1) - 1
        draftFlow.update { it.copy(previewPageIndex = index.coerceIn(0, maxIdx.coerceAtLeast(0))) }
    }

    fun saveReportVersion() {
        val st = _uiState.value
        if (st.errorMessage != null) return
        val doc = st.document ?: return
        val nextNum = (st.savedVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1
        val version = reportUseCase.buildVersionSnapshot(
            title = st.title,
            fromSemester = st.fromSemester,
            toSemester = st.toSemester,
            includedSections = st.includedSections.toList(),
            includeSimulation = st.includeSimulation,
            chartSelections = st.chartSelections.toList(),
            commentary = st.commentary,
            doc = doc,
            versionNumber = nextNum
        ).let { snap ->
            snap.copy(id = "rep_v${snap.versionNumber}_${snap.createdAtEpochMs}")
        }
        scope.launch {
            busyFlow.value = true
            runCatching { repository.saveReportVersion(version) }
                .onSuccess { statusFlow.value = "Đã lưu snapshot Báo cáo v$nextNum (${doc.pages.size} trang A4)." }
                .onFailure { statusFlow.value = it.message ?: "Không thể lưu phiên bản báo cáo." }
            busyFlow.value = false
        }
    }

    fun exportPdfToUri(context: Context, uri: Uri) {
        val st = _uiState.value
        if (st.errorMessage != null) return
        val doc = st.document ?: return
        scope.launch {
            busyFlow.value = true
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    AndroidReportPdfExporter.exportToStream(doc, out).getOrThrow()
                } ?: error("Không thể mở file đích")
            }
            statusFlow.value = result.fold(
                onSuccess = { "Đã xuất PDF A4 (${doc.pages.size} trang) thành công." },
                onFailure = { "Xuất PDF thất bại: ${it.message}" }
            )
            busyFlow.value = false
        }
    }

    fun exportLocalAppPdf(context: Context) {
        val st = _uiState.value
        if (st.errorMessage != null) return
        val doc = st.document ?: return
        val ver = "report_v${(st.savedVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1}_${System.currentTimeMillis()}"
        scope.launch {
            busyFlow.value = true
            val res = AndroidReportPdfExporter.exportToAppFile(context, ver, doc)
            statusFlow.value = res.fold(
                onSuccess = { file -> "Đã lưu bản PDF nội bộ: ${file.name} (${doc.pages.size} trang)" },
                onFailure = { "Lưu PDF thất bại: ${it.message}" }
            )
            busyFlow.value = false
        }
    }

    fun printReport(context: Context) {
        val st = _uiState.value
        if (st.errorMessage != null) return
        val doc = st.document ?: return
        val started = AndroidReportPdfExporter.printReport(context, doc)
        if (!started) {
            statusFlow.value = "Thiết bị không hỗ trợ dịch vụ PrintManager."
        }
    }

    fun clearStatus() {
        statusFlow.value = null
    }

    fun dispose() {
        scope.cancel()
    }

    private data class CoreInputs(
        val courses: List<Course>,
        val attempts: List<CourseAttempt>,
        val conduct: List<ConductRecord>,
        val scenarios: List<GpaScenario>,
        val policy: GradingPolicy
    )

    private data class ConfigInputs(
        val versions: List<CurriculumVersion>,
        val savedAudit: DegreeAuditReport?,
        val reportVersions: List<ReportVersion>,
        val draft: DraftParams
    )
}
