package com.focusgate.app.system.notification

import com.focusgate.app.domain.model.ReminderSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class QuietHoursLogicTest {

    @Test
    fun `overnight quiet window 22_00 to 07_00 handles midnight properly`() {
        val settings = ReminderSettings(
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0,
            quietEndHour = 7,
            quietEndMinute = 0
        )

        assertTrue(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(22, 0)))
        assertTrue(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(23, 45)))
        assertTrue(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(0, 30)))
        assertTrue(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(6, 59)))
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(7, 0)))
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(14, 0)))
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(21, 59)))
    }

    @Test
    fun `same-day quiet window 12_00 to 13_30 works properly`() {
        val settings = ReminderSettings(
            quietHoursEnabled = true,
            quietStartHour = 12,
            quietStartMinute = 0,
            quietEndHour = 13,
            quietEndMinute = 30
        )

        assertTrue(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(12, 0)))
        assertTrue(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(13, 29)))
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(13, 30)))
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(11, 59)))
    }

    @Test
    fun `disabled quiet hours always returns false`() {
        val settings = ReminderSettings(quietHoursEnabled = false)
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(23, 0)))
        assertFalse(NotificationHelper.isTimeWithinQuietHours(settings, LocalTime.of(3, 0)))
    }
}
