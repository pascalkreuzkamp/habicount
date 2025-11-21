package com.example.repcount.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class ActivityStatsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkoutRepository
) : ViewModel() {

    val categoryId: Int = savedStateHandle.get<Int>("categoryId") ?: 0

    val category: StateFlow<ExerciseCategory?> =
        repository.getCategoryById(categoryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val heatmapData: StateFlow<Map<LocalDate, Int>> = repository.getDailyVolumeForCategory(categoryId)
        .map { volumes ->
            volumes.associate { daily ->
                java.time.Instant.ofEpochMilli(daily.date).atZone(ZoneId.systemDefault()).toLocalDate() to daily.volume.toInt()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalVolume: StateFlow<Int> = heatmapData.map { data ->
        data.values.sum()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val maxWeight: StateFlow<Float> = repository.getMaxWeightForCategory(categoryId)
        .map { it ?: 0f }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    val currentStreak: StateFlow<Int> = heatmapData.map { data ->
        calculateStreak(data)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private fun calculateStreak(data: Map<LocalDate, Int>): Int {
        var streak = 0
        var date = LocalDate.now()
        // Check today or yesterday (if today not done yet)
        if (data.containsKey(date)) {
            streak++
            date = date.minusDays(1)
        } else if (data.containsKey(date.minusDays(1))) {
             date = date.minusDays(1)
        } else {
            return 0
        }

        while (data.containsKey(date)) {
            streak++
            date = date.minusDays(1)
        }
        return streak
    }
}