package vn.hcmus.uniflow.feature.progress.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.progress.ui.screen.ProgressPlaceholderScreen

const val PROGRESS_ROUTE = "progress"

fun NavGraphBuilder.progressNavGraph(navController: NavController) {
    composable(route = PROGRESS_ROUTE) {
        ProgressPlaceholderScreen()
    }
}
