package com.example.cyclingpacepartner.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.UnitSystem
import com.example.cyclingpacepartner.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val AUTO_PAUSE_ENABLED = booleanPreferencesKey("auto_pause_enabled")
        val AUTO_PAUSE_THRESHOLD_MPH = floatPreferencesKey("auto_pause_threshold_mph")
        val DEFAULT_PACE_MODE = stringPreferencesKey("default_pace_mode")
        val DEFAULT_TARGET_SPEED_MPH = floatPreferencesKey("default_target_speed_mph")
        val DEFAULT_TARGET_DISTANCE_MILES = floatPreferencesKey("default_target_distance_miles")
        val DEFAULT_TARGET_TIME_MINUTES = intPreferencesKey("default_target_time_minutes")
        val SPEED_BUFFER_SECONDS = intPreferencesKey("speed_buffer_seconds")
    }

    val userPreferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            unitSystem = prefs[Keys.UNIT_SYSTEM]?.let { UnitSystem.valueOf(it) }
                ?: UnitSystem.IMPERIAL,
            autoPauseEnabled = prefs[Keys.AUTO_PAUSE_ENABLED] ?: true,
            autoPauseThresholdMph = prefs[Keys.AUTO_PAUSE_THRESHOLD_MPH] ?: 3.0f,
            defaultPaceMode = prefs[Keys.DEFAULT_PACE_MODE]?.let { PaceMode.valueOf(it) }
                ?: PaceMode.NONE,
            defaultTargetSpeedMph = prefs[Keys.DEFAULT_TARGET_SPEED_MPH] ?: 15.0f,
            defaultTargetDistanceMiles = prefs[Keys.DEFAULT_TARGET_DISTANCE_MILES] ?: 10.0f,
            defaultTargetTimeMinutes = prefs[Keys.DEFAULT_TARGET_TIME_MINUTES] ?: 45,
            speedBufferSeconds = prefs[Keys.SPEED_BUFFER_SECONDS] ?: 3
        )
    }

    suspend fun updateUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { prefs ->
            prefs[Keys.UNIT_SYSTEM] = unitSystem.name
        }
    }

    suspend fun updateAutoPause(enabled: Boolean, thresholdMph: Float? = null) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_PAUSE_ENABLED] = enabled
            thresholdMph?.let { prefs[Keys.AUTO_PAUSE_THRESHOLD_MPH] = it }
        }
    }

    suspend fun updateDefaultPaceSettings(
        paceMode: PaceMode? = null,
        targetSpeedMph: Float? = null,
        targetDistanceMiles: Float? = null,
        targetTimeMinutes: Int? = null
    ) {
        dataStore.edit { prefs ->
            paceMode?.let { prefs[Keys.DEFAULT_PACE_MODE] = it.name }
            targetSpeedMph?.let { prefs[Keys.DEFAULT_TARGET_SPEED_MPH] = it }
            targetDistanceMiles?.let { prefs[Keys.DEFAULT_TARGET_DISTANCE_MILES] = it }
            targetTimeMinutes?.let { prefs[Keys.DEFAULT_TARGET_TIME_MINUTES] = it }
        }
    }

    suspend fun updateSpeedBuffer(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.SPEED_BUFFER_SECONDS] = seconds
        }
    }
}
