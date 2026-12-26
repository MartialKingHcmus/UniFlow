package vn.hcmus.uniflow.feature.performance.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import vn.hcmus.uniflow.core.auth.SessionState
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
    val sessionState by FirebaseServices.sessionCoordinator.state.collectAsState()
    val activeUid = (sessionState as? SessionState.SignedIn)?.uid
    val repository = remember(activeUid) { PerformanceContainer.repositoryFor(activeUid) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = selectedIndex) {
            destinations.forEachIndexed { index, dest ->
                Tab(
                    selected = selectedIndex == index,
                    onClick = { selectedIndex = index },
                    text = { Text(dest.label, maxLines = 1) }
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            key(activeUid) {
                when (destinations[selectedIndex]) {
                    PerformanceDestination.ROADMAP -> AcademicRoadmapScreen(
                        viewModel = remember(repository) { RoadmapViewModel(repository) }
                    )
                    PerformanceDestination.RESULTS -> CourseResultsScreen(
                        viewModel = remember(repository) { AssessmentViewModel(repository) }
                    )
                    PerformanceDestination.SIMULATOR -> GpaSimulatorScreen(
                        viewModel = remember(repository) { SimulatorViewModel(repository) }
                    )
                    PerformanceDestination.CONDUCT -> ConductScoreScreen(
                        viewModel = remember(repository) { ConductViewModel(repository) }
                    )
                    PerformanceDestination.PROGRESS -> GraduationProgressScreen(
                        viewModel = remember(repository) { ProgressViewModel(repository) }
                    )
                    PerformanceDestination.REPORT -> ReportBuilderScreen(
                        viewModel = remember(repository) { ReportViewModel(repository) }
                    )
                }
            }
        }
    }
}
