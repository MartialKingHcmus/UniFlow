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

data class ProjectState(val projects: List<Project> = emptyList(), val courses: List<CourseRef> = emptyList(),
    val coursesLoading: Boolean = true, val coursesError: String? = null,
    val selected: String? = null, val workspace: Workspace? = null, val loading: Boolean = true,
    val busy: Boolean = false, val error: String? = null, val notice: String? = null, val inviteCode: String? = null)
private data class Command(val action: String, val projectId: String, val payload: Map<String, Any?>, val requestId: String = UUID.randomUUID().toString())

class ProjectViewModel(val uid: String, private val repository: ProjectRepository, private val courses: CourseRepository,
    private val savedState: SavedStateHandle = SavedStateHandle()) : ViewModel() {
    private val mutable = MutableStateFlow(ProjectState())
    val state = mutable.asStateFlow()
    private var detailJob: Job? = null
    private var projectsJob: Job? = null
    private var coursesJob: Job? = null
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
            mutable.update { it.copy(coursesLoading = false, coursesError = "Chưa tải được môn học. Có thể tạo dự án không gắn môn rồi bổ sung sau.") }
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
        savedState["selectedProject"] = id
        mutable.update { it.copy(selected = id, workspace = null, loading = id != null, error = null, inviteCode = null, notice = null) }
        if (id != null) detailJob = viewModelScope.launch {
            repository.observeWorkspace(id).catch { error -> mutable.update { it.copy(loading = false, error = message(error)) } }
                .collect { workspace -> mutable.update { it.copy(workspace = workspace, loading = false) } }
        }
    }
    fun retryReads() { refreshProjects(); refreshCourses(); state.value.selected?.let(::select) }
    fun retryCourses() = refreshCourses()
    fun clearError() { mutable.update { it.copy(error = null) } }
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
                mutable.update { it.copy(busy = false, error = message(error, action)) }
            }
        }
    }
    private fun message(error: Throwable, action: String? = null): String {
        if (error is FirebaseFirestoreException) return when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Chưa có quyền xem dữ liệu này. Tải lại hoặc kiểm tra tư cách thành viên với trưởng nhóm."
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Phiên đăng nhập đã hết hạn. Đăng nhập lại để tiếp tục."
            FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Chưa tải được dữ liệu. Kiểm tra kết nối và thử tải lại."
            else -> "Chưa tải được dữ liệu mới nhất. Thử tải lại sau."
        }
        if (error is FirebaseFunctionsException) return when (error.code) {
            FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED ->
                "Kết nối bị gián đoạn, chưa xác nhận được kết quả. Giữ nguyên thông tin và thử lưu lại."
            FirebaseFunctionsException.Code.UNAUTHENTICATED -> "Phiên đăng nhập đã hết hạn. Đăng nhập lại để tiếp tục."
            FirebaseFunctionsException.Code.PERMISSION_DENIED -> "Bạn không còn quyền thực hiện thao tác này. Tải lại dự án để kiểm tra quyền mới."
            FirebaseFunctionsException.Code.ABORTED -> "Thông tin đã được người khác cập nhật. Đóng và mở lại biểu mẫu để dùng bản mới."
            FirebaseFunctionsException.Code.NOT_FOUND -> if (action == "requestJoin") "Mã mời không đúng hoặc đã hết hạn. Nhờ trưởng nhóm gửi mã mới." else "Dự án hoặc mục này không còn tồn tại. Tải lại danh sách."
            FirebaseFunctionsException.Code.ALREADY_EXISTS -> if (action == "requestJoin") "Bạn đã là thành viên hoặc đã có yêu cầu chờ duyệt. Kiểm tra danh sách dự án." else "Mục này đã tồn tại. Tải lại danh sách trước khi tạo thêm."
            FirebaseFunctionsException.Code.FAILED_PRECONDITION -> when (action) {
                "removeMember" -> "Cần giao lại toàn bộ công việc của thành viên này trước khi xóa khỏi nhóm."
                "deleteMilestone" -> "Cần bỏ liên kết công việc trước khi xóa cột mốc."
                else -> "Dữ liệu đã thay đổi. Tải lại và kiểm tra trước khi thử tiếp."
            }
            FirebaseFunctionsException.Code.INVALID_ARGUMENT -> "Thông tin gửi lên không còn hợp lệ. Kiểm tra dữ liệu và lựa chọn mới nhất."
            else -> "Chưa thực hiện được thao tác. Giữ lại thông tin và thử lại sau."
        }
        return error.message ?: "Không tải được dữ liệu. Kiểm tra kết nối và thử lại."
    }
}
