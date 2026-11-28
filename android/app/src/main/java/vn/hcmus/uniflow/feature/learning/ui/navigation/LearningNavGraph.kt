package vn.hcmus.uniflow.feature.learning.ui.navigation

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentLibraryRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.LearningPlaceholderScreen
import vn.hcmus.uniflow.feature.learning.ui.screen.MyCoursesRoute

const val LEARNING_ROUTE = "learning"
private const val ARG_COURSE_ID = "courseId"
private const val ARG_DOCUMENT_ID = "documentId"
private const val DOCUMENT_LIBRARY_ROUTE = "learning/courses/{$ARG_COURSE_ID}/documents"
private const val DOCUMENT_VIEWER_ROUTE = "learning/documents/{$ARG_DOCUMENT_ID}/viewer"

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
            navArgument(ARG_COURSE_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val courseId = backStackEntry.arguments?.getString(ARG_COURSE_ID).orEmpty()
        DocumentLibraryRoute(
            courseId = courseId,
            onNavigateBack = { navController.popBackStack() },
            onOpenDocument = { documentId ->
                val encodedDocId = Uri.encode(documentId)
                navController.navigate("learning/documents/$encodedDocId/viewer")
            },
        )
    }

    composable(
        route = DOCUMENT_VIEWER_ROUTE,
        arguments = listOf(
            navArgument(ARG_DOCUMENT_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val documentId = backStackEntry.arguments?.getString(ARG_DOCUMENT_ID)
        LearningPlaceholderScreen(
            documentId = documentId,
            onNavigateBack = { navController.popBackStack() },
        )
    }
}
