package com.example.repcount.di

import com.example.repcount.data.ActivityType // Import hinzufügen
import com.example.repcount.data.AppDatabase
import com.example.repcount.data.ExerciseCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Provider

class DatabaseProvider(private val db: Provider<AppDatabase>) {
    fun prepopulateDb() {
        CoroutineScope(Dispatchers.IO).launch {
            val database = db.get()
            val categoryDao = database.exerciseCategoryDao()

            // Beispiel für Repetition
            val pushupCategory = ExerciseCategory(
                name = "Pushups",
                activityType = ActivityType.REPETITION,
                dailyTargetValue = 50, // ehemals dailyGoal
                targetValuePerSet = 10  // ehemals repsPerSet
            )
            // Beispiel für Weighted
            val pullupCategory = ExerciseCategory(
                name = "Weighted Pullups",
                activityType = ActivityType.WEIGHTED,
                dailyTargetValue = 20,
                targetValuePerSet = 5,
                targetWeight = 10f // z.B. 10 kg
            )
             // Beispiel für Time
            val plankCategory = ExerciseCategory(
                name = "Plank",
                activityType = ActivityType.TIME,
                dailyTargetValue = 180, // z.B. 180 Sekunden Gesamtdauer
                targetValuePerSet = 60 // z.B. 60 Sekunden pro Satz
            )


            categoryDao.insert(pushupCategory)
            categoryDao.insert(pullupCategory)
            categoryDao.insert(plankCategory) // Beispiel hinzufügen
        }
    }
}