package com.example.cyclingpacepartner.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.UnitSystem
import com.example.cyclingpacepartner.data.model.UserPreferences
import com.example.cyclingpacepartner.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userPreferencesRepository.userPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    fun updateUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            userPreferencesRepository.updateUnitSystem(unitSystem)
        }
    }

    fun updateAutoPause(enabled: Boolean, thresholdMph: Float? = null) {
        viewModelScope.launch {
            userPreferencesRepository.updateAutoPause(enabled, thresholdMph)
        }
    }

    fun updateDefaultPaceMode(paceMode: PaceMode) {
        viewModelScope.launch {
            userPreferencesRepository.updateDefaultPaceSettings(paceMode = paceMode)
        }
    }

    fun updateTargetSpeed(speedMph: Float) {
        viewModelScope.launch {
            userPreferencesRepository.updateDefaultPaceSettings(targetSpeedMph = speedMph)
        }
    }

    fun updateTargetDistance(distanceMiles: Float) {
        viewModelScope.launch {
            userPreferencesRepository.updateDefaultPaceSettings(targetDistanceMiles = distanceMiles)
        }
    }

    fun updateTargetTime(timeMinutes: Int) {
        viewModelScope.launch {
            userPreferencesRepository.updateDefaultPaceSettings(targetTimeMinutes = timeMinutes)
        }
    }

    fun updateSpeedBuffer(seconds: Int) {
        viewModelScope.launch {
            userPreferencesRepository.updateSpeedBuffer(seconds)
        }
    }
}
