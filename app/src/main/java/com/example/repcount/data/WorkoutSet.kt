package com.example.repcount.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import com.example.repcount.data.ExerciseVariation

@Serializable
@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseVariation::class,
            parentColumns = ["id"],
            childColumns = ["variationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["variationId"])]
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val variationId: Int = 0, // Default for migration
    val valueCompleted: Int = 0, // Default for migration
    val weightUsed: Float? = null,
    val timestamp: Long,
    
    // Legacy fields for migration
    val categoryId: Int? = null,
    val repsCompleted: Int? = null
)