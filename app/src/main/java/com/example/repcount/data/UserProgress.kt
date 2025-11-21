package com.example.repcount.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "user_progress",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseVariation::class,
            parentColumns = ["id"],
            childColumns = ["currentVariationId"],
            onDelete = ForeignKey.SET_NULL // If variation is deleted, don't delete progress, just nullify? Or CASCADE? Let's say CASCADE for now or restrict. Actually CASCADE is safer for cleanup.
        )
    ],
    indices = [
        Index(value = ["categoryId"], unique = true), // One progress per category
        Index(value = ["currentVariationId"])
    ]
)
data class UserProgress(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val categoryId: Int,
    val currentVariationId: Int?, // Nullable if no variation selected yet
    val repsPerSet: Int,
    val dailyGoal: Int,
    val targetWeight: Float? = null
)
