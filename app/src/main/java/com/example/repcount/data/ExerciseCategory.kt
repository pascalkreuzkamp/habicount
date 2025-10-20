package com.example.repcount.data

import androidx.room.Entity
import androidx.room.PrimaryKey

 @Entity(tableName = "exercise_categories")
data class ExerciseCategory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val activityType: ActivityType = ActivityType.REPETITION, // Hinzugefügt
    val dailyTargetValue: Int, // Umbenannt von dailyGoal
    val targetValuePerSet: Int, // Umbenannt von repsPerSet
    val targetWeight: Float? = null // Hinzugefügt (für WEIGHTED)
)