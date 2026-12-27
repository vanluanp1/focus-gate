package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.DecisionTier
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.domain.model.WorkCategory
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "task_assessments",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class TaskAssessmentEntity(
    @PrimaryKey
    val id: String,
    val taskId: String,
    val isPersonalRecovery: Boolean = false,
    val cashFlowAnswer: CashFlowAnswer,
    val strategicAnswer: TriStateAnswer,
    val assetBuildingAnswer: TriStateAnswer,
    val bottleneckAnswer: TriStateAnswer,
    val necessityAnswer: NecessityAnswer,
    val score: Int? = null,
    val tier: DecisionTier,
    val suggestedCategory: WorkCategory,
    val selectedCategory: WorkCategory,
    val reasonCodesCsv: String = "",
    val createdAtMillis: Long
)
