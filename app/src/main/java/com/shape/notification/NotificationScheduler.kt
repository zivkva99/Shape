package com.shape.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDateTime
import java.time.ZoneId

object NotificationScheduler {

    private const val REQUEST_CODE_845 = 1
    private const val REQUEST_CODE_1200 = 2

    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setExact(
            AlarmManager.RTC_WAKEUP,
            nextOccurrence(8, 45),
            pendingIntent(context, REQUEST_CODE_845)
        )
        alarmManager.setExact(
            AlarmManager.RTC_WAKEUP,
            nextOccurrence(12, 0),
            pendingIntent(context, REQUEST_CODE_1200)
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context, REQUEST_CODE_845))
        alarmManager.cancel(pendingIntent(context, REQUEST_CODE_1200))
    }

    // Returns epoch millis for the next occurrence of hour:minute.
    // If that time has already passed today, returns tomorrow's occurrence.
    fun nextOccurrence(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(hour, minute)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun pendingIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
