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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun dateFormat() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply { isLenient = false }
private fun dateText(value: Long?) = value?.let { dateFormat().format(Date(it)) }.orEmpty()
private fun parseDate(value: String): Long? {
    if (value.isBlank()) return null
    require(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}").matches(value.trim())) { "Nhập thời hạn theo yyyy-MM-dd HH:mm" }
    return requireNotNull(dateFormat().parse(value.trim())).time
}
private data class Confirmation(val title: String, val action: String, val payload: Map<String, Any?>)

@Composable
fun ProjectScreen(vm: ProjectViewModel) {
    val state by vm.state.collectAsState()
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var task by remember { mutableStateOf<ProjectTask?>(null) }
    var milestone by remember { mutableStateOf<Milestone?>(null) }
    var confirmation by remember { mutableStateOf<Confirmation?>(null) }
    var tab by rememberSaveable(state.selected) { mutableStateOf("Tổng quan") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
    BackHandler(state.selected != null && !state.busy) { vm.select(null) }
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
        state.error?.let { message ->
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
                else Text("Dự án của bạn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                state.projects.forEach { project ->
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
                            OutlinedButton(onClick = { editor = "editProject" }, enabled = !state.busy) { Text("Sửa dự án") }
                        }
                        if (role == "OWNER") TextButton(onClick = { confirmation = Confirmation("Xóa dự án khỏi danh sách của tất cả thành viên?", "deleteProject", mapOf("version" to workspace.project.version)) }, enabled = !state.busy) { Text("Xóa dự án", color = MaterialTheme.colorScheme.error) }
                    }
                    "Kanban" -> {
                        if (manager) Button(onClick = { task = ProjectTask(id = UUID.randomUUID().toString(), version = 0); editor = "task" }, enabled = !state.busy) { Text("Thêm công việc") }
                        if (workspace.tasks.isEmpty()) Text("Chưa có công việc. Trưởng nhóm có thể thêm và phân công công việc.")
                        ProjectTaskBoard(workspace.tasks, workspace.members, now, ::dateText) { task = it; editor = "detail" }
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
    if (editor == "newProject" || editor == "editProject") ProjectEditor(state, if (editor == "editProject") workspace?.project else null,
        vm.uid, dismiss = { editor = null }) { id, payload -> vm.submit(if (editor == "newProject") "createProject" else "updateProject", id, payload) { editor = null } }
    if (editor == "join") JoinEditor(state, { editor = null }) { code -> vm.submit("requestJoin", "", mapOf("code" to code)) { editor = null } }
    if (editor == "task" && task != null && workspace != null) TaskEditor(state, task!!, workspace, manager, { editor = null }) {
        vm.submit("saveTask", pid, it) { editor = null }
    }
    if (editor == "milestone" && milestone != null) MilestoneEditor(state, milestone!!, { editor = null }) {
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

@Composable
private fun Editor(title: String, state: ProjectState, validation: String?, dismiss: () -> Unit, save: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = { if (!state.busy) dismiss() }) {
        Card(Modifier.fillMaxWidth().heightIn(max = 680.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
                (validation ?: state.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = dismiss, enabled = !state.busy) { Text("Hủy") }
                    Button(onClick = save, enabled = !state.busy) { Text(if (state.busy) "Đang lưu…" else "Lưu") }
                }
            }
        }
    }
}
@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, enabled: Boolean = true, lines: Int = 1) {
    OutlinedTextField(value, onChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = lines == 1, minLines = lines)
}
@Composable
private fun Choice(label: String, value: String?, options: List<Pair<String?, String>>, onChange: (String?) -> Unit, enabled: Boolean = true) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(options.firstOrNull { it.first == value }?.second ?: value ?: "Chưa chọn") }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onChange(id); expanded = false }) }
            }
        }
    }
}
@Composable
private fun ProjectEditor(state: ProjectState, project: Project?, uid: String, dismiss: () -> Unit, save: (String, Map<String, Any?>) -> Unit) {
    val originalVersion = remember { project?.version ?: 0 }
    val id = rememberSaveable { project?.id ?: UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf(project?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(project?.description.orEmpty()) }
    var due by rememberSaveable { mutableStateOf(dateText(project?.deadlineAt)) }
    var course by rememberSaveable { mutableStateOf(project?.courseId) }
    var validation by remember { mutableStateOf<String?>(null) }
    Editor(if (project == null) "Tạo dự án" else "Sửa dự án", state, validation, dismiss, {
        try {
            require(title.isNotBlank() && title.trim().length <= 200) { "Tên dự án cần 1–200 ký tự" }
            save(id, mapOf("title" to title.trim(), "description" to description, "courseId" to course, "deadlineAt" to parseDate(due), "version" to originalVersion))
        } catch (e: Exception) { validation = e.message ?: "Thời hạn không hợp lệ" }
    }) {
        Field("Tên dự án", title, { title = it }); Field("Mô tả", description, { description = it }, lines = 3)
        Choice("Môn học", course, listOf(null to "Không gắn môn") + state.courses.map { it.courseId to it.name }, { course = it }, enabled = project == null || project.ownerUid == uid)
        Field("Hạn: yyyy-MM-dd HH:mm (giờ địa phương)", due, { due = it })
    }
}
@Composable
private fun JoinEditor(state: ProjectState, dismiss: () -> Unit, save: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var validation by remember { mutableStateOf<String?>(null) }
    Editor("Tham gia dự án", state, validation, dismiss, {
        if (Regex("[a-fA-F0-9]{16}").matches(code.trim())) save(code.trim().uppercase()) else validation = "Nhập mã mời 16 ký tự"
    }) { Field("Mã mời", code, { code = it }); Text("Sau khi gửi, chờ trưởng nhóm duyệt. Mã mời mặc định có hiệu lực 24 giờ.") }
}
@Composable
private fun TaskEditor(state: ProjectState, task: ProjectTask, workspace: Workspace, manager: Boolean, dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    var title by rememberSaveable { mutableStateOf(task.title) }
    var description by rememberSaveable { mutableStateOf(task.description) }
    var status by rememberSaveable { mutableStateOf(task.status.name) }
    var priority by rememberSaveable { mutableStateOf(task.priority) }
    var assignee by rememberSaveable { mutableStateOf(task.assigneeUid) }
    var milestone by rememberSaveable { mutableStateOf(task.milestoneId) }
    var due by rememberSaveable { mutableStateOf(dateText(task.dueAt)) }
    var hours by rememberSaveable { mutableStateOf(task.estimatedHours.toString()) }
    var items by remember { mutableStateOf(task.checklist) }
    var newItem by rememberSaveable { mutableStateOf("") }
    var validation by remember { mutableStateOf<String?>(null) }
    Editor(if (task.version == 0) "Thêm công việc" else "Cập nhật công việc", state, validation, dismiss, {
        try {
            val payload = mutableMapOf<String, Any?>("id" to task.id, "version" to task.version, "status" to status,
                "checklist" to items.map { mapOf("title" to it.title, "done" to it.done) })
            if (manager) {
                require(title.isNotBlank() && title.trim().length <= 200) { "Tên công việc cần 1–200 ký tự" }
                val estimate = hours.toDouble()
                require(estimate.isFinite() && estimate >= 0 && estimate <= 1000) { "Số giờ từ 0 đến 1000" }
                payload.putAll(mapOf("title" to title.trim(), "description" to description, "priority" to priority,
                    "assigneeUid" to assignee, "milestoneId" to milestone, "dueAt" to parseDate(due), "estimatedHours" to estimate))
            }
            save(payload)
        } catch (e: Exception) { validation = e.message ?: "Kiểm tra dữ liệu và thời hạn" }
    }) {
        Field("Tên công việc", title, { title = it }, enabled = manager)
        Field("Mô tả / lý do bị chặn", description, { description = it }, enabled = manager, lines = 3)
        Choice("Trạng thái", status, TaskStatus.entries.map { it.name to it.label }, { status = it!! })
        if (manager) {
            Choice("Ưu tiên", priority, listOf("LOW" to "Thấp", "MEDIUM" to "Vừa", "HIGH" to "Cao"), { priority = it!! })
            Choice("Phân công", assignee, listOf(null to "Chưa phân công") + workspace.members.map { it.uid to it.email.ifBlank { it.uid } }, { assignee = it })
            Choice("Cột mốc", milestone, listOf(null to "Không gắn cột mốc") + workspace.milestones.map { it.id to it.title }, { milestone = it })
            Field("Hạn: yyyy-MM-dd HH:mm (giờ địa phương)", due, { due = it })
            Field("Số giờ dự kiến", hours, { hours = it })
        }
        Text("Checklist (${items.size}/30)", style = MaterialTheme.typography.titleMedium)
        items.forEachIndexed { index, item ->
            Row {
                Checkbox(item.done, { checked -> items = items.mapIndexed { i, v -> if (i == index) v.copy(done = checked) else v } })
                Text(item.title, Modifier.weight(1f))
                if (manager) TextButton(onClick = { items = items.filterIndexed { i, _ -> i != index } }) { Text("Xóa") }
            }
        }
        if (manager && items.size < 30) {
            Field("Thêm mục checklist", newItem, { newItem = it })
            TextButton(onClick = { if (newItem.isNotBlank() && newItem.trim().length <= 200) { items = items + ChecklistItem(newItem.trim()); newItem = "" } }) { Text("Thêm mục") }
        }
    }
}
@Composable
private fun MilestoneEditor(state: ProjectState, milestone: Milestone, dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    var title by rememberSaveable { mutableStateOf(milestone.title) }
    var due by rememberSaveable { mutableStateOf(dateText(milestone.dueAt)) }
    var validation by remember { mutableStateOf<String?>(null) }
    Editor("Cột mốc", state, validation, dismiss, {
        try {
            require(title.isNotBlank() && title.trim().length <= 200) { "Tên cột mốc cần 1–200 ký tự" }
            save(mapOf("id" to milestone.id, "version" to milestone.version, "title" to title.trim(), "dueAt" to parseDate(due)))
        } catch (e: Exception) { validation = e.message ?: "Kiểm tra thời hạn" }
    }) { Field("Tên cột mốc", title, { title = it }); Field("Hạn: yyyy-MM-dd HH:mm (giờ địa phương)", due, { due = it }) }
}
