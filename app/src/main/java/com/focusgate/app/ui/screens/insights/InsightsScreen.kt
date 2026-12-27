package com.focusgate.app.ui.screens.insights

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.domain.model.AnalyticsRange
import com.focusgate.app.domain.model.CategoryDuration
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.TimeBudgetBucketStatus
import com.focusgate.app.ui.components.CategoryTag
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.IllustratedEmptyState
import com.focusgate.app.ui.components.KeyValueRow
import com.focusgate.app.ui.components.LiquidProgressBar
import com.focusgate.app.ui.components.MetricTile
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.components.SelectableOptionChip
import com.focusgate.app.ui.components.StaggeredFadeSlideIn
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.indicatorColor
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.CatAssetBuilding
import com.focusgate.app.ui.theme.CatCashFlow
import com.focusgate.app.ui.theme.CatExploration
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber

@Composable
fun InsightsScreen(
    onOpenWeeklyReview: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analytics = state.analytics
    val budget = state.timeBudget
    val notEnoughShort = stringResource(R.string.insights_not_enough_short)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.insights_title),
                actionLabel = stringResource(R.string.insights_open_weekly_review),
                onActionClick = onOpenWeeklyReview
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnalyticsRange.entries.forEach { range ->
                    val (labelRes, icon) = when (range) {
                        AnalyticsRange.DAY -> R.string.insights_range_day to Icons.Outlined.Today
                        AnalyticsRange.WEEK -> R.string.insights_range_week to Icons.Outlined.DateRange
                        AnalyticsRange.MONTH -> R.string.insights_range_month to Icons.Outlined.CalendarMonth
                    }
                    SelectableOptionChip(
                        label = stringResource(labelRes),
                        selected = state.range == range,
                        leadingIcon = icon,
                        onClick = { viewModel.selectRange(range) }
                    )
                }
            }
        }

        if (analytics == null || !analytics.hasSufficientWorkData) {
            item {
                IllustratedEmptyState(
                    illustrationRes = R.drawable.art_insights,
                    message = stringResource(R.string.insights_insufficient_data)
                )
            }
            return@LazyColumn
        }

        item {
            StaggeredFadeSlideIn {
                val revPerHourParts = buildList {
                    analytics.revenuePerWorkingHourVnd?.let {
                        add("${Formatters.formatCurrency(it, CurrencyCode.VND)}/h")
                    }
                    analytics.revenuePerWorkingHourUsd?.let {
                        add("${Formatters.formatCurrency(it, CurrencyCode.USD)}/h")
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            icon = Icons.Outlined.Timer,
                            iconTint = AccentBlue,
                            label = stringResource(R.string.daily_review_work_time),
                            value = Formatters.formatDurationCompact(analytics.totalWorkSeconds),
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            icon = Icons.Outlined.CheckCircle,
                            iconTint = SuccessGreen,
                            label = stringResource(R.string.metric_outcome_completion),
                            value = analytics.outcomeCompletionRate?.let { Formatters.formatPercent(it) } ?: notEnoughShort,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            icon = Icons.Outlined.StarOutline,
                            iconTint = CatAssetBuilding,
                            label = stringResource(R.string.metric_high_value_ratio),
                            value = analytics.highValueWorkRatio?.let { Formatters.formatPercent(it) } ?: notEnoughShort,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            icon = Icons.Outlined.Payments,
                            iconTint = SuccessGreen,
                            label = stringResource(R.string.metric_rev_per_hour),
                            value = if (revPerHourParts.isEmpty()) notEnoughShort else revPerHourParts.joinToString(" • "),
                            valueColor = if (revPerHourParts.isNotEmpty()) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            ModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                    KeyValueRow(
                        label = stringResource(R.string.metric_actual_vs_planned),
                        value = analytics.actualToPlannedRatio?.let { Formatters.formatPercent(it) } ?: notEnoughShort
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.metric_cash_flow_share),
                        value = Formatters.formatPercent(analytics.cashFlowRatio)
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.metric_asset_share),
                        value = Formatters.formatPercent(analytics.assetBuildingRatio)
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.metric_exploration_share),
                        value = Formatters.formatPercent(analytics.explorationRatio)
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.metric_task_switches),
                        value = analytics.taskSwitchCount.toString()
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.metric_eliminated),
                        value = analytics.eliminatedTaskCount.toString()
                    )
                }
            }
        }

        if (budget != null) {
            item {
                ModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.insights_section_time_budget),
                            leadingIcon = Icons.Outlined.PieChart
                        )
                        if (budget.isExplorationOverLimit) {
                            FlatNoticeBanner(
                                text = stringResource(R.string.today_exploration_over_budget),
                                accentColor = WarningAmber,
                                icon = Icons.Outlined.WarningAmber
                            )
                        }
                        BudgetProgressRow(
                            label = stringResource(R.string.insights_budget_cash_flow, budget.cashFlow.targetPercent),
                            bucket = budget.cashFlow,
                            barColor = CatCashFlow
                        )
                        BudgetProgressRow(
                            label = stringResource(R.string.insights_budget_growth_asset, budget.growthAndAsset.targetPercent),
                            bucket = budget.growthAndAsset,
                            barColor = CatAssetBuilding
                        )
                        BudgetProgressRow(
                            label = stringResource(R.string.insights_budget_exploration, budget.exploration.targetPercent),
                            bucket = budget.exploration,
                            barColor = if (budget.isExplorationOverLimit) WarningAmber else CatExploration
                        )
                        if (budget.excludedPersonalSeconds > 0L) {
                            Text(
                                text = stringResource(
                                    R.string.insights_time_budget_personal_note,
                                    Formatters.formatDurationCompact(budget.excludedPersonalSeconds)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            ModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = stringResource(R.string.insights_section_time_by_category),
                        leadingIcon = Icons.Outlined.Category
                    )
                    val nonZero = analytics.categoryDurations.filter { it.seconds > 0L }
                    val workSegments = nonZero.filter { it.category.isWorkCategory }
                    if (workSegments.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CategoryBreakdownDonutChart(
                                segments = workSegments,
                                totalLabel = Formatters.formatDurationCompact(analytics.totalWorkSeconds)
                            )
                        }
                    }
                    nonZero.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryTag(category = item.category)
                                Text(
                                    text = if (item.category.isWorkCategory) {
                                        "${Formatters.formatDurationCompact(item.seconds)} (${Formatters.formatPercent(item.shareOfWorkTime)})"
                                    } else {
                                        Formatters.formatDurationCompact(item.seconds)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (item.category.isWorkCategory) {
                                LiquidProgressBar(
                                    progress = item.shareOfWorkTime.coerceIn(0f, 1f),
                                    color = item.category.indicatorColor(),
                                    height = 9.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            ModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.insights_section_income),
                        leadingIcon = Icons.Outlined.AutoGraph
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    KeyValueRow(
                        label = stringResource(R.string.insights_income_confirmed),
                        value = Formatters.formatConfirmedIncome(analytics.income, "—"),
                        valueColor = if (analytics.income.hasAnyConfirmed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.insights_income_received),
                        value = Formatters.formatReceivedIncome(analytics.income, "—")
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.insights_income_pending),
                        value = Formatters.formatPendingIncome(analytics.income, "—")
                    )
                    SubtleDivider()
                    KeyValueRow(
                        label = stringResource(R.string.insights_income_projected),
                        value = Formatters.formatProjectedIncome(analytics.income, "—")
                    )
                }
            }
        }

        if (analytics.projectBreakdown.isNotEmpty()) {
            item {
                ModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.insights_section_projects),
                            leadingIcon = Icons.Outlined.Folder
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        analytics.projectBreakdown.forEachIndexed { idx, proj ->
                            val incomeText = Formatters.formatConfirmedIncome(proj.income, "")
                            val valueSummary = buildString {
                                append(Formatters.formatDurationCompact(proj.totalWorkSeconds))
                                if (incomeText.isNotEmpty()) {
                                    append(" • ")
                                    append(incomeText)
                                }
                            }
                            KeyValueRow(
                                label = proj.projectName,
                                value = valueSummary,
                                leadingIcon = Icons.Outlined.Folder,
                                iconTint = Color(proj.colorHex)
                            )
                            if (idx < analytics.projectBreakdown.lastIndex) {
                                SubtleDivider()
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun BudgetProgressRow(
    label: String,
    bucket: TimeBudgetBucketStatus,
    barColor: Color
) {
    val fraction = if (bucket.targetSeconds > 0L) {
        (bucket.actualSeconds.toFloat() / bucket.targetSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    R.string.insights_budget_used_remaining,
                    Formatters.formatDurationCompact(bucket.actualSeconds),
                    Formatters.formatDurationCompact(bucket.remainingSeconds)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (bucket.isOverBudget) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LiquidProgressBar(
            progress = fraction,
            color = barColor,
            height = 9.dp
        )
    }
}

/**
 * Animated 3D Liquid Glass Multi-Segment Donut Breakdown Chart for category time distribution.
 */
@Composable
private fun CategoryBreakdownDonutChart(
    segments: List<CategoryDuration>,
    totalLabel: String
) {
    var launched by remember { mutableStateOf(false) }
    LaunchedEffect(segments) { launched = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (launched) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val centerTop = if (isDark) Color(0xFF1A2234) else Color.White.copy(alpha = 0.94f)
    val centerBottom = if (isDark) Color(0xFF101624) else Color(0xFFEEF5FF)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)

    Box(
        modifier = Modifier.size(176.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val arcR = (this.size.minDimension - stroke) / 2f - 4.dp.toPx()
            val topLeft = Offset(center.x - arcR, center.y - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)

            drawCircle(
                color = trackColor,
                radius = arcR,
                center = center,
                style = Stroke(width = stroke)
            )

            var currentAngle = -90f
            val gapDeg = if (segments.size > 1) 4f else 0f
            segments.forEach { seg ->
                val rawSweep = (seg.shareOfWorkTime.coerceIn(0f, 1f) * 360f) * sweepProgress
                val drawSweep = (rawSweep - gapDeg).coerceAtLeast(if (rawSweep > 1f) 3f else 0f)
                val segColor = seg.category.indicatorColor()
                if (drawSweep > 0f) {
                    drawArc(
                        color = segColor.copy(alpha = 0.24f),
                        startAngle = currentAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke + 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = segColor,
                        startAngle = currentAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.42f),
                        startAngle = currentAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                currentAngle += rawSweep
            }

            val innerR = arcR - stroke * 0.62f
            drawCircle(
                brush = Brush.verticalGradient(listOf(centerTop, centerBottom)),
                radius = innerR,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.16f else 0.90f),
                radius = innerR,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = totalLabel,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.daily_review_work_time),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
