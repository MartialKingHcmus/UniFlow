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
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.HttpLearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.repository.EdgeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreLearningDocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.repository.AcademicCourseRepository
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentLibraryRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.DocumentViewerRoute
import vn.hcmus.uniflow.feature.learning.ui.screen.MyCoursesRoute

const val LEARNING_ROUTE = "learning"
private const val ARG_COURSE_ID = "courseId"
private const val ARG_DOCUMENT_ID = "documentId"
private const val DOCUMENT_LIBRARY_ROUTE = "learning/courses/{$ARG_COURSE_ID}/documents"
private const val DOCUMENT_VIEWER_ROUTE = "learning/documents/{$ARG_DOCUMENT_ID}"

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
        ),
    ) { backStackEntry ->
        val documentId = backStackEntry.arguments?.getString(ARG_DOCUMENT_ID).orEmpty()
        WithLearningAccount(navController, backStackEntry) { container ->
            DocumentViewerRoute(
                container = container,
                documentId = documentId,
                onNavigateBack = { navController.popBackStack() },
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
                    currentUid = auth::currentUid,
                )
            }
        },
    )
    key(uid) { content(container) }
}
