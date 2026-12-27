package com.focusgate.app.system.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class PeriodicReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val preferencesRepository: UserPreferencesRepository,
    private val repository: FocusGateRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.getCurrentPreferences()
        val settings = prefs.reminderSettings
        if (!settings.periodicEnabled) return Result.success()
        if (notificationHelper.isWithinQuietHours(settings)) return Result.success()

        // Do not interrupt the user if they are already in an active focus session
        val activeSession = repository.getActiveSession()
        if (activeSession != null) return Result.success()

        notificationHelper.postPeriodicCheckInNotification(settings)
        return Result.success()
    }
}
