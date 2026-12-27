package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.ExerciseSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ExerciseScheduleCalculatorTest {

    private val calculator = ExerciseScheduleCalculator()
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    @Test
    fun `mondayOfWeek resolves Monday cleanly even when date is Sunday across month boundary`() {
        // 2026-11-01 is a Sunday; its Monday is 2026-10-26
        val sunday = LocalDate.of(2026, 11, 1)
        val monday = calculator.mondayOfWeek(sunday)
        assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
        assertEquals(LocalDate.of(2026, 10, 26), monday)

        val days = calculator.weekDaysFor(sunday)
        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 10, 26), days.first())
        assertEquals(LocalDate.of(2026, 11, 1), days.last())
    }

    @Test
    fun `countCompletedInWeek counts only sessions within Monday to Sunday window`() {
        val monday = LocalDate.of(2026, 12, 7) // Monday
        val completed = setOf(
            "2026-12-06", // previous Sunday (excluded)
            "2026-12-07", // Mon
            "2026-12-09", // Wed
            "2026-12-13", // Sun
            "2026-12-14"  // next Monday (excluded)
        )
        assertEquals(3, calculator.countCompletedInWeek(completed, monday))
    }

    @Test
    fun `next reminder schedules today when before reminder time and not yet completed`() {
        val settings = ExerciseSettings(
            reminderEnabled = true,
            reminderHour = 17,
            reminderMinute = 30,
            reminderDays = setOf(1, 2, 3, 4, 5, 6, 7)
        )
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 7), LocalTime.of(14, 0), zone)
            .toInstant().toEpochMilli()

        val next = calculator.computeNextReminderDateTime(settings, emptySet(), now, zone)
        assertNotNull(next)
        assertEquals(LocalDate.of(2026, 12, 7), next!!.toLocalDate())
        assertEquals(LocalTime.of(17, 30), next.toLocalTime())
    }

    @Test
    fun `next reminder skips today when already checked in today`() {
        val settings = ExerciseSettings(
            reminderEnabled = true,
            reminderHour = 17,
            reminderMinute = 30,
            reminderDays = setOf(1, 2, 3, 4, 5, 6, 7)
        )
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 7), LocalTime.of(14, 0), zone)
            .toInstant().toEpochMilli()

        val next = calculator.computeNextReminderDateTime(
            settings = settings,
            completedDateKeys = setOf("2026-12-07"),
            nowMillis = now,
            zoneId = zone
        )
        assertNotNull(next)
        assertEquals(LocalDate.of(2026, 12, 8), next!!.toLocalDate())
    }

    @Test
    fun `next reminder jumps to next enabled weekday when time passed or day disabled`() {
        val settings = ExerciseSettings(
            reminderEnabled = true,
            reminderHour = 17,
            reminderMinute = 30,
            reminderDays = setOf(1, 3, 5) // Mon, Wed, Fri
        )
        // Monday 18:00 (already passed 17:30) -> should schedule Wednesday 2026-12-09 17:30
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 7), LocalTime.of(18, 0), zone)
            .toInstant().toEpochMilli()

        val next = calculator.computeNextReminderDateTime(settings, emptySet(), now, zone)
        assertNotNull(next)
        assertEquals(LocalDate.of(2026, 12, 9), next!!.toLocalDate())
        assertEquals(DayOfWeek.WEDNESDAY, next.dayOfWeek)
    }

    @Test
    fun `next reminder returns null when reminder disabled`() {
        val settings = ExerciseSettings(reminderEnabled = false)
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 7), LocalTime.of(10, 0), zone)
            .toInstant().toEpochMilli()

        assertNull(calculator.computeNextReminderTriggerMillis(settings, emptySet(), now, zone))
    }
}
