package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons

/** Common destinations stay visible; less frequent tools fit in one menu. */
@Composable
internal fun ProjectWorkspaceTabs(selected: String, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val primary = listOf("overview" to R.string.project_overview, "board" to R.string.project_board, "delivery" to R.string.p1_delivery)
    val tools = listOf("members" to R.string.project_members, "milestones" to R.string.project_milestones,
        "planning" to R.string.p1_planning, "meetings" to R.string.p1_meetings, "insights" to R.string.p1_insights)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        primary.forEach { (key, label) ->
            val colors = if (selected == key) ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary) else ButtonDefaults.textButtonColors()
            TextButton(onClick = { select(key) }, modifier = Modifier.weight(1f).testTag("project-tab-$key").semantics { this.selected = selected == key },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp), colors = colors) {
                Text(stringResource(label), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected == key) FontWeight.Bold else null, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.weight(1f)) {
            val active = tools.firstOrNull { it.first == selected }
            TextButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().testTag("project-tools-menu"),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                colors = if (active != null) ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary) else ButtonDefaults.textButtonColors()) {
                Text(stringResource(active?.second ?: R.string.project_more), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(UniFlowIcons.ChevronDown, null, Modifier.size(16.dp))
            }
            ProjectMenu(expanded, { expanded = false }) {
                tools.forEach { (key, label) ->
                    ProjectMenuItem(stringResource(label), { expanded = false; select(key) },
                        modifier = Modifier.testTag("project-tab-$key"), selected = selected == key)
                }
            }
        }
    }
}
