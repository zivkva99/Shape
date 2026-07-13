package com.shape.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.datastore.preferences.core.Preferences
import com.shape.MainActivity
import com.shape.R
import com.shape.data.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

// Shared by ReminderReceiver and WeeklySummaryReceiver — previously each receiver
// re-implemented these identically (code-review finding: reuse/duplication).
internal object NotificationHelpers {

    fun readPrefsBlocking(context: Context): Preferences =
        runBlocking { context.dataStore.data.first() }

    fun tapPendingIntent(context: Context, requestCode: Int, openStats: Boolean = false): PendingIntent {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            if (openStats) putExtra(MainActivity.EXTRA_OPEN_STATS, true)
        }
        return PendingIntent.getActivity(
            context, requestCode, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        text: String,
        tapPendingIntent: PendingIntent
    ) {
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(tapPendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }
}
