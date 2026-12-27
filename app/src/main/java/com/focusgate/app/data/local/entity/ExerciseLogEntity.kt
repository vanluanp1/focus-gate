package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Ultra-simple daily exercise check-in log (one row per local calendar day YYYY-MM-DD).
 */
@Serializable
@Entity(tableName = "exercise_logs")
data class ExerciseLogEntity(
    @PrimaryKey val dateKey: String,
    val completedAtMillis: Long
)
