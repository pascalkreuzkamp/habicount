package com.example.repcount.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

 @Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val categoryId: Int,
    val repsCompleted: Int,
    val timestamp: Long
)