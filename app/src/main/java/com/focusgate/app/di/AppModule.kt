package com.focusgate.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.focusgate.app.data.local.FocusGateDatabase
import com.focusgate.app.data.local.dao.DailyDao
import com.focusgate.app.data.local.dao.ExerciseLogDao
import com.focusgate.app.data.local.dao.FocusSessionDao
import com.focusgate.app.data.local.dao.IdeaInboxDao
import com.focusgate.app.data.local.dao.IncomeDao
import com.focusgate.app.data.local.dao.ProjectDao
import com.focusgate.app.data.local.dao.TaskDao
import com.focusgate.app.data.local.dao.WeeklyReviewDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.focusGateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_gate_preferences"
)

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FocusGateDatabase {
        return Room.databaseBuilder(
            context,
            FocusGateDatabase::class.java,
            FocusGateDatabase.DATABASE_NAME
        )
            .addMigrations(*FocusGateDatabase.ALL_MIGRATIONS)
            .build()
    }

    @Provides
    fun provideProjectDao(db: FocusGateDatabase): ProjectDao = db.projectDao()

    @Provides
    fun provideTaskDao(db: FocusGateDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideFocusSessionDao(db: FocusGateDatabase): FocusSessionDao = db.focusSessionDao()

    @Provides
    fun provideDailyDao(db: FocusGateDatabase): DailyDao = db.dailyDao()

    @Provides
    fun provideWeeklyReviewDao(db: FocusGateDatabase): WeeklyReviewDao = db.weeklyReviewDao()

    @Provides
    fun provideIncomeDao(db: FocusGateDatabase): IncomeDao = db.incomeDao()

    @Provides
    fun provideIdeaInboxDao(db: FocusGateDatabase): IdeaInboxDao = db.ideaInboxDao()

    @Provides
    fun provideExerciseLogDao(db: FocusGateDatabase): ExerciseLogDao = db.exerciseLogDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return context.focusGateDataStore
    }
}
