package com.example.repcount.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters // Sicherstellen, dass der Import da ist

@Database(
    entities = [
        ExerciseCategory::class,
        WorkoutSet::class,
        DailyLog::class
    ],
    version = 4, // Version erhöht (war 3)
    exportSchema = false // oder true und Schema exportieren
)
@TypeConverters(Converters::class) // Sicherstellen, dass der Konverter referenziert wird
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseCategoryDao(): ExerciseCategoryDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun dailyLogDao(): DailyLogDao
}