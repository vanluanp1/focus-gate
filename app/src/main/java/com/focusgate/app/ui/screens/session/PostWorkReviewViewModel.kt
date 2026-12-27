package com.focusgate.app.ui.screens.session

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.IncomeInputParser
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.system.notification.FocusSessionService
import com.focusgate.app.system.notification.NotificationHelper
import com.focusgate.app.system.notification.SessionAlarmScheduler
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PostWorkReviewUiState(
    val session: FocusSessionEntity? = null,
    val task: TaskEntity? = null,
    val outcomeResult: OutcomeResult = OutcomeResult.ACHIEVED,
    val actualValueType: ActualValueType = ActualValueType.BUILT_ASSET,
    val incomeAmountInput: String = "",
    val incomeCurrency: CurrencyCode = CurrencyCode.VND,
    val incomeStatus: IncomeStatus = IncomeStatus.RECEIVED,
    val actualOutcomeNote: String = "",
    val reflectionChoice: ReflectionChoice = ReflectionChoice.YES,
    val isSaving: Boolean = false
)

@HiltViewModel
class PostWorkReviewViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val repository: FocusGateRepository,
    private val alarmScheduler: SessionAlarmScheduler,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val sessionId: String = savedStateHandle.get<String>("sessionId").orEmpty()
    private val endedEarlyArg: Boolean = savedStateHandle.get<Boolean>("endedEarly") ?: false
    private val quickFinishArg: Boolean = savedStateHandle.get<Boolean>("quickFinish") ?: false
    private var resolvedEndedEarly: Boolean = endedEarlyArg

    private val _uiState = MutableStateFlow(PostWorkReviewUiState())
    val uiState: StateFlow<PostWorkReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            var session = repository.getSessionById(sessionId)
            // Handle direct notification actions (Complete / Stop) without Android 12+ trampoline blocks
            if (quickFinishArg && session != null &&
                (session.status == SessionStatus.RUNNING || session.status == SessionStatus.PAUSED)
            ) {
                session = repository.finishSessionForReview(
                    sessionId = session.id,
                    endedEarly = endedEarlyArg
                )
                alarmScheduler.cancelSessionAlarms()
                FocusSessionService.stop(appContext)
                notificationHelper.cancelSessionAlerts()
                FocusGateWidgetUpdater.requestUpdate(appContext)
            }

            // Preserve early-ended classification even when resuming a deferred review from TodayScreen
            resolvedEndedEarly = endedEarlyArg || (
                session != null &&
                    session.status == SessionStatus.AWAITING_REVIEW &&
                    session.plannedDurationSeconds > 0L &&
                    session.actualActiveSeconds < session.plannedDurationSeconds
                )

            val task = session?.let { repository.getTaskById(it.taskId) }
            val defaultValue = when (task?.category) {
                WorkCategory.CASH_FLOW -> ActualValueType.GENERATED_INCOME
                WorkCategory.GROWTH -> ActualValueType.CREATED_REVENUE_OPPORTUNITY
                WorkCategory.ASSET_BUILDING -> ActualValueType.BUILT_ASSET
                WorkCategory.EXPLORATION -> ActualValueType.USEFUL_KNOWLEDGE
                WorkCategory.PERSONAL_RECOVERY, WorkCategory.MAINTENANCE -> ActualValueType.NECESSARY_OBLIGATION
                WorkCategory.POTENTIAL_NOISE -> ActualValueType.NO_CLEAR_VALUE
                null -> ActualValueType.BUILT_ASSET
            }
            _uiState.update {
                it.copy(
                    session = session,
                    task = task,
                    actualValueType = session?.actualValueType ?: defaultValue,
                    outcomeResult = session?.completionResult
                        ?: if (resolvedEndedEarly) OutcomeResult.PARTIAL else OutcomeResult.ACHIEVED,
                    actualOutcomeNote = session?.actualOutcomeNote.orEmpty(),
                    reflectionChoice = session?.reflectionChoice ?: ReflectionChoice.YES
                )
            }
        }
    }

    fun selectOutcome(result: OutcomeResult) {
        _uiState.update { it.copy(outcomeResult = result) }
    }

    fun selectActualValue(valueType: ActualValueType) {
        _uiState.update { it.copy(actualValueType = valueType) }
    }

    fun updateIncomeInput(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(incomeAmountInput = cleaned) }
    }

    fun selectCurrency(currency: CurrencyCode) {
        _uiState.update { it.copy(incomeCurrency = currency) }
    }

    fun selectIncomeStatus(status: IncomeStatus) {
        _uiState.update { it.copy(incomeStatus = status) }
    }

    fun updateActualNote(note: String) {
        _uiState.update { it.copy(actualOutcomeNote = note) }
    }

    fun selectReflection(choice: ReflectionChoice) {
        _uiState.update { it.copy(reflectionChoice = choice) }
    }

    fun saveReview(onSaved: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving || state.session == null) return

        val parsedAmount = IncomeInputParser.parse(state.incomeAmountInput, state.incomeCurrency)

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                repository.submitPostWorkReview(
                    sessionId = state.session.id,
                    outcomeResult = state.outcomeResult,
                    actualValueType = state.actualValueType,
                    actualOutcomeNote = state.actualOutcomeNote,
                    reflectionChoice = state.reflectionChoice,
                    incomeAmount = parsedAmount,
                    incomeCurrency = state.incomeCurrency,
                    incomeStatus = state.incomeStatus,
                    endedEarly = resolvedEndedEarly
                )
                FocusGateWidgetUpdater.requestUpdate(appContext)
                onSaved()
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
