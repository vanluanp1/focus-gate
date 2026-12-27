package com.focusgate.app.ui.screens.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.KeyValueRow
import com.focusgate.app.ui.components.MetricTile
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.SuccessGreen

import com.focusgate.app.ui.theme.screenScaffoldBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyReviewScreen(
    onNavigateBack: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val form by viewModel.weeklyForm.collectAsStateWithLifecycle()
    val weekly = state.weeklySummary

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.weekly_review_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scaffoldBg
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (weekly != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            icon = Icons.Outlined.Timer,
                            iconTint = AccentBlue,
                            label = stringResource(R.string.daily_review_work_time),
                            value = Formatters.formatDurationCompact(weekly.analytics.totalWorkSeconds),
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            icon = Icons.Outlined.Payments,
                            iconTint = SuccessGreen,
                            label = stringResource(R.string.insights_income_confirmed),
                            value = Formatters.formatConfirmedIncome(weekly.analytics.income, "—"),
                            valueColor = if (weekly.analytics.income.hasAnyConfirmed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            KeyValueRow(
                                label = stringResource(R.string.weekly_top_value_project),
                                value = weekly.topValueProject?.projectName ?: "—"
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.weekly_most_time_project),
                                value = weekly.mostTimeConsumingProject?.let {
                                    "${it.projectName} (${Formatters.formatDurationCompact(it.totalWorkSeconds)})"
                                } ?: "—"
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.weekly_exploration_vs_execution),
                                value = weekly.explorationToExecutionRatio?.let { Formatters.formatPercent(it) } ?: "—"
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.weekly_goals_progress),
                                value = if (weekly.totalGoalsCount > 0) {
                                    "${weekly.achievedGoalsCount} / ${weekly.totalGoalsCount}"
                                } else "—"
                            )
                        }
                    }
                }

                if (weekly.frequentlyUnmetTasks.isNotEmpty()) {
                    item {
                        ModernCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SectionHeader(
                                    title = stringResource(R.string.weekly_unmet_tasks),
                                    leadingIcon = Icons.Outlined.WarningAmber
                                )
                                weekly.frequentlyUnmetTasks.forEach { alert ->
                                    Text(
                                        text = "• ${alert.taskTitle} (${alert.count}x)",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                if (weekly.frequentlyExtendedTasks.isNotEmpty()) {
                    item {
                        ModernCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SectionHeader(
                                    title = stringResource(R.string.weekly_extended_tasks),
                                    leadingIcon = Icons.Outlined.MoreTime
                                )
                                weekly.frequentlyExtendedTasks.forEach { alert ->
                                    Text(
                                        text = "• ${alert.taskTitle} (+${alert.count}x)",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeader(
                                title = stringResource(R.string.weekly_suggestions_title),
                                leadingIcon = Icons.Outlined.AutoAwesome
                            )
                            weekly.insights.forEach { code ->
                                Text(
                                    text = "• ${stringResource(code.labelRes())}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.weekly_next_focus_label),
                            leadingIcon = Icons.Outlined.TrackChanges
                        )
                        OutlinedTextField(
                            value = form.nextWeekFocus,
                            onValueChange = { v -> viewModel.updateWeeklyForm { it.copy(nextWeekFocus = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.weekly_next_focus_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            minLines = 2,
                            maxLines = 3
                        )
                        Text(
                            text = stringResource(R.string.weekly_notes_label),
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = { v -> viewModel.updateWeeklyForm { it.copy(notes = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.saveWeeklyReview(onNavigateBack) },
                    enabled = !form.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.action_save))
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
