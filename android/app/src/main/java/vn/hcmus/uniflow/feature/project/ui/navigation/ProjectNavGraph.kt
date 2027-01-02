package vn.hcmus.uniflow.feature.project.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.project.ui.screen.ProjectPlaceholderScreen

const val PROJECT_ROUTE = "project"

fun NavGraphBuilder.projectNavGraph(navController: NavController) {
    composable(route = PROJECT_ROUTE) {
        ProjectPlaceholderScreen()
    }
}
