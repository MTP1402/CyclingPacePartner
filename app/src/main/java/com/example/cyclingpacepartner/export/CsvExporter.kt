package com.example.cyclingpacepartner.export

import com.example.cyclingpacepartner.data.model.LocationPoint
import com.example.cyclingpacepartner.data.model.Session
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun export(session: Session, points: List<LocationPoint>, outputFile: File) {
        FileWriter(outputFile).use { writer ->
            // Write session summary header
            writer.appendLine("# Cycling Pace Partner - Ride Export")
            writer.appendLine("# Session ID: ${session.id}")
            writer.appendLine("# Start Time: ${dateFormat.format(Date(session.startTimeMillis))}")
            session.endTimeMillis?.let {
                writer.appendLine("# End Time: ${dateFormat.format(Date(it))}")
            }
            writer.appendLine("# Total Distance (miles): ${String.format("%.2f", session.distanceMiles)}")
            writer.appendLine("# Total Time (seconds): ${session.elapsedTimeMillis / 1000}")
            writer.appendLine("# Average Speed (mph): ${String.format("%.2f", session.averageSpeedMph)}")
            writer.appendLine("# Max Speed (mph): ${String.format("%.2f", session.maxSpeedMps * 2.23694f)}")
            writer.appendLine("#")

            // Write column headers
            writer.appendLine("timestamp,latitude,longitude,altitude_m,speed_mps,speed_mph,accuracy_m")

            // Write data points
            for (point in points) {
                val timestamp = dateFormat.format(Date(point.timestampMillis))
                val altitude = point.altitude?.let { String.format(Locale.US, "%.1f", it) } ?: ""
                val speedMph = point.speedMps * 2.23694f

                writer.appendLine(
                    "$timestamp," +
                    "${String.format(Locale.US, "%.6f", point.latitude)}," +
                    "${String.format(Locale.US, "%.6f", point.longitude)}," +
                    "$altitude," +
                    "${String.format(Locale.US, "%.2f", point.speedMps)}," +
                    "${String.format(Locale.US, "%.2f", speedMph)}," +
                    "${String.format(Locale.US, "%.1f", point.accuracy)}"
                )
            }
        }
    }
}
