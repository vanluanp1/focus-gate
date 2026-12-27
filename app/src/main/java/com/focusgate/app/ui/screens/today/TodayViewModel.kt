package com.focusgate.app.ui.screens.today

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.DailyGoalEntity
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.IdeaInboxEntity
import com.focusgate.app.data.local.entity.IncomeRecordEntity
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.AnalyticsCalculator
import com.focusgate.app.domain.engine.IncomeAnalyticsRecord
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.engine.TimeBudgetCalculator
import com.focusgate.app.domain.model.IncomeSummary
import com.focusgate.app.domain.model.ProjectStatus
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.ThemeMode
import com.focusgate.app.domain.model.UserPreferencesModel
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import com.focusgate.app.ui.components.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class TodayUiState(
    val dateKey: String = Formatters.todayDateKey(),
    val dailyGoal: DailyGoalEntity? = null,
    val activeSession: FocusSessionEntity? = null,
    val activeTask: TaskEntity? = null,
    val activeRemainingSeconds: Long = 0L,
    val activeProgressFraction: Float = 0f,
    val awaitingReviewSession: FocusSessionEntity? = null,
    val awaitingReviewTask: TaskEntity? = null,
    val todayFocusSeconds: Long = 0L,
    val todayIncome: IncomeSummary = IncomeSummary(),
    val recentTasks: List<TaskEntity> = emptyList(),
    val projectsById: Map<String, ProjectEntity> = emptyMap(),
    val activeProjectsCount: Int = 0,
    val savedIdeasCount: Int = 0,
    val isExplorationOverBudget: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIQUID_GLASS
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: FocusGateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val analyticsCalculator: AnalyticsCalculator,
    private val timeBudgetCalculator: TimeBudgetCalculator,
    private val timerCalculator: SessionTimerCalculator
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private val todayKeyFlow = tickerFlow
        .map { Formatters.todayDateKey() }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dailyGoalFlow = todayKeyFlow.flatMapLatest { key ->
        repository.observeDailyGoal(key)
    }

    private val baseDataFlow = combine(
        dailyGoalFlow,
        repository.observeActiveSession(),
        repository.observeAwaitingReviewSession(),
        repository.observeAllTasks(),
        repository.observeAllProjects()
    ) { goal, active, awaiting, tasks, projects ->
        TodayBaseBundle(goal, active, awaiting, tasks, projects)
    }

    private val metricsFlow = combine(
        repository.observeAllSessions(),
        repository.observeAllIncome(),
        repository.observeActiveIdeas(),
        preferencesRepository.preferencesFlow,
        tickerFlow
    ) { sessions, incomes, ideas, prefs, now ->
        TodayMetricsBundle(sessions, incomes, ideas, prefs, now)
    }

    val uiState: StateFlow<TodayUiState> = combine(baseDataFlow, metricsFlow) { base, metrics ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val endOfToday = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val tasksById = base.tasks.associateBy { it.id }
        val projectsById = base.projects.associateBy { it.id }

        val categorySecondsToday = mutableMapOf<WorkCategory, Long>()
        var todayTotalFocusSeconds = 0L

        for (session in metrics.sessions) {
            val task = tasksById[session.taskId] ?: continue
            val isFinished = session.status == SessionStatus.COMPLETED ||
                session.status == SessionStatus.ENDED_EARLY ||
                session.status == SessionStatus.AWAITING_REVIEW
            val sessionEndMillis = session.endedAtMillis ?: metrics.now
            val activeSeconds = if (isFinished) {
                session.actualActiveSeconds
            } else {
                timerCalculator.calculateSnapshot(
                    startedAtMillis = session.startedAtMillis,
                    plannedDurationSeconds = session.plannedDurationSeconds,
                    accumulatedPauseMillis = session.accumulatedPauseMillis,
                    pausedAtMillis = session.pausedAtMillis,
                    endedAtMillis = null,
                    status = session.status,
                    nowMillis = metrics.now
                ).activeElapsedSeconds
            }

            if (activeSeconds > 0L) {
                val split = timerCalculator.splitActiveSecondsByLocalDate(
                    startedAtMillis = session.startedAtMillis,
                    endedAtMillis = sessionEndMillis,
                    activeSeconds = activeSeconds,
                    zoneId = zone
                )
                val secsToday = split[today] ?: 0L
                if (secsToday > 0L) {
                    todayTotalFocusSeconds += secsToday
                    categorySecondsToday[task.category] =
                        (categorySecondsToday[task.category] ?: 0L) + secsToday
                }
            }
        }

        val todayIncomes = metrics.incomes
            .filter { it.recordedAtMillis in startOfToday until endOfToday }
            .map {
                IncomeAnalyticsRecord(
                    recordId = it.id,
                    projectId = it.projectId,
                    amount = it.amount,
                    currency = it.currency,
                    status = it.status
                )
            }
        val incomeSummary = analyticsCalculator.summarizeIncome(todayIncomes)

        val budgetStatus = timeBudgetCalculator.calculate(
            durationsByCategory = categorySecondsToday,
            config = metrics.prefs.timeBudget,
            dailyExplorationCapMinutes = base.goal?.explorationLimitMinutes,
            daysInPeriod = 1
        )

        val activeSnap = base.active?.let { active ->
            timerCalculator.calculateSnapshot(
                startedAtMillis = active.startedAtMillis,
                plannedDurationSeconds = active.plannedDurationSeconds,
                accumulatedPauseMillis = active.accumulatedPauseMillis,
                pausedAtMillis = active.pausedAtMillis,
                endedAtMillis = active.endedAtMillis,
                status = active.status,
                nowMillis = metrics.now
            )
        }

        val recentDistinct = base.tasks
            .distinctBy { it.title.trim().lowercase() }
            .take(5)

        val activeProjectCount = base.projects.count {
            it.status == ProjectStatus.ACTIVE || it.status == ProjectStatus.EXPERIMENT
        }

        TodayUiState(
            dateKey = Formatters.todayDateKey(zone),
            dailyGoal = base.goal,
            activeSession = base.active,
            activeTask = base.active?.let { tasksById[it.taskId] },
            activeRemainingSeconds = activeSnap?.remainingSeconds ?: 0L,
            activeProgressFraction = activeSnap?.progressFraction ?: 0f,
            awaitingReviewSession = base.awaiting,
            awaitingReviewTask = base.awaiting?.let { tasksById[it.taskId] },
            todayFocusSeconds = todayTotalFocusSeconds,
            todayIncome = incomeSummary,
            recentTasks = recentDistinct,
            projectsById = projectsById,
            activeProjectsCount = activeProjectCount,
            savedIdeasCount = metrics.ideas.size,
            isExplorationOverBudget = budgetStatus.isExplorationOverLimit,
            themeMode = metrics.prefs.themeMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState()
    )

    fun toggleOutcomeDone(index: Int) {
        viewModelScope.launch {
            repository.toggleDailyOutcomeDone(Formatters.todayDateKey(), index)
            FocusGateWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun cycleQuickTheme() {
        viewModelScope.launch {
            val next = when (uiState.value.themeMode) {
                ThemeMode.LIQUID_GLASS -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.LIQUID_GLASS
                ThemeMode.SYSTEM -> ThemeMode.LIQUID_GLASS
            }
            preferencesRepository.setThemeMode(next)
        }
    }

    private data class TodayBaseBundle(
        val goal: DailyGoalEntity?,
        val active: FocusSessionEntity?,
        val awaiting: FocusSessionEntity?,
        val tasks: List<TaskEntity>,
        val projects: List<ProjectEntity>
    )

    private data class TodayMetricsBundle(
        val sessions: List<FocusSessionEntity>,
        val incomes: List<IncomeRecordEntity>,
        val ideas: List<IdeaInboxEntity>,
        val prefs: UserPreferencesModel,
        val now: Long
    )
}
