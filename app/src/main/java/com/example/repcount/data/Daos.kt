package com.example.repcount.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy // Importieren
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseCategoryDao {
    @Insert
    suspend fun insert(exerciseCategory: ExerciseCategory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Hinzufügen
    suspend fun insertAll(categories: List<ExerciseCategory>) // Hinzufügen

    @Update
    suspend fun update(exerciseCategory: ExerciseCategory)

    @Query("SELECT * FROM exercise_categories")
    fun getAllCategories(): Flow<List<ExerciseCategory>>

    @Query("SELECT * FROM exercise_categories") // Hinzufügen
    suspend fun getAllCategoriesList(): List<ExerciseCategory> // Hinzufügen

    @Query("SELECT * FROM exercise_categories WHERE id = :id")
    fun getCategoryById(id: Int): Flow<ExerciseCategory>

    @Delete
    suspend fun delete(exerciseCategory: ExerciseCategory)

    @Query("DELETE FROM exercise_categories") // Hinzufügen
    suspend fun clearTable() // Hinzufügen
}

@Dao
interface WorkoutSetDao {
    @Insert
    suspend fun insert(workoutSet: WorkoutSet)

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Hinzufügen
    suspend fun insertAll(sets: List<WorkoutSet>) // Hinzufügen

    @Update
    suspend fun update(workoutSet: WorkoutSet)

    @Delete
    suspend fun delete(workoutSet: WorkoutSet)

    @Query("SELECT * FROM workout_sets WHERE categoryId = :categoryId AND timestamp >= :startTime AND timestamp < :endTime")
    fun getSetsForDay(categoryId: Int, startTime: Long, endTime: Long): Flow<List<WorkoutSet>>

    @Query("SELECT SUM(valueCompleted) FROM workout_sets WHERE timestamp >= :startTime AND timestamp < :endTime")
    fun getTotalRepsForDay(startTime: Long, endTime: Long): Flow<Int>

    @Query("SELECT SUM(valueCompleted) FROM workout_sets WHERE categoryId = :categoryId AND timestamp >= :startTime AND timestamp < :endTime")
    fun getTotalRepsForCategoryOnDay(categoryId: Int, startTime: Long, endTime: Long): Flow<Int>

    @Query("SELECT SUM(valueCompleted) FROM workout_sets WHERE timestamp >= :startTime AND timestamp <= :endTime")
    fun getTotalRepsForWeek(startTime: Long, endTime: Long): Flow<Int>


    @Query("SELECT * FROM workout_sets")
    fun getAllSets(): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets") // Hinzufügen
    suspend fun getAllSetsList(): List<WorkoutSet> // Hinzufügen

    @Query("SELECT * FROM workout_sets WHERE categoryId = :categoryId ORDER BY timestamp DESC")
    fun getSetsForCategory(categoryId: Int): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets WHERE timestamp BETWEEN :startTime AND :endTime")
    fun getSetsForPeriod(startTime: Long, endTime: Long): Flow<List<WorkoutSet>>

    @Query("DELETE FROM workout_sets") // Hinzufügen
    suspend fun clearTable() // Hinzufügen
}

@Dao
interface DailyLogDao {
    @Insert
    suspend fun insert(dailyLog: DailyLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Hinzufügen
    suspend fun insertAll(logs: List<DailyLog>) // Hinzufügen

    @Query("SELECT * FROM daily_logs WHERE date >= :startDate AND date <= :endDate")
    fun getLogsForPeriod(startDate: Long, endDate: Long): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    fun getLogForDate(date: Long): Flow<DailyLog>


    @Query("SELECT * FROM daily_logs")
    fun getAllLogs(): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs") // Hinzufügen
    suspend fun getAllLogsList(): List<DailyLog> // Hinzufügen

    @Query("DELETE FROM daily_logs") // Hinzufügen
    suspend fun clearTable() // Hinzufügen
}

@Dao
interface GeneralActivityTypeDao {
    @Insert
    suspend fun insert(activityType: GeneralActivityType): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Hinzufügen
    suspend fun insertAll(types: List<GeneralActivityType>) // Hinzufügen

    @Delete
    suspend fun delete(activityType: GeneralActivityType)

    @Query("SELECT * FROM general_activity_types ORDER BY name ASC")
    fun getAllTypes(): Flow<List<GeneralActivityType>>

    @Query("SELECT * FROM general_activity_types") // Hinzufügen
    suspend fun getAllTypesList(): List<GeneralActivityType> // Hinzufügen

    @Query("DELETE FROM general_activity_types") // Hinzufügen
    suspend fun clearTable() // Hinzufügen
}

@Dao
interface GeneralActivityLogDao {
    @Insert
    suspend fun insert(log: GeneralActivityLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Hinzufügen
    suspend fun insertAll(logs: List<GeneralActivityLog>) // Hinzufügen

    @Query("DELETE FROM general_activity_logs WHERE activityTypeId = :typeId AND date = :date")
    suspend fun deleteLog(typeId: Int, date: Long)

    @Query("SELECT * FROM general_activity_logs WHERE date = :date")
    fun getLogsForDay(date: Long): Flow<List<GeneralActivityLog>>

    @Query("SELECT * FROM general_activity_logs WHERE date BETWEEN :startDate AND :endDate")
    fun getLogsForPeriod(startDate: Long, endDate: Long): Flow<List<GeneralActivityLog>>

    @Query("SELECT * FROM general_activity_logs") // Hinzufügen
    suspend fun getAllLogsList(): List<GeneralActivityLog> // Hinzufügen

    @Query("DELETE FROM general_activity_logs") // Hinzufügen
    suspend fun clearTable() // Hinzufügen
}