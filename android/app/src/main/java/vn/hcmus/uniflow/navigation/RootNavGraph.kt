package vn.hcmus.uniflow.navigation

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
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
fun RootNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Triple(ACADEMIC_ROUTE, stringResource(R.string.nav_academic), UniFlowIcons.Calendar), Triple(LEARNING_ROUTE, stringResource(R.string.nav_learning), UniFlowIcons.Book),
        Triple(PROJECT_ROUTE, stringResource(R.string.nav_project), UniFlowIcons.Project), Triple(PERFORMANCE_ROUTE, stringResource(R.string.nav_performance), UniFlowIcons.Chart),
        Triple(CAREER_ROUTE, stringResource(R.string.nav_career), UniFlowIcons.Compass)
    )
    Column(modifier.fillMaxSize()) {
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
        NavigationBar(Modifier.fillMaxWidth().height(64.dp), windowInsets = WindowInsets(0, 0, 0, 0), containerColor = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 0.dp) {
            tabs.forEach { (route, label, icon) ->
                NavigationBarItem(
                    selected = currentRoute == route || currentRoute?.startsWith("$route/") == true,
                    onClick = {
                        navController.navigate(route) {
                            popUpTo(PROJECT_ROUTE) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp)) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary, indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant, unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}
