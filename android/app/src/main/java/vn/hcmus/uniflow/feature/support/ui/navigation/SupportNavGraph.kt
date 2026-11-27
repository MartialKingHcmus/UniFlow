package vn.hcmus.uniflow.feature.support.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.support.ui.screen.SupportPlaceholderScreen

const val SUPPORT_ROUTE = "support"

fun NavGraphBuilder.supportNavGraph(navController: NavController) {
    composable(route = SUPPORT_ROUTE) {
        SupportPlaceholderScreen()
    }
}
