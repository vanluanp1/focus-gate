package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.AnalyticsRange
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.WeeklyInsightCode
import com.focusgate.app.domain.model.WorkCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorTest {

    private val calculator = AnalyticsCalculator()

    @Test
    fun `projected income is never added to confirmed income or revenue per hour`() {
        val incomes = listOf(
            IncomeAnalyticsRecord("i1", "p1", 500_000.0, CurrencyCode.VND, IncomeStatus.RECEIVED),
            IncomeAnalyticsRecord("i2", "p1", 300_000.0, CurrencyCode.VND, IncomeStatus.EARNED_UNPAID),
            IncomeAnalyticsRecord("i3", "p1", 2_000_000.0, CurrencyCode.VND, IncomeStatus.PROJECTED_UNCONFIRMED),
            IncomeAnalyticsRecord("i4", "p1", 40.0, CurrencyCode.USD, IncomeStatus.RECEIVED),
            // Duplicate ID should be ignored
            IncomeAnalyticsRecord("i1", "p1", 500_000.0, CurrencyCode.VND, IncomeStatus.RECEIVED)
        )

        val summary = calculator.summarizeIncome(incomes)

        assertEquals(500_000.0, summary.vnd.received, 0.01)
        assertEquals(300_000.0, summary.vnd.earnedUnpaid, 0.01)
        assertEquals(800_000.0, summary.vnd.confirmedTotal, 0.01)
        assertEquals(2_000_000.0, summary.vnd.projectedUnconfirmed, 0.01)
        assertEquals(40.0, summary.usd.confirmedTotal, 0.01)
    }

    @Test
    fun `analytics excludes personal recovery from work hours and calculates rates accurately`() {
        val sessions = listOf(
            SessionAnalyticsRecord(
                sessionId = "s1",
                taskId = "t1",
                taskTitle = "Deliver client sprint milestone",
                projectId = "p1",
                category = WorkCategory.CASH_FLOW,
                assessmentScore = 90,
                startedAtMillis = 1000L,
                plannedSeconds = 3600L,
                activeSeconds = 3600L, // 1 hour
                extensionCount = 0,
                outcomeResult = OutcomeResult.ACHIEVED,
                actualValueType = ActualValueType.GENERATED_INCOME
            ),
            SessionAnalyticsRecord(
                sessionId = "s2",
                taskId = "t2",
                taskTitle = "Research AI tools",
                projectId = "p2",
                category = WorkCategory.EXPLORATION,
                assessmentScore = 45,
                startedAtMillis = 5000L,
                plannedSeconds = 1800L,
                activeSeconds = 3600L, // 1 hour
                extensionCount = 2,
                outcomeResult = OutcomeResult.NOT_ACHIEVED,
                actualValueType = ActualValueType.NO_CLEAR_VALUE
            ),
            SessionAnalyticsRecord(
                sessionId = "s3",
                taskId = "t3",
                taskTitle = "Evening walk & rest",
                projectId = null,
                category = WorkCategory.PERSONAL_RECOVERY,
                assessmentScore = null,
                startedAtMillis = 9000L,
                plannedSeconds = 1800L,
                activeSeconds = 1800L, // 30m personal — excluded from work
                extensionCount = 0,
                outcomeResult = OutcomeResult.ACHIEVED,
                actualValueType = ActualValueType.NECESSARY_OBLIGATION
            )
        )

        val tasks = listOf(
            TaskStatusRecord("t1", TaskStatus.COMPLETED),
            TaskStatusRecord("t2", TaskStatus.COMPLETED),
            TaskStatusRecord("t4", TaskStatus.ELIMINATED)
        )
        val incomes = listOf(
            IncomeAnalyticsRecord("i1", "p1", 40.0, CurrencyCode.USD, IncomeStatus.RECEIVED),
            IncomeAnalyticsRecord("i2", "p1", 100.0, CurrencyCode.USD, IncomeStatus.PROJECTED_UNCONFIRMED)
        )
        val projects = listOf(
            ProjectMetaRecord("p1", "Client Delivery", 0xFF16A34A),
            ProjectMetaRecord("p2", "AI Research", 0xFF475569)
        )

        val result = calculator.calculateAnalytics(
            range = AnalyticsRange.DAY,
            sessions = sessions,
            tasks = tasks,
            incomes = incomes,
            projects = projects
        )

        assertTrue(result.hasSufficientWorkData)
        assertEquals(7200L, result.totalWorkSeconds) // 2h work only
        assertEquals(1800L, result.totalPersonalRecoverySeconds)
        assertEquals(0.5f, result.outcomeCompletionRate!!, 0.001f) // 1 of 2 work sessions achieved
        assertEquals(0.5f, result.highValueWorkRatio!!, 0.001f) // 1h high value / 2h work
        assertEquals(20.0, result.revenuePerWorkingHourUsd!!, 0.01) // $40 / 2h = $20/h (projected $100 excluded!)
        assertNull(result.revenuePerWorkingHourVnd)
        assertEquals(1, result.taskSwitchCount)
        assertEquals(1, result.eliminatedTaskCount)
        assertEquals(2, result.extensionCount)
        assertEquals(3600L, result.unclearValueSeconds) // Personal recovery NOT counted as unclear/wasted!
    }

    @Test
    fun `empty data reports insufficient data cleanly`() {
        val result = calculator.calculateAnalytics(
            range = AnalyticsRange.WEEK,
            sessions = emptyList(),
            tasks = emptyList(),
            incomes = emptyList(),
            projects = emptyList()
        )

        assertFalse(result.hasSufficientWorkData)
        assertNull(result.outcomeCompletionRate)
        assertNull(result.revenuePerWorkingHourVnd)
        assertNull(result.revenuePerWorkingHourUsd)

        val weekly = calculator.calculateWeeklySummary(
            sessions = emptyList(),
            tasks = emptyList(),
            incomes = emptyList(),
            projects = emptyList(),
            dailyGoals = emptyList()
        )
        assertEquals(listOf(WeeklyInsightCode.INSUFFICIENT_DATA), weekly.insights)
    }
}
