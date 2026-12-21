package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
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
    openTask: (ProjectTask) -> Unit,
    commitLoader: (suspend (Long, Long) -> Map<String, Any?>)? = null
) {
    val next = state.p1.meetings.filter { it.number("startAt") > now }.minByOrNull { it.number("startAt") }
    val startsAt = next?.number("startAt")?.toLong()
    val weeklyTasks = remember(workspace.tasks, now) { tasksDueThisWeek(workspace.tasks, now) }
    val risks = remember(workspace, state.p1, now) { projectRisks(workspace, state.p1, now) }

    GlassCard(Modifier.fillMaxWidth().clickable { openSection("insights") }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.p1_risks), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Icon(UniFlowIcons.Arrow, null, Modifier.size(16.dp))
        }
        when {
            risks.isNotEmpty() -> risks.groupingBy { it.kind }.eachCount().forEach { (kind, count) ->
                val label = when (kind) {
                    RiskKind.OVERDUE -> R.string.project_risk_overdue
                    RiskKind.BLOCKED -> R.string.project_risk_blocked
                    RiskKind.UNASSIGNED -> R.string.project_risk_unassigned
                    RiskKind.MILESTONE_DUE -> R.string.project_risk_milestone
                    RiskKind.OVER_CAPACITY -> R.string.project_risk_capacity
                }
                Text(stringResource(R.string.project_risk_item, stringResource(label), count),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            state.p1Loading -> Text(stringResource(R.string.project_loading), style = MaterialTheme.typography.bodySmall)
            state.p1Error != null -> Text(stringResource(R.string.project_overview_unavailable), style = MaterialTheme.typography.bodySmall)
            else -> Text(stringResource(R.string.p1_no_risks), style = MaterialTheme.typography.bodySmall)
        }
    }

    val meetingTitle = if (startsAt == null) stringResource(R.string.project_next_meeting)
        else stringResource(R.string.project_next_meeting_in, meetingCountdown(startsAt - now))
    val meetingDetail = when {
        state.p1Loading -> stringResource(R.string.project_loading)
        state.p1Error != null -> stringResource(R.string.project_overview_unavailable)
        next != null -> listOf(next.text("title"), dateText(startsAt)).filter(String::isNotBlank).joinToString(" · ")
        else -> stringResource(R.string.project_no_next_meeting)
    }
    val readyFiles = fileState.documents.count { it.status == "READY" }
    val links = state.p1.resources.count { it.text("documentId").isBlank() }
    val assetCount = when {
        state.p1Loading || fileState.loading -> stringResource(R.string.project_loading)
        state.p1Error != null || fileState.readFailed -> stringResource(R.string.project_overview_unavailable)
        else -> pluralStringResource(R.plurals.project_asset_total, readyFiles + links, readyFiles + links)
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OverviewTile(meetingTitle, meetingDetail, UniFlowIcons.Calendar, Modifier.weight(1f).fillMaxHeight()) { openSection("meetings") }
        OverviewTile(stringResource(R.string.p1_delivery), assetCount, UniFlowIcons.File, Modifier.weight(1f).fillMaxHeight()) {
            openSection("delivery")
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
        var commits by rememberSaveable(workspace.project.id) { mutableStateOf(false) }
        if (commitLoader != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ProjectFilter(stringResource(R.string.project_weekly_hours), !commits, { commits = false })
            ProjectFilter(stringResource(R.string.project_github_commits), commits, { commits = true })
        }
        if (commits && commitLoader != null) {
            WeeklyGithubCommits(workspace, now, commitLoader)
        } else {
            if (commitLoader == null) Text(stringResource(R.string.project_weekly_hours), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.project_weekly_hours_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val hours = weeklyTasks.groupingBy { it.assigneeUid }.fold(0.0) { total, task -> total + task.estimatedHours }
            TeamActivityBars(workspace.members, workspace.members.associate { it.uid to (hours[it.uid] ?: 0.0) }, commits = false)
        }
    }
}

@Composable
internal fun WeeklyGithubCommits(
    workspace: Workspace,
    now: Long,
    load: suspend (Long, Long) -> Map<String, Any?>
) {
    val (start, end) = projectWeekBounds(now)
    var result by remember(workspace.project.id, start) { mutableStateOf<Map<String, Any?>?>(null) }
    var failed by remember(workspace.project.id, start) { mutableStateOf(false) }
    var attempt by remember(workspace.project.id, start) { mutableIntStateOf(0) }
    LaunchedEffect(workspace.project.id, start, end, attempt, workspace.members.map(Member::uid)) {
        failed = false
        result = null
        try {
            result = load(start, end)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }
    val response = result
    when {
        failed -> {
            Text(stringResource(R.string.project_github_error_generic), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.common_retry)) }
        }
        response == null -> CircularProgressIndicator(Modifier.size(20.dp))
        response["repository"] == null -> Text(stringResource(R.string.project_github_not_linked), style = MaterialTheme.typography.bodySmall)
        else -> {
            Text(stringResource(R.string.project_github_commits_hint), style = MaterialTheme.typography.bodySmall)
            if (response["partial"] == true) Text(stringResource(R.string.project_github_commits_partial),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            val counts = response["counts"] as? Map<*, *>
            TeamActivityBars(workspace.members, workspace.members.mapNotNull { member ->
                (counts?.get(member.uid) as? Number)?.toDouble()?.let { member.uid to it }
            }.toMap(), commits = true)
            TextButton(onClick = { attempt++ }, contentPadding = ProjectButtonPadding) { Text(stringResource(R.string.project_reload)) }
        }
    }
}

@Composable
private fun TeamActivityBars(members: List<Member>, values: Map<String, Double>, commits: Boolean) {
    val maxHours = members.maxOfOrNull { values[it.uid] ?: 0.0 } ?: 0.0
    val scale = (kotlin.math.ceil(maxHours / 4.0) * 4).coerceAtLeast(4.0)
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.height(118.dp), verticalArrangement = Arrangement.SpaceBetween) {
            for (level in 4 downTo 0) Text(format.format(scale * level / 4), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            val columnWidth = (maxWidth / members.size.coerceAtLeast(1)).coerceIn(64.dp, 110.dp)
            Column(Modifier.fillMaxWidth().height(118.dp).padding(vertical = 7.dp), verticalArrangement = Arrangement.SpaceBetween) {
                repeat(5) { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 7.dp)) {
                members.forEachIndexed { index, member ->
                    val amount = values[member.uid]
                    val colors = MaterialTheme.colorScheme
                    val bar = listOf(colors.primary, colors.secondary, colors.tertiary)[index % 3]
                    Column(Modifier.width(columnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(104.dp), contentAlignment = Alignment.BottomCenter) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(amount?.let { if (commits) format.format(it) else stringResource(R.string.project_hours_value, format.format(it)) }
                                    ?: stringResource(R.string.project_github_member_unlinked), style = MaterialTheme.typography.labelSmall)
                                if (amount != null && amount > 0) Box(Modifier.width(23.dp).height((82 * (amount / scale)).toFloat().coerceAtLeast(2f).dp)
                                    .background(bar, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                            }
                        }
                        Text(member.email.substringBefore('@').ifBlank { member.uid }, Modifier.padding(horizontal = 2.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTile(title: String, detail: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, Modifier.size(17.dp))
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Icon(UniFlowIcons.Arrow, null, Modifier.size(14.dp))
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    createInvite: () -> Unit,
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
                val slot = workspace.project.slots.firstOrNull { it.id == request.slotId }
                val name = request.email.ifBlank { request.uid }
                Text(if (slot == null) name else "$name · ${slot.slotLabel()}", style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = { respond(request, true) }, enabled = !busy &&
                        (request.slotId == null || (slot != null && slot.memberUid == null && (slot.role != "LEADER" || role == "OWNER")))) { Text(stringResource(R.string.project_approve)) }
                    TextButton(onClick = { respond(request, false) }, enabled = !busy) { Text(stringResource(R.string.project_reject)) }
                }
            }
        }
    }
}
