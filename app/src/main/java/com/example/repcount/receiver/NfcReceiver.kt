package com.example.repcount.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

 @AndroidEntryPoint
class NfcReceiver : BroadcastReceiver() {

    @Inject
    lateinit var exerciseCategoryDao: ExerciseCategoryDao

    @Inject
    lateinit var workoutSetDao: WorkoutSetDao

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "android.nfc.action.NDEF_DISCOVERED") {
            val pendingResult: PendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Hole die erste Kategorie als Standard
                    val firstCategory = exerciseCategoryDao.getAllCategories().firstOrNull()?.firstOrNull()

                    if (firstCategory != null) {
                        val newSet = WorkoutSet(
                            categoryId = firstCategory.id,
                            repsCompleted = firstCategory.repsPerSet,
                            timestamp = System.currentTimeMillis()
                        )
                        workoutSetDao.insert(newSet)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}