package vn.hcmus.uniflow.feature.project.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import vn.hcmus.uniflow.feature.project.domain.*
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import java.util.UUID

private fun dateText(value: Long?) = ProjectInput.deadlineText(value)
private data class Confirmation(val title: String, val action: String, val payload: Map<String, Any?>)

@Composable
fun ProjectScreen(vm: ProjectViewModel) {
    val state by vm.state.collectAsState()
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var task by rememberSaveable { mutableStateOf<ProjectTask?>(null) }
    var milestone by rememberSaveable { mutableStateOf<Milestone?>(null) }
    var editingProject by rememberSaveable { mutableStateOf<Project?>(null) }
    var confirmation by remember { mutableStateOf<Confirmation?>(null) }
    var tab by rememberSaveable(state.selected) { mutableStateOf("Tổng quan") }
    var projectQuery by rememberSaveable { mutableStateOf("") }
    var onlyMine by rememberSaveable(state.selected) { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
    BackHandler(state.selected != null && !state.busy) { vm.select(null) }
    LaunchedEffect(editor) { if (editor != null) vm.clearError() }
    val workspace = state.workspace
    val role = workspace?.members?.firstOrNull { it.uid == vm.uid }?.role
    val manager = role in listOf("OWNER", "LEADER")
    val pid = state.selected.orEmpty()
    val clipboard = LocalClipboardManager.current

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.selected == null) {
            Column(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("KHÔNG GIAN NHÓM", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("Dự án nhóm", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Cùng lên kế hoạch, cùng hoàn thành.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            TextButton(onClick = { vm.select(null) }, enabled = !state.busy, contentPadding = PaddingValues(vertical = 4.dp)) {
                Icon(UniFlowIcons.Back, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Tất cả dự án")
            }
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.takeIf { editor == null && confirmation == null }?.let { message ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(12.dp)) { Text(message); TextButton(onClick = vm::retryReads, enabled = !state.busy) { Text("Tải lại") } }
            }
        }
        state.notice?.let { message ->
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text(message)
                    state.inviteCode?.let { code ->
                        Text("Mã mời (hết hạn sau 24 giờ): $code", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { clipboard.setText(AnnotatedString(code)) }) { Text("Sao chép mã") }
                    }
                    TextButton(onClick = vm::clearNotice) { Text("Đóng") }
                }
            }
        }
        if (state.loading) {
            CircularProgressIndicator()
            Text("Đang tải dữ liệu dự án…")
        } else if (state.selected == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { editor = "newProject" }, enabled = !state.busy, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp)) {
                    Icon(UniFlowIcons.Plus, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Tạo dự án")
                }
                OutlinedButton(onClick = { editor = "join" }, enabled = !state.busy, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp)) { Text("Tham gia") }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile("Tổng dự án", state.projects.size.toString(), Modifier.weight(1f))
                    MetricTile("Do tôi tạo", state.projects.count { it.ownerUid == vm.uid }.toString(), Modifier.weight(1f))
                }
                if (state.projects.isEmpty()) ProjectEmptyState(state.busy) { editor = "newProject" }
                else {
                    OutlinedTextField(projectQuery, { if (it.length <= 100) projectQuery = it }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text("Tìm dự án") }, leadingIcon = { Icon(UniFlowIcons.Search, null, Modifier.size(20.dp)) },
                        trailingIcon = { if (projectQuery.isNotEmpty()) TextButton(onClick = { projectQuery = "" }) { Text("Xóa") } })
                    Text("Dự án của bạn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                val filtered = state.projects.filter { ProjectInput.searchKey(it.title).contains(ProjectInput.searchKey(projectQuery)) }
                if (state.projects.isNotEmpty() && filtered.isEmpty()) Text("Không có dự án khớp với từ khóa. Thử tên khác hoặc xóa tìm kiếm.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                filtered.forEach { project ->
                    ProjectListCard(project, project.ownerUid == vm.uid, dateText(project.deadlineAt)) { vm.select(project.id) }
                }
                Text("Chỉ thành viên được duyệt mới xem được dữ liệu dự án.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
            }
        } else if (workspace != null) {
            Text(workspace.project.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tổng quan", "Kanban", "Thành viên", "Cột mốc").forEach { label ->
                    FilterChip(selected = tab == label, onClick = { tab = label }, label = { Text(label) })
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (tab) {
                    "Tổng quan" -> {
                        Text(workspace.project.description.ifBlank { "Thêm mô tả để cả nhóm nắm rõ mục tiêu dự án." }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Hạn dự án: ${dateText(workspace.project.deadlineAt).ifBlank { "Chưa đặt" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        workspace.project.courseId?.let { id -> Text("Môn: ${state.courses.firstOrNull { it.courseId == id }?.name ?: id}") }
                        val summary = progress(workspace.tasks, now)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricTile("Tổng công việc", summary.total.toString(), Modifier.weight(1f), "${summary.overdue} quá hạn")
                            MetricTile("Đã hoàn thành", summary.done.toString(), Modifier.weight(1f), summary.percent?.let { "$it% tiến độ" } ?: "Chưa có dữ liệu")
                        }
                        ProjectProgressCard(summary, workspace.tasks)
                        if (summary.overdue > 0) Text("${summary.overdue} công việc cần xử lý quá hạn", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        if (manager) {
                            Button(onClick = { task = ProjectTask(id = UUID.randomUUID().toString(), version = 0); editor = "task" }, enabled = !state.busy) { Text("Thêm công việc / phân công") }
                            OutlinedButton(onClick = { editingProject = workspace.project; editor = "editProject" }, enabled = !state.busy) { Text("Sửa dự án") }
                        }
                        if (role == "OWNER") TextButton(onClick = { confirmation = Confirmation("Xóa dự án khỏi danh sách của tất cả thành viên?", "deleteProject", mapOf("version" to workspace.project.version)) }, enabled = !state.busy) { Text("Xóa dự án", color = MaterialTheme.colorScheme.error) }
                    }
                    "Kanban" -> {
                        if (manager) Button(onClick = { task = ProjectTask(id = UUID.randomUUID().toString(), version = 0); editor = "task" }, enabled = !state.busy) { Text("Thêm công việc") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !onlyMine, onClick = { onlyMine = false }, label = { Text("Tất cả") }, modifier = Modifier.heightIn(min = 48.dp))
                            FilterChip(selected = onlyMine, onClick = { onlyMine = true }, label = { Text("Việc của tôi") }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                        if (workspace.tasks.isEmpty()) Text("Chưa có công việc. Trưởng nhóm có thể thêm và phân công công việc.")
                        val filteredTasks = workspace.tasks.filter { !onlyMine || it.assigneeUid == vm.uid }
                        if (onlyMine && workspace.tasks.isNotEmpty() && filteredTasks.isEmpty()) Text("Bạn chưa được giao công việc nào. Chọn Tất cả để xem tiến độ nhóm.")
                        ProjectTaskBoard(filteredTasks, workspace.members, now, ::dateText) { task = it; editor = "detail" }
                    }
                    "Thành viên" -> {
                        if (manager) Button(onClick = { vm.submit("createInvite", pid, mapOf("hours" to 24)) }, enabled = !state.busy) { Text("Tạo mã mời (24 giờ)") }
                        Text("${workspace.members.size}/30 thành viên", style = MaterialTheme.typography.titleMedium)
                        workspace.members.forEach { member ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(member.email.ifBlank { member.uid }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(when (member.role) { "OWNER" -> "Chủ dự án"; "LEADER" -> "Trưởng nhóm"; else -> "Thành viên" },
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (role == "OWNER" && member.role != "OWNER") {
                                        TextButton(onClick = { confirmation = Confirmation("Đổi vai trò của ${member.email}?", "changeRole", mapOf("uid" to member.uid, "role" to if (member.role == "LEADER") "MEMBER" else "LEADER")) }, enabled = !state.busy) { Text(if (member.role == "LEADER") "Chuyển thành thành viên" else "Giao quyền trưởng nhóm") }
                                        TextButton(onClick = { confirmation = Confirmation("Xóa ${member.email} khỏi nhóm? Cần giao lại công việc trước.", "removeMember", mapOf("uid" to member.uid)) }, enabled = !state.busy) { Text("Xóa thành viên") }
                                    }
                                }
                            }
                        }
                        if (manager) {
                            Text("Yêu cầu tham gia", style = MaterialTheme.typography.titleMedium)
                            if (workspace.requests.isEmpty()) Text("Không có yêu cầu đang chờ.")
                            workspace.requests.forEach { join ->
                                Card(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(join.email)
                                        Row {
                                            TextButton(onClick = { vm.submit("respondInvite", pid, mapOf("uid" to join.uid, "accept" to true)) }, enabled = !state.busy) { Text("Duyệt") }
                                            TextButton(onClick = { vm.submit("respondInvite", pid, mapOf("uid" to join.uid, "accept" to false)) }, enabled = !state.busy) { Text("Từ chối") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "Cột mốc" -> {
                        if (manager) Button(onClick = { milestone = Milestone(id = UUID.randomUUID().toString(), version = 0); editor = "milestone" }, enabled = !state.busy) { Text("Thêm cột mốc") }
                        if (workspace.milestones.isEmpty()) Text("Chưa có cột mốc. Liên kết công việc với cột mốc để theo dõi tiến độ.")
                        workspace.milestones.sortedBy { it.dueAt ?: Long.MAX_VALUE }.forEach { item ->
                            val linked = workspace.tasks.filter { it.milestoneId == item.id }
                            val summary = progress(linked, now)
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(dateText(item.dueAt).ifBlank { "Chưa đặt thời hạn" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (summary.total > 0) LinearProgressIndicator(progress = { summary.done.toFloat() / summary.total }, modifier = Modifier.fillMaxWidth())
                                    Text(summary.percent?.let { "Tiến độ: $it% (${summary.done}/${summary.total})" } ?: "Chưa liên kết công việc")
                                    linked.forEach { Text("• ${it.title} — ${it.status.label}") }
                                    if (manager) Row {
                                        TextButton(onClick = { milestone = item; editor = "milestone" }, enabled = !state.busy) { Text("Sửa") }
                                        TextButton(onClick = { confirmation = Confirmation("Xóa cột mốc? Cần bỏ liên kết công việc trước.", "deleteMilestone", mapOf("id" to item.id, "version" to item.version)) }, enabled = !state.busy) { Text("Xóa") }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    if (editor == "newProject" || editor == "editProject") ProjectEditor(state, if (editor == "editProject") editingProject else null,
        vm.uid, dismiss = { editor = null }, retryCourses = vm::retryCourses) { id, payload -> vm.submit(if (editor == "newProject") "createProject" else "updateProject", id, payload) { editor = null } }
    if (editor == "join") JoinEditor(state, { editor = null }) { code -> vm.submit("requestJoin", "", mapOf("code" to code)) { editor = null } }
    if (editor == "task" && task != null && workspace != null) TaskEditor(state, task!!, workspace, manager, vm.uid, { editor = null }) {
        vm.submit("saveTask", pid, it) { editor = null }
    }
    if (editor == "milestone" && milestone != null) MilestoneEditor(state, milestone!!, manager, { editor = null }) {
        vm.submit("saveMilestone", pid, it) { editor = null }
    }
    if (editor == "detail" && task != null && workspace != null) {
        val live = workspace.tasks.firstOrNull { it.id == task!!.id }
        if (live == null) LaunchedEffect(Unit) { editor = null }
        else Dialog(onDismissRequest = { editor = null }) {
            Card { Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(live.title, style = MaterialTheme.typography.titleLarge)
                Text(live.description.ifBlank { "Chưa có mô tả" }); Text("Trạng thái: ${live.status.label}")
                Text("Người thực hiện: ${workspace.members.firstOrNull { it.uid == live.assigneeUid }?.email ?: "Chưa phân công"}")
                Text("Hạn: ${dateText(live.dueAt).ifBlank { "Chưa đặt" }}")
                live.checklist.forEach { Text("${if (it.done) "✓" else "○"} ${it.title}") }
                if (manager || live.assigneeUid == vm.uid) Button(onClick = { task = live; editor = "task" }, enabled = !state.busy) { Text("Cập nhật công việc") }
                if (manager) TextButton(onClick = { editor = null; confirmation = Confirmation("Xóa công việc ${live.title}?", "deleteTask", mapOf("id" to live.id, "version" to live.version)) }, enabled = !state.busy) { Text("Xóa công việc") }
                Text("Lịch sử gần đây", style = MaterialTheme.typography.titleMedium)
                workspace.history.filter { it.taskId == live.id }.take(15).forEach { log ->
                    Text("${dateText(log.at)} · ${workspace.members.firstOrNull { it.uid == log.actorUid }?.email ?: log.actorUid}\n${log.previousStatus ?: "Mới"} → ${log.nextStatus ?: log.action}")
                }
                TextButton(onClick = { editor = null }) { Text("Đóng") }
            } }
        }
    }
    confirmation?.let { confirm ->
        AlertDialog(onDismissRequest = { if (!state.busy) confirmation = null }, title = { Text(confirm.title) },
            text = { state.error?.let { Text(it) } },
            confirmButton = { TextButton(onClick = { vm.submit(confirm.action, pid, confirm.payload) { confirmation = null } }, enabled = !state.busy) { Text("Xác nhận") } },
            dismissButton = { TextButton(onClick = { confirmation = null }, enabled = !state.busy) { Text("Hủy") } })
    }
}
