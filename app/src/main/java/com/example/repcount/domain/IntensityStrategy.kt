package com.example.repcount.domain

import com.example.repcount.data.ExerciseVariation
import com.example.repcount.data.UserProgress
import javax.inject.Inject

interface IntensityStrategy {
    data class ProgressionResult(
        val newRepsPerSet: Int,
        val newVariationId: Int?, // Null if no change
        val leveledUp: Boolean
    )

    suspend fun checkProgression(
        progress: UserProgress,
        dailyVolume: Int,
        variations: List<ExerciseVariation> // Sorted by progression level
    ): ProgressionResult
}

class DoubleProgressionStrategy @Inject constructor() : IntensityStrategy {

    private val MIN_REPS = 8
    private val MAX_REPS = 12

    override suspend fun checkProgression(
        progress: UserProgress,
        dailyVolume: Int,
        variations: List<ExerciseVariation>
    ): IntensityStrategy.ProgressionResult {
        
        // If daily goal not met, no progression
        if (dailyVolume < progress.dailyGoal) {
            return IntensityStrategy.ProgressionResult(progress.repsPerSet, null, false)
        }

        // Progression 1: Increase Reps
        if (progress.repsPerSet < MAX_REPS) {
            return IntensityStrategy.ProgressionResult(progress.repsPerSet + 1, null, false)
        }

        // Progression 2: Level Up (if at max reps)
        if (progress.repsPerSet >= MAX_REPS) {
            val currentVariation = variations.find { it.id == progress.currentVariationId }
            val nextVariation = variations.firstOrNull { 
                it.progressionLevel > (currentVariation?.progressionLevel ?: -1) 
            }

            if (nextVariation != null) {
                // Level Up! Reset reps to min
                return IntensityStrategy.ProgressionResult(MIN_REPS, nextVariation.id, true)
            }
        }

        // Maxed out everything (no next variation), stay at max
        return IntensityStrategy.ProgressionResult(progress.repsPerSet, null, false)
    }
}
