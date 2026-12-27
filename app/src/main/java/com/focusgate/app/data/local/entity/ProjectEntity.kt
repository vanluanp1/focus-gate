package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.focusgate.app.domain.model.ProjectStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val colorHex: Long,
    val goal: String = "",
    val role: String = "",
    val priority: Int = 3, // 1 (highest) .. 5 (lowest)
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val isStrategicFocus: Boolean = false,
    val dailyLimitMinutes: Int? = null,
    val weeklyLimitMinutes: Int? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
