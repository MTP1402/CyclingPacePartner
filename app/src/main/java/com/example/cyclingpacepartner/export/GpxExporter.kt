package com.example.cyclingpacepartner.export

import com.example.cyclingpacepartner.data.model.LocationPoint
import com.example.cyclingpacepartner.data.model.Session
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GpxExporter @Inject constructor() {

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun export(session: Session, points: List<LocationPoint>, outputFile: File) {
        FileWriter(outputFile).use { writer ->
            writer.write(buildGpxContent(session, points))
        }
    }

    private fun buildGpxContent(session: Session, points: List<LocationPoint>): String {
        val sb = StringBuilder()

        // GPX Header
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<gpx version="1.1" creator="Cycling Pace Partner"""")
        sb.appendLine("""  xmlns="http://www.topografix.com/GPX/1/1"""")
        sb.appendLine("""  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"""")
        sb.appendLine("""  xsi:schemaLocation="http://www.topografix.com/GPX/1/1 http://www.topografix.com/GPX/1/1/gpx.xsd">""")

        // Metadata
        sb.appendLine("  <metadata>")
        sb.appendLine("    <name>Cycling Ride ${formatDateForName(session.startTimeMillis)}</name>")
        sb.appendLine("    <time>${isoDateFormat.format(Date(session.startTimeMillis))}</time>")
        sb.appendLine("  </metadata>")

        // Track
        sb.appendLine("  <trk>")
        sb.appendLine("    <name>Ride</name>")
        sb.appendLine("    <type>cycling</type>")

        // Track segment
        sb.appendLine("    <trkseg>")

        for (point in points) {
            sb.append("      <trkpt lat=\"${point.latitude}\" lon=\"${point.longitude}\">")

            point.altitude?.let { alt ->
                sb.append("<ele>${String.format(Locale.US, "%.1f", alt)}</ele>")
            }

            sb.append("<time>${isoDateFormat.format(Date(point.timestampMillis))}</time>")

            // Extensions for speed
            sb.append("<extensions>")
            sb.append("<speed>${String.format(Locale.US, "%.2f", point.speedMps)}</speed>")
            sb.append("</extensions>")

            sb.appendLine("</trkpt>")
        }

        sb.appendLine("    </trkseg>")
        sb.appendLine("  </trk>")
        sb.appendLine("</gpx>")

        return sb.toString()
    }

    private fun formatDateForName(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formatter.format(Date(millis))
    }
}
