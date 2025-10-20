package com.example.repcount.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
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
    exerciseCategoryDao: ExerciseCategoryDao,
    workoutSetDao: WorkoutSetDao
) : ViewModel() {

    val categoryId: Int = savedStateHandle.get<Int>("categoryId") ?: 0

    val category: StateFlow<ExerciseCategory?> =
        exerciseCategoryDao.getCategoryById(categoryId)
            .filterNotNull() // Stellt sicher, dass wir nur gültige Kategorien weitergeben
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val workoutSetsForCategory: StateFlow<List<WorkoutSet>> =
        workoutSetDao.getSetsForCategory(categoryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val heatmapData: StateFlow<Map<LocalDate, Int>> = workoutSetsForCategory.map { sets ->
        sets.groupBy {
            // Konvertiert den Timestamp (Long) in ein LocalDate
            java.time.Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        }.mapValues { entry ->
            // Summiert die Wiederholungen für jeden Tag
            entry.value.sumOf { it.valueCompleted }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalVolume: StateFlow<Int> = workoutSetsForCategory.map { sets ->
        sets.sumOf { it.valueCompleted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Hier könnten weitere Statistiken hinzugefügt werden (z.B. wöchentliches Volumen etc.)

}