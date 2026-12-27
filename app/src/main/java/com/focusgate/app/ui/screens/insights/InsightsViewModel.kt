package com.focusgate.app.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.DailyGoalEntity
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.IncomeRecordEntity
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.SessionExtensionEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.local.entity.WeeklyReviewEntity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.AnalyticsCalculator
import com.focusgate.app.domain.engine.DailyGoalCompletionRecord
import com.focusgate.app.domain.engine.IncomeAnalyticsRecord
import com.focusgate.app.domain.engine.ProjectMetaRecord
import com.focusgate.app.domain.engine.SessionAnalyticsRecord
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.engine.TaskStatusRecord
import com.focusgate.app.domain.engine.TimeBudgetCalculator
import com.focusgate.app.domain.model.AnalyticsRange
import com.focusgate.app.domain.model.AnalyticsSummary
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.TimeBudgetStatus
import com.focusgate.app.domain.model.UserPreferencesModel
import com.focusgate.app.domain.model.WeeklySummary
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.ui.components.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class InsightsUiState(
    val range: AnalyticsRange = AnalyticsRange.WEEK,
    val analytics: AnalyticsSummary? = null,
    val timeBudget: TimeBudgetStatus? = null,
    val weeklySummary: WeeklySummary? = null
)

data class WeeklyReviewFormState(
    val weekKey: String = Formatters.currentWeekKey(),
    val nextWeekFocus: String = "",
    val notes: String = "",
    val isSaving: Boolean = false
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val repository: FocusGateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val analyticsCalculator: AnalyticsCalculator,
    private val timeBudgetCalculator: TimeBudgetCalculator,
    private val timerCalculator: SessionTimerCalculator
) : ViewModel() {

    private val _selectedRange = MutableStateFlow(AnalyticsRange.WEEK)
    private val weekKey = Formatters.currentWeekKey()

    private val _weeklyForm = MutableStateFlow(WeeklyReviewFormState(weekKey = weekKey))
    val weeklyForm: StateFlow<WeeklyReviewFormState> = _weeklyForm.asStateFlow()

    private val dataFlow = combine(
        repository.observeAllTasks(),
        repository.observeAllSessions(),
        repository.observeAllExtensions(),
        repository.observeAllIncome(),
        repository.observeAllProjects()
    ) { tasks, sessions, extensions, incomes, projects ->
        RawAnalyticsData(tasks, sessions, extensions, incomes, projects)
    }

    private val weekDateBounds: Pair<LocalDate, LocalDate>
        get() {
            val today = LocalDate.now()
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return monday to monday.plusDays(6)
        }

    private val todayKeyTicker = flow {
        while (true) {
            emit(Formatters.todayDateKey())
            delay(60_000L)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val weekGoalsFlow = todayKeyTicker.flatMapLatest {
        val (monday, sunday) = weekDateBounds
        repository.observeDailyGoalsInRange(
            monday.format(DateTimeFormatter.ISO_LOCAL_DATE),
            sunday.format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }

    val uiState: StateFlow<InsightsUiState> = combine(
        _selectedRange,
        dataFlow,
        preferencesRepository.preferencesFlow,
        weekGoalsFlow
    ) { range, raw, prefs, weekGoals ->
        buildInsightsState(range, raw, prefs, weekGoals)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState()
    )

    init {
        viewModelScope.launch {
            repository.observeWeeklyReview(weekKey).first()?.let { existing ->
                _weeklyForm.update {
                    it.copy(
                        nextWeekFocus = existing.nextWeekFocus,
                        notes = existing.notes
                    )
                }
            }
        }
    }

    fun selectRange(range: AnalyticsRange) {
        _selectedRange.value = range
    }

    fun updateWeeklyForm(transform: (WeeklyReviewFormState) -> WeeklyReviewFormState) {
        _weeklyForm.update(transform)
    }

    fun saveWeeklyReview(onSaved: () -> Unit) {
        val form = _weeklyForm.value
        if (form.isSaving) return
        val (monday, sunday) = weekDateBounds
        val currentWeekKey = Formatters.currentWeekKey()
        viewModelScope.launch {
            _weeklyForm.update { it.copy(weekKey = currentWeekKey, isSaving = true) }
            repository.saveWeeklyReview(
                WeeklyReviewEntity(
                    weekKey = currentWeekKey,
                    startDateKey = monday.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    endDateKey = sunday.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    nextWeekFocus = form.nextWeekFocus.trim(),
                    notes = form.notes.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            _weeklyForm.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    private fun buildInsightsState(
        range: AnalyticsRange,
        raw: RawAnalyticsData,
        prefs: UserPreferencesModel,
        weekGoals: List<DailyGoalEntity>
    ): InsightsUiState {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val (startDate, endDateInclusive, daysInRange) = when (range) {
            AnalyticsRange.DAY -> Triple(today, today, 1)
            AnalyticsRange.WEEK -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                Triple(monday, today, (today.toEpochDay() - monday.toEpochDay()).toInt() + 1)
            }
            AnalyticsRange.MONTH -> {
                val firstOfMonth = today.withDayOfMonth(1)
                Triple(firstOfMonth, today, today.dayOfMonth)
            }
        }

        val analytics = computeRangeAnalytics(
            range = range,
            startDate = startDate,
            endDateInclusive = endDateInclusive,
            raw = raw,
            zone = zone
        )

        val durationsMap = analytics.categoryDurations.associate { it.category to it.seconds }
        val todayKey = Formatters.todayDateKey(zone)
        val todayGoal = weekGoals.firstOrNull { it.dateKey == todayKey }
        val budget = timeBudgetCalculator.calculate(
            durationsByCategory = durationsMap,
            config = prefs.timeBudget,
            dailyExplorationCapMinutes = if (range == AnalyticsRange.DAY) todayGoal?.explorationLimitMinutes else null,
            daysInPeriod = daysInRange
        )

        // Compute weekly summary for Weekly Review screen
        val (weekStart, weekEnd) = weekDateBounds
        val weekSummary = computeWeeklySummary(
            weekStart = weekStart,
            weekEnd = weekEnd,
            raw = raw,
            weekGoals = weekGoals,
            zone = zone
        )

        return InsightsUiState(
            range = range,
            analytics = analytics,
            timeBudget = budget,
            weeklySummary = weekSummary
        )
    }

    private fun computeRangeAnalytics(
        range: AnalyticsRange,
        startDate: LocalDate,
        endDateInclusive: LocalDate,
        raw: RawAnalyticsData,
        zone: ZoneId
    ): AnalyticsSummary {
        val startMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endExclusiveMillis = endDateInclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val tasksById = raw.tasks.associateBy { it.id }
        val extCounts = raw.extensions.groupingBy { it.sessionId }.eachCount()

        val sessionRecords = raw.sessions.mapNotNull { session ->
            val task = tasksById[session.taskId] ?: return@mapNotNull null
            if (session.status == SessionStatus.RUNNING || session.status == SessionStatus.PAUSED) {
                return@mapNotNull null
            }
            val split = timerCalculator.splitActiveSecondsByLocalDate(
                startedAtMillis = session.startedAtMillis,
                endedAtMillis = session.endedAtMillis ?: session.startedAtMillis,
                activeSeconds = session.actualActiveSeconds,
                zoneId = zone
            )
            val secondsInWindow = split.entries
                .filter { (d, _) -> !d.isBefore(startDate) && !d.isAfter(endDateInclusive) }
                .sumOf { it.value }
            if (secondsInWindow <= 0L && session.startedAtMillis !in startMillis until endExclusiveMillis) {
                return@mapNotNull null
            }
            SessionAnalyticsRecord(
                sessionId = session.id,
                taskId = session.taskId,
                taskTitle = task.title,
                projectId = task.projectId,
                category = task.category,
                assessmentScore = task.assessmentScore,
                startedAtMillis = session.startedAtMillis,
                plannedSeconds = session.plannedDurationSeconds,
                activeSeconds = secondsInWindow,
                extensionCount = extCounts[session.id] ?: 0,
                outcomeResult = session.completionResult,
                actualValueType = session.actualValueType
            )
        }

        val taskRecords = raw.tasks
            .filter { it.createdAtMillis in startMillis until endExclusiveMillis }
            .map { TaskStatusRecord(it.id, it.status) }

        val incomeRecords = raw.incomes
            .filter { it.recordedAtMillis in startMillis until endExclusiveMillis }
            .map { IncomeAnalyticsRecord(it.id, it.projectId, it.amount, it.currency, it.status) }

        val projectMeta = raw.projects.map { ProjectMetaRecord(it.id, it.name, it.colorHex) }

        return analyticsCalculator.calculateAnalytics(
            range = range,
            sessions = sessionRecords,
            tasks = taskRecords,
            incomes = incomeRecords,
            projects = projectMeta
        )
    }

    private fun computeWeeklySummary(
        weekStart: LocalDate,
        weekEnd: LocalDate,
        raw: RawAnalyticsData,
        weekGoals: List<DailyGoalEntity>,
        zone: ZoneId
    ): WeeklySummary {
        val startMillis = weekStart.atStartOfDay(zone).toInstant().toEpochMilli()
        val endExclusiveMillis = weekEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val tasksById = raw.tasks.associateBy { it.id }
        val extCounts = raw.extensions.groupingBy { it.sessionId }.eachCount()

        val sessionRecords = raw.sessions.mapNotNull { session ->
            val task = tasksById[session.taskId] ?: return@mapNotNull null
            if (session.status == SessionStatus.RUNNING || session.status == SessionStatus.PAUSED) {
                return@mapNotNull null
            }
            val split = timerCalculator.splitActiveSecondsByLocalDate(
                startedAtMillis = session.startedAtMillis,
                endedAtMillis = session.endedAtMillis ?: session.startedAtMillis,
                activeSeconds = session.actualActiveSeconds,
                zoneId = zone
            )
            val secs = split.entries
                .filter { (d, _) -> !d.isBefore(weekStart) && !d.isAfter(weekEnd) }
                .sumOf { it.value }
            if (secs <= 0L && session.startedAtMillis !in startMillis until endExclusiveMillis) {
                return@mapNotNull null
            }
            SessionAnalyticsRecord(
                sessionId = session.id,
                taskId = session.taskId,
                taskTitle = task.title,
                projectId = task.projectId,
                category = task.category,
                assessmentScore = task.assessmentScore,
                startedAtMillis = session.startedAtMillis,
                plannedSeconds = session.plannedDurationSeconds,
                activeSeconds = secs,
                extensionCount = extCounts[session.id] ?: 0,
                outcomeResult = session.completionResult,
                actualValueType = session.actualValueType
            )
        }

        val taskRecords = raw.tasks
            .filter { it.createdAtMillis in startMillis until endExclusiveMillis }
            .map { TaskStatusRecord(it.id, it.status) }

        val incomeRecords = raw.incomes
            .filter { it.recordedAtMillis in startMillis until endExclusiveMillis }
            .map { IncomeAnalyticsRecord(it.id, it.projectId, it.amount, it.currency, it.status) }

        val projectMeta = raw.projects.map { ProjectMetaRecord(it.id, it.name, it.colorHex) }

        val goalRecords = weekGoals.map { goal ->
            val list = goal.outcomesList()
            DailyGoalCompletionRecord(
                dateKey = goal.dateKey,
                completedOutcomes = list.count { it.second },
                totalOutcomes = list.size
            )
        }

        return analyticsCalculator.calculateWeeklySummary(
            sessions = sessionRecords,
            tasks = taskRecords,
            incomes = incomeRecords,
            projects = projectMeta,
            dailyGoals = goalRecords
        )
    }

    private data class RawAnalyticsData(
        val tasks: List<TaskEntity>,
        val sessions: List<FocusSessionEntity>,
        val extensions: List<SessionExtensionEntity>,
        val incomes: List<IncomeRecordEntity>,
        val projects: List<ProjectEntity>
    )
}
