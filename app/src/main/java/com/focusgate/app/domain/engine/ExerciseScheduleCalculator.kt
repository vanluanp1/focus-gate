package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.ExerciseSettings
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure domain calculator for Monday-to-Sunday exercise calendar weeks and
 * next smart daily exercise reminder trigger timestamps.
 */
@Singleton
class ExerciseScheduleCalculator @Inject constructor() {

    fun dateKey(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun mondayOfWeek(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun weekDaysFor(weekStartMonday: LocalDate): List<LocalDate> {
        val monday = mondayOfWeek(weekStartMonday)
        return (0L..6L).map { monday.plusDays(it) }
    }

    fun countCompletedInWeek(
        completedDateKeys: Set<String>,
        weekStartMonday: LocalDate
    ): Int {
        return weekDaysFor(weekStartMonday).count { dateKey(it) in completedDateKeys }
    }

    fun computeNextReminderDateTime(
        settings: ExerciseSettings,
        completedDateKeys: Set<String>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ZonedDateTime? {
        if (!settings.reminderEnabled || settings.reminderDays.isEmpty()) return null

        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZoned.toLocalDate()
        val targetTime = LocalTime.of(
            settings.reminderHour.coerceIn(0, 23),
            settings.reminderMinute.coerceIn(0, 59)
        )

        for (dayOffset in 0L..14L) {
            val candidateDate = today.plusDays(dayOffset)
            if (candidateDate.dayOfWeek.value !in settings.reminderDays) continue
            if (dateKey(candidateDate) in completedDateKeys) continue

            val candidateZoned = ZonedDateTime.of(candidateDate, targetTime, zoneId)
            if (candidateZoned.toInstant().toEpochMilli() > nowMillis) {
                return candidateZoned
            }
        }
        return null
    }

    fun computeNextReminderTriggerMillis(
        settings: ExerciseSettings,
        completedDateKeys: Set<String>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? = computeNextReminderDateTime(settings, completedDateKeys, nowMillis, zoneId)
        ?.toInstant()
        ?.toEpochMilli()
}
