package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.AppTabItem

/** Common destinations stay visible; less frequent tools fit in one menu. */
@Composable
internal fun ProjectWorkspaceTabs(selected: String, showSettings: Boolean, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val primary = listOf("overview" to R.string.project_overview, "board" to R.string.project_board, "delivery" to R.string.p1_delivery)
    val tools = listOf("members" to R.string.project_members, "milestones" to R.string.project_milestones,
        "planning" to R.string.p1_planning, "meetings" to R.string.p1_meetings, "insights" to R.string.p1_insights) +
        if (showSettings) listOf("settings" to R.string.project_settings) else emptyList()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        primary.forEach { (key, label) ->
            AppTabItem(stringResource(label), selected == key, { select(key) },
                modifier = Modifier.weight(1f).testTag("project-tab-$key"))
        }
        Box(Modifier.weight(1f)) {
            val active = tools.firstOrNull { it.first == selected }
            AppTabItem(stringResource(active?.second ?: R.string.project_more), active != null, { expanded = true },
                modifier = Modifier.fillMaxWidth().testTag("project-tools-menu"), dropdown = true)
            ProjectMenu(expanded, { expanded = false }) {
                tools.forEach { (key, label) ->
                    ProjectMenuItem(stringResource(label), { expanded = false; select(key) },
                        modifier = Modifier.testTag("project-tab-$key"), selected = selected == key)
                }
            }
        }
    }
}
