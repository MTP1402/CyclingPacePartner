package com.example.cyclingpacepartner.data.local

import androidx.room.TypeConverter
import com.example.cyclingpacepartner.data.model.PaceMode

class Converters {

    @TypeConverter
    fun fromPaceMode(value: PaceMode): String {
        return value.name
    }

    @TypeConverter
    fun toPaceMode(value: String): PaceMode {
        return PaceMode.valueOf(value)
    }
}
