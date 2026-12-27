package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusgate.app.data.local.entity.ExerciseLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseLogDao {

    @Query("SELECT * FROM exercise_logs ORDER BY dateKey DESC")
    fun observeAll(): Flow<List<ExerciseLogEntity>>

    @Query("SELECT * FROM exercise_logs ORDER BY dateKey DESC")
    suspend fun getAll(): List<ExerciseLogEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM exercise_logs WHERE dateKey = :dateKey)")
    suspend fun existsByDateKey(dateKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: ExerciseLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<ExerciseLogEntity>)

    @Query("DELETE FROM exercise_logs WHERE dateKey = :dateKey")
    suspend fun deleteByDateKey(dateKey: String)

    @Query("DELETE FROM exercise_logs")
    suspend fun deleteAll()
}
