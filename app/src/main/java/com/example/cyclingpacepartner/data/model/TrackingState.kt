package com.example.cyclingpacepartner.data.model

data class TrackingState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val sessionId: Long? = null,
    val distanceMeters: Float = 0f,
    val elapsedTimeMillis: Long = 0L,
    val currentSpeedMps: Float = 0f,
    val averageSpeedMps: Float = 0f,
    val maxSpeedMps: Float = 0f,
    val currentLatitude: Double? = null,
    val currentLongitude: Double? = null,
    val gpsAccuracy: Float = 0f,
    val paceStatus: PaceStatus = PaceStatus.OnPace(0f)
) {
    val isGpsGood: Boolean
        get() = gpsAccuracy in 0f..20f

    val currentSpeedMph: Float
        get() = currentSpeedMps * 2.23694f

    val currentSpeedKmh: Float
        get() = currentSpeedMps * 3.6f

    val averageSpeedMph: Float
        get() = averageSpeedMps * 2.23694f

    val averageSpeedKmh: Float
        get() = averageSpeedMps * 3.6f

    val distanceMiles: Float
        get() = distanceMeters / 1609.34f

    val distanceKm: Float
        get() = distanceMeters / 1000f
}

sealed class PaceStatus {
    data class Ahead(val differenceMeters: Float) : PaceStatus()
    data class Behind(val differenceMeters: Float) : PaceStatus()
    data class OnPace(val toleranceMeters: Float) : PaceStatus()
}
