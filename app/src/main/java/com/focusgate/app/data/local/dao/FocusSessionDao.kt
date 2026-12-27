package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.SessionExtensionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {

    @Query("SELECT * FROM focus_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<FocusSessionEntity?>

    @Query("SELECT * FROM focus_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveSession(): FocusSessionEntity?

    @Query("SELECT * FROM focus_sessions WHERE status = 'AWAITING_REVIEW' ORDER BY endedAtMillis DESC LIMIT 1")
    fun observeAwaitingReviewSession(): Flow<FocusSessionEntity?>

    @Query("SELECT * FROM focus_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getById(sessionId: String): FocusSessionEntity?

    @Query("SELECT * FROM focus_sessions WHERE id = :sessionId LIMIT 1")
    fun observeById(sessionId: String): Flow<FocusSessionEntity?>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    suspend fun getAll(): List<FocusSessionEntity>

    @Query("SELECT * FROM focus_sessions WHERE startedAtMillis >= :startMillis AND startedAtMillis < :endMillis ORDER BY startedAtMillis ASC")
    fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE taskId = :taskId ORDER BY startedAtMillis DESC")
    fun observeForTask(taskId: String): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<FocusSessionEntity>)

    @Update
    suspend fun update(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()

    // Session Extensions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtension(extension: SessionExtensionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllExtensions(extensions: List<SessionExtensionEntity>)

    @Query("SELECT * FROM session_extensions WHERE sessionId = :sessionId ORDER BY createdAtMillis ASC")
    fun observeExtensionsForSession(sessionId: String): Flow<List<SessionExtensionEntity>>

    @Query("SELECT * FROM session_extensions ORDER BY createdAtMillis ASC")
    fun observeAllExtensions(): Flow<List<SessionExtensionEntity>>

    @Query("SELECT * FROM session_extensions ORDER BY createdAtMillis ASC")
    suspend fun getAllExtensions(): List<SessionExtensionEntity>

    @Query("DELETE FROM session_extensions")
    suspend fun deleteAllExtensions()
}
