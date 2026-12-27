package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusgate.app.data.local.entity.IdeaInboxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IdeaInboxDao {

    @Query("SELECT * FROM idea_inbox WHERE isArchived = 0 ORDER BY savedAtMillis DESC")
    fun observeActive(): Flow<List<IdeaInboxEntity>>

    @Query("SELECT * FROM idea_inbox ORDER BY isArchived ASC, savedAtMillis DESC")
    fun observeAll(): Flow<List<IdeaInboxEntity>>

    @Query("SELECT * FROM idea_inbox ORDER BY savedAtMillis DESC")
    suspend fun getAll(): List<IdeaInboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(idea: IdeaInboxEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(ideas: List<IdeaInboxEntity>)

    @Delete
    suspend fun delete(idea: IdeaInboxEntity)

    @Query("DELETE FROM idea_inbox")
    suspend fun deleteAll()
}
