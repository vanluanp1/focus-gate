package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusgate.app.data.local.entity.IncomeRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncomeDao {

    @Query("SELECT * FROM income_records ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<IncomeRecordEntity>>

    @Query("SELECT * FROM income_records WHERE recordedAtMillis >= :startMillis AND recordedAtMillis < :endMillis ORDER BY recordedAtMillis DESC")
    fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<IncomeRecordEntity>>

    @Query("SELECT * FROM income_records WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getBySessionId(sessionId: String): IncomeRecordEntity?

    @Query("SELECT * FROM income_records ORDER BY recordedAtMillis DESC")
    suspend fun getAll(): List<IncomeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: IncomeRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<IncomeRecordEntity>)

    @Query("DELETE FROM income_records WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: String)

    @Query("DELETE FROM income_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM income_records")
    suspend fun deleteAll()
}
