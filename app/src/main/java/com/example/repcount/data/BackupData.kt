package com.example.repcount.data

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val categories: List<ExerciseCategory>,
    val variations: List<ExerciseVariation> = emptyList(), // NEU: Default für Migration
    val userProgress: List<UserProgress> = emptyList(),    // NEU: Default für Migration
    val sets: List<WorkoutSet>,
    val dailyLogs: List<DailyLog>,
    val generalTypes: List<GeneralActivityType>,
    val generalLogs: List<GeneralActivityLog>
)