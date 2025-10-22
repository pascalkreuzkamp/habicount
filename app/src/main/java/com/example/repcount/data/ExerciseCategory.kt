package com.example.repcount.data

import androidx.room.Entity
import androidx.room.PrimaryKey

 @Entity(tableName = "exercise_categories")
data class ExerciseCategory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val activityType: ActivityType = ActivityType.REPETITION,
    val dailyTargetValue: Int,
    val targetValuePerSet: Int,
    val targetWeight: Float? = null,
    val repetitionRateInDays: Int = 1, // NEU (Standard: 1 = täglich)
    val scheduleAnchorDate: Long = 0L    // NEU (Standard: 0L, wird beim Erstellen gesetzt)
)