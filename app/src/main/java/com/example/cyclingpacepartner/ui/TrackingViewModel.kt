package com.example.cyclingpacepartner.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.TrackingState
import com.example.cyclingpacepartner.data.model.UnitSystem
import com.example.cyclingpacepartner.data.model.UserPreferences
import com.example.cyclingpacepartner.data.repository.UserPreferencesRepository
import com.example.cyclingpacepartner.service.TrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrackingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private var trackingService: TrackingService? = null
    private var serviceBound = false

    private val _trackingState = MutableStateFlow(TrackingState())
    val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    val userPreferences: StateFlow<UserPreferences> = userPreferencesRepository.userPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as TrackingService.LocalBinder
            trackingService = localBinder.getService()
            serviceBound = true

            viewModelScope.launch {
                trackingService?.trackingState?.collect { state ->
                    _trackingState.value = state
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            trackingService = null
            serviceBound = false
        }
    }

    init {
        bindService()
    }

    private fun bindService() {
        val intent = Intent(context, TrackingService::class.java)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun startTracking(
        paceMode: PaceMode = PaceMode.NONE,
        targetSpeedMph: Float? = null,
        targetDistanceMiles: Float? = null,
        targetTimeMinutes: Int? = null
    ) {
        val intent = Intent(context, TrackingService::class.java).apply {
            action = TrackingService.ACTION_START
        }
        context.startForegroundService(intent)

        // Convert to metric for internal use
        val targetSpeedMps = targetSpeedMph?.let { it / 2.23694f }
        val targetDistanceMeters = targetDistanceMiles?.let { it * 1609.34f }
        val targetTimeMillis = targetTimeMinutes?.let { it * 60 * 1000L }

        trackingService?.startTracking(paceMode, targetSpeedMps, targetDistanceMeters, targetTimeMillis)
    }

    fun pauseTracking() {
        trackingService?.pauseTracking()
    }

    fun resumeTracking() {
        trackingService?.resumeTracking()
    }

    fun stopTracking() {
        trackingService?.stopTracking()
    }

    fun updateUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            userPreferencesRepository.updateUnitSystem(unitSystem)
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (serviceBound) {
            context.unbindService(serviceConnection)
            serviceBound = false
        }
    }
}
