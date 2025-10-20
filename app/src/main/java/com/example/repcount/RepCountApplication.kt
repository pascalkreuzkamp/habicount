package com.example.repcount

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

 @HiltAndroidApp
class RepCountApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // setupGoalUpdateWorker() // Entfernt
    }

    // private fun setupGoalUpdateWorker() { ... } // Entfernt
}