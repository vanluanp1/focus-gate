package com.focusgate.app.ui.screens.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.ThemeMode
import com.focusgate.app.ui.components.ArtThumbBadge
import com.focusgate.app.ui.components.CategoryTag
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.LivingFocusGateEmblem
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.components.StaggeredFadeSlideIn
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.artRes
import com.focusgate.app.ui.components.bounceClick
import com.focusgate.app.ui.components.indicatorColor
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.CatAssetBuilding
import com.focusgate.app.ui.theme.GlassAuroraCyan
import com.focusgate.app.ui.theme.GlassHeroEnd
import com.focusgate.app.ui.theme.GlassHeroMid
import com.focusgate.app.ui.theme.GlassHeroStart
import com.focusgate.app.ui.theme.GlassPrimaryBlue
import com.focusgate.app.ui.theme.HeroInkBottom
import com.focusgate.app.ui.theme.HeroInkTop
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber
import com.focusgate.app.ui.theme.liquidGlassRimBrush
import java.util.Locale

@Composable
fun TodayScreen(
    onOpenFocusGate: (prefillTitle: String, prefillProjectId: String?) -> Unit,
    onOpenActiveSession: (sessionId: String) -> Unit,
    onOpenPostWorkReview: (sessionId: String) -> Unit,
    onOpenDailyPlanning: () -> Unit,
    onOpenDailyReview: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenIdeas: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isLiquidGlass = LocalLiquidGlass.current

    val dateHeader = remember(Locale.getDefault(), state.dateKey) {
        Formatters.formatTodayHeader(Locale.getDefault())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Airy Minimal Top Header with Brand Emblem & Quick Theme Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.art_app_logo),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = if (isLiquidGlass) 10.dp else 6.dp,
                                shape = RoundedCornerShape(13.dp),
                                ambientColor = GlassPrimaryBlue.copy(alpha = 0.28f),
                                spotColor = GlassAuroraCyan.copy(alpha = 0.34f)
                            )
                            .clip(RoundedCornerShape(13.dp))
                            .border(1.1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(13.dp))
                    )
                    Column {
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderCircleButton(
                        icon = when (state.themeMode) {
                            ThemeMode.LIQUID_GLASS -> Icons.Outlined.AutoAwesome
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                            ThemeMode.SYSTEM -> Icons.Outlined.AutoAwesome
                        },
                        contentDescription = stringResource(R.string.today_switch_theme),
                        tint = if (isLiquidGlass) GlassPrimaryBlue else MaterialTheme.colorScheme.onSurface,
                        onClick = viewModel::cycleQuickTheme
                    )
                    HeaderCircleButton(
                        icon = Icons.Outlined.EditCalendar,
                        contentDescription = stringResource(R.string.today_plan_day),
                        onClick = onOpenDailyPlanning
                    )
                    HeaderCircleButton(
                        icon = Icons.Outlined.NightlightRound,
                        contentDescription = stringResource(R.string.today_daily_review),
                        onClick = onOpenDailyReview
                    )
                }
            }
        }

        // 2. Active Session Pill Card (if active)
        if (state.activeSession != null) {
            item {
                val active = state.activeSession!!
                val statusText = if (active.status == SessionStatus.PAUSED) {
                    stringResource(R.string.status_paused)
                } else {
                    Formatters.formatCountdown(state.activeRemainingSeconds)
                }
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = AccentBlue,
                    cornerRadius = 20.dp,
                    onClick = { onOpenActiveSession(active.id) }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.today_active_session_banner),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = state.activeTask?.title ?: "",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { state.activeProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        } else if (state.awaitingReviewSession != null) {
            item {
                val awaiting = state.awaitingReviewSession!!
                FlatNoticeBanner(
                    text = "${stringResource(R.string.today_pending_review_banner)}: ${state.awaitingReviewTask?.title ?: ""}",
                    accentColor = WarningAmber,
                    icon = Icons.Outlined.RateReview,
                    actionLabel = stringResource(R.string.today_open_review),
                    onActionClick = { onOpenPostWorkReview(awaiting.id) }
                )
            }
        }

        if (state.isExplorationOverBudget) {
            item {
                FlatNoticeBanner(
                    text = stringResource(R.string.today_exploration_over_budget),
                    accentColor = WarningAmber,
                    icon = Icons.Outlined.WarningAmber
                )
            }
        }

        // 3. Signature Focus Gate Hero Card — transforms into bright prismatic Liquid Glass Prism in Liquid Glass mode
        item {
            StaggeredFadeSlideIn(delayMillis = 30) {
                val heroShape = RoundedCornerShape(28.dp)
                val heroBrush = if (isLiquidGlass) {
                    Brush.linearGradient(
                        colors = listOf(GlassHeroStart, GlassHeroMid, GlassHeroEnd)
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(HeroInkTop, HeroInkBottom)
                    )
                }
                val heroBorderMod = if (isLiquidGlass) {
                    Modifier.border(1.5.dp, Color.White.copy(alpha = 0.65f), heroShape)
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (isLiquidGlass) 20.dp else 16.dp,
                            shape = heroShape,
                            ambientColor = if (isLiquidGlass) GlassAuroraCyan.copy(alpha = 0.35f) else HeroInkTop.copy(alpha = 0.22f),
                            spotColor = if (isLiquidGlass) GlassPrimaryBlue.copy(alpha = 0.35f) else HeroInkTop.copy(alpha = 0.25f)
                        )
                        .clip(heroShape)
                        .background(heroBrush)
                        .then(heroBorderMod)
                        .bounceClick(scaleDown = 0.98f) { onOpenFocusGate("", null) }
                ) {
                    // Glossy Liquid Glass top specular reflection veil
                    if (isLiquidGlass) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.06f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.today_cta_heading),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = stringResource(R.string.today_cta_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLiquidGlass) Color.White.copy(alpha = 0.92f) else Color(0xFFCBD5E1)
                                )
                            }
                            LivingFocusGateEmblem(size = 96.dp)
                        }

                        // Crisp white pill CTA with vibrant accent icon
                        Surface(
                            shape = CircleShape,
                            color = if (isLiquidGlass) Color.White.copy(alpha = 0.94f) else Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isLiquidGlass) GlassPrimaryBlue else AccentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.today_start_new_task_cta),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isLiquidGlass) GlassHeroStart else HeroInkTop
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = if (isLiquidGlass) GlassPrimaryBlue else AccentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Unified Borderless Today Snapshot Card (Focused Time | Confirmed Income)
        item {
            StaggeredFadeSlideIn(delayMillis = 90) {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArtThumbBadge(
                                artRes = R.drawable.art_necessity,
                                glowColor = AccentBlue,
                                size = 44.dp,
                                cornerRadius = 14.dp
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.today_metric_focus_time),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = Formatters.formatDurationCompact(state.todayFocusSeconds),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(1.dp)
                                .height(36.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArtThumbBadge(
                                artRes = R.drawable.art_cashflow,
                                glowColor = SuccessGreen,
                                size = 44.dp,
                                cornerRadius = 14.dp
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.today_metric_income),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = Formatters.formatConfirmedIncome(
                                        summary = state.todayIncome,
                                        emptyFallback = stringResource(R.string.today_metric_no_income)
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (state.todayIncome.hasAnyConfirmed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Today's Focus & 3 Key Outcomes Card
        item {
            StaggeredFadeSlideIn(delayMillis = 150) {
                val goal = state.dailyGoal
                val outcomes = remember(goal) {
                    if (goal == null) emptyList() else listOf(
                        Triple(0, goal.outcomeOne, goal.outcomeOneDone),
                        Triple(1, goal.outcomeTwo, goal.outcomeTwoDone),
                        Triple(2, goal.outcomeThree, goal.outcomeThreeDone)
                    ).filter { it.second.isNotBlank() }
                }

                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.today_focus_goal_label),
                            leadingIcon = Icons.Outlined.TrackChanges,
                            actionLabel = stringResource(
                                if (goal == null || goal.mainFocusGoal.isBlank()) R.string.today_plan_day
                                else R.string.today_edit_plan
                            ),
                            onActionClick = onOpenDailyPlanning
                        )

                        if (goal == null || (goal.mainFocusGoal.isBlank() && outcomes.isEmpty())) {
                            Text(
                                text = stringResource(R.string.today_no_goal_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            if (goal.mainFocusGoal.isNotBlank()) {
                                Text(
                                    text = goal.mainFocusGoal,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (outcomes.isNotEmpty()) {
                                val doneCount = outcomes.count { it.third }
                                Surface(
                                    shape = CircleShape,
                                    color = (if (doneCount == outcomes.size) SuccessGreen else AccentBlue).copy(alpha = 0.10f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.today_outcomes_progress, doneCount, outcomes.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (doneCount == outcomes.size) SuccessGreen else AccentBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                SubtleDivider()
                                Column {
                                    outcomes.forEach { (idx, text, done) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewModel.toggleOutcomeDone(idx) }
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (done) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Clean Two-Pill Workspace Shortcuts (Projects & Idea Inbox)
        item {
            StaggeredFadeSlideIn(delayMillis = 200) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickWorkspacePill(
                        artRes = R.drawable.art_asset,
                        glowColor = CatAssetBuilding,
                        title = stringResource(R.string.today_quick_access_projects),
                        subtitle = stringResource(R.string.projects_count_subtitle, state.activeProjectsCount),
                        onClick = onOpenProjects,
                        modifier = Modifier.weight(1f)
                    )
                    QuickWorkspacePill(
                        artRes = R.drawable.art_ideas,
                        glowColor = WarningAmber,
                        title = stringResource(R.string.today_quick_access_ideas),
                        subtitle = stringResource(R.string.ideas_count_subtitle, state.savedIdeasCount),
                        onClick = onOpenIdeas,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 7. Recent Tasks for 1-Tap Re-Entry
        if (state.recentTasks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.today_recent_tasks),
                    leadingIcon = Icons.Outlined.History
                )
            }

            items(state.recentTasks, key = { it.id }) { task ->
                val project = task.projectId?.let { state.projectsById[it] }
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    onClick = { onOpenFocusGate(task.title, task.projectId) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ArtThumbBadge(
                            artRes = task.category.artRes(),
                            glowColor = task.category.indicatorColor(),
                            size = 44.dp,
                            cornerRadius = 14.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryTag(category = task.category)
                                if (project != null) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val isLiquidGlass = LocalLiquidGlass.current
    val glassMod = if (isLiquidGlass) {
        Modifier
            .size(42.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = GlassAuroraCyan.copy(alpha = 0.22f),
                spotColor = GlassPrimaryBlue.copy(alpha = 0.16f)
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.78f))
            .border(1.2.dp, liquidGlassRimBrush(), CircleShape)
            .bounceClick(scaleDown = 0.92f, onClick = onClick)
    } else {
        Modifier
            .size(42.dp)
            .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.06f))
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .bounceClick(scaleDown = 0.92f, onClick = onClick)
    }

    Box(
        modifier = glassMod,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun QuickWorkspacePill(
    @androidx.annotation.DrawableRes artRes: Int,
    glowColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModernCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ArtThumbBadge(artRes = artRes, glowColor = glowColor, size = 42.dp, cornerRadius = 13.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
