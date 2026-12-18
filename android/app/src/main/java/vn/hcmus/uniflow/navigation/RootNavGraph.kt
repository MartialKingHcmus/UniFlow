package vn.hcmus.uniflow.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
        // Shared chrome only; feature routes and owner packages keep their contracts.
        val fontScale = LocalDensity.current.fontScale
        Surface(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            color = Color(0xFF192020), shape = RoundedCornerShape(28.dp)) {
            Row(Modifier.fillMaxWidth().selectableGroup().padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                tabs.forEach { (route, label, icon) ->
                    val selected = currentRoute == route || currentRoute?.startsWith("$route/") == true
                    val showLabel = selected && fontScale < 1.5f
                    Surface(Modifier.weight(if (showLabel) 1.9f else 1f).clip(RoundedCornerShape(50)),
                        color = if (selected) Color(0xFFFDFEFB) else Color.Transparent, shape = RoundedCornerShape(50)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(selected = selected, role = Role.Tab, onClick = {
                            navController.navigate(route) {
                                popUpTo(PROJECT_ROUTE) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }).padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(icon, contentDescription = if (showLabel) null else label, modifier = Modifier.size(23.dp),
                                tint = if (selected) Color(0xFF192020) else Color(0xFFF4F5F1))
                            if (showLabel) {
                                Spacer(Modifier.width(6.dp))
                                Text(label, color = Color(0xFF192020), style = MaterialTheme.typography.labelMedium, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}
