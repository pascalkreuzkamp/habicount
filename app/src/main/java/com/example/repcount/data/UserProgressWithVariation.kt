package com.example.repcount.data

import androidx.room.Embedded
import androidx.room.Relation

data class UserProgressWithVariation(
    @Embedded val progress: UserProgress,
    @Relation(
        parentColumn = "currentVariationId",
        entityColumn = "id"
    )
    val variation: ExerciseVariation?
)
