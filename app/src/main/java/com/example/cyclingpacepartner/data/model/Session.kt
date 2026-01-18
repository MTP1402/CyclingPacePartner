package com.example.cyclingpacepartner.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null,
    val distanceMeters: Float = 0f,
    val elapsedTimeMillis: Long = 0,
    val averageSpeedMps: Float = 0f,
    val maxSpeedMps: Float = 0f,
    val paceMode: PaceMode = PaceMode.NONE,
    val targetSpeedMps: Float? = null,
    val targetDistanceMeters: Float? = null,
    val targetTimeMillis: Long? = null,
    val isCompleted: Boolean = false
) {
    val averageSpeedMph: Float
        get() = averageSpeedMps * 2.23694f

    val averageSpeedKmh: Float
        get() = averageSpeedMps * 3.6f

    val distanceMiles: Float
        get() = distanceMeters / 1609.34f

    val distanceKm: Float
        get() = distanceMeters / 1000f
}
