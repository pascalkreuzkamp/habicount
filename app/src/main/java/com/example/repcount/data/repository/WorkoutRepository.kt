package com.example.repcount.data.repository

import com.example.repcount.data.DailyLog
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.DailyVolume
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.ExerciseVariation
import com.example.repcount.data.ExerciseVariationDao
import com.example.repcount.data.UserProgress
import com.example.repcount.data.UserProgressDao
import com.example.repcount.data.UserProgressWithVariation
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepository @Inject constructor(
    private val exerciseCategoryDao: ExerciseCategoryDao,
    private val exerciseVariationDao: ExerciseVariationDao,
    private val userProgressDao: UserProgressDao,
    private val workoutSetDao: WorkoutSetDao,
    private val dailyLogDao: DailyLogDao
) {
    // --- Exercise Categories ---
    val allCategories: Flow<List<ExerciseCategory>> = exerciseCategoryDao.getAllCategories()

    fun getCategoryById(id: Int): Flow<ExerciseCategory> {
        return exerciseCategoryDao.getCategoryById(id)
    }

    suspend fun insertCategory(category: ExerciseCategory): Long {
        return exerciseCategoryDao.insert(category)
    }

    suspend fun updateCategory(category: ExerciseCategory) {
        exerciseCategoryDao.update(category)
    }

    suspend fun deleteCategory(category: ExerciseCategory) {
        exerciseCategoryDao.delete(category)
    }

    // --- Exercise Variations ---
    fun getVariationsForCategory(categoryId: Int): Flow<List<ExerciseVariation>> {
        return exerciseVariationDao.getVariationsForCategory(categoryId)
    }

    suspend fun insertVariation(variation: ExerciseVariation): Long {
        return exerciseVariationDao.insert(variation)
    }

    suspend fun updateVariation(variation: ExerciseVariation) {
        exerciseVariationDao.update(variation)
    }

    suspend fun deleteVariation(variation: ExerciseVariation) {
        exerciseVariationDao.delete(variation)
    }

    // --- User Progress ---
    val allProgressWithVariation: Flow<List<UserProgressWithVariation>> = userProgressDao.getAllProgressWithVariation()

    fun getProgressForCategory(categoryId: Int): Flow<UserProgress?> {
        return userProgressDao.getProgressForCategory(categoryId)
    }
    
    suspend fun getProgressForCategorySync(categoryId: Int): UserProgress? {
        return userProgressDao.getProgressForCategorySync(categoryId)
    }

    suspend fun insertProgress(progress: UserProgress) {
        userProgressDao.insert(progress)
    }

    suspend fun updateProgress(progress: UserProgress) {
        userProgressDao.update(progress)
    }

    // --- Workout Sets ---
    fun getSetsForDay(categoryId: Int, startTime: Long, endTime: Long): Flow<List<WorkoutSet>> {
        return workoutSetDao.getSetsForDay(categoryId, startTime, endTime)
    }
    
    fun getSetsForPeriod(startTime: Long, endTime: Long): Flow<List<WorkoutSet>> {
        return workoutSetDao.getSetsForPeriod(startTime, endTime)
    }

    suspend fun insertSet(workoutSet: WorkoutSet) {
        workoutSetDao.insert(workoutSet)
    }

    suspend fun deleteSet(workoutSet: WorkoutSet) {
        workoutSetDao.delete(workoutSet)
    }

    // --- Statistics ---
    fun getDailyVolumeForCategory(categoryId: Int): Flow<List<DailyVolume>> {
        return workoutSetDao.getDailyVolumeForCategory(categoryId)
    }

    fun getMaxWeightForCategory(categoryId: Int): Flow<Float?> {
        return workoutSetDao.getMaxWeightForCategory(categoryId)
    }

    // --- Daily Logs ---
    fun getLogForDate(date: Long): Flow<DailyLog?> {
        return dailyLogDao.getLogForDate(date)
    }

    suspend fun getLogForDateSync(date: Long): DailyLog? {
        return dailyLogDao.getLogForDateSync(date)
    }

    suspend fun insertDailyLog(dailyLog: DailyLog) {
        dailyLogDao.insert(dailyLog)
    }
}
