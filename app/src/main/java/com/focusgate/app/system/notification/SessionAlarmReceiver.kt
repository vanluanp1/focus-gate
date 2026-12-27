package com.focusgate.app.system.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focusgate.app.MainActivity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.ExerciseScheduleCalculator
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class SessionAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: FocusGateRepository

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var alarmScheduler: SessionAlarmScheduler

    @Inject
    lateinit var exerciseCalculator: ExerciseScheduleCalculator

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_MID_SESSION_CHECK -> handleMidSessionCheck(intent)
                    ACTION_SESSION_ENDED -> handleSessionEnded(context, intent)
                    ACTION_QUICK_COMPLETE -> handleQuickFinish(context, intent, endedEarly = false)
                    ACTION_QUICK_STOP -> handleQuickFinish(context, intent, endedEarly = true)
                    ACTION_EXERCISE_REMINDER -> handleExerciseReminder()
                    ACTION_EXERCISE_QUICK_DONE -> handleExerciseQuickDone()
                    Intent.ACTION_BOOT_COMPLETED -> handleSystemRestore(context, canStartForegroundService = true)
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> handleSystemRestore(context, canStartForegroundService = false)
                }
            } catch (_: Throwable) {
                // Prevent background broadcast crashes on transient storage/system failures
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleMidSessionCheck(intent: Intent) {
        val sessionId = intent.getStringExtra(DeepLinkExtras.EXTRA_SESSION_ID) ?: return
        val session = repository.getSessionById(sessionId) ?: return
        if (session.status != SessionStatus.RUNNING) return

        val prefs = preferencesRepository.getCurrentPreferences()
        if (!prefs.reminderSettings.midSessionEnabled) return
        if (notificationHelper.isWithinQuietHours(prefs.reminderSettings)) return

        val task = repository.getTaskById(session.taskId) ?: return
        val promptIdx = ((session.startedAtMillis / 60_000L) % 4L).toInt()
        notificationHelper.postMidSessionReminder(
            sessionId = session.id,
            taskTitle = task.title,
            promptIndex = promptIdx,
            settings = prefs.reminderSettings
        )
    }

    private suspend fun handleSessionEnded(context: Context, intent: Intent) {
        val sessionId = intent.getStringExtra(DeepLinkExtras.EXTRA_SESSION_ID) ?: return
        val session = repository.getSessionById(sessionId)
        if (session == null || session.status != SessionStatus.RUNNING) {
            if (repository.getActiveSession() == null) {
                FocusSessionService.stop(context)
                FocusGateWidgetUpdater.updateNow(context)
            }
            return
        }

        val prefs = preferencesRepository.getCurrentPreferences()
        val task = repository.getTaskById(session.taskId)
        FocusSessionService.stop(context)
        notificationHelper.postSessionEndedNotification(
            sessionId = session.id,
            taskTitle = task?.title ?: "",
            settings = prefs.reminderSettings
        )
        FocusGateWidgetUpdater.updateNow(context)
    }

    private suspend fun handleQuickFinish(
        context: Context,
        intent: Intent,
        endedEarly: Boolean
    ) {
        val sessionId = intent.getStringExtra(DeepLinkExtras.EXTRA_SESSION_ID) ?: return
        repository.finishSessionForReview(sessionId = sessionId, endedEarly = endedEarly)
        alarmScheduler.cancelSessionAlarms()
        FocusSessionService.stop(context)
        notificationHelper.cancelSessionAlerts()
        FocusGateWidgetUpdater.updateNow(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_POST_WORK_REVIEW)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
            putExtra(DeepLinkExtras.EXTRA_ENDED_EARLY, endedEarly)
        }
        runCatching { context.startActivity(launchIntent) }
    }

    private suspend fun handleExerciseReminder() {
        val prefs = preferencesRepository.getCurrentPreferences()
        val exerciseSettings = prefs.exerciseSettings
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayKey = exerciseCalculator.dateKey(today)
        val completedKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()

        if (exerciseSettings.reminderEnabled &&
            today.dayOfWeek.value in exerciseSettings.reminderDays &&
            todayKey !in completedKeys
        ) {
            val weekStart = exerciseCalculator.mondayOfWeek(today)
            val completedThisWeek = exerciseCalculator.countCompletedInWeek(completedKeys, weekStart)
            notificationHelper.postExerciseReminderNotification(
                completedThisWeek = completedThisWeek,
                weeklyTarget = exerciseSettings.weeklyTargetDays,
                settings = prefs.reminderSettings
            )
        }

        // Schedule the next upcoming reminder day (offset +60s so it never refires immediately)
        alarmScheduler.syncExerciseReminder(
            settings = exerciseSettings,
            completedDateKeys = completedKeys,
            nowMillis = System.currentTimeMillis() + 60_000L,
            zoneId = zone
        )
    }

    private suspend fun handleExerciseQuickDone() {
        val zone = ZoneId.systemDefault()
        val todayKey = exerciseCalculator.dateKey(LocalDate.now(zone))
        repository.markExerciseDone(todayKey)
        notificationHelper.cancelExerciseNotification()

        val prefs = preferencesRepository.getCurrentPreferences()
        val completedKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()
        alarmScheduler.syncExerciseReminder(
            settings = prefs.exerciseSettings,
            completedDateKeys = completedKeys,
            zoneId = zone
        )
    }

    private suspend fun handleSystemRestore(
        context: Context,
        canStartForegroundService: Boolean
    ) {
        val prefs = preferencesRepository.getCurrentPreferences()
        NotificationChannels.createAll(context, prefs.reminderSettings)
        alarmScheduler.syncPeriodicReminders(prefs.reminderSettings)
        val completedKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()
        alarmScheduler.syncExerciseReminder(prefs.exerciseSettings, completedKeys)

        val active = repository.getActiveSession()
        if (active != null && active.status == SessionStatus.RUNNING) {
            val now = System.currentTimeMillis()
            val task = repository.getTaskById(active.taskId)
            if (active.expectedEndAtMillis <= now) {
                alarmScheduler.cancelSessionAlarms()
                FocusSessionService.stop(context)
                notificationHelper.postSessionEndedNotification(
                    sessionId = active.id,
                    taskTitle = task?.title ?: "",
                    settings = prefs.reminderSettings
                )
            } else {
                alarmScheduler.scheduleSessionAlarms(
                    sessionId = active.id,
                    startedAtMillis = active.startedAtMillis,
                    expectedEndAtMillis = active.expectedEndAtMillis,
                    midSessionEnabled = prefs.reminderSettings.midSessionEnabled,
                    plannedDurationSeconds = active.plannedDurationSeconds,
                    nowMillis = now
                )
                if (task != null) {
                    if (canStartForegroundService) {
                        FocusSessionService.startOrUpdate(
                            context = context,
                            sessionId = active.id,
                            taskTitle = task.title,
                            expectedOutcome = task.expectedOutcome,
                            expectedEndAtMillis = active.expectedEndAtMillis
                        )
                    } else {
                        notificationHelper.updateOngoingSessionNotificationInPlace(
                            sessionId = active.id,
                            taskTitle = task.title,
                            expectedOutcome = task.expectedOutcome,
                            expectedEndAtMillis = active.expectedEndAtMillis
                        )
                    }
                }
            }
        }
        FocusGateWidgetUpdater.updateNow(context)
    }

    companion object {
        const val ACTION_MID_SESSION_CHECK = "com.focusgate.app.action.MID_SESSION_CHECK"
        const val ACTION_SESSION_ENDED = "com.focusgate.app.action.SESSION_ENDED"
        const val ACTION_QUICK_COMPLETE = "com.focusgate.app.action.QUICK_COMPLETE"
        const val ACTION_QUICK_STOP = "com.focusgate.app.action.QUICK_STOP"
        const val ACTION_EXERCISE_REMINDER = "com.focusgate.app.action.EXERCISE_REMINDER"
        const val ACTION_EXERCISE_QUICK_DONE = "com.focusgate.app.action.EXERCISE_QUICK_DONE"
    }
}
