package com.example.repcount.data

import androidx.room.TypeConverter
import java.util.Date

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    // --- Hinzugefügt ---
    @TypeConverter
    fun fromActivityType(value: String?): ActivityType? {
        return value?.let { ActivityType.valueOf(it) }
    }

    @TypeConverter
    fun activityTypeToString(activityType: ActivityType?): String? {
        return activityType?.name
    }
}
