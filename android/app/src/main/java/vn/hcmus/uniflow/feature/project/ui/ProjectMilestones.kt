package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.*

@Composable
internal fun AiMilestoneEditor(vm: ProjectViewModel, state: ProjectState, w: Workspace, close: () -> Unit) {
    var source by rememberSaveable { mutableStateOf("") }
    var consent by rememberSaveable { mutableStateOf(false) }
    var editingDraft by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var due by rememberSaveable { mutableStateOf("") }
    var tasks by rememberSaveable { mutableStateOf(arrayListOf<DraftTask>()) }
    var skill by rememberSaveable { mutableStateOf("") }
    val busy = state.aiBusy || state.busy
    val enabled = !busy
    val assignments = w.assignmentChoices()
    val valid = editingDraft && ProjectInput.titleError(title) == null && ProjectInput.deadlineError(due) == null &&
        tasks.isNotEmpty() && tasks.distinctBy { ProjectInput.searchKey(it.title) }.size == tasks.size &&
        tasks.all { task ->
            ProjectInput.titleError(task.title) == null && ProjectInput.descriptionError(task.description) == null &&
                ProjectInput.hoursError(task.hours) == null &&
                (task.assigneeUid == null || w.members.any { it.uid == task.assigneeUid }) &&
                (task.assigneeSlotId == null || w.project.slots.any { it.id == task.assigneeSlotId })
        }

    fun applyDraft(draft: AiDraft) {
        title = draft.fields["milestones"]?.firstOrNull()?.first.orEmpty()
        tasks = ArrayList(draft.fields["suggestedTasks"].orEmpty().distinctBy { ProjectInput.searchKey(it.first) }.take(20)
            .map { (title, evidence) -> DraftTask(title, evidence) })
        editingDraft = true
        vm.clearDraft()
    }

    ProjectPopup(s(R.string.project_milestone_create_ai), close, busy, footer = {
        state.error?.let { Text(s(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = close, enabled = enabled) { Text(s(R.string.common_cancel)) }
            FilledTonalButton(enabled = enabled && if (editingDraft) valid else consent && hasContent(source),
                contentPadding = ProjectButtonPadding, onClick = {
                    if (editingDraft) {
                        vm.submit("commitPlan", w.project.id, mapOf(
                            "confirmed" to true,
                            "milestones" to listOf(mapOf("title" to ProjectInput.clean(title), "dueAt" to parsedDate(due))),
                            "tasks" to tasks.map { task ->
                                mapOf("title" to ProjectInput.clean(task.title), "description" to ProjectInput.clean(task.description),
                                    "priority" to "MEDIUM", "estimatedHours" to ProjectInput.hours(task.hours), "milestoneIndex" to 0,
                                    "assigneeUid" to task.assigneeUid, "assigneeSlotId" to task.assigneeSlotId, "dueAt" to parsedDate(due))
                            }
                        )) { close() }
                    } else vm.generateDraft("milestone", source, consent)
                }) {
                Text(s(if (editingDraft) R.string.editor_milestone_save else R.string.p1_generate))
            }
        }
    }) {
        if (!editingDraft) {
            P1Field(s(R.string.project_milestone_ai_source), source, { source = it }, enabled, hasContent(source), 30000, true)
            P1Consent(consent, enabled) { consent = it }
            AiFeedback(state, "milestone", w.project.id, ::applyDraft)
        } else {
            P1Field(s(R.string.editor_milestone_name), title, { title = it }, enabled, ProjectInput.titleError(title) == null)
            DeadlineField(due, { due = it }, enabled, w.project.deadlineAt)
            val skills = state.p1.capacity.flatMap { it.strings("skills") }.distinctBy(ProjectInput::searchKey)
            if (skills.isNotEmpty()) P1Choice(s(R.string.p1_required_skill), skill.ifBlank { null },
                listOf(null to s(R.string.p1_not_specified)) + skills.map { it to it }, enabled) { skill = it.orEmpty() }
            tasks.forEachIndexed { index, task ->
                fun update(change: DraftTask) { tasks = ArrayList(tasks.toMutableList().apply { set(index, change) }) }
                HorizontalDivider()
                Text(s(R.string.p1_task_number, index + 1), style = MaterialTheme.typography.titleSmall)
                P1Field(s(R.string.editor_task_name), task.title, { update(task.copy(title = it)) }, enabled, ProjectInput.titleError(task.title) == null)
                P1Field(s(R.string.editor_task_description), task.description, { update(task.copy(description = it)) }, enabled,
                    ProjectInput.descriptionError(task.description) == null, 4000, true)
                P1Field(s(R.string.editor_hours), task.hours, { update(task.copy(hours = it)) }, enabled, ProjectInput.hoursError(task.hours) == null, 32)
                P1Choice(s(R.string.editor_assign), task.assigneeSlotId?.let { "slot:$it" } ?: task.assigneeUid,
                    listOf(null to s(R.string.project_unassigned)) + assignments, enabled) { target ->
                    val slot = target?.takeIf { it.startsWith("slot:") }?.removePrefix("slot:")
                    update(task.copy(assigneeUid = target.takeIf { slot == null }, assigneeSlotId = slot))
                }
                if (skill.isNotBlank() && ProjectInput.hoursError(task.hours) == null) {
                    val reserved = tasks.filterIndexed { i, _ -> i != index }.filter { ProjectInput.hoursError(it.hours) == null }
                        .mapNotNull { draft ->
                            val uid = draft.assigneeUid ?: w.project.slots.firstOrNull { it.id == draft.assigneeSlotId }?.memberUid
                            uid?.let { it to ProjectInput.hours(draft.hours) }
                        }.groupBy({ it.first }, { it.second }).mapValues { (_, hours) -> hours.sum() }
                    val candidate = allocationCandidates(w, state.p1, skill, ProjectInput.hours(task.hours), reserved).firstOrNull()
                    if (candidate != null) TextButton(enabled = enabled, contentPadding = ProjectButtonPadding, onClick = {
                        update(task.copy(assigneeUid = candidate.uid, assigneeSlotId = null))
                    }) {
                        Text(s(R.string.p1_suggest_assignee, w.members.first { it.uid == candidate.uid }.email.ifBlank { candidate.uid }))
                    }
                }
                TextButton(enabled = enabled, onClick = { tasks = ArrayList(tasks.filterIndexed { i, _ -> i != index }) }) { Text(s(R.string.common_delete)) }
            }
            OutlinedButton(enabled = enabled && tasks.size < 20, onClick = { tasks = ArrayList(tasks + DraftTask()) }) {
                Text(s(R.string.project_add_task))
            }
        }
    }
}

@Composable
internal fun MilestoneDetails(item: Milestone, tasks: List<ProjectTask>, manager: Boolean, close: () -> Unit,
    edit: () -> Unit, openTask: (ProjectTask) -> Unit) {
    val dates = userDateFormatter()
    ProjectPopup(item.title, close, footer = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = close) { Text(s(R.string.common_close)) }
            if (manager) FilledTonalButton(onClick = edit, contentPadding = ProjectButtonPadding) {
                Text(s(R.string.common_edit))
            }
        }
    }) {
        Text(s(R.string.project_deadline_label, dates.dateTime(item.dueAt).ifBlank { s(R.string.project_no_deadline) }),
            style = MaterialTheme.typography.bodySmall)
        Text(s(R.string.project_milestone_link_tasks, tasks.size), style = MaterialTheme.typography.titleSmall)
        if (tasks.isEmpty()) Text(s(R.string.project_milestone_unlinked), style = MaterialTheme.typography.bodySmall)
        tasks.forEach { task ->
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { openTask(task) }, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(task.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(task.status.uiLabel(), style = MaterialTheme.typography.labelSmall)
                Icon(UniFlowIcons.Arrow, null, Modifier.size(16.dp))
            }
        }
    }
}
