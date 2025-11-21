package com.example.repcount.data

import androidx.room.ColumnInfo

data class DailyVolume(
    @ColumnInfo(name = "day") val date: Long,
    @ColumnInfo(name = "total_volume") val volume: Float
)
