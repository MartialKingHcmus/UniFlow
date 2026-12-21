package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
