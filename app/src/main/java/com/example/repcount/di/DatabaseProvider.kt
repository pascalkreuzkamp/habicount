package com.example.repcount.di

import com.example.repcount.data.ActivityType // Import hinzufügen
import com.example.repcount.data.AppDatabase
import com.example.repcount.data.ExerciseCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Provider

class DatabaseProvider(private val db: Provider<AppDatabase>) {
    fun prepopulateDb() {
        CoroutineScope(Dispatchers.IO).launch {
            val database = db.get()
            val categoryDao = database.exerciseCategoryDao()

            // Helfer für Ankerdatum (Start des Tages)
            val anchorDate = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

            // Beispiel für Repetition
            val pushupCategory = ExerciseCategory(
                name = "Pushups",
                activityType = ActivityType.REPETITION,
                dailyTargetValue = 50,
                targetValuePerSet = 10,
                repetitionRateInDays = 1, // Täglich
                scheduleAnchorDate = anchorDate
            )
            // Beispiel für Weighted
            val pullupCategory = ExerciseCategory(
                name = "Weighted Pullups",
                activityType = ActivityType.WEIGHTED,
                dailyTargetValue = 20,
                targetValuePerSet = 5,
                targetWeight = 10f,
                repetitionRateInDays = 2, // Alle 2 Tage
                scheduleAnchorDate = anchorDate
            )
             // Beispiel für Time
            val plankCategory = ExerciseCategory(
                name = "Plank",
                activityType = ActivityType.TIME,
                dailyTargetValue = 180,
                targetValuePerSet = 60,
                repetitionRateInDays = 1, // Täglich
                scheduleAnchorDate = anchorDate
            )


            categoryDao.insert(pushupCategory)
            categoryDao.insert(pullupCategory)
            categoryDao.insert(plankCategory) // Beispiel hinzufügen
        }
    }
}