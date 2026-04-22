package com.voicenote.auto.data.local.db

import androidx.room.TypeConverter
import java.util.Date

/**
 * Room type converters for complex types.
 */
class Converters {

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? = value?.let { Date(it) }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? = date?.time

    @TypeConverter
    fun fromStringList(value: String?): List<String> {
        if (value.isNullOrEmpty()) return emptyList()
        return value.split("||")
    }

    @TypeConverter
    fun toStringList(list: List<String>?): String? {
        return list?.joinToString("||")
    }
}
