package com.example.cyclingpacepartner.service

import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.Binder
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.PaceStatus
import com.example.cyclingpacepartner.data.model.TrackingState
import com.example.cyclingpacepartner.data.model.UserPreferences
import com.example.cyclingpacepartner.data.repository.SessionRepository
import com.example.cyclingpacepartner.data.repository.UserPreferencesRepository
import com.example.cyclingpacepartner.location.LocationManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TrackingService : Service() {

    companion object {
        private const val TAG = "TrackingService"
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
    }

    @Inject lateinit var locationManager: LocationManager
    @Inject lateinit var sessionRepository: SessionRepository
    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var locationJob: Job? = null
    private var timerJob: Job? = null

    private val _trackingState = MutableStateFlow(TrackingState())
    val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    private var lastLocation: Location? = null
    private var sessionStartTimeRealtime: Long = 0L
    private var pausedDurationMillis: Long = 0L
    private var pauseStartTimeRealtime: Long = 0L
    private var totalDistanceMeters: Float = 0f
    private var maxSpeedMps: Float = 0f
    private var speedReadings = mutableListOf<Float>()
    private var userPreferences: UserPreferences = UserPreferences()

    // Speed buffer for smoothing (timestamp to speed)
    private val speedBuffer = mutableListOf<Pair<Long, Float>>()

    // Pace tracking
    private var paceMode: PaceMode = PaceMode.NONE
    private var targetSpeedMps: Float? = null
    private var targetDistanceMeters: Float? = null
    private var targetTimeMillis: Long? = null

    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): TrackingService = this@TrackingService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        serviceScope.launch {
            userPreferencesRepository.userPreferences.collect { prefs ->
                userPreferences = prefs
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_PAUSE -> pauseTracking()
            ACTION_RESUME -> resumeTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY
    }

    fun startTracking(
        paceMode: PaceMode = PaceMode.NONE,
        targetSpeedMps: Float? = null,
        targetDistanceMeters: Float? = null,
        targetTimeMillis: Long? = null
    ) {
        if (_trackingState.value.isTracking) return

        Log.d(TAG, "Starting tracking with paceMode: $paceMode")

        this.paceMode = paceMode
        this.targetSpeedMps = targetSpeedMps
        this.targetDistanceMeters = targetDistanceMeters
        this.targetTimeMillis = targetTimeMillis

        serviceScope.launch {
            val sessionId = sessionRepository.createSession(
                paceMode = paceMode,
                targetSpeedMps = targetSpeedMps,
                targetDistanceMeters = targetDistanceMeters,
                targetTimeMillis = targetTimeMillis
            )

            sessionStartTimeRealtime = SystemClock.elapsedRealtime()
            pausedDurationMillis = 0L
            totalDistanceMeters = 0f
            maxSpeedMps = 0f
            speedReadings.clear()
            speedBuffer.clear()
            lastLocation = null

            _trackingState.value = TrackingState(
                isTracking = true,
                sessionId = sessionId
            )

            startForeground(
                NotificationHelper.NOTIFICATION_ID,
                notificationHelper.createTrackingNotification("0.0 mi", "00:00", "0.0 mph", false)
            )

            startLocationUpdates()
            startTimer()
        }
    }

    private fun startLocationUpdates() {
        locationJob?.cancel()
        locationJob = serviceScope.launch {
            locationManager.locationUpdates().collect { location ->
                processLocation(location)
            }
        }
    }

    private suspend fun processLocation(location: Location) {
        val currentState = _trackingState.value
        if (!currentState.isTracking || currentState.isPaused) return

        val speedMps = if (location.hasSpeed()) location.speed else 0f
        val speedMph = speedMps * 2.23694f

        // Auto-pause check
        if (userPreferences.autoPauseEnabled && speedMph < userPreferences.autoPauseThresholdMph) {
            if (!currentState.isPaused) {
                autoPause()
            }
            return
        } else if (currentState.isPaused) {
            autoResume()
        }

        // Calculate distance
        lastLocation?.let { last ->
            val distance = last.distanceTo(location)
            if (distance > 0 && distance < 100) { // Sanity check: max 100m between updates
                totalDistanceMeters += distance
            }
        }
        lastLocation = location

        // Track max speed
        if (speedMps > maxSpeedMps) {
            maxSpeedMps = speedMps
        }

        // Track speed readings for average
        if (speedMps > 0) {
            speedReadings.add(speedMps)
        }
        val averageSpeedMps = if (speedReadings.isNotEmpty()) {
            speedReadings.average().toFloat()
        } else 0f

        // Calculate buffered speed
        val bufferedSpeedMps = calculateBufferedSpeed(speedMps)

        // Calculate pace status
        val paceStatus = calculatePaceStatus(
            currentSpeedMps = bufferedSpeedMps,
            averageSpeedMps = averageSpeedMps,
            distanceMeters = totalDistanceMeters,
            elapsedTimeMillis = currentState.elapsedTimeMillis
        )

        // Calculate time and distance ahead/behind
        val timeAheadBehind = calculateTimeAheadBehind(
            distanceMeters = totalDistanceMeters,
            elapsedTimeMillis = currentState.elapsedTimeMillis
        )
        val distanceAheadBehind = calculateDistanceAheadBehind(
            distanceMeters = totalDistanceMeters,
            elapsedTimeMillis = currentState.elapsedTimeMillis
        )

        // Save location point
        currentState.sessionId?.let { sessionId ->
            sessionRepository.addLocationPoint(
                sessionId = sessionId,
                latitude = location.latitude,
                longitude = location.longitude,
                altitude = if (location.hasAltitude()) location.altitude else null,
                speedMps = speedMps,
                accuracy = location.accuracy,
                timestampMillis = System.currentTimeMillis()
            )
        }

        // Update state
        _trackingState.value = currentState.copy(
            currentSpeedMps = speedMps,
            bufferedSpeedMps = bufferedSpeedMps,
            averageSpeedMps = averageSpeedMps,
            maxSpeedMps = maxSpeedMps,
            distanceMeters = totalDistanceMeters,
            currentLatitude = location.latitude,
            currentLongitude = location.longitude,
            gpsAccuracy = location.accuracy,
            paceStatus = paceStatus,
            targetSpeedMps = targetSpeedMps,
            targetDistanceMeters = targetDistanceMeters,
            targetTimeMillis = targetTimeMillis,
            timeAheadBehindSeconds = timeAheadBehind,
            distanceAheadBehindMeters = distanceAheadBehind,
            paceMode = paceMode
        )

        updateNotification()
    }

    private fun calculatePaceStatus(
        currentSpeedMps: Float,
        averageSpeedMps: Float,
        distanceMeters: Float,
        elapsedTimeMillis: Long
    ): PaceStatus {
        return when (paceMode) {
            PaceMode.NONE -> PaceStatus.OnPace(0f)

            PaceMode.FIXED_SPEED -> {
                targetSpeedMps?.let { target ->
                    val diff = currentSpeedMps - target
                    when {
                        diff > 0.5f -> PaceStatus.Ahead(diff)
                        diff < -0.5f -> PaceStatus.Behind(-diff)
                        else -> PaceStatus.OnPace(0.5f)
                    }
                } ?: PaceStatus.OnPace(0f)
            }

            PaceMode.TIME_DISTANCE -> {
                val targetDist = targetDistanceMeters ?: return PaceStatus.OnPace(0f)
                val targetTime = targetTimeMillis ?: return PaceStatus.OnPace(0f)
                if (elapsedTimeMillis == 0L) return PaceStatus.OnPace(0f)

                val expectedDistance = (elapsedTimeMillis.toFloat() / targetTime) * targetDist
                val diff = distanceMeters - expectedDistance
                when {
                    diff > 50f -> PaceStatus.Ahead(diff)
                    diff < -50f -> PaceStatus.Behind(-diff)
                    else -> PaceStatus.OnPace(50f)
                }
            }

            PaceMode.CURRENT_AVERAGE -> {
                if (averageSpeedMps == 0f) return PaceStatus.OnPace(0f)
                val diff = currentSpeedMps - averageSpeedMps
                when {
                    diff > 0.5f -> PaceStatus.Ahead(diff)
                    diff < -0.5f -> PaceStatus.Behind(-diff)
                    else -> PaceStatus.OnPace(0.5f)
                }
            }
        }
    }

    private fun calculateBufferedSpeed(currentSpeedMps: Float): Float {
        val now = System.currentTimeMillis()
        val bufferWindowMs = userPreferences.speedBufferSeconds * 1000L

        // Add current reading to buffer
        speedBuffer.add(Pair(now, currentSpeedMps))

        // Remove old readings outside the buffer window
        speedBuffer.removeAll { (timestamp, _) -> now - timestamp > bufferWindowMs }

        // Calculate average of buffered readings
        return if (speedBuffer.isNotEmpty()) {
            speedBuffer.map { it.second }.average().toFloat()
        } else {
            currentSpeedMps
        }
    }

    private fun calculateTimeAheadBehind(
        distanceMeters: Float,
        elapsedTimeMillis: Long
    ): Float {
        return when (paceMode) {
            PaceMode.NONE -> 0f

            PaceMode.FIXED_SPEED -> {
                // Time ahead/behind based on target speed
                val target = targetSpeedMps ?: return 0f
                if (target == 0f) return 0f
                // Expected time to cover current distance at target speed
                val expectedTimeSeconds = distanceMeters / target
                val actualTimeSeconds = elapsedTimeMillis / 1000f
                expectedTimeSeconds - actualTimeSeconds // positive = ahead, negative = behind
            }

            PaceMode.TIME_DISTANCE -> {
                val targetDist = targetDistanceMeters ?: return 0f
                val targetTime = targetTimeMillis ?: return 0f
                if (targetDist == 0f || targetTime == 0L) return 0f
                // Expected distance at current time
                val expectedDistance = (elapsedTimeMillis.toFloat() / targetTime) * targetDist
                // Convert distance difference to time
                val targetSpeedMps = targetDist / (targetTime / 1000f)
                if (targetSpeedMps == 0f) return 0f
                (distanceMeters - expectedDistance) / targetSpeedMps // positive = ahead, negative = behind
            }

            PaceMode.CURRENT_AVERAGE -> 0f // Not applicable for this mode
        }
    }

    private fun calculateDistanceAheadBehind(
        distanceMeters: Float,
        elapsedTimeMillis: Long
    ): Float {
        return when (paceMode) {
            PaceMode.NONE -> 0f

            PaceMode.FIXED_SPEED -> {
                // Distance ahead/behind based on target speed
                val target = targetSpeedMps ?: return 0f
                // Expected distance at current time
                val expectedDistance = target * (elapsedTimeMillis / 1000f)
                distanceMeters - expectedDistance // positive = ahead, negative = behind
            }

            PaceMode.TIME_DISTANCE -> {
                val targetDist = targetDistanceMeters ?: return 0f
                val targetTime = targetTimeMillis ?: return 0f
                if (targetTime == 0L) return 0f
                // Expected distance at current time
                val expectedDistance = (elapsedTimeMillis.toFloat() / targetTime) * targetDist
                distanceMeters - expectedDistance // positive = ahead, negative = behind
            }

            PaceMode.CURRENT_AVERAGE -> 0f // Not applicable for this mode
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                val currentState = _trackingState.value
                if (currentState.isTracking && !currentState.isPaused) {
                    val elapsed = SystemClock.elapsedRealtime() - sessionStartTimeRealtime - pausedDurationMillis
                    _trackingState.value = currentState.copy(elapsedTimeMillis = elapsed)
                    updateNotification()
                }
            }
        }
    }

    private fun autoPause() {
        Log.d(TAG, "Auto-pausing")
        pauseStartTimeRealtime = SystemClock.elapsedRealtime()
        _trackingState.value = _trackingState.value.copy(isPaused = true)
        updateNotification()
    }

    private fun autoResume() {
        Log.d(TAG, "Auto-resuming")
        pausedDurationMillis += SystemClock.elapsedRealtime() - pauseStartTimeRealtime
        _trackingState.value = _trackingState.value.copy(isPaused = false)
        updateNotification()
    }

    fun pauseTracking() {
        if (!_trackingState.value.isTracking || _trackingState.value.isPaused) return
        Log.d(TAG, "Manual pause")
        pauseStartTimeRealtime = SystemClock.elapsedRealtime()
        _trackingState.value = _trackingState.value.copy(isPaused = true)
        updateNotification()
    }

    fun resumeTracking() {
        if (!_trackingState.value.isTracking || !_trackingState.value.isPaused) return
        Log.d(TAG, "Manual resume")
        pausedDurationMillis += SystemClock.elapsedRealtime() - pauseStartTimeRealtime
        _trackingState.value = _trackingState.value.copy(isPaused = false)
        updateNotification()
    }

    fun stopTracking() {
        Log.d(TAG, "Stopping tracking")
        locationJob?.cancel()
        timerJob?.cancel()

        val currentState = _trackingState.value
        currentState.sessionId?.let { sessionId ->
            serviceScope.launch {
                sessionRepository.completeSession(
                    sessionId = sessionId,
                    distanceMeters = totalDistanceMeters,
                    elapsedTimeMillis = currentState.elapsedTimeMillis,
                    averageSpeedMps = currentState.averageSpeedMps,
                    maxSpeedMps = maxSpeedMps
                )
            }
        }

        _trackingState.value = TrackingState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val state = _trackingState.value
        val distanceMiles = state.distanceMeters / 1609.34f
        val distanceText = String.format("%.2f mi", distanceMiles)

        val seconds = (state.elapsedTimeMillis / 1000) % 60
        val minutes = (state.elapsedTimeMillis / 1000 / 60) % 60
        val hours = state.elapsedTimeMillis / 1000 / 3600
        val durationText = if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }

        val speedMph = state.currentSpeedMps * 2.23694f
        val speedText = String.format("%.1f mph", speedMph)

        notificationHelper.updateNotification(distanceText, durationText, speedText, state.isPaused)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
        serviceScope.cancel()
    }
}
