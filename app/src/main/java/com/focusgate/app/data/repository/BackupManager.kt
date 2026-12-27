package com.focusgate.app.data.repository

import androidx.room.withTransaction
import com.focusgate.app.data.local.FocusGateDatabase
import com.focusgate.app.data.local.entity.DailyGoalEntity
import com.focusgate.app.data.local.entity.DailyReviewEntity
import com.focusgate.app.data.local.entity.ExerciseLogEntity
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.IdeaInboxEntity
import com.focusgate.app.data.local.entity.IncomeRecordEntity
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.SessionExtensionEntity
import com.focusgate.app.data.local.entity.TaskAssessmentEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.local.entity.WeeklyReviewEntity
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.ExerciseSettings
import com.focusgate.app.domain.model.ReminderSettings
import com.focusgate.app.domain.model.TimeBudgetConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class FocusGateBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val projects: List<ProjectEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val taskAssessments: List<TaskAssessmentEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val sessionExtensions: List<SessionExtensionEntity> = emptyList(),
    val dailyGoals: List<DailyGoalEntity> = emptyList(),
    val dailyReviews: List<DailyReviewEntity> = emptyList(),
    val weeklyReviews: List<WeeklyReviewEntity> = emptyList(),
    val incomeRecords: List<IncomeRecordEntity> = emptyList(),
    val ideas: List<IdeaInboxEntity> = emptyList(),
    val exerciseLogs: List<ExerciseLogEntity> = emptyList(),
    val decisionWeights: DecisionWeights = DecisionWeights.DEFAULT,
    val timeBudget: TimeBudgetConfig = TimeBudgetConfig.DEFAULT,
    val reminderSettings: ReminderSettings = ReminderSettings.DEFAULT,
    val exerciseSettings: ExerciseSettings = ExerciseSettings.DEFAULT
)

data class BackupRestoreSummary(
    val projectsCount: Int,
    val tasksCount: Int,
    val sessionsCount: Int,
    val incomeRecordsCount: Int,
    val ideasCount: Int
)

@Singleton
class BackupManager @Inject constructor(
    private val database: FocusGateDatabase,
    private val preferencesRepository: UserPreferencesRepository
) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportJson(nowMillis: Long = System.currentTimeMillis()): String {
        val prefs = preferencesRepository.getCurrentPreferences()
        val payload = database.withTransaction {
            FocusGateBackupPayload(
                schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
                exportedAtMillis = nowMillis,
                projects = database.projectDao().getAll(),
                tasks = database.taskDao().getAll(),
                taskAssessments = database.taskDao().getAllAssessments(),
                focusSessions = database.focusSessionDao().getAll(),
                sessionExtensions = database.focusSessionDao().getAllExtensions(),
                dailyGoals = database.dailyDao().getAllGoals(),
                dailyReviews = database.dailyDao().getAllReviews(),
                weeklyReviews = database.weeklyReviewDao().getAll(),
                incomeRecords = database.incomeDao().getAll(),
                ideas = database.ideaInboxDao().getAll(),
                exerciseLogs = database.exerciseLogDao().getAll(),
                decisionWeights = prefs.decisionWeights,
                timeBudget = prefs.timeBudget,
                reminderSettings = prefs.reminderSettings,
                exerciseSettings = prefs.exerciseSettings
            )
        }
        return json.encodeToString(payload)
    }

    fun parseBackupJson(rawJson: String): FocusGateBackupPayload = Companion.parseBackupJson(rawJson)

    suspend fun importJson(rawJson: String): BackupRestoreSummary {
        val payload = parseBackupJson(rawJson)
        val safeWeights = if (payload.decisionWeights.isValid()) {
            payload.decisionWeights
        } else {
            DecisionWeights.DEFAULT
        }

        database.withTransaction {
            // Clear existing tables in child-to-parent order to satisfy foreign keys
            database.incomeDao().deleteAll()
            database.focusSessionDao().deleteAllExtensions()
            database.focusSessionDao().deleteAll()
            database.taskDao().deleteAllAssessments()
            database.taskDao().deleteAll()
            database.projectDao().deleteAll()
            database.dailyDao().deleteAllGoals()
            database.dailyDao().deleteAllReviews()
            database.weeklyReviewDao().deleteAll()
            database.ideaInboxDao().deleteAll()
            database.exerciseLogDao().deleteAll()

            // Insert in parent-to-child order
            database.projectDao().upsertAll(payload.projects)
            database.taskDao().upsertAll(payload.tasks)
            database.taskDao().upsertAllAssessments(payload.taskAssessments)
            database.focusSessionDao().upsertAll(payload.focusSessions)
            database.focusSessionDao().upsertAllExtensions(payload.sessionExtensions)
            database.dailyDao().upsertAllGoals(payload.dailyGoals)
            database.dailyDao().upsertAllReviews(payload.dailyReviews)
            database.weeklyReviewDao().upsertAll(payload.weeklyReviews)
            database.incomeDao().upsertAll(payload.incomeRecords)
            database.ideaInboxDao().upsertAll(payload.ideas)
            database.exerciseLogDao().upsertAll(payload.exerciseLogs)
        }

        preferencesRepository.restoreFromBackup(
            weights = safeWeights,
            timeBudget = payload.timeBudget,
            reminders = payload.reminderSettings,
            exercise = payload.exerciseSettings
        )
        preferencesRepository.markDefaultSeedCompleted()

        return BackupRestoreSummary(
            projectsCount = payload.projects.size,
            tasksCount = payload.tasks.size,
            sessionsCount = payload.focusSessions.size,
            incomeRecordsCount = payload.incomeRecords.size,
            ideasCount = payload.ideas.size
        )
    }

    suspend fun exportCsv(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val projectsById = database.projectDao().getAll().associateBy { it.id }
        val tasksById = database.taskDao().getAll().associateBy { it.id }
        val sessions = database.focusSessionDao().getAll()
        val extensionsBySession = database.focusSessionDao().getAllExtensions().groupBy { it.sessionId }
        val incomeBySession = database.incomeDao().getAll().associateBy { it.sessionId }

        return buildCsvContent(
            projectsById = projectsById,
            tasksById = tasksById,
            sessions = sessions,
            extensionsBySession = extensionsBySession,
            incomeBySession = incomeBySession,
            zoneId = zoneId
        )
    }

    fun buildCsvContent(
        projectsById: Map<String, ProjectEntity>,
        tasksById: Map<String, TaskEntity>,
        sessions: List<FocusSessionEntity>,
        extensionsBySession: Map<String, List<SessionExtensionEntity>>,
        incomeBySession: Map<String?, IncomeRecordEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String = Companion.buildCsvContent(
        projectsById = projectsById,
        tasksById = tasksById,
        sessions = sessions,
        extensionsBySession = extensionsBySession,
        incomeBySession = incomeBySession,
        zoneId = zoneId
    )

    companion object {
        const val CURRENT_BACKUP_SCHEMA_VERSION = 1

        private val sharedJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encodeBackupJson(payload: FocusGateBackupPayload): String =
            sharedJson.encodeToString(payload)

        fun parseBackupJson(rawJson: String): FocusGateBackupPayload {
            val trimmed = rawJson.trim()
            require(trimmed.isNotEmpty()) { "Backup file is empty" }
            val payload = sharedJson.decodeFromString<FocusGateBackupPayload>(trimmed)
            require(payload.schemaVersion in 1..CURRENT_BACKUP_SCHEMA_VERSION) {
                "Unsupported backup schema version: ${payload.schemaVersion}"
            }
            return payload
        }

        fun buildCsvContent(
            projectsById: Map<String, ProjectEntity>,
            tasksById: Map<String, TaskEntity>,
            sessions: List<FocusSessionEntity>,
            extensionsBySession: Map<String, List<SessionExtensionEntity>>,
            incomeBySession: Map<String?, IncomeRecordEntity>,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): String {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zoneId)
            val sb = StringBuilder()
            // UTF-8 BOM for proper Vietnamese rendering in Excel
            sb.append('\uFEFF')
            sb.appendLine(
                "SessionId,StartedAt,EndedAt,TaskTitle,Project,Category,Score,ExpectedOutcome,ActualOutcome,PlannedMinutes,ActiveMinutes,ExtensionsCount,SessionStatus,OutcomeResult,ActualValueType,Reflection,IncomeAmount,IncomeCurrency,IncomeStatus"
            )

            for (session in sessions) {
                val task = tasksById[session.taskId]
                val project = task?.projectId?.let { projectsById[it] }
                val extCount = extensionsBySession[session.id]?.size ?: 0
                val income = incomeBySession[session.id]

                val fields = listOf(
                    session.id,
                    formatter.format(Instant.ofEpochMilli(session.startedAtMillis)),
                    session.endedAtMillis?.let { formatter.format(Instant.ofEpochMilli(it)) } ?: "",
                    task?.title ?: "",
                    project?.name ?: "",
                    task?.category?.name ?: "",
                    task?.assessmentScore?.toString() ?: "",
                    task?.expectedOutcome ?: "",
                    session.actualOutcomeNote.ifBlank { task?.actualOutcome ?: "" },
                    (session.plannedDurationSeconds / 60L).toString(),
                    String.format(java.util.Locale.US, "%.1f", session.actualActiveSeconds / 60.0),
                    extCount.toString(),
                    session.status.name,
                    session.completionResult?.name ?: "",
                    session.actualValueType?.name ?: "",
                    session.reflectionChoice?.name ?: "",
                    income?.amount?.toString() ?: "",
                    income?.currency?.name ?: "",
                    income?.status?.name ?: ""
                )
                sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
            }

            return sb.toString()
        }

        private fun escapeCsv(value: String): String {
            val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
            return if (needsQuotes) {
                "\"${value.replace("\"", "\"\"")}\""
            } else {
                value
            }
        }
    }
}
