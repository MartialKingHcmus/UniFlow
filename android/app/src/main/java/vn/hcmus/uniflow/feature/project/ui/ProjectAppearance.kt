package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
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
        ProjectChoice(stringResource(R.string.project_icon_label), icon, icons.map { (key, option) ->
            key to stringResource(option.first)
        }, stringResource(R.string.project_icon_folder), enabled, fullWidth = true) { it?.let(selectIcon) }
        ProjectChoice(stringResource(R.string.project_tone_label), tone, tones.map { (key, label) ->
            key to stringResource(label)
        }, stringResource(R.string.project_tone_theme), enabled, fullWidth = true) { it?.let(selectTone) }
    }
}
