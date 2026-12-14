package vn.hcmus.uniflow.feature.performance.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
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
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductScoreScreen
import vn.hcmus.uniflow.feature.performance.ui.simulator.GpaSimulatorScreen

const val PERFORMANCE_ROUTE = "performance"

private enum class PerformanceDestination(val label: Int) {
    SIMULATOR(R.string.perf_simulator_tab),
    CONDUCT(R.string.perf_conduct_title)
}

fun NavGraphBuilder.performanceNavGraph(navController: NavController) {
    composable(route = PERFORMANCE_ROUTE) {
        PerformanceHubScreen()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerformanceHubScreen() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val destinations = PerformanceDestination.entries
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedIndex) {
            destinations.forEachIndexed { index, destination ->
                Tab(selected = selectedIndex == index, onClick = { selectedIndex = index }, text = { Text(stringResource(destination.label)) })
            }
        }
        Box(Modifier.weight(1f)) {
            when (destinations[selectedIndex]) {
                PerformanceDestination.SIMULATOR -> GpaSimulatorScreen()
                PerformanceDestination.CONDUCT -> ConductScoreScreen()
            }
        }
    }
}
