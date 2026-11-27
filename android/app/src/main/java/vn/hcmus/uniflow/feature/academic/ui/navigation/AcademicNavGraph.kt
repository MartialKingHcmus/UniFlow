package vn.hcmus.uniflow.feature.academic.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.academic.ui.screen.AcademicPlaceholderScreen

const val ACADEMIC_ROUTE = "academic"

fun NavGraphBuilder.academicNavGraph(navController: NavController) {
    composable(route = ACADEMIC_ROUTE) {
        AcademicPlaceholderScreen()
    }
}
