package com.focusgate.app.ui.screens.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.ExerciseScheduleCalculator
import com.focusgate.app.domain.model.ExerciseSettings
import com.focusgate.app.domain.model.ReminderSettings
import com.focusgate.app.system.notification.NotificationHelper
import com.focusgate.app.system.notification.SessionAlarmScheduler
import com.focusgate.app.system.sound.FocusSoundEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

data class ExerciseDayCell(
    val date: LocalDate,
    val dateKey: String,
    val dayOfWeekIso: Int, // 1=Mon .. 7=Sun
    val dayOfMonth: Int,
    val isCompleted: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class ExerciseUiState(
    val today: LocalDate = LocalDate.now(),
    val todayDateKey: String = "",
    val isTodayCompleted: Boolean = false,
    val weekOffset: Int = 0, // 0 = current week, -1 = last week, ...
    val weekStartMonday: LocalDate = LocalDate.now(),
    val weekEndSunday: LocalDate = LocalDate.now(),
    val weekDays: List<ExerciseDayCell> = emptyList(),
    val completedInViewedWeek: Int = 0,
    val completedInCurrentWeek: Int = 0,
    val totalCompletedAllTime: Int = 0,
    val settings: ExerciseSettings = ExerciseSettings.DEFAULT,
    val nextReminderDateTime: ZonedDateTime? = null
)

@HiltViewModel
class ExerciseViewModel @Inject constructor(
    private val repository: FocusGateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val calculator: ExerciseScheduleCalculator,
    private val alarmScheduler: SessionAlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val soundEngine: FocusSoundEngine
) : ViewModel() {

    private val weekOffsetFlow = MutableStateFlow(0)
    private var latestReminderSettings: ReminderSettings = ReminderSettings.DEFAULT

    private val minuteTickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    val uiState: StateFlow<ExerciseUiState> = combine(
        repository.observeAllExerciseLogs(),
        preferencesRepository.preferencesFlow,
        weekOffsetFlow,
        minuteTickerFlow
    ) { logs, prefs, weekOffset, nowMillis ->
        latestReminderSettings = prefs.reminderSettings
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayKey = calculator.dateKey(today)
        val completedKeys = logs.map { it.dateKey }.toSet()

        val currentMonday = calculator.mondayOfWeek(today)
        val viewedMonday = currentMonday.plusWeeks(weekOffset.toLong())
        val viewedDays = calculator.weekDaysFor(viewedMonday).map { day ->
            val key = calculator.dateKey(day)
            ExerciseDayCell(
                date = day,
                dateKey = key,
                dayOfWeekIso = day.dayOfWeek.value,
                dayOfMonth = day.dayOfMonth,
                isCompleted = key in completedKeys,
                isToday = day == today,
                isFuture = day.isAfter(today)
            )
        }

        val nextReminder = calculator.computeNextReminderDateTime(
            settings = prefs.exerciseSettings,
            completedDateKeys = completedKeys,
            nowMillis = nowMillis,
            zoneId = zone
        )

        ExerciseUiState(
            today = today,
            todayDateKey = todayKey,
            isTodayCompleted = todayKey in completedKeys,
            weekOffset = weekOffset,
            weekStartMonday = viewedMonday,
            weekEndSunday = viewedMonday.plusDays(6),
            weekDays = viewedDays,
            completedInViewedWeek = calculator.countCompletedInWeek(completedKeys, viewedMonday),
            completedInCurrentWeek = calculator.countCompletedInWeek(completedKeys, currentMonday),
            totalCompletedAllTime = completedKeys.size,
            settings = prefs.exerciseSettings,
            nextReminderDateTime = nextReminder
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseUiState()
    )

    fun hasNotificationPermission(): Boolean = notificationHelper.hasNotificationPermission()

    fun toggleToday() {
        toggleDate(LocalDate.now())
    }

    fun toggleDate(date: LocalDate) {
        val today = LocalDate.now()
        if (date.isAfter(today)) return

        viewModelScope.launch {
            val key = calculator.dateKey(date)
            val nowCompleted = repository.toggleExerciseDay(key)
            if (nowCompleted) {
                soundEngine.playPositiveConfirm(latestReminderSettings)
                if (date == today) {
                    notificationHelper.cancelExerciseNotification()
                }
            }
            val updatedKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()
            alarmScheduler.syncExerciseReminder(
                settings = uiState.value.settings,
                completedDateKeys = updatedKeys
            )
        }
    }

    fun previousWeek() {
        weekOffsetFlow.value -= 1
    }

    fun nextWeek() {
        if (weekOffsetFlow.value < 0) {
            weekOffsetFlow.value += 1
        }
    }

    fun goToCurrentWeek() {
        weekOffsetFlow.value = 0
    }

    fun setReminderEnabled(enabled: Boolean) {
        updateExerciseSettings(uiState.value.settings.copy(reminderEnabled = enabled))
    }

    fun setReminderTime(hour: Int, minute: Int) {
        updateExerciseSettings(
            uiState.value.settings.copy(
                reminderEnabled = true,
                reminderHour = hour.coerceIn(0, 23),
                reminderMinute = minute.coerceIn(0, 59)
            )
        )
    }

    fun toggleReminderDay(dayOfWeekIso: Int) {
        if (dayOfWeekIso !in 1..7) return
        val currentDays = uiState.value.settings.reminderDays
        val updatedDays = if (dayOfWeekIso in currentDays) {
            if (currentDays.size <= 1) currentDays else currentDays - dayOfWeekIso
        } else {
            currentDays + dayOfWeekIso
        }
        updateExerciseSettings(uiState.value.settings.copy(reminderDays = updatedDays))
    }

    fun setWeeklyTarget(days: Int) {
        updateExerciseSettings(uiState.value.settings.copy(weeklyTargetDays = days.coerceIn(1, 7)))
    }

    private fun updateExerciseSettings(updated: ExerciseSettings) {
        viewModelScope.launch {
            preferencesRepository.updateExerciseSettings(updated)
            val completedKeys = repository.getAllExerciseLogs().map { it.dateKey }.toSet()
            alarmScheduler.syncExerciseReminder(
                settings = updated,
                completedDateKeys = completedKeys
            )
        }
    }
}
