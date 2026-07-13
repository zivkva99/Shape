package com.shape.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object NotificationScheduler {

    private const val REQUEST_CODE_845 = 1
    private const val REQUEST_CODE_1200 = 2
    private const val REQUEST_CODE_SATURDAY = 3

    // One shared list drives both schedule() and cancel() (code-review fix) — previously
    // each was three hand-written, unlinked blocks, so a future alarm added to one could
    // silently be forgotten in the other.
    private data class AlarmDef(
        val requestCode: Int,
        val receiverClass: Class<out BroadcastReceiver>,
        val nextTriggerMillis: () -> Long
    )

    private fun alarmDefs(): List<AlarmDef> = listOf(
        AlarmDef(REQUEST_CODE_845, ReminderReceiver::class.java) { nextOccurrence(8, 45) },
        AlarmDef(REQUEST_CODE_1200, ReminderReceiver::class.java) { nextOccurrence(12, 0) },
        AlarmDef(REQUEST_CODE_SATURDAY, WeeklySummaryReceiver::class.java) { nextSaturdayOccurrenceMillis() }
    )

    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // On API 31+, setExact() throws SecurityException if the user hasn't granted
        // SCHEDULE_EXACT_ALARM yet. Guard here so the app never crashes on startup.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) return
        alarmDefs().forEach { def ->
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                def.nextTriggerMillis(),
                pendingIntent(context, def.requestCode, def.receiverClass)
            )
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmDefs().forEach { def ->
            alarmManager.cancel(pendingIntent(context, def.requestCode, def.receiverClass))
        }
    }

    // Returns epoch millis for the next occurrence of hour:minute.
    // If that time has already passed today, returns tomorrow's occurrence.
    fun nextOccurrence(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        val targetTime = LocalTime.of(hour, minute)
        val today = now.toLocalDate().atTime(targetTime)
        val target = if (now.toLocalTime() < targetTime) today else today.plusDays(1)
        return target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    // Pure date math, separated from nextOccurrence(): that function only proves
    // same-day rollover, not "next Saturday" arithmetic — the day-of-week boundary
    // needs its own explicit-`now` function so the exact-time-match case (evaluated
    // at or just after Saturday's target time) can be asserted precisely in tests.
    fun nextSaturdayOccurrence(now: LocalDateTime, hour: Int, minute: Int): LocalDateTime {
        val targetTime = LocalTime.of(hour, minute)
        var candidate = now.toLocalDate().atTime(targetTime)
        while (candidate.dayOfWeek != DayOfWeek.SATURDAY || candidate <= now) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    private fun nextSaturdayOccurrenceMillis(): Long =
        nextSaturdayOccurrence(LocalDateTime.now(), hour = 20, minute = 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun pendingIntent(
        context: Context,
        requestCode: Int,
        receiverClass: Class<out BroadcastReceiver>
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, receiverClass),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
