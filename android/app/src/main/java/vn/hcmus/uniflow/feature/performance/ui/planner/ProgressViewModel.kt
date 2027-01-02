package vn.hcmus.uniflow.feature.performance.ui.planner

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.model.UnknownRuleItem
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateProgressUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.DegreeAuditUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    private val repository: PerformanceRepository = PerformanceContainer.currentRepository(),
    private val progressUseCase: CalculateProgressUseCase = CalculateProgressUseCase(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val auditUseCase: DegreeAuditUseCase = DegreeAuditUseCase(),
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val retryTrigger = MutableStateFlow(0)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val manualOverridesFlow = MutableStateFlow<Map<String, String>>(emptyMap())

    val uiState: StateFlow<ProgressUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                combine(repository.observeGraduationGoal(), repository.observeGradingPolicy()) { goal, policy ->
                    goal to policy
                },
                repository.observeCurriculumVersions(),
                combine(feedbackMessage, manualOverridesFlow) { feedback, overrides -> feedback to overrides }
            ) { courses, attempts, (goal, policy), versions, (feedback, overrides) ->
                if (courses.isEmpty()) {
                    ProgressUiState.Empty("Chưa có dữ liệu chương trình đào tạo để thống kê tiến độ.")
                } else {
                    val retakePolicy = policy.retakePolicy
                    val previewAttempts = gpaUseCase.projectAttemptsWithScale(attempts, policy.scaleTable, courses)
                    val summary = progressUseCase.summarize(
                        courses = courses,
                        attempts = previewAttempts,
                        totalRequiredCredits = goal.totalRequiredCredits,
                        retakePolicy = retakePolicy
                    )
                    val attemptsByCourse = previewAttempts.groupBy { it.courseId }
                    val passedCodes = courses.filter { course ->
                        val list = attemptsByCourse[course.id].orEmpty()
                        if (list.isEmpty()) return@filter false
                        when (retakePolicy) {
                            RetakePolicy.BEST -> list.any { (it.isPassed || it.status == CourseStatus.PASSED) && it.countsAsEarned }
                            RetakePolicy.LATEST -> {
                                val latest = list.maxByOrNull { it.attemptNumber } ?: return@filter false
                                (latest.isPassed || latest.status == CourseStatus.PASSED) && latest.countsAsEarned
                            }
                        }
                    }.map { it.code }.toSet()
                    val audit = withContext(computeDispatcher) {
                        auditUseCase.solveDegreeAudit(
                            curriculum = versions.firstOrNull(),
                            courses = courses,
                            realAttempts = previewAttempts,
                            totalRequiredCredits = goal.totalRequiredCredits,
                            externalUnknownRules = listOf(
                                UnknownRuleItem(
                                    ruleId = "grad_external_certs",
                                    title = "Chứng chỉ Ngoại ngữ / GDQP / GDTC",
                                    reason = "Chưa có xác nhận quy chế tốt nghiệp chính thức trên hệ thống."
                                )
                            ),
                            manualOverrides = overrides,
                            retakePolicyOverride = retakePolicy
                        )
                    }
                    ProgressUiState.Success(
                        summary = summary,
                        degreeAudit = audit,
                        manualOverrides = overrides,
                        passedCourseCodes = passedCodes,
                        gradingPolicy = policy,
                        feedbackMessage = feedback
                    )
                }
            }.catch { emit(ProgressUiState.Error(it.message ?: "Không thể tải tiến độ tốt nghiệp.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, ProgressUiState.Loading)

    fun setManualBlockOverride(courseCode: String, blockId: String?) {
        manualOverridesFlow.update { current ->
            if (blockId == null) current - courseCode else current + (courseCode to blockId)
        }
    }

    fun clearManualOverrides() {
        manualOverridesFlow.value = emptyMap()
        feedbackMessage.value = "Đã đặt lại phân bổ khối kiến thức mặc định."
    }

    fun saveAuditSnapshot() {
        val audit = (uiState.value as? ProgressUiState.Success)?.degreeAudit ?: return
        val uniqueAudit = audit.copy(
            id = "audit_${System.currentTimeMillis()}",
            computedAtEpochMs = System.currentTimeMillis()
        )
        scope.launch {
            runCatching { repository.saveDegreeAuditSnapshot(uniqueAudit) }
                .onSuccess { feedbackMessage.value = "Đã lưu snapshot Degree Audit (${uniqueAudit.algorithmVersion})." }
                .onFailure { feedbackMessage.value = "Lưu snapshot thất bại: ${it.message ?: "lỗi Firestore"}" }
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun retry() {
        retryTrigger.value += 1
    }

    fun dispose() {
        scope.cancel()
    }
}
