package com.example.repcount.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters // Sicherstellen, dass der Import da ist

@Database(
    entities = [
        ExerciseCategory::class,
        WorkoutSet::class,
        DailyLog::class,
        GeneralActivityType::class, // NEU
        GeneralActivityLog::class   // NEU
    ],
    version = 5, // Version erhöht (war 4)
    exportSchema = false
)
 @TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseCategoryDao(): ExerciseCategoryDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun generalActivityTypeDao(): GeneralActivityTypeDao // NEU
    abstract fun generalActivityLogDao(): GeneralActivityLogDao   // NEU
}