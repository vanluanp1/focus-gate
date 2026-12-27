package com.focusgate.app.ui.components

import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.IncomeSummary
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {

    fun formatDurationCompact(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            minutes > 0L -> "${minutes}m"
            safe > 0L -> "<1m"
            else -> "0m"
        }
    }

    fun formatCountdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatPercent(ratio: Float): String {
        val pct = (ratio.coerceIn(0f, 10f) * 100f).roundToLong()
        return "$pct%"
    }

    fun formatCurrency(amount: Double, currency: CurrencyCode): String {
        return when (currency) {
            CurrencyCode.VND -> {
                val fmt = NumberFormat.getIntegerInstance(Locale("vi", "VN"))
                "${fmt.format(amount.roundToLong())} ₫"
            }
            CurrencyCode.USD -> {
                val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
                    minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
                    maximumFractionDigits = 2
                }
                "$${fmt.format(amount)}"
            }
        }
    }

    fun formatConfirmedIncome(summary: IncomeSummary, emptyFallback: String): String {
        val parts = buildList {
            if (summary.vnd.confirmedTotal > 0.0) {
                add(formatCurrency(summary.vnd.confirmedTotal, CurrencyCode.VND))
            }
            if (summary.usd.confirmedTotal > 0.0) {
                add(formatCurrency(summary.usd.confirmedTotal, CurrencyCode.USD))
            }
        }
        return if (parts.isEmpty()) emptyFallback else parts.joinToString(" + ")
    }

    fun formatReceivedIncome(summary: IncomeSummary, emptyFallback: String): String {
        val parts = buildList {
            if (summary.vnd.received > 0.0) add(formatCurrency(summary.vnd.received, CurrencyCode.VND))
            if (summary.usd.received > 0.0) add(formatCurrency(summary.usd.received, CurrencyCode.USD))
        }
        return if (parts.isEmpty()) emptyFallback else parts.joinToString(" + ")
    }

    fun formatPendingIncome(summary: IncomeSummary, emptyFallback: String): String {
        val parts = buildList {
            if (summary.vnd.earnedUnpaid > 0.0) add(formatCurrency(summary.vnd.earnedUnpaid, CurrencyCode.VND))
            if (summary.usd.earnedUnpaid > 0.0) add(formatCurrency(summary.usd.earnedUnpaid, CurrencyCode.USD))
        }
        return if (parts.isEmpty()) emptyFallback else parts.joinToString(" + ")
    }

    fun formatProjectedIncome(summary: IncomeSummary, emptyFallback: String): String {
        val parts = buildList {
            if (summary.vnd.projectedUnconfirmed > 0.0) add(formatCurrency(summary.vnd.projectedUnconfirmed, CurrencyCode.VND))
            if (summary.usd.projectedUnconfirmed > 0.0) add(formatCurrency(summary.usd.projectedUnconfirmed, CurrencyCode.USD))
        }
        return if (parts.isEmpty()) emptyFallback else parts.joinToString(" + ")
    }

    fun todayDateKey(zoneId: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.now(zoneId).format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun currentWeekKey(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val today = LocalDate.now(zoneId)
        val weekFields = WeekFields.ISO
        val week = today.get(weekFields.weekOfWeekBasedYear())
        val year = today.get(weekFields.weekBasedYear())
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun formatDateShort(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(zoneId)
        return fmt.format(Instant.ofEpochMilli(millis))
    }

    fun formatDateTimeShort(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val fmt = DateTimeFormatter.ofPattern("dd/MM • HH:mm").withZone(zoneId)
        return fmt.format(Instant.ofEpochMilli(millis))
    }

    fun formatTodayHeader(locale: Locale = Locale.getDefault()): String {
        val today = LocalDate.now()
        val pattern = if (locale.language == "vi") "EEEE, dd/MM/yyyy" else "EEEE, MMM d, yyyy"
        val raw = today.format(DateTimeFormatter.ofPattern(pattern, locale))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    fun formatHourMinute(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
