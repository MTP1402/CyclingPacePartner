package com.example.cyclingpacepartner.data.repository

import com.example.cyclingpacepartner.data.local.LocationPointDao
import com.example.cyclingpacepartner.data.local.SessionDao
import com.example.cyclingpacepartner.data.model.LocationPoint
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.Session
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val locationPointDao: LocationPointDao
) {
    val allSessions: Flow<List<Session>> = sessionDao.observeAll()
    val completedSessions: Flow<List<Session>> = sessionDao.observeCompleted()

    suspend fun createSession(
        paceMode: PaceMode = PaceMode.NONE,
        targetSpeedMps: Float? = null,
        targetDistanceMeters: Float? = null,
        targetTimeMillis: Long? = null
    ): Long {
        val session = Session(
            startTimeMillis = System.currentTimeMillis(),
            paceMode = paceMode,
            targetSpeedMps = targetSpeedMps,
            targetDistanceMeters = targetDistanceMeters,
            targetTimeMillis = targetTimeMillis
        )
        return sessionDao.insert(session)
    }

    suspend fun getSession(id: Long): Session? = sessionDao.getById(id)

    fun observeSession(id: Long): Flow<Session?> = sessionDao.observeById(id)

    suspend fun getActiveSession(): Session? = sessionDao.getActiveSession()

    suspend fun updateSession(session: Session) {
        sessionDao.update(session)
    }

    suspend fun completeSession(
        sessionId: Long,
        distanceMeters: Float,
        elapsedTimeMillis: Long,
        averageSpeedMps: Float,
        maxSpeedMps: Float
    ) {
        sessionDao.getById(sessionId)?.let { session ->
            sessionDao.update(
                session.copy(
                    endTimeMillis = System.currentTimeMillis(),
                    distanceMeters = distanceMeters,
                    elapsedTimeMillis = elapsedTimeMillis,
                    averageSpeedMps = averageSpeedMps,
                    maxSpeedMps = maxSpeedMps,
                    isCompleted = true
                )
            )
        }
    }

    suspend fun deleteSession(sessionId: Long) {
        sessionDao.deleteById(sessionId)
    }

    suspend fun addLocationPoint(
        sessionId: Long,
        latitude: Double,
        longitude: Double,
        altitude: Double?,
        speedMps: Float,
        accuracy: Float,
        timestampMillis: Long
    ): Long {
        val point = LocationPoint(
            sessionId = sessionId,
            latitude = latitude,
            longitude = longitude,
            altitude = altitude,
            speedMps = speedMps,
            accuracy = accuracy,
            timestampMillis = timestampMillis
        )
        return locationPointDao.insert(point)
    }

    suspend fun getLocationPoints(sessionId: Long): List<LocationPoint> =
        locationPointDao.getBySessionId(sessionId)

    fun observeLocationPoints(sessionId: Long): Flow<List<LocationPoint>> =
        locationPointDao.observeBySessionId(sessionId)

    suspend fun getLastLocationPoint(sessionId: Long): LocationPoint? =
        locationPointDao.getLastPoint(sessionId)
}
