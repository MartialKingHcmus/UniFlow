package vn.hcmus.uniflow.feature.performance.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val PERFORMANCE_ROUTE = "performance"

fun NavGraphBuilder.performanceNavGraph(navController: NavController) {
    composable(route = PERFORMANCE_ROUTE) {
        PerformancePlaceholderScreen()
    }
}

@Composable
fun PerformancePlaceholderScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Academic Performance & Graduation Planning",
            style = MaterialTheme.typography.titleMedium
        )
    }
}

