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
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateProgressUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    private val repository: PerformanceRepository = FakePerformanceRepository.instance,
    private val progressUseCase: CalculateProgressUseCase = CalculateProgressUseCase(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<ProgressUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                repository.observeGraduationGoal()
            ) { courses, attempts, goal ->
                if (courses.isEmpty()) {
                    ProgressUiState.Empty("Chưa có dữ liệu chương trình đào tạo để thống kê tiến độ.")
                } else {
                    ProgressUiState.Success(
                        progressUseCase.summarize(
                            courses = courses,
                            attempts = attempts,
                            totalRequiredCredits = goal.totalRequiredCredits
                        )
                    )
                }
            }.catch { emit(ProgressUiState.Error(it.message ?: "Không thể tải tiến độ tốt nghiệp.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, ProgressUiState.Loading)

    fun retry() {
        retryTrigger.value += 1
    }

    fun dispose() {
        scope.cancel()
    }
}
