package com.example.cyclingpacepartner.data.model

enum class PaceMode {
    NONE,           // No pace target
    FIXED_SPEED,    // Maintain a fixed speed (e.g., 15 mph)
    TIME_DISTANCE,  // Complete distance in target time (e.g., 10 miles in 45 min)
    CURRENT_AVERAGE // Match current session average speed
}
