package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusgate.app.data.local.entity.ProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    @Query("SELECT * FROM projects ORDER BY isStrategicFocus DESC, priority ASC, createdAtMillis ASC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE status != 'ARCHIVED' ORDER BY isStrategicFocus DESC, priority ASC, createdAtMillis ASC")
    fun observeNonArchived(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY priority ASC, createdAtMillis ASC")
    suspend fun getAll(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(projects: List<ProjectEntity>)

    @Update
    suspend fun update(project: ProjectEntity)

    @Query("UPDATE projects SET isStrategicFocus = CASE WHEN id = :projectId THEN 1 ELSE 0 END")
    suspend fun setSingleStrategicFocus(projectId: String)

    @Query("UPDATE projects SET isStrategicFocus = 0 WHERE id = :projectId")
    suspend fun clearStrategicFocus(projectId: String)

    @Delete
    suspend fun delete(project: ProjectEntity)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}
