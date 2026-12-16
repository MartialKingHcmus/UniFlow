package vn.hcmus.uniflow.feature.learning.ui.navigation

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import vn.hcmus.uniflow.feature.learning.ui.screen.LearningPlaceholderScreen
import vn.hcmus.uniflow.feature.learning.ui.screen.MyCoursesRoute

const val LEARNING_ROUTE = "learning"
private const val DOCUMENT_LIBRARY_ARG_COURSE_ID = "courseId"
private const val DOCUMENT_LIBRARY_ROUTE =
    "learning/courses/{$DOCUMENT_LIBRARY_ARG_COURSE_ID}/documents"

fun NavGraphBuilder.learningNavGraph(navController: NavController) {
    composable(route = LEARNING_ROUTE) {
        MyCoursesRoute(
            onOpenCourse = { courseId ->
                val encodedCourseId = Uri.encode(courseId)
                navController.navigate("learning/courses/$encodedCourseId/documents")
            },
        )
    }

    composable(
        route = DOCUMENT_LIBRARY_ROUTE,
        arguments = listOf(
            navArgument(DOCUMENT_LIBRARY_ARG_COURSE_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val courseId = backStackEntry.arguments?.getString(DOCUMENT_LIBRARY_ARG_COURSE_ID)
        LearningPlaceholderScreen(
            courseId = courseId,
            onNavigateBack = { navController.popBackStack() },
        )
    }
}
