package com.focusgate.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.system.notification.NotificationChannels
import com.focusgate.app.system.notification.SessionAlarmScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FocusGateApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var alarmScheduler: SessionAlarmScheduler

    @Inject
    lateinit var repository: FocusGateRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createStaticChannels(this)
        appScope.launch {
            val prefs = preferencesRepository.getCurrentPreferences()
            NotificationChannels.createAll(this@FocusGateApplication, prefs.reminderSettings)
            alarmScheduler.syncPeriodicReminders(prefs.reminderSettings)
            val completedExerciseKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()
            alarmScheduler.syncExerciseReminder(prefs.exerciseSettings, completedExerciseKeys)
        }
    }
}
