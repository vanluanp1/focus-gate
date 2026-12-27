package com.focusgate.app.ui.screens.gate

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.ui.components.AnimatedIllustrationStage
import com.focusgate.app.ui.components.AssetBlocksHero
import com.focusgate.app.ui.components.BehavioralReactionBanner
import com.focusgate.app.ui.components.BottleneckHero
import com.focusgate.app.ui.components.CashFlowMoneyHero
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.GateMood
import com.focusgate.app.ui.components.LiveDurationHero
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.NecessityHero
import com.focusgate.app.ui.components.SegmentedStepProgressBar
import com.focusgate.app.ui.components.SelectableOptionChip
import com.focusgate.app.ui.components.StrategyTargetHero
import com.focusgate.app.ui.components.VisualOptionCard
import com.focusgate.app.ui.components.accentColor
import com.focusgate.app.ui.components.bounceClick
import com.focusgate.app.ui.components.icon
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.CatAssetBuilding
import com.focusgate.app.ui.theme.CatPersonalRecovery
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber

/**
 * Interactive, single-question-per-screen Focus Gate experience with LIVE behavioral theme morphing:
 * - Every screen focuses on ONE question with a BIG animated bespoke hero illustration (e.g. bouncing
 *   gold coins & floating banknotes for Cash Flow, sweeping clock for Duration, targeting dart for Strategy).
 * - Choosing "Không" or "Chưa rõ" (or "Có thể loại bỏ" / "Có thể làm sau") IMMEDIATELY shifts the entire
 *   screen theme color (Amber Warning or Crimson Alert), transforms the big hero animation into an emphatic
 *   pulsing/shaking reminder icon, and surfaces a crisp behavioral warning to prevent distraction.
 */
@Composable
fun FocusGateScreen(
    viewModel: FocusGateViewModel,
    onNavigateBack: () -> Unit,
    onProceedToDecision: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val recentTasks by viewModel.recentTasks.collectAsStateWithLifecycle()

    BackHandler {
        if (!viewModel.stepBack()) {
            onNavigateBack()
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val isLiquidGlass = LocalLiquidGlass.current

    // Dynamic full-screen theme accent & background wash reacting IMMEDIATELY to the selected answer!
    val targetAccent = when (state.currentMood) {
        GateMood.POSITIVE -> when (state.currentStep) {
            GateStep.Q3_ASSET -> CatAssetBuilding
            GateStep.Q5_NECESSITY -> AccentBlue
            else -> SuccessGreen
        }
        GateMood.UNCERTAIN -> WarningAmber
        GateMood.NEGATIVE -> ErrorRed
        GateMood.DELEGATE -> CatAssetBuilding
        GateMood.NEUTRAL -> when (state.currentStep) {
            GateStep.Q1_CASH_FLOW -> SuccessGreen
            GateStep.Q3_ASSET -> CatAssetBuilding
            GateStep.Q4_BOTTLENECK -> WarningAmber
            else -> MaterialTheme.colorScheme.primary
        }
    }

    val targetTopWash = when (state.currentMood) {
        GateMood.NEGATIVE -> if (isDark) Color(0xFF450A0A) else if (isLiquidGlass) Color(0xDDFECACA) else Color(0xFFFECACA)
        GateMood.UNCERTAIN -> if (isDark) Color(0xFF422006) else if (isLiquidGlass) Color(0xDDFDE68A) else Color(0xFFFDE68A)
        GateMood.POSITIVE -> if (isDark) Color(0xFF06321F) else if (isLiquidGlass) Color(0xCCBBF7D0) else Color(0xFFBBF7D0)
        GateMood.DELEGATE -> if (isDark) Color(0xFF261447) else if (isLiquidGlass) Color(0xCCDDD6FE) else Color(0xFFDDD6FE)
        GateMood.NEUTRAL -> if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background
    }

    val targetBottomWash = when (state.currentMood) {
        GateMood.NEGATIVE -> if (isDark) Color(0xFF1A070A) else if (isLiquidGlass) Color(0x99FFF1F2) else Color(0xFFFFF1F2)
        GateMood.UNCERTAIN -> if (isDark) Color(0xFF1A1105) else if (isLiquidGlass) Color(0x99FFFBEB) else Color(0xFFFFFBEB)
        GateMood.POSITIVE -> if (isDark) Color(0xFF071A12) else if (isLiquidGlass) Color(0x88F0FDF4) else Color(0xFFF0FDF4)
        GateMood.DELEGATE -> if (isDark) Color(0xFF130B24) else if (isLiquidGlass) Color(0x88F5F3FF) else Color(0xFFF5F3FF)
        GateMood.NEUTRAL -> if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background
    }

    val animatedAccent by animateColorAsState(targetValue = targetAccent, animationSpec = tween(400), label = "gateAccent")
    val animatedTopBg by animateColorAsState(targetValue = targetTopWash, animationSpec = tween(420), label = "gateTopBg")
    val animatedBottomBg by animateColorAsState(targetValue = targetBottomWash, animationSpec = tween(420), label = "gateBotBg")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(animatedTopBg, animatedBottomBg)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircleIconAction(
                        icon = if (state.currentStep == GateStep.TASK_TITLE) {
                            Icons.Outlined.Close
                        } else {
                            Icons.AutoMirrored.Outlined.ArrowBack
                        },
                        contentDescription = stringResource(R.string.action_back),
                        onClick = {
                            if (!viewModel.stepBack()) onNavigateBack()
                        }
                    )

                    SegmentedStepProgressBar(
                        currentStepIndex = state.currentStepNumber - 1,
                        totalSteps = state.totalSteps,
                        accentColor = animatedAccent
                    )

                    if (state.currentStep != GateStep.TASK_TITLE) {
                        CircleIconAction(
                            icon = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                            onClick = onNavigateBack
                        )
                    } else {
                        Spacer(modifier = Modifier.size(42.dp))
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (state.currentStep != GateStep.TASK_TITLE && state.taskTitle.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = state.taskTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = state.currentStep,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        val dir = if (state.isForwardTransition) 1 else -1
                        (slideInHorizontally(animationSpec = tween(260)) { width -> dir * width / 3 } +
                            fadeIn(animationSpec = tween(220)))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = tween(220)) { width -> -dir * width / 3 } +
                                    fadeOut(animationSpec = tween(160))
                            )
                    },
                    label = "focusGateStepTransition"
                ) { step ->
                    when (step) {
                        GateStep.TASK_TITLE -> TaskTitleStep(
                            state = state,
                            recentTasks = recentTasks,
                            onTitleChange = viewModel::updateTitle,
                            onPickRecent = viewModel::pickRecentTask,
                            onNext = viewModel::submitTaskTitleStep
                        )

                        GateStep.PROJECT_AND_TYPE -> ProjectSelectionStep(
                            projects = projects,
                            selectedProjectId = state.selectedProjectId,
                            isPersonalRecovery = state.isPersonalRecovery,
                            onSelectProject = viewModel::selectProjectAndAdvance,
                            onSelectPersonalRecovery = viewModel::selectPersonalRecoveryAndAdvance
                        )

                        GateStep.Q1_CASH_FLOW -> {
                            val reaction = when (state.cashFlow) {
                                CashFlowAnswer.DIRECT_CLEAR -> R.string.gate_feedback_q1_direct_title to R.string.gate_feedback_q1_direct_body
                                CashFlowAnswer.FUTURE_POTENTIAL -> R.string.gate_feedback_q1_future_title to R.string.gate_feedback_q1_future_body
                                CashFlowAnswer.UNKNOWN -> R.string.gate_feedback_q1_unknown_title to R.string.gate_feedback_q1_unknown_body
                                CashFlowAnswer.NONE -> R.string.gate_feedback_q1_none_title to R.string.gate_feedback_q1_none_body
                                null -> null
                            }
                            InteractiveQuestionStep(
                                kicker = stringResource(R.string.gate_q1_title),
                                question = stringResource(R.string.gate_q1_question),
                                mood = state.currentMood,
                                accentColor = animatedAccent,
                                hasSelection = state.cashFlow != null,
                                reactionTitle = reaction?.first?.let { stringResource(it) },
                                reactionBody = reaction?.second?.let { stringResource(it) },
                                onNext = viewModel::advanceFromCurrentStep,
                                hero = { CashFlowMoneyHero(mood = state.currentMood) }
                            ) {
                                CashFlowAnswer.entries.forEach { option ->
                                    VisualOptionCard(
                                        title = stringResource(option.labelRes()),
                                        icon = option.icon(),
                                        iconTint = option.accentColor(),
                                        selected = state.cashFlow == option,
                                        onClick = { viewModel.selectCashFlow(option) }
                                    )
                                }
                            }
                        }

                        GateStep.Q2_STRATEGIC -> {
                            val reaction = when (state.strategicAlignment) {
                                TriStateAnswer.YES -> R.string.gate_feedback_q2_yes_title to R.string.gate_feedback_q2_yes_body
                                TriStateAnswer.UNCLEAR -> R.string.gate_feedback_q2_unclear_title to R.string.gate_feedback_q2_unclear_body
                                TriStateAnswer.NO -> R.string.gate_feedback_q2_no_title to R.string.gate_feedback_q2_no_body
                                null -> null
                            }
                            InteractiveQuestionStep(
                                kicker = stringResource(R.string.gate_q2_title),
                                question = stringResource(R.string.gate_q2_question),
                                mood = state.currentMood,
                                accentColor = animatedAccent,
                                hasSelection = state.strategicAlignment != null,
                                reactionTitle = reaction?.first?.let { stringResource(it) },
                                reactionBody = reaction?.second?.let { stringResource(it) },
                                onNext = viewModel::advanceFromCurrentStep,
                                hero = { StrategyTargetHero(mood = state.currentMood) }
                            ) {
                                TriStateAnswer.entries.forEach { option ->
                                    VisualOptionCard(
                                        title = stringResource(option.labelRes()),
                                        icon = option.icon(),
                                        iconTint = option.accentColor(),
                                        selected = state.strategicAlignment == option,
                                        onClick = { viewModel.selectStrategic(option) }
                                    )
                                }
                            }
                        }

                        GateStep.Q3_ASSET -> {
                            val reaction = when (state.assetBuilding) {
                                TriStateAnswer.YES -> R.string.gate_feedback_q3_yes_title to R.string.gate_feedback_q3_yes_body
                                TriStateAnswer.UNCLEAR -> R.string.gate_feedback_q3_unclear_title to R.string.gate_feedback_q3_unclear_body
                                TriStateAnswer.NO -> R.string.gate_feedback_q3_no_title to R.string.gate_feedback_q3_no_body
                                null -> null
                            }
                            InteractiveQuestionStep(
                                kicker = stringResource(R.string.gate_q3_title),
                                question = stringResource(R.string.gate_q3_question),
                                mood = state.currentMood,
                                accentColor = animatedAccent,
                                hasSelection = state.assetBuilding != null,
                                reactionTitle = reaction?.first?.let { stringResource(it) },
                                reactionBody = reaction?.second?.let { stringResource(it) },
                                onNext = viewModel::advanceFromCurrentStep,
                                hero = { AssetBlocksHero(mood = state.currentMood) }
                            ) {
                                TriStateAnswer.entries.forEach { option ->
                                    VisualOptionCard(
                                        title = stringResource(option.labelRes()),
                                        icon = option.icon(),
                                        iconTint = option.accentColor(),
                                        selected = state.assetBuilding == option,
                                        onClick = { viewModel.selectAsset(option) }
                                    )
                                }
                            }
                        }

                        GateStep.Q4_BOTTLENECK -> {
                            val reaction = when (state.solvesBottleneck) {
                                TriStateAnswer.YES -> R.string.gate_feedback_q4_yes_title to R.string.gate_feedback_q4_yes_body
                                TriStateAnswer.UNCLEAR -> R.string.gate_feedback_q4_unclear_title to R.string.gate_feedback_q4_unclear_body
                                TriStateAnswer.NO -> R.string.gate_feedback_q4_no_title to R.string.gate_feedback_q4_no_body
                                null -> null
                            }
                            InteractiveQuestionStep(
                                kicker = stringResource(R.string.gate_q4_title),
                                question = stringResource(R.string.gate_q4_question),
                                mood = state.currentMood,
                                accentColor = animatedAccent,
                                hasSelection = state.solvesBottleneck != null,
                                reactionTitle = reaction?.first?.let { stringResource(it) },
                                reactionBody = reaction?.second?.let { stringResource(it) },
                                onNext = viewModel::advanceFromCurrentStep,
                                hero = { BottleneckHero(mood = state.currentMood) }
                            ) {
                                TriStateAnswer.entries.forEach { option ->
                                    VisualOptionCard(
                                        title = stringResource(option.labelRes()),
                                        icon = option.icon(),
                                        iconTint = option.accentColor(),
                                        selected = state.solvesBottleneck == option,
                                        onClick = { viewModel.selectBottleneck(option) }
                                    )
                                }
                            }
                        }

                        GateStep.Q5_NECESSITY -> {
                            val reaction = when (state.necessity) {
                                NecessityAnswer.NEED_NOW -> R.string.gate_feedback_q5_now_title to R.string.gate_feedback_q5_now_body
                                NecessityAnswer.CAN_WAIT -> R.string.gate_feedback_q5_later_title to R.string.gate_feedback_q5_later_body
                                NecessityAnswer.CAN_DELEGATE -> R.string.gate_feedback_q5_delegate_title to R.string.gate_feedback_q5_delegate_body
                                NecessityAnswer.CAN_ELIMINATE -> R.string.gate_feedback_q5_eliminate_title to R.string.gate_feedback_q5_eliminate_body
                                null -> null
                            }
                            InteractiveQuestionStep(
                                kicker = stringResource(R.string.gate_q5_title),
                                question = stringResource(R.string.gate_q5_question),
                                mood = state.currentMood,
                                accentColor = animatedAccent,
                                hasSelection = state.necessity != null,
                                reactionTitle = reaction?.first?.let { stringResource(it) },
                                reactionBody = reaction?.second?.let { stringResource(it) },
                                onNext = viewModel::advanceFromCurrentStep,
                                hero = { NecessityHero(mood = state.currentMood) }
                            ) {
                                NecessityAnswer.entries.forEach { option ->
                                    VisualOptionCard(
                                        title = stringResource(option.labelRes()),
                                        icon = option.icon(),
                                        iconTint = option.accentColor(),
                                        selected = state.necessity == option,
                                        onClick = { viewModel.selectNecessity(option) }
                                    )
                                }
                            }
                        }

                        GateStep.Q6_OUTCOME -> OutcomeStep(
                            state = state,
                            accentColor = animatedAccent,
                            onOutcomeChange = viewModel::updateExpectedOutcome,
                            onNext = viewModel::submitOutcomeStep
                        )

                        GateStep.DURATION -> DurationStep(
                            state = state,
                            onSelectPreset = viewModel::selectPresetDuration,
                            onSelectCustom = viewModel::selectCustomDurationMode,
                            onCustomInput = viewModel::updateCustomDurationInput,
                            onEvaluate = { viewModel.evaluate(onProceedToDecision) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveQuestionStep(
    kicker: String,
    question: String,
    mood: GateMood,
    accentColor: Color,
    hasSelection: Boolean,
    reactionTitle: String?,
    reactionBody: String?,
    onNext: () -> Unit,
    hero: @Composable () -> Unit,
    optionsContent: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            hero()

            Text(
                text = kicker,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
            Text(
                text = question,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            // Emphatic animated behavioral callout appears immediately on selection
            AnimatedVisibility(
                visible = hasSelection && reactionTitle != null && reactionBody != null,
                enter = fadeIn(tween(240)) + expandVertically(tween(260)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                if (reactionTitle != null && reactionBody != null) {
                    BehavioralReactionBanner(
                        mood = mood,
                        title = reactionTitle,
                        body = reactionBody,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            optionsContent()
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom CTA tinted dynamically in the live mood color!
        Button(
            onClick = onNext,
            enabled = hasSelection,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 16.dp)
                .defaultMinSize(minHeight = 56.dp),
            shape = CircleShape
        ) {
            Text(
                text = stringResource(
                    if (hasSelection) R.string.action_continue else R.string.gate_select_option_prompt
                )
            )
            if (hasSelection) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CircleIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val isLiquidGlass = LocalLiquidGlass.current
    Surface(
        modifier = Modifier
            .size(42.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.06f))
            .bounceClick(scaleDown = 0.92f, onClick = onClick),
        shape = CircleShape,
        color = if (isLiquidGlass) Color.White.copy(alpha = 0.80f) else MaterialTheme.colorScheme.surface,
        border = if (isLiquidGlass) BorderStroke(1.1.dp, Color.White.copy(alpha = 0.92f)) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskTitleStep(
    state: FocusGateUiState,
    recentTasks: List<TaskEntity>,
    onTitleChange: (String) -> Unit,
    onPickRecent: (TaskEntity) -> Unit,
    onNext: () -> Unit
) {
    val placeholders = listOf(
        stringResource(R.string.today_quick_input_placeholder_1),
        stringResource(R.string.today_quick_input_placeholder_2),
        stringResource(R.string.today_quick_input_placeholder_3),
        stringResource(R.string.today_quick_input_placeholder_4),
        stringResource(R.string.today_quick_input_placeholder_5)
    )
    val hintText = remember(placeholders) { placeholders.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            AnimatedIllustrationStage(
                illustrationRes = R.drawable.art_app_logo,
                size = 168.dp,
                auraColor = AccentBlue
            )
            Text(
                text = stringResource(R.string.gate_step_task_question),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.gate_step_task_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            ModernCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                OutlinedTextField(
                    value = state.taskTitle,
                    onValueChange = onTitleChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = hintText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    isError = state.showTitleError,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { onNext() })
                )
            }

            if (state.showTitleError) {
                Text(
                    text = stringResource(R.string.gate_error_empty_title),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.taskTitle.isBlank() && recentTasks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.gate_recent_suggestions),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentTasks.forEach { task ->
                            SelectableOptionChip(
                                label = task.title,
                                selected = false,
                                leadingIcon = Icons.Outlined.History,
                                onClick = { onPickRecent(task) }
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 14.dp)
                .defaultMinSize(minHeight = 56.dp),
            shape = CircleShape
        ) {
            Text(text = stringResource(R.string.action_continue))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ProjectSelectionStep(
    projects: List<ProjectEntity>,
    selectedProjectId: String?,
    isPersonalRecovery: Boolean,
    onSelectProject: (String?) -> Unit,
    onSelectPersonalRecovery: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedIllustrationStage(
            illustrationRes = R.drawable.art_asset,
            size = 152.dp,
            auraColor = AccentBlue
        )
        Text(
            text = stringResource(R.string.gate_project_label),
            style = MaterialTheme.typography.labelMedium,
            color = AccentBlue
        )
        Text(
            text = stringResource(R.string.gate_step_project_question),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.gate_step_project_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))

        projects.forEach { project ->
            VisualOptionCard(
                title = project.name,
                subtitle = project.goal.ifBlank { project.role },
                icon = Icons.Outlined.Folder,
                iconTint = Color(project.colorHex),
                selected = !isPersonalRecovery && selectedProjectId == project.id,
                showChevron = true,
                onClick = { onSelectProject(project.id) }
            )
        }

        VisualOptionCard(
            title = stringResource(R.string.gate_no_project),
            icon = Icons.Outlined.Inbox,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            selected = !isPersonalRecovery && selectedProjectId == null,
            showChevron = true,
            onClick = { onSelectProject(null) }
        )

        Spacer(modifier = Modifier.height(4.dp))

        VisualOptionCard(
            title = stringResource(R.string.gate_personal_toggle_title),
            subtitle = stringResource(R.string.gate_personal_toggle_subtitle),
            icon = Icons.Outlined.FavoriteBorder,
            iconTint = CatPersonalRecovery,
            selected = isPersonalRecovery,
            showChevron = true,
            onClick = onSelectPersonalRecovery
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun OutcomeStep(
    state: FocusGateUiState,
    accentColor: Color,
    onOutcomeChange: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedIllustrationStage(
                illustrationRes = if (state.isPersonalRecovery) R.drawable.art_recovery else R.drawable.art_outcome,
                size = 152.dp,
                auraColor = accentColor
            )
            Text(
                text = stringResource(R.string.gate_q6_title),
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
            Text(
                text = stringResource(R.string.gate_q6_question),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            ModernCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                OutlinedTextField(
                    value = state.expectedOutcome,
                    onValueChange = onOutcomeChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.gate_q6_hint)) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = accentColor
                    ),
                    minLines = 3,
                    maxLines = 4
                )
            }

            if (!state.isPersonalRecovery &&
                state.expectedOutcome.isNotBlank() &&
                !state.outcomeCheck.isSpecific
            ) {
                FlatNoticeBanner(
                    text = stringResource(R.string.gate_q6_vague_nudge),
                    accentColor = WarningAmber,
                    icon = Icons.Outlined.WarningAmber
                )
            }
        }

        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 14.dp)
                .defaultMinSize(minHeight = 56.dp),
            shape = CircleShape
        ) {
            Text(text = stringResource(R.string.action_continue))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationStep(
    state: FocusGateUiState,
    onSelectPreset: (Int) -> Unit,
    onSelectCustom: () -> Unit,
    onCustomInput: (String) -> Unit,
    onEvaluate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live animated sweeping clock face that visually morphs when tapping 15p / 25p / 60p / 120p!
            LiveDurationHero(selectedMinutes = state.durationMinutes)

            Text(
                text = stringResource(R.string.gate_step_duration_question),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.gate_step_duration_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusGateViewModel.DURATION_PRESETS.forEach { mins ->
                    val selected = !state.isCustomDuration && state.durationMinutes == mins
                    DurationTile(
                        label = stringResource(R.string.unit_minutes_short, mins),
                        selected = selected,
                        onClick = { onSelectPreset(mins) }
                    )
                }
                DurationTile(
                    label = stringResource(R.string.gate_duration_custom),
                    selected = state.isCustomDuration,
                    isCustom = true,
                    onClick = onSelectCustom
                )
            }

            if (state.isCustomDuration) {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    OutlinedTextField(
                        value = state.customDurationInput,
                        onValueChange = onCustomInput,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.gate_duration_custom_hint)) },
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }
        }

        Button(
            onClick = onEvaluate,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 14.dp)
                .defaultMinSize(minHeight = 56.dp),
            shape = CircleShape
        ) {
            Text(text = stringResource(R.string.gate_evaluate_button))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DurationTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    isCustom: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "durBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "durText"
    )

    ModernCard(
        modifier = Modifier.defaultMinSize(minWidth = 96.dp, minHeight = 56.dp),
        containerColor = bg,
        cornerRadius = 16.dp,
        border = if (selected) BorderStroke(1.dp, accent) else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isCustom) Icons.Outlined.Tune else Icons.Outlined.Schedule,
                contentDescription = null,
                tint = if (selected) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor
            )
        }
    }
}
