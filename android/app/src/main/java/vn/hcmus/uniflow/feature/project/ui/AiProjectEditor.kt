package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.ProjectBlueprint
import vn.hcmus.uniflow.feature.project.domain.ProjectInput
import vn.hcmus.uniflow.feature.project.domain.ProjectTemplate
import java.util.UUID

@Composable
internal fun AiProjectEditor(vm: ProjectViewModel, state: ProjectState, dismiss: () -> Unit) {
    val id = rememberSaveable { UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf("") }
    var team by rememberSaveable { mutableStateOf("4") }
    var due by rememberSaveable { mutableStateOf("") }
    var idea by rememberSaveable { mutableStateOf("") }
    var courseName by rememberSaveable { mutableStateOf("") }
    var template by rememberSaveable { mutableStateOf(ProjectTemplate.STANDARD) }
    val templateLanguage = projectTemplateLanguage()
    var ownerSlotId by rememberSaveable { mutableStateOf<String?>(null) }
    var context by rememberSaveable { mutableStateOf("") }
    var consent by rememberSaveable { mutableStateOf(false) }
    var questions by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var draft by rememberSaveable { mutableStateOf<ProjectBlueprint?>(null) }
    val dates = userDateFormatter()
    val enabled = !state.busy
    val deadline = parsedDate(due)
    val valid = ProjectInput.titleError(title) == null && team.toIntOrNull() in 1..30 &&
        !deadline.let { it == null || it <= System.currentTimeMillis() } && hasContent(idea)
    fun generate(clarify: Boolean) {
        val data = mapOf("title" to title, "teamSize" to team.toIntOrNull(), "deadlineAt" to deadline,
            "idea" to idea, "context" to context, "consent" to consent, "clarify" to clarify,
            "templateId" to template.id, "templateLocale" to templateLanguage)
        vm.requestNewProjectDraft(data) { result ->
            questions = ArrayList((result["questions"] as? List<*>).orEmpty().filterIsInstance<String>())
            draft = if (questions.isEmpty()) ProjectBlueprint.read(result) else null
            ownerSlotId = if (draft?.ownerRole.isNullOrBlank()) null else "slot-owner"
        }
    }
    ProjectPopup(stringResource(R.string.project_create_ai), dismiss, state.busy, footer = {
        state.error?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(enabled = enabled, onClick = { if (draft != null) { draft = null; questions = arrayListOf() } else dismiss() }) {
                Text(stringResource(if (draft != null) R.string.project_ai_edit_input else R.string.common_cancel))
            }
            FilledTonalButton(enabled = enabled && valid && (draft != null || consent), contentPadding = ProjectButtonPadding,
                onClick = {
                    val plan = draft
                    if (plan == null) generate(questions.isEmpty())
                    else vm.submit("createProject", id, mapOf("title" to title.trim(), "description" to idea.trim(),
                        "deadlineAt" to deadline, "courseName" to courseName.trim(), "templateId" to plan.template.id,
                        "templateLocale" to plan.templateLocale, "blueprint" to plan.payload(ownerSlotId))) { dismiss() }
                }) {
                Text(stringResource(when {
                    state.busy -> R.string.editor_sending
                    draft != null -> R.string.project_ai_confirm
                    questions.isNotEmpty() -> R.string.project_ai_continue
                    else -> R.string.project_ai_generate
                }))
            }
        }
    }) {
        val plan = draft
        if (plan == null) {
            P1Field(stringResource(R.string.editor_project_name), title, { title = it }, enabled, ProjectInput.titleError(title) == null)
            ProjectTemplatePicker(template, enabled, ai = true) {
                template = it
                questions = arrayListOf()
            }
            OutlinedTextField(team, { if (it.length <= 2 && it.all(Char::isDigit)) team = it }, singleLine = true,
                enabled = enabled, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = team.isNotEmpty() && team.toIntOrNull() !in 1..30, label = { Text(stringResource(R.string.project_ai_team_size)) })
            DeadlineField(due, { due = it }, enabled)
            P1Field(stringResource(R.string.project_course_name_optional), courseName, { courseName = it }, enabled, true, 120)
            P1Field(stringResource(R.string.project_ai_idea), idea, { idea = it }, enabled, hasContent(idea), 4000, true)
            if (questions.isNotEmpty()) {
                Text(stringResource(R.string.project_ai_questions), style = MaterialTheme.typography.titleSmall)
                questions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
            P1Field(stringResource(R.string.project_ai_context), context, { context = it }, enabled, true, 4000, true)
            Text(stringResource(R.string.project_ai_disclosure), style = MaterialTheme.typography.bodySmall)
            P1Consent(consent, enabled) { consent = it }
        } else {
            Text(title, style = MaterialTheme.typography.titleMedium)
            ProjectTemplateInfo(plan.template, locked = true)
            Text(stringResource(R.string.project_ai_review), style = MaterialTheme.typography.bodySmall)
            if (plan.ownerRole.isNotBlank()) P1Choice(stringResource(R.string.project_owner_slot), ownerSlotId,
                listOf("slot-owner" to plan.ownerRole) + plan.slots.map { it.id to it.slotLabel() }, enabled) { ownerSlotId = it }
            plan.slots.forEach { slot ->
                Text("${slot.slotLabel()} · ${stringResource(if (slot.role == "LEADER") R.string.project_leader else R.string.project_member)}",
                    style = MaterialTheme.typography.bodySmall)
            }
            plan.weeks.forEachIndexed { index, week ->
                HorizontalDivider()
                val period = when (plan.template) {
                    ProjectTemplate.SCRUM -> R.string.project_template_ai_sprint
                    ProjectTemplate.WATERFALL -> R.string.project_template_ai_phase
                    else -> R.string.project_ai_week
                }
                Text(stringResource(period, index + 1, week.phaseTitle.ifBlank { week.milestone }), style = MaterialTheme.typography.titleSmall)
                Text(dates.dateTime(week.dueAt), style = MaterialTheme.typography.labelSmall)
                week.tasks.forEach { task ->
                    val person = if (task.assignee == 0) plan.ownerRole.ifBlank { stringResource(R.string.project_owner) }
                        else plan.slots.getOrNull(task.assignee - 1)?.slotLabel().orEmpty()
                    Text("• ${task.title} · $person · ${stringResource(R.string.project_hours_value, task.hours.toString())}",
                        style = MaterialTheme.typography.bodySmall)
                    if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    task.checklist.forEach { Text("◦ $it", style = MaterialTheme.typography.bodySmall) }
                }
                Text("${week.meetingTitle} · ${dates.dateTime(week.meetingStart)}", style = MaterialTheme.typography.labelLarge)
                Text(week.purpose, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
