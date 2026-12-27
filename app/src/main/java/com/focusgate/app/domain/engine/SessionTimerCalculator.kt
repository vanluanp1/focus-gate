package com.focusgate.app.domain.engine

import com.focusgate.app.domain.model.SessionClockSnapshot
import com.focusgate.app.domain.model.SessionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure timestamp-based timer calculation engine.
 * Never depends on UI tick accumulators, so countdown & active duration remain accurate
 * across screen off, backgrounding, rotation, process recreation, midnight crossing,
 * and timezone changes.
 */
@Singleton
class SessionTimerCalculator @Inject constructor() {

    fun calculateSnapshot(
        startedAtMillis: Long,
        plannedDurationSeconds: Long,
        accumulatedPauseMillis: Long,
        pausedAtMillis: Long?,
        endedAtMillis: Long?,
        status: SessionStatus,
        nowMillis: Long
    ): SessionClockSnapshot {
        val safePlanned = plannedDurationSeconds.coerceAtLeast(0L)
        val effectiveEndMillis = when {
            endedAtMillis != null -> endedAtMillis
            status == SessionStatus.PAUSED && pausedAtMillis != null -> pausedAtMillis
            else -> nowMillis
        }

        val wallElapsedMillis = (effectiveEndMillis - startedAtMillis).coerceAtLeast(0L)
        val activeMillis = (wallElapsedMillis - accumulatedPauseMillis.coerceAtLeast(0L))
            .coerceAtLeast(0L)
        val activeSeconds = activeMillis / 1000L

        val remainingSeconds = (safePlanned - activeSeconds).coerceAtLeast(0L)
        val overtimeSeconds = (activeSeconds - safePlanned).coerceAtLeast(0L)
        val isExpired = status == SessionStatus.RUNNING && safePlanned > 0L && activeSeconds >= safePlanned
        val progressFraction = if (safePlanned <= 0L) {
            1f
        } else {
            (activeSeconds.toFloat() / safePlanned.toFloat()).coerceIn(0f, 1f)
        }

        return SessionClockSnapshot(
            activeElapsedSeconds = activeSeconds,
            remainingSeconds = remainingSeconds,
            overtimeSeconds = overtimeSeconds,
            totalCommittedSeconds = safePlanned,
            isExpired = isExpired,
            progressFraction = progressFraction
        )
    }

    fun calculateExpectedEndMillis(
        startedAtMillis: Long,
        plannedDurationSeconds: Long,
        accumulatedPauseMillis: Long
    ): Long {
        return startedAtMillis +
            (plannedDurationSeconds.coerceAtLeast(0L) * 1000L) +
            accumulatedPauseMillis.coerceAtLeast(0L)
    }

    fun calculateNewPauseTotalOnResume(
        pausedAtMillis: Long?,
        accumulatedPauseMillis: Long,
        nowMillis: Long
    ): Long {
        if (pausedAtMillis == null) return accumulatedPauseMillis.coerceAtLeast(0L)
        val delta = (nowMillis - pausedAtMillis).coerceAtLeast(0L)
        return accumulatedPauseMillis.coerceAtLeast(0L) + delta
    }

    /**
     * Computes the new planned duration (in seconds) when extending an active session.
     * If the session is already in overtime, extends [addedMinutes] forward from [nowMillis]
     * so the new expected end timestamp is always in the future.
     */
    fun calculateExtendedPlannedSeconds(
        startedAtMillis: Long,
        currentPlannedDurationSeconds: Long,
        effectivePauseMillis: Long,
        addedMinutes: Int,
        nowMillis: Long
    ): Long {
        val safePlanned = currentPlannedDurationSeconds.coerceAtLeast(0L)
        val addedSeconds = addedMinutes.coerceAtLeast(1) * 60L
        val activeElapsedSeconds = ((nowMillis - startedAtMillis) - effectivePauseMillis.coerceAtLeast(0L))
            .coerceAtLeast(0L) / 1000L
        val baselineSeconds = maxOf(safePlanned, activeElapsedSeconds)
        return baselineSeconds + addedSeconds
    }

    /**
     * Computes the timestamp when 50% of active focus time will have elapsed,
     * independent of how long the session was paused.
     */
    fun calculateMidSessionTimestampMillis(
        startedAtMillis: Long,
        expectedEndAtMillis: Long,
        nowMillis: Long,
        plannedDurationSeconds: Long = ((expectedEndAtMillis - startedAtMillis).coerceAtLeast(0L) / 1000L)
    ): Long? {
        val totalRemaining = expectedEndAtMillis - nowMillis
        if (totalRemaining < 10 * 60 * 1000L) {
            // Avoid nagging on very short sessions (< 10 min left)
            return null
        }
        val activeDurationMillis = plannedDurationSeconds.coerceAtLeast(0L) * 1000L
        val midpoint = expectedEndAtMillis - (activeDurationMillis / 2L)
        return if (midpoint > nowMillis + 60_000L) midpoint else null
    }

    /**
     * Deterministically splits a session's active seconds across local calendar days
     * when a session crosses midnight, preventing double-counting across day boundaries.
     */
    fun splitActiveSecondsByLocalDate(
        startedAtMillis: Long,
        endedAtMillis: Long,
        activeSeconds: Long,
        zoneId: ZoneId
    ): Map<LocalDate, Long> {
        if (activeSeconds <= 0L) return emptyMap()
        val safeEnd = endedAtMillis.coerceAtLeast(startedAtMillis)
        val startDate = Instant.ofEpochMilli(startedAtMillis).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(safeEnd).atZone(zoneId).toLocalDate()

        if (startDate == endDate || safeEnd == startedAtMillis) {
            return mapOf(startDate to activeSeconds)
        }

        val totalWallMillis = (safeEnd - startedAtMillis).coerceAtLeast(1L)
        val result = linkedMapOf<LocalDate, Long>()
        var cursorMillis = startedAtMillis
        var cursorDate = startDate
        var allocated = 0L

        while (!cursorDate.isAfter(endDate)) {
            val nextDayStartMillis = cursorDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            val segmentEnd = minOf(safeEnd, nextDayStartMillis)
            val segmentMillis = (segmentEnd - cursorMillis).coerceAtLeast(0L)
            val shareSeconds = if (cursorDate == endDate) {
                (activeSeconds - allocated).coerceAtLeast(0L)
            } else {
                ((activeSeconds.toDouble() * segmentMillis.toDouble()) / totalWallMillis.toDouble())
                    .toLong()
                    .coerceAtMost(activeSeconds - allocated)
            }
            if (shareSeconds > 0L) {
                result[cursorDate] = shareSeconds
                allocated += shareSeconds
            }
            cursorMillis = segmentEnd
            cursorDate = cursorDate.plusDays(1)
        }

        return result
    }
}
