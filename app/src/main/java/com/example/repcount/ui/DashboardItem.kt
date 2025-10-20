package com.example.repcount.ui

import com.example.repcount.data.ExerciseCategory

data class DashboardItem(
    val category: ExerciseCategory,
    val repsToday: Int
)