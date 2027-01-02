package vn.hcmus.uniflow.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import vn.hcmus.uniflow.core.designsystem.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import vn.hcmus.uniflow.feature.academic.ui.navigation.ACADEMIC_ROUTE
import vn.hcmus.uniflow.feature.academic.ui.navigation.academicNavGraph
import vn.hcmus.uniflow.feature.career.ui.navigation.careerNavGraph
import vn.hcmus.uniflow.feature.career.ui.navigation.CAREER_ROUTE
import vn.hcmus.uniflow.feature.learning.ui.navigation.learningNavGraph
import vn.hcmus.uniflow.feature.learning.ui.navigation.LEARNING_ROUTE
import vn.hcmus.uniflow.feature.learning.ui.navigation.MANUAL_PRACTICE_ROUTE
import vn.hcmus.uniflow.feature.performance.ui.navigation.performanceNavGraph
import vn.hcmus.uniflow.feature.performance.ui.navigation.PERFORMANCE_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.PROJECT_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.projectNavGraph

@Composable
fun RootNavGraph(modifier: Modifier = Modifier, openSettings: () -> Unit = {}) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    // Practice owns an in-memory draft/attempt and confirms exit with its back handler.
    // The shared dock would bypass that handler (including reselecting Learning).
    val showDock = currentRoute != MANUAL_PRACTICE_ROUTE
    val tabs = listOf(
        Triple(ACADEMIC_ROUTE, stringResource(R.string.nav_academic), UniFlowIcons.Calendar), Triple(LEARNING_ROUTE, stringResource(R.string.nav_learning), UniFlowIcons.Book),
        Triple(PROJECT_ROUTE, stringResource(R.string.nav_project), UniFlowIcons.Project), Triple(PERFORMANCE_ROUTE, stringResource(R.string.nav_performance), UniFlowIcons.Chart),
        Triple(CAREER_ROUTE, stringResource(R.string.nav_career), UniFlowIcons.Compass)
    )
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val referenceShell = frostedAppearance
    val darkFrosted = referenceShell && dark
    val enterDuration = motionMillis(220)
    val exitDuration = motionMillis(140)
    val activity = LocalActivity.current
    val view = LocalView.current
    SideEffect {
        activity?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightNavigationBars = !dark && (!referenceShell || !showDock) }
    }
    Column(modifier.fillMaxSize().then(if (referenceShell) {
        Modifier.background(if (darkFrosted) MaterialTheme.colorScheme.background else Color(0xFF171E21))
    } else Modifier.windowInsetsPadding(AppWindowInsets.safeDrawing))) {
        // Frosted pages own their title/settings row. Classic retains shared chrome.
        if (!referenceShell) Row(Modifier.fillMaxWidth().heightIn(min = AppSpacing.tabHeight)
            .padding(start = AppSpacing.content, end = AppSpacing.xSmall), verticalAlignment = Alignment.CenterVertically) {
            Text("UniFlow", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            UserAvatarButton(onClick = openSettings)
        }
        AppBackdrop(Modifier.weight(1f), roundedBottom = referenceShell && showDock) {
            Box(Modifier.fillMaxSize().then(when {
                referenceShell && showDock -> Modifier
                    .consumeWindowInsets(AppWindowInsets.bottom)
                    .windowInsetsPadding(AppWindowInsets.content)
                referenceShell -> Modifier.windowInsetsPadding(AppWindowInsets.safeDrawing)
                else -> Modifier
            })) {
                CompositionLocalProvider(LocalOpenAppSettings provides if (referenceShell) openSettings else null) {
                    NavHost(
                        navController = navController, startDestination = PROJECT_ROUTE, modifier = Modifier.fillMaxSize(),
                        enterTransition = { fadeIn(tween(enterDuration)) + slideInHorizontally(tween(enterDuration)) { it / 40 } },
                        exitTransition = { fadeOut(tween(exitDuration)) },
                        popEnterTransition = { fadeIn(tween(enterDuration)) + slideInHorizontally(tween(enterDuration)) { -it / 40 } },
                        popExitTransition = { fadeOut(tween(exitDuration)) }
                    ) {
                        academicNavGraph(navController)
                        learningNavGraph(navController)
                        projectNavGraph(navController, openSettings)
                        performanceNavGraph(navController)
                        careerNavGraph(navController)
                    }
                }
            }
        }
        if (!showDock) return@Column
        // Shared chrome only; feature routes and owner packages keep their contracts.
        val fontScale = LocalDensity.current.fontScale
        val dockShape = RoundedCornerShape(AppSpacing.page)
        val dockGlow = Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                MaterialTheme.colorScheme.background
            )
        )
        Surface(Modifier.fillMaxWidth()
            .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small)
            .then(if (darkFrosted) Modifier.background(dockGlow, dockShape) else Modifier),
            color = if (darkFrosted) Color.Transparent else if (referenceShell) Color(0xFF171E21) else Color(0xFF192020),
            shape = dockShape) {
            Row(Modifier.fillMaxWidth().selectableGroup()
                .then(if (referenceShell) Modifier.windowInsetsPadding(AppWindowInsets.dock) else Modifier)
                .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                tabs.forEach { (route, label, icon) ->
                    val selected = currentRoute == route || currentRoute?.startsWith("$route/") == true
                    val showLabel = selected && fontScale < 1.5f
                    val weight by animateFloatAsState(if (showLabel) 1.9f else 1f, tween(motionMillis(180)), label = "dock-width")
                    val selectedPillColor = if (darkFrosted) Color.White else Color(0xFFFDFEFB)
                    val pill by animateColorAsState(if (selected) selectedPillColor else Color.Transparent, tween(motionMillis(180)), label = "dock-color")
                    val pillShape = RoundedCornerShape(50)
                    Surface(
                        Modifier.weight(weight).clip(pillShape),
                        color = pill,
                        shape = pillShape
                    ) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("nav-$route").selectable(selected = selected, role = Role.Tab, onClick = {
                            navController.navigate(route) {
                                popUpTo(PROJECT_ROUTE) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }).padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(icon, contentDescription = if (showLabel) null else label, modifier = Modifier.size(23.dp),
                                tint = if (selected) Color(0xFF21151D) else Color(0xFFF4F5F1))
                            if (showLabel) {
                                Spacer(Modifier.width(6.dp))
                                Text(label, color = Color(0xFF21151D), style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
