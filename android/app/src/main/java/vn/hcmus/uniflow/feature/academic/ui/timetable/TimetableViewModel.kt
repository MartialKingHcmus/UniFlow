package vn.hcmus.uniflow.feature.academic.ui.timetable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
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
    private val externalScope: CoroutineScope? = null,
) : ViewModel() {
    private val scope: CoroutineScope
        get() = externalScope ?: viewModelScope
    private val mutableState = MutableStateFlow<TimetableUiState>(TimetableUiState.Loading)
    val state: StateFlow<TimetableUiState> = mutableState
    private var observationJob: Job? = null
    private var lastSelectedSemesterId: String? = null

    init {
        retry()
    }

    fun retry() {
        if ((mutableState.value as? TimetableUiState.Ready)?.busy == true) return
        observationJob?.cancel()
        mutableState.value = TimetableUiState.Loading
        observationJob = scope.launch {
            try {
                combine(
                    semesters.observeSemesters(uid), courses.observeCourses(uid), timetable.observe(uid),
                ) { terms, subjects, rows ->
                    Triple(terms, subjects, rows)
                }.collect { (terms, subjects, rows) ->
                    val previous = mutableState.value as? TimetableUiState.Ready
                    val preferred = previous?.selectedSemesterId ?: lastSelectedSemesterId
                    val term = preferred?.takeIf { id -> terms.any { it.semesterId == id } }
                        ?: terms.firstOrNull()?.semesterId
                    lastSelectedSemesterId = term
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
        else {
            lastSelectedSemesterId = id
            current.copy(selectedSemesterId = id, message = null, mutationFailed = false)
        }
    }

    fun conflictWarning(draft: ClassSessionDraft, editingId: String? = null): String? {
        if (DetectScheduleConflict.validate(draft) != null) return null
        val current = state.value as? TimetableUiState.Ready ?: return null
        val conflicts = DetectScheduleConflict.conflicts(draft, current.timetable, editingId)
        if (conflicts.isEmpty()) return null
        val details = conflicts.mapNotNull { id ->
            val session = current.timetable.classes.firstOrNull { it.id == id }
            if (session != null) {
                val name = current.courses.firstOrNull { it.courseId == session.schedule.courseId }?.name
                    ?: session.schedule.courseId
                "$name (${formatMinute(session.schedule.startMinute)}–${formatMinute(session.schedule.endMinute)})"
            } else {
                current.timetable.legacy.firstOrNull { it.id == id }?.title
            }
        }
        val suffix = if (details.isEmpty()) "" else ": ${details.joinToString(", ")}"
        return "Trùng lịch với ${conflicts.size} ca học đã lưu$suffix"
    }

    fun validate(draft: ClassSessionDraft, editingId: String? = null): String? {
        DetectScheduleConflict.validate(draft)?.let { return it }
        val current = state.value as? TimetableUiState.Ready ?: return "Chưa tải thời khóa biểu"
        if (draft.semesterId != current.selectedSemesterId) return "Học kỳ đã thay đổi"
        if (current.courses.none { it.courseId == draft.courseId && it.semesterId == draft.semesterId }) {
            return "Môn học không thuộc học kỳ đã chọn"
        }
        return conflictWarning(draft, editingId)
    }

    fun save(draft: ClassSessionDraft, editingId: String?, expectedVersion: Long? = null, onSaved: () -> Unit) {
        val normalized = draft.copy(
            room = draft.room.trim(),
            effectiveFrom = draft.effectiveFrom.trim(),
            effectiveUntil = draft.effectiveUntil.trim(),
            timezone = draft.timezone.trim(),
        )
        val warning = validate(normalized, editingId)
        if (warning != null) {
            updateReady { it.copy(message = warning, mutationFailed = true) }
            return
        }
        val courseTitle = (mutableState.value as? TimetableUiState.Ready)
            ?.courses
            ?.firstOrNull { it.courseId == normalized.courseId }
            ?.name
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "Lịch học"
        mutate("Đã lưu ca học", onSaved) { timetable.save(uid, normalized, editingId, courseTitle, expectedVersion) }
    }

    fun delete(sessionId: String, onDeleted: () -> Unit) =
        mutate("Đã xóa ca học", onDeleted) { timetable.delete(uid, sessionId) }

    fun clearMessage() = updateReady { it.copy(message = null, mutationFailed = false) }

    private fun mutate(success: String, onSuccess: () -> Unit, action: suspend () -> Unit) {
        val current = mutableState.value as? TimetableUiState.Ready ?: return
        if (current.busy) return
        mutableState.value = current.copy(busy = true, message = null, mutationFailed = false)
        scope.launch {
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
            updateReady { it.copy(busy = false, message = success, mutationFailed = false) }
            onSuccess()
        }
    }

    private fun updateReady(update: (TimetableUiState.Ready) -> TimetableUiState.Ready) {
        val current = mutableState.value as? TimetableUiState.Ready ?: return
        mutableState.value = update(current)
    }

    private fun formatMinute(value: Int): String = "%02d:%02d".format(Locale.ROOT, value / 60, value % 60)
}
