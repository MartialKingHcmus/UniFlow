package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.designsystem.CompactFilterChip

internal val ProjectButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)

@Composable
internal fun ProjectFilter(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    CompactFilterChip(selected, onClick, { Text(label) }, modifier)
}

@Composable
internal fun ProjectMenu(expanded: Boolean, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = dismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, content = content)
}

@Composable
internal fun ProjectMenuItem(label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    selected: Boolean? = null, enabled: Boolean = true, destructive: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium) }, onClick = onClick,
        modifier = if (selected == null) modifier else modifier.semantics { this.selected = selected },
        enabled = enabled, contentPadding = ProjectButtonPadding,
        colors = MenuDefaults.itemColors(textColor = if (destructive) colors.error else colors.onSurface),
        trailingIcon = if (selected == true) {{ Text("✓", color = colors.onSurface) }} else null
    )
}

@Composable
internal fun ProjectChoice(label: String, value: String?, options: List<Pair<String?, String>>,
    fallback: String, enabled: Boolean, fullWidth: Boolean = false, change: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Box {
            OutlinedButton(
                onClick = { expanded = true }, enabled = enabled, contentPadding = ProjectButtonPadding,
                modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface)
            ) {
                Text(options.firstOrNull { it.first == value }?.second ?: fallback,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = fullWidth))
                Spacer(Modifier.width(6.dp))
                Icon(UniFlowIcons.ChevronDown, null, Modifier.size(16.dp))
            }
            ProjectMenu(expanded && enabled, { expanded = false }) {
                options.forEach { (id, name) ->
                    ProjectMenuItem(name, { expanded = false; change(id) }, selected = id == value)
                }
            }
        }
    }
}
