package com.example.repcount.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "exercise_categories")
data class ExerciseCategory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val activityType: ActivityType = ActivityType.REPETITION,
    // Legacy fields for migration (nullable to allow import of old backups)
    val dailyTargetValue: Int? = null,
    val targetValuePerSet: Int? = null,
    val targetWeight: Float? = null,

    val repetitionRateInDays: Int = 1, // 0 = once, 1 = daily, 2+ = every N days
    val scheduleAnchorDate: Long = 0L, // start of the day the category was created
    // Start of the day from which the activity is hidden. Null means active.
    val deactivationDate: Long? = null,
    // Weekday bitmask (1 = Mon, 2 = Tue, 4 = Wed, 8 = Thu, 16 = Fri, 32 = Sat, 64 = Sun). Null means interval based.
    val scheduledDayMask: Int? = null
)