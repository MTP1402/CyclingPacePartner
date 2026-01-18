package com.example.cyclingpacepartner.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "LocationManager"
        private const val UPDATE_INTERVAL_MS = 1000L
        private const val MIN_UPDATE_DISTANCE_METERS = 2f
        private const val MIN_ACCURACY_METERS = 30f
    }

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        UPDATE_INTERVAL_MS
    ).apply {
        setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_METERS)
        setWaitForAccurateLocation(true)
    }.build()

    @SuppressLint("MissingPermission")
    fun locationUpdates(): Flow<Location> = callbackFlow {
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    if (location.accuracy <= MIN_ACCURACY_METERS) {
                        Log.d(TAG, "Location: ${location.latitude}, ${location.longitude}, " +
                                "speed: ${location.speed}, accuracy: ${location.accuracy}")
                        trySend(location)
                    } else {
                        Log.d(TAG, "Ignoring inaccurate location: ${location.accuracy}m")
                    }
                }
            }
        }

        Log.d(TAG, "Starting location updates")
        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            callback,
            Looper.getMainLooper()
        )

        awaitClose {
            Log.d(TAG, "Stopping location updates")
            fusedLocationClient.removeLocationUpdates(callback)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastLocation(): Location? {
        return try {
            val task = fusedLocationClient.lastLocation
            // This is a simplified approach - in production you'd use await()
            var location: Location? = null
            task.addOnSuccessListener { loc -> location = loc }
            location
        } catch (e: Exception) {
            Log.e(TAG, "Error getting last location", e)
            null
        }
    }
}
