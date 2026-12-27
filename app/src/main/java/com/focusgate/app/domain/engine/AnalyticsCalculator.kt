package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.AnalyticsRange
import com.focusgate.app.domain.model.AnalyticsSummary
import com.focusgate.app.domain.model.CategoryDuration
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.CurrencyIncomeBreakdown
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.IncomeSummary
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ProjectAnalytics
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.WeeklyInsightCode
import com.focusgate.app.domain.model.WeeklySummary
import com.focusgate.app.domain.model.WeeklyTaskAlert
import com.focusgate.app.domain.model.WorkCategory
import javax.inject.Inject
import javax.inject.Singleton

data class SessionAnalyticsRecord(
    val sessionId: String,
    val taskId: String,
    val taskTitle: String,
    val projectId: String?,
    val category: WorkCategory,
    val assessmentScore: Int?,
    val startedAtMillis: Long,
    val plannedSeconds: Long,
    val activeSeconds: Long,
    val extensionCount: Int,
    val outcomeResult: OutcomeResult?,
    val actualValueType: ActualValueType?
)

data class TaskStatusRecord(
    val taskId: String,
    val status: TaskStatus
)

data class IncomeAnalyticsRecord(
    val recordId: String,
    val projectId: String?,
    val amount: Double,
    val currency: CurrencyCode,
    val status: IncomeStatus
)

data class ProjectMetaRecord(
    val projectId: String,
    val name: String,
    val colorHex: Long
)

data class DailyGoalCompletionRecord(
    val dateKey: String,
    val completedOutcomes: Int,
    val totalOutcomes: Int
)

/**
 * Pure analytics aggregation engine.
 * Guarantees:
 * - Personal & Recovery time is NEVER counted as wasted time or mixed into work efficiency ratios.
 * - Projected/unconfirmed income is NEVER added into confirmed/earned income or Revenue per Working Hour.
 * - Insufficient data is surfaced honestly instead of fabricating misleading metrics.
 */
@Singleton
class AnalyticsCalculator @Inject constructor() {

    fun summarizeIncome(records: List<IncomeAnalyticsRecord>): IncomeSummary {
        var vndReceived = 0.0
        var vndUnpaid = 0.0
        var vndProjected = 0.0
        var usdReceived = 0.0
        var usdUnpaid = 0.0
        var usdProjected = 0.0

        val uniqueRecords = records.distinctBy { it.recordId }
        for (record in uniqueRecords) {
            val safeAmount = record.amount.coerceAtLeast(0.0)
            when (record.currency) {
                CurrencyCode.VND -> when (record.status) {
                    IncomeStatus.RECEIVED -> vndReceived += safeAmount
                    IncomeStatus.EARNED_UNPAID -> vndUnpaid += safeAmount
                    IncomeStatus.PROJECTED_UNCONFIRMED -> vndProjected += safeAmount
                }
                CurrencyCode.USD -> when (record.status) {
                    IncomeStatus.RECEIVED -> usdReceived += safeAmount
                    IncomeStatus.EARNED_UNPAID -> usdUnpaid += safeAmount
                    IncomeStatus.PROJECTED_UNCONFIRMED -> usdProjected += safeAmount
                }
            }
        }

        return IncomeSummary(
            vnd = CurrencyIncomeBreakdown(
                currency = CurrencyCode.VND,
                received = vndReceived,
                earnedUnpaid = vndUnpaid,
                projectedUnconfirmed = vndProjected
            ),
            usd = CurrencyIncomeBreakdown(
                currency = CurrencyCode.USD,
                received = usdReceived,
                earnedUnpaid = usdUnpaid,
                projectedUnconfirmed = usdProjected
            )
        )
    }

    fun calculateAnalytics(
        range: AnalyticsRange,
        sessions: List<SessionAnalyticsRecord>,
        tasks: List<TaskStatusRecord>,
        incomes: List<IncomeAnalyticsRecord>,
        projects: List<ProjectMetaRecord>
    ): AnalyticsSummary {
        val uniqueSessions = sessions.distinctBy { it.sessionId }.sortedBy { it.startedAtMillis }
        val workSessions = uniqueSessions.filter { it.category.isWorkCategory }
        val personalSessions = uniqueSessions.filter { !it.category.isWorkCategory }

        val totalWorkSeconds = workSessions.sumOf { it.activeSeconds.coerceAtLeast(0L) }
        val totalPersonalSeconds = personalSessions.sumOf { it.activeSeconds.coerceAtLeast(0L) }
        val totalPlannedWorkSeconds = workSessions.sumOf { it.plannedSeconds.coerceAtLeast(0L) }

        val reviewedWorkSessions = workSessions.filter { it.outcomeResult != null }
        val achievedCount = reviewedWorkSessions.count { it.outcomeResult == OutcomeResult.ACHIEVED }
        val partialCount = reviewedWorkSessions.count { it.outcomeResult == OutcomeResult.PARTIAL }
        val notAchievedCount = reviewedWorkSessions.count { it.outcomeResult == OutcomeResult.NOT_ACHIEVED }

        val uniqueTasks = tasks.distinctBy { it.taskId }
        val eliminatedCount = uniqueTasks.count { it.status == TaskStatus.ELIMINATED }
        val somedayCount = uniqueTasks.count { it.status == TaskStatus.SOMEDAY }
        val delegatedCount = uniqueTasks.count { it.status == TaskStatus.DELEGATED }

        val extensionCount = uniqueSessions.sumOf { it.extensionCount.coerceAtLeast(0) }

        // Count transitions between different work tasks chronologically
        var taskSwitches = 0
        for (i in 1 until workSessions.size) {
            if (workSessions[i].taskId != workSessions[i - 1].taskId) {
                taskSwitches++
            }
        }

        val durationByCat = WorkCategory.entries.associateWith { cat ->
            uniqueSessions
                .filter { it.category == cat }
                .sumOf { it.activeSeconds.coerceAtLeast(0L) }
        }

        val categoryDurations = WorkCategory.entries.map { cat ->
            val secs = durationByCat[cat] ?: 0L
            val share = if (cat.isWorkCategory && totalWorkSeconds > 0L) {
                (secs.toFloat() / totalWorkSeconds.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            CategoryDuration(category = cat, seconds = secs, shareOfWorkTime = share)
        }

        val cashFlowSeconds = durationByCat[WorkCategory.CASH_FLOW] ?: 0L
        val assetSeconds = durationByCat[WorkCategory.ASSET_BUILDING] ?: 0L
        val explorationSeconds = durationByCat[WorkCategory.EXPLORATION] ?: 0L
        val unclearValueSeconds = workSessions
            .filter {
                it.category == WorkCategory.POTENTIAL_NOISE ||
                    it.actualValueType == ActualValueType.NO_CLEAR_VALUE
            }
            .sumOf { it.activeSeconds.coerceAtLeast(0L) }

        val cashFlowRatio = ratioOrZero(cashFlowSeconds, totalWorkSeconds)
        val assetRatio = ratioOrZero(assetSeconds, totalWorkSeconds)
        val explorationRatio = ratioOrZero(explorationSeconds, totalWorkSeconds)

        // Outcome Completion Rate: achieved / reviewed finished work sessions
        val outcomeCompletionRate = if (reviewedWorkSessions.isNotEmpty()) {
            achievedCount.toFloat() / reviewedWorkSessions.size.toFloat()
        } else {
            null
        }

        // High-Value Work Ratio: time spent on High Value (>= 80 score) work / total work time
        val scoredWorkSessions = workSessions.filter { it.assessmentScore != null }
        val scoredWorkSeconds = scoredWorkSessions.sumOf { it.activeSeconds.coerceAtLeast(0L) }
        val highValueWorkSeconds = scoredWorkSessions
            .filter { (it.assessmentScore ?: 0) >= HIGH_VALUE_THRESHOLD }
            .sumOf { it.activeSeconds.coerceAtLeast(0L) }
        val highValueWorkRatio = if (scoredWorkSeconds > 0L) {
            highValueWorkSeconds.toFloat() / scoredWorkSeconds.toFloat()
        } else {
            null
        }

        val actualToPlannedRatio = if (totalPlannedWorkSeconds > 0L) {
            totalWorkSeconds.toFloat() / totalPlannedWorkSeconds.toFloat()
        } else {
            null
        }

        val incomeSummary = summarizeIncome(incomes)

        // Revenue per Working Hour: confirmed earned income (RECEIVED + EARNED_UNPAID) / working hours.
        // Require >= 15 minutes of work time so tiny sessions don't generate distorted hourly numbers.
        val workingHours = totalWorkSeconds.toDouble() / 3600.0
        val revenuePerHourVnd = if (totalWorkSeconds >= MIN_SECONDS_FOR_HOURLY_RATE && incomeSummary.vnd.confirmedTotal > 0.0) {
            incomeSummary.vnd.confirmedTotal / workingHours
        } else {
            null
        }
        val revenuePerHourUsd = if (totalWorkSeconds >= MIN_SECONDS_FOR_HOURLY_RATE && incomeSummary.usd.confirmedTotal > 0.0) {
            incomeSummary.usd.confirmedTotal / workingHours
        } else {
            null
        }

        val projectById = projects.associateBy { it.projectId }
        val activeProjectIds = (workSessions.mapNotNull { it.projectId } + incomes.mapNotNull { it.projectId }).toSet()
        val projectBreakdown = activeProjectIds.mapNotNull { pid ->
            val meta = projectById[pid] ?: return@mapNotNull null
            val projSessions = workSessions.filter { it.projectId == pid }
            val projIncomes = incomes.filter { it.projectId == pid }
            ProjectAnalytics(
                projectId = pid,
                projectName = meta.name,
                colorHex = meta.colorHex,
                totalWorkSeconds = projSessions.sumOf { it.activeSeconds.coerceAtLeast(0L) },
                sessionCount = projSessions.size,
                achievedCount = projSessions.count { it.outcomeResult == OutcomeResult.ACHIEVED },
                income = summarizeIncome(projIncomes)
            )
        }.sortedByDescending { it.totalWorkSeconds }

        return AnalyticsSummary(
            range = range,
            totalWorkSeconds = totalWorkSeconds,
            totalPersonalRecoverySeconds = totalPersonalSeconds,
            totalPlannedWorkSeconds = totalPlannedWorkSeconds,
            completedSessionCount = uniqueSessions.size,
            reviewedSessionCount = reviewedWorkSessions.size,
            achievedSessionCount = achievedCount,
            partialSessionCount = partialCount,
            notAchievedSessionCount = notAchievedCount,
            eliminatedTaskCount = eliminatedCount,
            somedayTaskCount = somedayCount,
            delegatedTaskCount = delegatedCount,
            extensionCount = extensionCount,
            taskSwitchCount = taskSwitches,
            categoryDurations = categoryDurations,
            cashFlowRatio = cashFlowRatio,
            assetBuildingRatio = assetRatio,
            explorationRatio = explorationRatio,
            unclearValueSeconds = unclearValueSeconds,
            outcomeCompletionRate = outcomeCompletionRate,
            highValueWorkRatio = highValueWorkRatio,
            actualToPlannedRatio = actualToPlannedRatio,
            income = incomeSummary,
            revenuePerWorkingHourVnd = revenuePerHourVnd,
            revenuePerWorkingHourUsd = revenuePerHourUsd,
            projectBreakdown = projectBreakdown,
            hasSufficientWorkData = workSessions.isNotEmpty() && totalWorkSeconds >= 60L
        )
    }

    fun calculateWeeklySummary(
        sessions: List<SessionAnalyticsRecord>,
        tasks: List<TaskStatusRecord>,
        incomes: List<IncomeAnalyticsRecord>,
        projects: List<ProjectMetaRecord>,
        dailyGoals: List<DailyGoalCompletionRecord>
    ): WeeklySummary {
        val analytics = calculateAnalytics(
            range = AnalyticsRange.WEEK,
            sessions = sessions,
            tasks = tasks,
            incomes = incomes,
            projects = projects
        )

        val uniqueSessions = sessions.distinctBy { it.sessionId }.filter { it.category.isWorkCategory }

        val topValueProject = analytics.projectBreakdown.maxWithOrNull(
            compareBy<ProjectAnalytics>(
                { it.income.vnd.confirmedTotal + it.income.usd.confirmedTotal * 25000.0 },
                { it.achievedCount },
                { it.totalWorkSeconds }
            )
        )?.takeIf { it.income.hasAnyConfirmed || it.achievedCount > 0 }

        val mostTimeConsumingProject = analytics.projectBreakdown.maxByOrNull { it.totalWorkSeconds }

        val frequentlyUnmetTasks = uniqueSessions
            .filter { it.outcomeResult == OutcomeResult.NOT_ACHIEVED || it.outcomeResult == OutcomeResult.PARTIAL }
            .groupBy { it.taskTitle.trim() }
            .map { (title, list) -> WeeklyTaskAlert(taskTitle = title, count = list.size) }
            .sortedByDescending { it.count }
            .take(5)

        val frequentlyExtendedTasks = uniqueSessions
            .filter { it.extensionCount > 0 }
            .groupBy { it.taskTitle.trim() }
            .map { (title, list) -> WeeklyTaskAlert(taskTitle = title, count = list.sumOf { it.extensionCount }) }
            .sortedByDescending { it.count }
            .take(5)

        val explorationSeconds = analytics.categoryDurations
            .firstOrNull { it.category == WorkCategory.EXPLORATION }?.seconds ?: 0L
        val executionSeconds = (analytics.totalWorkSeconds - explorationSeconds).coerceAtLeast(0L)
        val explorationToExecutionRatio = if (executionSeconds > 0L) {
            explorationSeconds.toFloat() / executionSeconds.toFloat()
        } else if (explorationSeconds > 0L) {
            1f
        } else {
            null
        }

        val achievedGoals = dailyGoals.sumOf { it.completedOutcomes }
        val totalGoals = dailyGoals.sumOf { it.totalOutcomes }

        val insights = buildWeeklyInsights(analytics, uniqueSessions.size)

        return WeeklySummary(
            analytics = analytics,
            topValueProject = topValueProject,
            mostTimeConsumingProject = mostTimeConsumingProject,
            frequentlyUnmetTasks = frequentlyUnmetTasks,
            frequentlyExtendedTasks = frequentlyExtendedTasks,
            explorationToExecutionRatio = explorationToExecutionRatio,
            achievedGoalsCount = achievedGoals,
            totalGoalsCount = totalGoals,
            insights = insights
        )
    }

    private fun buildWeeklyInsights(
        analytics: AnalyticsSummary,
        workSessionCount: Int
    ): List<WeeklyInsightCode> {
        if (!analytics.hasSufficientWorkData || workSessionCount < 2) {
            return listOf(WeeklyInsightCode.INSUFFICIENT_DATA)
        }

        val codes = mutableListOf<WeeklyInsightCode>()

        if (analytics.explorationRatio > 0.20f) {
            codes += WeeklyInsightCode.LIMIT_EXPLORATION_TIME
        }
        val unclearRatio = ratioOrZero(analytics.unclearValueSeconds, analytics.totalWorkSeconds)
        if (unclearRatio > 0.20f) {
            codes += WeeklyInsightCode.REDUCE_LOW_VALUE_TIME
        }
        if (analytics.extensionCount >= workSessionCount && analytics.extensionCount >= 3) {
            codes += WeeklyInsightCode.HIGH_EXTENSION_RATE
        }
        if ((analytics.outcomeCompletionRate ?: 0f) >= 0.70f && (analytics.highValueWorkRatio ?: 0f) >= 0.50f) {
            codes += WeeklyInsightCode.INCREASE_HIGH_OUTCOME_WORK
        }
        val lowYieldProject = analytics.projectBreakdown.firstOrNull {
            it.totalWorkSeconds >= 3600L && it.achievedCount == 0 && !it.income.hasAnyConfirmed
        }
        if (lowYieldProject != null) {
            codes += WeeklyInsightCode.REVIEW_UNDERPERFORMING_PROJECT
        }

        if (codes.isEmpty()) {
            codes += WeeklyInsightCode.BALANCED_EXECUTION
        }

        return codes.take(3)
    }

    private fun ratioOrZero(numerator: Long, denominator: Long): Float {
        if (denominator <= 0L) return 0f
        return (numerator.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        const val HIGH_VALUE_THRESHOLD = 80
        const val MIN_SECONDS_FOR_HOURLY_RATE = 900L // 15 minutes
    }
}
