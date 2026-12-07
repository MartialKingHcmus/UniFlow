package vn.hcmus.uniflow.feature.project.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import vn.hcmus.uniflow.feature.project.ui.ProjectScreen
import vn.hcmus.uniflow.feature.project.ui.ProjectViewModel

const val PROJECT_ROUTE = "project"

fun NavGraphBuilder.projectNavGraph(navController: NavController) {
    composable(route = PROJECT_ROUTE) {
        val uid = FirebaseServices.authRepository.currentUid() ?: return@composable
        val vm: ProjectViewModel = viewModel(key = uid, factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ProjectViewModel(uid,
                FirebaseProjectRepository(FirebaseServices.firestore, FirebaseServices.functions), FirebaseServices.courseRepository) as T
        })
        ProjectScreen(vm)
    }
}
