package com.example.repcount.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "daily_logs")
data class DailyLog(
    @PrimaryKey
    val date: Long,
    val readiness: String
)