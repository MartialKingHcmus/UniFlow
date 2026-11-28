package vn.hcmus.uniflow.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import vn.hcmus.uniflow.feature.academic.ui.navigation.academicNavGraph
import vn.hcmus.uniflow.feature.collaboration.ui.navigation.collaborationNavGraph
import vn.hcmus.uniflow.feature.learning.ui.navigation.learningNavGraph
import vn.hcmus.uniflow.feature.performance.ui.navigation.performanceNavGraph
import vn.hcmus.uniflow.feature.progress.ui.navigation.progressNavGraph
import vn.hcmus.uniflow.feature.project.ui.navigation.PROJECT_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.projectNavGraph
import vn.hcmus.uniflow.feature.support.ui.navigation.supportNavGraph

@Composable
fun RootNavGraph() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = PROJECT_ROUTE
    ) {
        academicNavGraph(navController)
        learningNavGraph(navController)
        projectNavGraph(navController)
        collaborationNavGraph(navController)
        performanceNavGraph(navController)
        progressNavGraph(navController)
        supportNavGraph(navController)
    }
}
