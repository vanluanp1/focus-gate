package com.focusgate.app.system.notification

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Lightweight foreground service active ONLY while a focus session is actively running.
 * Stops immediately on pause, completion, or stop so the app does not consume battery while idle.
 */
@AndroidEntryPoint
class FocusSessionService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_OR_UPDATE -> {
                val sessionId = intent.getStringExtra(EXTRA_SESSION_ID)
                if (sessionId.isNullOrBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE) ?: ""
                val expectedOutcome = intent.getStringExtra(EXTRA_EXPECTED_OUTCOME) ?: ""
                val expectedEndAtMillis = intent.getLongExtra(EXTRA_EXPECTED_END_MILLIS, 0L)

                val notification = notificationHelper.buildOngoingSessionNotification(
                    sessionId = sessionId,
                    taskTitle = taskTitle,
                    expectedOutcome = expectedOutcome,
                    expectedEndAtMillis = expectedEndAtMillis
                )
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    0
                }
                runCatching {
                    ServiceCompat.startForeground(
                        this,
                        NotificationChannels.NOTIFICATION_ID_ONGOING,
                        notification,
                        fgsType
                    )
                }.onFailure {
                    stopSelf()
                }
            }
            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.focusgate.app.action.START_OR_UPDATE_SESSION"
        const val ACTION_STOP = "com.focusgate.app.action.STOP_SESSION_SERVICE"

        private const val EXTRA_SESSION_ID = "extra_session_id"
        private const val EXTRA_TASK_TITLE = "extra_task_title"
        private const val EXTRA_EXPECTED_OUTCOME = "extra_expected_outcome"
        private const val EXTRA_EXPECTED_END_MILLIS = "extra_expected_end_millis"

        fun startOrUpdate(
            context: Context,
            sessionId: String,
            taskTitle: String,
            expectedOutcome: String,
            expectedEndAtMillis: Long
        ) {
            val intent = Intent(context, FocusSessionService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_TASK_TITLE, taskTitle)
                putExtra(EXTRA_EXPECTED_OUTCOME, expectedOutcome)
                putExtra(EXTRA_EXPECTED_END_MILLIS, expectedEndAtMillis)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FocusSessionService::class.java))
            }
        }
    }
}
