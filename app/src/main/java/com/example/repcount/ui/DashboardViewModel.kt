package com.example.repcount.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val exerciseCategoryDao: ExerciseCategoryDao,
    private val workoutSetDao: WorkoutSetDao,
    private val dailyLogDao: DailyLogDao
) : ViewModel() {

    val dashboardItems: StateFlow<List<DashboardItem>> = exerciseCategoryDao.getAllCategories()
        .flatMapLatest { categories ->
            if (categories.isEmpty()) {
                MutableStateFlow(emptyList())
            } else {
                val categoryProgressFlows: List<Flow<DashboardItem>> = categories.map { category ->
                    val setsFlow: Flow<List<WorkoutSet>> = workoutSetDao.getSetsForDay(category.id, getStartOfDay(), getEndOfDay())

                    setsFlow.map { sets ->
                        val repsToday = sets.sumOf { it.repsCompleted }
                        DashboardItem(
                            category = category,
                            repsToday = repsToday
                        )
                    }
                }
                combine(categoryProgressFlows) { itemsArray ->
                    itemsArray.toList()
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addWorkoutSet(item: DashboardItem) {
        viewModelScope.launch {
            val newSet = WorkoutSet(
                categoryId = item.category.id,
                repsCompleted = item.category.repsPerSet,
                timestamp = System.currentTimeMillis()
            )
            workoutSetDao.insert(newSet)
        }
    }

    fun addActivity(name: String, dailyGoal: String, repsPerSet: String) {
        viewModelScope.launch {
            val goal = dailyGoal.toIntOrNull() ?: 0
            val reps = repsPerSet.toIntOrNull() ?: 0
            if (name.isNotBlank()) {
                exerciseCategoryDao.insert(
                    ExerciseCategory(name = name, dailyGoal = goal, repsPerSet = reps)
                )
            }
        }
    }

    private fun getStartOfDay(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getEndOfDay(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        return calendar.timeInMillis
    }
}
