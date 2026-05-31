package com.shape.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shape.MainActivity
import com.shape.R
import com.shape.data.KEY_COUNT
import com.shape.data.KEY_DATE
import com.shape.data.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = runBlocking { context.dataStore.data.first() }
        val storedDate = prefs[KEY_DATE] ?: ""
        val today = LocalDate.now().toString()
        val count = if (storedDate == today) prefs[KEY_COUNT] ?: 0 else 0

        if (count < GOAL) {
            postNotification(context)
        }

        NotificationScheduler.schedule(context)
    }

    private fun postNotification(context: Context) {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Shape")
            .setContentText("Don't forget your exercises today!")
            .setContentIntent(tapPendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "shape_reminders"
        const val NOTIFICATION_ID = 100
        private const val GOAL = 5
    }
}
