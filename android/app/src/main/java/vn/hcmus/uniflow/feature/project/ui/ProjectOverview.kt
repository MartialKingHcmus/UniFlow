package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.feature.project.domain.*
import java.text.NumberFormat

@Composable
internal fun ProjectOverview(
    workspace: Workspace,
    state: ProjectState,
    fileState: ProjectFilesState,
    now: Long,
    dateText: (Long?) -> String,
    openSection: (String) -> Unit,
    openTask: (ProjectTask) -> Unit
) {
    val next = state.p1.meetings.filter { it.number("startAt") > now }.minByOrNull { it.number("startAt") }
    val startsAt = next?.number("startAt")?.toLong()
    val weeklyTasks = remember(workspace.tasks, now) { tasksDueThisWeek(workspace.tasks, now) }

    GlassCard(Modifier.fillMaxWidth()) {
        val meetingTitle = if (startsAt == null) stringResource(R.string.project_next_meeting)
            else stringResource(R.string.project_next_meeting_in, meetingCountdown(startsAt - now))
        val meetingDetail = when {
            state.p1Loading -> stringResource(R.string.project_loading)
            state.p1Error != null -> stringResource(R.string.project_overview_unavailable)
            next != null -> listOf(next.text("title"), dateText(startsAt)).filter(String::isNotBlank).joinToString(" · ")
            else -> stringResource(R.string.project_no_next_meeting)
        }
        Row(Modifier.fillMaxWidth().clickable { openSection("meetings") }.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(UniFlowIcons.Calendar, null, Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(meetingTitle, style = MaterialTheme.typography.titleSmall)
                Text(meetingDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(UniFlowIcons.Arrow, null, Modifier.size(16.dp))
        }
        HorizontalDivider()
        val readyFiles = fileState.documents.count { it.status == "READY" }
        val links = state.p1.resources.count { it.text("documentId").isBlank() }
        val assetCount = when {
            state.p1Loading || fileState.loading -> stringResource(R.string.project_loading)
            state.p1Error != null || fileState.readFailed -> stringResource(R.string.project_overview_unavailable)
            else -> pluralStringResource(R.plurals.project_asset_total, readyFiles + links, readyFiles + links)
        }
        Row(Modifier.fillMaxWidth().clickable { openSection("delivery") }.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(UniFlowIcons.File, null, Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.p1_delivery), style = MaterialTheme.typography.titleSmall)
                Text(assetCount, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(UniFlowIcons.Arrow, null, Modifier.size(16.dp))
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.project_tasks_this_week), style = MaterialTheme.typography.titleMedium)
        if (weeklyTasks.isEmpty()) Text(stringResource(R.string.project_no_weekly_tasks), style = MaterialTheme.typography.bodySmall)
        weeklyTasks.forEach { task ->
            Row(Modifier.fillMaxWidth().clickable { openTask(task) }.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(task.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(dateText(task.dueAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(7.dp).background(statusTint(task.status), CircleShape))
                    Text(task.status.uiLabel(), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.project_weekly_hours), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.project_weekly_hours_hint), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val hoursByMember = weeklyTasks.groupingBy { it.assigneeUid }.fold(0.0) { total, task -> total + task.estimatedHours }
        val scale = (workspace.members.maxOfOrNull { hoursByMember[it.uid] ?: 0.0 } ?: 0.0).coerceAtLeast(1.0)
        val locale = LocalConfiguration.current.locales[0]
        val format = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 } }
        workspace.members.forEach { member ->
            val hours = hoursByMember[member.uid] ?: 0.0
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(member.email.ifBlank { member.uid }, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.project_hours_value, format.format(hours)), style = MaterialTheme.typography.labelMedium)
            }
            Box(Modifier.fillMaxWidth().height(7.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)) {
                if (hours > 0) Box(Modifier.fillMaxWidth((hours / scale).toFloat().coerceIn(0f, 1f)).fillMaxHeight()
                    .background(MaterialTheme.colorScheme.secondary, CircleShape))
            }
        }
    }
}

@Composable
private fun meetingCountdown(remaining: Long): String {
    val minutes = ((remaining + 59_999) / 60_000).toInt()
    return when {
        remaining >= 86_400_000 -> (remaining / 86_400_000).toInt().let { pluralStringResource(R.plurals.project_countdown_days, it, it) }
        remaining >= 3_600_000 -> (remaining / 3_600_000).toInt().let { pluralStringResource(R.plurals.project_countdown_hours, it, it) }
        else -> pluralStringResource(R.plurals.project_countdown_minutes, minutes, minutes)
    }
}

@Composable
internal fun ProjectOverviewMembers(
    workspace: Workspace,
    role: String?,
    busy: Boolean,
    inviteCode: String?,
    createInvite: () -> Unit,
    copyInvite: (String) -> Unit,
    dismissInvite: () -> Unit,
    changeRole: (Member) -> Unit,
    removeMember: (Member) -> Unit,
    respond: (JoinRequest, Boolean) -> Unit
) {
    val canInvite = role == "OWNER" || role == "LEADER"
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.project_member_count, workspace.members.size), Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium)
            if (canInvite) TextButton(onClick = createInvite, enabled = !busy) {
                Text(stringResource(R.string.project_create_invite))
            }
        }
        if (canInvite && inviteCode != null) {
            Text(stringResource(R.string.project_invite_code, inviteCode), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { copyInvite(inviteCode) }) { Text(stringResource(R.string.project_copy_code)) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = dismissInvite) { Icon(UniFlowIcons.Close, stringResource(R.string.common_close)) }
            }
            HorizontalDivider()
        }
        workspace.members.forEach { member ->
            val name = member.email.ifBlank { member.uid }
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonMark(name, Modifier.size(30.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(when (member.role) {
                        "OWNER" -> R.string.project_owner
                        "LEADER" -> R.string.project_leader
                        else -> R.string.project_member
                    }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (role == "OWNER" && member.role != "OWNER") key(member.uid) {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(enabled = !busy, onClick = { expanded = true }) {
                            Icon(UniFlowIcons.More, stringResource(R.string.project_member_actions, name))
                        }
                        ProjectMenu(expanded, { expanded = false }) {
                            ProjectMenuItem(stringResource(if (member.role == "LEADER") R.string.project_demote else R.string.project_promote),
                                { expanded = false; changeRole(member) })
                            ProjectMenuItem(stringResource(R.string.project_remove_member),
                                { expanded = false; removeMember(member) })
                        }
                    }
                }
            }
        }
        if (canInvite) {
            HorizontalDivider()
            Text(stringResource(R.string.project_join_requests), style = MaterialTheme.typography.titleSmall)
            if (workspace.requests.isEmpty()) Text(stringResource(R.string.project_no_requests), style = MaterialTheme.typography.bodySmall)
            workspace.requests.forEach { request ->
                Text(request.email.ifBlank { request.uid }, style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = { respond(request, true) }, enabled = !busy) { Text(stringResource(R.string.project_approve)) }
                    TextButton(onClick = { respond(request, false) }, enabled = !busy) { Text(stringResource(R.string.project_reject)) }
                }
            }
        }
    }
}
