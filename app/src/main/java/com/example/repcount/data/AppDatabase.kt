package com.example.repcount.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters // Sicherstellen, dass der Import da ist

@Database(
    entities = [
        ExerciseCategory::class,
        WorkoutSet::class,
        DailyLog::class,
        GeneralActivityType::class,
        GeneralActivityLog::class,
        ExerciseVariation::class, // NEU
        UserProgress::class       // NEU
    ],
    version = 8, // Version erhöht (war 7)
    exportSchema = false
)
 @TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseCategoryDao(): ExerciseCategoryDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun generalActivityTypeDao(): GeneralActivityTypeDao
    abstract fun generalActivityLogDao(): GeneralActivityLogDao
    abstract fun exerciseVariationDao(): ExerciseVariationDao // NEU
    abstract fun userProgressDao(): UserProgressDao           // NEU
}