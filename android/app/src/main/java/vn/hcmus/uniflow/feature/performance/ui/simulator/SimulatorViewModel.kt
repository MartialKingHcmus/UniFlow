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
                    val simulation = simulateUseCase.simulateForCourses(
                        courses = courses,
                        attempts = attempts,
                        goal = goal,
                        retakePolicy = policy.retakePolicy
                    )
                    val semesters = courses
                        .filter { course -> attempts.any { it.courseId == course.id && it.countsTowardGpa && it.score4 != null } }
                        .map { it.semester }
                        .distinct()
                    val history = semesters.map { sem ->
                        SemesterGpaPoint(
                            semester = sem,
                            gpa = gpaUseCase.calculateSemesterGpa(courses, attempts, sem, policy.retakePolicy)
                        )
                    }
                    val computedScenarios = scenarios.map { sc ->
                        val simGpa = gpaUseCase.simulateScenarioGpa(
                            courses = courses,
                            realAttempts = attempts,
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
            repository.updateGraduationGoal(
                GraduationGoal(
                    classification = classification,
                    targetGpa = classification.minGpa,
                    totalRequiredCredits = current?.totalRequiredCredits ?: 138
                )
            )
        }
    }

    fun updateTotalRequiredCredits(totalCredits: Int) {
        if (totalCredits <= 0) return
        scope.launch {
            val current = (uiState.value as? SimulatorUiState.Success)?.data?.goal ?: GraduationGoal()
            repository.updateGraduationGoal(current.copy(totalRequiredCredits = totalCredits))
        }
    }

    fun selectRetakePolicy(policy: RetakePolicy) {
        scope.launch {
            val current = (uiState.value as? SimulatorUiState.Success)?.data?.gradingPolicy
            repository.updateGradingPolicy(
                (current ?: vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy())
                    .copy(retakePolicy = policy)
            )
            feedbackMessage.value = "Đang áp dụng quy chế: ${policy.label}"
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
            repository.saveScenario(scenario)
            feedbackMessage.value = "Đã lưu kịch bản '$cleanName' (không ảnh hưởng điểm thật)."
        }
    }

    fun deleteScenario(scenarioId: String) {
        scope.launch {
            repository.deleteScenario(scenarioId)
            feedbackMessage.value = "Đã xóa kịch bản mô phỏng."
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
