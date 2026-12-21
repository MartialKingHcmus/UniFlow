package vn.hcmus.uniflow.feature.project.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.feature.project.data.ProjectRepository
import vn.hcmus.uniflow.feature.project.domain.*
import java.util.UUID
import vn.hcmus.uniflow.R
import androidx.annotation.StringRes

data class ProjectState(val projects: List<Project> = emptyList(), val courses: List<CourseRef> = emptyList(),
    val coursesLoading: Boolean = true, @get:StringRes val coursesError: Int? = null,
    val selected: String? = null, val workspace: Workspace? = null, val loading: Boolean = true,
    val busy: Boolean = false, @get:StringRes val error: Int? = null, @get:StringRes val notice: Int? = null,
    val p1: P1Workspace = P1Workspace(), val p1Loading: Boolean = false, @get:StringRes val p1Error: Int? = null,
    val aiDraft: AiDraft? = null, val aiBusy: Boolean = false, @get:StringRes val aiError: Int? = null)
private data class Command(val action: String, val projectId: String, val payload: Map<String, Any?>, val requestId: String = UUID.randomUUID().toString())

class ProjectViewModel(val uid: String, private val repository: ProjectRepository, private val courses: CourseRepository,
    private val savedState: SavedStateHandle = SavedStateHandle()) : ViewModel() {
    private val mutable = MutableStateFlow(ProjectState())
    val state = mutable.asStateFlow()
    private var detailJob: Job? = null
    private var projectsJob: Job? = null
    private var coursesJob: Job? = null
    private var p1Job: Job? = null
    private var aiJob: Job? = null
    private var failed: Command? = null
    init {
        refreshProjects()
        refreshCourses()
        savedState.get<String>("selectedProject")?.let(::select)
    }
    private fun refreshCourses() {
        coursesJob?.cancel()
        mutable.update { it.copy(coursesLoading = true, coursesError = null) }
        coursesJob = viewModelScope.launch { courses.observeCourses(uid).catch {
            mutable.update { it.copy(coursesLoading = false, coursesError = R.string.message_courses_failed) }
        }.collect { list -> mutable.update { it.copy(courses = list, coursesLoading = false, coursesError = null) } } }
    }
    private fun refreshProjects() {
        projectsJob?.cancel()
        projectsJob = viewModelScope.launch {
            repository.observeProjects(uid).catch { error -> mutable.update { it.copy(loading = false, error = message(error)) } }
                .collect { list -> mutable.update { it.copy(projects = list, loading = if (it.selected == null) false else it.loading) } }
        }
    }
    fun select(id: String?) {
        detailJob?.cancel()
        p1Job?.cancel()
        aiJob?.cancel()
        savedState["selectedProject"] = id
        mutable.update { it.copy(selected = id, workspace = null, loading = id != null, error = null, notice = null,
            p1 = P1Workspace(), p1Loading = id != null, p1Error = null, aiDraft = null, aiBusy = false, aiError = null) }
        if (id != null) p1Job = viewModelScope.launch {
            repository.observeP1(id).catch { error -> mutable.update { it.copy(p1Loading = false, p1Error = message(error)) } }
                .collect { data -> mutable.update { it.copy(p1 = data, p1Loading = false, p1Error = null) } }
        }
        if (id != null) detailJob = viewModelScope.launch {
            repository.observeWorkspace(id).catch { error -> mutable.update { it.copy(loading = false, error = message(error)) } }
                .collect { workspace -> mutable.update { it.copy(workspace = workspace, loading = false) } }
        }
    }
    fun retryReads() {
        if (state.value.busy || state.value.aiBusy) return
        val selected = state.value.selected
        if (selected == null) mutable.update { it.copy(loading = true, error = null) }
        refreshProjects()
        refreshCourses()
        if (selected != null) select(selected)
    }
    fun retryCourses() = refreshCourses()
    fun clearError() { mutable.update { it.copy(error = null) } }
    fun clearNotice() { mutable.update { it.copy(notice = null) } }
    fun comments(taskId: String) = repository.observeComments(state.value.selected.orEmpty(), taskId)
    internal suspend fun meetingAccess(projectId: String, meetingId: String) = repository.meetingAccess(projectId, meetingId)
    suspend fun githubCommand(action: String, projectId: String, payload: Map<String, Any?>) =
        repository.githubCommand(action, projectId, payload)
    suspend fun discordCommand(action: String, projectId: String, payload: Map<String, Any?>) =
        repository.discordCommand(action, projectId, payload)
    fun requestNewProjectDraft(payload: Map<String, Any?>, onDraft: (Map<String, Any?>) -> Unit) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                onDraft(repository.draftNewProject(payload))
                mutable.update { it.copy(busy = false) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val message = when ((error as? FirebaseFunctionsException)?.code) {
                    FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> R.string.p1_ai_quota
                    FirebaseFunctionsException.Code.INVALID_ARGUMENT -> R.string.project_ai_range
                    else -> R.string.p1_ai_failed
                }
                mutable.update { it.copy(busy = false, error = message) }
            }
        }
    }
    fun clearDraft() { mutable.update { it.copy(aiDraft = null, aiError = null) } }
    fun generateDraft(kind: String, source: String, consent: Boolean, meetingId: String? = null) {
        val projectId = state.value.selected ?: return
        if (state.value.aiBusy || state.value.busy) return
        mutable.update { it.copy(aiBusy = true, aiDraft = null, aiError = null) }
        aiJob = viewModelScope.launch {
            try {
                val draft = repository.draft(kind, projectId, source, consent, meetingId)
                mutable.update { it.copy(aiBusy = false, aiDraft = draft) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutable.update { it.copy(aiBusy = false, aiError = if ((error as? FirebaseFunctionsException)?.code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED) R.string.p1_ai_quota else R.string.p1_ai_failed) }
            }
        }
    }
    fun submit(action: String, projectId: String, payload: Map<String, Any?>, success: (Map<String, Any?>) -> Unit = {}) {
        if (state.value.busy) return
        val previous = failed
        val command = if (previous?.action == action && previous.projectId == projectId && previous.payload == payload) previous else Command(action, projectId, payload)
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val response = repository.command(command.action, command.projectId, command.payload, command.requestId)
                failed = null
                if (action == "deleteProject" || action == "leaveProject") select(null)
                if (action == "createProject") select(projectId)
                mutable.update { it.copy(busy = false,
                    notice = when (action) { "previewInvite", "createInvite" -> null; "requestJoin" -> R.string.message_join_sent; else -> R.string.message_saved }) }
                success(response)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                failed = command
                mutable.update { it.copy(busy = false, error = message(error, action)) }
            }
        }
    }
    @StringRes private fun message(error: Throwable, action: String? = null): Int {
        if (error is FirebaseFirestoreException) return when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.message_read_denied
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> R.string.message_auth_expired
            FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> R.string.message_read_offline
            else -> R.string.message_read_failed
        }
        if (error is FirebaseFunctionsException) return when (error.code) {
            FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED ->
                R.string.message_write_uncertain
            FirebaseFunctionsException.Code.UNAUTHENTICATED -> R.string.message_auth_expired
            FirebaseFunctionsException.Code.PERMISSION_DENIED -> R.string.message_write_denied
            FirebaseFunctionsException.Code.ABORTED -> R.string.message_write_stale
            FirebaseFunctionsException.Code.NOT_FOUND -> if (action in setOf("requestJoin", "previewInvite")) R.string.message_invite_missing else R.string.message_item_missing
            FirebaseFunctionsException.Code.ALREADY_EXISTS -> if (action in setOf("requestJoin", "previewInvite")) R.string.message_already_joined else R.string.message_item_exists
            FirebaseFunctionsException.Code.FAILED_PRECONDITION -> when (action) {
                "removeMember" -> R.string.message_reassign_first
                "deleteMilestone" -> R.string.message_unlink_first
                "rescheduleMeeting", "confirmMeeting", "createMeeting" -> R.string.project_meeting_no_common_time
                else -> R.string.message_data_changed
            }
            FirebaseFunctionsException.Code.INVALID_ARGUMENT -> R.string.message_invalid_data
            else -> R.string.message_write_failed
        }
        return R.string.message_load_failed
    }
}
