package com.focusgate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "idea_inbox")
data class IdeaInboxEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String = "",
    val url: String = "",
    val reasonOfInterest: String = "",
    val savedAtMillis: Long,
    val reviewAtMillis: Long? = null,
    val isArchived: Boolean = false
)
