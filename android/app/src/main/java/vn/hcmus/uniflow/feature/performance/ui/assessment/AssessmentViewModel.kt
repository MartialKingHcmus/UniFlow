package vn.hcmus.uniflow.feature.performance.ui.assessment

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class AssessmentViewModel(
    private val repository: PerformanceRepository = PerformanceContainer.currentRepository(),
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val expandedAttemptId = MutableStateFlow<String?>(null)
    private val targetScore10 = MutableStateFlow(8.0)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val validationError = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<AssessmentUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                expandedAttemptId,
                targetScore10,
                combine(feedbackMessage, validationError) { f, e -> f to e }
            ) { courses, attempts, expandedId, target, (feedback, error) ->
                val unstartedCount = courses.count { c -> attempts.none { it.courseId == c.id } }
                if (attempts.isEmpty()) {
                    AssessmentUiState.Empty(
                        message = if (courses.isEmpty()) {
                            "Chưa có kết quả môn học nào."
                        } else {
                            "Đã có ${courses.size} môn trong CTĐT nhưng chưa khởi tạo lượt học."
                        },
                        availableCourseCount = unstartedCount
                    )
                } else {
                    val courseMap = courses.associateBy { it.id }
                    val rows = attempts.mapNotNull { attempt ->
                        val course = courseMap[attempt.courseId] ?: return@mapNotNull null
                        val targetResult = gpaUseCase.calculateNeededAverageForTarget(
                            assessments = attempt.assessments,
                            targetScore10 = target
                        )
                        CourseResultRow(
                            course = course,
                            attempt = attempt,
                            targetResult = targetResult
                        )
                    }
                    if (rows.isEmpty()) {
                        AssessmentUiState.Empty(
                            message = "Chưa có môn học khớp với bảng điểm.",
                            availableCourseCount = unstartedCount
                        )
                    } else {
                        AssessmentUiState.Success(
                            AssessmentContent(
                                rows = rows,
                                expandedAttemptId = expandedId ?: rows.first().attempt.id,
                                targetScore10 = target,
                                unstartedCourseCount = unstartedCount,
                                feedbackMessage = feedback,
                                validationError = error
                            )
                        )
                    }
                }
            }.catch { emit(AssessmentUiState.Error(it.message ?: "Không thể tải bảng điểm môn học.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, AssessmentUiState.Loading)

    fun toggleExpanded(attemptId: String) {
        validationError.value = null
        expandedAttemptId.value = if (expandedAttemptId.value == attemptId) null else attemptId
    }

    fun setTargetScore(score10: Double) {
        if (score10 in 0.0..10.0) {
            targetScore10.value = score10
        }
    }

    fun saveAssessmentDraft(
        attemptId: String,
        names: List<String>,
        weightInputs: List<String>,
        scoreInputs: List<String>
    ) {
        val parsed = mutableListOf<AssessmentScore>()
        for (i in names.indices) {
            val weight = weightInputs.getOrNull(i)?.trim()?.toDoubleOrNull()
            if (weight == null || weight <= 0.0 || weight > 100.0) {
                validationError.value = "Tỷ trọng '${names[i]}' phải nằm trong khoảng 1..100%."
                return
            }
            val rawScore = scoreInputs.getOrNull(i)?.trim().orEmpty()
            val score = if (rawScore.isEmpty()) {
                null
            } else {
                val value = rawScore.toDoubleOrNull()
                if (value == null || value !in 0.0..10.0) {
                    validationError.value = "Điểm '${names[i]}' phải nằm trong khoảng 0.0..10.0."
                    return
                }
                value
            }
            parsed += AssessmentScore(name = names[i], weightPercent = weight, score10 = score)
        }

        if (!gpaUseCase.hasValidWeights(parsed)) {
            validationError.value = "Tổng tỷ trọng các điểm thành phần phải bằng 100%."
            return
        }

        validationError.value = null
        scope.launch {
            runCatching { repository.saveAssessments(attemptId, parsed) }
                .onSuccess { feedbackMessage.value = "Đã lưu điểm thành phần và quy đổi thang 4." }
                .onFailure { err -> validationError.value = err.message ?: "Không thể lưu điểm lên Firestore." }
        }
    }

    fun addRetake(courseId: String) {
        validationError.value = null
        scope.launch {
            runCatching { repository.addRetakeAttempt(courseId) }
                .onSuccess { feedbackMessage.value = "Đã thêm lần học cải thiện / học lại." }
                .onFailure { err -> validationError.value = err.message ?: "Không thể thêm lượt học lại." }
        }
    }

    fun initializeMissingAttempts() {
        validationError.value = null
        scope.launch {
            runCatching {
                val courses = repository.observeCourses().first()
                val startedIds = repository.observeCourseAttempts().first().map { it.courseId }.toSet()
                val missing = courses.filter { it.id !in startedIds }
                missing.forEach { course ->
                    repository.addRetakeAttempt(course.id)
                }
                missing.size
            }.onSuccess { count ->
                if (count > 0) {
                    feedbackMessage.value = "Đã khởi tạo bảng điểm cho $count môn học."
                }
            }.onFailure { err ->
                validationError.value = err.message ?: "Không thể khởi tạo bảng điểm."
            }
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun clearValidationError() {
        validationError.value = null
    }

    fun retry() {
        retryTrigger.value += 1
    }

    fun dispose() {
        scope.cancel()
    }
}
