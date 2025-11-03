package com.example.repcount.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "general_activity_types")
data class GeneralActivityType(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    // Optional, für spätere UI-Verbesserungen
    // val iconName: String? = null
)