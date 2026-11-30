package vn.hcmus.uniflow.feature.learning.ui.navigation

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentLibraryRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentViewerRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.MyCoursesRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.NoteEditorRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.NotesRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.StudyHubRoute
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.NotesViewModel

const val LEARNING_ROUTE = "learning"
private const val ARG_COURSE_ID = "courseId"
private const val ARG_DOCUMENT_ID = "documentId"
private const val ARG_NOTE_ID = "noteId"
private const val DOCUMENT_LIBRARY_ROUTE = "learning/courses/{$ARG_COURSE_ID}/documents"
private const val DOCUMENT_VIEWER_ROUTE = "learning/documents/{$ARG_DOCUMENT_ID}"
private const val NOTES_ROUTE = "learning/courses/{$ARG_COURSE_ID}/notes"
private const val NOTE_EDITOR_ROUTE =
    "learning/courses/{$ARG_COURSE_ID}/notes/{$ARG_NOTE_ID}?$ARG_DOCUMENT_ID={$ARG_DOCUMENT_ID}"
private const val STUDY_HUB_ROUTE = "learning/courses/{$ARG_COURSE_ID}/study"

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
                navController.navigate("learning/documents/$encodedDocId")
            },
            onOpenNotes = {
                val encodedCourseId = Uri.encode(courseId)
                navController.navigate("learning/courses/$encodedCourseId/notes")
            },
            onOpenStudyHub = {
                val encodedCourseId = Uri.encode(courseId)
                navController.navigate("learning/courses/$encodedCourseId/study")
            },
        )
    }

    composable(
        route = DOCUMENT_VIEWER_ROUTE,
        arguments = listOf(
            navArgument(ARG_DOCUMENT_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val documentId = backStackEntry.arguments?.getString(ARG_DOCUMENT_ID).orEmpty()
        DocumentViewerRoute(
            documentId = documentId,
            onNavigateBack = { navController.popBackStack() },
            onCreateNoteForDocument = { courseId, docId ->
                val encodedCourseId = Uri.encode(courseId)
                val encodedDocId = Uri.encode(docId)
                navController.navigate(
                    "learning/courses/$encodedCourseId/notes/${NotesViewModel.NEW_NOTE_ID}?$ARG_DOCUMENT_ID=$encodedDocId"
                )
            },
        )
    }

    composable(
        route = NOTES_ROUTE,
        arguments = listOf(
            navArgument(ARG_COURSE_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val courseId = backStackEntry.arguments?.getString(ARG_COURSE_ID).orEmpty()
        NotesRoute(
            courseId = courseId,
            onNavigateBack = { navController.popBackStack() },
            onOpenNoteEditor = { noteId ->
                val encodedCourseId = Uri.encode(courseId)
                val encodedNoteId = Uri.encode(noteId)
                navController.navigate("learning/courses/$encodedCourseId/notes/$encodedNoteId")
            },
            onOpenDocument = { documentId ->
                val encodedDocId = Uri.encode(documentId)
                navController.navigate("learning/documents/$encodedDocId")
            },
        )
    }

    composable(
        route = NOTE_EDITOR_ROUTE,
        arguments = listOf(
            navArgument(ARG_COURSE_ID) { type = NavType.StringType },
            navArgument(ARG_NOTE_ID) { type = NavType.StringType },
            navArgument(ARG_DOCUMENT_ID) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { backStackEntry ->
        val courseId = backStackEntry.arguments?.getString(ARG_COURSE_ID).orEmpty()
        val noteId = backStackEntry.arguments?.getString(ARG_NOTE_ID).orEmpty()
        val initialDocId = backStackEntry.arguments?.getString(ARG_DOCUMENT_ID)
        NoteEditorRoute(
            courseId = courseId,
            noteId = noteId,
            initialDocumentId = initialDocId,
            onNavigateBack = { navController.popBackStack() },
            onOpenDocument = { documentId ->
                val encodedDocId = Uri.encode(documentId)
                navController.navigate("learning/documents/$encodedDocId")
            },
        )
    }

    composable(
        route = STUDY_HUB_ROUTE,
        arguments = listOf(
            navArgument(ARG_COURSE_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val courseId = backStackEntry.arguments?.getString(ARG_COURSE_ID).orEmpty()
        StudyHubRoute(
            courseId = courseId,
            onNavigateBack = { navController.popBackStack() },
        )
    }
}
