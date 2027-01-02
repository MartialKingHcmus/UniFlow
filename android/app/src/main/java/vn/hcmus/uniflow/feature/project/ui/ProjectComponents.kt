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
        Text(value, fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.Normal, letterSpacing = (-1).sp)
        caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
internal fun ProjectListCard(project: Project, owner: Boolean, deadline: String, onClick: () -> Unit) {
    val settings = LocalUserSettings.current
    val interaction = remember { MutableInteractionSource() }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val shape = RoundedCornerShape(if (dark) 24.dp else 28.dp)
    val gradient = dark && frostedAppearance
    val cardModifier = Modifier.fillMaxWidth().then(
        if (gradient) Modifier.clip(shape).background(frostedSurfaceBrush()) else Modifier
    ).pressFeedback(interaction)
    Surface(onClick = onClick, interactionSource = interaction, modifier = cardModifier, shape = shape,
        color = if (gradient) Color.Transparent else if (dark) MaterialTheme.colorScheme.surface.copy(alpha = 0.82f) else if (frostedAppearance) Color.White.copy(alpha = 0.38f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.8f))) {
        Row(Modifier.padding(settings.inset + 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(UniFlowIcons.Project, null, Modifier.size(23.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(if (owner) R.string.project_owner else R.string.project_member) + " · " + deadline.ifBlank { stringResource(R.string.project_no_deadline) },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(UniFlowIcons.Arrow, stringResource(R.string.project_open), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ProjectEmptyState() {
    GlassCard(Modifier.fillMaxWidth()) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(UniFlowIcons.Project, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Text(stringResource(R.string.project_empty_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.project_empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ProjectProgressCard(summary: Progress, tasks: List<ProjectTask>) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val fraction = if (summary.total > 0) summary.done.toFloat() / summary.total else 0f
    val reduced = LocalUserSettings.current.reduceMotion
    var appeared by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { appeared = true }
    val displayedFraction by animateFloatAsState(if (appeared) fraction else 0f, tween(motionMillis(420)), label = "task-completion")
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.project_progress), style = MaterialTheme.typography.titleMedium)
            Icon(UniFlowIcons.Chart, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.secondary)
        }
        Text(summary.percent?.let { "$it%" } ?: "—", fontSize = 48.sp, lineHeight = 54.sp, fontWeight = FontWeight.Normal, letterSpacing = (-2).sp)
        if (summary.total > 0 && !dark) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.24f))
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }) {
                if (displayedFraction > 0f) Box(Modifier.fillMaxWidth(displayedFraction).fillMaxHeight().clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFADAA), Color(0xFFF7C765), Color(0xFF87E663)))))
                if (displayedFraction > 0f && displayedFraction < 1f) Box(Modifier.offset(x = (maxWidth * displayedFraction - 1.dp).coerceAtLeast(0.dp))
                    .align(Alignment.CenterStart).width(2.dp).height(24.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)))
            }
        }
        if (summary.total > 0 && dark) Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50))) {
            TaskStatus.entries.forEach { status ->
                val count = tasks.count { it.status == status }
                if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(statusTint(status)))
            }
        }
        Text(if (summary.total == 0) stringResource(R.string.project_no_tasks) else stringResource(R.string.project_tasks_completed, summary.done, summary.total),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TaskStatus.entries.forEach { status ->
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
    dateText: (Long?) -> String, openTask: (ProjectTask) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(TaskStatus.TODO.name) }
    val gap = LocalUserSettings.current.gap
    BoxWithConstraints {
        if (maxWidth < 600.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskStatus.entries.forEach { status ->
                        FilterChip(selected = selected == status.name, onClick = { selected = status.name }, shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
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
            Surface(onClick = { openTask(task) }, interactionSource = interaction, modifier = Modifier.fillMaxWidth().pressFeedback(interaction).heightIn(min = 64.dp), shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.8f)),
                color = if (dark) MaterialTheme.colorScheme.surface.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.38f)) {
                Column(Modifier.padding(settings.inset + 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val assignee = members.firstOrNull { it.uid == task.assigneeUid }?.email ?: stringResource(R.string.project_unassigned)
                        PersonMark(assignee, Modifier.size(28.dp))
                        Text(assignee, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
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
