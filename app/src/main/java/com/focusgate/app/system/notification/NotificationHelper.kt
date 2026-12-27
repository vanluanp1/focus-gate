package com.focusgate.app.system.notification

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.focusgate.app.MainActivity
import com.focusgate.app.R
import com.focusgate.app.domain.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

object DeepLinkExtras {
    const val EXTRA_DESTINATION = "focusgate_destination"
    const val EXTRA_SESSION_ID = "focusgate_session_id"
    const val EXTRA_OPEN_EXTEND_DIALOG = "focusgate_open_extend_dialog"
    const val EXTRA_ENDED_EARLY = "focusgate_ended_early"
    const val EXTRA_QUICK_FINISH = "focusgate_quick_finish"

    const val DEST_FOCUS_GATE = "focus_gate"
    const val DEST_IDEA_INBOX = "idea_inbox"
    const val DEST_ACTIVE_SESSION = "active_session"
    const val DEST_POST_WORK_REVIEW = "post_work_review"
    const val DEST_EXERCISE = "exercise"
}

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isWithinQuietHours(
        settings: ReminderSettings,
        currentTime: LocalTime = LocalTime.now()
    ): Boolean = isTimeWithinQuietHours(settings, currentTime)

    companion object {
        fun isTimeWithinQuietHours(
            settings: ReminderSettings,
            currentTime: LocalTime
        ): Boolean {
            if (!settings.quietHoursEnabled) return false
            val start = LocalTime.of(settings.quietStartHour, settings.quietStartMinute)
            val end = LocalTime.of(settings.quietEndHour, settings.quietEndMinute)
            if (start == end) return false
            return if (start.isBefore(end)) {
                !currentTime.isBefore(start) && currentTime.isBefore(end)
            } else {
                // Overnight range, e.g., 22:00 -> 07:00
                !currentTime.isBefore(start) || currentTime.isBefore(end)
            }
        }
    }

    fun buildOngoingSessionNotification(
        sessionId: String,
        taskTitle: String,
        expectedOutcome: String,
        expectedEndAtMillis: Long
    ): Notification {
        val openSessionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_ACTIVE_SESSION)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            2001,
            openSessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endTimeText = DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(expectedEndAtMillis))

        val subtitle = if (expectedOutcome.isNotBlank()) {
            context.getString(R.string.notif_ongoing_subtitle_with_outcome, endTimeText, expectedOutcome)
        } else {
            context.getString(R.string.notif_ongoing_subtitle, endTimeText)
        }

        return NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ONGOING_SESSION)
            .setSmallIcon(R.drawable.ic_notification_gate)
            .setContentTitle(taskTitle)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentPending)
            .build()
    }

    fun postMidSessionReminder(
        sessionId: String,
        taskTitle: String,
        promptIndex: Int,
        settings: ReminderSettings = ReminderSettings.DEFAULT
    ) {
        if (!hasNotificationPermission()) return
        NotificationChannels.createAll(context, settings)

        val prompts = listOf(
            R.string.notif_mid_prompt_1,
            R.string.notif_mid_prompt_2,
            R.string.notif_mid_prompt_3,
            R.string.notif_mid_prompt_4
        )
        val promptRes = prompts[promptIndex.mod(prompts.size)]

        val openSessionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_ACTIVE_SESSION)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            2002,
            openSessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(R.string.notif_mid_title_prefix, taskTitle)
        val body = context.getString(promptRes)
        val notification = NotificationCompat.Builder(context, NotificationChannels.alertChannelId(settings))
            .setSmallIcon(R.drawable.ic_notification_gate)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NotificationChannels.NOTIFICATION_ID_MID_SESSION, notification)
        }
    }

    fun postSessionEndedNotification(
        sessionId: String,
        taskTitle: String,
        settings: ReminderSettings = ReminderSettings.DEFAULT
    ) {
        if (!hasNotificationPermission()) return
        NotificationChannels.createAll(context, settings)

        val openSessionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_ACTIVE_SESSION)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            2003,
            openSessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_POST_WORK_REVIEW)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
            putExtra(DeepLinkExtras.EXTRA_ENDED_EARLY, false)
            putExtra(DeepLinkExtras.EXTRA_QUICK_FINISH, true)
        }
        val completePending = PendingIntent.getActivity(
            context,
            2004,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val extendIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_ACTIVE_SESSION)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
            putExtra(DeepLinkExtras.EXTRA_OPEN_EXTEND_DIALOG, true)
        }
        val extendPending = PendingIntent.getActivity(
            context,
            2005,
            extendIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_POST_WORK_REVIEW)
            putExtra(DeepLinkExtras.EXTRA_SESSION_ID, sessionId)
            putExtra(DeepLinkExtras.EXTRA_ENDED_EARLY, true)
            putExtra(DeepLinkExtras.EXTRA_QUICK_FINISH, true)
        }
        val stopPending = PendingIntent.getActivity(
            context,
            2006,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(R.string.notif_session_ended_title, taskTitle)
        val body = context.getString(R.string.notif_session_ended_body)
        val notification = NotificationCompat.Builder(context, NotificationChannels.alertChannelId(settings))
            .setSmallIcon(R.drawable.ic_notification_gate)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, context.getString(R.string.action_complete), completePending)
            .addAction(0, context.getString(R.string.action_extend), extendPending)
            .addAction(0, context.getString(R.string.action_stop), stopPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NotificationChannels.NOTIFICATION_ID_SESSION_END, notification)
        }
    }

    fun postPeriodicCheckInNotification(settings: ReminderSettings = ReminderSettings.DEFAULT) {
        if (!hasNotificationPermission()) return
        NotificationChannels.createAll(context, settings)

        val openGateIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_FOCUS_GATE)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            2007,
            openGateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = context.getString(R.string.notif_periodic_body)
        val notification = NotificationCompat.Builder(context, NotificationChannels.periodicChannelId(settings))
            .setSmallIcon(R.drawable.ic_notification_gate)
            .setContentTitle(context.getString(R.string.notif_periodic_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NotificationChannels.NOTIFICATION_ID_PERIODIC, notification)
        }
    }

    fun postExerciseReminderNotification(
        completedThisWeek: Int,
        weeklyTarget: Int,
        settings: ReminderSettings = ReminderSettings.DEFAULT
    ) {
        if (!hasNotificationPermission()) return
        NotificationChannels.createAll(context, settings)

        val openExerciseIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_EXERCISE)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            2008,
            openExerciseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickDoneIntent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_EXERCISE_QUICK_DONE
        }
        val quickDonePending = PendingIntent.getBroadcast(
            context,
            2009,
            quickDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(R.string.notif_exercise_title)
        val body = context.getString(R.string.notif_exercise_body, completedThisWeek, weeklyTarget)
        val notification = NotificationCompat.Builder(context, NotificationChannels.alertChannelId(settings))
            .setSmallIcon(R.drawable.ic_notification_gate)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, context.getString(R.string.notif_exercise_action_done), quickDonePending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NotificationChannels.NOTIFICATION_ID_EXERCISE, notification)
        }
    }

    fun updateOngoingSessionNotificationInPlace(
        sessionId: String,
        taskTitle: String,
        expectedOutcome: String,
        expectedEndAtMillis: Long
    ) {
        if (!hasNotificationPermission()) return
        NotificationChannels.createStaticChannels(context)
        val notification = buildOngoingSessionNotification(
            sessionId = sessionId,
            taskTitle = taskTitle,
            expectedOutcome = expectedOutcome,
            expectedEndAtMillis = expectedEndAtMillis
        )
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NotificationChannels.NOTIFICATION_ID_ONGOING, notification)
        }
    }

    fun cancelExerciseNotification() {
        NotificationManagerCompat.from(context).cancel(NotificationChannels.NOTIFICATION_ID_EXERCISE)
    }

    fun cancelSessionAlerts() {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(NotificationChannels.NOTIFICATION_ID_MID_SESSION)
        manager.cancel(NotificationChannels.NOTIFICATION_ID_SESSION_END)
    }
}
