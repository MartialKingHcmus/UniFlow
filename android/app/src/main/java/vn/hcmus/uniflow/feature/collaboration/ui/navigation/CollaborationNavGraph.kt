package vn.hcmus.uniflow.feature.collaboration.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.collaboration.ui.screen.CollaborationPlaceholderScreen

const val COLLABORATION_ROUTE = "collaboration"

fun NavGraphBuilder.collaborationNavGraph(navController: NavController) {
    composable(route = COLLABORATION_ROUTE) {
        CollaborationPlaceholderScreen()
    }
}
