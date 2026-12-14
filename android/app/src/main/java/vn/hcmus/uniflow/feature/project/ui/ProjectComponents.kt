package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.settings.*
import vn.hcmus.uniflow.feature.project.domain.*

@Composable
internal fun TaskStatus.uiLabel(): String = stringResource(when (this) {
    TaskStatus.TODO -> R.string.status_todo; TaskStatus.IN_PROGRESS -> R.string.status_in_progress
    TaskStatus.REVIEW -> R.string.status_review; TaskStatus.DONE -> R.string.status_done; TaskStatus.BLOCKED -> R.string.status_blocked
})

@Composable
internal fun MetricTile(label: String, value: String, modifier: Modifier = Modifier, caption: String? = null) {
    Column(modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
internal fun ProjectListCard(project: Project, owner: Boolean, deadline: String, onClick: () -> Unit) {
    val settings = LocalUserSettings.current
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
        Row(Modifier.padding(vertical = settings.rowInset), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(UniFlowIcons.Project, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(project.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(if (owner) R.string.project_owner else R.string.project_member) + " · " + deadline.ifBlank { stringResource(R.string.project_no_deadline) },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(UniFlowIcons.Arrow, stringResource(R.string.project_open), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
internal fun ProjectEmptyState() {
    val settings = LocalUserSettings.current
    Column(Modifier.fillMaxWidth().padding(vertical = settings.inset), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.project_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.project_empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ProjectProgressCard(summary: Progress, tasks: List<ProjectTask>) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalUserSettings.current.gap)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.project_progress), style = MaterialTheme.typography.titleSmall)
            Text(summary.percent?.let { "$it%" } ?: "—", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        if (summary.total > 0) LinearProgressIndicator(progress = { summary.done.toFloat() / summary.total }, modifier = Modifier.fillMaxWidth().height(4.dp))
        Text(if (summary.total == 0) stringResource(R.string.project_no_tasks) else stringResource(R.string.project_tasks_completed, summary.done, summary.total),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TaskStatus.entries.forEach { status ->
                Text("${status.uiLabel()} ${tasks.count { it.status == status }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ProjectTaskBoard(tasks: List<ProjectTask>, members: List<Member>, now: Long,
    dateText: (Long?) -> String, openTask: (ProjectTask) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(TaskStatus.TODO.name) }
    val gap = LocalUserSettings.current.gap
    BoxWithConstraints {
        if (maxWidth < 600.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskStatus.entries.forEach { status ->
                        FilterChip(selected = selected == status.name, onClick = { selected = status.name },
                            label = { Text("${status.uiLabel()} ${tasks.count { it.status == status }}") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                TaskColumn(TaskStatus.valueOf(selected), tasks, members, now, dateText, Modifier.fillMaxWidth(), openTask)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                TaskStatus.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { status -> TaskColumn(status, tasks, members, now, dateText, Modifier.weight(1f), openTask) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskColumn(status: TaskStatus, tasks: List<ProjectTask>, members: List<Member>, now: Long,
    dateText: (Long?) -> String, modifier: Modifier, openTask: (ProjectTask) -> Unit) {
    val items = tasks.filter { it.status == status }.sortedBy { it.dueAt ?: Long.MAX_VALUE }
    val settings = LocalUserSettings.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(settings.gap)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(status.uiLabel(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(items.size.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (items.isEmpty()) Text(stringResource(R.string.project_status_empty), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        items.forEach { task ->
            Surface(onClick = { openTask(task) }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp), shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(settings.inset), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(members.firstOrNull { it.uid == task.assigneeUid }?.email ?: stringResource(R.string.project_unassigned),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(when (task.priority) { "HIGH" -> R.string.project_priority_high; "LOW" -> R.string.project_priority_low; else -> R.string.project_priority_medium }),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (task.checklist.isNotEmpty()) Text(stringResource(R.string.project_check_steps, task.checklist.count { it.done }, task.checklist.size), style = MaterialTheme.typography.labelSmall)
                        if (task.isOverdue(now)) Text(stringResource(R.string.project_overdue), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    task.dueAt?.let { Text(dateText(it), style = MaterialTheme.typography.bodySmall,
                        color = if (task.isOverdue(now)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}
