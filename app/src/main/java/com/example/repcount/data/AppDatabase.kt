package com.example.repcount.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ExerciseCategory::class,
        WorkoutSet::class,
        DailyLog::class
    ],
    version = 1, // Zurücksetzen oder erhöhen und fallbackToDestructiveMigration verwenden
    exportSchema = false
)
@androidx.room.TypeConverters(com.example.repcount.data.Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseCategoryDao(): ExerciseCategoryDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun dailyLogDao(): DailyLogDao
}
