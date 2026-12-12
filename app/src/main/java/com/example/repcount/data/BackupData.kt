package com.example.repcount.data

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val categories: List<ExerciseCategory>,
    val variations: List<ExerciseVariation> = emptyList(), // defaults allow importing older backups
    val userProgress: List<UserProgress> = emptyList(),
    val sets: List<WorkoutSet>,
    val dailyLogs: List<DailyLog>,
    val generalTypes: List<GeneralActivityType>,
    val generalLogs: List<GeneralActivityLog>
)