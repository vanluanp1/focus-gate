package com.focusgate.app.ui.screens.gate

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.data.repository.StartSessionOutcome
import com.focusgate.app.domain.engine.DecisionEngine
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.engine.TimeBudgetCalculator
import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.DecisionInput
import com.focusgate.app.domain.model.DecisionResult
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.OutcomeSpecificityCheck
import com.focusgate.app.domain.model.ReminderSettings
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.system.notification.FocusSessionService
import com.focusgate.app.system.notification.SessionAlarmScheduler
import com.focusgate.app.system.sound.FocusSoundEngine
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.GateMood
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class GateStep {
    TASK_TITLE,
    PROJECT_AND_TYPE,
    Q1_CASH_FLOW,
    Q2_STRATEGIC,
    Q3_ASSET,
    Q4_BOTTLENECK,
    Q5_NECESSITY,
    Q6_OUTCOME,
    DURATION
}

data class FocusGateUiState(
    val currentStep: GateStep = GateStep.TASK_TITLE,
    val isForwardTransition: Boolean = true,
    val taskTitle: String = "",
    val selectedProjectId: String? = null,
    val isPersonalRecovery: Boolean = false,
    val cashFlow: CashFlowAnswer? = null,
    val strategicAlignment: TriStateAnswer? = null,
    val assetBuilding: TriStateAnswer? = null,
    val solvesBottleneck: TriStateAnswer? = null,
    val necessity: NecessityAnswer? = null,
    val expectedOutcome: String = "",
    val outcomeCheck: OutcomeSpecificityCheck = OutcomeSpecificityCheck(isSpecific = false, isEmpty = true),
    val durationMinutes: Int = 25,
    val customDurationInput: String = "",
    val isCustomDuration: Boolean = false,
    val showTitleError: Boolean = false,
    val decision: DecisionResult? = null,
    val selectedCategory: WorkCategory = WorkCategory.MAINTENANCE,
    val activeConflictSessionId: String? = null,
    val showExplorationBudgetWarning: Boolean = false,
    val isSaving: Boolean = false
) {
    val activeFlowSteps: List<GateStep>
        get() = if (isPersonalRecovery) {
            listOf(
                GateStep.TASK_TITLE,
                GateStep.PROJECT_AND_TYPE,
                GateStep.Q6_OUTCOME,
                GateStep.DURATION
            )
        } else {
            GateStep.entries
        }

    val currentStepNumber: Int
        get() = (activeFlowSteps.indexOf(currentStep).coerceAtLeast(0)) + 1

    val totalSteps: Int
        get() = activeFlowSteps.size

    /**
     * Live behavioral mood for the currently displayed Focus Gate step — drives dynamic
     * full-screen theme tinting and emphatic warning animations when selecting "Không" or "Chưa rõ".
     */
    val currentMood: GateMood
        get() = when (currentStep) {
            GateStep.Q1_CASH_FLOW -> when (cashFlow) {
                CashFlowAnswer.DIRECT_CLEAR, CashFlowAnswer.FUTURE_POTENTIAL -> GateMood.POSITIVE
                CashFlowAnswer.UNKNOWN -> GateMood.UNCERTAIN
                CashFlowAnswer.NONE -> GateMood.NEGATIVE
                null -> GateMood.NEUTRAL
            }
            GateStep.Q2_STRATEGIC -> triStateToMood(strategicAlignment)
            GateStep.Q3_ASSET -> triStateToMood(assetBuilding)
            GateStep.Q4_BOTTLENECK -> triStateToMood(solvesBottleneck)
            GateStep.Q5_NECESSITY -> when (necessity) {
                NecessityAnswer.NEED_NOW -> GateMood.POSITIVE
                NecessityAnswer.CAN_WAIT -> GateMood.UNCERTAIN
                NecessityAnswer.CAN_DELEGATE -> GateMood.DELEGATE
                NecessityAnswer.CAN_ELIMINATE -> GateMood.NEGATIVE
                null -> GateMood.NEUTRAL
            }
            GateStep.Q6_OUTCOME -> {
                if (!isPersonalRecovery && expectedOutcome.isNotBlank() && !outcomeCheck.isSpecific) {
                    GateMood.UNCERTAIN
                } else if (expectedOutcome.isNotBlank()) {
                    GateMood.POSITIVE
                } else {
                    GateMood.NEUTRAL
                }
            }
            else -> GateMood.NEUTRAL
        }

    private fun triStateToMood(answer: TriStateAnswer?): GateMood = when (answer) {
        TriStateAnswer.YES -> GateMood.POSITIVE
        TriStateAnswer.UNCLEAR -> GateMood.UNCERTAIN
        TriStateAnswer.NO -> GateMood.NEGATIVE
        null -> GateMood.NEUTRAL
    }
}

@HiltViewModel
class FocusGateViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: FocusGateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val decisionEngine: DecisionEngine,
    private val timeBudgetCalculator: TimeBudgetCalculator,
    private val timerCalculator: SessionTimerCalculator,
    private val alarmScheduler: SessionAlarmScheduler,
    private val soundEngine: FocusSoundEngine
) : ViewModel() {

    val projects: StateFlow<List<ProjectEntity>> = repository.observeSelectableProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentTasks: StateFlow<List<TaskEntity>> = repository.observeRecentTasks(12)
        .map { list -> list.distinctBy { it.title.trim().lowercase() }.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(FocusGateUiState())
    val uiState: StateFlow<FocusGateUiState> = _uiState.asStateFlow()

    private var prefillApplied: Boolean = false
    private var currentWeights: DecisionWeights = DecisionWeights.DEFAULT
    private var currentReminderSettings: ReminderSettings = ReminderSettings.DEFAULT

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                currentWeights = prefs.decisionWeights
                currentReminderSettings = prefs.reminderSettings
            }
        }
    }

    fun applyPrefillOnce(title: String, projectId: String?) {
        if (prefillApplied) return
        prefillApplied = true
        if (title.isNotBlank() || !projectId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    taskTitle = title,
                    selectedProjectId = projectId?.takeIf { id -> id.isNotBlank() }
                )
            }
        }
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(taskTitle = value, showTitleError = false) }
    }

    fun pickRecentTask(task: TaskEntity) {
        _uiState.update {
            it.copy(
                taskTitle = task.title,
                selectedProjectId = task.projectId,
                showTitleError = false
            )
        }
    }

    fun submitTaskTitleStep() {
        if (_uiState.value.taskTitle.trim().isEmpty()) {
            _uiState.update { it.copy(showTitleError = true) }
            return
        }
        advanceToStep(GateStep.PROJECT_AND_TYPE)
    }

    fun selectProjectAndAdvance(projectId: String?) {
        _uiState.update {
            it.copy(
                selectedProjectId = projectId,
                isPersonalRecovery = false,
                currentStep = GateStep.Q1_CASH_FLOW,
                isForwardTransition = true
            )
        }
    }

    fun selectPersonalRecoveryAndAdvance() {
        _uiState.update {
            it.copy(
                selectedProjectId = null,
                isPersonalRecovery = true,
                currentStep = GateStep.Q6_OUTCOME,
                isForwardTransition = true
            )
        }
    }

    // Live interactive selection with immediate sound + haptic behavioral reinforcement
    fun selectCashFlow(answer: CashFlowAnswer) {
        _uiState.update { it.copy(cashFlow = answer) }
        when (answer) {
            CashFlowAnswer.DIRECT_CLEAR, CashFlowAnswer.FUTURE_POTENTIAL ->
                soundEngine.playPositiveConfirm(currentReminderSettings)
            CashFlowAnswer.UNKNOWN ->
                soundEngine.playCautionNudge(currentReminderSettings)
            CashFlowAnswer.NONE ->
                soundEngine.playWarningPause(currentReminderSettings)
        }
    }

    fun selectStrategic(answer: TriStateAnswer) {
        _uiState.update { it.copy(strategicAlignment = answer) }
        playTriStateFeedback(answer)
    }

    fun selectAsset(answer: TriStateAnswer) {
        _uiState.update { it.copy(assetBuilding = answer) }
        playTriStateFeedback(answer)
    }

    fun selectBottleneck(answer: TriStateAnswer) {
        _uiState.update { it.copy(solvesBottleneck = answer) }
        playTriStateFeedback(answer)
    }

    fun selectNecessity(answer: NecessityAnswer) {
        _uiState.update { it.copy(necessity = answer) }
        when (answer) {
            NecessityAnswer.NEED_NOW -> soundEngine.playPositiveConfirm(currentReminderSettings)
            NecessityAnswer.CAN_WAIT, NecessityAnswer.CAN_DELEGATE -> soundEngine.playCautionNudge(currentReminderSettings)
            NecessityAnswer.CAN_ELIMINATE -> soundEngine.playWarningPause(currentReminderSettings)
        }
    }

    private fun playTriStateFeedback(answer: TriStateAnswer) {
        when (answer) {
            TriStateAnswer.YES -> soundEngine.playPositiveConfirm(currentReminderSettings)
            TriStateAnswer.UNCLEAR -> soundEngine.playCautionNudge(currentReminderSettings)
            TriStateAnswer.NO -> soundEngine.playWarningPause(currentReminderSettings)
        }
    }

    fun advanceFromCurrentStep() {
        val state = _uiState.value
        val next = when (state.currentStep) {
            GateStep.TASK_TITLE -> GateStep.PROJECT_AND_TYPE
            GateStep.PROJECT_AND_TYPE -> if (state.isPersonalRecovery) GateStep.Q6_OUTCOME else GateStep.Q1_CASH_FLOW
            GateStep.Q1_CASH_FLOW -> GateStep.Q2_STRATEGIC
            GateStep.Q2_STRATEGIC -> GateStep.Q3_ASSET
            GateStep.Q3_ASSET -> GateStep.Q4_BOTTLENECK
            GateStep.Q4_BOTTLENECK -> GateStep.Q5_NECESSITY
            GateStep.Q5_NECESSITY -> GateStep.Q6_OUTCOME
            GateStep.Q6_OUTCOME -> GateStep.DURATION
            GateStep.DURATION -> return
        }
        advanceToStep(next)
    }

    fun updateExpectedOutcome(value: String) {
        val check = decisionEngine.checkOutcomeSpecificity(value)
        _uiState.update { it.copy(expectedOutcome = value, outcomeCheck = check) }
    }

    fun submitOutcomeStep() {
        advanceToStep(GateStep.DURATION)
    }

    fun selectPresetDuration(minutes: Int) {
        _uiState.update {
            it.copy(
                durationMinutes = minutes,
                isCustomDuration = false,
                customDurationInput = ""
            )
        }
    }

    fun selectCustomDurationMode() {
        _uiState.update {
            it.copy(
                isCustomDuration = true,
                customDurationInput = it.durationMinutes.toString()
            )
        }
    }

    fun updateCustomDurationInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(3)
        val parsed = digitsOnly.toIntOrNull()?.coerceIn(5, 360)
        _uiState.update {
            it.copy(
                customDurationInput = digitsOnly,
                durationMinutes = parsed ?: it.durationMinutes
            )
        }
    }

    fun stepBack(): Boolean {
        val state = _uiState.value
        val steps = state.activeFlowSteps
        val idx = steps.indexOf(state.currentStep)
        if (idx <= 0) return false
        _uiState.update {
            it.copy(
                currentStep = steps[idx - 1],
                isForwardTransition = false
            )
        }
        return true
    }

    private fun advanceToStep(step: GateStep) {
        _uiState.update {
            it.copy(
                currentStep = step,
                isForwardTransition = true
            )
        }
    }

    private var isEvaluating: Boolean = false

    fun evaluate(onEvaluated: () -> Unit) {
        if (isEvaluating) return
        val current = _uiState.value
        if (current.taskTitle.trim().isEmpty()) {
            _uiState.update {
                it.copy(
                    currentStep = GateStep.TASK_TITLE,
                    isForwardTransition = false,
                    showTitleError = true
                )
            }
            return
        }

        val input = buildDecisionInput(current)
        val result = decisionEngine.evaluate(input = input, weights = currentWeights)

        isEvaluating = true
        viewModelScope.launch {
            try {
                val activeSession = repository.getActiveSession()
                val explorationOver = checkExplorationOverBudget(result.suggestedCategory)
                _uiState.update {
                    it.copy(
                        decision = result,
                        selectedCategory = result.suggestedCategory,
                        activeConflictSessionId = activeSession?.id,
                        showExplorationBudgetWarning = explorationOver
                    )
                }
                onEvaluated()
            } finally {
                isEvaluating = false
            }
        }
    }

    fun overrideCategory(category: WorkCategory) {
        viewModelScope.launch {
            val explorationOver = checkExplorationOverBudget(category)
            _uiState.update {
                it.copy(
                    selectedCategory = category,
                    showExplorationBudgetWarning = explorationOver
                )
            }
        }
    }

    fun startFocusSession(onStarted: (sessionId: String) -> Unit) {
        val state = _uiState.value
        val decision = state.decision ?: return
        if (state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val input = buildDecisionInput(state)
            val outcome = repository.startNewTaskSession(
                title = state.taskTitle,
                projectId = state.selectedProjectId,
                selectedCategory = state.selectedCategory,
                expectedOutcome = state.expectedOutcome,
                plannedDurationMinutes = state.durationMinutes,
                input = input,
                decision = decision
            )
            when (outcome) {
                is StartSessionOutcome.Started -> {
                    val prefs = preferencesRepository.getCurrentPreferences()
                    soundEngine.playSessionStart(prefs.reminderSettings)
                    alarmScheduler.scheduleSessionAlarms(
                        sessionId = outcome.session.id,
                        startedAtMillis = outcome.session.startedAtMillis,
                        expectedEndAtMillis = outcome.session.expectedEndAtMillis,
                        midSessionEnabled = prefs.reminderSettings.midSessionEnabled
                    )
                    FocusSessionService.startOrUpdate(
                        context = appContext,
                        sessionId = outcome.session.id,
                        taskTitle = outcome.task.title,
                        expectedOutcome = outcome.task.expectedOutcome,
                        expectedEndAtMillis = outcome.session.expectedEndAtMillis
                    )
                    FocusGateWidgetUpdater.requestUpdate(appContext)
                    _uiState.update { it.copy(isSaving = false) }
                    onStarted(outcome.session.id)
                }
                is StartSessionOutcome.BlockedByActiveSession -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            activeConflictSessionId = outcome.activeSession.id
                        )
                    }
                }
            }
        }
    }

    fun recordDecision(targetStatus: TaskStatus, onDone: () -> Unit) {
        val state = _uiState.value
        val decision = state.decision ?: return
        if (state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repository.recordDecisionWithoutSession(
                title = state.taskTitle,
                projectId = state.selectedProjectId,
                selectedCategory = state.selectedCategory,
                expectedOutcome = state.expectedOutcome,
                plannedDurationMinutes = state.durationMinutes,
                input = buildDecisionInput(state),
                decision = decision,
                targetStatus = targetStatus
            )
            _uiState.update { it.copy(isSaving = false) }
            onDone()
        }
    }

    private fun buildDecisionInput(state: FocusGateUiState): DecisionInput = DecisionInput(
        cashFlow = state.cashFlow ?: CashFlowAnswer.UNKNOWN,
        strategicAlignment = state.strategicAlignment ?: TriStateAnswer.UNCLEAR,
        assetBuilding = state.assetBuilding ?: TriStateAnswer.UNCLEAR,
        solvesBottleneck = state.solvesBottleneck ?: TriStateAnswer.UNCLEAR,
        necessity = state.necessity ?: NecessityAnswer.CAN_WAIT,
        expectedOutcome = state.expectedOutcome,
        isPersonalRecovery = state.isPersonalRecovery
    )

    private suspend fun checkExplorationOverBudget(category: WorkCategory): Boolean {
        if (category != WorkCategory.EXPLORATION) return false
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayKey = Formatters.todayDateKey(zone)
        val goal = repository.getDailyGoal(todayKey)
        val prefs = preferencesRepository.getCurrentPreferences()
        val tasksById = repository.observeAllTasks().first().associateBy { it.id }
        val sessions = repository.observeAllSessions().first()
        val now = System.currentTimeMillis()

        val durations = mutableMapOf<WorkCategory, Long>()
        for (session in sessions) {
            val task = tasksById[session.taskId] ?: continue
            val split = timerCalculator.splitActiveSecondsByLocalDate(
                startedAtMillis = session.startedAtMillis,
                endedAtMillis = session.endedAtMillis ?: now,
                activeSeconds = session.actualActiveSeconds,
                zoneId = zone
            )
            val secs = split[today] ?: 0L
            if (secs > 0L) {
                durations[task.category] = (durations[task.category] ?: 0L) + secs
            }
        }
        val status = timeBudgetCalculator.calculate(
            durationsByCategory = durations,
            config = prefs.timeBudget,
            dailyExplorationCapMinutes = goal?.explorationLimitMinutes,
            daysInPeriod = 1
        )
        return status.isExplorationOverLimit
    }

    companion object {
        val DURATION_PRESETS = listOf(15, 25, 30, 45, 60, 90, 120)
    }
}
