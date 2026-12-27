package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "daily_reviews")
data class DailyReviewEntity(
    @PrimaryKey
    val dateKey: String, // yyyy-MM-dd
    val realOutcomesNote: String = "",
    val unnecessaryWorkNote: String = "",
    val eliminateOrDelegateNote: String = "",
    val distractionsNote: String = "",
    val tomorrowTopPriority: String = "",
    val skippedReflection: Boolean = false,
    val updatedAtMillis: Long
)
