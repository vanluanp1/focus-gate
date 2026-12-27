package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.IncomeStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "income_records",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = FocusSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["sessionId"]),
        Index(value = ["projectId"]),
        Index(value = ["recordedAtMillis"])
    ]
)
data class IncomeRecordEntity(
    @PrimaryKey
    val id: String,
    val taskId: String? = null,
    val sessionId: String? = null,
    val projectId: String? = null,
    val amount: Double,
    val currency: CurrencyCode = CurrencyCode.VND,
    val status: IncomeStatus = IncomeStatus.RECEIVED,
    val note: String = "",
    val recordedAtMillis: Long
)
