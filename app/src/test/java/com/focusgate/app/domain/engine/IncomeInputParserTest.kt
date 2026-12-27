package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.CurrencyCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomeInputParserTest {

    @Test
    fun `parses USD with Vietnamese decimal comma without 100x inflation`() {
        assertEquals(12.50, IncomeInputParser.parse("12,50", CurrencyCode.USD)!!, 0.001)
        assertEquals(12.5, IncomeInputParser.parse("12,5", CurrencyCode.USD)!!, 0.001)
        assertEquals(1500.50, IncomeInputParser.parse("1.500,50", CurrencyCode.USD)!!, 0.001)
    }

    @Test
    fun `parses standard US USD formats accurately`() {
        assertEquals(12.50, IncomeInputParser.parse("12.50", CurrencyCode.USD)!!, 0.001)
        assertEquals(1500.50, IncomeInputParser.parse("1,500.50", CurrencyCode.USD)!!, 0.001)
        assertEquals(1500.0, IncomeInputParser.parse("1,500", CurrencyCode.USD)!!, 0.001)
        assertEquals(40.0, IncomeInputParser.parse("40", CurrencyCode.USD)!!, 0.001)
    }

    @Test
    fun `parses VND amounts with dot or comma grouping`() {
        assertEquals(500_000.0, IncomeInputParser.parse("500.000", CurrencyCode.VND)!!, 0.001)
        assertEquals(1_250_000.0, IncomeInputParser.parse("1,250,000", CurrencyCode.VND)!!, 0.001)
        assertEquals(200_000.0, IncomeInputParser.parse("200000", CurrencyCode.VND)!!, 0.001)
    }

    @Test
    fun `rejects empty zero or malformed inputs`() {
        assertNull(IncomeInputParser.parse("", CurrencyCode.USD))
        assertNull(IncomeInputParser.parse("   ", CurrencyCode.VND))
        assertNull(IncomeInputParser.parse("0", CurrencyCode.USD))
        assertNull(IncomeInputParser.parse("0.00", CurrencyCode.USD))
        assertNull(IncomeInputParser.parse("12.3.4", CurrencyCode.USD))
        assertNull(IncomeInputParser.parse("12,34,5", CurrencyCode.USD))
    }
}
