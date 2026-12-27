package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.TimeBudgetConfig
import com.focusgate.app.domain.model.WorkCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeBudgetCalculatorTest {

    private val calculator = TimeBudgetCalculator()

    @Test
    fun `personal recovery is strictly excluded from work budget totals`() {
        val durations = mapOf(
            WorkCategory.CASH_FLOW to 3600L,        // 60m
            WorkCategory.GROWTH to 1800L,           // 30m
            WorkCategory.ASSET_BUILDING to 1800L,   // 30m
            WorkCategory.EXPLORATION to 1200L,      // 20m
            WorkCategory.PERSONAL_RECOVERY to 7200L // 120m personal
        )

        val status = calculator.calculate(
            durationsByCategory = durations,
            config = TimeBudgetConfig(
                cashFlowPercent = 50,
                growthAndAssetPercent = 40,
                explorationPercent = 10,
                dailyWorkTargetMinutes = 360 // 6h = 21600s
            ),
            dailyExplorationCapMinutes = 30,
            daysInPeriod = 1
        )

        // Work total = 60 + 30 + 30 + 20 = 140m = 8400s (personal 7200s excluded)
        assertEquals(8400L, status.totalWorkSeconds)
        assertEquals(7200L, status.excludedPersonalSeconds)
        assertEquals(3600L, status.cashFlow.actualSeconds)
        assertEquals(3600L, status.growthAndAsset.actualSeconds)
        assertEquals(1200L, status.exploration.actualSeconds)
        assertEquals(600L, status.exploration.remainingSeconds) // 30m cap - 20m used = 10m
        assertFalse(status.isExplorationOverLimit)
    }

    @Test
    fun `exceeding daily exploration cap flags soft warning`() {
        val durations = mapOf(
            WorkCategory.CASH_FLOW to 1800L,
            WorkCategory.EXPLORATION to 2400L // 40m > 30m cap
        )

        val status = calculator.calculate(
            durationsByCategory = durations,
            config = TimeBudgetConfig.DEFAULT,
            dailyExplorationCapMinutes = 30,
            daysInPeriod = 1
        )

        assertTrue(status.isExplorationOverLimit)
        assertEquals(0L, status.exploration.remainingSeconds)
    }
}
