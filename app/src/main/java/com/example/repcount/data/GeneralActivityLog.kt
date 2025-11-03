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
            onDelete = ForeignKey.CASCADE // Wenn der Typ gelöscht wird, lösche auch die Logs
        )
    ],
    // Index, um schnelles Nachschlagen pro Tag zu ermöglichen und Duplikate zu verhindern
    indices = [Index(value = ["activityTypeId", "date"], unique = true)]
)
data class GeneralActivityLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val activityTypeId: Int,
    val date: Long // Timestamp für den Start des Tages
)