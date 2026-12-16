package vn.hcmus.uniflow.feature.academic.ui.timetable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.core.model.SemesterRef
import vn.hcmus.uniflow.core.model.SemesterRepository
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot
import vn.hcmus.uniflow.feature.academic.domain.repository.TimetableRepository
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

sealed interface TimetableUiState {
    data object Loading : TimetableUiState
    data class Ready(
        val semesters: List<SemesterRef>,
        val courses: List<CourseRef>,
        val selectedSemesterId: String?,
        val timetable: TimetableSnapshot,
        val busy: Boolean = false,
        val message: String? = null,
        val mutationFailed: Boolean = false,
    ) : TimetableUiState
    data class Error(val message: String) : TimetableUiState
}

class TimetableViewModel(
    private val uid: String,
    private val semesters: SemesterRepository,
    private val courses: CourseRepository,
    private val timetable: TimetableRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow<TimetableUiState>(TimetableUiState.Loading)
    val state: StateFlow<TimetableUiState> = mutableState
    private var observationJob: Job? = null

    init {
        retry()
    }

    fun retry() {
        observationJob?.cancel()
        mutableState.value = TimetableUiState.Loading
        observationJob = viewModelScope.launch {
            try {
                combine(
                    semesters.observeSemesters(uid), courses.observeCourses(uid), timetable.observe(uid),
                ) { terms, subjects, rows ->
                    Triple(terms, subjects, rows)
                }.collect { (terms, subjects, rows) ->
                    val previous = mutableState.value as? TimetableUiState.Ready
                    val term = previous?.selectedSemesterId?.takeIf { id -> terms.any { it.semesterId == id } }
                        ?: terms.firstOrNull()?.semesterId
                    mutableState.value = TimetableUiState.Ready(
                        terms, subjects, term, rows, previous?.busy ?: false,
                        previous?.message, previous?.mutationFailed ?: false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutableState.value = TimetableUiState.Error(error.localizedMessage ?: "Không tải được thời khóa biểu")
            }
        }
    }

    fun selectSemester(id: String) = updateReady { current ->
        if (current.busy || current.semesters.none { it.semesterId == id }) current
        else current.copy(selectedSemesterId = id, message = null)
    }

    fun validate(draft: ClassSessionDraft, editingId: String? = null): String? {
        DetectScheduleConflict.validate(draft)?.let { return it }
        val current = state.value as? TimetableUiState.Ready ?: return "Chưa tải thời khóa biểu"
        if (draft.semesterId != current.selectedSemesterId) return "Học kỳ đã thay đổi"
        if (current.courses.none { it.courseId == draft.courseId && it.semesterId == draft.semesterId }) {
            return "Môn học không thuộc học kỳ đã chọn"
        }
        val conflicts = DetectScheduleConflict.conflicts(draft, current.timetable, editingId)
        return if (conflicts.isEmpty()) null else "Trùng lịch với ${conflicts.size} ca học đã lưu"
    }

    fun save(draft: ClassSessionDraft, editingId: String?, onSaved: () -> Unit) {
        val warning = validate(draft, editingId)
        if (warning != null) {
            updateReady { it.copy(message = warning, mutationFailed = true) }
            return
        }
        mutate("Đã lưu ca học", onSaved) { timetable.save(uid, draft, editingId) }
    }

    fun delete(sessionId: String, onDeleted: () -> Unit) =
        mutate("Đã xóa ca học", onDeleted) { timetable.delete(uid, sessionId) }

    fun clearMessage() = updateReady { it.copy(message = null, mutationFailed = false) }

    private fun mutate(success: String, onSuccess: () -> Unit, action: suspend () -> Unit) {
        val current = mutableState.value as? TimetableUiState.Ready ?: return
        if (current.busy) return
        mutableState.value = current.copy(busy = true, message = null, mutationFailed = false)
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                updateReady { it.copy(busy = false) }
                throw cancelled
            } catch (error: Exception) {
                updateReady {
                    it.copy(busy = false, message = error.localizedMessage ?: "Không cập nhật được ca học", mutationFailed = true)
                }
                return@launch
            }
            updateReady { it.copy(busy = false, message = success) }
            onSuccess()
        }
    }

    private fun updateReady(update: (TimetableUiState.Ready) -> TimetableUiState.Ready) {
        val current = mutableState.value as? TimetableUiState.Ready ?: return
        mutableState.value = update(current)
    }
}
