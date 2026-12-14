package vn.hcmus.uniflow.feature.performance.ui.simulator

import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.ui.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.SimulateGraduationUseCase

class SimulatorViewModel(
    private val repository: PerformanceRepository = FakePerformanceRepository.instance,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase(),
    private val simulateUseCase: SimulateGraduationUseCase = SimulateGraduationUseCase(gpaUseCase)
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<SimulatorUiState> = combine(
        repository.observeCourses(),
        repository.observeCourseAttempts(),
        repository.observeGraduationGoal(),
        retryTrigger
    ) { courses, attempts, goal, _ ->
        if (courses.isEmpty() || attempts.isEmpty()) {
            SimulatorUiState.Empty(UiText(R.string.perf_no_grades))
        } else {
            val simulation = simulateUseCase.simulateForCourses(courses, attempts, goal)
            val semesters = courses
                .filter { course -> attempts.any { it.courseId == course.id && it.countsTowardGpa && it.score4 != null } }
                .map { it.semester }
                .distinct()
            val history = semesters.map { sem ->
                SemesterGpaPoint(
                    semester = sem,
                    gpa = gpaUseCase.calculateSemesterGpa(courses, attempts, sem)
                )
            }
            SimulatorUiState.Success(
                SimulatorContent(
                    goal = goal,
                    simulation = simulation,
                    semesterHistory = history
                )
            )
        }
    }
        .catch { emit(SimulatorUiState.Error(UiText(R.string.perf_gpa_failed))) }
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

    fun retry() {
        retryTrigger.value += 1
    }
}

