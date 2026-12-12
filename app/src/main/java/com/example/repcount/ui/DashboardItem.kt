package com.example.repcount.ui

import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseVariation
import com.example.repcount.data.UserProgress

data class DashboardItem(
    val category: ExerciseCategory,
    val currentVariation: ExerciseVariation?,
    val userProgress: UserProgress?,
    val valueToday: Int,
    val weightToday: Float? = null
)