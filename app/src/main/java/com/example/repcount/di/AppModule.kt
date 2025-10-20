package com.example.repcount.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.repcount.data.AppDatabase
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
        dbProvider: Provider<DatabaseProvider>
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "rep_counter_database"
        )
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                dbProvider.get().prepopulateDb()
            }
        })
        .fallbackToDestructiveMigration() // Wichtig für die vereinfachte Migration
        .build()
    }

    @Provides @Singleton
    fun provideDatabaseProvider(db: Provider<AppDatabase>): DatabaseProvider {
        return DatabaseProvider(db)
    }

    @Provides
    fun provideExerciseCategoryDao(database: AppDatabase): ExerciseCategoryDao {
        return database.exerciseCategoryDao()
    }

    @Provides
    fun provideWorkoutSetDao(database: AppDatabase): WorkoutSetDao {
        return database.workoutSetDao()
    }

    @Provides
    fun provideDailyLogDao(database: AppDatabase): DailyLogDao {
        return database.dailyLogDao()
    }
}