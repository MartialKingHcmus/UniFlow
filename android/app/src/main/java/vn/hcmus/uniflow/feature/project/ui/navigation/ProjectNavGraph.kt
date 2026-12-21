package vn.hcmus.uniflow.feature.project.ui.navigation

import androidx.compose.runtime.State
import androidx.navigation.NavController
import vn.hcmus.uniflow.feature.project.widget.WidgetTaskTarget
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import vn.hcmus.uniflow.feature.project.ui.ProjectScreen
import vn.hcmus.uniflow.feature.project.ui.ProjectViewModel

const val PROJECT_ROUTE = "project"

fun NavGraphBuilder.projectNavGraph(navController: NavController, openSettings: () -> Unit = {},
    widgetTask: State<WidgetTaskTarget?>? = null, widgetTaskHandled: (WidgetTaskTarget) -> Unit = {},
    projectInvite: State<String?>? = null, projectInviteHandled: (String) -> Unit = {}) {
    composable(route = PROJECT_ROUTE) {
        val uid = FirebaseServices.authRepository.currentUid() ?: return@composable
        val vm: ProjectViewModel = viewModel(key = uid, factory = viewModelFactory {
            initializer { ProjectViewModel(uid, FirebaseProjectRepository(FirebaseServices.firestore, FirebaseServices.functions),
                FirebaseServices.courseRepository, createSavedStateHandle()) }
        })
        ProjectScreen(vm, openSettings, widgetTask?.value, widgetTaskHandled, projectInvite?.value, projectInviteHandled)
    }
}
