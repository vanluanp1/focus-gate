package com.focusgate.app.ui.screens.activity

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.data.repository.StartSessionOutcome
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.system.notification.FocusSessionService
import com.focusgate.app.system.notification.NotificationHelper
import com.focusgate.app.system.notification.SessionAlarmScheduler
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ActivityFilter {
    ALL,
    COMPLETED,
    SOMEDAY,
    DELEGATED,
    ELIMINATED
}

data class ActivityUiState(
    val filter: ActivityFilter = ActivityFilter.ALL,
    val tasks: List<TaskEntity> = emptyList(),
    val projectsById: Map<String, ProjectEntity> = emptyMap(),
    val activeSessionId: String? = null
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: FocusGateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: SessionAlarmScheduler,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val _filter = MutableStateFlow(ActivityFilter.ALL)
    private var isStartingSession: Boolean = false

    val uiState: StateFlow<ActivityUiState> = combine(
        _filter,
        repository.observeAllTasks(),
        repository.observeAllProjects(),
        repository.observeActiveSession()
    ) { filter, tasks, projects, active ->
        val filtered = when (filter) {
            ActivityFilter.ALL -> tasks
            ActivityFilter.COMPLETED -> tasks.filter { it.status == TaskStatus.COMPLETED }
            ActivityFilter.SOMEDAY -> tasks.filter { it.status == TaskStatus.SOMEDAY }
            ActivityFilter.DELEGATED -> tasks.filter { it.status == TaskStatus.DELEGATED }
            ActivityFilter.ELIMINATED -> tasks.filter { it.status == TaskStatus.ELIMINATED }
        }
        ActivityUiState(
            filter = filter,
            tasks = filtered,
            projectsById = projects.associateBy { it.id },
            activeSessionId = active?.id
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivityUiState()
    )

    fun setFilter(filter: ActivityFilter) {
        _filter.value = filter
    }

    fun startSessionForTask(
        taskId: String,
        onStarted: (sessionId: String) -> Unit,
        onConflictActiveSession: (activeSessionId: String) -> Unit
    ) {
        if (isStartingSession) return
        isStartingSession = true
        viewModelScope.launch {
            try {
                when (val outcome = repository.startSessionForExistingTask(taskId)) {
                    is StartSessionOutcome.Started -> {
                        val prefs = preferencesRepository.getCurrentPreferences()
                        alarmScheduler.scheduleSessionAlarms(
                            sessionId = outcome.session.id,
                            startedAtMillis = outcome.session.startedAtMillis,
                            expectedEndAtMillis = outcome.session.expectedEndAtMillis,
                            midSessionEnabled = prefs.reminderSettings.midSessionEnabled,
                            plannedDurationSeconds = outcome.session.plannedDurationSeconds
                        )
                        FocusSessionService.startOrUpdate(
                            context = appContext,
                            sessionId = outcome.session.id,
                            taskTitle = outcome.task.title,
                            expectedOutcome = outcome.task.expectedOutcome,
                            expectedEndAtMillis = outcome.session.expectedEndAtMillis
                        )
                        FocusGateWidgetUpdater.requestUpdate(appContext)
                        onStarted(outcome.session.id)
                    }
                    is StartSessionOutcome.BlockedByActiveSession -> {
                        onConflictActiveSession(outcome.activeSession.id)
                    }
                    null -> Unit
                }
            } finally {
                isStartingSession = false
            }
        }
    }

    fun markTaskStatus(taskId: String, status: TaskStatus) {
        viewModelScope.launch {
            repository.updateTaskStatus(taskId, status)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val active = repository.getActiveSession()
            if (active?.taskId == taskId) {
                alarmScheduler.cancelSessionAlarms()
                FocusSessionService.stop(appContext)
                notificationHelper.cancelSessionAlerts()
            }
            repository.deleteTask(taskId)
            FocusGateWidgetUpdater.requestUpdate(appContext)
        }
    }
}
