package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import vn.hcmus.uniflow.core.settings.inset
import vn.hcmus.uniflow.core.settings.gap
import vn.hcmus.uniflow.feature.project.domain.TaskStatus

/** Scoped to TV3. The other feature packages retain their own presentation. */
@Composable
internal fun ProjectCanvas(content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val ink = if (dark) Color(0xFFF0F3EE) else Color(0xFF192020)
    val base = MaterialTheme.colorScheme
    val colors = base.copy(
        primary = ink, onPrimary = if (dark) Color(0xFF17201C) else Color.White,
        primaryContainer = if (dark) Color(0xFF35473B) else Color(0xFFD9E8CF), onPrimaryContainer = ink,
        secondary = if (dark) Color(0xFFAFD6AF) else Color(0xFF3E6450),
        secondaryContainer = if (dark) Color(0xFF2B3931) else Color(0xFFE8EEDF), onSecondaryContainer = ink,
        background = if (dark) Color(0xFF131A18) else Color(0xFFF3F4F0), onBackground = ink,
        surface = if (dark) Color(0xFF202925) else Color(0xFFFAFBF8), onSurface = ink,
        surfaceContainerLowest = if (dark) Color(0xFF151C18) else Color.White,
        surfaceContainerLow = if (dark) Color(0xFF253029) else Color(0xFFFDFEFB),
        surfaceContainer = if (dark) Color(0xFF29332D) else Color(0xFFF4F6EE),
        surfaceContainerHigh = if (dark) Color(0xFF303D34) else Color(0xFFEBEDE5),
        surfaceContainerHighest = if (dark) Color(0xFF38443B) else Color(0xFFE4E9DE),
        surfaceVariant = if (dark) Color(0xFF344037) else Color(0xFFE9EEE2),
        onSurfaceVariant = if (dark) Color(0xFFB8C4BA) else Color(0xFF59665F),
        outline = if (dark) Color(0xFF7F9083) else Color(0xFF87968B),
        outlineVariant = if (dark) Color(0xFF455449) else Color(0xFFD8DFD3)
    )
    val wash = if (dark) listOf(Color(0xFF1E3024), colors.background, Color(0xFF302820))
        else listOf(Color(0xFFE3EED9), Color(0xFFF3F4F0), Color(0xFFF1E4D8))
    MaterialTheme(colorScheme = colors,
        shapes = Shapes(small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(22.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(32.dp))) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(wash)), contentAlignment = Alignment.TopStart) { content() }
        }
    }
}

@Composable
internal fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    Surface(modifier, shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (dark) 0.93f else 0.82f),
        border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.9f))) {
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
    Surface(onClick = click, modifier = modifier.heightIn(min = 72.dp), shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))) {
        Row(Modifier.padding(LocalUserSettings.current.inset + 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp)); Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 2)
        }
    }
}

internal fun statusTint(status: TaskStatus) = when (status) {
    TaskStatus.TODO -> Color(0xFFC2D4DF)
    TaskStatus.IN_PROGRESS -> Color(0xFFF3CE86)
    TaskStatus.REVIEW -> Color(0xFFE1C9EC)
    TaskStatus.DONE -> Color(0xFF8DCD98)
    TaskStatus.BLOCKED -> Color(0xFFEBA6A0)
}
