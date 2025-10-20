package com.example.repcount.ui

import com.example.repcount.data.ExerciseCategory

data class DashboardItem(
    val category: ExerciseCategory,
    val valueToday: Int, // Umbenannt von repsToday
    val weightToday: Float? = null // Hinzugefügt für gewichtete Übungen (optional)
)