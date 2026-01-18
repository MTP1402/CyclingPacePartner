# Cycling Pace Partner

An Android app for cyclists to track rides with real-time GPS metrics and maintain target paces.

## Features

- **Real-time Tracking** - GPS-based speed, distance, and duration tracking
- **4 Pace Modes**
  - No Target - free tracking
  - Fixed Speed - maintain a target speed (e.g., 15 mph)
  - Time + Distance - complete a distance within a target time
  - Match Average - maintain your current session average
- **Live Pace Feedback** - visual indicators showing "Ahead", "Behind", or "On Pace"
- **Auto-Pause** - automatically pauses when stopped, resumes when moving
- **Ride History** - view and manage past sessions with full statistics
- **Data Export** - export rides as GPX or CSV files
- **Unit Support** - Imperial (mph/miles) or Metric (km/h/km)

## Tech Stack

- Kotlin
- Jetpack Compose (Material 3)
- MVVM Architecture
- Hilt (Dependency Injection)
- Room (Local Database)
- DataStore (Preferences)
- Google Play Services Location

## Requirements

- Android 8.0 (API 26) or higher
- GPS/Location services

## Building

```bash
./gradlew assembleDebug
```

The APK will be at `app/build/outputs/apk/debug/app-debug.apk`

## License

MIT
