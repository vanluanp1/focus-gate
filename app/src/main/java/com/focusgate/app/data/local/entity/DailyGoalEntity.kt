package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey
    val dateKey: String, // yyyy-MM-dd in user local date
    val mainFocusGoal: String = "",
    val outcomeOne: String = "",
    val outcomeOneDone: Boolean = false,
    val outcomeTwo: String = "",
    val outcomeTwoDone: Boolean = false,
    val outcomeThree: String = "",
    val outcomeThreeDone: Boolean = false,
    val bottleneckToSolve: String = "",
    val tasksToAvoid: String = "",
    val explorationLimitMinutes: Int = 30,
    val updatedAtMillis: Long
) {
    fun outcomesList(): List<Pair<String, Boolean>> = buildList {
        if (outcomeOne.isNotBlank()) add(outcomeOne to outcomeOneDone)
        if (outcomeTwo.isNotBlank()) add(outcomeTwo to outcomeTwoDone)
        if (outcomeThree.isNotBlank()) add(outcomeThree to outcomeThreeDone)
    }
}
