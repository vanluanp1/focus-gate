package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "weekly_reviews")
data class WeeklyReviewEntity(
    @PrimaryKey
    val weekKey: String, // e.g. 2026-W49 (ISO week)
    val startDateKey: String,
    val endDateKey: String,
    val nextWeekFocus: String = "",
    val notes: String = "",
    val updatedAtMillis: Long
)
