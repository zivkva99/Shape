package com.shape

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.shape.notification.NotificationScheduler
import com.shape.notification.ReminderReceiver

class ShapeApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        NotificationScheduler.schedule(this)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            ReminderReceiver.CHANNEL_ID,
            "Exercise Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily reminders to complete your exercises"
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
}
