package com.focusgate.app.ui.screens.planning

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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.KeyValueRow
import com.focusgate.app.ui.components.MetricTile
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.icon
import com.focusgate.app.ui.components.indicatorColor
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.screenScaffoldBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReviewScreen(
    onNavigateBack: () -> Unit,
    viewModel: DailyPlanningViewModel = hiltViewModel()
) {
    val form by viewModel.reviewState.collectAsStateWithLifecycle()
    val report by viewModel.todayReport.collectAsStateWithLifecycle()

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.daily_review_title)) },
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
            if (report != null) {
                val r = report!!
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            icon = Icons.Outlined.Timer,
                            iconTint = AccentBlue,
                            label = stringResource(R.string.daily_review_work_time),
                            value = Formatters.formatDurationCompact(r.totalWorkSeconds),
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            icon = Icons.Outlined.Payments,
                            iconTint = SuccessGreen,
                            label = stringResource(R.string.daily_review_confirmed_income),
                            value = Formatters.formatReceivedIncome(r.income, "—"),
                            valueColor = if (r.income.vnd.received > 0 || r.income.usd.received > 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            SectionHeader(
                                title = stringResource(R.string.daily_review_report_section),
                                leadingIcon = Icons.Outlined.Assessment
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_personal_time),
                                value = Formatters.formatDurationCompact(r.totalPersonalRecoverySeconds)
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_pending_income),
                                value = Formatters.formatPendingIncome(r.income, "—")
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_completed_count),
                                value = r.achievedSessionCount.toString()
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_unmet_count),
                                value = (r.notAchievedSessionCount + r.partialSessionCount).toString()
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_eliminated_count),
                                value = r.eliminatedTaskCount.toString()
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_extensions_count),
                                value = r.extensionCount.toString()
                            )
                            SubtleDivider()
                            val exploreSecs = r.categoryDurations
                                .firstOrNull { it.category == WorkCategory.EXPLORATION }?.seconds ?: 0L
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_exploration_time),
                                value = Formatters.formatDurationCompact(exploreSecs)
                            )
                            SubtleDivider()
                            KeyValueRow(
                                label = stringResource(R.string.daily_review_unclear_time),
                                value = Formatters.formatDurationCompact(r.unclearValueSeconds)
                            )

                            val nonZeroCats = r.categoryDurations.filter { it.seconds > 0L }
                            if (nonZeroCats.isNotEmpty()) {
                                SubtleDivider()
                                Spacer(modifier = Modifier.height(6.dp))
                                nonZeroCats.forEach { cat ->
                                    KeyValueRow(
                                        label = stringResource(cat.category.labelRes()),
                                        value = Formatters.formatDurationCompact(cat.seconds),
                                        leadingIcon = cat.category.icon(),
                                        iconTint = cat.category.indicatorColor()
                                    )
                                }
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.daily_review_reflection_section),
                            leadingIcon = Icons.Outlined.EditNote
                        )
                        ReflectionField(
                            label = stringResource(R.string.daily_review_q1),
                            value = form.realOutcomesNote,
                            onValueChange = { v -> viewModel.updateReview { it.copy(realOutcomesNote = v) } }
                        )
                        ReflectionField(
                            label = stringResource(R.string.daily_review_q2),
                            value = form.unnecessaryWorkNote,
                            onValueChange = { v -> viewModel.updateReview { it.copy(unnecessaryWorkNote = v) } }
                        )
                        ReflectionField(
                            label = stringResource(R.string.daily_review_q3),
                            value = form.eliminateOrDelegateNote,
                            onValueChange = { v -> viewModel.updateReview { it.copy(eliminateOrDelegateNote = v) } }
                        )
                        ReflectionField(
                            label = stringResource(R.string.daily_review_q4),
                            value = form.distractionsNote,
                            onValueChange = { v -> viewModel.updateReview { it.copy(distractionsNote = v) } }
                        )
                        ReflectionField(
                            label = stringResource(R.string.daily_review_q5),
                            value = form.tomorrowTopPriority,
                            onValueChange = { v -> viewModel.updateReview { it.copy(tomorrowTopPriority = v) } }
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.saveReview(skipped = false, onSaved = onNavigateBack) },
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
                    OutlinedButton(
                        onClick = { viewModel.saveReview(skipped = true, onSaved = onNavigateBack) },
                        enabled = !form.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(text = stringResource(R.string.daily_review_skip_button))
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ReflectionField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            minLines = 2,
            maxLines = 4
        )
    }
}
