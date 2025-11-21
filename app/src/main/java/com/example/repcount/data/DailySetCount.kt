package com.example.repcount.data

import androidx.room.ColumnInfo

data class DailySetCount(
    @ColumnInfo(name = "day") val date: Long,
    @ColumnInfo(name = "count") val count: Int
)
