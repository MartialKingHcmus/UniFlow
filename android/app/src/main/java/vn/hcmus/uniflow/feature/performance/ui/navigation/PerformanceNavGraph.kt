package vn.hcmus.uniflow.feature.performance.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.performance.ui.screen.PerformancePlaceholderScreen

const val PERFORMANCE_ROUTE = "performance"

fun NavGraphBuilder.performanceNavGraph(navController: NavController) {
    composable(route = PERFORMANCE_ROUTE) {
        PerformancePlaceholderScreen()
    }
}
