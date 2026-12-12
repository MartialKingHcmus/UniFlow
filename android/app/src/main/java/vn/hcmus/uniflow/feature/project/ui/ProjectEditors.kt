package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.feature.project.domain.*
import java.math.BigDecimal
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID

@Composable
private fun Editor(title: String, state: ProjectState, valid: Boolean, dirty: Boolean,
    dismiss: () -> Unit, saveLabel: String, save: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val tryDismiss = { if (!state.busy) { if (dirty) confirmDiscard = true else dismiss() } }
    Dialog(onDismissRequest = tryDismiss, properties = DialogProperties(usePlatformDefaultWidth = false,
        dismissOnBackPress = !state.busy, dismissOnClickOutside = !state.busy)) {
        BoxWithConstraints(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp).imePadding()) {
            Surface(Modifier.fillMaxWidth().heightIn(max = maxHeight), shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("* Bắt buộc · Thông tin được giữ khi xoay màn hình", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = tryDismiss, enabled = !state.busy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Hủy") }
                        Button(onClick = { focus.clearFocus(); keyboard?.hide(); save() }, enabled = valid && !state.busy, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("form-save")) {
                            if (state.busy) { CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
                            Text(if (state.busy) "Đang gửi…" else saveLabel)
                        }
                    }
                }
            }
        }
    }
    if (confirmDiscard) AlertDialog(onDismissRequest = { confirmDiscard = false },
        title = { Text("Bỏ thay đổi chưa lưu?") }, text = { Text("Thông tin vừa nhập sẽ không được lưu.") },
        confirmButton = { TextButton(onClick = { confirmDiscard = false; dismiss() }) { Text("Bỏ thay đổi") } },
        dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Tiếp tục sửa") } })
}

@Composable
private fun Field(label: String, value: String, change: (String) -> Unit, tag: String,
    validation: String? = null, enabled: Boolean = true, required: Boolean = false, maxLength: Int? = null,
    lines: Int = 1, keyboard: KeyboardType = KeyboardType.Text, hint: String = "", inputBudget: Int = maxOf(512, (maxLength ?: 256) * 2)) {
    var focused by remember { mutableStateOf(false) }
    var blurred by rememberSaveable { mutableStateOf(false) }
    var rejected by rememberSaveable { mutableStateOf<String?>(null) }
    val displayError = rejected ?: validation?.takeIf { blurred || (maxLength != null && ProjectInput.clean(value).length > maxLength) }
    OutlinedTextField(value, onValueChange = {
        if (it.length > inputBudget) {
            rejected = "Chưa nhận nội dung vừa dán vì quá dài. ${maxLength?.let { limit -> "Tối đa $limit ký tự." }.orEmpty()}"
        } else { rejected = null; change(it) }
    }, label = { Text(label + if (required) " *" else "") }, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag(tag).onFocusChanged {
            if (focused && !it.isFocused) blurred = true
            focused = it.isFocused
        }.semantics { if (displayError != null) error(displayError) },
        singleLine = lines == 1, minLines = lines, maxLines = if (lines == 1) 1 else 5, isError = displayError != null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard,
            capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            autoCorrectEnabled = keyboard == KeyboardType.Text, imeAction = if (lines == 1) ImeAction.Next else ImeAction.Default),
        supportingText = { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(displayError ?: hint, Modifier.weight(1f), color = if (displayError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            maxLength?.let { Text("${ProjectInput.clean(value).length}/$it") }
        } })
}

@Composable
private fun Choice(label: String, value: String?, options: List<Pair<String?, String>>, change: (String?) -> Unit,
    enabled: Boolean = true, validation: String? = null) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(options.firstOrNull { it.first == value }?.second ?: "Lựa chọn không còn khả dụng")
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { change(id); expanded = false }) }
            }
        }
        validation?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeadlineField(value: String, change: (String) -> Unit, enabled: Boolean, projectDeadline: Long? = null) {
    var showDate by rememberSaveable { mutableStateOf(false) }
    var pendingDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickerError by rememberSaveable { mutableStateOf<String?>(null) }
    val validation = ProjectInput.deadlineError(value)
    val existing = if (validation == null) ProjectInput.deadline(value) else null
    val now = Calendar.getInstance()
    val initial = Calendar.getInstance().apply { timeInMillis = existing ?: now.timeInMillis }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showDate = true }, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("deadline-picker")) {
                Icon(UniFlowIcons.Calendar, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(value.ifBlank { "Chọn thời hạn" })
            }
            if (value.isNotBlank()) TextButton(onClick = { change(""); pickerError = null }, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) { Text("Bỏ hạn") }
        }
        Text("Không bắt buộc · Giờ trên thiết bị (${TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT)})",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        (validation ?: pickerError)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        if (existing != null && existing < System.currentTimeMillis()) Text("Thời hạn đã qua; mục này có thể được tính là quá hạn.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (existing != null && projectDeadline != null && existing > projectDeadline) Text("Thời hạn này sau hạn dự án. Kiểm tra lại kế hoạch của nhóm.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = ProjectInput.pickerDay(initial.timeInMillis), yearRange = 1900..9999)
        DatePickerDialog(onDismissRequest = { showDate = false },
            confirmButton = { TextButton(enabled = picker.selectedDateMillis != null, onClick = { pendingDay = picker.selectedDateMillis; showDate = false }) { Text("Chọn giờ") } },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Hủy") } }) {
            DatePicker(picker, title = { Text("Chọn ngày", Modifier.padding(20.dp)) })
        }
    }
    pendingDay?.let { day ->
        val time = rememberTimePickerState(initialHour = initial.get(Calendar.HOUR_OF_DAY), initialMinute = initial.get(Calendar.MINUTE), is24Hour = true)
        AlertDialog(onDismissRequest = { pendingDay = null }, title = { Text("Chọn giờ") }, text = { TimeInput(time) },
            confirmButton = { TextButton(onClick = {
                try {
                    change(ProjectInput.deadlineText(ProjectInput.fromPicker(day, time.hour, time.minute)))
                    pickerError = null
                } catch (_: IllegalArgumentException) { pickerError = "Giờ này không tồn tại hoặc nằm ngoài khoảng ngày hỗ trợ. Chọn lại." }
                pendingDay = null
            }) { Text("Xác nhận") } }, dismissButton = { TextButton(onClick = { pendingDay = null }) { Text("Hủy") } })
    }
}

private fun retainedDate(value: String, original: Long?): Long? = if (value == ProjectInput.deadlineText(original)) original else ProjectInput.deadline(value)

@Composable
internal fun ProjectEditor(state: ProjectState, project: Project?, uid: String, dismiss: () -> Unit,
    retryCourses: () -> Unit = {}, save: (String, Map<String, Any?>) -> Unit) {
    val id = rememberSaveable { project?.id ?: UUID.randomUUID().toString() }
    val originalVersion = rememberSaveable { project?.version ?: 0 }
    var title by rememberSaveable { mutableStateOf(project?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(project?.description.orEmpty()) }
    var due by rememberSaveable { mutableStateOf(ProjectInput.deadlineText(project?.deadlineAt)) }
    var course by rememberSaveable { mutableStateOf(project?.courseId) }
    val role = state.workspace?.members?.firstOrNull { it.uid == uid }?.role
    val stale = project != null && state.workspace?.project?.version != originalVersion
    val permission = project == null || role in listOf("OWNER", "LEADER")
    val courseError = if (course != null && (project == null || project.ownerUid == uid) && !state.coursesLoading && state.coursesError == null && state.courses.none { it.courseId == course }) "Môn học này không còn trong danh sách. Chọn lại hoặc bỏ liên kết." else null
    val titleError = ProjectInput.titleError(title)
    val descriptionError = ProjectInput.descriptionError(description)
    val dirty = title != project?.title.orEmpty() || description != project?.description.orEmpty() || due != ProjectInput.deadlineText(project?.deadlineAt) || course != project?.courseId
    val valid = permission && !stale && titleError == null && descriptionError == null && courseError == null && ProjectInput.deadlineError(due) == null && (project == null || dirty)
    Editor(if (project == null) "Tạo dự án" else "Sửa dự án", state, valid, dirty, dismiss, if (project == null) "Tạo dự án" else "Lưu thay đổi", {
        if (valid) save(id, mapOf("title" to ProjectInput.clean(title), "description" to ProjectInput.clean(description), "courseId" to course,
            "deadlineAt" to retainedDate(due, project?.deadlineAt), "version" to originalVersion))
    }) {
        if (stale) Text("Dự án đã thay đổi. Đóng và mở lại biểu mẫu để xem thông tin mới.", color = MaterialTheme.colorScheme.error)
        if (!permission) Text("Bạn không còn quyền sửa dự án.", color = MaterialTheme.colorScheme.error)
        Field("Tên dự án", title, { title = it }, "project-title", titleError, enabled = !state.busy, required = true, maxLength = ProjectInput.TITLE_LIMIT)
        Field("Mô tả", description, { description = it }, "project-description", descriptionError, enabled = !state.busy, maxLength = ProjectInput.DESCRIPTION_LIMIT, lines = 3, hint = "Mục tiêu và kết quả nhóm cần hoàn thành")
        val options = listOf(null to "Không gắn môn") + state.courses.map { it.courseId to it.name } +
            if (project?.courseId != null && project.ownerUid != uid) listOf(project.courseId to "Môn học đang liên kết") else emptyList()
        Choice("Môn học", course, options, { course = it }, enabled = !state.busy && !state.coursesLoading && (project == null || project.ownerUid == uid), validation = courseError)
        if (state.coursesLoading) Text("Đang tải môn học…", style = MaterialTheme.typography.bodySmall)
        state.coursesError?.let { Text(it, style = MaterialTheme.typography.bodySmall); TextButton(onClick = retryCourses, enabled = !state.busy) { Text("Thử tải môn học lại") } }
        DeadlineField(due, { due = it }, !state.busy)
    }
}

@Composable
internal fun JoinEditor(state: ProjectState, dismiss: () -> Unit, save: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    val validation = ProjectInput.inviteError(code)
    Editor("Tham gia dự án", state, validation == null, code.isNotEmpty(), dismiss, "Gửi yêu cầu", {
        if (validation == null) save(ProjectInput.inviteCode(code))
    }) {
        Text("Dán mã mời từ trưởng nhóm. Sau khi gửi, yêu cầu cần được duyệt trước khi dự án xuất hiện.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Field("Mã mời", code, { code = ProjectInput.inviteCode(it) }, "invite-code", validation, enabled = !state.busy,
            required = true, maxLength = 16, keyboard = KeyboardType.Ascii, hint = "16 ký tự A–F và 0–9", inputBudget = 256)
    }
}

@Composable
internal fun TaskEditor(state: ProjectState, task: ProjectTask, workspace: Workspace, manager: Boolean, uid: String,
    dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    var title by rememberSaveable { mutableStateOf(task.title) }
    var description by rememberSaveable { mutableStateOf(task.description) }
    var status by rememberSaveable { mutableStateOf(task.status.name) }
    var priority by rememberSaveable { mutableStateOf(task.priority) }
    var assignee by rememberSaveable { mutableStateOf(task.assigneeUid) }
    var milestone by rememberSaveable { mutableStateOf(task.milestoneId) }
    var due by rememberSaveable { mutableStateOf(ProjectInput.deadlineText(task.dueAt)) }
    val originalHours = rememberSaveable { BigDecimal.valueOf(task.estimatedHours).stripTrailingZeros().toPlainString() }
    var hours by rememberSaveable { mutableStateOf(originalHours) }
    var items by rememberSaveable { mutableStateOf(ArrayList(task.checklist)) }
    var newItem by rememberSaveable { mutableStateOf("") }
    val openedAsManager = rememberSaveable { manager }
    val live = workspace.tasks.firstOrNull { it.id == task.id }
    val stale = task.version > 0 && live?.version != task.version
    val roleChanged = openedAsManager != manager
    val permitted = !roleChanged && (manager || (task.version > 0 && live?.assigneeUid == uid))
    val titleError = ProjectInput.titleError(title)
    val descriptionError = ProjectInput.descriptionError(description)
    val hoursError = ProjectInput.hoursError(hours)
    val assigneeError = if (assignee != null && workspace.members.none { it.uid == assignee }) "Thành viên không còn trong nhóm. Chọn lại người thực hiện." else null
    val milestoneError = if (milestone != null && workspace.milestones.none { it.id == milestone }) "Cột mốc không còn tồn tại. Chọn lại hoặc bỏ liên kết." else null
    val hasNew = ProjectInput.clean(newItem).isNotEmpty()
    val newItemError = if (hasNew) ProjectInput.checklistItemError(newItem, items) else null
    val effectiveItems = if (manager && hasNew && newItemError == null) items + ChecklistItem(ProjectInput.clean(newItem)) else items
    val dirty = title != task.title || description != task.description || status != task.status.name || priority != task.priority ||
        assignee != task.assigneeUid || milestone != task.milestoneId || due != ProjectInput.deadlineText(task.dueAt) || hours != originalHours || items != task.checklist || hasNew
    val valid = permitted && !stale && effectiveItems.size <= ProjectInput.CHECKLIST_LIMIT &&
        (task.version == 0 || dirty) && (!manager || (titleError == null && descriptionError == null && hoursError == null &&
        assigneeError == null && milestoneError == null && newItemError == null && effectiveItems.all { ProjectInput.titleError(it.title) == null } && ProjectInput.deadlineError(due) == null))
    Editor(if (task.version == 0) "Thêm công việc" else "Cập nhật công việc", state, valid, dirty, dismiss,
        if (task.version == 0) "Tạo công việc" else "Lưu thay đổi", {
        if (valid) {
            val payload = mutableMapOf<String, Any?>("id" to task.id, "version" to task.version, "status" to status,
                "checklist" to effectiveItems.map { mapOf("title" to if (manager) ProjectInput.clean(it.title) else it.title, "done" to it.done) })
            if (manager) payload.putAll(mapOf("title" to ProjectInput.clean(title), "description" to ProjectInput.clean(description), "priority" to priority,
                "assigneeUid" to assignee, "milestoneId" to milestone, "dueAt" to retainedDate(due, task.dueAt), "estimatedHours" to ProjectInput.hours(hours)))
            save(payload)
        }
    }) {
        if (stale) Text("Công việc đã thay đổi hoặc bị xóa. Đóng và mở lại để tránh ghi đè thông tin của nhóm.", color = MaterialTheme.colorScheme.error)
        if (roleChanged) Text("Vai trò của bạn vừa thay đổi. Đóng và mở lại công việc để dùng quyền hiện tại.", color = MaterialTheme.colorScheme.error)
        if (!permitted) Text("Bạn không còn quyền cập nhật công việc này.", color = MaterialTheme.colorScheme.error)
        Field("Tên công việc", title, { title = it }, "task-title", titleError, enabled = manager && !state.busy, required = true, maxLength = ProjectInput.TITLE_LIMIT)
        Field("Mô tả / lý do bị chặn", description, { description = it }, "task-description", descriptionError, enabled = manager && !state.busy, lines = 3, maxLength = ProjectInput.DESCRIPTION_LIMIT)
        Choice("Trạng thái", status, TaskStatus.entries.map { it.name to it.label }, { status = it!! }, enabled = !state.busy && permitted)
        if (manager) {
            Choice("Ưu tiên", priority, listOf("LOW" to "Thấp", "MEDIUM" to "Vừa", "HIGH" to "Cao"), { priority = it!! }, enabled = !state.busy)
            Choice("Phân công", assignee, listOf(null to "Chưa phân công") + workspace.members.map { it.uid to it.email.ifBlank { it.uid } }, { assignee = it }, !state.busy, assigneeError)
            Choice("Cột mốc", milestone, listOf(null to "Không gắn cột mốc") + workspace.milestones.map { it.id to it.title }, { milestone = it }, !state.busy, milestoneError)
            DeadlineField(due, { due = it }, !state.busy, workspace.project.deadlineAt)
            Field("Số giờ dự kiến", hours, { hours = it }, "task-hours", hoursError, enabled = !state.busy, required = true, keyboard = KeyboardType.Decimal,
                hint = "0–1000 giờ · Có thể nhập 2,5 hoặc 2.5", inputBudget = 512)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Checklist (${effectiveItems.size}/${ProjectInput.CHECKLIST_LIMIT})", style = MaterialTheme.typography.titleMedium)
        if (items.isEmpty()) Text("Chia nhỏ công việc thành các bước có thể đánh dấu hoàn thành.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        items.forEachIndexed { index, item ->
            Row {
                Checkbox(item.done, { checked -> items = ArrayList(items.mapIndexed { i, v -> if (i == index) v.copy(done = checked) else v }) }, enabled = !state.busy && permitted)
                Text(item.title, Modifier.weight(1f).padding(top = 12.dp), style = MaterialTheme.typography.bodyMedium)
                if (manager) TextButton(onClick = { items = ArrayList(items.filterIndexed { i, _ -> i != index }) }, enabled = !state.busy) { Text("Xóa") }
            }
        }
        if (manager && items.size < ProjectInput.CHECKLIST_LIMIT) {
            Field("Mục checklist mới", newItem, { newItem = it }, "checklist-new", newItemError, enabled = !state.busy, maxLength = ProjectInput.TITLE_LIMIT,
                hint = "Mục đang nhập sẽ được thêm khi lưu công việc.")
            TextButton(onClick = { if (hasNew && newItemError == null) { items = ArrayList(effectiveItems); newItem = "" } },
                enabled = !state.busy && hasNew && newItemError == null) { Text("Thêm mục") }
        }
    }
}

@Composable
internal fun MilestoneEditor(state: ProjectState, milestone: Milestone, manager: Boolean, dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    var title by rememberSaveable { mutableStateOf(milestone.title) }
    var due by rememberSaveable { mutableStateOf(ProjectInput.deadlineText(milestone.dueAt)) }
    val workspace = state.workspace
    val stale = milestone.version > 0 && workspace?.milestones?.firstOrNull { it.id == milestone.id }?.version != milestone.version
    val titleError = ProjectInput.titleError(title)
    val dirty = title != milestone.title || due != ProjectInput.deadlineText(milestone.dueAt)
    val valid = manager && !stale && titleError == null && ProjectInput.deadlineError(due) == null && (milestone.version == 0 || dirty)
    Editor(if (milestone.version == 0) "Thêm cột mốc" else "Sửa cột mốc", state, valid, dirty, dismiss, "Lưu cột mốc", {
        if (valid) save(mapOf("id" to milestone.id, "version" to milestone.version, "title" to ProjectInput.clean(title), "dueAt" to retainedDate(due, milestone.dueAt)))
    }) {
        if (stale) Text("Cột mốc đã thay đổi hoặc bị xóa. Đóng và mở lại biểu mẫu.", color = MaterialTheme.colorScheme.error)
        if (!manager) Text("Bạn không còn quyền sửa cột mốc.", color = MaterialTheme.colorScheme.error)
        Field("Tên cột mốc", title, { title = it }, "milestone-title", titleError, enabled = !state.busy, required = true, maxLength = ProjectInput.TITLE_LIMIT)
        DeadlineField(due, { due = it }, !state.busy, workspace?.project?.deadlineAt)
    }
}
