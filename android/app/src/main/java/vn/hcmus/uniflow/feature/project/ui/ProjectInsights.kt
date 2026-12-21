package vn.hcmus.uniflow.feature.project.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.*
import java.text.NumberFormat

@Composable
internal fun InsightsPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, now: Long,
    openTask: (ProjectTask) -> Unit, openMilestone: (Milestone) -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val dates = userDateFormatter()
    val number = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0]).apply { maximumFractionDigits = 2 }
    var report by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<Int?>(null) }
    var workloadUid by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    val teamWorkloads = workloads(w, state.p1)
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val text = report
        report = null
        if (uri != null && text != null) scope.launch {
            exporting = true
            exportMessage = try {
                withContext(Dispatchers.IO) { requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray(Charsets.UTF_8)) } }
                R.string.p1_export_success
            } catch (_: Exception) { R.string.p1_export_failed }
            exporting = false
        }
    }
    ProjectProgressCard(progress(w.tasks, now), w.tasks)
    P1Section(s(R.string.p1_workload)) {
        Text(s(R.string.p1_workload_hint), style = MaterialTheme.typography.bodySmall)
        teamWorkloads.forEach { load ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                val name = w.members.first { it.uid == load.uid }.email.ifBlank { load.uid }
                PersonMark(name)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Text(s(R.string.p1_load_counts, load.activeTasks, number.format(load.hours), load.capacity?.let(number::format) ?: s(R.string.p1_not_specified)), style = MaterialTheme.typography.bodySmall)
                }
            }
            load.capacity?.let { capacity ->
                val fraction = if (capacity > 0) (load.hours / capacity).toFloat().coerceIn(0f, 1f) else if (load.hours > 0) 1f else 0f
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(7.dp),
                    color = if (load.hours > capacity) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
    if (vn.hcmus.uniflow.BuildConfig.USE_SUPABASE_PROJECT_BACKEND) {
        P1Section(s(R.string.project_github_commits)) {
            WeeklyGithubCommits(w, now) { start, end ->
                vm.githubCommand("readWeeklyCommits", w.project.id, mapOf("start" to start, "end" to end))
            }
        }
    }
    CapacityPanel(vm, state, w)
    P1Section(s(R.string.p1_risks)) {
        Text(s(R.string.p1_risk_hint), style = MaterialTheme.typography.bodySmall)
        val risks = projectRisks(w, state.p1, now)
        if (risks.isEmpty()) Text(s(if (w.tasks.isEmpty()) R.string.project_unknown_progress else R.string.p1_no_risks))
        risks.forEach { risk ->
            val rule = when (risk.kind) {
                RiskKind.OVERDUE -> R.string.p1_risk_overdue; RiskKind.BLOCKED -> R.string.p1_risk_blocked
                RiskKind.UNASSIGNED -> R.string.p1_risk_unassigned; RiskKind.MILESTONE_DUE -> R.string.p1_risk_milestone; RiskKind.OVER_CAPACITY -> R.string.p1_risk_capacity
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable {
                when (risk.kind) {
                    RiskKind.MILESTONE_DUE -> w.milestones.firstOrNull { it.id == risk.targetId }?.let(openMilestone)
                    RiskKind.OVER_CAPACITY -> workloadUid = risk.targetId
                    else -> w.tasks.firstOrNull { it.id == risk.targetId }?.let(openTask)
                }
            }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s(rule, risk.reference, risk.count), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Icon(UniFlowIcons.Arrow, null, Modifier.size(16.dp))
            }
        }
    }
    P1Section(s(R.string.p1_report)) {
        Text(s(R.string.p1_report_hint), style = MaterialTheme.typography.bodySmall)
        Text(dates.dateTime(now), style = MaterialTheme.typography.labelSmall)
        OutlinedButton(enabled = !state.busy && !exporting, onClick = {
            report = projectCsv(w, System.currentTimeMillis())
            exporter.launch("uniflow-project.csv")
        }) { Text(s(R.string.p1_export_csv)) }
        exportMessage?.let { Text(s(it), style = MaterialTheme.typography.bodySmall) }
    }
    val selectedMember = w.members.firstOrNull { it.uid == workloadUid }
    val load = teamWorkloads.firstOrNull { it.uid == workloadUid }
    if (selectedMember != null && load != null) {
        val close = { workloadUid = null }
        ProjectPopup(s(R.string.project_workload_member, selectedMember.email.ifBlank { selectedMember.uid }), close,
            footer = { TextButton(onClick = close) { Text(s(R.string.common_close)) } }) {
            Text(s(R.string.p1_load_counts, load.activeTasks, number.format(load.hours), load.capacity?.let(number::format) ?: s(R.string.p1_not_specified)))
            w.tasks.filter { it.assigneeUid == load.uid && it.status != TaskStatus.DONE }.forEach { task ->
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { close(); openTask(task) },
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(task.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(s(R.string.project_hours_value, number.format(task.estimatedHours)), style = MaterialTheme.typography.labelMedium)
                    Icon(UniFlowIcons.Arrow, null, Modifier.size(16.dp))
                }
            }
            if (selectedMember.uid == vm.uid) CapacityPanel(vm, state, w)
        }
    }
}

@Composable
private fun CapacityPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace) {
    val own = state.p1.capacity.firstOrNull { it.id == vm.uid }
    var editing by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var skills by rememberSaveable(w.project.id) { mutableStateOf("") }
    var hours by rememberSaveable(w.project.id) { mutableStateOf("0") }
    var version by rememberSaveable(w.project.id) { mutableIntStateOf(0) }
    P1Section(s(R.string.p1_capacity)) {
        Text(s(R.string.p1_capacity_hint), style = MaterialTheme.typography.bodySmall)
        if (!editing) TextButton(enabled = !state.busy, onClick = {
            skills = own?.strings("skills").orEmpty().joinToString("\n"); hours = (own?.number("availableHours") ?: 0.0).toString(); version = own?.version() ?: 0; editing = true
        }) { Text(s(R.string.p1_update_capacity)) }
        if (editing) {
            P1Field(s(R.string.p1_skills), skills, { skills = it }, !state.busy, validLines(skills, 10), 2010, true)
            P1Field(s(R.string.p1_available_hours), hours, { hours = it }, !state.busy, ProjectInput.hoursError(hours) == null, 32)
            Button(enabled = !state.busy && validLines(skills, 10) && ProjectInput.hoursError(hours) == null && version == (own?.version() ?: 0), onClick = {
                vm.submit("saveCapacity", w.project.id, mapOf("version" to version, "skills" to inputLines(skills), "availableHours" to ProjectInput.hours(hours))) { editing = false }
            }) { Text(s(R.string.editor_save)) }
            TextButton(enabled = !state.busy, onClick = { editing = false }) { Text(s(R.string.common_cancel)) }
        }
    }
}
