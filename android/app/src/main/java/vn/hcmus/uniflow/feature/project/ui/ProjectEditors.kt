package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalResources
import vn.hcmus.uniflow.R
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.designsystem.DialogSystemBars
import vn.hcmus.uniflow.core.designsystem.frostedOutlinedFieldColors
import vn.hcmus.uniflow.core.designsystem.frostedAppearance
import vn.hcmus.uniflow.feature.project.domain.*
import java.math.BigDecimal
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import vn.hcmus.uniflow.core.settings.*
import androidx.compose.ui.platform.LocalConfiguration
import vn.hcmus.uniflow.core.designsystem.AppSpacing
import vn.hcmus.uniflow.core.designsystem.AppWindowInsets

@Composable
internal fun ProjectPopup(title: String, dismiss: () -> Unit, busy: Boolean = false,
    compact: Boolean = false, navigation: (@Composable () -> Unit)? = null, scrollKey: Any? = null,
    footer: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val inset = if (compact || LocalUserSettings.current.density == DisplayDensity.COMPACT) 11.dp else 15.dp
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false,
        dismissOnBackPress = !busy, dismissOnClickOutside = !busy)) {
        DialogSystemBars(dimAmount = 0.27f)
        BoxWithConstraints(Modifier.windowInsetsPadding(AppWindowInsets.safeDrawing).imePadding()
            .widthIn(max = 500.dp).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Surface(Modifier.fillMaxWidth().heightIn(max = maxHeight),
                shape = if (frostedAppearance) RoundedCornerShape(23.dp) else MaterialTheme.shapes.large,
                color = colors.surfaceContainerHigh, border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.padding(inset), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = dismiss, enabled = !busy, modifier = Modifier.size(36.dp)) {
                            Icon(UniFlowIcons.Close, LocalResources.current.getString(R.string.common_close), Modifier.size(17.dp))
                        }
                    }
                    navigation?.invoke()
                    val scroll = key(scrollKey) { rememberScrollState() }
                    Column(Modifier.weight(1f, fill = false).verticalScroll(scroll),
                        verticalArrangement = Arrangement.spacedBy(if (compact || LocalUserSettings.current.density == DisplayDensity.COMPACT) 5.dp else 8.dp),
                        content = content)
                    HorizontalDivider(color = colors.outlineVariant)
                    footer()
                }
            }
        }
    }
}

@Composable
private fun Editor(title: String, state: ProjectState, valid: Boolean, dirty: Boolean,
    dismiss: () -> Unit, saveLabel: String, save: () -> Unit, compact: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val strings = LocalResources.current
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val tryDismiss = { if (!state.busy) { if (dirty) confirmDiscard = true else dismiss() } }
    ProjectPopup(title, tryDismiss, state.busy, compact = compact, footer = {
        state.error?.let { Text(strings.getString(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = tryDismiss, enabled = !state.busy, contentPadding = ProjectButtonPadding) {
                Text(strings.getString(R.string.common_cancel))
            }
            FilledTonalButton(onClick = { focus.clearFocus(); keyboard?.hide(); save() },
                enabled = valid && !state.busy, contentPadding = ProjectButtonPadding, modifier = Modifier.testTag("form-save")) {
                if (state.busy) { CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Spacer(Modifier.width(6.dp)) }
                Text(if (state.busy) strings.getString(R.string.editor_sending) else saveLabel)
            }
        }
    }, content = content)
    if (confirmDiscard) AlertDialog(onDismissRequest = { confirmDiscard = false },
        title = { DialogSystemBars(); Text(strings.getString(R.string.editor_discard_title)) }, text = { Text(strings.getString(R.string.editor_discard_body)) },
        confirmButton = { TextButton(onClick = { confirmDiscard = false; dismiss() }) { Text(strings.getString(R.string.editor_discard)) } },
        dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(strings.getString(R.string.editor_keep)) } })
}

@Composable
private fun Field(label: String, value: String, change: (String) -> Unit, tag: String,
    validation: String? = null, enabled: Boolean = true, required: Boolean = false, maxLength: Int? = null,
    lines: Int = 1, keyboard: KeyboardType = KeyboardType.Text, hint: String = "", inputBudget: Int = maxOf(512, (maxLength ?: 256) * 2)) {
    val strings = LocalResources.current
    var focused by remember { mutableStateOf(false) }
    var blurred by rememberSaveable { mutableStateOf(false) }
    var rejected by rememberSaveable { mutableStateOf(false) }
    val displayError = if (rejected) strings.getString(R.string.editor_paste_rejected) else validation?.takeIf { blurred || (maxLength != null && ProjectInput.clean(value).length > maxLength) }
    OutlinedTextField(value, onValueChange = {
        if (it.length > inputBudget) {
            rejected = true
        } else { rejected = false; change(it) }
    }, label = { Text(label + if (required) " *" else "") }, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag(tag).onFocusChanged {
            if (focused && !it.isFocused) blurred = true
            focused = it.isFocused
        }.semantics { if (displayError != null) error(displayError) },
        singleLine = lines == 1, minLines = if (lines > 1 && LocalUserSettings.current.density == DisplayDensity.COMPACT) 2 else lines, maxLines = if (lines == 1) 1 else 5, isError = displayError != null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard,
            capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            autoCorrectEnabled = keyboard == KeyboardType.Text, imeAction = if (lines == 1) ImeAction.Next else ImeAction.Default),
        colors = frostedOutlinedFieldColors(),
        supportingText = if (displayError != null || focused && (hint.isNotBlank() || maxLength != null) ||
            maxLength != null && ProjectInput.clean(value).length > maxLength * 0.9) { { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(displayError ?: hint, Modifier.weight(1f), color = if (displayError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            maxLength?.let { Text("${ProjectInput.clean(value).length}/$it") }
        } } } else null)
}

@Composable
private fun Choice(label: String, value: String?, options: List<Pair<String?, String>>, change: (String?) -> Unit,
    enabled: Boolean = true, validation: String? = null) {
    Column {
        ProjectChoice(label, value, options, LocalResources.current.getString(R.string.editor_choice_gone),
            enabled, fullWidth = true, change = change)
        validation?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeadlineField(value: String, change: (String) -> Unit, enabled: Boolean, projectDeadline: Long? = null) {
    val strings = LocalResources.current
    val darkFrosted = frostedAppearance && MaterialTheme.colorScheme.background.luminance() < 0.3f
    var showDate by rememberSaveable { mutableStateOf(false) }
    var pendingDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickerError by rememberSaveable { mutableStateOf(false) }
    val dates = userDateFormatter()
    val prefs = LocalUserSettings.current
    val validation = ProjectInput.deadlineError(value).localized()
    val existing = if (validation == null) ProjectInput.deadline(value) else null
    val now = Calendar.getInstance()
    val initial = Calendar.getInstance().apply { timeInMillis = existing ?: now.timeInMillis }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(shape = RoundedCornerShape(8.dp), onClick = { showDate = true }, enabled = enabled, contentPadding = ProjectButtonPadding, modifier = Modifier.weight(1f).testTag("deadline-picker"),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (darkFrosted) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)) {
                Icon(UniFlowIcons.Calendar, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (existing == null) strings.getString(R.string.editor_choose_deadline) else dates.dateTime(existing))
            }
            if (value.isNotBlank()) TextButton(onClick = { change(""); pickerError = false }, enabled = enabled, contentPadding = ProjectButtonPadding) { Text(strings.getString(R.string.editor_clear_deadline)) }
        }
        if (existing != null) Text(strings.getString(R.string.editor_timezone, TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT, LocalConfiguration.current.locales[0])),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        (validation ?: strings.getString(R.string.editor_invalid_time).takeIf { pickerError })?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        if (existing != null && existing < System.currentTimeMillis()) Text(strings.getString(R.string.editor_past_deadline),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (existing != null && projectDeadline != null && existing > projectDeadline) Text(strings.getString(R.string.editor_after_project),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = ProjectInput.pickerDay(initial.timeInMillis), yearRange = 1900..9999)
        DatePickerDialog(onDismissRequest = { showDate = false },
            confirmButton = { TextButton(enabled = picker.selectedDateMillis != null, onClick = { pendingDay = picker.selectedDateMillis; showDate = false }) { Text(strings.getString(R.string.editor_choose_time)) } },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text(strings.getString(R.string.common_cancel)) } }) {
            DatePicker(picker, title = { DialogSystemBars(); Text(strings.getString(R.string.editor_choose_date), Modifier.padding(20.dp)) })
        }
    }
    pendingDay?.let { day ->
        val time = rememberTimePickerState(initialHour = initial.get(Calendar.HOUR_OF_DAY), initialMinute = initial.get(Calendar.MINUTE), is24Hour = when (prefs.time) { TimeStyle.H24 -> true; TimeStyle.H12 -> false; TimeStyle.SYSTEM -> android.text.format.DateFormat.is24HourFormat(LocalContext.current) })
        AlertDialog(onDismissRequest = { pendingDay = null }, title = { DialogSystemBars(); Text(strings.getString(R.string.editor_choose_time)) }, text = { TimeInput(time) },
            confirmButton = { TextButton(onClick = {
                try {
                    change(ProjectInput.deadlineText(ProjectInput.fromPicker(day, time.hour, time.minute)))
                    pickerError = false
                } catch (_: IllegalArgumentException) { pickerError = true }
                pendingDay = null
            }) { Text(strings.getString(R.string.common_confirm)) } }, dismissButton = { TextButton(onClick = { pendingDay = null }) { Text(strings.getString(R.string.common_cancel)) } })
    }
}

private fun retainedDate(value: String, original: Long?): Long? = if (value == ProjectInput.deadlineText(original)) original else ProjectInput.deadline(value)

@Composable
internal fun ProjectEditor(state: ProjectState, project: Project?, uid: String, dismiss: () -> Unit,
    retryCourses: () -> Unit = {}, inline: Boolean = false, reloadProject: (() -> Unit)? = null,
    save: (String, Map<String, Any?>) -> Unit) {
    val strings = LocalResources.current
    val id = rememberSaveable { project?.id ?: UUID.randomUUID().toString() }
    val originalVersion = rememberSaveable { project?.version ?: 0 }
    var title by rememberSaveable { mutableStateOf(project?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(project?.description.orEmpty()) }
    var due by rememberSaveable { mutableStateOf(ProjectInput.deadlineText(project?.deadlineAt)) }
    var course by rememberSaveable { mutableStateOf(project?.courseId) }
    var courseName by rememberSaveable { mutableStateOf(project?.courseName.orEmpty()) }
    var projectTemplate by rememberSaveable { mutableStateOf(ProjectTemplate.STANDARD) }
    val templateLanguage = projectTemplateLanguage()
    var icon by rememberSaveable { mutableStateOf(project?.icon ?: "folder") }
    var iconColor by rememberSaveable { mutableStateOf(project?.iconColor ?: "theme") }
    var slots by rememberSaveable { mutableStateOf(arrayListOf<MemberSlot>()) }
    var details by rememberSaveable { mutableStateOf(project != null && (project.description.isNotBlank() || project.courseId != null)) }
    val role = state.workspace?.members?.firstOrNull { it.uid == uid }?.role
    val originalCourse by rememberSaveable { mutableStateOf(project?.courseId) }
    val stale = project != null && project.version != originalVersion
    val permission = project == null || role in listOf("OWNER", "LEADER")
    val canSelectCourse = project == null || project.ownerUid == uid
    val courseChanged = course != originalCourse
    val courseError = if (course != null && courseChanged && canSelectCourse && !state.coursesLoading &&
        state.coursesError == null && state.courses.none { it.courseId == course }) strings.getString(R.string.editor_course_gone) else null
    val titleError = ProjectInput.titleError(title).localized(title)
    val descriptionError = ProjectInput.descriptionError(description).localized(description)
    val dirty = title != project?.title.orEmpty() || description != project?.description.orEmpty() || due != ProjectInput.deadlineText(project?.deadlineAt) ||
        course != project?.courseId || courseName != project?.courseName.orEmpty() ||
        icon != (project?.icon ?: "folder") || iconColor != (project?.iconColor ?: "theme") || slots.isNotEmpty() ||
        projectTemplate != ProjectTemplate.STANDARD
    val valid = permission && !stale && titleError == null && descriptionError == null && courseError == null && ProjectInput.deadlineError(due) == null && (project == null || dirty)
    val saveChanges = {
        if (valid) {
            val payload = mutableMapOf<String, Any?>("title" to ProjectInput.clean(title), "description" to ProjectInput.clean(description),
                "courseName" to ProjectInput.clean(courseName), "deadlineAt" to retainedDate(due, project?.deadlineAt),
                "version" to originalVersion, "icon" to icon, "iconColor" to iconColor)
            if (project == null || courseChanged) payload["courseId"] = course
            if (project == null) {
                payload["templateId"] = projectTemplate.id
                payload["templateLocale"] = templateLanguage
                if (slots.isNotEmpty()) payload["slots"] = slots.map { mapOf("name" to it.name.trim(), "role" to it.role) }
            }
            save(id, payload)
        }
    }
    val fields: @Composable () -> Unit = {
        if (stale) {
            Text(strings.getString(R.string.editor_project_stale), color = MaterialTheme.colorScheme.error)
            if (reloadProject != null) TextButton(onClick = reloadProject, enabled = !state.busy,
                contentPadding = ProjectButtonPadding) { Text(strings.getString(R.string.project_reload)) }
        }
        if (!permission) Text(strings.getString(R.string.editor_project_denied), color = MaterialTheme.colorScheme.error)
        Field(strings.getString(R.string.editor_project_name), title, { title = it }, "project-title", titleError, enabled = !state.busy, required = true, maxLength = ProjectInput.TITLE_LIMIT)
        if (project == null) ProjectTemplatePicker(projectTemplate, !state.busy) { projectTemplate = it }
        else ProjectTemplateInfo(project.template, locked = true)
        Text(strings.getString(R.string.editor_project_optional_hint), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        DeadlineField(due, { due = it }, !state.busy)
        Field(strings.getString(R.string.project_course_name_optional), courseName, { courseName = it },
            "project-course-name", null, enabled = !state.busy, maxLength = 120)
        ProjectAppearancePicker(icon, iconColor, !state.busy && permission && !stale, { icon = it }, { iconColor = it })
        if (!inline) TextButton(onClick = { details = !details }, modifier = Modifier.testTag("project-details-toggle"), enabled = !state.busy) {
            Text(strings.getString(if (details) R.string.project_less_details else R.string.project_more_details))
        }
        if (!details && !inline) (descriptionError ?: courseError)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        if (details || inline) {
            Field(strings.getString(R.string.editor_description), description, { description = it },
                "project-description", descriptionError, enabled = !state.busy, maxLength = ProjectInput.DESCRIPTION_LIMIT,
                lines = 2, hint = strings.getString(R.string.editor_description_hint))
            val courses = if (canSelectCourse) state.courses else emptyList()
            val linkedCourse = project?.linkedCourseName.orEmpty().ifBlank { strings.getString(R.string.editor_course_linked) }
            val retained = originalCourse?.takeIf { id -> courses.none { it.courseId == id } }
                ?.let { listOf(it to linkedCourse) }.orEmpty()
            val options = listOf(null to strings.getString(R.string.editor_course_none)) + courses.map { it.courseId to it.name } + retained
            if (courses.isNotEmpty() || course != null) Choice(strings.getString(R.string.editor_course_optional), course, options,
                { course = it }, enabled = canSelectCourse && !state.busy && !state.coursesLoading, validation = courseError)
            else if (canSelectCourse && !state.coursesLoading && state.coursesError == null) Text(strings.getString(R.string.editor_no_courses_optional),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (canSelectCourse && state.coursesLoading) Text(strings.getString(R.string.editor_courses_loading), style = MaterialTheme.typography.bodySmall)
            if (canSelectCourse) state.coursesError?.let {
                Text(strings.getString(it), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = retryCourses, enabled = !state.busy) { Text(strings.getString(R.string.editor_courses_retry)) }
            }
        }
        if (project == null) {
            slots.forEachIndexed { index, slot ->
                key(index) {
                    SlotFields(slot, !state.busy, true) { updated ->
                        slots = ArrayList(slots.toMutableList().apply { set(index, updated) })
                    }
                    TextButton(onClick = {
                        slots = ArrayList(slots.filterIndexed { position, _ -> index != position }
                            .mapIndexed { position, item -> item.copy(number = position + 1) })
                    }, enabled = !state.busy) { Text(strings.getString(R.string.common_delete)) }
                }
            }
            FilledTonalButton(onClick = {
                slots = ArrayList(slots + MemberSlot(UUID.randomUUID().toString(), "", "MEMBER", number = slots.size + 1))
            }, enabled = !state.busy && slots.size < 29, contentPadding = ProjectButtonPadding) {
                Text(strings.getString(R.string.project_slot_add))
            }
        }
    }
    if (inline) {
        fields()
        FilledTonalButton(onClick = saveChanges, enabled = valid && !state.busy, contentPadding = ProjectButtonPadding,
            modifier = Modifier.testTag("project-settings-save")) {
            Text(strings.getString(if (state.busy) R.string.editor_sending else R.string.editor_save))
        }
    } else {
        val label = strings.getString(if (project == null) R.string.project_create else R.string.project_edit)
        Editor(label, state, valid, dirty, dismiss,
            strings.getString(if (project == null) R.string.project_create else R.string.editor_save), saveChanges) { fields() }
    }
}

@Composable
internal fun JoinEditor(
    state: ProjectState, dismiss: () -> Unit,
    initialCode: String = "",
    preview: (String, (Map<String, Any?>) -> Unit) -> Unit, save: (String, String?) -> Unit
) {
    val strings = LocalResources.current
    var code by rememberSaveable(initialCode) { mutableStateOf(initialCode) }
    var checkedCode by rememberSaveable { mutableStateOf<String?>(null) }
    var requiresSlot by rememberSaveable { mutableStateOf(false) }
    var slots by rememberSaveable { mutableStateOf(arrayListOf<MemberSlot>()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val validation = ProjectInput.inviteError(code).localized(code)
    val canSubmit = validation == null && (code != checkedCode || !requiresSlot || selected != null)
    Editor(strings.getString(R.string.editor_join_title), state, canSubmit, code.isNotEmpty(), dismiss,
        strings.getString(if (checkedCode == code) R.string.editor_request_join else R.string.project_preview_invite), {
            if (checkedCode == code) save(code, selected)
            else preview(code) { result ->
                if (!result.containsKey("requiresSlot")) save(code, null)
                else {
                    checkedCode = code
                    requiresSlot = result["requiresSlot"] == true
                    slots = ArrayList(vn.hcmus.uniflow.feature.project.data.readMemberSlots(result["slots"]))
                    selected = null
                    if (!requiresSlot) save(code, null)
                }
            }
        }) {
        Text(strings.getString(R.string.editor_join_hint),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Field(strings.getString(R.string.editor_invite_code), code, {
            code = ProjectInput.inviteCode(it)
            checkedCode = null
            selected = null
        }, "invite-code", validation, enabled = !state.busy,
            required = true, maxLength = 16, keyboard = KeyboardType.Ascii, hint = strings.getString(R.string.editor_invite_hint), inputBudget = 256)
        if (checkedCode == code && requiresSlot) {
            if (slots.isEmpty()) Text(strings.getString(R.string.project_slots_taken))
            else Choice(strings.getString(R.string.project_slot_choose), selected, slots.map { it.id to it.slotLabel() },
                { selected = it }, enabled = !state.busy)
        }
    }
}

@Composable
internal fun TaskEditor(state: ProjectState, task: ProjectTask, workspace: Workspace, manager: Boolean, uid: String,
    dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    val strings = LocalResources.current
    var title by rememberSaveable { mutableStateOf(task.title) }
    var description by rememberSaveable { mutableStateOf(task.description) }
    var status by rememberSaveable { mutableStateOf(task.status.name) }
    var priority by rememberSaveable { mutableStateOf(task.priority) }
    var assignee by rememberSaveable { mutableStateOf(task.assigneeSlotId?.let { "slot:$it" } ?: task.assigneeUid) }
    val targetSlot = assignee?.takeIf { it.startsWith("slot:") }?.removePrefix("slot:")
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
    val titleError = ProjectInput.titleError(title).localized(title)
    val descriptionError = ProjectInput.descriptionError(description).localized(description)
    val hoursError = ProjectInput.hoursError(hours).localized(hours)
    val assigneeError = if (assignee != null && (if (targetSlot != null) workspace.project.slots.none { it.id == targetSlot } else workspace.members.none { it.uid == assignee })) strings.getString(R.string.editor_assignee_gone) else null
    val milestoneError = if (milestone != null && workspace.milestones.none { it.id == milestone }) strings.getString(R.string.editor_milestone_gone) else null
    val hasNew = ProjectInput.clean(newItem).isNotEmpty()
    val newItemError = if (hasNew) ProjectInput.checklistItemError(newItem, items).localized(newItem) else null
    val effectiveItems = if (manager && hasNew && newItemError == null) items + ChecklistItem(ProjectInput.clean(newItem)) else items
    val dirty = title != task.title || description != task.description || status != task.status.name || priority != task.priority ||
        assignee != (task.assigneeSlotId?.let { "slot:$it" } ?: task.assigneeUid) || milestone != task.milestoneId || due != ProjectInput.deadlineText(task.dueAt) || hours != originalHours || items != task.checklist || hasNew
    val valid = permitted && !stale && effectiveItems.size <= ProjectInput.CHECKLIST_LIMIT &&
        (task.version == 0 || dirty) && (!manager || (titleError == null && descriptionError == null && hoursError == null &&
        assigneeError == null && milestoneError == null && newItemError == null && effectiveItems.all { ProjectInput.titleError(it.title) == null } && ProjectInput.deadlineError(due) == null))
    Editor(if (task.version == 0) strings.getString(R.string.project_add_task) else strings.getString(R.string.project_update_task), state, valid, dirty, dismiss,
        if (task.version == 0) strings.getString(R.string.editor_create_task) else strings.getString(R.string.editor_save), {
        if (valid) {
            val payload = mutableMapOf<String, Any?>("id" to task.id, "version" to task.version, "status" to status,
                "checklist" to effectiveItems.map { mapOf("title" to if (manager) ProjectInput.clean(it.title) else it.title, "done" to it.done) })
            if (manager) payload.putAll(mapOf("title" to ProjectInput.clean(title), "description" to ProjectInput.clean(description), "priority" to priority,
                "assigneeUid" to assignee.takeIf { targetSlot == null }, "assigneeSlotId" to targetSlot, "milestoneId" to milestone, "dueAt" to retainedDate(due, task.dueAt), "estimatedHours" to ProjectInput.hours(hours)))
            save(payload)
        }
    }, compact = true) {
        if (stale) Text(strings.getString(R.string.editor_task_stale), color = MaterialTheme.colorScheme.error)
        if (roleChanged) Text(strings.getString(R.string.editor_role_changed), color = MaterialTheme.colorScheme.error)
        if (!permitted) Text(strings.getString(R.string.editor_task_denied), color = MaterialTheme.colorScheme.error)
        Field(strings.getString(R.string.editor_task_name), title, { title = it }, "task-title", titleError, enabled = manager && !state.busy, required = true, maxLength = ProjectInput.TITLE_LIMIT)
        Field(strings.getString(R.string.editor_task_description), description, { description = it }, "task-description", descriptionError, enabled = manager && !state.busy, lines = 2, maxLength = ProjectInput.DESCRIPTION_LIMIT)
        val statuses = TaskStatus.entries.filter { next ->
            !task.reviewRequired || if (!manager && task.status == TaskStatus.DONE) next == TaskStatus.DONE
            else (next != TaskStatus.DONE || task.status == TaskStatus.DONE) && (next != TaskStatus.REVIEW || task.status == TaskStatus.REVIEW)
        }
        val statusOptions = statuses.map { it.name to it.uiLabel() }
        if (manager) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f)) {
                    Choice(strings.getString(R.string.project_status_choose), status, statusOptions, { status = it!! }, enabled = !state.busy && permitted)
                }
                Box(Modifier.weight(1f)) {
                    Choice(strings.getString(R.string.editor_priority), priority, listOf(
                        "LOW" to strings.getString(R.string.editor_low), "MEDIUM" to strings.getString(R.string.editor_medium),
                        "HIGH" to strings.getString(R.string.editor_high)), { priority = it!! }, enabled = !state.busy)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f)) {
                    Choice(strings.getString(R.string.editor_assign), assignee,
                        listOf(null to strings.getString(R.string.project_unassigned)) + workspace.assignmentChoices(),
                        { assignee = it }, !state.busy, assigneeError)
                }
                Box(Modifier.weight(1f)) {
                    Choice(strings.getString(R.string.project_milestones), milestone,
                        listOf(null to strings.getString(R.string.editor_milestone_none)) + workspace.milestones.map { it.id to it.title },
                        { milestone = it }, !state.busy, milestoneError)
                }
            }
            DeadlineField(due, { due = it }, !state.busy, workspace.project.deadlineAt)
            Field(strings.getString(R.string.editor_hours), hours, { hours = it }, "task-hours", hoursError, enabled = !state.busy, required = true, keyboard = KeyboardType.Decimal,
                hint = strings.getString(R.string.editor_hours_hint), inputBudget = 512)
        } else Choice(strings.getString(R.string.project_status_choose), status, statusOptions, { status = it!! }, enabled = !state.busy && permitted)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(strings.getString(R.string.editor_checklist, effectiveItems.size, ProjectInput.CHECKLIST_LIMIT), style = MaterialTheme.typography.titleMedium)
        if (items.isEmpty()) Text(strings.getString(R.string.editor_checklist_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        items.forEachIndexed { index, item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(item.done, { checked -> items = ArrayList(items.mapIndexed { i, v -> if (i == index) v.copy(done = checked) else v }) }, enabled = !state.busy && permitted)
                Text(item.title, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                if (manager) TextButton(onClick = { items = ArrayList(items.filterIndexed { i, _ -> i != index }) },
                    enabled = !state.busy, contentPadding = ProjectButtonPadding) { Text(strings.getString(R.string.common_delete)) }
            }
        }
        if (manager && items.size < ProjectInput.CHECKLIST_LIMIT) {
            Field(strings.getString(R.string.editor_checklist_new), newItem, { newItem = it }, "checklist-new", newItemError, enabled = !state.busy, maxLength = ProjectInput.TITLE_LIMIT,
                hint = strings.getString(R.string.editor_checklist_pending))
            TextButton(onClick = { if (hasNew && newItemError == null) { items = ArrayList(effectiveItems); newItem = "" } },
                enabled = !state.busy && hasNew && newItemError == null) { Text(strings.getString(R.string.editor_checklist_add)) }
        }
    }
}

@Composable
internal fun MilestoneEditor(state: ProjectState, milestone: Milestone, manager: Boolean, dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    val strings = LocalResources.current
    var title by rememberSaveable { mutableStateOf(milestone.title) }
    var due by rememberSaveable { mutableStateOf(ProjectInput.deadlineText(milestone.dueAt)) }
    val workspace = state.workspace
    var linkTasks by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var changes by rememberSaveable { mutableStateOf(arrayListOf<MilestoneTaskChange>()) }
    val tasks = workspace?.tasks.orEmpty()
    val staleLinks = changes.any { change -> tasks.none { it.id == change.id && it.version == change.version } }
    val stale = milestone.version > 0 && workspace?.milestones?.firstOrNull { it.id == milestone.id }?.version != milestone.version
    val titleError = ProjectInput.titleError(title).localized(title)
    val dirty = title != milestone.title || due != ProjectInput.deadlineText(milestone.dueAt) || changes.isNotEmpty()
    val valid = manager && !stale && !staleLinks && titleError == null && ProjectInput.deadlineError(due) == null && (milestone.version == 0 || dirty)
    Editor(if (milestone.version == 0) strings.getString(R.string.project_add_milestone) else strings.getString(R.string.editor_milestone_edit), state, valid, dirty, dismiss, strings.getString(R.string.editor_milestone_save), {
        if (valid) save(mapOf("id" to milestone.id, "version" to milestone.version, "title" to ProjectInput.clean(title),
            "dueAt" to retainedDate(due, milestone.dueAt), "taskLinks" to changes.takeIf { it.isNotEmpty() }?.map {
                mapOf("id" to it.id, "version" to it.version, "linked" to it.linked)
            }))
    }) {
        if (stale || staleLinks) Text(strings.getString(R.string.editor_milestone_stale), color = MaterialTheme.colorScheme.error)
        if (!manager) Text(strings.getString(R.string.editor_milestone_denied), color = MaterialTheme.colorScheme.error)
        Field(strings.getString(R.string.editor_milestone_name), title, { title = it }, "milestone-title", titleError, enabled = !state.busy, required = true, maxLength = ProjectInput.TITLE_LIMIT)
        DeadlineField(due, { due = it }, !state.busy, workspace?.project?.deadlineAt)
        val selected = changes.associateBy { it.id }
        val count = tasks.count { selected[it.id]?.linked ?: (it.milestoneId == milestone.id) }
        OutlinedButton(onClick = { linkTasks = !linkTasks }, enabled = manager && !state.busy, contentPadding = ProjectButtonPadding) {
            Text(strings.getString(R.string.project_milestone_link_tasks, count))
        }
        if (linkTasks) {
            P1Field(strings.getString(R.string.project_milestone_search_tasks), query, { query = it }, !state.busy)
            val search = ProjectInput.searchKey(query)
            val candidates = tasks.filter { search in ProjectInput.searchKey(it.title) }
                .sortedWith(compareByDescending<ProjectTask> { selected[it.id]?.linked ?: (it.milestoneId == milestone.id) }.thenBy { it.title })
            if (candidates.isEmpty()) Text(strings.getString(R.string.project_milestone_no_tasks), style = MaterialTheme.typography.bodySmall)
            candidates.forEach { task ->
                val initial = task.milestoneId == milestone.id
                val checked = selected[task.id]?.linked ?: initial
                val previous = workspace?.milestones?.firstOrNull { it.id == task.milestoneId && it.id != milestone.id }
                val canChange = manager && !state.busy && (selected.containsKey(task.id) || changes.size < 200)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled = canChange,
                    role = Role.Checkbox, onValueChange = { link ->
                        val retained = changes.filterNot { it.id == task.id }
                        changes = ArrayList(if (link == initial) retained else retained + MilestoneTaskChange(task.id, task.version, link))
                    }), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked, onCheckedChange = null, enabled = canChange)
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.bodyMedium)
                        if (previous != null) Text(strings.getString(R.string.project_milestone_task_current, previous.title), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private data class MilestoneTaskChange(val id: String, val version: Int, val linked: Boolean) : java.io.Serializable
