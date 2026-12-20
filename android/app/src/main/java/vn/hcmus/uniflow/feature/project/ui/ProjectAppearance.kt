package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons

private val icons = mapOf(
    "folder" to (R.string.project_icon_folder to UniFlowIcons.Project),
    "book" to (R.string.project_icon_book to UniFlowIcons.Book),
    "calendar" to (R.string.project_icon_calendar to UniFlowIcons.Calendar),
    "chart" to (R.string.project_icon_chart to UniFlowIcons.Chart),
    "compass" to (R.string.project_icon_compass to UniFlowIcons.Compass)
)
private val tones = mapOf(
    "theme" to R.string.project_tone_theme, "secondary" to R.string.project_tone_secondary,
    "tertiary" to R.string.project_tone_tertiary, "neutral" to R.string.project_tone_neutral
)

@Composable
internal fun ProjectBadge(icon: String, tone: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (tone) {
        "secondary" -> colors.secondaryContainer to colors.onSecondaryContainer
        "tertiary" -> colors.tertiaryContainer to colors.onTertiaryContainer
        "neutral" -> colors.surfaceContainerHighest to colors.onSurface
        else -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Surface(modifier, shape = RoundedCornerShape(10.dp), color = background, contentColor = foreground) {
        Box(contentAlignment = Alignment.Center) {
            Icon((icons[icon] ?: icons.getValue("folder")).second, null, Modifier.fillMaxSize(0.58f))
        }
    }
}

@Composable
internal fun ProjectAppearancePicker(icon: String, tone: String, enabled: Boolean,
    selectIcon: (String) -> Unit, selectTone: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }, enabled = enabled, contentPadding = ProjectButtonPadding) {
        ProjectBadge(icon, tone, Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.project_edit_icon))
        Spacer(Modifier.width(4.dp))
        Icon(UniFlowIcons.ChevronDown, null, Modifier.size(16.dp))
    }
    if (expanded) {
        Text(stringResource(R.string.project_icon_label), style = MaterialTheme.typography.labelMedium)
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            icons.forEach { (key, option) ->
                val label = stringResource(option.first)
                AppearanceOption(key == icon, enabled, label, { selectIcon(key) }) {
                    ProjectBadge(key, tone, Modifier.size(27.dp))
                }
            }
        }
        Text(stringResource(R.string.project_tone_label), style = MaterialTheme.typography.labelMedium)
        val colors = MaterialTheme.colorScheme
        val swatches = listOf(colors.primaryContainer, colors.secondaryContainer, colors.tertiaryContainer, colors.surfaceContainerHighest)
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            tones.entries.forEachIndexed { index, (key, label) ->
                AppearanceOption(key == tone, enabled, stringResource(label), { selectTone(key) }) {
                    Surface(Modifier.size(23.dp), shape = CircleShape, color = swatches[index],
                        border = BorderStroke(1.dp, colors.outlineVariant)) {}
                }
            }
        }
    }
}

@Composable
private fun AppearanceOption(selected: Boolean, enabled: Boolean, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(Modifier.size(44.dp).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
        .semantics { contentDescription = label }, shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
