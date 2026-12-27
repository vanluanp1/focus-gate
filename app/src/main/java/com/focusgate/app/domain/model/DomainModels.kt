package com.focusgate.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class DecisionWeights(
    val cashFlowWeight: Int = 30,
    val strategicWeight: Int = 25,
    val bottleneckWeight: Int = 20,
    val assetBuildingWeight: Int = 15,
    val necessityWeight: Int = 10
) {
    val total: Int
        get() = cashFlowWeight + strategicWeight + bottleneckWeight + assetBuildingWeight + necessityWeight

    fun isValid(): Boolean =
        cashFlowWeight >= 0 &&
            strategicWeight >= 0 &&
            bottleneckWeight >= 0 &&
            assetBuildingWeight >= 0 &&
            necessityWeight >= 0 &&
            total > 0

    companion object {
        val DEFAULT = DecisionWeights()
    }
}

@Serializable
data class TimeBudgetConfig(
    val cashFlowPercent: Int = 50,
    val growthAndAssetPercent: Int = 40,
    val explorationPercent: Int = 10,
    val dailyWorkTargetMinutes: Int = 360
) {
    val totalPercent: Int
        get() = cashFlowPercent + growthAndAssetPercent + explorationPercent

    companion object {
        val DEFAULT = TimeBudgetConfig()
    }
}

@Serializable
data class ReminderSettings(
    val midSessionEnabled: Boolean = true,
    val periodicEnabled: Boolean = false,
    val periodicIntervalMinutes: Int = 90,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 0,
    val quietEndHour: Int = 7,
    val quietEndMinute: Int = 0,
    val defaultExtensionMinutes: Int = 15,
    val soundEffectsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val soundProfile: FocusSoundProfile = FocusSoundProfile.FOCUS_CHIME,
    val customRingtoneUri: String? = null,
    val customRingtoneTitle: String = ""
) {
    companion object {
        val DEFAULT = ReminderSettings()
    }
}

@Serializable
data class ExerciseSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 17,
    val reminderMinute: Int = 30,
    val reminderDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val weeklyTargetDays: Int = 4
) {
    companion object {
        val DEFAULT = ExerciseSettings()
    }
}

data class UserPreferencesModel(
    val themeMode: ThemeMode = ThemeMode.LIQUID_GLASS,
    val language: AppLanguage = AppLanguage.VIETNAMESE,
    val decisionWeights: DecisionWeights = DecisionWeights.DEFAULT,
    val timeBudget: TimeBudgetConfig = TimeBudgetConfig.DEFAULT,
    val reminderSettings: ReminderSettings = ReminderSettings.DEFAULT,
    val exerciseSettings: ExerciseSettings = ExerciseSettings.DEFAULT,
    val defaultSeedCompleted: Boolean = false
)

data class DecisionInput(
    val cashFlow: CashFlowAnswer,
    val strategicAlignment: TriStateAnswer,
    val assetBuilding: TriStateAnswer,
    val solvesBottleneck: TriStateAnswer,
    val necessity: NecessityAnswer,
    val expectedOutcome: String,
    val isPersonalRecovery: Boolean = false
)

data class OutcomeSpecificityCheck(
    val isSpecific: Boolean,
    val isEmpty: Boolean,
    val matchedVaguePhrase: String? = null
)

data class DecisionResult(
    val score: Int?,
    val tier: DecisionTier,
    val suggestedCategory: WorkCategory,
    val isNonFinancialFlow: Boolean,
    val reasonCodes: List<DecisionReasonCode>,
    val outcomeCheck: OutcomeSpecificityCheck
)

data class SessionClockSnapshot(
    val activeElapsedSeconds: Long,
    val remainingSeconds: Long,
    val overtimeSeconds: Long,
    val totalCommittedSeconds: Long,
    val isExpired: Boolean,
    val progressFraction: Float
)

data class CurrencyIncomeBreakdown(
    val currency: CurrencyCode,
    val received: Double = 0.0,
    val earnedUnpaid: Double = 0.0,
    val projectedUnconfirmed: Double = 0.0
) {
    val confirmedTotal: Double
        get() = received + earnedUnpaid
}

data class IncomeSummary(
    val vnd: CurrencyIncomeBreakdown = CurrencyIncomeBreakdown(CurrencyCode.VND),
    val usd: CurrencyIncomeBreakdown = CurrencyIncomeBreakdown(CurrencyCode.USD)
) {
    val hasAnyConfirmed: Boolean
        get() = vnd.confirmedTotal > 0.0 || usd.confirmedTotal > 0.0

    val hasAnyPending: Boolean
        get() = vnd.earnedUnpaid > 0.0 || usd.earnedUnpaid > 0.0

    val hasAnyProjected: Boolean
        get() = vnd.projectedUnconfirmed > 0.0 || usd.projectedUnconfirmed > 0.0
}

data class CategoryDuration(
    val category: WorkCategory,
    val seconds: Long,
    val shareOfWorkTime: Float
)

data class ProjectAnalytics(
    val projectId: String,
    val projectName: String,
    val colorHex: Long,
    val totalWorkSeconds: Long,
    val sessionCount: Int,
    val achievedCount: Int,
    val income: IncomeSummary
)

data class TimeBudgetBucketStatus(
    val targetPercent: Int,
    val targetSeconds: Long,
    val actualSeconds: Long,
    val remainingSeconds: Long,
    val actualShareOfWork: Float,
    val isOverBudget: Boolean
)

data class TimeBudgetStatus(
    val totalWorkSeconds: Long,
    val excludedPersonalSeconds: Long,
    val cashFlow: TimeBudgetBucketStatus,
    val growthAndAsset: TimeBudgetBucketStatus,
    val exploration: TimeBudgetBucketStatus,
    val explorationDailyCapMinutes: Int?,
    val isExplorationOverLimit: Boolean
)

data class AnalyticsSummary(
    val range: AnalyticsRange,
    val totalWorkSeconds: Long,
    val totalPersonalRecoverySeconds: Long,
    val totalPlannedWorkSeconds: Long,
    val completedSessionCount: Int,
    val reviewedSessionCount: Int,
    val achievedSessionCount: Int,
    val partialSessionCount: Int,
    val notAchievedSessionCount: Int,
    val eliminatedTaskCount: Int,
    val somedayTaskCount: Int,
    val delegatedTaskCount: Int,
    val extensionCount: Int,
    val taskSwitchCount: Int,
    val categoryDurations: List<CategoryDuration>,
    val cashFlowRatio: Float,
    val assetBuildingRatio: Float,
    val explorationRatio: Float,
    val unclearValueSeconds: Long,
    val outcomeCompletionRate: Float?,
    val highValueWorkRatio: Float?,
    val actualToPlannedRatio: Float?,
    val income: IncomeSummary,
    val revenuePerWorkingHourVnd: Double?,
    val revenuePerWorkingHourUsd: Double?,
    val projectBreakdown: List<ProjectAnalytics>,
    val hasSufficientWorkData: Boolean
)

data class WeeklyTaskAlert(
    val taskTitle: String,
    val count: Int
)

data class WeeklySummary(
    val analytics: AnalyticsSummary,
    val topValueProject: ProjectAnalytics?,
    val mostTimeConsumingProject: ProjectAnalytics?,
    val frequentlyUnmetTasks: List<WeeklyTaskAlert>,
    val frequentlyExtendedTasks: List<WeeklyTaskAlert>,
    val explorationToExecutionRatio: Float?,
    val achievedGoalsCount: Int,
    val totalGoalsCount: Int,
    val insights: List<WeeklyInsightCode>
)
