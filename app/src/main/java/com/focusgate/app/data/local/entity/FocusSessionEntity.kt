package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.domain.model.SessionStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "focus_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["status"]),
        Index(value = ["startedAtMillis"])
    ]
)
data class FocusSessionEntity(
    @PrimaryKey
    val id: String,
    val taskId: String,
    val startedAtMillis: Long,
    val plannedDurationSeconds: Long,
    val expectedEndAtMillis: Long,
    val accumulatedPauseMillis: Long = 0L,
    val pausedAtMillis: Long? = null,
    val endedAtMillis: Long? = null,
    val actualActiveSeconds: Long = 0L,
    val status: SessionStatus = SessionStatus.RUNNING,
    val completionResult: OutcomeResult? = null,
    val actualValueType: ActualValueType? = null,
    val actualOutcomeNote: String = "",
    val reflectionChoice: ReflectionChoice? = null,
    val createdAtMillis: Long
)
