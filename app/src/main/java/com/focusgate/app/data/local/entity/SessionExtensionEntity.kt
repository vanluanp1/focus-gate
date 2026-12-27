package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusgate.app.domain.model.ExtensionReason
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "session_extensions",
    foreignKeys = [
        ForeignKey(
            entity = FocusSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class SessionExtensionEntity(
    @PrimaryKey
    val id: String,
    val sessionId: String,
    val addedMinutes: Int,
    val reason: ExtensionReason,
    val note: String = "",
    val createdAtMillis: Long
)
