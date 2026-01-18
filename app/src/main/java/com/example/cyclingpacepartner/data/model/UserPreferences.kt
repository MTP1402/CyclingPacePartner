package com.example.cyclingpacepartner.data.model

data class UserPreferences(
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val autoPauseEnabled: Boolean = true,
    val autoPauseThresholdMph: Float = 3.0f,
    val defaultPaceMode: PaceMode = PaceMode.NONE,
    val defaultTargetSpeedMph: Float = 15.0f,
    val defaultTargetDistanceMiles: Float = 10.0f,
    val defaultTargetTimeMinutes: Int = 45,
    val speedBufferSeconds: Int = 3
) {
    val autoPauseThresholdMps: Float
        get() = autoPauseThresholdMph / 2.23694f

    val defaultTargetSpeedMps: Float
        get() = defaultTargetSpeedMph / 2.23694f

    val defaultTargetDistanceMeters: Float
        get() = defaultTargetDistanceMiles * 1609.34f

    val defaultTargetTimeMillis: Long
        get() = defaultTargetTimeMinutes * 60 * 1000L
}
