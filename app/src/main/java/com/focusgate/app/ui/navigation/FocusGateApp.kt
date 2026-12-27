package com.focusgate.app.ui.navigation

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.focusgate.app.R
import com.focusgate.app.system.notification.DeepLinkExtras
import com.focusgate.app.ui.components.bounceClick
import com.focusgate.app.ui.screens.activity.ActivityScreen
import com.focusgate.app.ui.screens.exercise.ExerciseScreen
import com.focusgate.app.ui.screens.gate.DecisionScreen
import com.focusgate.app.ui.screens.gate.FocusGateScreen
import com.focusgate.app.ui.screens.gate.FocusGateViewModel
import com.focusgate.app.ui.screens.ideas.IdeaInboxScreen
import com.focusgate.app.ui.screens.insights.InsightsScreen
import com.focusgate.app.ui.screens.insights.WeeklyReviewScreen
import com.focusgate.app.ui.screens.planning.DailyPlanningScreen
import com.focusgate.app.ui.screens.planning.DailyReviewScreen
import com.focusgate.app.ui.screens.projects.ProjectsScreen
import com.focusgate.app.ui.screens.session.FocusSessionScreen
import com.focusgate.app.ui.screens.session.PostWorkReviewScreen
import com.focusgate.app.ui.screens.settings.SettingsScreen
import com.focusgate.app.ui.screens.today.TodayScreen
import com.focusgate.app.ui.theme.GlassAuroraCyan
import com.focusgate.app.ui.theme.GlassPrimaryBlue
import com.focusgate.app.ui.theme.LiquidGlassAmbientBackdrop
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.liquidGlassRimBrush

object Routes {
    const val TODAY = "today"
    const val EXERCISE = "exercise"
    const val ACTIVITY = "activity"
    const val INSIGHTS = "insights"
    const val SETTINGS = "settings"

    const val GATE_GRAPH = "gate_graph"
    const val GATE_QUESTIONNAIRE = "gate_questionnaire?prefillTitle={prefillTitle}&prefillProjectId={prefillProjectId}"
    const val GATE_DECISION = "gate_decision"

    const val FOCUS_SESSION = "focus_session/{sessionId}?openExtend={openExtend}"
    const val POST_WORK_REVIEW = "post_work_review/{sessionId}?endedEarly={endedEarly}&quickFinish={quickFinish}"

    const val DAILY_PLANNING = "daily_planning"
    const val DAILY_REVIEW = "daily_review"
    const val WEEKLY_REVIEW = "weekly_review"
    const val PROJECTS = "projects"
    const val IDEA_INBOX = "idea_inbox"

    fun gateGraph(prefillTitle: String = "", prefillProjectId: String? = null): String {
        val encodedTitle = Uri.encode(prefillTitle)
        val encodedProject = Uri.encode(prefillProjectId.orEmpty())
        return "gate_questionnaire?prefillTitle=$encodedTitle&prefillProjectId=$encodedProject"
    }

    fun focusSession(sessionId: String, openExtend: Boolean = false): String =
        "focus_session/$sessionId?openExtend=$openExtend"

    fun postWorkReview(
        sessionId: String,
        endedEarly: Boolean = false,
        quickFinish: Boolean = false
    ): String = "post_work_review/$sessionId?endedEarly=$endedEarly&quickFinish=$quickFinish"
}

data class PendingDeepLink(
    val destination: String,
    val sessionId: String? = null,
    val openExtend: Boolean = false,
    val endedEarly: Boolean = false,
    val quickFinish: Boolean = false,
    val nonce: Long = System.nanoTime()
)

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    @DrawableRes val iconRes: Int
)

private val TopLevelTabs = listOf(
    BottomNavTab(Routes.TODAY, R.string.nav_today, R.drawable.ic_nav_today),
    BottomNavTab(Routes.EXERCISE, R.string.nav_exercise, R.drawable.ic_nav_exercise),
    BottomNavTab(Routes.ACTIVITY, R.string.nav_activity, R.drawable.ic_nav_activity),
    BottomNavTab(Routes.INSIGHTS, R.string.nav_insights, R.drawable.ic_nav_insights),
    BottomNavTab(Routes.SETTINGS, R.string.nav_settings, R.drawable.ic_nav_settings)
)

@Composable
fun FocusGateApp(
    pendingDeepLink: PendingDeepLink?,
    onDeepLinkConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val topLevelRoutes = remember { TopLevelTabs.map { it.route }.toSet() }
    val showBottomBar = currentDestination?.route in topLevelRoutes

    LaunchedEffect(pendingDeepLink?.nonce) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        when (link.destination) {
            DeepLinkExtras.DEST_FOCUS_GATE -> {
                navController.navigate(Routes.gateGraph()) { launchSingleTop = true }
            }
            DeepLinkExtras.DEST_IDEA_INBOX -> {
                navController.navigate(Routes.IDEA_INBOX) { launchSingleTop = true }
            }
            DeepLinkExtras.DEST_ACTIVE_SESSION -> {
                val sid = link.sessionId
                if (!sid.isNullOrBlank()) {
                    val currentEntry = navController.currentBackStackEntry
                    val alreadyOnSameSession = currentEntry?.destination?.route == Routes.FOCUS_SESSION &&
                        currentEntry.arguments?.getString("sessionId") == sid
                    if (alreadyOnSameSession && link.openExtend) {
                        currentEntry.savedStateHandle["openExtend"] = true
                    } else {
                        navController.navigate(Routes.focusSession(sid, link.openExtend)) { launchSingleTop = true }
                    }
                }
            }
            DeepLinkExtras.DEST_POST_WORK_REVIEW -> {
                val sid = link.sessionId
                if (!sid.isNullOrBlank()) {
                    navController.navigate(
                        Routes.postWorkReview(sid, link.endedEarly, link.quickFinish)
                    ) { launchSingleTop = true }
                }
            }
            DeepLinkExtras.DEST_EXERCISE -> {
                navController.navigate(Routes.EXERCISE) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
        onDeepLinkConsumed()
    }

    val isLiquidGlass = LocalLiquidGlass.current

    Box(modifier = Modifier.fillMaxSize()) {
        if (isLiquidGlass) {
            LiquidGlassAmbientBackdrop(modifier = Modifier.fillMaxSize())
        }

        Scaffold(
            containerColor = if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    ModernFloatingBottomBar(
                        tabs = TopLevelTabs,
                        isSelected = { route ->
                            currentDestination?.hierarchy?.any { it.route == route } == true
                        },
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 12 } },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 12 } },
            popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 12 } }
        ) {
            composable(
                route = Routes.TODAY,
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(160)) }
            ) {
                TodayScreen(
                    onOpenFocusGate = { title, projectId ->
                        navController.navigate(Routes.gateGraph(title, projectId))
                    },
                    onOpenActiveSession = { sessionId ->
                        navController.navigate(Routes.focusSession(sessionId))
                    },
                    onOpenPostWorkReview = { sessionId ->
                        navController.navigate(Routes.postWorkReview(sessionId))
                    },
                    onOpenDailyPlanning = { navController.navigate(Routes.DAILY_PLANNING) },
                    onOpenDailyReview = { navController.navigate(Routes.DAILY_REVIEW) },
                    onOpenProjects = { navController.navigate(Routes.PROJECTS) },
                    onOpenIdeas = { navController.navigate(Routes.IDEA_INBOX) }
                )
            }

            composable(
                route = Routes.EXERCISE,
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(160)) }
            ) {
                ExerciseScreen()
            }

            composable(
                route = Routes.ACTIVITY,
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(160)) }
            ) {
                ActivityScreen(
                    onOpenFocusGate = { title, projectId ->
                        navController.navigate(Routes.gateGraph(title, projectId))
                    },
                    onOpenSession = { sessionId ->
                        navController.navigate(Routes.focusSession(sessionId))
                    }
                )
            }

            composable(
                route = Routes.INSIGHTS,
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(160)) }
            ) {
                InsightsScreen(
                    onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) }
                )
            }

            composable(
                route = Routes.SETTINGS,
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(160)) }
            ) {
                SettingsScreen(
                    onOpenProjects = { navController.navigate(Routes.PROJECTS) },
                    onOpenIdeas = { navController.navigate(Routes.IDEA_INBOX) }
                )
            }

            navigation(
                route = Routes.GATE_GRAPH,
                startDestination = Routes.GATE_QUESTIONNAIRE
            ) {
                composable(
                    route = Routes.GATE_QUESTIONNAIRE,
                    arguments = listOf(
                        navArgument("prefillTitle") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("prefillProjectId") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { entry ->
                    val parentEntry = remember(entry) {
                        navController.getBackStackEntry(Routes.GATE_GRAPH)
                    }
                    val gateViewModel: FocusGateViewModel = hiltViewModel(parentEntry)
                    val prefillTitle = entry.arguments?.getString("prefillTitle").orEmpty()
                    val prefillProjectId = entry.arguments?.getString("prefillProjectId")
                    LaunchedEffect(prefillTitle, prefillProjectId) {
                        gateViewModel.applyPrefillOnce(prefillTitle, prefillProjectId)
                    }
                    FocusGateScreen(
                        viewModel = gateViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onProceedToDecision = {
                            navController.navigate(Routes.GATE_DECISION) { launchSingleTop = true }
                        }
                    )
                }

                composable(Routes.GATE_DECISION) { entry ->
                    val parentEntry = remember(entry) {
                        navController.getBackStackEntry(Routes.GATE_GRAPH)
                    }
                    val gateViewModel: FocusGateViewModel = hiltViewModel(parentEntry)
                    DecisionScreen(
                        viewModel = gateViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onSessionStarted = { sessionId ->
                            navController.navigate(Routes.focusSession(sessionId)) {
                                popUpTo(Routes.GATE_GRAPH) { inclusive = true }
                            }
                        },
                        onOpenActiveSession = { sessionId ->
                            navController.navigate(Routes.focusSession(sessionId)) {
                                popUpTo(Routes.GATE_GRAPH) { inclusive = true }
                            }
                        },
                        onDecisionRecorded = {
                            navController.popBackStack(Routes.GATE_GRAPH, inclusive = true)
                        }
                    )
                }
            }

            composable(
                route = Routes.FOCUS_SESSION,
                arguments = listOf(
                    navArgument("sessionId") { type = NavType.StringType },
                    navArgument("openExtend") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) {
                FocusSessionScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToReview = { sessionId, endedEarly ->
                        navController.navigate(Routes.postWorkReview(sessionId, endedEarly)) {
                            popUpTo(Routes.FOCUS_SESSION) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Routes.POST_WORK_REVIEW,
                arguments = listOf(
                    navArgument("sessionId") { type = NavType.StringType },
                    navArgument("endedEarly") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                    navArgument("quickFinish") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) {
                PostWorkReviewScreen(
                    onSaved = {
                        navController.navigate(Routes.TODAY) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.DAILY_PLANNING) {
                DailyPlanningScreen(onNavigateBack = { navController.popBackStack() })
            }

            composable(Routes.DAILY_REVIEW) {
                DailyReviewScreen(onNavigateBack = { navController.popBackStack() })
            }

            composable(Routes.WEEKLY_REVIEW) {
                WeeklyReviewScreen(onNavigateBack = { navController.popBackStack() })
            }

            composable(Routes.PROJECTS) {
                ProjectsScreen(onNavigateBack = { navController.popBackStack() })
            }

            composable(Routes.IDEA_INBOX) {
                IdeaInboxScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSendToFocusGate = { title ->
                        navController.navigate(Routes.gateGraph(title, null))
                    }
                )
            }
        }
        }
    }
}

/**
 * Sleek floating-style modern bottom bar with soft shadow, tinted active capsule, and spring taps.
 * Upgrades into a translucent Liquid Glass capsule dock with prismatic rim & gradient active pill.
 */
@Composable
private fun ModernFloatingBottomBar(
    tabs: List<BottomNavTab>,
    isSelected: (String) -> Boolean,
    onSelect: (String) -> Unit
) {
    val isLiquidGlass = LocalLiquidGlass.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        val barShape = RoundedCornerShape(28.dp)
        val dockModifier = if (isLiquidGlass) {
            Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = barShape,
                    ambientColor = GlassAuroraCyan.copy(alpha = 0.24f),
                    spotColor = GlassPrimaryBlue.copy(alpha = 0.22f)
                )
                .clip(barShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.86f),
                            Color(0xFFF0F8FF).copy(alpha = 0.72f)
                        )
                    )
                )
                .border(1.3.dp, liquidGlassRimBrush(), barShape)
        } else {
            Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = barShape,
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.10f)
                )
                .clip(barShape)
                .background(MaterialTheme.colorScheme.surface)
        }

        Box(modifier = dockModifier) {
            if (isLiquidGlass) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White, Color.Transparent)
                            )
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = isSelected(tab.route)
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navIconPop"
                    )
                    val tint by animateColorAsState(
                        targetValue = when {
                            selected && isLiquidGlass -> Color.White
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(180),
                        label = "navTint"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent,
                        animationSpec = tween(200),
                        label = "navBg"
                    )
                    val pillShape = RoundedCornerShape(20.dp)
                    val activePillMod = if (selected && isLiquidGlass) {
                        Modifier
                            .shadow(
                                elevation = 8.dp,
                                shape = pillShape,
                                ambientColor = GlassPrimaryBlue.copy(alpha = 0.35f),
                                spotColor = GlassAuroraCyan.copy(alpha = 0.35f)
                            )
                            .clip(pillShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(GlassPrimaryBlue, Color(0xFF06B6D4))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.55f), pillShape)
                    } else {
                        Modifier
                            .clip(pillShape)
                            .background(pillBg)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(activePillMod)
                            .bounceClick(scaleDown = 0.93f) { onSelect(tab.route) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = tab.iconRes),
                            contentDescription = stringResource(tab.labelRes),
                            tint = tint,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
