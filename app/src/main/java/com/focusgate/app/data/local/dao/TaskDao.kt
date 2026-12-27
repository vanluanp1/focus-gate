package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusgate.app.data.local.entity.TaskAssessmentEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 10): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE createdAtMillis >= :startMillis AND createdAtMillis < :endMillis ORDER BY createdAtMillis DESC")
    fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getById(taskId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeById(taskId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC")
    suspend fun getAll(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status, completedAtMillis = :completedAtMillis WHERE id = :taskId")
    suspend fun updateStatus(taskId: String, status: TaskStatus, completedAtMillis: Long?)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteById(taskId: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    // Assessments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessment(assessment: TaskAssessmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAssessments(assessments: List<TaskAssessmentEntity>)

    @Query("SELECT * FROM task_assessments WHERE taskId = :taskId ORDER BY createdAtMillis DESC LIMIT 1")
    suspend fun getLatestAssessmentForTask(taskId: String): TaskAssessmentEntity?

    @Query("SELECT * FROM task_assessments ORDER BY createdAtMillis DESC")
    suspend fun getAllAssessments(): List<TaskAssessmentEntity>

    @Query("DELETE FROM task_assessments")
    suspend fun deleteAllAssessments()
}
