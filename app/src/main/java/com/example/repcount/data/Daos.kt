package com.example.repcount.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseCategoryDao {
    @Insert
    suspend fun insert(exerciseCategory: ExerciseCategory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<ExerciseCategory>)

    @Update
    suspend fun update(exerciseCategory: ExerciseCategory)

    @Query("SELECT * FROM exercise_categories")
    fun getAllCategories(): Flow<List<ExerciseCategory>>

    @Query("SELECT * FROM exercise_categories")
    suspend fun getAllCategoriesList(): List<ExerciseCategory>

    @Query("SELECT * FROM exercise_categories WHERE id = :id")
    fun getCategoryById(id: Int): Flow<ExerciseCategory>

    @Delete
    suspend fun delete(exerciseCategory: ExerciseCategory)

    @Query("DELETE FROM exercise_categories")
    suspend fun clearTable()
}

@Dao
interface ExerciseVariationDao {
    @Insert
    suspend fun insert(variation: ExerciseVariation): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(variations: List<ExerciseVariation>)

    @Update
    suspend fun update(variation: ExerciseVariation)

    @Delete
    suspend fun delete(variation: ExerciseVariation)

    @Query("SELECT * FROM exercise_variations WHERE categoryId = :categoryId")
    fun getVariationsForCategory(categoryId: Int): Flow<List<ExerciseVariation>>

    @Query("SELECT * FROM exercise_variations WHERE categoryId = :categoryId")
    suspend fun getVariationsForCategorySync(categoryId: Int): List<ExerciseVariation>

    @Query("SELECT * FROM exercise_variations WHERE id = :id")
    suspend fun getVariationById(id: Int): ExerciseVariation?

    @Query("SELECT * FROM exercise_variations")
    fun getAllVariations(): Flow<List<ExerciseVariation>>

    @Query("SELECT * FROM exercise_variations")
    suspend fun getAllVariationsList(): List<ExerciseVariation>

    @Query("DELETE FROM exercise_variations")
    suspend fun clearTable()
}

@Dao
interface UserProgressDao {
    @Insert
    suspend fun insert(progress: UserProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(progressList: List<UserProgress>) // Hinzugefügt für Restore

    @Update
    suspend fun update(progress: UserProgress)

    @Delete
    suspend fun delete(progress: UserProgress)

    @Query("SELECT * FROM user_progress WHERE categoryId = :categoryId")
    fun getProgressForCategory(categoryId: Int): Flow<UserProgress?>

    @Query("SELECT * FROM user_progress")
    fun getAllProgress(): Flow<List<UserProgress>>

    @Query("SELECT * FROM user_progress")
    suspend fun getAllProgressList(): List<UserProgress>

    @Transaction
    @Query("SELECT * FROM user_progress WHERE categoryId = :categoryId")
    suspend fun getProgressForCategorySync(categoryId: Int): UserProgress?

    @Transaction
    @Query("SELECT * FROM user_progress")
    fun getAllProgressWithVariation(): Flow<List<UserProgressWithVariation>>

    @Query("DELETE FROM user_progress")
    suspend fun clearTable()
}

@Dao
interface WorkoutSetDao {
    @Insert
    suspend fun insert(workoutSet: WorkoutSet)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sets: List<WorkoutSet>)

    @Update
    suspend fun update(workoutSet: WorkoutSet)

    @Delete
    suspend fun delete(workoutSet: WorkoutSet)

    // Updated queries to join with ExerciseVariation for category filtering
    @Query("""
        SELECT workout_sets.* FROM workout_sets 
        INNER JOIN exercise_variations ON workout_sets.variationId = exercise_variations.id 
        WHERE exercise_variations.categoryId = :categoryId 
        AND workout_sets.timestamp >= :startTime AND workout_sets.timestamp < :endTime
    """)
    fun getSetsForDay(categoryId: Int, startTime: Long, endTime: Long): Flow<List<WorkoutSet>>

    @Query("SELECT SUM(valueCompleted) FROM workout_sets WHERE timestamp >= :startTime AND timestamp < :endTime")
    fun getTotalRepsForDay(startTime: Long, endTime: Long): Flow<Int>

    @Query("""
        SELECT SUM(workout_sets.valueCompleted) FROM workout_sets 
        INNER JOIN exercise_variations ON workout_sets.variationId = exercise_variations.id 
        WHERE exercise_variations.categoryId = :categoryId 
        AND workout_sets.timestamp >= :startTime AND workout_sets.timestamp < :endTime
    """)
    fun getTotalRepsForCategoryOnDay(categoryId: Int, startTime: Long, endTime: Long): Flow<Int>

    @Query("SELECT SUM(valueCompleted) FROM workout_sets WHERE timestamp >= :startTime AND timestamp <= :endTime")
    fun getTotalRepsForWeek(startTime: Long, endTime: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM workout_sets WHERE timestamp >= :startTime AND timestamp < :endTime")
    fun countSetsBetween(startTime: Long, endTime: Long): Flow<Int>

    @Query("""
        SELECT 
            CAST(strftime('%s', date(timestamp / 1000, 'unixepoch', 'localtime')) AS INTEGER) * 1000 as day,
            COUNT(*) as count
        FROM workout_sets
        WHERE timestamp >= :startTime AND timestamp < :endTime
        GROUP BY day
        ORDER BY day ASC
    """)
    fun getDailySetCounts(startTime: Long, endTime: Long): Flow<List<DailySetCount>>

    @Query("SELECT * FROM workout_sets")
    fun getAllSets(): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets")
    suspend fun getAllSetsList(): List<WorkoutSet>

    @Query("""
        SELECT workout_sets.* FROM workout_sets 
        INNER JOIN exercise_variations ON workout_sets.variationId = exercise_variations.id 
        WHERE exercise_variations.categoryId = :categoryId 
        ORDER BY workout_sets.timestamp DESC
    """)
    fun getSetsForCategory(categoryId: Int): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets WHERE timestamp BETWEEN :startTime AND :endTime")
    fun getSetsForPeriod(startTime: Long, endTime: Long): Flow<List<WorkoutSet>>

    // Aggregation Queries for Statistics
    @Query("""
        SELECT 
            CAST(strftime('%s', date(timestamp / 1000, 'unixepoch', 'localtime')) AS INTEGER) * 1000 as day,
            SUM(valueCompleted * COALESCE(weightUsed, 1)) as total_volume
        FROM workout_sets
        INNER JOIN exercise_variations ON workout_sets.variationId = exercise_variations.id
        WHERE exercise_variations.categoryId = :categoryId
        GROUP BY day
        ORDER BY day ASC
    """)
    fun getDailyVolumeForCategory(categoryId: Int): Flow<List<DailyVolume>>

    @Query("""
        SELECT MAX(weightUsed) 
        FROM workout_sets 
        INNER JOIN exercise_variations ON workout_sets.variationId = exercise_variations.id
        WHERE exercise_variations.categoryId = :categoryId
    """)
    fun getMaxWeightForCategory(categoryId: Int): Flow<Float?>

    @Query("DELETE FROM workout_sets")
    suspend fun clearTable()
}

@Dao
interface DailyLogDao {
    @Insert
    suspend fun insert(dailyLog: DailyLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<DailyLog>)

    @Query("SELECT * FROM daily_logs WHERE date >= :startDate AND date <= :endDate")
    fun getLogsForPeriod(startDate: Long, endDate: Long): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    fun getLogForDate(date: Long): Flow<DailyLog?>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    suspend fun getLogForDateSync(date: Long): DailyLog?

    @Query("SELECT * FROM daily_logs")
    fun getAllLogs(): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs")
    suspend fun getAllLogsList(): List<DailyLog>

    @Query("DELETE FROM daily_logs")
    suspend fun clearTable()
}

@Dao
interface GeneralActivityTypeDao {
    @Insert
    suspend fun insert(activityType: GeneralActivityType): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(types: List<GeneralActivityType>)

    @Delete
    suspend fun delete(activityType: GeneralActivityType)

    @Query("SELECT * FROM general_activity_types ORDER BY name ASC")
    fun getAllTypes(): Flow<List<GeneralActivityType>>

    @Query("SELECT * FROM general_activity_types")
    suspend fun getAllTypesList(): List<GeneralActivityType>

    @Query("DELETE FROM general_activity_types")
    suspend fun clearTable()
}

@Dao
interface GeneralActivityLogDao {
    @Insert
    suspend fun insert(log: GeneralActivityLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<GeneralActivityLog>)

    @Query("DELETE FROM general_activity_logs WHERE activityTypeId = :typeId AND date = :date")
    suspend fun deleteLog(typeId: Int, date: Long)

    @Query("SELECT * FROM general_activity_logs WHERE date = :date")
    fun getLogsForDay(date: Long): Flow<List<GeneralActivityLog>>

    @Query("SELECT * FROM general_activity_logs WHERE date BETWEEN :startDate AND :endDate")
    fun getLogsForPeriod(startDate: Long, endDate: Long): Flow<List<GeneralActivityLog>>

    @Query("SELECT * FROM general_activity_logs")
    suspend fun getAllLogsList(): List<GeneralActivityLog>

    @Query("DELETE FROM general_activity_logs")
    suspend fun clearTable()
}