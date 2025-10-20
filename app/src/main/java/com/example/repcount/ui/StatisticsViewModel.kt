package com.example.repcount.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
// WorkoutSetDao wird für die Übersicht nicht mehr direkt benötigt
import com.example.repcount.data.ExerciseCategory // Import hinzufügen
import com.example.repcount.data.ExerciseCategoryDao // Import hinzufügen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
// map entfernt
import kotlinx.coroutines.flow.stateIn
// Imports für Datum/Zeit/Calendar entfernt, falls nicht mehr benötigt
import javax.inject.Inject

 @HiltViewModel
class StatisticsViewModel @Inject constructor(
    // workoutSetDao entfernt (wird im Detail-ViewModel gebraucht)
    exerciseCategoryDao: ExerciseCategoryDao // Hinzugefügt
) : ViewModel() {

    // weeklyVolume entfernt
    // heatmapData entfernt

    // Neuer StateFlow für Kategorien
    val categories: StateFlow<List<ExerciseCategory>> = exerciseCategoryDao.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // getStartOfWeek und getEndOfWeek entfernt
}