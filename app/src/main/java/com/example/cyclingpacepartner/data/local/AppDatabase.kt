package com.example.cyclingpacepartner.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.cyclingpacepartner.data.model.LocationPoint
import com.example.cyclingpacepartner.data.model.Session

@Database(
    entities = [Session::class, LocationPoint::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun sessionDao(): SessionDao
    abstract fun locationPointDao(): LocationPointDao

    companion object {
        const val DATABASE_NAME = "cycling_pace_partner_db"
    }
}
