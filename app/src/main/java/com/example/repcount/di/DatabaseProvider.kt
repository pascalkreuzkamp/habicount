package com.example.repcount.di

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

            val pushupCategory = ExerciseCategory(name = "Pushups", dailyGoal = 50, repsPerSet = 10)
            val pullupCategory = ExerciseCategory(name = "Pullups", dailyGoal = 20, repsPerSet = 5)

            categoryDao.insert(pushupCategory)
            categoryDao.insert(pullupCategory)
        }
    }
}