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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.UnknownRuleItem
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateProgressUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.DegreeAuditUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    private val repository: PerformanceRepository = PerformanceContainer.currentRepository(),
    private val progressUseCase: CalculateProgressUseCase = CalculateProgressUseCase(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val auditUseCase: DegreeAuditUseCase = DegreeAuditUseCase(),
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val retryTrigger = MutableStateFlow(0)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProgressUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                repository.observeGraduationGoal(),
                repository.observeCurriculumVersions(),
                feedbackMessage
            ) { courses, attempts, goal, versions, feedback ->
                if (courses.isEmpty()) {
                    ProgressUiState.Empty("Chưa có dữ liệu chương trình đào tạo để thống kê tiến độ.")
                } else {
                    val summary = progressUseCase.summarize(
                        courses = courses,
                        attempts = attempts,
                        totalRequiredCredits = goal.totalRequiredCredits
                    )
                    val audit = withContext(computeDispatcher) {
                        auditUseCase.solveDegreeAudit(
                            curriculum = versions.firstOrNull(),
                            courses = courses,
                            realAttempts = attempts,
                            totalRequiredCredits = goal.totalRequiredCredits,
                            externalUnknownRules = listOf(
                                UnknownRuleItem(
                                    ruleId = "grad_external_certs",
                                    title = "Chứng chỉ Ngoại ngữ / GDQP / GDTC",
                                    reason = "Chưa có xác nhận quy chế tốt nghiệp chính thức trên hệ thống."
                                )
                            )
                        )
                    }
                    ProgressUiState.Success(
                        summary = summary,
                        degreeAudit = audit,
                        feedbackMessage = feedback
                    )
                }
            }.catch { emit(ProgressUiState.Error(it.message ?: "Không thể tải tiến độ tốt nghiệp.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, ProgressUiState.Loading)

    fun saveAuditSnapshot() {
        val audit = (uiState.value as? ProgressUiState.Success)?.degreeAudit ?: return
        scope.launch {
            runCatching { repository.saveDegreeAuditSnapshot(audit) }
                .onSuccess { feedbackMessage.value = "Đã lưu snapshot Degree Audit (${audit.algorithmVersion})." }
                .onFailure { feedbackMessage.value = "Lưu snapshot thất bại: ${it.message ?: "lỗi mạng"}" }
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
