package vn.hcmus.uniflow.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/** A Compose dialog owns a separate window; match its bars and optional dim amount to the app theme. */
@Composable
fun DialogSystemBars(dimAmount: Float? = null) {
    val view = LocalView.current
    val darkIcons = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = darkIcons
                isAppearanceLightNavigationBars = darkIcons
            }
            dimAmount?.let(window::setDimAmount)
        }
    }
}
