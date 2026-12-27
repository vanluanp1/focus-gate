package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.TimeBudgetBucketStatus
import com.focusgate.app.domain.model.TimeBudgetConfig
import com.focusgate.app.domain.model.TimeBudgetStatus
import com.focusgate.app.domain.model.WorkCategory
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Computes Time Budget allocation across Cash Flow, Growth & Asset Building,
 * and Exploration. Personal & Recovery time is strictly excluded from work budgets.
 */
@Singleton
class TimeBudgetCalculator @Inject constructor() {

    fun calculate(
        durationsByCategory: Map<WorkCategory, Long>,
        config: TimeBudgetConfig,
        dailyExplorationCapMinutes: Int? = null,
        daysInPeriod: Int = 1
    ): TimeBudgetStatus {
        val personalSeconds = durationsByCategory[WorkCategory.PERSONAL_RECOVERY]?.coerceAtLeast(0L) ?: 0L
        val cashFlowSeconds = durationsByCategory[WorkCategory.CASH_FLOW]?.coerceAtLeast(0L) ?: 0L
        val growthAndAssetSeconds =
            (durationsByCategory[WorkCategory.GROWTH]?.coerceAtLeast(0L) ?: 0L) +
                (durationsByCategory[WorkCategory.ASSET_BUILDING]?.coerceAtLeast(0L) ?: 0L)
        val explorationSeconds = durationsByCategory[WorkCategory.EXPLORATION]?.coerceAtLeast(0L) ?: 0L
        val maintenanceSeconds = durationsByCategory[WorkCategory.MAINTENANCE]?.coerceAtLeast(0L) ?: 0L
        val noiseSeconds = durationsByCategory[WorkCategory.POTENTIAL_NOISE]?.coerceAtLeast(0L) ?: 0L

        val totalWorkSeconds =
            cashFlowSeconds + growthAndAssetSeconds + explorationSeconds + maintenanceSeconds + noiseSeconds

        val safeDays = daysInPeriod.coerceAtLeast(1)
        val targetWorkSeconds = (config.dailyWorkTargetMinutes.coerceAtLeast(60) * 60L) * safeDays
        val denominatorPercent = config.totalPercent.coerceAtLeast(1)

        val cashFlowTarget = (targetWorkSeconds * config.cashFlowPercent) / denominatorPercent
        val growthTarget = (targetWorkSeconds * config.growthAndAssetPercent) / denominatorPercent
        val defaultExplorationTarget = (targetWorkSeconds * config.explorationPercent) / denominatorPercent
        val effectiveExplorationTarget = if (daysInPeriod == 1 && dailyExplorationCapMinutes != null && dailyExplorationCapMinutes > 0) {
            dailyExplorationCapMinutes * 60L
        } else {
            defaultExplorationTarget
        }

        val cashFlowBucket = buildBucket(
            targetPercent = config.cashFlowPercent,
            targetSeconds = cashFlowTarget,
            actualSeconds = cashFlowSeconds,
            totalWorkSeconds = totalWorkSeconds
        )
        val growthBucket = buildBucket(
            targetPercent = config.growthAndAssetPercent,
            targetSeconds = growthTarget,
            actualSeconds = growthAndAssetSeconds,
            totalWorkSeconds = totalWorkSeconds
        )
        val explorationBucket = buildBucket(
            targetPercent = config.explorationPercent,
            targetSeconds = effectiveExplorationTarget,
            actualSeconds = explorationSeconds,
            totalWorkSeconds = totalWorkSeconds
        )

        return TimeBudgetStatus(
            totalWorkSeconds = totalWorkSeconds,
            excludedPersonalSeconds = personalSeconds,
            cashFlow = cashFlowBucket,
            growthAndAsset = growthBucket,
            exploration = explorationBucket,
            explorationDailyCapMinutes = dailyExplorationCapMinutes,
            isExplorationOverLimit = explorationSeconds > effectiveExplorationTarget && effectiveExplorationTarget > 0L
        )
    }

    private fun buildBucket(
        targetPercent: Int,
        targetSeconds: Long,
        actualSeconds: Long,
        totalWorkSeconds: Long
    ): TimeBudgetBucketStatus {
        val share = if (totalWorkSeconds > 0L) {
            (actualSeconds.toFloat() / totalWorkSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        return TimeBudgetBucketStatus(
            targetPercent = targetPercent,
            targetSeconds = targetSeconds,
            actualSeconds = actualSeconds,
            remainingSeconds = (targetSeconds - actualSeconds).coerceAtLeast(0L),
            actualShareOfWork = share,
            isOverBudget = actualSeconds > targetSeconds && targetSeconds > 0L
        )
    }
}
