package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits

@Composable
fun ZoomControls(
    zoomScale: Float,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onResetZoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onZoomOut,
            enabled = zoomScale > ViewerLimits.MIN_ZOOM,
        ) {
            Text(text = "−")
        }
        Text(
            text = "${(zoomScale * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedButton(
            onClick = onZoomIn,
            enabled = zoomScale < ViewerLimits.MAX_ZOOM,
        ) {
            Text(text = "+")
        }
        if (zoomScale > ViewerLimits.MIN_ZOOM) {
            TextButton(onClick = onResetZoom) {
                Text(text = "1x")
            }
        }
    }
}
