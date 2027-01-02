package vn.hcmus.uniflow.feature.performance.ui.simulator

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
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GradingScalePreset
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.SimulateGraduationUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class SimulatorViewModel(
    private val repository: PerformanceRepository = PerformanceContainer.currentRepository(),
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase(),
    private val simulateUseCase: SimulateGraduationUseCase = SimulateGraduationUseCase(gpaUseCase),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val retryTrigger = MutableStateFlow(0)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SimulatorUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                combine(repository.observeGraduationGoal(), repository.observeGradingPolicy()) { g, p -> g to p },
                repository.observeScenarios(),
                feedbackMessage
            ) { courses, attempts, (goal, policy), scenarios, feedback ->
                if (courses.isEmpty() || attempts.isEmpty()) {
                    SimulatorUiState.Empty("Chưa có dữ liệu điểm môn học để mô phỏng GPA tốt nghiệp.")
                } else {
                    val previewAttempts = gpaUseCase.projectAttemptsWithScale(attempts, policy.scaleTable, courses)
                    val simulation = simulateUseCase.simulateForCourses(
                        courses = courses,
                        attempts = previewAttempts,
                        goal = goal,
                        retakePolicy = policy.retakePolicy
                    )
                    val semesters = courses
                        .filter { course -> previewAttempts.any { it.courseId == course.id && it.countsTowardGpa && it.score4 != null } }
                        .map { it.semester }
                        .distinct()
                    val history = semesters.map { sem ->
                        SemesterGpaPoint(
                            semester = sem,
                            gpa = gpaUseCase.calculateSemesterGpa(courses, previewAttempts, sem, policy.retakePolicy)
                        )
                    }
                    val computedScenarios = scenarios.map { sc ->
                        val simGpa = gpaUseCase.simulateScenarioGpa(
                            courses = courses,
                            realAttempts = previewAttempts,
                            courseScoreOverrides4 = sc.courseScoreOverrides4,
                            retakePolicy = policy.retakePolicy
                        )
                        sc.copy(simulatedGpa = simGpa)
                    }
                    SimulatorUiState.Success(
                        SimulatorContent(
                            goal = goal,
                            gradingPolicy = policy,
                            simulation = simulation,
                            semesterHistory = history,
                            scenarios = computedScenarios,
                            courses = courses,
                            feedbackMessage = feedback
                        )
                    )
                }
            }.catch { emit(SimulatorUiState.Error(it.message ?: "Không thể tải dữ liệu mô phỏng GPA.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, SimulatorUiState.Loading)

    fun selectClassification(classification: GraduationClassification) {
        scope.launch {
            val current = (uiState.value as? SimulatorUiState.Success)?.data?.goal
            runCatching {
                repository.updateGraduationGoal(
                    GraduationGoal(
                        classification = classification,
                        targetGpa = classification.minGpa,
                        totalRequiredCredits = current?.totalRequiredCredits ?: 138
                    )
                )
            }.onFailure { err ->
                feedbackMessage.value = "Không thể lưu mục tiêu: ${err.message ?: "lỗi Firestore"}"
            }
        }
    }

    fun updateTotalRequiredCredits(totalCredits: Int) {
        if (totalCredits <= 0) return
        scope.launch {
            val current = (uiState.value as? SimulatorUiState.Success)?.data?.goal ?: GraduationGoal()
            runCatching {
                repository.updateGraduationGoal(current.copy(totalRequiredCredits = totalCredits))
            }.onFailure { err ->
                feedbackMessage.value = "Không thể lưu số tín chỉ mục tiêu: ${err.message ?: "lỗi Firestore"}"
            }
        }
    }

    fun selectRetakePolicy(policy: RetakePolicy) {
        scope.launch {
            val current = (uiState.value as? SimulatorUiState.Success)?.data?.gradingPolicy
            runCatching {
                repository.updateGradingPolicy(
                    (current ?: GradingPolicy())
                        .copy(retakePolicy = policy)
                )
            }.onSuccess {
                feedbackMessage.value = "Đang áp dụng quy chế: ${policy.label}"
            }.onFailure { err ->
                feedbackMessage.value = "Không thể lưu quy chế: ${err.message ?: "lỗi Firestore"}"
            }
        }
    }

    fun selectScalePreset(preset: GradingScalePreset) {
        scope.launch {
            val current = (uiState.value as? SimulatorUiState.Success)?.data?.gradingPolicy
            runCatching {
                repository.updateGradingPolicy(
                    (current ?: GradingPolicy()).copy(
                        scaleTable = GradingPolicy.forPreset(preset),
                        verifiedWithUniversity = false
                    )
                )
            }.onSuccess {
                feedbackMessage.value = "Đã chọn thang điểm dự thảo: ${preset.label} (cập nhật preview & áp dụng cho lần lưu điểm mới; không ghi đè điểm/snapshot đã lưu)."
            }.onFailure { err ->
                feedbackMessage.value = "Không thể lưu thang điểm: ${err.message ?: "lỗi Firestore"}"
            }
        }
    }

    fun createScenario(name: String, courseId: String, predictedScore4: Double) {
        val cleanName = name.trim().ifEmpty { "Kịch bản mô phỏng" }
        scope.launch {
            val scenario = GpaScenario(
                id = "sc_${System.currentTimeMillis()}",
                name = cleanName,
                courseScoreOverrides4 = mapOf(courseId to predictedScore4.coerceIn(0.0, 4.0)),
                createdAtEpochMs = System.currentTimeMillis()
            )
            runCatching { repository.saveScenario(scenario) }
                .onSuccess {
                    feedbackMessage.value = "Đã lưu kịch bản '$cleanName' (không ảnh hưởng điểm thật)."
                }
                .onFailure { err ->
                    feedbackMessage.value = "Không thể lưu kịch bản: ${err.message ?: "lỗi Firestore"}"
                }
        }
    }

    fun deleteScenario(scenarioId: String) {
        scope.launch {
            runCatching { repository.deleteScenario(scenarioId) }
                .onSuccess { feedbackMessage.value = "Đã xóa kịch bản mô phỏng." }
                .onFailure { err ->
                    feedbackMessage.value = "Không thể xóa kịch bản: ${err.message ?: "lỗi Firestore"}"
                }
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
