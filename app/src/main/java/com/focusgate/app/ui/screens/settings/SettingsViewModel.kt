package com.focusgate.app.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.R
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.BackupManager
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.model.AppLanguage
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.ReminderSettings
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.ThemeMode
import com.focusgate.app.domain.model.TimeBudgetConfig
import com.focusgate.app.domain.model.UserPreferencesModel
import com.focusgate.app.system.notification.FocusSessionService
import com.focusgate.app.system.notification.NotificationChannels
import com.focusgate.app.system.notification.NotificationHelper
import com.focusgate.app.system.notification.SessionAlarmScheduler
import com.focusgate.app.system.sound.FocusSoundEngine
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val repository: FocusGateRepository,
    private val backupManager: BackupManager,
    private val alarmScheduler: SessionAlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val soundEngine: FocusSoundEngine
) : ViewModel() {

    val preferences: StateFlow<UserPreferencesModel> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferencesModel())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun hasNotificationPermission(): Boolean = notificationHelper.hasNotificationPermission()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            withContext(Dispatchers.Main) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
            }
        }
    }

    fun updateReminderSettings(settings: ReminderSettings) {
        viewModelScope.launch {
            val previous = preferencesRepository.getCurrentPreferences().reminderSettings
            preferencesRepository.updateReminderSettings(settings)

            val channelChanged = previous.soundProfile != settings.soundProfile ||
                previous.customRingtoneUri != settings.customRingtoneUri ||
                previous.hapticFeedbackEnabled != settings.hapticFeedbackEnabled
            if (channelChanged) {
                NotificationChannels.createAll(appContext, settings)
            }

            val periodicChanged = previous.periodicEnabled != settings.periodicEnabled ||
                previous.periodicIntervalMinutes != settings.periodicIntervalMinutes
            if (periodicChanged) {
                alarmScheduler.syncPeriodicReminders(settings)
            }

            if (previous.midSessionEnabled != settings.midSessionEnabled) {
                val active = repository.getActiveSession()
                if (active != null && active.status == SessionStatus.RUNNING) {
                    alarmScheduler.scheduleSessionAlarms(
                        sessionId = active.id,
                        startedAtMillis = active.startedAtMillis,
                        expectedEndAtMillis = active.expectedEndAtMillis,
                        midSessionEnabled = settings.midSessionEnabled,
                        plannedDurationSeconds = active.plannedDurationSeconds
                    )
                }
            }
        }
    }

    fun previewNotificationRingtone() {
        soundEngine.previewNotificationRingtone(preferences.value.reminderSettings)
    }

    fun previewWarningSound() {
        soundEngine.previewWarningChime()
    }

    override fun onCleared() {
        soundEngine.stopPlayback()
        super.onCleared()
    }

    fun updateDecisionWeights(weights: DecisionWeights) {
        if (!weights.isValid()) return
        viewModelScope.launch {
            preferencesRepository.updateDecisionWeights(weights)
        }
    }

    fun resetDecisionWeights() {
        viewModelScope.launch {
            preferencesRepository.updateDecisionWeights(DecisionWeights.DEFAULT)
        }
    }

    fun updateTimeBudget(config: TimeBudgetConfig) {
        viewModelScope.launch {
            preferencesRepository.updateTimeBudget(config)
        }
    }

    fun resetTimeBudget() {
        viewModelScope.launch {
            preferencesRepository.updateTimeBudget(TimeBudgetConfig.DEFAULT)
        }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = backupManager.exportJson()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }.onSuccess {
                _statusMessage.value = appContext.getString(R.string.settings_backup_success)
            }.onFailure { err ->
                _statusMessage.value = appContext.getString(
                    R.string.settings_backup_error,
                    err.localizedMessage ?: err.javaClass.simpleName
                )
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Cannot read selected file")
                }
                backupManager.importJson(raw)
            }.onSuccess { summary ->
                alarmScheduler.cancelSessionAlarms()
                FocusSessionService.stop(appContext)
                notificationHelper.cancelSessionAlerts()

                val updatedPrefs = preferencesRepository.getCurrentPreferences()
                NotificationChannels.createAll(appContext, updatedPrefs.reminderSettings)
                val exerciseKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()
                alarmScheduler.syncPeriodicReminders(updatedPrefs.reminderSettings)
                alarmScheduler.syncExerciseReminder(updatedPrefs.exerciseSettings, exerciseKeys)

                val restoredActive = repository.getActiveSession()
                if (restoredActive != null && restoredActive.status == SessionStatus.RUNNING) {
                    val now = System.currentTimeMillis()
                    if (restoredActive.expectedEndAtMillis > now) {
                        alarmScheduler.scheduleSessionAlarms(
                            sessionId = restoredActive.id,
                            startedAtMillis = restoredActive.startedAtMillis,
                            expectedEndAtMillis = restoredActive.expectedEndAtMillis,
                            midSessionEnabled = updatedPrefs.reminderSettings.midSessionEnabled,
                            plannedDurationSeconds = restoredActive.plannedDurationSeconds,
                            nowMillis = now
                        )
                        val task = repository.getTaskById(restoredActive.taskId)
                        if (task != null) {
                            FocusSessionService.startOrUpdate(
                                context = appContext,
                                sessionId = restoredActive.id,
                                taskTitle = task.title,
                                expectedOutcome = task.expectedOutcome,
                                expectedEndAtMillis = restoredActive.expectedEndAtMillis
                            )
                        }
                    }
                }

                FocusGateWidgetUpdater.requestUpdate(appContext)
                _statusMessage.value = appContext.getString(
                    R.string.settings_import_success,
                    summary.projectsCount,
                    summary.tasksCount,
                    summary.sessionsCount
                )
            }.onFailure { err ->
                _statusMessage.value = appContext.getString(
                    R.string.settings_backup_error,
                    err.localizedMessage ?: err.javaClass.simpleName
                )
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csvText = backupManager.exportCsv()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csvText.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }.onSuccess {
                _statusMessage.value = appContext.getString(R.string.settings_backup_success)
            }.onFailure { err ->
                _statusMessage.value = appContext.getString(
                    R.string.settings_backup_error,
                    err.localizedMessage ?: err.javaClass.simpleName
                )
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            alarmScheduler.cancelSessionAlarms()
            alarmScheduler.cancelExerciseReminder()
            FocusSessionService.stop(appContext)
            notificationHelper.cancelSessionAlerts()
            notificationHelper.cancelExerciseNotification()
            repository.clearAllUserData()
            FocusGateWidgetUpdater.requestUpdate(appContext)
            _statusMessage.value = appContext.getString(R.string.settings_cleared_success)
        }
    }
}
