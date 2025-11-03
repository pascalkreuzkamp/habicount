package com.example.repcount.data

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val categories: List<ExerciseCategory>,
    val sets: List<WorkoutSet>,
    val dailyLogs: List<DailyLog>,
    val generalTypes: List<GeneralActivityType>,
    val generalLogs: List<GeneralActivityLog>
)