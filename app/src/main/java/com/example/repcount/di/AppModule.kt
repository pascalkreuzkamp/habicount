package com.example.repcount.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.repcount.data.AppDatabase
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.ExerciseVariationDao
import com.example.repcount.data.GeneralActivityLogDao
import com.example.repcount.data.GeneralActivityTypeDao
import com.example.repcount.data.UserProgressDao
import com.example.repcount.data.WorkoutSetDao
import com.example.repcount.domain.DoubleProgressionStrategy
import com.example.repcount.domain.IntensityStrategy
import com.example.repcount.domain.MwmaVolumeStrategy
import com.example.repcount.domain.ReadinessStrategy
import com.example.repcount.domain.SimpleReadinessStrategy
import com.example.repcount.domain.VolumeStrategy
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
        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE exercise_categories ADD COLUMN scheduledDayMask INTEGER")
            }
        }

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
        .addMigrations(MIGRATION_8_9)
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

    // NEU: Provider für GeneralActivityTypeDao
    @Provides
    fun provideGeneralActivityTypeDao(database: AppDatabase): GeneralActivityTypeDao {
        return database.generalActivityTypeDao()
    }

    // NEU: Provider für GeneralActivityLogDao
    @Provides
    fun provideGeneralActivityLogDao(database: AppDatabase): GeneralActivityLogDao {
        return database.generalActivityLogDao()
    }

    @Provides
    fun provideExerciseVariationDao(database: AppDatabase): ExerciseVariationDao {
        return database.exerciseVariationDao()
    }

    @Provides
    fun provideUserProgressDao(database: AppDatabase): UserProgressDao {
        return database.userProgressDao()
    }

    @Provides
    @Singleton
    fun provideVolumeStrategy(): VolumeStrategy {
        return MwmaVolumeStrategy()
    }

    @Provides
    @Singleton
    fun provideIntensityStrategy(): IntensityStrategy {
        return DoubleProgressionStrategy()
    }

    @Provides
    @Singleton
    fun provideReadinessStrategy(): ReadinessStrategy {
        return SimpleReadinessStrategy()
    }
}