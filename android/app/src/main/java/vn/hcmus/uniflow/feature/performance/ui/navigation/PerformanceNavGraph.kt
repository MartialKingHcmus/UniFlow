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
import vn.hcmus.uniflow.core.designsystem.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import vn.hcmus.uniflow.feature.performance.ui.assessment.CourseResultsScreen
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductScoreScreen
import vn.hcmus.uniflow.feature.performance.ui.planner.GraduationProgressScreen
import vn.hcmus.uniflow.feature.performance.ui.roadmap.AcademicRoadmapScreen
import vn.hcmus.uniflow.feature.performance.ui.simulator.GpaSimulatorScreen

const val PERFORMANCE_ROUTE = "performance"

private enum class PerformanceDestination(val label: String) {
    ROADMAP("4.1 Lộ trình"),
    RESULTS("4.2 Điểm môn"),
    SIMULATOR("4.3 Mục tiêu"),
    CONDUCT("4.4 Rèn luyện"),
    PROGRESS("4.5 Tiến độ")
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
            CompositionLocalProvider(LocalPageTabs provides pills) {
            AppTabContent(selectedIndex, Modifier.fillMaxSize()) { targetIndex ->
            when (destinations[targetIndex]) {
                PerformanceDestination.ROADMAP -> AcademicRoadmapScreen()
                PerformanceDestination.RESULTS -> CourseResultsScreen()
                PerformanceDestination.SIMULATOR -> GpaSimulatorScreen()
                PerformanceDestination.CONDUCT -> ConductScoreScreen()
                PerformanceDestination.PROGRESS -> GraduationProgressScreen()
            }
            }
            }
        }
    }
}
