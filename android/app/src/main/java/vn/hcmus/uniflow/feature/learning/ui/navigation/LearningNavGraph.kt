package vn.hcmus.uniflow.feature.learning.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.learning.ui.screen.LearningPlaceholderScreen

const val LEARNING_ROUTE = "learning"

fun NavGraphBuilder.learningNavGraph(navController: NavController) {
    composable(route = LEARNING_ROUTE) {
        LearningPlaceholderScreen()
    }
}
