package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.DecisionInput
import com.focusgate.app.domain.model.DecisionReasonCode
import com.focusgate.app.domain.model.DecisionResult
import com.focusgate.app.domain.model.DecisionTier
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.OutcomeSpecificityCheck
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.domain.model.WorkCategory
import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class DecisionEngine @Inject constructor() {

    fun evaluate(
        input: DecisionInput,
        weights: DecisionWeights = DecisionWeights.DEFAULT
    ): DecisionResult {
        val outcomeCheck = checkOutcomeSpecificity(input.expectedOutcome)

        // Personal, health, rest, family, and essential obligations use a dedicated non-financial flow.
        if (input.isPersonalRecovery) {
            return DecisionResult(
                score = null,
                tier = DecisionTier.PERSONAL_RECOVERY,
                suggestedCategory = WorkCategory.PERSONAL_RECOVERY,
                isNonFinancialFlow = true,
                reasonCodes = listOf(DecisionReasonCode.PERSONAL_RECOVERY_EXEMPT),
                outcomeCheck = outcomeCheck
            )
        }

        val effectiveWeights = if (weights.isValid()) weights else DecisionWeights.DEFAULT
        val totalWeight = effectiveWeights.total.toDouble()

        val cashFlowRatio = when (input.cashFlow) {
            CashFlowAnswer.DIRECT_CLEAR -> 1.0
            CashFlowAnswer.FUTURE_POTENTIAL -> 0.55
            CashFlowAnswer.UNKNOWN -> 0.20
            CashFlowAnswer.NONE -> 0.0
        }
        val strategicRatio = triStateFactor(input.strategicAlignment)
        val bottleneckRatio = triStateFactor(input.solvesBottleneck)
        val assetRatio = triStateFactor(input.assetBuilding)
        val necessityRatio = when (input.necessity) {
            NecessityAnswer.NEED_NOW -> 1.0
            NecessityAnswer.CAN_WAIT -> 0.45
            NecessityAnswer.CAN_DELEGATE -> 0.25
            NecessityAnswer.CAN_ELIMINATE -> 0.0
        }

        val weightedSum =
            cashFlowRatio * effectiveWeights.cashFlowWeight +
                strategicRatio * effectiveWeights.strategicWeight +
                bottleneckRatio * effectiveWeights.bottleneckWeight +
                assetRatio * effectiveWeights.assetBuildingWeight +
                necessityRatio * effectiveWeights.necessityWeight

        val score = ((weightedSum / totalWeight) * 100.0).roundToInt().coerceIn(0, 100)

        val tier = when {
            score >= 80 -> DecisionTier.HIGH_VALUE
            score >= 60 -> DecisionTier.STRATEGIC_WORK
            score >= 40 -> DecisionTier.RECONSIDER
            else -> DecisionTier.POTENTIAL_NOISE
        }

        val suggestedCategory = suggestCategory(input, score)
        val reasons = buildReasons(input, outcomeCheck)

        return DecisionResult(
            score = score,
            tier = tier,
            suggestedCategory = suggestedCategory,
            isNonFinancialFlow = false,
            reasonCodes = reasons,
            outcomeCheck = outcomeCheck
        )
    }

    fun checkOutcomeSpecificity(rawOutcome: String): OutcomeSpecificityCheck {
        val trimmed = rawOutcome.trim()
        if (trimmed.isEmpty()) {
            return OutcomeSpecificityCheck(isSpecific = false, isEmpty = true)
        }

        val normalized = normalizeForMatch(trimmed)
        for (phrase in VAGUE_PHRASES) {
            if (normalized == phrase || normalized.startsWith("$phrase ") || normalized.contains(" $phrase")) {
                // Flag vague exploration/tinkering phrases unless user gave a measurable target (number)
                val words = normalized.split(" ").filter { it.isNotBlank() }
                val hasNumber = normalized.any { it.isDigit() }
                if (!hasNumber && words.size <= 10) {
                    return OutcomeSpecificityCheck(
                        isSpecific = false,
                        isEmpty = false,
                        matchedVaguePhrase = phrase
                    )
                }
            }
        }

        val wordCount = normalized.split(" ").count { it.isNotBlank() }
        if (wordCount < 2 && trimmed.length < 10) {
            return OutcomeSpecificityCheck(isSpecific = false, isEmpty = false)
        }

        return OutcomeSpecificityCheck(isSpecific = true, isEmpty = false)
    }

    private fun suggestCategory(input: DecisionInput, score: Int): WorkCategory {
        if (input.necessity == NecessityAnswer.CAN_ELIMINATE || score < 40) {
            if (input.cashFlow == CashFlowAnswer.UNKNOWN &&
                input.strategicAlignment != TriStateAnswer.YES &&
                input.assetBuilding != TriStateAnswer.YES
            ) {
                return WorkCategory.POTENTIAL_NOISE
            }
            if (score < 30) {
                return WorkCategory.POTENTIAL_NOISE
            }
        }

        return when {
            input.cashFlow == CashFlowAnswer.DIRECT_CLEAR -> WorkCategory.CASH_FLOW
            input.cashFlow == CashFlowAnswer.FUTURE_POTENTIAL &&
                (input.strategicAlignment == TriStateAnswer.YES || input.solvesBottleneck == TriStateAnswer.YES) ->
                WorkCategory.GROWTH
            input.assetBuilding == TriStateAnswer.YES -> WorkCategory.ASSET_BUILDING
            input.necessity == NecessityAnswer.NEED_NOW &&
                (input.solvesBottleneck == TriStateAnswer.YES || input.strategicAlignment == TriStateAnswer.YES) ->
                WorkCategory.MAINTENANCE
            input.cashFlow == CashFlowAnswer.UNKNOWN ||
                input.strategicAlignment == TriStateAnswer.UNCLEAR -> WorkCategory.EXPLORATION
            score < 40 -> WorkCategory.POTENTIAL_NOISE
            else -> WorkCategory.MAINTENANCE
        }
    }

    private fun buildReasons(
        input: DecisionInput,
        outcomeCheck: OutcomeSpecificityCheck
    ): List<DecisionReasonCode> {
        val reasons = mutableListOf<DecisionReasonCode>()

        when (input.cashFlow) {
            CashFlowAnswer.DIRECT_CLEAR -> reasons += DecisionReasonCode.DIRECT_CASH_FLOW
            CashFlowAnswer.FUTURE_POTENTIAL -> reasons += DecisionReasonCode.FUTURE_CASH_FLOW
            CashFlowAnswer.NONE -> reasons += DecisionReasonCode.NO_DIRECT_CASH_FLOW
            CashFlowAnswer.UNKNOWN -> Unit
        }

        when (input.strategicAlignment) {
            TriStateAnswer.YES -> reasons += DecisionReasonCode.STRATEGIC_ALIGNED
            TriStateAnswer.NO -> reasons += DecisionReasonCode.NOT_STRATEGIC_ALIGNED
            TriStateAnswer.UNCLEAR -> Unit
        }

        if (input.solvesBottleneck == TriStateAnswer.YES) {
            reasons += DecisionReasonCode.SOLVES_BOTTLENECK
        }

        if (input.assetBuilding == TriStateAnswer.YES) {
            reasons += DecisionReasonCode.BUILDS_LONG_TERM_ASSET
        }

        when (input.necessity) {
            NecessityAnswer.NEED_NOW -> reasons += DecisionReasonCode.URGENT_NOW
            NecessityAnswer.CAN_WAIT, NecessityAnswer.CAN_DELEGATE ->
                reasons += DecisionReasonCode.CAN_DEFER_OR_DELEGATE
            NecessityAnswer.CAN_ELIMINATE -> reasons += DecisionReasonCode.SUGGEST_ELIMINATE
        }

        if (!outcomeCheck.isSpecific) {
            reasons += DecisionReasonCode.VAGUE_OUTCOME_WARNING
        }

        return reasons.take(4)
    }

    private fun triStateFactor(answer: TriStateAnswer): Double = when (answer) {
        TriStateAnswer.YES -> 1.0
        TriStateAnswer.UNCLEAR -> 0.35
        TriStateAnswer.NO -> 0.0
    }

    private fun normalizeForMatch(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(DIACRITICS_REGEX, "")
            .replace('đ', 'd')
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        private val VAGUE_PHRASES = listOf(
            "nghien cuu them",
            "tim hieu them",
            "toi uu them",
            "xem thu",
            "lam them",
            "tham khao them",
            "doc them",
            "cai thien them",
            "research more",
            "explore more",
            "optimize more",
            "look into",
            "check out",
            "work on it",
            "do more"
        )
    }
}
