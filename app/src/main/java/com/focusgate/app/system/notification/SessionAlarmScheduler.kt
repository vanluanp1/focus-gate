package com.focusgate.app.system.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.focusgate.app.domain.engine.ExerciseScheduleCalculator
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.model.ExerciseSettings
import com.focusgate.app.domain.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timerCalculator: SessionTimerCalculator,
    private val exerciseCalculator: ExerciseScheduleCalculator
) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleSessionAlarms(
        sessionId: String,
        startedAtMillis: Long,
        expectedEndAtMillis: Long,
        midSessionEnabled: Boolean,
        plannedDurationSeconds: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        cancelSessionAlarms()

        if (expectedEndAtMillis > nowMillis) {
            scheduleExactOrFallback(
                triggerAtMillis = expectedEndAtMillis,
                pendingIntent = buildEndAlarmIntent(sessionId)
            )
        }

        if (midSessionEnabled) {
            val midMillis = timerCalculator.calculateMidSessionTimestampMillis(
                startedAtMillis = startedAtMillis,
                expectedEndAtMillis = expectedEndAtMillis,
                nowMillis = nowMillis,
                plannedDurationSeconds = plannedDurationSeconds
                    ?: ((expectedEndAtMillis - startedAtMillis).coerceAtLeast(0L) / 1000L)
            )
            if (midMillis != null) {
                scheduleExactOrFallback(
                    triggerAtMillis = midMillis,
                    pendingIntent = buildMidAlarmIntent(sessionId)
                )
            }
        }
    }

    fun cancelSessionAlarms() {
        val manager = alarmManager ?: return
        manager.cancel(buildEndAlarmIntent(""))
        manager.cancel(buildMidAlarmIntent(""))
    }

    fun syncPeriodicReminders(settings: ReminderSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.periodicEnabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }

        val intervalMinutes = settings.periodicIntervalMinutes.coerceIn(30, 360).toLong()
        val request = PeriodicWorkRequestBuilder<PeriodicReminderWorker>(
            intervalMinutes,
            TimeUnit.MINUTES
        )
            .setInitialDelay(intervalMinutes, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun syncExerciseReminder(
        settings: ExerciseSettings,
        completedDateKeys: Set<String>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        cancelExerciseReminder()
        val triggerMillis = exerciseCalculator.computeNextReminderTriggerMillis(
            settings = settings,
            completedDateKeys = completedDateKeys,
            nowMillis = nowMillis,
            zoneId = zoneId
        ) ?: return

        scheduleExactOrFallback(
            triggerAtMillis = triggerMillis,
            pendingIntent = buildExerciseAlarmIntent()
        )
    }

    fun cancelExerciseReminder() {
        val manager = alarmManager ?: return
        manager.cancel(buildExerciseAlarmIntent())
    }

    private fun scheduleExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val manager = alarmManager ?: return
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }

        runCatching {
            if (canExact) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }.onFailure {
            runCatching {
                manager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun buildEndAlarmIntent(sessionId: String): PendingIntent {
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_SESSION_ENDED
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_SESSION_END,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildMidAlarmIntent(sessionId: String): PendingIntent {
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_MID_SESSION_CHECK
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_MID_SESSION,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildExerciseAlarmIntent(): PendingIntent {
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_EXERCISE_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_EXERCISE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQ_SESSION_END = 3001
        private const val REQ_MID_SESSION = 3002
        private const val REQ_EXERCISE_REMINDER = 3003
        const val PERIODIC_WORK_NAME = "focus_gate_periodic_checkin"
    }
}
