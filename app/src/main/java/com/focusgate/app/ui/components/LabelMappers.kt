package com.focusgate.app.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LowPriority
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.ThumbDownOffAlt
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.focusgate.app.R
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.DecisionReasonCode
import com.focusgate.app.domain.model.DecisionTier
import com.focusgate.app.domain.model.ExtensionReason
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ProjectStatus
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.domain.model.WeeklyInsightCode
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.CatAssetBuilding
import com.focusgate.app.ui.theme.CatCashFlow
import com.focusgate.app.ui.theme.CatExploration
import com.focusgate.app.ui.theme.CatGrowth
import com.focusgate.app.ui.theme.CatMaintenance
import com.focusgate.app.ui.theme.CatPersonalRecovery
import com.focusgate.app.ui.theme.CatPotentialNoise
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber

@StringRes
fun WorkCategory.labelRes(): Int = when (this) {
    WorkCategory.CASH_FLOW -> R.string.cat_cash_flow
    WorkCategory.GROWTH -> R.string.cat_growth
    WorkCategory.ASSET_BUILDING -> R.string.cat_asset_building
    WorkCategory.MAINTENANCE -> R.string.cat_maintenance
    WorkCategory.EXPLORATION -> R.string.cat_exploration
    WorkCategory.POTENTIAL_NOISE -> R.string.cat_potential_noise
    WorkCategory.PERSONAL_RECOVERY -> R.string.cat_personal_recovery
}

fun WorkCategory.indicatorColor(): Color = when (this) {
    WorkCategory.CASH_FLOW -> CatCashFlow
    WorkCategory.GROWTH -> CatGrowth
    WorkCategory.ASSET_BUILDING -> CatAssetBuilding
    WorkCategory.MAINTENANCE -> CatMaintenance
    WorkCategory.EXPLORATION -> CatExploration
    WorkCategory.POTENTIAL_NOISE -> CatPotentialNoise
    WorkCategory.PERSONAL_RECOVERY -> CatPersonalRecovery
}

fun WorkCategory.icon(): ImageVector = when (this) {
    WorkCategory.CASH_FLOW -> Icons.Outlined.Payments
    WorkCategory.GROWTH -> Icons.AutoMirrored.Outlined.TrendingUp
    WorkCategory.ASSET_BUILDING -> Icons.Outlined.Layers
    WorkCategory.MAINTENANCE -> Icons.Outlined.Build
    WorkCategory.EXPLORATION -> Icons.Outlined.Explore
    WorkCategory.POTENTIAL_NOISE -> Icons.Outlined.NotificationsOff
    WorkCategory.PERSONAL_RECOVERY -> Icons.Outlined.FavoriteBorder
}

@DrawableRes
fun WorkCategory.artRes(): Int = when (this) {
    WorkCategory.CASH_FLOW -> R.drawable.art_cashflow
    WorkCategory.GROWTH -> R.drawable.art_strategy
    WorkCategory.ASSET_BUILDING -> R.drawable.art_asset
    WorkCategory.MAINTENANCE -> R.drawable.art_bottleneck
    WorkCategory.EXPLORATION -> R.drawable.art_ideas
    WorkCategory.POTENTIAL_NOISE -> R.drawable.art_warning_distraction
    WorkCategory.PERSONAL_RECOVERY -> R.drawable.art_recovery
}

@StringRes
fun DecisionTier.titleRes(): Int = when (this) {
    DecisionTier.HIGH_VALUE -> R.string.decision_tier_high_value
    DecisionTier.STRATEGIC_WORK -> R.string.decision_tier_strategic
    DecisionTier.RECONSIDER -> R.string.decision_tier_reconsider
    DecisionTier.POTENTIAL_NOISE -> R.string.decision_tier_noise
    DecisionTier.PERSONAL_RECOVERY -> R.string.decision_tier_personal
}

@StringRes
fun DecisionTier.descriptionRes(): Int = when (this) {
    DecisionTier.HIGH_VALUE -> R.string.decision_tier_high_value_desc
    DecisionTier.STRATEGIC_WORK -> R.string.decision_tier_strategic_desc
    DecisionTier.RECONSIDER -> R.string.decision_tier_reconsider_desc
    DecisionTier.POTENTIAL_NOISE -> R.string.decision_tier_noise_desc
    DecisionTier.PERSONAL_RECOVERY -> R.string.decision_tier_personal_desc
}

fun DecisionTier.accentColor(): Color = when (this) {
    DecisionTier.HIGH_VALUE -> SuccessGreen
    DecisionTier.STRATEGIC_WORK -> AccentBlue
    DecisionTier.RECONSIDER -> WarningAmber
    DecisionTier.POTENTIAL_NOISE -> ErrorRed
    DecisionTier.PERSONAL_RECOVERY -> CatPersonalRecovery
}

@StringRes
fun DecisionReasonCode.labelRes(): Int = when (this) {
    DecisionReasonCode.PERSONAL_RECOVERY_EXEMPT -> R.string.reason_personal_exempt
    DecisionReasonCode.DIRECT_CASH_FLOW -> R.string.reason_direct_cash
    DecisionReasonCode.FUTURE_CASH_FLOW -> R.string.reason_future_cash
    DecisionReasonCode.NO_DIRECT_CASH_FLOW -> R.string.reason_no_cash
    DecisionReasonCode.STRATEGIC_ALIGNED -> R.string.reason_strategic_yes
    DecisionReasonCode.NOT_STRATEGIC_ALIGNED -> R.string.reason_strategic_no
    DecisionReasonCode.SOLVES_BOTTLENECK -> R.string.reason_bottleneck
    DecisionReasonCode.BUILDS_LONG_TERM_ASSET -> R.string.reason_asset
    DecisionReasonCode.URGENT_NOW -> R.string.reason_urgent
    DecisionReasonCode.CAN_DEFER_OR_DELEGATE -> R.string.reason_defer_delegate
    DecisionReasonCode.SUGGEST_ELIMINATE -> R.string.reason_eliminate
    DecisionReasonCode.VAGUE_OUTCOME_WARNING -> R.string.reason_vague_outcome
}

fun DecisionReasonCode.icon(): ImageVector = when (this) {
    DecisionReasonCode.PERSONAL_RECOVERY_EXEMPT -> Icons.Outlined.FavoriteBorder
    DecisionReasonCode.DIRECT_CASH_FLOW -> Icons.Outlined.MonetizationOn
    DecisionReasonCode.FUTURE_CASH_FLOW -> Icons.AutoMirrored.Outlined.TrendingUp
    DecisionReasonCode.NO_DIRECT_CASH_FLOW -> Icons.Outlined.RemoveCircleOutline
    DecisionReasonCode.STRATEGIC_ALIGNED -> Icons.Outlined.TrackChanges
    DecisionReasonCode.NOT_STRATEGIC_ALIGNED -> Icons.Outlined.LowPriority
    DecisionReasonCode.SOLVES_BOTTLENECK -> Icons.Outlined.FilterAlt
    DecisionReasonCode.BUILDS_LONG_TERM_ASSET -> Icons.Outlined.Layers
    DecisionReasonCode.URGENT_NOW -> Icons.Outlined.Bolt
    DecisionReasonCode.CAN_DEFER_OR_DELEGATE -> Icons.Outlined.Schedule
    DecisionReasonCode.SUGGEST_ELIMINATE -> Icons.Outlined.DeleteOutline
    DecisionReasonCode.VAGUE_OUTCOME_WARNING -> Icons.Outlined.WarningAmber
}

fun DecisionReasonCode.isPositive(): Boolean = when (this) {
    DecisionReasonCode.PERSONAL_RECOVERY_EXEMPT,
    DecisionReasonCode.DIRECT_CASH_FLOW,
    DecisionReasonCode.FUTURE_CASH_FLOW,
    DecisionReasonCode.STRATEGIC_ALIGNED,
    DecisionReasonCode.SOLVES_BOTTLENECK,
    DecisionReasonCode.BUILDS_LONG_TERM_ASSET,
    DecisionReasonCode.URGENT_NOW -> true
    else -> false
}

@StringRes
fun CashFlowAnswer.labelRes(): Int = when (this) {
    CashFlowAnswer.DIRECT_CLEAR -> R.string.gate_q1_direct
    CashFlowAnswer.FUTURE_POTENTIAL -> R.string.gate_q1_future
    CashFlowAnswer.NONE -> R.string.gate_q1_none
    CashFlowAnswer.UNKNOWN -> R.string.gate_q1_unknown
}

fun CashFlowAnswer.icon(): ImageVector = when (this) {
    CashFlowAnswer.DIRECT_CLEAR -> Icons.Outlined.Payments
    CashFlowAnswer.FUTURE_POTENTIAL -> Icons.AutoMirrored.Outlined.TrendingUp
    CashFlowAnswer.NONE -> Icons.Outlined.RemoveCircleOutline
    CashFlowAnswer.UNKNOWN -> Icons.AutoMirrored.Outlined.HelpOutline
}

fun CashFlowAnswer.accentColor(): Color = when (this) {
    CashFlowAnswer.DIRECT_CLEAR -> SuccessGreen
    CashFlowAnswer.FUTURE_POTENTIAL -> AccentBlue
    CashFlowAnswer.NONE -> CatExploration
    CashFlowAnswer.UNKNOWN -> WarningAmber
}

@StringRes
fun TriStateAnswer.labelRes(): Int = when (this) {
    TriStateAnswer.YES -> R.string.gate_answer_yes
    TriStateAnswer.NO -> R.string.gate_answer_no
    TriStateAnswer.UNCLEAR -> R.string.gate_answer_unclear
}

fun TriStateAnswer.icon(): ImageVector = when (this) {
    TriStateAnswer.YES -> Icons.Outlined.CheckCircle
    TriStateAnswer.NO -> Icons.Outlined.Cancel
    TriStateAnswer.UNCLEAR -> Icons.AutoMirrored.Outlined.HelpOutline
}

fun TriStateAnswer.accentColor(): Color = when (this) {
    TriStateAnswer.YES -> SuccessGreen
    TriStateAnswer.NO -> CatPotentialNoise
    TriStateAnswer.UNCLEAR -> WarningAmber
}

@StringRes
fun NecessityAnswer.labelRes(): Int = when (this) {
    NecessityAnswer.NEED_NOW -> R.string.gate_q5_now
    NecessityAnswer.CAN_WAIT -> R.string.gate_q5_later
    NecessityAnswer.CAN_DELEGATE -> R.string.gate_q5_delegate
    NecessityAnswer.CAN_ELIMINATE -> R.string.gate_q5_eliminate
}

fun NecessityAnswer.icon(): ImageVector = when (this) {
    NecessityAnswer.NEED_NOW -> Icons.Outlined.Bolt
    NecessityAnswer.CAN_WAIT -> Icons.Outlined.Schedule
    NecessityAnswer.CAN_DELEGATE -> Icons.Outlined.SmartToy
    NecessityAnswer.CAN_ELIMINATE -> Icons.Outlined.DeleteOutline
}

fun NecessityAnswer.accentColor(): Color = when (this) {
    NecessityAnswer.NEED_NOW -> AccentBlue
    NecessityAnswer.CAN_WAIT -> WarningAmber
    NecessityAnswer.CAN_DELEGATE -> CatAssetBuilding
    NecessityAnswer.CAN_ELIMINATE -> ErrorRed
}

@StringRes
fun OutcomeResult.labelRes(): Int = when (this) {
    OutcomeResult.ACHIEVED -> R.string.outcome_achieved
    OutcomeResult.PARTIAL -> R.string.outcome_partial
    OutcomeResult.NOT_ACHIEVED -> R.string.outcome_not_achieved
    OutcomeResult.NO_LONGER_NEEDED -> R.string.outcome_no_longer_needed
}

fun OutcomeResult.icon(): ImageVector = when (this) {
    OutcomeResult.ACHIEVED -> Icons.Outlined.CheckCircle
    OutcomeResult.PARTIAL -> Icons.Outlined.Timelapse
    OutcomeResult.NOT_ACHIEVED -> Icons.Outlined.Cancel
    OutcomeResult.NO_LONGER_NEEDED -> Icons.Outlined.Block
}

@StringRes
fun ActualValueType.labelRes(): Int = when (this) {
    ActualValueType.GENERATED_INCOME -> R.string.value_generated_income
    ActualValueType.CREATED_REVENUE_OPPORTUNITY -> R.string.value_revenue_opp
    ActualValueType.BUILT_ASSET -> R.string.value_built_asset
    ActualValueType.USEFUL_KNOWLEDGE -> R.string.value_knowledge
    ActualValueType.NECESSARY_OBLIGATION -> R.string.value_obligation
    ActualValueType.NO_CLEAR_VALUE -> R.string.value_no_clear
}

fun ActualValueType.icon(): ImageVector = when (this) {
    ActualValueType.GENERATED_INCOME -> Icons.Outlined.AttachMoney
    ActualValueType.CREATED_REVENUE_OPPORTUNITY -> Icons.AutoMirrored.Outlined.TrendingUp
    ActualValueType.BUILT_ASSET -> Icons.Outlined.Layers
    ActualValueType.USEFUL_KNOWLEDGE -> Icons.Outlined.School
    ActualValueType.NECESSARY_OBLIGATION -> Icons.Outlined.TaskAlt
    ActualValueType.NO_CLEAR_VALUE -> Icons.Outlined.HourglassEmpty
}

@StringRes
fun IncomeStatus.labelRes(): Int = when (this) {
    IncomeStatus.RECEIVED -> R.string.income_status_received
    IncomeStatus.EARNED_UNPAID -> R.string.income_status_earned_unpaid
    IncomeStatus.PROJECTED_UNCONFIRMED -> R.string.income_status_projected
}

@StringRes
fun ReflectionChoice.labelRes(): Int = when (this) {
    ReflectionChoice.YES -> R.string.reflection_yes
    ReflectionChoice.YES_LESS_TIME -> R.string.reflection_yes_less
    ReflectionChoice.NO -> R.string.reflection_no
}

fun ReflectionChoice.icon(): ImageVector = when (this) {
    ReflectionChoice.YES -> Icons.Outlined.ThumbUp
    ReflectionChoice.YES_LESS_TIME -> Icons.Outlined.Schedule
    ReflectionChoice.NO -> Icons.Outlined.ThumbDownOffAlt
}

@StringRes
fun ExtensionReason.labelRes(): Int = when (this) {
    ExtensionReason.OUTCOME_NOT_MET -> R.string.extend_reason_not_met
    ExtensionReason.NECESSARY_WORK_AROSE -> R.string.extend_reason_necessary
    ExtensionReason.INACCURATE_ESTIMATE -> R.string.extend_reason_estimate
    ExtensionReason.OVER_OPTIMIZING -> R.string.extend_reason_over_opt
    ExtensionReason.OTHER -> R.string.extend_reason_other
}

@StringRes
fun TaskStatus.labelRes(): Int = when (this) {
    TaskStatus.IN_PROGRESS -> R.string.status_in_progress
    TaskStatus.COMPLETED -> R.string.status_completed
    TaskStatus.SOMEDAY -> R.string.status_someday
    TaskStatus.DELEGATED -> R.string.status_delegated
    TaskStatus.ELIMINATED -> R.string.status_eliminated
}

fun TaskStatus.icon(): ImageVector = when (this) {
    TaskStatus.IN_PROGRESS -> Icons.Outlined.PlayCircleOutline
    TaskStatus.COMPLETED -> Icons.Outlined.CheckCircle
    TaskStatus.SOMEDAY -> Icons.Outlined.Schedule
    TaskStatus.DELEGATED -> Icons.Outlined.SmartToy
    TaskStatus.ELIMINATED -> Icons.Outlined.Block
}

@StringRes
fun ProjectStatus.labelRes(): Int = when (this) {
    ProjectStatus.ACTIVE -> R.string.project_status_active
    ProjectStatus.MAINTENANCE -> R.string.project_status_maintenance
    ProjectStatus.EXPERIMENT -> R.string.project_status_experiment
    ProjectStatus.PAUSED -> R.string.project_status_paused
    ProjectStatus.ARCHIVED -> R.string.project_status_archived
}

@StringRes
fun WeeklyInsightCode.labelRes(): Int = when (this) {
    WeeklyInsightCode.INSUFFICIENT_DATA -> R.string.weekly_insight_insufficient
    WeeklyInsightCode.REDUCE_LOW_VALUE_TIME -> R.string.weekly_insight_reduce_low
    WeeklyInsightCode.INCREASE_HIGH_OUTCOME_WORK -> R.string.weekly_insight_increase_high
    WeeklyInsightCode.REVIEW_UNDERPERFORMING_PROJECT -> R.string.weekly_insight_review_project
    WeeklyInsightCode.LIMIT_EXPLORATION_TIME -> R.string.weekly_insight_limit_explore
    WeeklyInsightCode.HIGH_EXTENSION_RATE -> R.string.weekly_insight_extensions
    WeeklyInsightCode.BALANCED_EXECUTION -> R.string.weekly_insight_balanced
}
