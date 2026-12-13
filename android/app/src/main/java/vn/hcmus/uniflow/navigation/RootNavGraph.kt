package vn.hcmus.uniflow.navigation

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import vn.hcmus.uniflow.feature.academic.ui.navigation.ACADEMIC_ROUTE
import vn.hcmus.uniflow.feature.academic.ui.navigation.academicNavGraph
import vn.hcmus.uniflow.feature.career.ui.navigation.careerNavGraph
import vn.hcmus.uniflow.feature.career.ui.navigation.CAREER_ROUTE
import vn.hcmus.uniflow.feature.learning.ui.navigation.learningNavGraph
import vn.hcmus.uniflow.feature.learning.ui.navigation.LEARNING_ROUTE
import vn.hcmus.uniflow.feature.performance.ui.navigation.performanceNavGraph
import vn.hcmus.uniflow.feature.performance.ui.navigation.PERFORMANCE_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.PROJECT_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.projectNavGraph

@Composable
fun RootNavGraph() {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        ACADEMIC_ROUTE to "Academic", LEARNING_ROUTE to "Learning", PROJECT_ROUTE to "Project",
        PERFORMANCE_ROUTE to "GPA", CAREER_ROUTE to "Career"
    )
    Column(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = PROJECT_ROUTE,
            modifier = Modifier.weight(1f)
        ) {
            academicNavGraph(navController)
            learningNavGraph(navController)
            projectNavGraph(navController)
            performanceNavGraph(navController)
            careerNavGraph(navController)
        }
        NavigationBar(Modifier.fillMaxWidth()) {
            tabs.forEach { (route, label) ->
                NavigationBarItem(
                    selected = currentRoute == route,
                    onClick = {
                        navController.navigate(route) {
                            popUpTo(PROJECT_ROUTE) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Text(label.take(1)) },
                    label = { Text(label) }
                )
            }
        }
    }
}
