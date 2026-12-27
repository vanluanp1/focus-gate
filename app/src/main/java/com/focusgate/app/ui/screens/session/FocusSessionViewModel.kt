package com.focusgate.app.ui.screens.session

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.SessionExtensionEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.model.ExtensionReason
import com.focusgate.app.domain.model.SessionClockSnapshot
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.system.notification.FocusSessionService
import com.focusgate.app.system.notification.NotificationHelper
import com.focusgate.app.system.notification.SessionAlarmScheduler
import com.focusgate.app.system.sound.FocusSoundEngine
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FocusSessionUiState(
    val session: FocusSessionEntity? = null,
    val task: TaskEntity? = null,
    val extensions: List<SessionExtensionEntity> = emptyList(),
    val clock: SessionClockSnapshot = SessionClockSnapshot(0L, 0L, 0L, 0L, false, 0f),
    val defaultExtensionMinutes: Int = 15,
    val isLoading: Boolean = true
)

@HiltViewModel
class FocusSessionViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val savedStateHandle: SavedStateHandle,
    private val repository: FocusGateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val timerCalculator: SessionTimerCalculator,
    private val alarmScheduler: SessionAlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val soundEngine: FocusSoundEngine
) : ViewModel() {

    private var playedExpiryChimeForExpectedEnd: Long = -1L
    private var observedRunningUnexpiredForExpectedEnd: Long = -1L
    private var isMutating: Boolean = false

    private val sessionId: String = savedStateHandle.get<String>("sessionId").orEmpty()

    private val _showExtendDialog = MutableStateFlow(savedStateHandle.get<Boolean>("openExtend") ?: false)
    val showExtendDialog: StateFlow<Boolean> = _showExtendDialog.asStateFlow()

    init {
        viewModelScope.launch {
            savedStateHandle.getStateFlow("openExtend", false).collect { shouldOpen ->
                if (shouldOpen) {
                    _showExtendDialog.value = true
                    savedStateHandle["openExtend"] = false
                }
            }
        }
    }

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(500L)
        }
    }

    private val sessionFlow = repository.observeSessionById(sessionId)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val taskFlow = sessionFlow.flatMapLatest { session ->
        if (session == null) flowOf(null) else repository.observeTaskById(session.taskId)
    }

    val uiState: StateFlow<FocusSessionUiState> = combine(
        sessionFlow,
        taskFlow,
        repository.observeExtensionsForSession(sessionId),
        preferencesRepository.preferencesFlow,
        ticker
    ) { session, task, extensions, prefs, now ->
        if (session == null) {
            FocusSessionUiState(isLoading = false)
        } else {
            val clock = timerCalculator.calculateSnapshot(
                startedAtMillis = session.startedAtMillis,
                plannedDurationSeconds = session.plannedDurationSeconds,
                accumulatedPauseMillis = session.accumulatedPauseMillis,
                pausedAtMillis = session.pausedAtMillis,
                endedAtMillis = session.endedAtMillis,
                status = session.status,
                nowMillis = now
            )
            if (session.status == SessionStatus.RUNNING && !clock.isExpired) {
                observedRunningUnexpiredForExpectedEnd = session.expectedEndAtMillis
            } else if (clock.isExpired &&
                observedRunningUnexpiredForExpectedEnd == session.expectedEndAtMillis &&
                playedExpiryChimeForExpectedEnd != session.expectedEndAtMillis
            ) {
                playedExpiryChimeForExpectedEnd = session.expectedEndAtMillis
                soundEngine.playSessionCompleteAlert(prefs.reminderSettings)
            }
            FocusSessionUiState(
                session = session,
                task = task,
                extensions = extensions,
                clock = clock,
                defaultExtensionMinutes = prefs.reminderSettings.defaultExtensionMinutes,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusSessionUiState()
    )

    fun openExtendDialog() {
        _showExtendDialog.value = true
    }

    fun dismissExtendDialog() {
        _showExtendDialog.value = false
    }

    fun togglePauseResume() {
        val session = uiState.value.session ?: return
        val task = uiState.value.task
        if (isMutating) return
        isMutating = true
        viewModelScope.launch {
            try {
                if (session.status == SessionStatus.RUNNING) {
                    repository.pauseSession(session.id)
                    alarmScheduler.cancelSessionAlarms()
                    FocusSessionService.stop(appContext)
                } else if (session.status == SessionStatus.PAUSED) {
                    val resumed = repository.resumeSession(session.id) ?: return@launch
                    val prefs = preferencesRepository.getCurrentPreferences()
                    alarmScheduler.scheduleSessionAlarms(
                        sessionId = resumed.id,
                        startedAtMillis = resumed.startedAtMillis,
                        expectedEndAtMillis = resumed.expectedEndAtMillis,
                        midSessionEnabled = prefs.reminderSettings.midSessionEnabled,
                        plannedDurationSeconds = resumed.plannedDurationSeconds
                    )
                    if (task != null) {
                        FocusSessionService.startOrUpdate(
                            context = appContext,
                            sessionId = resumed.id,
                            taskTitle = task.title,
                            expectedOutcome = task.expectedOutcome,
                            expectedEndAtMillis = resumed.expectedEndAtMillis
                        )
                    }
                }
                FocusGateWidgetUpdater.requestUpdate(appContext)
            } finally {
                isMutating = false
            }
        }
    }

    fun extendSession(addedMinutes: Int, reason: ExtensionReason, note: String) {
        val session = uiState.value.session ?: return
        val task = uiState.value.task
        if (isMutating) return
        isMutating = true
        _showExtendDialog.value = false
        viewModelScope.launch {
            try {
                val extended = repository.extendSession(
                    sessionId = session.id,
                    addedMinutes = addedMinutes,
                    reason = reason,
                    note = note
                ) ?: return@launch
                val prefs = preferencesRepository.getCurrentPreferences()
                notificationHelper.cancelSessionAlerts()
                alarmScheduler.scheduleSessionAlarms(
                    sessionId = extended.id,
                    startedAtMillis = extended.startedAtMillis,
                    expectedEndAtMillis = extended.expectedEndAtMillis,
                    midSessionEnabled = prefs.reminderSettings.midSessionEnabled,
                    plannedDurationSeconds = extended.plannedDurationSeconds
                )
                if (task != null) {
                    FocusSessionService.startOrUpdate(
                        context = appContext,
                        sessionId = extended.id,
                        taskTitle = task.title,
                        expectedOutcome = task.expectedOutcome,
                        expectedEndAtMillis = extended.expectedEndAtMillis
                    )
                }
                FocusGateWidgetUpdater.requestUpdate(appContext)
            } finally {
                isMutating = false
            }
        }
    }

    fun finishSession(endedEarly: Boolean, onNavigateToReview: (sessionId: String, endedEarly: Boolean) -> Unit) {
        val session = uiState.value.session ?: return
        if (isMutating) return
        isMutating = true
        viewModelScope.launch {
            try {
                repository.finishSessionForReview(sessionId = session.id, endedEarly = endedEarly)
                alarmScheduler.cancelSessionAlarms()
                FocusSessionService.stop(appContext)
                notificationHelper.cancelSessionAlerts()
                FocusGateWidgetUpdater.requestUpdate(appContext)
                onNavigateToReview(session.id, endedEarly)
            } finally {
                isMutating = false
            }
        }
    }

    override fun onCleared() {
        soundEngine.stopPlayback()
        super.onCleared()
    }
}
