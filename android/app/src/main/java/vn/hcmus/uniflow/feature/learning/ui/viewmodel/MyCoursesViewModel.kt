package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.Semester
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetCourseSummariesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetSemestersUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.filterCourses
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesEffect
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiState

class MyCoursesViewModel(
    private val getSemestersUseCase: GetSemestersUseCase,
    private val getCourseSummariesUseCase: GetCourseSummariesUseCase,
    private val showMockBanner: Boolean = false,
    private val searchDebounceMs: Long = DEFAULT_SEARCH_DEBOUNCE_MS,
    externalScope: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope = externalScope ?: viewModelScope

    private val rawSearchQuery = MutableStateFlow("")
    private var appliedSearchQuery: String = ""
    private var semesters: List<Semester> = emptyList()
    private var activeSemesterId: String? = null
    private var loadedCourses: List<CourseSummary>? = null
    private var lastError: Throwable? = null
    private var loadJob: Job? = null

    private val _uiState = MutableStateFlow<MyCoursesUiState>(
        MyCoursesUiState.Loading(showMockBanner = showMockBanner)
    )
    val uiState: StateFlow<MyCoursesUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<MyCoursesEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<MyCoursesEffect> = _effects.asSharedFlow()

    init {
        observeSearchDebounce()
        loadSemestersAndCourses()
    }

    fun onEvent(event: MyCoursesUiEvent) {
        when (event) {
            is MyCoursesUiEvent.SelectSemester -> selectSemester(event.semesterId)
            is MyCoursesUiEvent.SearchQueryChanged -> updateSearchQuery(event.query)
            MyCoursesUiEvent.ClearSearch -> updateSearchQuery("")
            MyCoursesUiEvent.Retry -> retry()
            is MyCoursesUiEvent.CourseClicked -> {
                _effects.tryEmit(MyCoursesEffect.NavigateToDocumentLibrary(event.courseId))
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeSearchDebounce() {
        val queryFlow = if (searchDebounceMs > 0L) {
            rawSearchQuery.debounce(searchDebounceMs)
        } else {
            rawSearchQuery
        }
        scope.launch {
            queryFlow.collect { query ->
                appliedSearchQuery = query
                recomputeUiStateIfLoaded()
            }
        }
    }

    private fun selectSemester(semesterId: String) {
        if (semesterId == activeSemesterId && lastError == null && loadedCourses != null) {
            return
        }
        activeSemesterId = semesterId
        loadedCourses = null
        lastError = null
        loadCoursesForSelectedSemester()
    }

    private fun updateSearchQuery(query: String) {
        updateUiStateSearchQuery(query)
        rawSearchQuery.value = query
    }

    private fun retry() {
        loadedCourses = null
        lastError = null
        if (semesters.isEmpty() || activeSemesterId == null) {
            loadSemestersAndCourses()
        } else {
            loadCoursesForSelectedSemester()
        }
    }

    private fun loadSemestersAndCourses() {
        loadJob?.cancel()
        emitLoadingState()
        loadJob = scope.launch {
            getSemestersUseCase().collect { result ->
                val loadedSemesters = result.getOrElse { error ->
                    loadedCourses = null
                    lastError = error
                    emitErrorState(error)
                    return@collect
                }
                semesters = loadedSemesters
                if (loadedSemesters.isEmpty()) {
                    activeSemesterId = null
                    loadedCourses = emptyList()
                    lastError = null
                    recomputeUiStateIfLoaded()
                    return@collect
                }
                if (activeSemesterId == null || loadedSemesters.none { it.semesterId == activeSemesterId }) {
                    activeSemesterId = loadedSemesters.first().semesterId
                }
                collectCoursesForActiveSemester()
            }
        }
    }

    private fun loadCoursesForSelectedSemester() {
        loadJob?.cancel()
        emitLoadingState()
        loadJob = scope.launch {
            collectCoursesForActiveSemester()
        }
    }

    private suspend fun collectCoursesForActiveSemester() {
        val semesterId = activeSemesterId ?: return
        emitLoadingState()
        getCourseSummariesUseCase(semesterId).collect { result ->
            val courses = result.getOrElse { error ->
                loadedCourses = null
                lastError = error
                emitErrorState(error)
                return@collect
            }
            lastError = null
            loadedCourses = courses
            recomputeUiStateIfLoaded()
        }
    }

    private fun emitLoadingState() {
        _uiState.value = MyCoursesUiState.Loading(
            semesters = semesters,
            selectedSemesterId = activeSemesterId,
            searchQuery = rawSearchQuery.value,
            showMockBanner = showMockBanner,
        )
    }

    private fun emitErrorState(error: Throwable) {
        val learningException = error as? LearningException
        _uiState.value = MyCoursesUiState.Error(
            semesters = semesters,
            selectedSemesterId = activeSemesterId,
            searchQuery = rawSearchQuery.value,
            showMockBanner = showMockBanner,
            errorCode = learningException?.code,
            message = mapErrorMessage(learningException),
        )
    }

    private fun recomputeUiStateIfLoaded() {
        val courses = loadedCourses ?: return
        if (courses.isEmpty()) {
            _uiState.value = MyCoursesUiState.Empty(
                semesters = semesters,
                selectedSemesterId = activeSemesterId,
                searchQuery = rawSearchQuery.value,
                showMockBanner = showMockBanner,
                reason = MyCoursesEmptyReason.NO_ENROLLED_COURSES,
            )
            return
        }
        val filtered = filterCourses(courses, appliedSearchQuery)
        if (filtered.isEmpty()) {
            _uiState.value = MyCoursesUiState.Empty(
                semesters = semesters,
                selectedSemesterId = activeSemesterId,
                searchQuery = rawSearchQuery.value,
                showMockBanner = showMockBanner,
                reason = MyCoursesEmptyReason.NO_SEARCH_RESULTS,
            )
        } else {
            _uiState.value = MyCoursesUiState.Success(
                semesters = semesters,
                selectedSemesterId = activeSemesterId,
                searchQuery = rawSearchQuery.value,
                showMockBanner = showMockBanner,
                courses = filtered,
            )
        }
    }

    private fun updateUiStateSearchQuery(query: String) {
        _uiState.value = when (val current = _uiState.value) {
            is MyCoursesUiState.Loading -> current.copy(searchQuery = query)
            is MyCoursesUiState.Success -> current.copy(searchQuery = query)
            is MyCoursesUiState.Empty -> current.copy(searchQuery = query)
            is MyCoursesUiState.Error -> current.copy(searchQuery = query)
        }
    }

    private fun mapErrorMessage(exception: LearningException?): String {
        return when (exception?.code) {
            LearningErrorCode.UNAUTHENTICATED -> "Vui lòng đăng nhập lại để xem danh sách môn học."
            LearningErrorCode.PERMISSION_DENIED -> "Bạn không có quyền truy cập dữ liệu học tập này."
            LearningErrorCode.INVALID_ARGUMENT -> "Thông tin học kỳ không hợp lệ."
            LearningErrorCode.NOT_FOUND -> "Không tìm thấy dữ liệu môn học."
            LearningErrorCode.RESOURCE_EXHAUSTED -> "Hệ thống đang bận. Vui lòng thử lại sau."
            LearningErrorCode.UNAVAILABLE -> "Không thể tải dữ liệu môn học. Vui lòng thử lại."
            null -> "Đã có lỗi xảy ra khi tải danh sách môn học. Vui lòng thử lại."
        }
    }

    companion object {
        const val DEFAULT_SEARCH_DEBOUNCE_MS: Long = 250L
    }
}
