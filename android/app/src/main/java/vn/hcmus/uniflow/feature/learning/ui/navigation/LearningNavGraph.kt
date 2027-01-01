package vn.hcmus.uniflow.feature.learning.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.HttpLearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.repository.AcademicCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.EdgeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreLearningDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreSourceNotesRepository
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentLibraryRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentViewerRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.MyCoursesRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.SourceNotesScreen

const val LEARNING_ROUTE = "learning"
private const val ARG_COURSE_ID = "courseId"
private const val ARG_DOCUMENT_ID = "documentId"
private const val DOCUMENT_LIBRARY_ROUTE = "learning/courses/{$ARG_COURSE_ID}/documents"
private const val DOCUMENT_VIEWER_ROUTE = "learning/documents/{$ARG_DOCUMENT_ID}?version={version}&page={page}"
private const val SOURCE_NOTES_ROUTE = "learning/courses/{$ARG_COURSE_ID}/notes?doc={doc}&version={version}&page={page}"

private fun NavController.openSourceNotes(courseId: String, source: NoteSource? = null) {
    val path = "learning/courses/${Uri.encode(courseId)}/notes"
    navigate(if (source == null) path else
        "$path?doc=${Uri.encode(source.documentId)}&version=${Uri.encode(source.versionId)}&page=${source.pageNumber}")
}

fun NavGraphBuilder.learningNavGraph(navController: NavController) {
    composable(route = LEARNING_ROUTE) { backStackEntry ->
        WithLearningAccount(navController, backStackEntry) { container ->
            MyCoursesRoute(
                container = container,
                onOpenCourse = { courseId ->
                    val encodedCourseId = Uri.encode(courseId)
                    navController.navigate("learning/courses/$encodedCourseId/documents")
                },
            )
        }
    }

    composable(
        route = DOCUMENT_LIBRARY_ROUTE,
        arguments = listOf(
            navArgument(ARG_COURSE_ID) { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val courseId = backStackEntry.arguments?.getString(ARG_COURSE_ID).orEmpty()
        WithLearningAccount(navController, backStackEntry) { container ->
            DocumentLibraryRoute(
                container = container,
                courseId = courseId,
                onNavigateBack = { navController.popBackStack() },
                onOpenNotes = container.sourceNotes?.let { { navController.openSourceNotes(courseId) } },
                onOpenDocument = { documentId ->
                    val encodedDocId = Uri.encode(documentId)
                    navController.navigate("learning/documents/$encodedDocId")
                },
            )
        }
    }

    composable(
        route = DOCUMENT_VIEWER_ROUTE,
        arguments = listOf(
            navArgument(ARG_DOCUMENT_ID) { type = NavType.StringType },
            navArgument("version") { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument("page") { type = NavType.IntType; defaultValue = 1 },
        ),
    ) { backStackEntry ->
        val documentId = backStackEntry.arguments?.getString(ARG_DOCUMENT_ID).orEmpty()
        WithLearningAccount(navController, backStackEntry) { container ->
            DocumentViewerRoute(
                container = container,
                documentId = documentId,
                sourceVersionId = backStackEntry.arguments?.getString("version"),
                initialPage = backStackEntry.arguments?.getInt("page") ?: 1,
                onCreateNote = container.sourceNotes?.let { { courseId, source ->
                    navController.openSourceNotes(courseId, source)
                } },
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
    composable(
        route = SOURCE_NOTES_ROUTE,
        arguments = listOf(
            navArgument(ARG_COURSE_ID) { type = NavType.StringType },
            navArgument("doc") { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument("version") { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument("page") { type = NavType.IntType; defaultValue = 1 },
        ),
    ) { entry ->
        val courseId = entry.arguments?.getString(ARG_COURSE_ID).orEmpty()
        val docId = entry.arguments?.getString("doc")
        val version = entry.arguments?.getString("version")
        val page = entry.arguments?.getInt("page") ?: 1
        val source = if (docId != null && version != null && page > 0) NoteSource(docId, version, page) else null
        WithLearningAccount(navController, entry) { container ->
            val repository = container.sourceNotes ?: return@WithLearningAccount
            SourceNotesScreen(
                repository = repository,
                courseId = courseId,
                source = source,
                onBack = { navController.popBackStack() },
                onOpenSource = { anchor ->
                    navController.navigate("learning/documents/${Uri.encode(anchor.documentId)}" +
                        "?version=${Uri.encode(anchor.versionId)}&page=${anchor.pageNumber}")
                },
            )
        }
    }
}

@Composable
private fun WithLearningAccount(
    navController: NavController,
    entry: NavBackStackEntry,
    content: @Composable (LearningContainer) -> Unit,
) {
    val auth = FirebaseServices.authRepository
    val state by auth.state.collectAsStateWithLifecycle(initialValue = AuthState.Loading)
    val uid = (state as? AuthState.SignedIn)?.uid ?: return
    val graph = remember(entry) { navController.getBackStackEntry(navController.graph.id) }
    val appContext = LocalContext.current.applicationContext
    val container: LearningContainer = viewModel(
        viewModelStoreOwner = graph,
        key = "learning:$uid",
        factory = viewModelFactory {
            initializer {
                val courses = AcademicCourseRepository(uid, FirebaseServices.courseRepository,
                    FirebaseServices.semesterRepository)
                val documents = BuildConfig.LEARNING_FILES_API_URL.takeIf(String::isNotBlank)?.let {
                    FirestoreLearningDocumentRepository(FirebaseServices.firestore, uid, auth::currentUid)
                }
                val files = documents?.let {
                    val api = HttpLearningFilesApi(
                        endpoint = BuildConfig.LEARNING_FILES_API_URL,
                        token = { forceRefresh ->
                            val user = FirebaseServices.auth.currentUser?.takeIf { it.uid == uid }
                                ?: throw StorageException("UNAUTHENTICATED", "Phiên đăng nhập đã thay đổi.")
                            val token = user.getIdToken(forceRefresh).awaitLearning().token
                            if (auth.currentUid() != uid || token.isNullOrBlank()) {
                                throw StorageException("UNAUTHENTICATED", "Phiên đăng nhập đã thay đổi.")
                            }
                            token
                        },
                        allowEmulatorHttp = BuildConfig.USE_FIREBASE_EMULATORS,
                    )
                    EdgeLearningFileRepository(uid, auth::currentUid, appContext.cacheDir, documents, api)
                }
                LearningContainer(
                    ownerUid = uid,
                    cacheDir = appContext.cacheDir,
                    appAssetManager = appContext.assets,
                    academicRepository = courses,
                    remoteDocuments = documents,
                    remoteFiles = files,
                    sourceNotes = documents?.let { FirestoreSourceNotesRepository(FirebaseServices.firestore, uid, auth::currentUid) },
                    currentUid = auth::currentUid,
                )
            }
        },
    )
    key(uid) { content(container) }
}
