package com.shape.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shape.data.GOAL
import com.shape.data.KEY_COUNT
import com.shape.data.KEY_DATE
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = NotificationHelpers.readPrefsBlocking(context)
        val storedDate = prefs[KEY_DATE] ?: ""
        val today = LocalDate.now().toString()
        val count = if (storedDate == today) prefs[KEY_COUNT] ?: 0 else 0

        if (count < GOAL) {
            NotificationHelpers.postNotification(
                context = context,
                channelId = CHANNEL_ID,
                notificationId = NOTIFICATION_ID,
                title = "Shape",
                text = "Don't forget your exercises today!",
                tapPendingIntent = NotificationHelpers.tapPendingIntent(context, TAP_REQUEST_CODE)
            )
        }

        NotificationScheduler.schedule(context)
    }

    companion object {
        const val CHANNEL_ID = "shape_reminders"
        const val NOTIFICATION_ID = 100
        private const val TAP_REQUEST_CODE = 0
    }
}
