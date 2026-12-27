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
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.DecisionInput
import com.focusgate.app.domain.model.DecisionResult
import com.focusgate.app.domain.model.ExtensionReason
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ProjectStatus
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.WorkCategory
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed class StartSessionOutcome {
    data class Started(val session: FocusSessionEntity, val task: TaskEntity) : StartSessionOutcome()
    data class BlockedByActiveSession(val activeSession: FocusSessionEntity) : StartSessionOutcome()
}

@Singleton
class FocusGateRepository @Inject constructor(
    private val database: FocusGateDatabase,
    private val timerCalculator: SessionTimerCalculator
) {

    private val projectDao get() = database.projectDao()
    private val taskDao get() = database.taskDao()
    private val sessionDao get() = database.focusSessionDao()
    private val dailyDao get() = database.dailyDao()
    private val weeklyReviewDao get() = database.weeklyReviewDao()
    private val incomeDao get() = database.incomeDao()
    private val ideaDao get() = database.ideaInboxDao()
    private val exerciseLogDao get() = database.exerciseLogDao()

    // Projects
    fun observeAllProjects(): Flow<List<ProjectEntity>> = projectDao.observeAll()
    fun observeSelectableProjects(): Flow<List<ProjectEntity>> = projectDao.observeNonArchived()
    suspend fun getProjectById(id: String): ProjectEntity? = projectDao.getById(id)

    suspend fun saveProject(project: ProjectEntity) {
        database.withTransaction {
            projectDao.upsert(project)
            if (project.isStrategicFocus) {
                projectDao.setSingleStrategicFocus(project.id)
            }
        }
    }

    suspend fun toggleStrategicFocus(projectId: String, enabled: Boolean) {
        database.withTransaction {
            if (enabled) {
                val project = projectDao.getById(projectId) ?: return@withTransaction
                if (project.status == ProjectStatus.ARCHIVED || project.status == ProjectStatus.PAUSED) {
                    return@withTransaction
                }
                projectDao.setSingleStrategicFocus(projectId)
            } else {
                projectDao.clearStrategicFocus(projectId)
            }
        }
    }

    suspend fun updateProjectStatus(projectId: String, status: ProjectStatus, nowMillis: Long = System.currentTimeMillis()) {
        val current = projectDao.getById(projectId) ?: return
        projectDao.update(
            current.copy(
                status = status,
                isStrategicFocus = if (status == ProjectStatus.ARCHIVED || status == ProjectStatus.PAUSED) false else current.isStrategicFocus,
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun deleteProject(project: ProjectEntity) = projectDao.delete(project)

    // Tasks & Focus Gate Decisions
    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAll()
    fun observeRecentTasks(limit: Int = 8): Flow<List<TaskEntity>> = taskDao.observeRecent(limit)
    fun observeTaskById(taskId: String): Flow<TaskEntity?> = taskDao.observeById(taskId)
    suspend fun getTaskById(taskId: String): TaskEntity? = taskDao.getById(taskId)
    suspend fun getLatestAssessmentForTask(taskId: String): TaskAssessmentEntity? =
        taskDao.getLatestAssessmentForTask(taskId)

    suspend fun recordDecisionWithoutSession(
        title: String,
        projectId: String?,
        selectedCategory: WorkCategory,
        expectedOutcome: String,
        plannedDurationMinutes: Int,
        input: DecisionInput,
        decision: DecisionResult,
        targetStatus: TaskStatus,
        nowMillis: Long = System.currentTimeMillis()
    ): TaskEntity {
        val taskId = UUID.randomUUID().toString()
        val task = TaskEntity(
            id = taskId,
            title = title.trim(),
            projectId = projectId,
            category = selectedCategory,
            assessmentScore = decision.score,
            expectedOutcome = expectedOutcome.trim(),
            plannedDurationMinutes = plannedDurationMinutes.coerceIn(5, 360),
            status = targetStatus,
            createdAtMillis = nowMillis,
            completedAtMillis = if (targetStatus == TaskStatus.ELIMINATED) nowMillis else null
        )
        val assessment = TaskAssessmentEntity(
            id = UUID.randomUUID().toString(),
            taskId = taskId,
            isPersonalRecovery = input.isPersonalRecovery,
            cashFlowAnswer = input.cashFlow,
            strategicAnswer = input.strategicAlignment,
            assetBuildingAnswer = input.assetBuilding,
            bottleneckAnswer = input.solvesBottleneck,
            necessityAnswer = input.necessity,
            score = decision.score,
            tier = decision.tier,
            suggestedCategory = decision.suggestedCategory,
            selectedCategory = selectedCategory,
            reasonCodesCsv = decision.reasonCodes.joinToString(",") { it.name },
            createdAtMillis = nowMillis
        )
        database.withTransaction {
            taskDao.upsert(task)
            taskDao.upsertAssessment(assessment)
        }
        return task
    }

    suspend fun startNewTaskSession(
        title: String,
        projectId: String?,
        selectedCategory: WorkCategory,
        expectedOutcome: String,
        plannedDurationMinutes: Int,
        input: DecisionInput,
        decision: DecisionResult,
        nowMillis: Long = System.currentTimeMillis()
    ): StartSessionOutcome {
        return database.withTransaction {
            val existingActive = sessionDao.getActiveSession()
            if (existingActive != null) {
                return@withTransaction StartSessionOutcome.BlockedByActiveSession(existingActive)
            }

            val safeMinutes = plannedDurationMinutes.coerceIn(5, 360)
            val plannedSeconds = safeMinutes * 60L
            val taskId = UUID.randomUUID().toString()
            val task = TaskEntity(
                id = taskId,
                title = title.trim(),
                projectId = projectId,
                category = selectedCategory,
                assessmentScore = decision.score,
                expectedOutcome = expectedOutcome.trim(),
                plannedDurationMinutes = safeMinutes,
                status = TaskStatus.IN_PROGRESS,
                createdAtMillis = nowMillis
            )
            val assessment = TaskAssessmentEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                isPersonalRecovery = input.isPersonalRecovery,
                cashFlowAnswer = input.cashFlow,
                strategicAnswer = input.strategicAlignment,
                assetBuildingAnswer = input.assetBuilding,
                bottleneckAnswer = input.solvesBottleneck,
                necessityAnswer = input.necessity,
                score = decision.score,
                tier = decision.tier,
                suggestedCategory = decision.suggestedCategory,
                selectedCategory = selectedCategory,
                reasonCodesCsv = decision.reasonCodes.joinToString(",") { it.name },
                createdAtMillis = nowMillis
            )
            val session = FocusSessionEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                startedAtMillis = nowMillis,
                plannedDurationSeconds = plannedSeconds,
                expectedEndAtMillis = timerCalculator.calculateExpectedEndMillis(
                    startedAtMillis = nowMillis,
                    plannedDurationSeconds = plannedSeconds,
                    accumulatedPauseMillis = 0L
                ),
                accumulatedPauseMillis = 0L,
                pausedAtMillis = null,
                endedAtMillis = null,
                actualActiveSeconds = 0L,
                status = SessionStatus.RUNNING,
                createdAtMillis = nowMillis
            )

            taskDao.upsert(task)
            taskDao.upsertAssessment(assessment)
            sessionDao.upsert(session)
            StartSessionOutcome.Started(session = session, task = task)
        }
    }

    suspend fun startSessionForExistingTask(
        taskId: String,
        plannedDurationMinutes: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): StartSessionOutcome? {
        return database.withTransaction {
            val existingActive = sessionDao.getActiveSession()
            if (existingActive != null) {
                return@withTransaction StartSessionOutcome.BlockedByActiveSession(existingActive)
            }
            val task = taskDao.getById(taskId) ?: return@withTransaction null
            val minutes = (plannedDurationMinutes ?: task.plannedDurationMinutes).coerceIn(5, 360)
            val plannedSeconds = minutes * 60L
            val updatedTask = task.copy(
                status = TaskStatus.IN_PROGRESS,
                plannedDurationMinutes = minutes
            )
            val session = FocusSessionEntity(
                id = UUID.randomUUID().toString(),
                taskId = task.id,
                startedAtMillis = nowMillis,
                plannedDurationSeconds = plannedSeconds,
                expectedEndAtMillis = timerCalculator.calculateExpectedEndMillis(
                    startedAtMillis = nowMillis,
                    plannedDurationSeconds = plannedSeconds,
                    accumulatedPauseMillis = 0L
                ),
                status = SessionStatus.RUNNING,
                createdAtMillis = nowMillis
            )
            taskDao.update(updatedTask)
            sessionDao.upsert(session)
            StartSessionOutcome.Started(session = session, task = updatedTask)
        }
    }

    suspend fun updateTaskStatus(taskId: String, status: TaskStatus, nowMillis: Long = System.currentTimeMillis()) {
        val completedAt = if (status == TaskStatus.COMPLETED || status == TaskStatus.ELIMINATED) nowMillis else null
        taskDao.updateStatus(taskId, status, completedAt)
    }

    suspend fun deleteTask(taskId: String) = taskDao.deleteById(taskId)

    // Focus Sessions
    fun observeActiveSession(): Flow<FocusSessionEntity?> = sessionDao.observeActiveSession()
    suspend fun getActiveSession(): FocusSessionEntity? = sessionDao.getActiveSession()
    fun observeAwaitingReviewSession(): Flow<FocusSessionEntity?> = sessionDao.observeAwaitingReviewSession()
    fun observeSessionById(sessionId: String): Flow<FocusSessionEntity?> = sessionDao.observeById(sessionId)
    suspend fun getSessionById(sessionId: String): FocusSessionEntity? = sessionDao.getById(sessionId)
    fun observeAllSessions(): Flow<List<FocusSessionEntity>> = sessionDao.observeAll()
    fun observeAllExtensions(): Flow<List<SessionExtensionEntity>> = sessionDao.observeAllExtensions()
    fun observeExtensionsForSession(sessionId: String): Flow<List<SessionExtensionEntity>> =
        sessionDao.observeExtensionsForSession(sessionId)

    suspend fun pauseSession(sessionId: String, nowMillis: Long = System.currentTimeMillis()): FocusSessionEntity? {
        return database.withTransaction {
            val session = sessionDao.getById(sessionId) ?: return@withTransaction null
            if (session.status != SessionStatus.RUNNING) return@withTransaction session
            val snapshot = timerCalculator.calculateSnapshot(
                startedAtMillis = session.startedAtMillis,
                plannedDurationSeconds = session.plannedDurationSeconds,
                accumulatedPauseMillis = session.accumulatedPauseMillis,
                pausedAtMillis = null,
                endedAtMillis = null,
                status = SessionStatus.RUNNING,
                nowMillis = nowMillis
            )
            val updated = session.copy(
                status = SessionStatus.PAUSED,
                pausedAtMillis = nowMillis,
                actualActiveSeconds = snapshot.activeElapsedSeconds
            )
            sessionDao.update(updated)
            updated
        }
    }

    suspend fun resumeSession(sessionId: String, nowMillis: Long = System.currentTimeMillis()): FocusSessionEntity? {
        return database.withTransaction {
            val session = sessionDao.getById(sessionId) ?: return@withTransaction null
            if (session.status != SessionStatus.PAUSED) return@withTransaction session
            val newPauseMillis = timerCalculator.calculateNewPauseTotalOnResume(
                pausedAtMillis = session.pausedAtMillis,
                accumulatedPauseMillis = session.accumulatedPauseMillis,
                nowMillis = nowMillis
            )
            val newExpectedEnd = timerCalculator.calculateExpectedEndMillis(
                startedAtMillis = session.startedAtMillis,
                plannedDurationSeconds = session.plannedDurationSeconds,
                accumulatedPauseMillis = newPauseMillis
            )
            val updated = session.copy(
                status = SessionStatus.RUNNING,
                pausedAtMillis = null,
                accumulatedPauseMillis = newPauseMillis,
                expectedEndAtMillis = newExpectedEnd
            )
            sessionDao.update(updated)
            updated
        }
    }

    suspend fun extendSession(
        sessionId: String,
        addedMinutes: Int,
        reason: ExtensionReason,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): FocusSessionEntity? {
        val safeMinutes = addedMinutes.coerceIn(1, 180)
        return database.withTransaction {
            val session = sessionDao.getById(sessionId) ?: return@withTransaction null
            if (session.status != SessionStatus.RUNNING && session.status != SessionStatus.PAUSED) {
                return@withTransaction null
            }
            val effectivePauseMillis = if (session.status == SessionStatus.PAUSED) {
                timerCalculator.calculateNewPauseTotalOnResume(
                    pausedAtMillis = session.pausedAtMillis,
                    accumulatedPauseMillis = session.accumulatedPauseMillis,
                    nowMillis = nowMillis
                )
            } else {
                session.accumulatedPauseMillis
            }
            val newPlannedSeconds = timerCalculator.calculateExtendedPlannedSeconds(
                startedAtMillis = session.startedAtMillis,
                currentPlannedDurationSeconds = session.plannedDurationSeconds,
                effectivePauseMillis = effectivePauseMillis,
                addedMinutes = safeMinutes,
                nowMillis = nowMillis
            )
            val newExpectedEnd = timerCalculator.calculateExpectedEndMillis(
                startedAtMillis = session.startedAtMillis,
                plannedDurationSeconds = newPlannedSeconds,
                accumulatedPauseMillis = effectivePauseMillis
            )
            val updated = session.copy(
                plannedDurationSeconds = newPlannedSeconds,
                expectedEndAtMillis = newExpectedEnd,
                accumulatedPauseMillis = effectivePauseMillis,
                pausedAtMillis = null,
                endedAtMillis = null,
                status = SessionStatus.RUNNING
            )
            val extension = SessionExtensionEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                addedMinutes = safeMinutes,
                reason = reason,
                note = note.trim(),
                createdAtMillis = nowMillis
            )
            sessionDao.update(updated)
            sessionDao.insertExtension(extension)
            updated
        }
    }

    /**
     * Stops an active session and moves it to AWAITING_REVIEW so the user can submit
     * Post-work Review. Prevents double-counting duration by finalizing timestamps atomically.
     */
    suspend fun finishSessionForReview(
        sessionId: String,
        endedEarly: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): FocusSessionEntity? {
        return database.withTransaction {
            val session = sessionDao.getById(sessionId) ?: return@withTransaction null
            if (session.status == SessionStatus.COMPLETED || session.status == SessionStatus.ENDED_EARLY) {
                return@withTransaction session
            }
            if (session.status == SessionStatus.AWAITING_REVIEW) {
                return@withTransaction session
            }

            val finalPauseMillis = if (session.status == SessionStatus.PAUSED) {
                timerCalculator.calculateNewPauseTotalOnResume(
                    pausedAtMillis = session.pausedAtMillis,
                    accumulatedPauseMillis = session.accumulatedPauseMillis,
                    nowMillis = nowMillis
                )
            } else {
                session.accumulatedPauseMillis
            }

            val snapshot = timerCalculator.calculateSnapshot(
                startedAtMillis = session.startedAtMillis,
                plannedDurationSeconds = session.plannedDurationSeconds,
                accumulatedPauseMillis = finalPauseMillis,
                pausedAtMillis = null,
                endedAtMillis = nowMillis,
                status = if (endedEarly) SessionStatus.ENDED_EARLY else SessionStatus.COMPLETED,
                nowMillis = nowMillis
            )

            val updated = session.copy(
                accumulatedPauseMillis = finalPauseMillis,
                pausedAtMillis = null,
                endedAtMillis = nowMillis,
                actualActiveSeconds = snapshot.activeElapsedSeconds,
                status = SessionStatus.AWAITING_REVIEW
            )
            sessionDao.update(updated)
            updated
        }
    }

    /**
     * Saves the Post-work Review atomically and upserts at most one IncomeRecord per session,
     * ensuring zero duplicate duration or income entries.
     */
    suspend fun submitPostWorkReview(
        sessionId: String,
        outcomeResult: OutcomeResult,
        actualValueType: ActualValueType,
        actualOutcomeNote: String,
        reflectionChoice: ReflectionChoice,
        incomeAmount: Double?,
        incomeCurrency: CurrencyCode,
        incomeStatus: IncomeStatus,
        endedEarly: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        database.withTransaction {
            val session = sessionDao.getById(sessionId) ?: return@withTransaction
            val task = taskDao.getById(session.taskId)

            val finalEndedMillis = session.endedAtMillis ?: nowMillis
            val finalActiveSeconds = if (session.actualActiveSeconds > 0L) {
                session.actualActiveSeconds
            } else {
                timerCalculator.calculateSnapshot(
                    startedAtMillis = session.startedAtMillis,
                    plannedDurationSeconds = session.plannedDurationSeconds,
                    accumulatedPauseMillis = session.accumulatedPauseMillis,
                    pausedAtMillis = session.pausedAtMillis,
                    endedAtMillis = finalEndedMillis,
                    status = SessionStatus.COMPLETED,
                    nowMillis = finalEndedMillis
                ).activeElapsedSeconds
            }

            val finalSessionStatus = if (endedEarly) SessionStatus.ENDED_EARLY else SessionStatus.COMPLETED
            val updatedSession = session.copy(
                endedAtMillis = finalEndedMillis,
                actualActiveSeconds = finalActiveSeconds,
                status = finalSessionStatus,
                completionResult = outcomeResult,
                actualValueType = actualValueType,
                actualOutcomeNote = actualOutcomeNote.trim(),
                reflectionChoice = reflectionChoice
            )
            sessionDao.update(updatedSession)

            if (task != null) {
                // Recompute total active duration across all sessions for this task so we never double-count
                val allSessionsForTask = sessionDao.getAll().filter { it.taskId == task.id }
                val totalTaskActiveSeconds = allSessionsForTask.sumOf {
                    if (it.id == sessionId) finalActiveSeconds else it.actualActiveSeconds
                }

                val taskStatus = when (outcomeResult) {
                    OutcomeResult.ACHIEVED -> TaskStatus.COMPLETED
                    OutcomeResult.NO_LONGER_NEEDED -> TaskStatus.ELIMINATED
                    OutcomeResult.PARTIAL, OutcomeResult.NOT_ACHIEVED -> TaskStatus.COMPLETED
                }

                taskDao.update(
                    task.copy(
                        actualOutcome = actualOutcomeNote.trim().ifBlank { task.actualOutcome },
                        actualDurationSeconds = totalTaskActiveSeconds,
                        status = taskStatus,
                        reviewResult = outcomeResult,
                        actualValueType = actualValueType,
                        reflectionChoice = reflectionChoice,
                        completedAtMillis = finalEndedMillis
                    )
                )
            }

            // Upsert or remove session-linked income record cleanly (no duplicate income!)
            val existingIncome = incomeDao.getBySessionId(sessionId)
            if (incomeAmount != null && incomeAmount > 0.0) {
                val record = IncomeRecordEntity(
                    id = existingIncome?.id ?: UUID.randomUUID().toString(),
                    taskId = session.taskId,
                    sessionId = sessionId,
                    projectId = task?.projectId,
                    amount = incomeAmount,
                    currency = incomeCurrency,
                    status = incomeStatus,
                    note = actualOutcomeNote.trim().ifBlank { task?.title ?: "" },
                    recordedAtMillis = existingIncome?.recordedAtMillis ?: finalEndedMillis
                )
                incomeDao.upsert(record)
            } else if (existingIncome != null) {
                incomeDao.deleteBySessionId(sessionId)
            }
        }
    }

    // Daily Goals & Daily Reviews
    fun observeDailyGoal(dateKey: String): Flow<DailyGoalEntity?> = dailyDao.observeGoal(dateKey)
    suspend fun getDailyGoal(dateKey: String): DailyGoalEntity? = dailyDao.getGoal(dateKey)
    fun observeDailyGoalsInRange(startDateKey: String, endDateKey: String): Flow<List<DailyGoalEntity>> =
        dailyDao.observeGoalsInRange(startDateKey, endDateKey)

    suspend fun saveDailyGoal(goal: DailyGoalEntity) = dailyDao.upsertGoal(goal)

    suspend fun toggleDailyOutcomeDone(dateKey: String, index: Int, nowMillis: Long = System.currentTimeMillis()) {
        val current = dailyDao.getGoal(dateKey) ?: return
        val updated = when (index) {
            0 -> current.copy(outcomeOneDone = !current.outcomeOneDone, updatedAtMillis = nowMillis)
            1 -> current.copy(outcomeTwoDone = !current.outcomeTwoDone, updatedAtMillis = nowMillis)
            2 -> current.copy(outcomeThreeDone = !current.outcomeThreeDone, updatedAtMillis = nowMillis)
            else -> current
        }
        dailyDao.upsertGoal(updated)
    }

    fun observeDailyReview(dateKey: String): Flow<DailyReviewEntity?> = dailyDao.observeReview(dateKey)
    suspend fun saveDailyReview(review: DailyReviewEntity) = dailyDao.upsertReview(review)

    // Weekly Reviews
    fun observeWeeklyReview(weekKey: String): Flow<WeeklyReviewEntity?> = weeklyReviewDao.observeByWeekKey(weekKey)
    suspend fun saveWeeklyReview(review: WeeklyReviewEntity) = weeklyReviewDao.upsert(review)

    // Income
    fun observeAllIncome(): Flow<List<IncomeRecordEntity>> = incomeDao.observeAll()
    suspend fun upsertIncomeRecord(record: IncomeRecordEntity) = incomeDao.upsert(record)
    suspend fun deleteIncomeRecord(id: String) = incomeDao.deleteById(id)

    // Idea Inbox
    fun observeActiveIdeas(): Flow<List<IdeaInboxEntity>> = ideaDao.observeActive()
    fun observeAllIdeas(): Flow<List<IdeaInboxEntity>> = ideaDao.observeAll()
    suspend fun saveIdea(idea: IdeaInboxEntity) = ideaDao.upsert(idea)
    suspend fun deleteIdea(idea: IdeaInboxEntity) = ideaDao.delete(idea)

    // Exercise Logs (Simple 1-tap daily check-ins)
    fun observeAllExerciseLogs(): Flow<List<ExerciseLogEntity>> = exerciseLogDao.observeAll()
    suspend fun getAllExerciseLogs(): List<ExerciseLogEntity> = exerciseLogDao.getAll()
    suspend fun hasExercisedOn(dateKey: String): Boolean = exerciseLogDao.existsByDateKey(dateKey)

    /**
     * Toggles completion for [dateKey] and returns the new completed state (true = done, false = undone).
     */
    suspend fun toggleExerciseDay(
        dateKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        return database.withTransaction {
            val exists = exerciseLogDao.existsByDateKey(dateKey)
            if (exists) {
                exerciseLogDao.deleteByDateKey(dateKey)
                false
            } else {
                exerciseLogDao.upsert(ExerciseLogEntity(dateKey = dateKey, completedAtMillis = nowMillis))
                true
            }
        }
    }

    suspend fun markExerciseDone(
        dateKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        exerciseLogDao.upsert(ExerciseLogEntity(dateKey = dateKey, completedAtMillis = nowMillis))
    }

    // Clear All Data
    suspend fun clearAllUserData() {
        database.withTransaction {
            incomeDao.deleteAll()
            sessionDao.deleteAllExtensions()
            sessionDao.deleteAll()
            taskDao.deleteAllAssessments()
            taskDao.deleteAll()
            projectDao.deleteAll()
            dailyDao.deleteAllGoals()
            dailyDao.deleteAllReviews()
            weeklyReviewDao.deleteAll()
            ideaDao.deleteAll()
            exerciseLogDao.deleteAll()
        }
    }
}
