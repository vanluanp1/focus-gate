package com.focusgate.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class WorkCategory {
    CASH_FLOW,
    GROWTH,
    ASSET_BUILDING,
    MAINTENANCE,
    EXPLORATION,
    POTENTIAL_NOISE,
    PERSONAL_RECOVERY;

    val isWorkCategory: Boolean
        get() = this != PERSONAL_RECOVERY
}

@Serializable
enum class TaskStatus {
    IN_PROGRESS,
    COMPLETED,
    SOMEDAY,
    DELEGATED,
    ELIMINATED
}

@Serializable
enum class ProjectStatus {
    ACTIVE,
    MAINTENANCE,
    EXPERIMENT,
    PAUSED,
    ARCHIVED
}

@Serializable
enum class SessionStatus {
    RUNNING,
    PAUSED,
    AWAITING_REVIEW,
    COMPLETED,
    ENDED_EARLY
}

@Serializable
enum class OutcomeResult {
    ACHIEVED,
    PARTIAL,
    NOT_ACHIEVED,
    NO_LONGER_NEEDED
}

@Serializable
enum class ActualValueType {
    GENERATED_INCOME,
    CREATED_REVENUE_OPPORTUNITY,
    BUILT_ASSET,
    USEFUL_KNOWLEDGE,
    NECESSARY_OBLIGATION,
    NO_CLEAR_VALUE
}

@Serializable
enum class IncomeStatus {
    RECEIVED,
    EARNED_UNPAID,
    PROJECTED_UNCONFIRMED;

    val isConfirmedEarned: Boolean
        get() = this == RECEIVED || this == EARNED_UNPAID
}

@Serializable
enum class CurrencyCode {
    VND,
    USD
}

@Serializable
enum class ReflectionChoice {
    YES,
    YES_LESS_TIME,
    NO
}

@Serializable
enum class ExtensionReason {
    OUTCOME_NOT_MET,
    NECESSARY_WORK_AROSE,
    INACCURATE_ESTIMATE,
    OVER_OPTIMIZING,
    OTHER
}

@Serializable
enum class CashFlowAnswer {
    DIRECT_CLEAR,
    FUTURE_POTENTIAL,
    NONE,
    UNKNOWN
}

@Serializable
enum class TriStateAnswer {
    YES,
    NO,
    UNCLEAR
}

@Serializable
enum class NecessityAnswer {
    NEED_NOW,
    CAN_WAIT,
    CAN_DELEGATE,
    CAN_ELIMINATE
}

@Serializable
enum class DecisionTier {
    HIGH_VALUE,
    STRATEGIC_WORK,
    RECONSIDER,
    POTENTIAL_NOISE,
    PERSONAL_RECOVERY
}

@Serializable
enum class ThemeMode {
    LIQUID_GLASS,
    LIGHT,
    DARK,
    SYSTEM
}

@Serializable
enum class AppLanguage(val tag: String) {
    VIETNAMESE("vi"),
    ENGLISH("en")
}

@Serializable
enum class FocusSoundProfile {
    FOCUS_CHIME,
    ATTENTIVE_BELL,
    SYSTEM_RINGTONE,
    SILENT
}

@Serializable
enum class AnalyticsRange {
    DAY,
    WEEK,
    MONTH
}

@Serializable
enum class DecisionReasonCode {
    PERSONAL_RECOVERY_EXEMPT,
    DIRECT_CASH_FLOW,
    FUTURE_CASH_FLOW,
    NO_DIRECT_CASH_FLOW,
    STRATEGIC_ALIGNED,
    NOT_STRATEGIC_ALIGNED,
    SOLVES_BOTTLENECK,
    BUILDS_LONG_TERM_ASSET,
    URGENT_NOW,
    CAN_DEFER_OR_DELEGATE,
    SUGGEST_ELIMINATE,
    VAGUE_OUTCOME_WARNING
}

@Serializable
enum class WeeklyInsightCode {
    INSUFFICIENT_DATA,
    REDUCE_LOW_VALUE_TIME,
    INCREASE_HIGH_OUTCOME_WORK,
    REVIEW_UNDERPERFORMING_PROJECT,
    LIMIT_EXPLORATION_TIME,
    HIGH_EXTENSION_RATE,
    BALANCED_EXECUTION
}
