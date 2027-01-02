package vn.hcmus.uniflow.feature.performance.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import vn.hcmus.uniflow.core.designsystem.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.coroutines.flow.flowOf
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.ui.assessment.AssessmentViewModel
import vn.hcmus.uniflow.feature.performance.ui.assessment.CourseResultsScreen
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductScoreScreen
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductViewModel
import vn.hcmus.uniflow.feature.performance.ui.planner.GraduationProgressScreen
import vn.hcmus.uniflow.feature.performance.ui.planner.ProgressViewModel
import vn.hcmus.uniflow.feature.performance.ui.report.ReportBuilderScreen
import vn.hcmus.uniflow.feature.performance.ui.report.ReportViewModel
import vn.hcmus.uniflow.feature.performance.ui.roadmap.AcademicRoadmapScreen
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapViewModel
import vn.hcmus.uniflow.feature.performance.ui.simulator.GpaSimulatorScreen
import vn.hcmus.uniflow.feature.performance.ui.simulator.SimulatorViewModel

const val PERFORMANCE_ROUTE = "performance"

private enum class PerformanceDestination(val label: String) {
    ROADMAP("4.1 Lộ trình"),
    RESULTS("4.2 Điểm môn"),
    SIMULATOR("4.3 Mục tiêu"),
    CONDUCT("4.4 Rèn luyện"),
    PROGRESS("4.5 Tiến độ"),
    REPORT("4.6 Báo cáo")
}

fun NavGraphBuilder.performanceNavGraph(navController: NavController) {
    composable(route = PERFORMANCE_ROUTE) {
        PerformanceHubScreen()
    }
}

@Composable
fun PerformanceHubScreen() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val destinations = PerformanceDestination.entries

    val authStateFlow = remember {
        runCatching { FirebaseServices.authRepository.state }.getOrElse { flowOf(AuthState.SignedOut) }
    }
    val initialAuthState = remember {
        val uid = runCatching { FirebaseServices.authRepository.currentUid() }.getOrNull()
        if (!uid.isNullOrBlank()) AuthState.SignedIn(uid, null) else AuthState.SignedOut
    }
    val authState by authStateFlow.collectAsState(initial = initialAuthState)
    val activeUid = (authState as? AuthState.SignedIn)?.uid
    val repository = remember(activeUid) { PerformanceContainer.repositoryFor(activeUid) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!frostedAppearance) PrimaryScrollableTabRow(selectedTabIndex = selectedIndex) {
            destinations.forEachIndexed { index, dest ->
                Tab(
                    selected = selectedIndex == index,
                    onClick = { selectedIndex = index },
                    text = {
                        Text(dest.label, style = MaterialTheme.typography.labelLarge,
                            maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            val pills: (@Composable () -> Unit)? = if (frostedAppearance) ({
                AppPillTabs(destinations.map { it.label.substringAfter(' ') }, selectedIndex, { selectedIndex = it })
            }) else null
            key(activeUid) {
                CompositionLocalProvider(LocalPageTabs provides pills) {
                    AppTabContent(selectedIndex, Modifier.fillMaxSize()) { targetIndex ->
                        when (destinations[targetIndex]) {
                            PerformanceDestination.ROADMAP -> {
                                val vm = remember(repository) { RoadmapViewModel(repository) }
                                AcademicRoadmapScreen(viewModel = vm)
                            }
                            PerformanceDestination.RESULTS -> {
                                val vm = remember(repository) { AssessmentViewModel(repository) }
                                CourseResultsScreen(viewModel = vm)
                            }
                            PerformanceDestination.SIMULATOR -> {
                                val vm = remember(repository) { SimulatorViewModel(repository) }
                                GpaSimulatorScreen(viewModel = vm)
                            }
                            PerformanceDestination.CONDUCT -> {
                                val vm = remember(repository) { ConductViewModel(repository) }
                                ConductScoreScreen(viewModel = vm)
                            }
                            PerformanceDestination.PROGRESS -> {
                                val vm = remember(repository) { ProgressViewModel(repository) }
                                GraduationProgressScreen(viewModel = vm)
                            }
                            PerformanceDestination.REPORT -> {
                                val vm = remember(repository) { ReportViewModel(repository) }
                                Column(Modifier.fillMaxSize()) {
                                    if (frostedAppearance) AppTopBar(title = { AppPageTitle("4.6 Báo cáo") })
                                    Box(Modifier.weight(1f)) { ReportBuilderScreen(viewModel = vm) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
