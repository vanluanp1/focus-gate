package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusgate.app.data.local.entity.WeeklyReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyReviewDao {

    @Query("SELECT * FROM weekly_reviews WHERE weekKey = :weekKey LIMIT 1")
    fun observeByWeekKey(weekKey: String): Flow<WeeklyReviewEntity?>

    @Query("SELECT * FROM weekly_reviews ORDER BY startDateKey DESC")
    suspend fun getAll(): List<WeeklyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: WeeklyReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reviews: List<WeeklyReviewEntity>)

    @Query("DELETE FROM weekly_reviews")
    suspend fun deleteAll()
}
