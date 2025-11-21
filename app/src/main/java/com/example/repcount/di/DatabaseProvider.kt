package com.example.repcount.di

import com.example.repcount.data.ActivityType
import com.example.repcount.data.AppDatabase
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseVariation
import com.example.repcount.data.UserProgress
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
            val variationDao = database.exerciseVariationDao()
            val userProgressDao = database.userProgressDao()

            // NEU: Helfer für Ankerdatum
            val anchorDate = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

            // Check if DB is empty (optional, but good practice to avoid duplicates if not handling conflicts)
            if (categoryDao.getAllCategoriesList().isNotEmpty()) return@launch

            // --- Pushups ---
            val pushupId = categoryDao.insert(ExerciseCategory(
                name = "Pushups",
                activityType = ActivityType.REPETITION,
                repetitionRateInDays = 1, // Täglich
                scheduleAnchorDate = anchorDate
            )).toInt()

            val pushupVarId = variationDao.insert(ExerciseVariation(
                categoryId = pushupId,
                name = "Standard Pushups",
                progressionLevel = 1,
                description = "Normal pushups on the floor"
            )).toInt()

            userProgressDao.insert(UserProgress(
                categoryId = pushupId,
                currentVariationId = pushupVarId,
                repsPerSet = 10,
                dailyGoal = 50
            ))

            // --- Weighted Pullups ---
            val pullupId = categoryDao.insert(ExerciseCategory(
                name = "Weighted Pullups",
                activityType = ActivityType.WEIGHTED,
                repetitionRateInDays = 2, // Alle 2 Tage
                scheduleAnchorDate = anchorDate
            )).toInt()

            val pullupVarId = variationDao.insert(ExerciseVariation(
                categoryId = pullupId,
                name = "Weighted Pullups",
                progressionLevel = 1,
                description = "Pullups with added weight"
            )).toInt()

            userProgressDao.insert(UserProgress(
                categoryId = pullupId,
                currentVariationId = pullupVarId,
                repsPerSet = 5,
                dailyGoal = 20,
                targetWeight = 10f
            ))

             // --- Plank ---
            val plankId = categoryDao.insert(ExerciseCategory(
                name = "Plank",
                activityType = ActivityType.TIME,
                repetitionRateInDays = 1, // Täglich
                scheduleAnchorDate = anchorDate
            )).toInt()

            val plankVarId = variationDao.insert(ExerciseVariation(
                categoryId = plankId,
                name = "Standard Plank",
                progressionLevel = 1,
                description = "Hold plank position"
            )).toInt()

            userProgressDao.insert(UserProgress(
                categoryId = plankId,
                currentVariationId = plankVarId,
                repsPerSet = 60,
                dailyGoal = 180
            ))
        }
    }
}