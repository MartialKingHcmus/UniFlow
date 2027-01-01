package vn.hcmus.uniflow.feature.performance.ui.roadmap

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
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository

@OptIn(ExperimentalCoroutinesApi::class)
class RoadmapViewModel(
    private val repository: PerformanceRepository = FakePerformanceRepository.instance,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val selectedBlock = MutableStateFlow<KnowledgeBlock?>(null)
    private val requiredFilter = MutableStateFlow(RequiredFilter.ALL)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val validationError = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<RoadmapUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                selectedBlock,
                requiredFilter,
                combine(feedbackMessage, validationError) { f, e -> f to e }
            ) { courses, attempts, block, reqFilter, (feedback, error) ->
                if (courses.isEmpty()) {
                    RoadmapUiState.Empty(
                        message = "Chưa có môn học nào trong khung chương trình đào tạo.",
                        feedbackMessage = feedback,
                        validationError = error
                    )
                } else {
                    val statusByCourse = resolveStatuses(courses, attempts)
                    val passedCredits = courses
                        .filter { statusByCourse[it.id] == CourseStatus.PASSED }
                        .sumOf { it.credits }

                    val filtered = courses.filter { course ->
                        val blockOk = block == null || course.knowledgeBlock == block
                        val reqOk = when (reqFilter) {
                            RequiredFilter.ALL -> true
                            RequiredFilter.REQUIRED -> course.isRequired
                            RequiredFilter.ELECTIVE -> !course.isRequired
                        }
                        blockOk && reqOk
                    }

                    val items = filtered.map { course ->
                        RoadmapCourseItem(
                            course = course,
                            status = statusByCourse[course.id] ?: CourseStatus.PLANNED
                        )
                    }

                    RoadmapUiState.Success(
                        RoadmapContent(
                            groupedBySemester = items.groupBy { it.course.semesterNumber }.toSortedMap(),
                            selectedBlock = block,
                            requiredFilter = reqFilter,
                            totalCredits = courses.sumOf { it.credits },
                            passedCredits = passedCredits,
                            feedbackMessage = feedback,
                            validationError = error
                        )
                    )
                }
            }.catch { emit(RoadmapUiState.Error(it.message ?: "Không thể tải lộ trình đào tạo.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, RoadmapUiState.Loading)

    fun resolveStatuses(
        courses: List<Course>,
        attempts: List<CourseAttempt>
    ): Map<String, CourseStatus> {
        val grouped = attempts.groupBy { it.courseId }
        return courses.associate { course ->
            val courseAttempts = grouped[course.id].orEmpty()
            val status = when {
                courseAttempts.any { it.isPassed || it.status == CourseStatus.PASSED } -> CourseStatus.PASSED
                courseAttempts.any { it.status == CourseStatus.STUDYING } -> CourseStatus.STUDYING
                courseAttempts.any { it.status == CourseStatus.FAILED } -> CourseStatus.FAILED
                else -> CourseStatus.PLANNED
            }
            course.id to status
        }
    }

    fun selectBlock(block: KnowledgeBlock?) {
        selectedBlock.value = block
    }

    fun selectRequiredFilter(filter: RequiredFilter) {
        requiredFilter.value = filter
    }

    fun addCourse(
        codeText: String,
        nameText: String,
        creditsText: String,
        semesterNumberText: String,
        isRequired: Boolean,
        knowledgeBlock: KnowledgeBlock
    ) {
        val code = codeText.trim().uppercase()
        val name = nameText.trim()
        val credits = creditsText.trim().toIntOrNull()
        val semNum = semesterNumberText.trim().toIntOrNull()

        if (code.isEmpty() || name.isEmpty()) {
            validationError.value = "Vui lòng nhập đầy đủ mã môn và tên môn."
            return
        }
        if (credits == null || credits !in 1..15) {
            validationError.value = "Số tín chỉ phải là số nguyên từ 1 đến 15."
            return
        }
        if (semNum == null || semNum !in 1..8) {
            validationError.value = "Học kỳ phải từ 1 đến 8."
            return
        }

        validationError.value = null
        scope.launch {
            val courseId = runCatching { CourseIdPolicy.canonicalCourseId(code) }
                .getOrElse { err ->
                    validationError.value = err.message ?: "Mã môn học không hợp lệ."
                    return@launch
                }
            runCatching {
                repository.addCourse(
                    Course(
                        id = courseId,
                        code = code,
                        name = name,
                        credits = credits,
                        semester = "HK$semNum",
                        semesterNumber = semNum,
                        isRequired = isRequired,
                        knowledgeBlock = knowledgeBlock
                    )
                )
            }.onSuccess { added ->
                if (added) {
                    feedbackMessage.value = "Đã thêm môn $code vào lộ trình kỳ $semNum."
                } else {
                    validationError.value = "Mã môn $code đã tồn tại trong chương trình."
                }
            }.onFailure { err ->
                validationError.value = err.message ?: "Không thể lưu môn học lên Firestore."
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
