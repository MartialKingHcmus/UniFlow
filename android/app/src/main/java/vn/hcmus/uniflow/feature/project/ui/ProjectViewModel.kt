package vn.hcmus.uniflow.feature.project.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctionsException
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

data class ProjectState(val projects: List<Project> = emptyList(), val courses: List<CourseRef> = emptyList(),
    val selected: String? = null, val workspace: Workspace? = null, val loading: Boolean = true,
    val busy: Boolean = false, val error: String? = null, val notice: String? = null, val inviteCode: String? = null)
private data class Command(val action: String, val projectId: String, val payload: Map<String, Any?>, val requestId: String = UUID.randomUUID().toString())

class ProjectViewModel(val uid: String, private val repository: ProjectRepository, private val courses: CourseRepository) : ViewModel() {
    private val mutable = MutableStateFlow(ProjectState())
    val state = mutable.asStateFlow()
    private var detailJob: Job? = null
    private var projectsJob: Job? = null
    private var failed: Command? = null
    init {
        refreshProjects()
        viewModelScope.launch { courses.observeCourses(uid).catch {
            mutable.update { it.copy(error = "Không tải được môn học. Bạn vẫn có thể tạo dự án không gắn môn.") }
        }.collect { list -> mutable.update { it.copy(courses = list) } } }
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
        mutable.update { it.copy(selected = id, workspace = null, loading = id != null, error = null, inviteCode = null, notice = null) }
        if (id != null) detailJob = viewModelScope.launch {
            repository.observeWorkspace(id).catch { error -> mutable.update { it.copy(loading = false, error = message(error)) } }
                .collect { workspace -> mutable.update { it.copy(workspace = workspace, loading = false) } }
        }
    }
    fun retryReads() { refreshProjects(); state.value.selected?.let(::select) }
    fun clearNotice() { mutable.update { it.copy(notice = null, inviteCode = null) } }
    fun submit(action: String, projectId: String, payload: Map<String, Any?>, success: () -> Unit = {}) {
        if (state.value.busy) return
        val previous = failed
        val command = if (previous?.action == action && previous.projectId == projectId && previous.payload == payload) previous else Command(action, projectId, payload)
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val response = repository.command(command.action, command.projectId, command.payload, command.requestId)
                failed = null
                if (action == "deleteProject") select(null)
                if (action == "createProject") select(projectId)
                mutable.update { it.copy(busy = false, inviteCode = response["code"] as? String,
                    notice = if (action == "requestJoin") "Đã gửi yêu cầu. Trưởng nhóm cần duyệt trước khi dự án xuất hiện." else "Đã lưu") }
                success()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                failed = command
                mutable.update { it.copy(busy = false, error = message(error)) }
            }
        }
    }
    private fun message(error: Throwable): String {
        if (error is FirebaseFunctionsException) return when (error.code) {
            FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED ->
                "Chưa kết nối được máy chủ. Kiểm tra mạng/USB và Firebase Functions (5001), rồi thử lại."
            else -> error.message ?: "Thao tác thất bại. Hãy thử lại."
        }
        return error.message ?: "Không tải được dữ liệu. Kiểm tra kết nối và thử lại."
    }
}
