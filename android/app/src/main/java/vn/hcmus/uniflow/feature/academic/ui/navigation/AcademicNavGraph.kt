package vn.hcmus.uniflow.feature.academic.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.academic.data.repository.FirestoreTimetableRepository
import vn.hcmus.uniflow.feature.academic.ui.timetable.TimetableScreen
import vn.hcmus.uniflow.feature.academic.ui.timetable.TimetableViewModel

const val ACADEMIC_ROUTE = "academic"

@Suppress("UNUSED_PARAMETER")
fun NavGraphBuilder.academicNavGraph(navController: NavController) {
    composable(route = ACADEMIC_ROUTE) {
        val auth = FirebaseServices.authRepository
        val authState by auth.state.collectAsStateWithLifecycle(initialValue = AuthState.Loading)
        val uid = (authState as? AuthState.SignedIn)?.uid ?: return@composable
        val model: TimetableViewModel = viewModel(
            key = "timetable:$uid",
            factory = viewModelFactory {
                initializer {
                    TimetableViewModel(
                        uid,
                        FirebaseServices.semesterRepository,
                        FirebaseServices.courseRepository,
                        FirestoreTimetableRepository(FirebaseServices.firestore, auth),
                    )
                }
            },
        )
        key(uid) { TimetableScreen(model) }
    }
}
