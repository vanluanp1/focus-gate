package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.DecisionInput
import com.focusgate.app.domain.model.DecisionReasonCode
import com.focusgate.app.domain.model.DecisionTier
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.domain.model.WorkCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DecisionEngineTest {

    private val engine = DecisionEngine()

    @Test
    fun `max answers produce 100 score High Value and Cash Flow category`() {
        val result = engine.evaluate(
            DecisionInput(
                cashFlow = CashFlowAnswer.DIRECT_CLEAR,
                strategicAlignment = TriStateAnswer.YES,
                assetBuilding = TriStateAnswer.YES,
                solvesBottleneck = TriStateAnswer.YES,
                necessity = NecessityAnswer.NEED_NOW,
                expectedOutcome = "Hoàn thành 2 hạng mục bàn giao có doanh thu"
            )
        )

        assertEquals(100, result.score)
        assertEquals(DecisionTier.HIGH_VALUE, result.tier)
        assertEquals(WorkCategory.CASH_FLOW, result.suggestedCategory)
        assertFalse(result.isNonFinancialFlow)
        assertTrue(result.outcomeCheck.isSpecific)
        assertTrue(result.reasonCodes.contains(DecisionReasonCode.DIRECT_CASH_FLOW))
    }

    @Test
    fun `strategic work falls in 60 to 79 range with Growth suggestion`() {
        val result = engine.evaluate(
            DecisionInput(
                cashFlow = CashFlowAnswer.FUTURE_POTENTIAL, // 0.55 * 30 = 16.5
                strategicAlignment = TriStateAnswer.YES,   // 1.0 * 25 = 25
                solvesBottleneck = TriStateAnswer.YES,     // 1.0 * 20 = 20
                assetBuilding = TriStateAnswer.UNCLEAR,    // 0.35 * 15 = 5.25
                necessity = NecessityAnswer.NEED_NOW,      // 1.0 * 10 = 10 -> total 76.75 -> 77
                expectedOutcome = "Hoàn thiện và kiểm tra quy trình đăng ký người dùng"
            )
        )

        assertEquals(77, result.score)
        assertEquals(DecisionTier.STRATEGIC_WORK, result.tier)
        assertEquals(WorkCategory.GROWTH, result.suggestedCategory)
    }

    @Test
    fun `low answers produce Potential Noise and include reasons`() {
        val result = engine.evaluate(
            DecisionInput(
                cashFlow = CashFlowAnswer.NONE,
                strategicAlignment = TriStateAnswer.NO,
                assetBuilding = TriStateAnswer.NO,
                solvesBottleneck = TriStateAnswer.NO,
                necessity = NecessityAnswer.CAN_ELIMINATE,
                expectedOutcome = "Xem thử công cụ AI mới"
            )
        )

        assertEquals(0, result.score)
        assertEquals(DecisionTier.POTENTIAL_NOISE, result.tier)
        assertEquals(WorkCategory.POTENTIAL_NOISE, result.suggestedCategory)
        assertTrue(result.reasonCodes.contains(DecisionReasonCode.SUGGEST_ELIMINATE))
        assertTrue(result.reasonCodes.contains(DecisionReasonCode.VAGUE_OUTCOME_WARNING))
    }

    @Test
    fun `personal and recovery bypasses mechanical financial scoring`() {
        val result = engine.evaluate(
            DecisionInput(
                cashFlow = CashFlowAnswer.NONE,
                strategicAlignment = TriStateAnswer.NO,
                assetBuilding = TriStateAnswer.NO,
                solvesBottleneck = TriStateAnswer.NO,
                necessity = NecessityAnswer.CAN_WAIT,
                expectedOutcome = "Đi bộ 30 phút và nghỉ ngơi",
                isPersonalRecovery = true
            )
        )

        assertNull(result.score)
        assertTrue(result.isNonFinancialFlow)
        assertEquals(DecisionTier.PERSONAL_RECOVERY, result.tier)
        assertEquals(WorkCategory.PERSONAL_RECOVERY, result.suggestedCategory)
        assertEquals(listOf(DecisionReasonCode.PERSONAL_RECOVERY_EXEMPT), result.reasonCodes)
    }

    @Test
    fun `custom weights adjust score proportionally`() {
        val assetHeavyWeights = DecisionWeights(
            cashFlowWeight = 10,
            strategicWeight = 10,
            bottleneckWeight = 10,
            assetBuildingWeight = 60,
            necessityWeight = 10
        )

        val result = engine.evaluate(
            input = DecisionInput(
                cashFlow = CashFlowAnswer.NONE,
                strategicAlignment = TriStateAnswer.YES,
                assetBuilding = TriStateAnswer.YES,
                solvesBottleneck = TriStateAnswer.NO,
                necessity = NecessityAnswer.NEED_NOW,
                expectedOutcome = "Xuất bản 1 bài viết chuẩn SEO trên website"
            ),
            weights = assetHeavyWeights
        )

        // (10 + 60 + 10) / 100 = 80
        assertEquals(80, result.score)
        assertEquals(DecisionTier.HIGH_VALUE, result.tier)
        assertEquals(WorkCategory.ASSET_BUILDING, result.suggestedCategory)
    }

    @Test
    fun `vague outcome detector flags generic Vietnamese and English phrases while accepting measurable ones`() {
        assertFalse(engine.checkOutcomeSpecificity("Nghiên cứu thêm").isSpecific)
        assertFalse(engine.checkOutcomeSpecificity("tìm hiểu thêm về AI").isSpecific)
        assertFalse(engine.checkOutcomeSpecificity("Tối ưu thêm website").isSpecific)
        assertFalse(engine.checkOutcomeSpecificity("research more tools").isSpecific)
        assertFalse(engine.checkOutcomeSpecificity("   ").isSpecific)

        assertTrue(engine.checkOutcomeSpecificity("Xuất bản 2 video giới thiệu sản phẩm").isSpecific)
        assertTrue(engine.checkOutcomeSpecificity("Tiếp cận 5 khách hàng tiềm năng qua tin nhắn").isSpecific)
        assertTrue(engine.checkOutcomeSpecificity("Deliver 1 paid client milestone").isSpecific)
    }
}
