package com.example.repcount.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.repcount.data.repository.WorkoutRepository
import com.example.repcount.domain.IntensityStrategy
import com.example.repcount.domain.VolumeStrategy
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId

@HiltWorker
class DailyUpdateWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: WorkoutRepository,
    private val volumeStrategy: VolumeStrategy,
    private val intensityStrategy: IntensityStrategy
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val categories = repository.allCategories.first()

            categories.forEach { category ->
                val progress = repository.getProgressForCategorySync(category.id) ?: return@forEach
                
                // 1. Get History for Volume Strategy
                val history = repository.getDailyVolumeForCategory(category.id).first()
                
                // Calculate Streak (Simplified logic here, ideally shared with ViewModel)
                // For worker, we can just check last few days from history
                val today = LocalDate.now()
                val yesterday = today.minusDays(1)
                
                val yesterdayVolumeEntry = history.find { 
                    val date = java.time.Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate()
                    date == yesterday 
                }
                val yesterdayVolume = yesterdayVolumeEntry?.volume?.toInt() ?: 0

                // Calculate Streak
                var streak = 0
                var checkDate = yesterday
                while (true) {
                    val hasEntry = history.any { 
                         val d = java.time.Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate()
                         d == checkDate
                    }
                    if (hasEntry) {
                        streak++
                        checkDate = checkDate.minusDays(1)
                    } else {
                        break
                    }
                }
                // Add today if done (though worker usually runs at night for next day, so today is "yesterday" effectively)

                // 2. Calculate New Daily Goal (MWMA)
                var newDailyGoal = volumeStrategy.calculateDailyGoal(
                    history = history,
                    currentStreak = streak,
                    yesterdayVolume = yesterdayVolume,
                    yesterdayGoal = progress.dailyGoal
                )

                // 3. Check Intensity Progression (Double Progression)
                val variations = repository.getVariationsForCategory(category.id).first().sortedBy { it.progressionLevel }
                val progressionResult = intensityStrategy.checkProgression(
                    progress = progress,
                    dailyVolume = yesterdayVolume,
                    variations = variations
                )

                var newRepsPerSet = progressionResult.newRepsPerSet
                var newVariationId = progress.currentVariationId

                if (progressionResult.leveledUp) {
                    newVariationId = progressionResult.newVariationId ?: progress.currentVariationId
                    // Reduce Goal by 10% on Level Up to manage fatigue
                    newDailyGoal = (newDailyGoal * 0.9).toInt()
                }

                // 4. Update UserProgress
                val updatedProgress = progress.copy(
                    dailyGoal = newDailyGoal,
                    repsPerSet = newRepsPerSet,
                    currentVariationId = newVariationId
                )
                repository.updateProgress(updatedProgress)
            }

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}
