package com.focusgate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusgate.app.data.local.entity.DailyGoalEntity
import com.focusgate.app.data.local.entity.DailyReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyDao {

    @Query("SELECT * FROM daily_goals WHERE dateKey = :dateKey LIMIT 1")
    fun observeGoal(dateKey: String): Flow<DailyGoalEntity?>

    @Query("SELECT * FROM daily_goals WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getGoal(dateKey: String): DailyGoalEntity?

    @Query("SELECT * FROM daily_goals WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY dateKey ASC")
    fun observeGoalsInRange(startDateKey: String, endDateKey: String): Flow<List<DailyGoalEntity>>

    @Query("SELECT * FROM daily_goals ORDER BY dateKey DESC")
    suspend fun getAllGoals(): List<DailyGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: DailyGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllGoals(goals: List<DailyGoalEntity>)

    @Query("DELETE FROM daily_goals")
    suspend fun deleteAllGoals()

    // Daily Reviews
    @Query("SELECT * FROM daily_reviews WHERE dateKey = :dateKey LIMIT 1")
    fun observeReview(dateKey: String): Flow<DailyReviewEntity?>

    @Query("SELECT * FROM daily_reviews WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getReview(dateKey: String): DailyReviewEntity?

    @Query("SELECT * FROM daily_reviews ORDER BY dateKey DESC")
    suspend fun getAllReviews(): List<DailyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(review: DailyReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllReviews(reviews: List<DailyReviewEntity>)

    @Query("DELETE FROM daily_reviews")
    suspend fun deleteAllReviews()
}
