package com.example.repcount.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "general_activity_logs",
    foreignKeys = [
        ForeignKey(
            entity = GeneralActivityType::class,
            parentColumns = ["id"],
            childColumns = ["activityTypeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    // One entry per type and day, also speeds up lookups by day
    indices = [Index(value = ["activityTypeId", "date"], unique = true)]
)
data class GeneralActivityLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val activityTypeId: Int,
    val date: Long // start of the day
)