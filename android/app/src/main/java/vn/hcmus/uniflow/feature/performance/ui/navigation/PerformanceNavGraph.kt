package vn.hcmus.uniflow.feature.performance.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.performance.ui.assessment.CourseResultsScreen
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductScoreScreen
import vn.hcmus.uniflow.feature.performance.ui.planner.GraduationProgressScreen
import vn.hcmus.uniflow.feature.performance.ui.roadmap.AcademicRoadmapScreen
import vn.hcmus.uniflow.feature.performance.ui.simulator.GpaSimulatorScreen

const val PERFORMANCE_ROUTE = "performance"

private enum class PerformanceDestination(val shortCode: String, val label: String) {
    ROADMAP("4.1", "Lộ trình"),
    RESULTS("4.2", "Điểm môn"),
    SIMULATOR("4.3", "Mục tiêu"),
    CONDUCT("4.4", "Rèn luyện"),
    PROGRESS("4.5", "Tiến độ")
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

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEachIndexed { index, dest ->
                    NavigationBarItem(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        icon = {
                            Text(
                                text = dest.shortCode,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        label = { Text(dest.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (destinations[selectedIndex]) {
                PerformanceDestination.ROADMAP -> AcademicRoadmapScreen()
                PerformanceDestination.RESULTS -> CourseResultsScreen()
                PerformanceDestination.SIMULATOR -> GpaSimulatorScreen()
                PerformanceDestination.CONDUCT -> ConductScoreScreen()
                PerformanceDestination.PROGRESS -> GraduationProgressScreen()
            }
        }
    }
}
