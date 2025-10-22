package com.example.repcount.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseCategoryDao {
    @Insert
    suspend fun insert(exerciseCategory: ExerciseCategory): Long // Rückgabetyp für ID

    @Update
    suspend fun update(exerciseCategory: ExerciseCategory)

    @Query("SELECT * FROM exercise_categories")
    fun getAllCategories(): Flow<List<ExerciseCategory>>

    @Query("SELECT * FROM exercise_categories WHERE id = :id")
    fun getCategoryById(id: Int): Flow<ExerciseCategory>

    @Delete // Hinzugefügt
    suspend fun delete(exerciseCategory: ExerciseCategory)
}

@Dao
interface WorkoutSetDao {
    @Insert
    suspend fun insert(workoutSet: WorkoutSet)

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

    @Query("SELECT * FROM workout_sets WHERE categoryId = :categoryId ORDER BY timestamp DESC")
    fun getSetsForCategory(categoryId: Int): Flow<List<WorkoutSet>>

    // NEU: Holt alle Sätze für einen Zeitraum
    @Query("SELECT * FROM workout_sets WHERE timestamp BETWEEN :startTime AND :endTime")
    fun getSetsForPeriod(startTime: Long, endTime: Long): Flow<List<WorkoutSet>>
}

@Dao
interface DailyLogDao {
    @Insert
    suspend fun insert(dailyLog: DailyLog)

    @Query("SELECT * FROM daily_logs WHERE date >= :startDate AND date <= :endDate")
    fun getLogsForPeriod(startDate: Long, endDate: Long): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    fun getLogForDate(date: Long): Flow<DailyLog>

    @Query("SELECT * FROM daily_logs")
    fun getAllLogs(): Flow<List<DailyLog>>
}

// NEU: DAO für allgemeine Aktivitätstypen
@Dao
interface GeneralActivityTypeDao {
    @Insert
    suspend fun insert(activityType: GeneralActivityType)

    @Delete
    suspend fun delete(activityType: GeneralActivityType)

    @Query("SELECT * FROM general_activity_types ORDER BY name ASC")
    fun getAllTypes(): Flow<List<GeneralActivityType>>
}

// NEU: DAO für allgemeine Aktivitätslogs
@Dao
interface GeneralActivityLogDao {
    @Insert
    suspend fun insert(log: GeneralActivityLog)

    // Löscht einen spezifischen Log-Eintrag für einen Typ an einem Datum
    @Query("DELETE FROM general_activity_logs WHERE activityTypeId = :typeId AND date = :date")
    suspend fun deleteLog(typeId: Int, date: Long)

    // Holt alle Logs für ein spezifisches Datum
    @Query("SELECT * FROM general_activity_logs WHERE date = :date")
    fun getLogsForDay(date: Long): Flow<List<GeneralActivityLog>>

    // NEU: Holt alle Logs für einen Zeitraum
    @Query("SELECT * FROM general_activity_logs WHERE date BETWEEN :startDate AND :endDate")
    fun getLogsForPeriod(startDate: Long, endDate: Long): Flow<List<GeneralActivityLog>>
}