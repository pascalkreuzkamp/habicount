package com.example.repcount.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

 @HiltViewModel
class StatisticsViewModel @Inject constructor(
    exerciseCategoryDao: ExerciseCategoryDao
) : ViewModel() {

    val categories: StateFlow<List<ExerciseCategory>> = exerciseCategoryDao.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

}