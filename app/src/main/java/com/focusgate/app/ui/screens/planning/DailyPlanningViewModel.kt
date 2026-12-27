package com.focusgate.app.ui.screens.planning

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.DailyGoalEntity
import com.focusgate.app.data.local.entity.DailyReviewEntity
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.AnalyticsCalculator
import com.focusgate.app.domain.engine.IncomeAnalyticsRecord
import com.focusgate.app.domain.engine.SessionAnalyticsRecord
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.engine.TaskStatusRecord
import com.focusgate.app.domain.model.AnalyticsRange
import com.focusgate.app.domain.model.AnalyticsSummary
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.system.widget.FocusGateWidgetUpdater
import com.focusgate.app.ui.components.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class DailyPlanFormState(
    val dateKey: String = Formatters.todayDateKey(),
    val mainFocusGoal: String = "",
    val outcomeOne: String = "",
    val outcomeOneDone: Boolean = false,
    val outcomeTwo: String = "",
    val outcomeTwoDone: Boolean = false,
    val outcomeThree: String = "",
    val outcomeThreeDone: Boolean = false,
    val bottleneckToSolve: String = "",
    val tasksToAvoid: String = "",
    val explorationLimitInput: String = "30",
    val isSaving: Boolean = false
)

data class DailyReviewFormState(
    val dateKey: String = Formatters.todayDateKey(),
    val realOutcomesNote: String = "",
    val unnecessaryWorkNote: String = "",
    val eliminateOrDelegateNote: String = "",
    val distractionsNote: String = "",
    val tomorrowTopPriority: String = "",
    val isSaving: Boolean = false
)

@HiltViewModel
class DailyPlanningViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: FocusGateRepository,
    private val analyticsCalculator: AnalyticsCalculator,
    private val timerCalculator: SessionTimerCalculator
) : ViewModel() {

    private val dateKey = Formatters.todayDateKey()

    private val _planState = MutableStateFlow(DailyPlanFormState(dateKey = dateKey))
    val planState: StateFlow<DailyPlanFormState> = _planState.asStateFlow()

    private val _reviewState = MutableStateFlow(DailyReviewFormState(dateKey = dateKey))
    val reviewState: StateFlow<DailyReviewFormState> = _reviewState.asStateFlow()

    val todayReport: StateFlow<AnalyticsSummary?> = combine(
        repository.observeAllTasks(),
        repository.observeAllSessions(),
        repository.observeAllExtensions(),
        repository.observeAllIncome(),
        repository.observeAllProjects()
    ) { tasks, sessions, extensions, incomes, projects ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val endOfToday = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val tasksById = tasks.associateBy { it.id }
        val extCountBySession = extensions.groupingBy { it.sessionId }.eachCount()

        val todaySessionRecords = sessions.mapNotNull { session ->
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
            val secsToday = split[today] ?: 0L
            if (secsToday <= 0L && session.startedAtMillis !in startOfToday until endOfToday) {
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
                activeSeconds = secsToday,
                extensionCount = extCountBySession[session.id] ?: 0,
                outcomeResult = session.completionResult,
                actualValueType = session.actualValueType
            )
        }

        val todayTasks = tasks
            .filter { it.createdAtMillis in startOfToday until endOfToday }
            .map { TaskStatusRecord(it.id, it.status) }

        val todayIncomes = incomes
            .filter { it.recordedAtMillis in startOfToday until endOfToday }
            .map { IncomeAnalyticsRecord(it.id, it.projectId, it.amount, it.currency, it.status) }

        val projectMeta = projects.map {
            com.focusgate.app.domain.engine.ProjectMetaRecord(it.id, it.name, it.colorHex)
        }

        analyticsCalculator.calculateAnalytics(
            range = AnalyticsRange.DAY,
            sessions = todaySessionRecords,
            tasks = todayTasks,
            incomes = todayIncomes,
            projects = projectMeta
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            repository.observeDailyGoal(dateKey).first()?.let { existing ->
                _planState.update {
                    it.copy(
                        mainFocusGoal = existing.mainFocusGoal,
                        outcomeOne = existing.outcomeOne,
                        outcomeOneDone = existing.outcomeOneDone,
                        outcomeTwo = existing.outcomeTwo,
                        outcomeTwoDone = existing.outcomeTwoDone,
                        outcomeThree = existing.outcomeThree,
                        outcomeThreeDone = existing.outcomeThreeDone,
                        bottleneckToSolve = existing.bottleneckToSolve,
                        tasksToAvoid = existing.tasksToAvoid,
                        explorationLimitInput = existing.explorationLimitMinutes.toString()
                    )
                }
            }
            repository.observeDailyReview(dateKey).first()?.let { existing ->
                _reviewState.update {
                    it.copy(
                        realOutcomesNote = existing.realOutcomesNote,
                        unnecessaryWorkNote = existing.unnecessaryWorkNote,
                        eliminateOrDelegateNote = existing.eliminateOrDelegateNote,
                        distractionsNote = existing.distractionsNote,
                        tomorrowTopPriority = existing.tomorrowTopPriority
                    )
                }
            }
        }
    }

    fun updatePlan(transform: (DailyPlanFormState) -> DailyPlanFormState) {
        _planState.update(transform)
    }

    fun updateReview(transform: (DailyReviewFormState) -> DailyReviewFormState) {
        _reviewState.update(transform)
    }

    fun savePlan(onSaved: () -> Unit) {
        val current = _planState.value
        if (current.isSaving) return
        val limitMins = current.explorationLimitInput.toIntOrNull()?.coerceIn(5, 360) ?: 30
        viewModelScope.launch {
            _planState.update { it.copy(isSaving = true) }
            repository.saveDailyGoal(
                DailyGoalEntity(
                    dateKey = current.dateKey,
                    mainFocusGoal = current.mainFocusGoal.trim(),
                    outcomeOne = current.outcomeOne.trim(),
                    outcomeOneDone = current.outcomeOneDone,
                    outcomeTwo = current.outcomeTwo.trim(),
                    outcomeTwoDone = current.outcomeTwoDone,
                    outcomeThree = current.outcomeThree.trim(),
                    outcomeThreeDone = current.outcomeThreeDone,
                    bottleneckToSolve = current.bottleneckToSolve.trim(),
                    tasksToAvoid = current.tasksToAvoid.trim(),
                    explorationLimitMinutes = limitMins,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            FocusGateWidgetUpdater.requestUpdate(appContext)
            _planState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    fun saveReview(skipped: Boolean, onSaved: () -> Unit) {
        val current = _reviewState.value
        if (current.isSaving) return
        viewModelScope.launch {
            _reviewState.update { it.copy(isSaving = true) }
            repository.saveDailyReview(
                DailyReviewEntity(
                    dateKey = current.dateKey,
                    realOutcomesNote = current.realOutcomesNote.trim(),
                    unnecessaryWorkNote = current.unnecessaryWorkNote.trim(),
                    eliminateOrDelegateNote = current.eliminateOrDelegateNote.trim(),
                    distractionsNote = current.distractionsNote.trim(),
                    tomorrowTopPriority = current.tomorrowTopPriority.trim(),
                    skippedReflection = skipped,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            _reviewState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }
}
