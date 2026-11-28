package vn.hcmus.uniflow.feature.career.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.career.ui.screen.CareerPlaceholderScreen

const val CAREER_ROUTE = "career"

fun NavGraphBuilder.careerNavGraph(navController: NavController) {
    composable(route = CAREER_ROUTE) { CareerPlaceholderScreen() }
}
