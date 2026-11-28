package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState

@Composable
fun SyncBadge(
    syncState: SyncState,
    modifier: Modifier = Modifier,
) {
    val (label, containerColor, contentColor) = when (syncState) {
        SyncState.PENDING_SYNC -> Triple(
            "⏳ Chờ đồng bộ",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )

        SyncState.CONFIRMED -> Triple(
            "✓ Đã đồng bộ",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }

    Surface(
        modifier = modifier.semantics { contentDescription = label },
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
