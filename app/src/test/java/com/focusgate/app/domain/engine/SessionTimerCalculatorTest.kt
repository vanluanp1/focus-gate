package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SessionTimerCalculatorTest {

    private val calculator = SessionTimerCalculator()

    @Test
    fun `running session computes exact elapsed and remaining from timestamps`() {
        val start = 1_000_000L
        val plannedSeconds = 25 * 60L // 1500s
        val now = start + 10 * 60 * 1000L // +10m

        val snap = calculator.calculateSnapshot(
            startedAtMillis = start,
            plannedDurationSeconds = plannedSeconds,
            accumulatedPauseMillis = 0L,
            pausedAtMillis = null,
            endedAtMillis = null,
            status = SessionStatus.RUNNING,
            nowMillis = now
        )

        assertEquals(600L, snap.activeElapsedSeconds)
        assertEquals(900L, snap.remainingSeconds)
        assertEquals(0L, snap.overtimeSeconds)
        assertFalse(snap.isExpired)
    }

    @Test
    fun `pause and resume excludes pause duration and shifts expected end accurately`() {
        val start = 10_000_000L
        val plannedSeconds = 30 * 60L // 1800s
        val pausedAt = start + 10 * 60 * 1000L // paused at +10m
        val resumedAt = pausedAt + 5 * 60 * 1000L // paused for 5m

        val newPauseMillis = calculator.calculateNewPauseTotalOnResume(
            pausedAtMillis = pausedAt,
            accumulatedPauseMillis = 0L,
            nowMillis = resumedAt
        )
        assertEquals(5 * 60 * 1000L, newPauseMillis)

        val expectedEnd = calculator.calculateExpectedEndMillis(
            startedAtMillis = start,
            plannedDurationSeconds = plannedSeconds,
            accumulatedPauseMillis = newPauseMillis
        )
        assertEquals(start + 35 * 60 * 1000L, expectedEnd)

        // Check snapshot 5 minutes after resume (total wall 20m, pause 5m => 15m active)
        val snap = calculator.calculateSnapshot(
            startedAtMillis = start,
            plannedDurationSeconds = plannedSeconds,
            accumulatedPauseMillis = newPauseMillis,
            pausedAtMillis = null,
            endedAtMillis = null,
            status = SessionStatus.RUNNING,
            nowMillis = resumedAt + 5 * 60 * 1000L
        )

        assertEquals(15 * 60L, snap.activeElapsedSeconds)
        assertEquals(15 * 60L, snap.remainingSeconds)
        assertFalse(snap.isExpired)
    }

    @Test
    fun `expired session reports overtime and zero remaining`() {
        val start = 5_000_000L
        val plannedSeconds = 15 * 60L
        val now = start + 18 * 60 * 1000L

        val snap = calculator.calculateSnapshot(
            startedAtMillis = start,
            plannedDurationSeconds = plannedSeconds,
            accumulatedPauseMillis = 0L,
            pausedAtMillis = null,
            endedAtMillis = null,
            status = SessionStatus.RUNNING,
            nowMillis = now
        )

        assertEquals(18 * 60L, snap.activeElapsedSeconds)
        assertEquals(0L, snap.remainingSeconds)
        assertEquals(3 * 60L, snap.overtimeSeconds)
        assertTrue(snap.isExpired)
    }

    @Test
    fun `midnight crossing splits duration across dates without double counting`() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val start = ZonedDateTime.of(2026, 12, 7, 23, 30, 0, 0, zone).toInstant().toEpochMilli()
        val end = ZonedDateTime.of(2026, 12, 8, 0, 30, 0, 0, zone).toInstant().toEpochMilli()
        val activeSeconds = 3600L // 60 minutes evenly straddling midnight

        val split = calculator.splitActiveSecondsByLocalDate(
            startedAtMillis = start,
            endedAtMillis = end,
            activeSeconds = activeSeconds,
            zoneId = zone
        )

        assertEquals(2, split.size)
        assertEquals(1800L, split[LocalDate.of(2026, 12, 7)])
        assertEquals(1800L, split[LocalDate.of(2026, 12, 8)])
        assertEquals(activeSeconds, split.values.sum())
    }

    @Test
    fun `negative clock skew does not produce negative duration`() {
        val start = 20_000_000L
        val earlierNow = start - 5000L

        val snap = calculator.calculateSnapshot(
            startedAtMillis = start,
            plannedDurationSeconds = 1500L,
            accumulatedPauseMillis = 0L,
            pausedAtMillis = null,
            endedAtMillis = null,
            status = SessionStatus.RUNNING,
            nowMillis = earlierNow
        )

        assertEquals(0L, snap.activeElapsedSeconds)
        assertEquals(1500L, snap.remainingSeconds)
    }

    @Test
    fun `extending an overtime session moves expected end forward from now`() {
        val start = 1_000_000L
        val plannedSeconds = 25 * 60L // 25 min
        // User is 20 minutes into overtime (45 min elapsed) and extends +15 min
        val now = start + 45 * 60 * 1000L

        val newPlannedSeconds = calculator.calculateExtendedPlannedSeconds(
            startedAtMillis = start,
            currentPlannedDurationSeconds = plannedSeconds,
            effectivePauseMillis = 0L,
            addedMinutes = 15,
            nowMillis = now
        )
        val newExpectedEnd = calculator.calculateExpectedEndMillis(
            startedAtMillis = start,
            plannedDurationSeconds = newPlannedSeconds,
            accumulatedPauseMillis = 0L
        )

        assertEquals(60 * 60L, newPlannedSeconds) // 45m elapsed + 15m added
        assertEquals(now + 15 * 60 * 1000L, newExpectedEnd)
        assertTrue(newExpectedEnd > now)
    }

    @Test
    fun `extending an unexpired session adds minutes to existing planned duration`() {
        val start = 1_000_000L
        val plannedSeconds = 30 * 60L
        val now = start + 10 * 60 * 1000L // 10m elapsed, 20m remaining

        val newPlannedSeconds = calculator.calculateExtendedPlannedSeconds(
            startedAtMillis = start,
            currentPlannedDurationSeconds = plannedSeconds,
            effectivePauseMillis = 0L,
            addedMinutes = 15,
            nowMillis = now
        )

        assertEquals(45 * 60L, newPlannedSeconds)
    }

    @Test
    fun `mid session timestamp uses active focus midpoint regardless of long pause`() {
        val start = 10_000_000L
        val plannedSeconds = 30 * 60L // 30m active work -> 15m active midpoint
        // Paused after 5m for 60m, resumed at +65m -> expectedEnd = start + 90m
        val pauseMillis = 60 * 60 * 1000L
        val resumedAt = start + 65 * 60 * 1000L
        val expectedEnd = calculator.calculateExpectedEndMillis(start, plannedSeconds, pauseMillis)

        val midMillis = calculator.calculateMidSessionTimestampMillis(
            startedAtMillis = start,
            expectedEndAtMillis = expectedEnd,
            nowMillis = resumedAt,
            plannedDurationSeconds = plannedSeconds
        )

        // 15m remaining before expectedEnd == 10m after resume (total 15m active time)
        assertEquals(expectedEnd - 15 * 60 * 1000L, midMillis)
    }
}
