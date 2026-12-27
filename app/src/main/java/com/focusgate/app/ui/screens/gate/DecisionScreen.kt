package com.focusgate.app.ui.screens.gate

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.domain.model.DecisionTier
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.ui.components.AnimatedIllustrationStage
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.IconBadge
import com.focusgate.app.ui.components.KeyValueRow
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.ScoreRingGauge
import com.focusgate.app.ui.components.SingleChoiceChipGroup
import com.focusgate.app.ui.components.StaggeredFadeSlideIn
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.accentColor
import com.focusgate.app.ui.components.descriptionRes
import com.focusgate.app.ui.components.icon
import com.focusgate.app.ui.components.indicatorColor
import com.focusgate.app.ui.components.isPositive
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.components.titleRes
import com.focusgate.app.ui.theme.CatPersonalRecovery
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecisionScreen(
    viewModel: FocusGateViewModel,
    onNavigateBack: () -> Unit,
    onSessionStarted: (sessionId: String) -> Unit,
    onOpenActiveSession: (sessionId: String) -> Unit,
    onDecisionRecorded: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val decision = state.decision
    val projectName = projects.firstOrNull { it.id == state.selectedProjectId }?.name
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val isLiquidGlass = LocalLiquidGlass.current

    val topWash = when (decision?.tier) {
        DecisionTier.HIGH_VALUE -> if (isDark) Color(0xFF0A2A1C) else if (isLiquidGlass) Color(0xCCBBF7D0) else Color(0xFFDCFCE7)
        DecisionTier.STRATEGIC_WORK -> if (isDark) Color(0xFF0F1F3D) else if (isLiquidGlass) Color(0xCCBFDBFE) else Color(0xFFDBEAFE)
        DecisionTier.RECONSIDER -> if (isDark) Color(0xFF31210A) else if (isLiquidGlass) Color(0xDDFDE68A) else Color(0xFFFEF3C7)
        DecisionTier.POTENTIAL_NOISE -> if (isDark) Color(0xFF331015) else if (isLiquidGlass) Color(0xDDFECACA) else Color(0xFFFEE2E2)
        DecisionTier.PERSONAL_RECOVERY -> if (isDark) Color(0xFF0A2828) else if (isLiquidGlass) Color(0xCC99F6E4) else Color(0xFFCCFBF1)
        null -> if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background
    }
    val bottomWash = if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(topWash, bottomWash)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(text = stringResource(R.string.decision_title)) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
        if (decision == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp)
            ) {
                Text(text = stringResource(R.string.gate_subtitle))
            }
            return@Scaffold
        }

        val tierColor = decision.tier.accentColor()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Animated Score Ring or Animated Recovery Illustration Card
            item {
                StaggeredFadeSlideIn(delayMillis = 20) {
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (decision.score != null) {
                                ScoreRingGauge(
                                    score = decision.score,
                                    accentColor = tierColor
                                )
                            } else {
                                AnimatedIllustrationStage(
                                    illustrationRes = R.drawable.art_recovery,
                                    size = 132.dp,
                                    auraColor = CatPersonalRecovery
                                )
                            }

                            Text(
                                text = stringResource(decision.tier.titleRes()),
                                style = MaterialTheme.typography.titleLarge,
                                color = tierColor,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = state.taskTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            if (projectName != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = projectName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = stringResource(decision.tier.descriptionRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            if (!decision.isNonFinancialFlow) {
                                Text(
                                    text = stringResource(R.string.decision_advisory_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Icon-backed Reasons Card
            if (decision.reasonCodes.isNotEmpty()) {
                item {
                    StaggeredFadeSlideIn(delayMillis = 100) {
                        ModernCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.decision_reasons_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                decision.reasonCodes.forEach { code ->
                                    val tint = if (code.isPositive()) SuccessGreen else WarningAmber
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        IconBadge(
                                            icon = code.icon(),
                                            tint = tint,
                                            size = 34.dp,
                                            iconSize = 18.dp,
                                            cornerRadius = 10.dp
                                        )
                                        Text(
                                            text = stringResource(code.labelRes()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.showExplorationBudgetWarning) {
                item {
                    FlatNoticeBanner(
                        text = stringResource(R.string.today_exploration_over_budget),
                        accentColor = WarningAmber,
                        icon = Icons.Outlined.WarningAmber
                    )
                }
            }

            if (state.activeConflictSessionId != null) {
                item {
                    FlatNoticeBanner(
                        text = stringResource(R.string.decision_active_session_conflict),
                        accentColor = WarningAmber,
                        icon = Icons.Outlined.WarningAmber,
                        actionLabel = stringResource(R.string.decision_go_to_active_session),
                        onActionClick = { onOpenActiveSession(state.activeConflictSessionId!!) }
                    )
                }
            }

            // Editable Category Pills
            item {
                StaggeredFadeSlideIn(delayMillis = 160) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.decision_category_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        SingleChoiceChipGroup(
                            options = WorkCategory.entries,
                            selected = state.selectedCategory,
                            labelProvider = { stringResource(it.labelRes()) },
                            onSelect = viewModel::overrideCategory,
                            dotColorProvider = { it.indicatorColor() },
                            iconProvider = { it.icon() }
                        )
                    }
                }
            }

            // Commitment Summary Card
            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                        KeyValueRow(
                            label = stringResource(R.string.decision_expected_outcome_label),
                            value = state.expectedOutcome.ifBlank { "—" },
                            leadingIcon = Icons.Outlined.Flag,
                            iconTint = SuccessGreen
                        )
                        SubtleDivider()
                        KeyValueRow(
                            label = stringResource(R.string.decision_committed_time_label),
                            value = stringResource(R.string.unit_minutes_short, state.durationMinutes),
                            leadingIcon = Icons.Outlined.Schedule,
                            iconTint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Pill Decision Actions (Behavioral emphasis adapts to tier while always respecting user choice)
            item {
                val isNoise = decision.tier == DecisionTier.POTENTIAL_NOISE
                val startBg = when (decision.tier) {
                    DecisionTier.HIGH_VALUE -> SuccessGreen
                    DecisionTier.PERSONAL_RECOVERY -> CatPersonalRecovery
                    DecisionTier.RECONSIDER -> WarningAmber
                    else -> MaterialTheme.colorScheme.primary
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isNoise) {
                        Button(
                            onClick = { viewModel.recordDecision(TaskStatus.ELIMINATED, onDecisionRecorded) },
                            enabled = !state.isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.decision_eliminate_recommended))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.recordDecision(TaskStatus.SOMEDAY, onDecisionRecorded) },
                                enabled = !state.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_defer_someday), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { viewModel.recordDecision(TaskStatus.DELEGATED, onDecisionRecorded) },
                                enabled = !state.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Outlined.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_delegate), maxLines = 1)
                            }
                        }

                        TextButton(
                            onClick = { viewModel.startFocusSession(onSessionStarted) },
                            enabled = !state.isSaving && state.activeConflictSessionId == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.decision_start_anyway))
                        }
                    } else {
                        Button(
                            onClick = { viewModel.startFocusSession(onSessionStarted) },
                            enabled = !state.isSaving && state.activeConflictSessionId == null,
                            colors = ButtonDefaults.buttonColors(containerColor = startBg, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_start_now))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.recordDecision(TaskStatus.SOMEDAY, onDecisionRecorded) },
                                enabled = !state.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_defer_someday), maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { viewModel.recordDecision(TaskStatus.DELEGATED, onDecisionRecorded) },
                                enabled = !state.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SmartToy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_delegate), maxLines = 1)
                            }
                        }

                        TextButton(
                            onClick = { viewModel.recordDecision(TaskStatus.ELIMINATED, onDecisionRecorded) },
                            enabled = !state.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_eliminate),
                                color = ErrorRed
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        }
    }
}
