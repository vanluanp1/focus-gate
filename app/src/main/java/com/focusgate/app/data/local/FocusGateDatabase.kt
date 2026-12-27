package com.focusgate.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.focusgate.app.data.local.dao.DailyDao
import com.focusgate.app.data.local.dao.ExerciseLogDao
import com.focusgate.app.data.local.dao.FocusSessionDao
import com.focusgate.app.data.local.dao.IdeaInboxDao
import com.focusgate.app.data.local.dao.IncomeDao
import com.focusgate.app.data.local.dao.ProjectDao
import com.focusgate.app.data.local.dao.TaskDao
import com.focusgate.app.data.local.dao.WeeklyReviewDao
import com.focusgate.app.data.local.entity.DailyGoalEntity
import com.focusgate.app.data.local.entity.DailyReviewEntity
import com.focusgate.app.data.local.entity.ExerciseLogEntity
import com.focusgate.app.data.local.entity.FocusSessionEntity
import com.focusgate.app.data.local.entity.IdeaInboxEntity
import com.focusgate.app.data.local.entity.IncomeRecordEntity
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.local.entity.SessionExtensionEntity
import com.focusgate.app.data.local.entity.TaskAssessmentEntity
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.data.local.entity.WeeklyReviewEntity

@Database(
    entities = [
        ProjectEntity::class,
        TaskEntity::class,
        TaskAssessmentEntity::class,
        FocusSessionEntity::class,
        SessionExtensionEntity::class,
        DailyGoalEntity::class,
        DailyReviewEntity::class,
        WeeklyReviewEntity::class,
        IncomeRecordEntity::class,
        IdeaInboxEntity::class,
        ExerciseLogEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FocusGateDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun dailyDao(): DailyDao
    abstract fun weeklyReviewDao(): WeeklyReviewDao
    abstract fun incomeDao(): IncomeDao
    abstract fun ideaInboxDao(): IdeaInboxDao
    abstract fun exerciseLogDao(): ExerciseLogDao

    companion object {
        const val DATABASE_NAME = "focus_gate.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exercise_logs` (
                        `dateKey` TEXT NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Explicit migrations registry. Always add non-destructive migrations here
         * when incrementing the schema version; never use fallbackToDestructiveMigration().
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
    }
}
