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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import vn.hcmus.uniflow.feature.project.widget.WidgetTaskTarget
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
import vn.hcmus.uniflow.feature.performance.ui.navigation.performanceNavGraph
import vn.hcmus.uniflow.feature.performance.ui.navigation.PERFORMANCE_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.PROJECT_ROUTE
import vn.hcmus.uniflow.feature.project.ui.navigation.projectNavGraph

@Composable
fun RootNavGraph(
    modifier: Modifier = Modifier, openSettings: () -> Unit = {},
    widgetTask: WidgetTaskTarget? = null, widgetTaskHandled: (WidgetTaskTarget) -> Unit = {},
    projectInvite: String? = null, projectInviteHandled: (String) -> Unit = {}
) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val targetState = rememberUpdatedState(widgetTask)
    val handledState = rememberUpdatedState(widgetTaskHandled)
    val inviteState = rememberUpdatedState(projectInvite)
    val inviteHandledState = rememberUpdatedState(projectInviteHandled)
    LaunchedEffect(widgetTask, projectInvite, currentRoute) {
        if ((widgetTask != null || projectInvite != null) && currentRoute != null && currentRoute != PROJECT_ROUTE) {
            navController.navigate(PROJECT_ROUTE) {
                popUpTo(PROJECT_ROUTE) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val tabs = listOf(
        Triple(ACADEMIC_ROUTE, stringResource(R.string.nav_academic), UniFlowIcons.Calendar), Triple(LEARNING_ROUTE, stringResource(R.string.nav_learning), UniFlowIcons.Book),
        Triple(PROJECT_ROUTE, stringResource(R.string.nav_project), UniFlowIcons.Project), Triple(PERFORMANCE_ROUTE, stringResource(R.string.nav_performance), UniFlowIcons.Chart),
        Triple(CAREER_ROUTE, stringResource(R.string.nav_career), UniFlowIcons.Compass)
    )
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val referenceShell = frostedAppearance
    val lightDock = !referenceShell && dark
    val dockColor = when {
        lightDock -> Color.White
        referenceShell && dark -> Color(0xFF211B23)
        referenceShell -> Color(0xFF171E21)
        else -> Color(0xFF192020)
    }
    val selectedPillColor = if (lightDock) Color.Black else Color(0xFFFDFEFB)
    val selectedInk = if (lightDock) Color.White else Color(0xFF21151D)
    val idleInk = if (lightDock) Color(0xFF25242A) else Color(0xFFF4F5F1)
    val enterDuration = motionMillis(220)
    val exitDuration = motionMillis(140)
    val activity = LocalActivity.current
    val view = LocalView.current
    SideEffect {
        activity?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightNavigationBars = !dark && !referenceShell }
    }
    Column(modifier.fillMaxSize().then(if (referenceShell) {
        Modifier.background(dockColor)
    } else Modifier.windowInsetsPadding(AppWindowInsets.safeDrawing))) {
        // Frosted pages own their title/settings row. Classic retains shared chrome.
        if (!referenceShell) Row(Modifier.fillMaxWidth().heightIn(min = AppSpacing.tabHeight)
            .padding(start = AppSpacing.content, end = AppSpacing.xSmall), verticalAlignment = Alignment.CenterVertically) {
            Text("UniFlow", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            UserAvatarButton(onClick = openSettings)
        }
        AppBackdrop(Modifier.weight(1f), roundedBottom = referenceShell) {
            Box(Modifier.fillMaxSize().then(if (referenceShell) Modifier
                .consumeWindowInsets(AppWindowInsets.bottom)
                .windowInsetsPadding(AppWindowInsets.content) else Modifier)) {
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
                        projectNavGraph(navController, openSettings, targetState, { handledState.value(it) }, inviteState, { inviteHandledState.value(it) })
                        performanceNavGraph(navController)
                        careerNavGraph(navController)
                    }
                }
            }
        }
        // Shared chrome only; feature routes and owner packages keep their contracts.
        val fontScale = LocalDensity.current.fontScale
        Surface(Modifier.fillMaxWidth()
            .padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall),
            color = dockColor,
            shape = RoundedCornerShape(AppSpacing.page)) {
            Row(Modifier.fillMaxWidth().selectableGroup()
                .then(if (referenceShell) Modifier.windowInsetsPadding(AppWindowInsets.dock) else Modifier)
                .padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                tabs.forEach { (route, label, icon) ->
                    val selected = currentRoute == route || currentRoute?.startsWith("$route/") == true
                    val showLabel = selected && fontScale < 1.5f
                    val weight by animateFloatAsState(if (showLabel) 1.9f else 1f, tween(motionMillis(180)), label = "dock-width")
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
                        }).padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(icon, contentDescription = if (showLabel) null else label, modifier = Modifier.size(20.dp),
                                tint = if (selected) selectedInk else idleInk)
                            if (showLabel) {
                                Spacer(Modifier.width(6.dp))
                                Text(label, color = selectedInk, style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
