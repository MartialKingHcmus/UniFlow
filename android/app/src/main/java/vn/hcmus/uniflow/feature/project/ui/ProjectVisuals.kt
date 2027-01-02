package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import vn.hcmus.uniflow.core.settings.inset
import vn.hcmus.uniflow.core.settings.gap
import vn.hcmus.uniflow.core.designsystem.frostedAppearance
import vn.hcmus.uniflow.core.designsystem.frostedSurfaceBrush
import vn.hcmus.uniflow.core.designsystem.pressFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import vn.hcmus.uniflow.feature.project.domain.TaskStatus

@Composable
internal fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val shape = RoundedCornerShape(if (dark) 26.dp else 28.dp)
    val gradient = dark && frostedAppearance
    Surface(modifier = if (gradient) modifier.clip(shape).background(frostedSurfaceBrush()) else modifier, shape = shape,
        color = if (gradient) Color.Transparent else if (dark) MaterialTheme.colorScheme.surface.copy(alpha = 0.93f) else if (frostedAppearance) Color.White.copy(alpha = 0.38f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.78f))) {
        Column(Modifier.padding(LocalUserSettings.current.inset + 6.dp), verticalArrangement = Arrangement.spacedBy(LocalUserSettings.current.gap + 4.dp), content = content)
    }
}

@Composable
internal fun PersonMark(name: String, modifier: Modifier = Modifier) {
    val initials = name.substringBefore('@').split(Regex("[ ._-]+")).filter(String::isNotBlank)
        .take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "?" }
    Box(modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
        Text(initials, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
internal fun ToolShortcut(label: String, icon: ImageVector, modifier: Modifier = Modifier, click: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)
    val gradient = dark && frostedAppearance
    Surface(onClick = click, interactionSource = interaction,
        modifier = (if (gradient) modifier.clip(shape).background(frostedSurfaceBrush()) else modifier).pressFeedback(interaction).heightIn(min = 72.dp), shape = shape,
        color = if (gradient) Color.Transparent else if (dark) MaterialTheme.colorScheme.surface.copy(alpha = 0.8f) else if (frostedAppearance) Color.White.copy(alpha = 0.34f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.75f))) {
        Row(Modifier.padding(LocalUserSettings.current.inset + 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp)); Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 2)
        }
    }
}

@Composable
internal fun GlassIconButton(label: String, icon: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true, click: () -> Unit) {
    val darkFrosted = frostedAppearance && MaterialTheme.colorScheme.background.luminance() < 0.3f
    Surface(onClick = click, enabled = enabled, modifier = modifier.size(48.dp), shape = CircleShape,
        color = if (darkFrosted) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, if (darkFrosted) MaterialTheme.colorScheme.outlineVariant else Color.White.copy(alpha = 0.65f))) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(23.dp), tint = MaterialTheme.colorScheme.onSurface) }
    }
}

internal fun statusTint(status: TaskStatus) = when (status) {
    TaskStatus.TODO -> Color(0xFFC2D4DF)
    TaskStatus.IN_PROGRESS -> Color(0xFFF3CE86)
    TaskStatus.REVIEW -> Color(0xFFE1C9EC)
    TaskStatus.DONE -> Color(0xFF8DCD98)
    TaskStatus.BLOCKED -> Color(0xFFEBA6A0)
}
