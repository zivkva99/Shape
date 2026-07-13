package com.shape.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.shape.data.KEY_COMPLETED_DATES
import com.shape.data.TrainingStats
import java.time.LocalDate

class WeeklySummaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Critical Gap #2 (CEO review): if computing/posting the notification throws,
        // the reschedule must still run — otherwise a single bad read silently kills
        // every future Saturday alarm until the next reboot or app open.
        try {
            postSummary(context)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to compute/post weekly summary", e)
        } finally {
            NotificationScheduler.schedule(context)
        }
    }

    private fun postSummary(context: Context) {
        val prefs = NotificationHelpers.readPrefsBlocking(context)
        val dates = TrainingStats.parseDateSet(prefs[KEY_COMPLETED_DATES]) { entry ->
            Log.w(TAG, "Skipping malformed date entry: $entry")
        }
        val today = LocalDate.now()

        val text = TrainingStats.weeklySummaryText(
            weekCount = TrainingStats.weekCount(dates, today),
            monthCount = TrainingStats.monthCount(dates, today),
            streak = TrainingStats.currentStreak(dates, today),
            isStreakRecord = TrainingStats.isNewStreakRecord(dates, today),
            isMonthRecord = TrainingStats.isNewMonthRecord(dates, today)
        )

        NotificationHelpers.postNotification(
            context = context,
            channelId = ReminderReceiver.CHANNEL_ID,
            notificationId = NOTIFICATION_ID,
            title = "Shape — Weekly Summary",
            text = text,
            tapPendingIntent = NotificationHelpers.tapPendingIntent(context, TAP_REQUEST_CODE, openStats = true)
        )
    }

    companion object {
        private const val TAG = "WeeklySummary"
        const val NOTIFICATION_ID = 101 // distinct from ReminderReceiver.NOTIFICATION_ID — sharing one would clobber it in the tray
        private const val TAP_REQUEST_CODE = 1 // distinct from ReminderReceiver's tap intent (request code 0) — PendingIntent equality ignores extras, so sharing a code would let FLAG_UPDATE_CURRENT overwrite one notification's tap destination with the other's
    }
}
