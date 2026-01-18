package com.example.cyclingpacepartner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cyclingpacepartner.data.model.LocationPoint
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationPointDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(point: LocationPoint): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(points: List<LocationPoint>)

    @Query("SELECT * FROM location_points WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    suspend fun getBySessionId(sessionId: Long): List<LocationPoint>

    @Query("SELECT * FROM location_points WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    fun observeBySessionId(sessionId: Long): Flow<List<LocationPoint>>

    @Query("SELECT * FROM location_points WHERE sessionId = :sessionId ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLastPoint(sessionId: Long): LocationPoint?

    @Query("SELECT COUNT(*) FROM location_points WHERE sessionId = :sessionId")
    suspend fun getPointCount(sessionId: Long): Int

    @Query("DELETE FROM location_points WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: Long)
}
