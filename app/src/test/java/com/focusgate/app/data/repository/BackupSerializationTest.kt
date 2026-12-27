package com.focusgate.app.data.repository

import com.focusgate.app.data.local.entity.ExerciseLogEntity
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.IncomeRecordEntity
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.DecisionWeights
import com.focusgate.app.domain.model.ExerciseSettings
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ProjectStatus
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.WorkCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class BackupSerializationTest {

    @Test
    fun `backup payload round trips cleanly through BackupManager JSON parser`() {
        val project = ProjectEntity(
            id = "p1",
            name = "Core Product Growth",
            colorHex = 0xFF2563EB,
            goal = "Acquire qualified beta users",
            role = "Growth",
            priority = 1,
            status = ProjectStatus.ACTIVE,
            isStrategicFocus = true,
            createdAtMillis = 1000L,
            updatedAtMillis = 1000L
        )
        val task = TaskEntity(
            id = "t1",
            title = "Publish 2 product demo clips",
            projectId = "p1",
            category = WorkCategory.GROWTH,
            assessmentScore = 82,
            expectedOutcome = "2 demos published",
            status = TaskStatus.COMPLETED,
            createdAtMillis = 2000L,
            completedAtMillis = 3800_000L
        )
        val payload = FocusGateBackupPayload(
            schemaVersion = BackupManager.CURRENT_BACKUP_SCHEMA_VERSION,
            exportedAtMillis = 5000L,
            projects = listOf(project),
            tasks = listOf(task),
            exerciseLogs = listOf(ExerciseLogEntity(dateKey = "2026-12-07", completedAtMillis = 4500L)),
            decisionWeights = DecisionWeights(35, 25, 15, 15, 10),
            exerciseSettings = ExerciseSettings(
                reminderEnabled = true,
                reminderHour = 18,
                reminderMinute = 15,
                reminderDays = setOf(1, 3, 5),
                weeklyTargetDays = 3
            )
        )

        val encoded = BackupManager.encodeBackupJson(payload)
        val decoded = BackupManager.parseBackupJson(encoded)

        assertEquals(payload.schemaVersion, decoded.schemaVersion)
        assertEquals(1, decoded.projects.size)
        assertEquals("Core Product Growth", decoded.projects.first().name)
        assertEquals(1, decoded.tasks.size)
        assertEquals(35, decoded.decisionWeights.cashFlowWeight)
        assertEquals(1, decoded.exerciseLogs.size)
        assertEquals("2026-12-07", decoded.exerciseLogs.first().dateKey)
        assertTrue(decoded.exerciseSettings.reminderEnabled)
        assertEquals(3, decoded.exerciseSettings.weeklyTargetDays)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty backup file is rejected`() {
        BackupManager.parseBackupJson("   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `unsupported future schema version is rejected`() {
        val future = BackupManager.encodeBackupJson(
            FocusGateBackupPayload(schemaVersion = 99, exportedAtMillis = 1L)
        )
        BackupManager.parseBackupJson(future)
    }

    @Test
    fun `BackupManager CSV export escapes commas quotes and includes UTF-8 BOM`() {
        val project = ProjectEntity(
            id = "p1",
            name = "Client Advisory, LLC",
            colorHex = 0xFF16A34A,
            createdAtMillis = 1000L,
            updatedAtMillis = 1000L
        )
        val task = TaskEntity(
            id = "t1",
            title = "Task \"Alpha\", đợt 1",
            projectId = "p1",
            category = WorkCategory.CASH_FLOW,
            assessmentScore = 92,
            expectedOutcome = "Hoàn thành 1 task",
            status = TaskStatus.COMPLETED,
            createdAtMillis = 1700000000000L
        )
        val session = FocusSessionEntity(
            id = "s1",
            taskId = "t1",
            startedAtMillis = 1700000000000L,
            plannedDurationSeconds = 1800L,
            expectedEndAtMillis = 1700001800000L,
            endedAtMillis = 1700001800000L,
            actualActiveSeconds = 1800L,
            status = SessionStatus.COMPLETED,
            completionResult = OutcomeResult.ACHIEVED,
            actualOutcomeNote = "Xong, đã nộp",
            createdAtMillis = 1700000000000L
        )
        val income = IncomeRecordEntity(
            id = "inc1",
            taskId = "t1",
            sessionId = "s1",
            projectId = "p1",
            amount = 25.5,
            currency = CurrencyCode.USD,
            status = IncomeStatus.EARNED_UNPAID,
            recordedAtMillis = 1700001800000L
        )

        val csv = BackupManager.buildCsvContent(
            projectsById = mapOf(project.id to project),
            tasksById = mapOf(task.id to task),
            sessions = listOf(session),
            extensionsBySession = emptyMap(),
            incomeBySession = mapOf(session.id to income),
            zoneId = ZoneId.of("UTC")
        )

        assertTrue(csv.startsWith("\uFEFFSessionId,"))
        assertTrue(csv.contains("\"Task \"\"Alpha\"\", đợt 1\""))
        assertTrue(csv.contains("\"Client Advisory, LLC\""))
        assertTrue(csv.contains("25.5,USD,EARNED_UNPAID"))
    }
}
