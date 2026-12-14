package vn.hcmus.uniflow.feature.performance.ui.screen

import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
import androidx.compose.runtime.Composable

@Composable
fun PerformancePlaceholderScreen() {
    Text(stringResource(R.string.feature_coming_soon, stringResource(R.string.nav_performance)))
}
