package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.frostedOutlinedFieldColors
import vn.hcmus.uniflow.feature.project.domain.*
import java.net.URI

internal fun inputLines(value: String) = value.lines().map(ProjectInput::clean).filter(String::isNotEmpty)
internal fun hasContent(value: String) = value.any { !it.isWhitespace() && !Character.isSpaceChar(it) && Character.getType(it) != Character.FORMAT.toInt() }
internal fun validLines(value: String, max: Int = 30) = inputLines(value).let { lines -> lines.size <= max && lines.all { ProjectInput.titleError(it) == null } && lines.distinct().size == lines.size }
internal fun validUrl(value: String, meet: Boolean = false): Boolean = runCatching {
    val u = URI(value.trim())
    u.scheme == "https" && !u.host.isNullOrBlank() && u.rawUserInfo == null && u.port == -1 &&
        u.host !in listOf("localhost", "127.0.0.1", "::1", "[::1]") && value.length <= 2048 &&
        (!meet || (u.host == "meet.google.com" && Regex("/[a-z]{3}-[a-z]{4}-[a-z]{3}/?").matches(u.path) && u.query == null && u.fragment == null))
}.getOrDefault(false)
internal fun parsedDate(value: String): Long? = if (value.isBlank() || ProjectInput.deadlineError(value) != null) null else ProjectInput.deadline(value)

@Composable
internal fun P1Field(label: String, value: String, change: (String) -> Unit, enabled: Boolean,
    valid: Boolean = true, max: Int = 200, multiline: Boolean = false) {
    var rejected by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(value, { if (it.length <= max) { rejected = false; change(it) } else rejected = true }, enabled = enabled,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = !multiline,
        minLines = if (multiline) 2 else 1, maxLines = if (multiline) 6 else 1, isError = rejected || (!valid && value.isNotEmpty()),
        colors = frostedOutlinedFieldColors(),
        supportingText = if (rejected || (!valid && value.isNotEmpty()) || value.length > max * 0.9) {
            { Text(if (rejected) s(R.string.editor_paste_rejected) else if (!valid && value.isNotEmpty()) s(R.string.p1_invalid) else "${value.length}/$max") }
        } else null)
}
@Composable
internal fun P1Choice(label: String, value: String?, options: List<Pair<String?, String>>, enabled: Boolean, change: (String?) -> Unit) {
    ProjectChoice(label, value, options, s(R.string.project_unassigned), enabled, change = change)
}
@Composable
internal fun P1Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
@Composable
internal fun P1Consent(value: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row { Checkbox(value, change, enabled = enabled); Text(s(R.string.p1_consent), Modifier.weight(1f).padding(top = 10.dp), style = MaterialTheme.typography.bodySmall) }
}
@Composable
internal fun AiFeedback(state: ProjectState, kind: String, context: String, apply: (AiDraft) -> Unit) {
    if (state.aiBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
    state.aiError?.let { Text(s(it), color = MaterialTheme.colorScheme.error) }
    state.aiDraft?.takeIf { it.kind == kind && it.contextId == context }?.let { draft ->
        Text(s(R.string.p1_ai_preview), style = MaterialTheme.typography.labelLarge)
        draft.fields.forEach { (key, items) ->
            val label = when (key) {
                "requirements" -> R.string.p1_requirements; "deliverables" -> R.string.p1_deliverables; "suggestedTasks" -> R.string.project_add_task
                "milestones" -> R.string.project_milestones; "topics" -> R.string.p1_topics; "openIssues" -> R.string.p1_open_issues
                "decisions" -> R.string.p1_decisions; else -> R.string.p1_action_item
            }
            Text(s(label), style = MaterialTheme.typography.labelLarge)
            items.forEach { (title, excerpt) -> Text("$title\n“$excerpt”", style = MaterialTheme.typography.bodySmall) }
        }
        OutlinedButton(onClick = { apply(draft) }, enabled = !state.busy) { Text(s(R.string.p1_use_draft)) }
    }
}

@Composable
internal fun PlannerPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean) {
    val enabled = !state.busy && !state.aiBusy
    var source by rememberSaveable(w.project.id) { mutableStateOf("") }
    var consent by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var draft by rememberSaveable(w.project.id) { mutableStateOf(PlanDraft()) }
    var skill by rememberSaveable(w.project.id) { mutableStateOf("") }
    var singleMilestone by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var milestoneDue by rememberSaveable(w.project.id) { mutableStateOf("") }
    val aiKind = if (singleMilestone) "milestone" else "assignment"
    var confirm by rememberSaveable { mutableStateOf(false) }
    var replaceDraft by rememberSaveable { mutableStateOf(false) }
    fun useDraft(ai: AiDraft) {
        val suggested = ai.fields["milestones"].orEmpty().take(if (singleMilestone) 1 else 10).joinToString("\n") { it.first }
        draft = PlanDraft(ai.fields["requirements"].orEmpty().joinToString("\n") { it.first }, ai.fields["deliverables"].orEmpty().joinToString("\n") { it.first },
            if (singleMilestone) draft.milestones.ifBlank { suggested } else suggested,
            ai.fields["suggestedTasks"].orEmpty().map { DraftTask(it.first, it.second,
                milestoneIndex = 0.takeIf { !singleMilestone && suggested.isNotBlank() && '\n' !in suggested }) })
        vm.clearDraft()
    }
    if (!manager) { Text(s(R.string.p1_manager_only)); return }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(s(R.string.project_plan_single_milestone), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Switch(singleMilestone, { selected ->
            singleMilestone = selected
            if (selected) draft = draft.copy(milestones = inputLines(draft.milestones).firstOrNull().orEmpty(),
                tasks = draft.tasks.map { it.copy(milestoneIndex = null) })
        }, enabled = enabled)
    }
    P1Section(s(R.string.p1_analyze)) {
        Text(s(R.string.p1_text_input), style = MaterialTheme.typography.bodySmall)
        P1Field(s(R.string.p1_source), source, { source = it }, enabled, hasContent(source), 30000, true)
        P1Consent(consent, enabled) { consent = it }
        Button(onClick = { vm.generateDraft(aiKind, source, consent) }, enabled = enabled && consent && hasContent(source)) { Text(s(R.string.p1_generate)) }
        AiFeedback(state, aiKind, w.project.id) { ai ->
            if (draft != PlanDraft()) replaceDraft = true else useDraft(ai)
        }
    }
    P1Section(s(R.string.p1_plan)) {
        Text(s(R.string.p1_plan_hint), style = MaterialTheme.typography.bodySmall)
        P1Field(s(R.string.p1_required_skill), skill, { skill = it }, enabled)
        Text(s(R.string.p1_allocation_hint), style = MaterialTheme.typography.bodySmall)
        P1Field(s(R.string.p1_requirements), draft.requirements, { draft = draft.copy(requirements = it) }, enabled, validLines(draft.requirements), 6000, true)
        P1Field(s(R.string.p1_deliverables), draft.deliverables, { draft = draft.copy(deliverables = it) }, enabled, validLines(draft.deliverables), 6000, true)
        if (singleMilestone) {
            P1Field(s(R.string.project_plan_milestone_name), draft.milestones, { draft = draft.copy(milestones = it) },
                enabled, ProjectInput.titleError(draft.milestones) == null)
            DeadlineField(milestoneDue, { milestoneDue = it }, enabled, w.project.deadlineAt)
        } else P1Field(s(R.string.project_milestones), draft.milestones, { draft = draft.copy(milestones = it) }, enabled, validLines(draft.milestones, 10), 2010, true)
        draft.tasks.forEachIndexed { index, task ->
            fun update(value: DraftTask) { draft = draft.copy(tasks = draft.tasks.mapIndexed { i, old -> if (i == index) value else old }) }
            HorizontalDivider()
            Text(s(R.string.p1_task_number, index + 1), style = MaterialTheme.typography.titleSmall)
            P1Field(s(R.string.editor_task_name), task.title, { update(task.copy(title = it)) }, enabled, ProjectInput.titleError(task.title) == null)
            P1Field(s(R.string.editor_task_description), task.description, { update(task.copy(description = it)) }, enabled, ProjectInput.descriptionError(task.description) == null, 4000, true)
            P1Field(s(R.string.editor_hours), task.hours, { update(task.copy(hours = it)) }, enabled, ProjectInput.hoursError(task.hours) == null, 32)
            P1Choice(s(R.string.editor_assign), task.assigneeSlotId?.let { "slot:$it" } ?: task.assigneeUid,
                listOf(null to s(R.string.project_unassigned)) + w.assignmentChoices(), enabled) { target ->
                val slotId = target?.takeIf { it.startsWith("slot:") }?.removePrefix("slot:")
                update(task.copy(assigneeUid = target.takeIf { slotId == null }, assigneeSlotId = slotId))
            }
            if (skill.isNotBlank() && ProjectInput.hoursError(task.hours) == null) {
                val reserved = draft.tasks.filterIndexed { i, _ -> i != index }
                    .filter { ProjectInput.hoursError(it.hours) == null }
                    .mapNotNull { draft ->
                        val uid = draft.assigneeUid ?: w.project.slots.firstOrNull { it.id == draft.assigneeSlotId }?.memberUid
                        uid?.let { it to ProjectInput.hours(draft.hours) }
                    }.groupBy({ it.first }, { it.second }).mapValues { (_, hours) -> hours.sum() }
                val candidates = allocationCandidates(w, state.p1, skill, ProjectInput.hours(task.hours), reserved)
                if (candidates.isEmpty()) Text(s(R.string.p1_no_candidate), style = MaterialTheme.typography.bodySmall)
                candidates.forEach { candidate -> TextButton(enabled = enabled, onClick = { update(task.copy(assigneeUid = candidate.uid, assigneeSlotId = null)) }) {
                    Text(s(R.string.p1_suggest_assignee, w.members.first { it.uid == candidate.uid }.email.ifBlank { candidate.uid }))
                } }
            }
            if (!singleMilestone) P1Choice(s(R.string.project_milestones), task.milestoneIndex?.toString(),
                listOf(null to s(R.string.editor_milestone_none)) + inputLines(draft.milestones).mapIndexed { i, name -> i.toString() to name },
                enabled) { update(task.copy(milestoneIndex = it?.toIntOrNull())) }
            DeadlineField(task.due, { update(task.copy(due = it)) }, enabled, w.project.deadlineAt)
            P1Field(s(R.string.p1_checklist_lines), task.checklist, { update(task.copy(checklist = it)) }, enabled, validLines(task.checklist), 6000, true)
            TextButton(onClick = { draft = draft.copy(tasks = draft.tasks.filterIndexed { i, _ -> i != index }) }, enabled = enabled) { Text(s(R.string.common_delete)) }
        }
        OutlinedButton(onClick = { draft = draft.copy(tasks = draft.tasks + DraftTask()) }, enabled = enabled && draft.tasks.size < 20) { Text(s(R.string.project_add_task)) }
        val validMilestone = if (singleMilestone) ProjectInput.titleError(draft.milestones) == null &&
            ProjectInput.deadlineError(milestoneDue) == null else validLines(draft.milestones, 10)
        val valid = draft.tasks.isNotEmpty() && validLines(draft.requirements) && validLines(draft.deliverables) && validMilestone &&
            draft.tasks.map { ProjectInput.searchKey(it.title) }.distinct().size == draft.tasks.size && draft.tasks.all {
                ProjectInput.titleError(it.title) == null && ProjectInput.descriptionError(it.description) == null && ProjectInput.hoursError(it.hours) == null && validLines(it.checklist) &&
                    ProjectInput.deadlineError(it.due) == null && (it.assigneeUid == null || w.members.any { m -> m.uid == it.assigneeUid }) &&
                    (it.assigneeSlotId == null || w.project.slots.any { slot -> slot.id == it.assigneeSlotId }) &&
                    (it.milestoneIndex == null || it.milestoneIndex in inputLines(draft.milestones).indices)
            }
        Button(onClick = { confirm = true }, enabled = enabled && valid) { Text(s(R.string.p1_commit_plan)) }
    }
    if (replaceDraft) AlertDialog(onDismissRequest = { replaceDraft = false }, title = { Text(s(R.string.p1_replace_draft)) }, text = { Text(s(R.string.p1_replace_draft_hint)) },
        confirmButton = { TextButton(enabled = enabled, onClick = { state.aiDraft?.takeIf { it.kind == aiKind && it.contextId == w.project.id }?.let(::useDraft); replaceDraft = false }) { Text(s(R.string.common_confirm)) } },
        dismissButton = { TextButton(onClick = { replaceDraft = false }) { Text(s(R.string.common_cancel)) } })
    if (confirm) AlertDialog(onDismissRequest = { if (!state.busy) confirm = false }, title = { Text(s(R.string.p1_commit_plan)) }, text = { Text(s(R.string.p1_commit_confirm, draft.tasks.size)) },
        confirmButton = { TextButton(enabled = !state.busy, onClick = {
            vm.submit("commitPlan", w.project.id, mapOf("confirmed" to true, "requirements" to inputLines(draft.requirements), "deliverables" to inputLines(draft.deliverables),
                "milestones" to if (singleMilestone) listOf(mapOf("title" to ProjectInput.clean(draft.milestones), "dueAt" to parsedDate(milestoneDue)))
                    else inputLines(draft.milestones).map { mapOf("title" to it, "dueAt" to null) }, "tasks" to draft.tasks.map { task ->
                    mapOf("title" to ProjectInput.clean(task.title), "description" to ProjectInput.clean(task.description), "estimatedHours" to ProjectInput.hours(task.hours), "priority" to "MEDIUM",
                        "assigneeUid" to task.assigneeUid, "assigneeSlotId" to task.assigneeSlotId, "dueAt" to parsedDate(task.due),
                        "milestoneIndex" to if (singleMilestone) 0 else task.milestoneIndex,
                        "checklist" to inputLines(task.checklist).map { mapOf("title" to it, "done" to false) })
                })) { draft = PlanDraft(); milestoneDue = ""; confirm = false }
        }) { Text(s(R.string.common_confirm)) } }, dismissButton = { TextButton(enabled = !state.busy, onClick = { confirm = false }) { Text(s(R.string.common_cancel)) } })
}
