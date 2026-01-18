package com.example.cyclingpacepartner.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.cyclingpacepartner.MainActivity
import com.example.cyclingpacepartner.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_ID = "tracking_channel"
        const val NOTIFICATION_ID = 1
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.tracking_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows tracking status while recording a ride"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun createTrackingNotification(
        distanceText: String,
        durationText: String,
        speedText: String,
        isPaused: Boolean
    ): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (isPaused) {
            context.getString(R.string.tracking_paused)
        } else {
            "$speedText • $distanceText • $durationText"
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.tracking_active))
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun updateNotification(
        distanceText: String,
        durationText: String,
        speedText: String,
        isPaused: Boolean
    ) {
        val notification = createTrackingNotification(distanceText, durationText, speedText, isPaused)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
