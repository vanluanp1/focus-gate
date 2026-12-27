package com.focusgate.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.focusgate.app.domain.model.AppLanguage
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.ExerciseSettings
import com.focusgate.app.domain.model.FocusSoundProfile
import com.focusgate.app.domain.model.ReminderSettings
import com.focusgate.app.domain.model.ThemeMode
import com.focusgate.app.domain.model.TimeBudgetConfig
import com.focusgate.app.domain.model.UserPreferencesModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    val preferencesFlow: Flow<UserPreferencesModel> = dataStore.data.map { prefs ->
        UserPreferencesModel(
            themeMode = prefs[KEY_THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIQUID_GLASS,
            language = prefs[KEY_LANGUAGE]
                ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.VIETNAMESE,
            decisionWeights = DecisionWeights(
                cashFlowWeight = prefs[KEY_WEIGHT_CASH_FLOW] ?: DecisionWeights.DEFAULT.cashFlowWeight,
                strategicWeight = prefs[KEY_WEIGHT_STRATEGIC] ?: DecisionWeights.DEFAULT.strategicWeight,
                bottleneckWeight = prefs[KEY_WEIGHT_BOTTLENECK] ?: DecisionWeights.DEFAULT.bottleneckWeight,
                assetBuildingWeight = prefs[KEY_WEIGHT_ASSET] ?: DecisionWeights.DEFAULT.assetBuildingWeight,
                necessityWeight = prefs[KEY_WEIGHT_NECESSITY] ?: DecisionWeights.DEFAULT.necessityWeight
            ),
            timeBudget = TimeBudgetConfig(
                cashFlowPercent = prefs[KEY_BUDGET_CASH_FLOW] ?: TimeBudgetConfig.DEFAULT.cashFlowPercent,
                growthAndAssetPercent = prefs[KEY_BUDGET_GROWTH_ASSET] ?: TimeBudgetConfig.DEFAULT.growthAndAssetPercent,
                explorationPercent = prefs[KEY_BUDGET_EXPLORATION] ?: TimeBudgetConfig.DEFAULT.explorationPercent,
                dailyWorkTargetMinutes = prefs[KEY_DAILY_WORK_TARGET_MIN] ?: TimeBudgetConfig.DEFAULT.dailyWorkTargetMinutes
            ),
            reminderSettings = ReminderSettings(
                midSessionEnabled = prefs[KEY_MID_SESSION_ENABLED] ?: ReminderSettings.DEFAULT.midSessionEnabled,
                periodicEnabled = prefs[KEY_PERIODIC_ENABLED] ?: ReminderSettings.DEFAULT.periodicEnabled,
                periodicIntervalMinutes = prefs[KEY_PERIODIC_INTERVAL_MIN] ?: ReminderSettings.DEFAULT.periodicIntervalMinutes,
                quietHoursEnabled = prefs[KEY_QUIET_HOURS_ENABLED] ?: ReminderSettings.DEFAULT.quietHoursEnabled,
                quietStartHour = prefs[KEY_QUIET_START_HOUR] ?: ReminderSettings.DEFAULT.quietStartHour,
                quietStartMinute = prefs[KEY_QUIET_START_MINUTE] ?: ReminderSettings.DEFAULT.quietStartMinute,
                quietEndHour = prefs[KEY_QUIET_END_HOUR] ?: ReminderSettings.DEFAULT.quietEndHour,
                quietEndMinute = prefs[KEY_QUIET_END_MINUTE] ?: ReminderSettings.DEFAULT.quietEndMinute,
                defaultExtensionMinutes = prefs[KEY_DEFAULT_EXTENSION_MIN] ?: ReminderSettings.DEFAULT.defaultExtensionMinutes,
                soundEffectsEnabled = prefs[KEY_SOUND_EFFECTS_ENABLED] ?: ReminderSettings.DEFAULT.soundEffectsEnabled,
                hapticFeedbackEnabled = prefs[KEY_HAPTIC_ENABLED] ?: ReminderSettings.DEFAULT.hapticFeedbackEnabled,
                soundProfile = prefs[KEY_SOUND_PROFILE]
                    ?.let { runCatching { FocusSoundProfile.valueOf(it) }.getOrNull() }
                    ?: ReminderSettings.DEFAULT.soundProfile,
                customRingtoneUri = prefs[KEY_CUSTOM_RINGTONE_URI]?.takeIf { it.isNotBlank() },
                customRingtoneTitle = prefs[KEY_CUSTOM_RINGTONE_TITLE].orEmpty()
            ),
            exerciseSettings = ExerciseSettings(
                reminderEnabled = prefs[KEY_EXERCISE_REMINDER_ENABLED] ?: ExerciseSettings.DEFAULT.reminderEnabled,
                reminderHour = (prefs[KEY_EXERCISE_REMINDER_HOUR] ?: ExerciseSettings.DEFAULT.reminderHour).coerceIn(0, 23),
                reminderMinute = (prefs[KEY_EXERCISE_REMINDER_MINUTE] ?: ExerciseSettings.DEFAULT.reminderMinute).coerceIn(0, 59),
                reminderDays = prefs[KEY_EXERCISE_REMINDER_DAYS]
                    ?.let { raw ->
                        raw.split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                            .filter { it in 1..7 }
                            .toSet()
                    } ?: ExerciseSettings.DEFAULT.reminderDays,
                weeklyTargetDays = (prefs[KEY_EXERCISE_WEEKLY_TARGET] ?: ExerciseSettings.DEFAULT.weeklyTargetDays).coerceIn(1, 7)
            ),
            defaultSeedCompleted = prefs[KEY_DEFAULT_SEED_COMPLETED] ?: false
        )
    }

    suspend fun getCurrentPreferences(): UserPreferencesModel = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun updateDecisionWeights(weights: DecisionWeights) {
        require(weights.isValid()) { "Decision weights must be non-negative with positive sum" }
        dataStore.edit { prefs ->
            prefs[KEY_WEIGHT_CASH_FLOW] = weights.cashFlowWeight
            prefs[KEY_WEIGHT_STRATEGIC] = weights.strategicWeight
            prefs[KEY_WEIGHT_BOTTLENECK] = weights.bottleneckWeight
            prefs[KEY_WEIGHT_ASSET] = weights.assetBuildingWeight
            prefs[KEY_WEIGHT_NECESSITY] = weights.necessityWeight
        }
    }

    suspend fun updateTimeBudget(config: TimeBudgetConfig) {
        dataStore.edit { prefs ->
            prefs[KEY_BUDGET_CASH_FLOW] = config.cashFlowPercent.coerceIn(0, 100)
            prefs[KEY_BUDGET_GROWTH_ASSET] = config.growthAndAssetPercent.coerceIn(0, 100)
            prefs[KEY_BUDGET_EXPLORATION] = config.explorationPercent.coerceIn(0, 100)
            prefs[KEY_DAILY_WORK_TARGET_MIN] = config.dailyWorkTargetMinutes.coerceIn(60, 960)
        }
    }

    suspend fun updateReminderSettings(settings: ReminderSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_MID_SESSION_ENABLED] = settings.midSessionEnabled
            prefs[KEY_PERIODIC_ENABLED] = settings.periodicEnabled
            prefs[KEY_PERIODIC_INTERVAL_MIN] = settings.periodicIntervalMinutes.coerceIn(30, 360)
            prefs[KEY_QUIET_HOURS_ENABLED] = settings.quietHoursEnabled
            prefs[KEY_QUIET_START_HOUR] = settings.quietStartHour.coerceIn(0, 23)
            prefs[KEY_QUIET_START_MINUTE] = settings.quietStartMinute.coerceIn(0, 59)
            prefs[KEY_QUIET_END_HOUR] = settings.quietEndHour.coerceIn(0, 23)
            prefs[KEY_QUIET_END_MINUTE] = settings.quietEndMinute.coerceIn(0, 59)
            prefs[KEY_DEFAULT_EXTENSION_MIN] = settings.defaultExtensionMinutes.coerceIn(5, 120)
            prefs[KEY_SOUND_EFFECTS_ENABLED] = settings.soundEffectsEnabled
            prefs[KEY_HAPTIC_ENABLED] = settings.hapticFeedbackEnabled
            prefs[KEY_SOUND_PROFILE] = settings.soundProfile.name
            prefs[KEY_CUSTOM_RINGTONE_URI] = settings.customRingtoneUri.orEmpty()
            prefs[KEY_CUSTOM_RINGTONE_TITLE] = settings.customRingtoneTitle
        }
    }

    suspend fun updateExerciseSettings(settings: ExerciseSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_EXERCISE_REMINDER_ENABLED] = settings.reminderEnabled
            prefs[KEY_EXERCISE_REMINDER_HOUR] = settings.reminderHour.coerceIn(0, 23)
            prefs[KEY_EXERCISE_REMINDER_MINUTE] = settings.reminderMinute.coerceIn(0, 59)
            prefs[KEY_EXERCISE_REMINDER_DAYS] = settings.reminderDays
                .filter { it in 1..7 }
                .sorted()
                .joinToString(",")
            prefs[KEY_EXERCISE_WEEKLY_TARGET] = settings.weeklyTargetDays.coerceIn(1, 7)
        }
    }

    suspend fun markDefaultSeedCompleted() {
        dataStore.edit { it[KEY_DEFAULT_SEED_COMPLETED] = true }
    }

    suspend fun restoreFromBackup(
        weights: DecisionWeights,
        timeBudget: TimeBudgetConfig,
        reminders: ReminderSettings,
        exercise: ExerciseSettings = ExerciseSettings.DEFAULT
    ) {
        updateDecisionWeights(weights)
        updateTimeBudget(timeBudget)
        updateReminderSettings(reminders)
        updateExerciseSettings(exercise)
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LANGUAGE = stringPreferencesKey("language")

        private val KEY_WEIGHT_CASH_FLOW = intPreferencesKey("weight_cash_flow")
        private val KEY_WEIGHT_STRATEGIC = intPreferencesKey("weight_strategic")
        private val KEY_WEIGHT_BOTTLENECK = intPreferencesKey("weight_bottleneck")
        private val KEY_WEIGHT_ASSET = intPreferencesKey("weight_asset")
        private val KEY_WEIGHT_NECESSITY = intPreferencesKey("weight_necessity")

        private val KEY_BUDGET_CASH_FLOW = intPreferencesKey("budget_cash_flow")
        private val KEY_BUDGET_GROWTH_ASSET = intPreferencesKey("budget_growth_asset")
        private val KEY_BUDGET_EXPLORATION = intPreferencesKey("budget_exploration")
        private val KEY_DAILY_WORK_TARGET_MIN = intPreferencesKey("daily_work_target_min")

        private val KEY_MID_SESSION_ENABLED = booleanPreferencesKey("mid_session_enabled")
        private val KEY_PERIODIC_ENABLED = booleanPreferencesKey("periodic_enabled")
        private val KEY_PERIODIC_INTERVAL_MIN = intPreferencesKey("periodic_interval_min")
        private val KEY_QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        private val KEY_QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        private val KEY_QUIET_START_MINUTE = intPreferencesKey("quiet_start_minute")
        private val KEY_QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        private val KEY_QUIET_END_MINUTE = intPreferencesKey("quiet_end_minute")
        private val KEY_DEFAULT_EXTENSION_MIN = intPreferencesKey("default_extension_min")
        private val KEY_SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        private val KEY_HAPTIC_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        private val KEY_SOUND_PROFILE = stringPreferencesKey("sound_profile")
        private val KEY_CUSTOM_RINGTONE_URI = stringPreferencesKey("custom_ringtone_uri")
        private val KEY_CUSTOM_RINGTONE_TITLE = stringPreferencesKey("custom_ringtone_title")

        private val KEY_EXERCISE_REMINDER_ENABLED = booleanPreferencesKey("exercise_reminder_enabled")
        private val KEY_EXERCISE_REMINDER_HOUR = intPreferencesKey("exercise_reminder_hour")
        private val KEY_EXERCISE_REMINDER_MINUTE = intPreferencesKey("exercise_reminder_minute")
        private val KEY_EXERCISE_REMINDER_DAYS = stringPreferencesKey("exercise_reminder_days")
        private val KEY_EXERCISE_WEEKLY_TARGET = intPreferencesKey("exercise_weekly_target_days")

        private val KEY_DEFAULT_SEED_COMPLETED = booleanPreferencesKey("default_seed_completed")
    }
}
