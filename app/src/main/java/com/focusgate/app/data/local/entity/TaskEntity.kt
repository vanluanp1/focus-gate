package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.WorkCategory
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["status"]),
        Index(value = ["createdAtMillis"])
    ]
)
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val projectId: String? = null,
    val category: WorkCategory,
    val assessmentScore: Int? = null,
    val expectedOutcome: String = "",
    val actualOutcome: String = "",
    val plannedDurationMinutes: Int = 25,
    val actualDurationSeconds: Long = 0L,
    val status: TaskStatus = TaskStatus.IN_PROGRESS,
    val reviewResult: OutcomeResult? = null,
    val actualValueType: ActualValueType? = null,
    val reflectionChoice: ReflectionChoice? = null,
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null
)
