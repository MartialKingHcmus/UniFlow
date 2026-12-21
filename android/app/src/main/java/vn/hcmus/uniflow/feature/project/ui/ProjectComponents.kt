package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import vn.hcmus.uniflow.core.designsystem.*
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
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
        Text(value, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
        caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
internal fun ProjectList(state: ProjectState, uid: String, query: String, dates: (Long?) -> String, openProject: (String) -> Unit) {
    val key = ProjectInput.searchKey(query)
    val matches = state.projects.filter { project ->
        key in ProjectInput.searchKey(project.title) || key in ProjectInput.searchKey(projectCourseLabel(project, state).orEmpty())
    }
    if (matches.isEmpty()) {
        Text(stringResource(R.string.project_search_empty), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val (owned, contributed) = matches.partition { it.ownerUid == uid }
    listOf(R.string.project_yours to owned, R.string.project_contributed to contributed).forEach { (section, projects) ->
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(section), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (projects.isEmpty()) {
                val empty = if (key.isNotEmpty()) R.string.project_search_empty
                    else if (section == R.string.project_yours) R.string.project_owned_empty else R.string.project_contributed_empty
                Text(stringResource(empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            projects.forEach { project ->
                val course = projectCourseLabel(project, state) ?: stringResource(
                    if (project.courseId == null) R.string.project_course_unspecified else R.string.editor_course_linked
                )
                ProjectListCard(project, course, dates(project.deadlineAt)) { openProject(project.id) }
            }
        }
    }
}

@Composable
private fun ProjectListCard(project: Project, course: String, deadline: String, onClick: () -> Unit) {
    val settings = LocalUserSettings.current
    val interaction = remember { MutableInteractionSource() }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val shape = RoundedCornerShape(20.dp)
    val gradient = dark && frostedAppearance
    val cardModifier = Modifier.fillMaxWidth().then(
        if (gradient) Modifier.clip(shape).background(frostedSurfaceBrush()) else Modifier
    ).pressFeedback(interaction)
    Surface(onClick = onClick, interactionSource = interaction, modifier = cardModifier, shape = shape,
        color = if (gradient) Color.Transparent else if (dark) MaterialTheme.colorScheme.surface.copy(alpha = 0.82f) else if (frostedAppearance) Color.White.copy(alpha = 0.38f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.8f))) {
        Row(Modifier.padding(settings.inset), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProjectBadge(project.icon, project.iconColor, Modifier.size(36.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(project.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(UniFlowIcons.Book, null, Modifier.size(13.dp), tint = muted)
                    Text(course, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(UniFlowIcons.Team, null, Modifier.size(13.dp), tint = muted)
                        val count = project.memberCount
                        Text(if (count == null) stringResource(R.string.project_list_member_count_unknown)
                            else pluralStringResource(R.plurals.project_list_member_count, count, count),
                            style = MaterialTheme.typography.labelSmall, color = muted)
                    }
                    Text(deadline.ifBlank { stringResource(R.string.project_no_deadline) },
                        style = MaterialTheme.typography.labelSmall, color = muted)
                }
            }
            Icon(UniFlowIcons.Arrow, stringResource(R.string.project_open), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ProjectEmptyState() {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(UniFlowIcons.Project, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.project_empty_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.project_empty_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ProjectProgressCard(summary: Progress, tasks: List<ProjectTask>, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val fraction = if (summary.total > 0) summary.done.toFloat() / summary.total else 0f
    val reduced = LocalUserSettings.current.reduceMotion
    var appeared by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { appeared = true }
    val displayedFraction by animateFloatAsState(if (appeared) fraction else 0f, tween(motionMillis(420)), label = "task-completion")
    GlassCard(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.project_progress), style = MaterialTheme.typography.titleMedium)
            Text(summary.percent?.let { "$it%" } ?: "—", fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
        }
        if (summary.total > 0 && !dark) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.24f))
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }) {
                if (displayedFraction > 0f) Box(Modifier.fillMaxWidth(displayedFraction).fillMaxHeight().clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFADAA), Color(0xFFF7C765), Color(0xFF87E663)))))
                if (displayedFraction > 0f && displayedFraction < 1f) Box(Modifier.offset(x = (maxWidth * displayedFraction - 1.dp).coerceAtLeast(0.dp))
                    .align(Alignment.CenterStart).width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)))
            }
        }
        if (summary.total > 0 && dark) Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))) {
            TaskStatus.entries.forEach { status ->
                val count = tasks.count { it.status == status }
                if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(statusTint(status)))
            }
        }
        Text(if (summary.total == 0) stringResource(R.string.project_no_tasks) else stringResource(R.string.project_tasks_completed, summary.done, summary.total),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (summary.total > 0) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TaskStatus.entries.filter { status -> tasks.any { it.status == status } }.forEach { status ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(statusTint(status)))
                    Text("${status.uiLabel()} ${tasks.count { it.status == status }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun ProjectTaskBoard(tasks: List<ProjectTask>, members: List<Member>, now: Long,
    dateText: (Long?) -> String, slots: List<MemberSlot> = emptyList(), showMatchingStatuses: Boolean = false, openTask: (ProjectTask) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(TaskStatus.TODO.name) }
    val gap = LocalUserSettings.current.gap
    if (showMatchingStatuses) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            TaskStatus.entries.filter { status -> tasks.any { it.status == status } }.forEach { status ->
                TaskColumn(status, tasks, members, slots, now, dateText, Modifier.fillMaxWidth(), openTask)
            }
        }
        return
    }
    BoxWithConstraints {
        if (maxWidth < 600.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskStatus.entries.forEach { status ->
                        ProjectFilter("${status.uiLabel()} ${tasks.count { it.status == status }}",
                            selected == status.name, { selected = status.name })
                    }
                }
                TaskColumn(TaskStatus.valueOf(selected), tasks, members, slots, now, dateText, Modifier.fillMaxWidth(), openTask)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                TaskStatus.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { status -> TaskColumn(status, tasks, members, slots, now, dateText, Modifier.weight(1f), openTask) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskColumn(status: TaskStatus, tasks: List<ProjectTask>, members: List<Member>, slots: List<MemberSlot>, now: Long,
    dateText: (Long?) -> String, modifier: Modifier, openTask: (ProjectTask) -> Unit) {
    val items = tasks.filter { it.status == status }.sortedBy { it.dueAt ?: Long.MAX_VALUE }
    val settings = LocalUserSettings.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    Column(modifier, verticalArrangement = Arrangement.spacedBy(settings.gap)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(statusTint(status)))
                Text(status.uiLabel(), style = MaterialTheme.typography.titleMedium)
            }
            Text(items.size.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (items.isEmpty()) Text(stringResource(R.string.project_status_empty), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        items.forEach { task ->
            val interaction = remember(task.id) { MutableInteractionSource() }
            Surface(onClick = { openTask(task) }, interactionSource = interaction, modifier = Modifier.fillMaxWidth().pressFeedback(interaction).heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.8f)),
                color = if (dark) MaterialTheme.colorScheme.surface.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.38f)) {
                Column(Modifier.padding(horizontal = settings.inset, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val assignee = members.firstOrNull { it.uid == task.assigneeUid }?.email ?: slots.firstOrNull { it.id == task.assigneeSlotId }?.slotLabel() ?: stringResource(R.string.project_unassigned)
                        PersonMark(assignee, Modifier.size(21.dp))
                        Text(assignee, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(when (task.priority) { "HIGH" -> R.string.project_priority_high; "LOW" -> R.string.project_priority_low; else -> R.string.project_priority_medium }),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (task.checklist.isNotEmpty()) Text(stringResource(R.string.project_check_steps, task.checklist.count { it.done }, task.checklist.size), style = MaterialTheme.typography.labelSmall)
                        if (task.isOverdue(now)) Text(stringResource(R.string.project_overdue), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    task.dueAt?.let { Text(dateText(it), style = MaterialTheme.typography.labelSmall,
                        color = if (task.isOverdue(now)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}
