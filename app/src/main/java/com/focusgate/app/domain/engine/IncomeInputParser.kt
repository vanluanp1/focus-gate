package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.CurrencyCode

/**
 * Locale-aware parser for user-entered income strings in VND and USD.
 * Handles both dot and comma decimal/thousands separators cleanly so Vietnamese
 * decimal input (e.g., "12,50" USD or "1.500,50" USD) is never inflated 100x.
 */
object IncomeInputParser {

    fun parse(raw: String, currency: CurrencyCode): Double? {
        val trimmed = raw.trim().replace(" ", "")
        if (trimmed.isEmpty()) return null

        val normalized = when (currency) {
            CurrencyCode.VND -> normalizeVnd(trimmed)
            CurrencyCode.USD -> normalizeUsd(trimmed)
        } ?: return null

        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun normalizeVnd(input: String): String? {
        // VND amounts are whole numbers; '.' or ',' are commonly used as thousands grouping
        val cleaned = input.replace(".", "").replace(",", "")
        return cleaned.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
    }

    private fun normalizeUsd(input: String): String? {
        val hasDot = '.' in input
        val hasComma = ',' in input

        return when {
            hasDot && hasComma -> {
                // Whichever separator appears rightmost is the decimal separator
                val lastDot = input.lastIndexOf('.')
                val lastComma = input.lastIndexOf(',')
                if (lastComma > lastDot) {
                    // European / Vietnamese format: 1.500,50 -> 1500.50
                    val intPart = input.substring(0, lastComma).replace(".", "").replace(",", "")
                    val fracPart = input.substring(lastComma + 1)
                    if (fracPart.contains('.') || fracPart.contains(',')) null else "$intPart.$fracPart"
                } else {
                    // US format: 1,500.50 -> 1500.50
                    val intPart = input.substring(0, lastDot).replace(",", "").replace(".", "")
                    val fracPart = input.substring(lastDot + 1)
                    if (fracPart.contains('.') || fracPart.contains(',')) null else "$intPart.$fracPart"
                }
            }
            hasComma -> {
                val parts = input.split(',')
                when {
                    parts.size == 2 && parts[1].length in 1..2 -> {
                        // Single comma with 1-2 decimal digits (e.g., "12,5" or "12,50") -> decimal separator
                        "${parts[0]}.${parts[1]}"
                    }
                    parts.drop(1).all { it.length == 3 && it.all(Char::isDigit) } -> {
                        // Thousands grouping (e.g., "1,500" or "1,250,000")
                        input.replace(",", "")
                    }
                    else -> null
                }
            }
            hasDot -> {
                val parts = input.split('.')
                when {
                    parts.size == 2 -> input // Standard decimal (e.g., "12.50" or "12.5")
                    parts.drop(1).all { it.length == 3 && it.all(Char::isDigit) } -> {
                        // Multiple dots used as thousands grouping (e.g., "1.250.000")
                        input.replace(".", "")
                    }
                    else -> null
                }
            }
            else -> input
        }
    }
}
