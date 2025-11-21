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
    
    val repetitionRateInDays: Int = 1, // 0 = einmalig, 1 = täglich, 2+ = alle X Tage
    val scheduleAnchorDate: Long = 0L,  // Start-Timestamp des Erstellungstages
    // NEU: Zeitstempel (Start des Tages), ab dem die Aktivität nicht mehr angezeigt wird. Null = aktiv.
    val deactivationDate: Long? = null,
    // NEU: Bitmaske für Wochentage (1=Mo, 2=Di, 4=Mi, 8=Do, 16=Fr, 32=Sa, 64=So). Null = Intervall-basiert.
    val scheduledDayMask: Int? = null
    // Entfernt: val isActive: Boolean = true
)