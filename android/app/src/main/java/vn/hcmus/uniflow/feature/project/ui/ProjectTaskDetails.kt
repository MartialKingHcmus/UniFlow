package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.AppTabItem
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.feature.project.domain.*
import java.text.NumberFormat

private enum class TaskSection(val label: Int) {
    DETAILS(R.string.project_task_details), SUBMISSION(R.string.project_task_submissions),
    COMMENTS(R.string.project_task_comments), ACTIVITY(R.string.project_task_activity)
}

@Composable
internal fun TaskDetailsPopup(vm: ProjectViewModel, state: ProjectState, workspace: Workspace, task: ProjectTask,
    manager: Boolean, dateText: (Long?) -> String, close: () -> Unit, edit: () -> Unit, delete: () -> Unit) {
    var section by rememberSaveable(workspace.project.id, task.id) { mutableStateOf(TaskSection.DETAILS) }
    val sections = rememberSaveableStateHolder()
    val canEdit = (manager || task.assigneeUid == vm.uid) && !(task.reviewRequired && task.status == TaskStatus.REVIEW)
    val p1Error = state.p1Error

    ProjectPopup(task.title, close, state.busy, compact = true, scrollKey = section, navigation = {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            TaskSection.entries.forEach { item ->
                AppTabItem(s(item.label), item == section, { section = item },
                    Modifier.weight(1f).fillMaxHeight(), wrapLabel = true)
            }
        }
        HorizontalDivider()
    }, footer = {
        state.error?.let { Text(s(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (manager) TextButton(onClick = delete, enabled = !state.busy, contentPadding = ProjectButtonPadding,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text(s(R.string.common_delete))
            }
            Spacer(Modifier.weight(1f))
            if (canEdit) FilledTonalButton(onClick = edit, enabled = !state.busy, contentPadding = ProjectButtonPadding) {
                Text(s(R.string.project_update_task))
            } else TextButton(onClick = close, enabled = !state.busy, contentPadding = ProjectButtonPadding) {
                Text(s(R.string.common_close))
            }
        }
    }) {
        sections.SaveableStateProvider(section.name) {
            when (section) {
                TaskSection.DETAILS -> TaskOverview(workspace, task, dateText)
                TaskSection.ACTIVITY -> TaskActivity(workspace, task.id, dateText)
                TaskSection.COMMENTS -> TaskComments(vm, state, workspace, task)
                TaskSection.SUBMISSION -> when {
                    state.p1Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    p1Error != null -> Text(s(p1Error), color = MaterialTheme.colorScheme.error)
                    else -> TaskSubmissions(vm, state, workspace, task, manager)
                }
            }
        }
    }
}

@Composable
private fun TaskOverview(w: Workspace, task: ProjectTask, dateText: (Long?) -> String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
            Row(Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).background(statusTint(task.status), CircleShape))
                Text(task.status.uiLabel(), style = MaterialTheme.typography.labelMedium)
            }
        }
        val priority = when (task.priority) {
            "HIGH" -> R.string.editor_high
            "LOW" -> R.string.editor_low
            else -> R.string.editor_medium
        }
        Text(s(R.string.project_task_priority_value, s(priority)), style = MaterialTheme.typography.labelMedium,
            color = if (task.priority == "HIGH") colors.error else colors.onSurfaceVariant)
    }
    val assignee = w.members.firstOrNull { it.uid == task.assigneeUid }?.let { it.email.ifBlank { it.uid } }
    val slot = w.project.slots.firstOrNull { it.id == task.assigneeSlotId }
    val milestone = w.milestones.firstOrNull { it.id == task.milestoneId }
    val locale = LocalConfiguration.current.locales[0]
    val number = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TaskValue(UniFlowIcons.Person, s(R.string.editor_assign), assignee ?: slot?.slotLabel() ?: s(R.string.project_unassigned))
            milestone?.let { TaskValue(UniFlowIcons.Target, s(R.string.project_milestones), it.title) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TaskValue(UniFlowIcons.Calendar, s(R.string.project_task_due), dateText(task.dueAt).ifBlank { s(R.string.project_no_deadline) })
            if (task.estimatedHours > 0) TaskValue(UniFlowIcons.Clock, s(R.string.editor_hours),
                s(R.string.project_hours_value, number.format(task.estimatedHours)))
        }
    }
    if (task.description.isNotBlank()) {
        HorizontalDivider()
        Text(s(R.string.editor_task_description), style = MaterialTheme.typography.titleSmall)
        Text(task.description, style = MaterialTheme.typography.bodyMedium)
    }
    if (task.checklist.isNotEmpty()) {
        HorizontalDivider()
        val done = task.checklist.count { it.done }
        Text(s(R.string.project_task_checklist_value, done, task.checklist.size), style = MaterialTheme.typography.titleSmall)
        LinearProgressIndicator(progress = { done.toFloat() / task.checklist.size }, modifier = Modifier.fillMaxWidth().height(4.dp))
        task.checklist.forEach { item ->
            Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(if (item.done) "✓" else "○", style = MaterialTheme.typography.labelLarge,
                    color = if (item.done) colors.primary else colors.onSurfaceVariant)
                Text(item.title, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TaskValue(icon: ImageVector, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TaskActivity(w: Workspace, taskId: String, dateText: (Long?) -> String) {
    val history = w.history.filter { it.taskId == taskId }.take(15)
    if (history.isEmpty()) Text(s(R.string.project_task_no_activity), style = MaterialTheme.typography.bodySmall)
    history.forEach { log ->
        val actor = w.members.firstOrNull { it.uid == log.actorUid }?.email?.takeIf { it.isNotBlank() } ?: s(R.string.project_former_member)
        val previous = TaskStatus.entries.firstOrNull { it.name == log.previousStatus }?.uiLabel() ?: s(R.string.project_new)
        val next = TaskStatus.entries.firstOrNull { it.name == log.nextStatus }?.uiLabel() ?: s(
            if (log.action == "deleteTask") R.string.project_history_deleted else R.string.project_history_updated
        )
        Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (previous == next) s(R.string.project_history_updated) else "$previous → $next",
                style = MaterialTheme.typography.titleSmall)
            Text("$actor · ${dateText(log.at)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider()
    }
}
