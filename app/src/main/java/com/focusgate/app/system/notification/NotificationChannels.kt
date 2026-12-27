package com.focusgate.app.system.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import com.focusgate.app.R
import com.focusgate.app.domain.model.FocusSoundProfile
import com.focusgate.app.domain.model.ReminderSettings

object NotificationChannels {
    const val CHANNEL_ONGOING_SESSION = "focus_gate_ongoing_session"
    private const val PREFIX_SESSION_ALERTS = "focus_gate_alerts_"
    private const val PREFIX_PERIODIC = "focus_gate_periodic_"

    const val NOTIFICATION_ID_ONGOING = 1001
    const val NOTIFICATION_ID_MID_SESSION = 1002
    const val NOTIFICATION_ID_SESSION_END = 1003
    const val NOTIFICATION_ID_PERIODIC = 1004
    const val NOTIFICATION_ID_EXERCISE = 1005

    fun alertChannelId(settings: ReminderSettings): String {
        val hash = "${settings.soundProfile.name}_${settings.customRingtoneUri.orEmpty()}_${settings.hapticFeedbackEnabled}"
            .hashCode().and(0x7fffffff).toString(36)
        return "$PREFIX_SESSION_ALERTS$hash"
    }

    fun periodicChannelId(settings: ReminderSettings): String {
        val hash = "${settings.soundProfile.name}_${settings.customRingtoneUri.orEmpty()}_${settings.hapticFeedbackEnabled}"
            .hashCode().and(0x7fffffff).toString(36)
        return "$PREFIX_PERIODIC$hash"
    }

    @Synchronized
    fun createStaticChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val ongoing = NotificationChannel(
            CHANNEL_ONGOING_SESSION,
            context.getString(R.string.notif_channel_ongoing_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_ongoing_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(ongoing)
    }

    @Synchronized
    fun createAll(
        context: Context,
        settings: ReminderSettings = ReminderSettings.DEFAULT
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val ongoing = NotificationChannel(
            CHANNEL_ONGOING_SESSION,
            context.getString(R.string.notif_channel_ongoing_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_ongoing_desc)
            setShowBadge(false)
        }

        val audioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alertSoundUri: Uri? = resolveChannelSound(context, settings, isSessionEnd = true)
        val periodicSoundUri: Uri? = resolveChannelSound(context, settings, isSessionEnd = false)

        val alertChannelId = alertChannelId(settings)
        val periodicChannelId = periodicChannelId(settings)

        // Clean up superseded channel IDs when user switches ringtone so Settings stays tidy
        manager.notificationChannels.forEach { existing ->
            val id = existing.id
            if ((id.startsWith(PREFIX_SESSION_ALERTS) && id != alertChannelId) ||
                (id.startsWith(PREFIX_PERIODIC) && id != periodicChannelId) ||
                id == "focus_gate_session_alerts" ||
                id == "focus_gate_periodic_reminders"
            ) {
                runCatching { manager.deleteNotificationChannel(id) }
            }
        }

        val alerts = NotificationChannel(
            alertChannelId,
            context.getString(R.string.notif_channel_alerts_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_alerts_desc)
            setSound(alertSoundUri, audioAttr)
            enableVibration(settings.hapticFeedbackEnabled)
            if (settings.hapticFeedbackEnabled) {
                vibrationPattern = longArrayOf(0L, 180L, 100L, 240L, 100L, 280L)
            }
        }

        val periodic = NotificationChannel(
            periodicChannelId,
            context.getString(R.string.notif_channel_periodic_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_periodic_desc)
            setSound(periodicSoundUri, audioAttr)
            enableVibration(settings.hapticFeedbackEnabled)
            if (settings.hapticFeedbackEnabled) {
                vibrationPattern = longArrayOf(0L, 140L, 90L, 180L)
            }
        }

        manager.createNotificationChannels(listOf(ongoing, alerts, periodic))
    }

    private fun resolveChannelSound(
        context: Context,
        settings: ReminderSettings,
        isSessionEnd: Boolean
    ): Uri? {
        return when (settings.soundProfile) {
            FocusSoundProfile.SILENT -> null
            FocusSoundProfile.FOCUS_CHIME -> Uri.parse(
                "android.resource://${context.packageName}/${if (isSessionEnd) R.raw.chime_session_complete else R.raw.chime_mid_checkin}"
            )
            FocusSoundProfile.ATTENTIVE_BELL -> Uri.parse(
                "android.resource://${context.packageName}/${R.raw.chime_mid_checkin}"
            )
            FocusSoundProfile.SYSTEM_RINGTONE -> {
                settings.customRingtoneUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                    ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            }
        }
    }
}
