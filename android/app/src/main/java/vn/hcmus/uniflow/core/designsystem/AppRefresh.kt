package vn.hcmus.uniflow.core.designsystem

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRefresh(
    loading: Boolean,
    reload: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    // A zero-consumption scroll source also enables refresh on empty or error screens.
    PullToRefreshBox(isRefreshing = loading, onRefresh = { if (enabled && !loading) reload() }, modifier = modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().scrollable(
            state = rememberScrollableState { 0f }, orientation = Orientation.Vertical, enabled = enabled && !loading
        ), content = content)
    }
}
