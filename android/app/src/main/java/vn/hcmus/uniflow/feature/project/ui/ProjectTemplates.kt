package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.feature.project.domain.ProjectTemplate
import vn.hcmus.uniflow.feature.project.domain.TaskStatus
import vn.hcmus.uniflow.feature.project.domain.Workspace

@Composable
internal fun projectTemplateLanguage(): String =
    if (LocalConfiguration.current.locales[0].language == "vi") "vi" else "en"

@Composable
internal fun ProjectTemplate.label() = s(when (this) {
    ProjectTemplate.STANDARD -> R.string.project_template_standard
    ProjectTemplate.SCRUM -> R.string.project_template_scrum
    ProjectTemplate.KANBAN -> R.string.project_template_kanban
    ProjectTemplate.SCRUMBAN -> R.string.project_template_scrumban
    ProjectTemplate.XP -> R.string.project_template_xp
    ProjectTemplate.WATERFALL -> R.string.project_template_waterfall
})

@Composable
private fun ProjectTemplate.description() = s(when (this) {
    ProjectTemplate.STANDARD -> R.string.project_template_standard_hint
    ProjectTemplate.SCRUM -> R.string.project_template_scrum_hint
    ProjectTemplate.KANBAN -> R.string.project_template_kanban_hint
    ProjectTemplate.SCRUMBAN -> R.string.project_template_scrumban_hint
    ProjectTemplate.XP -> R.string.project_template_xp_hint
    ProjectTemplate.WATERFALL -> R.string.project_template_waterfall_hint
})

@Composable
internal fun ProjectTemplatePicker(template: ProjectTemplate, enabled: Boolean, ai: Boolean = false,
    select: (ProjectTemplate) -> Unit) {
    Column(Modifier.fillMaxWidth().testTag("project-template-picker"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ProjectChoice(s(R.string.project_template), template.id, ProjectTemplate.entries.map { it.id to it.label() },
            template.label(), enabled, fullWidth = true,
            change = { select(ProjectTemplate.read(it)) })
        Text(template.description(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(s(when {
            ai -> R.string.project_template_ai_lock
            template == ProjectTemplate.STANDARD -> R.string.project_template_locked_after_creation
            else -> R.string.project_template_starter_lock
        }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ProjectTemplateInfo(template: ProjectTemplate, locked: Boolean) {
    Text(s(R.string.project_template_value, template.label()), style = MaterialTheme.typography.titleSmall)
    Text(if (locked) s(R.string.project_template_locked_after_creation) else template.description(),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun ProjectWorkflowSummary(workspace: Workspace) {
    val template = workspace.project.template
    if (template == ProjectTemplate.STANDARD) return
    GlassCard(Modifier.fillMaxWidth()) {
        Text(template.label(), style = MaterialTheme.typography.titleSmall)
        Text(template.description(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (template == ProjectTemplate.KANBAN || template == ProjectTemplate.SCRUMBAN) {
            val inFlight = workspace.tasks.count { it.status != TaskStatus.TODO && it.status != TaskStatus.DONE }
            Text(s(R.string.project_template_wip, inFlight), style = MaterialTheme.typography.labelMedium)
        }
    }
}
