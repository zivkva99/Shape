# Daily Exercise Notifications Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add two daily local notifications (8:45 AM and 12:00 PM) that fire only when the user has not yet completed 5 exercises for the day.

**Architecture:** `AlarmManager` exact alarms scheduled from `ShapeApplication.onCreate()` and rescheduled after each fire and after device reboot. A `BroadcastReceiver` reads DataStore at fire time and posts a notification only if `count < 5`. Two permissions required: `POST_NOTIFICATIONS` (runtime, Android 13+) and `SCHEDULE_EXACT_ALARM` (Settings, Android 12+).

**Tech Stack:** Kotlin, Android SDK (AlarmManager, NotificationCompat, BroadcastReceiver), AndroidX DataStore Preferences (already in project), Jetpack Compose (existing).

---

## File Map

| Action | Path | Responsibility |
|---|---|---|
| Create | `app/src/main/java/com/shape/notification/NotificationScheduler.kt` | Schedule / cancel the two daily exact alarms |
| Create | `app/src/main/java/com/shape/notification/ReminderReceiver.kt` | BroadcastReceiver — check count, post notification, reschedule |
| Create | `app/src/main/java/com/shape/notification/BootReceiver.kt` | BroadcastReceiver — reschedule alarms after device reboot |
| Modify | `app/src/main/java/com/shape/ShapeApplication.kt` | Create notification channel, schedule alarms on app start |
| Modify | `app/src/main/java/com/shape/MainActivity.kt` | Request POST_NOTIFICATIONS, prompt for SCHEDULE_EXACT_ALARM |
| Modify | `app/src/main/AndroidManifest.xml` | Permissions + receiver declarations |

---

## Task 1: Update AndroidManifest.xml

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Replace the manifest with the updated version**

Full file content (replace entirely):

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />

    <application
        android:name=".ShapeApplication"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Shape">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.Shape">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <receiver
            android:name=".notification.ReminderReceiver"
            android:exported="false" />

        <receiver
            android:name=".notification.BootReceiver"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
            </intent-filter>
        </receiver>

    </application>

</manifest>
```

- [ ] **Step 2: Verify the project still builds**

In Android Studio: Build → Make Project (or `./gradlew assembleDebug` from the project root).
Expected: BUILD SUCCESSFUL with no errors.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/AndroidManifest.xml
git commit -m "feat: add notification and boot permissions to manifest"
```

---

## Task 2: Create NotificationScheduler

**Files:**
- Create: `app/src/main/java/com/shape/notification/NotificationScheduler.kt`

- [ ] **Step 1: Create the file with the full implementation**

```kotlin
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
```

- [ ] **Step 2: Verify it builds**

Build → Make Project. Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Verify nextOccurrence logic manually**

Open the Kotlin REPL (Tools → Kotlin → Kotlin REPL in Android Studio) or trace through mentally:
- Called at 07:00 for (8, 45) → today 08:45 (in the future) ✓
- Called at 09:00 for (8, 45) → tomorrow 08:45 (already past) ✓
- Called at 11:59 for (12, 0) → today 12:00 ✓
- Called at 12:01 for (12, 0) → tomorrow 12:00 ✓

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/shape/notification/NotificationScheduler.kt
git commit -m "feat: add NotificationScheduler with exact daily alarms"
```

---

## Task 3: Create ReminderReceiver

**Files:**
- Create: `app/src/main/java/com/shape/notification/ReminderReceiver.kt`

- [ ] **Step 1: Create the file**

```kotlin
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
```

- [ ] **Step 2: Verify it builds**

Build → Make Project. Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/shape/notification/ReminderReceiver.kt
git commit -m "feat: add ReminderReceiver to check goal and post notification"
```

---

## Task 4: Create BootReceiver

**Files:**
- Create: `app/src/main/java/com/shape/notification/BootReceiver.kt`

- [ ] **Step 1: Create the file**

```kotlin
package com.shape.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationScheduler.schedule(context)
        }
    }
}
```

- [ ] **Step 2: Verify it builds**

Build → Make Project. Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/shape/notification/BootReceiver.kt
git commit -m "feat: add BootReceiver to reschedule alarms after reboot"
```

---

## Task 5: Update ShapeApplication

**Files:**
- Modify: `app/src/main/java/com/shape/ShapeApplication.kt`

- [ ] **Step 1: Replace the file content**

```kotlin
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
```

- [ ] **Step 2: Verify it builds**

Build → Make Project. Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/shape/ShapeApplication.kt
git commit -m "feat: create notification channel and schedule alarms on app start"
```

---

## Task 6: Update MainActivity for Permissions

**Files:**
- Modify: `app/src/main/java/com/shape/MainActivity.kt`

- [ ] **Step 1: Replace the file content**

```kotlin
package com.shape

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shape.data.dataStore
import com.shape.ui.CounterScreen
import com.shape.ui.theme.ShapeTheme

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        promptExactAlarmPermissionIfNeeded()
        setContent {
            ShapeTheme {
                val viewModel: CounterViewModel = viewModel(
                    factory = CounterViewModel.factory(applicationContext.dataStore)
                )
                CounterScreen(viewModel)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun promptExactAlarmPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) return

        val prefs = getSharedPreferences("shape_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("alarm_perm_dialog_shown", false)) return
        prefs.edit().putBoolean("alarm_perm_dialog_shown", true).apply()

        AlertDialog.Builder(this)
            .setTitle("Enable Exact Alarms")
            .setMessage(
                "Shape needs permission to remind you at exact times. " +
                "Please enable \"Alarms & Reminders\" in Settings."
            )
            .setPositiveButton("Open Settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
            .setNegativeButton("Not now", null)
            .show()
    }
}
```

- [ ] **Step 2: Verify it builds**

Build → Make Project. Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/shape/MainActivity.kt
git commit -m "feat: request notification and exact alarm permissions on first launch"
```

---

## Task 7: End-to-End Verification on Device

No automated tests exist in this project. Verify manually on a physical device or emulator running Android 13+ (API 33).

- [ ] **Step 1: Install and launch the app**

Run on device via Android Studio or `./gradlew installDebug`. On first launch:
- A system dialog appears asking for notification permission → tap **Allow**.
- If `SCHEDULE_EXACT_ALARM` is not pre-granted, an AlertDialog appears → tap **Open Settings**, enable the toggle, return to the app.

- [ ] **Step 2: Verify alarms are scheduled**

In Android Studio, open **App Inspection → Background Task Inspector**. You should see two pending alarms registered for this app (approximately 8:45 and 12:00 today or tomorrow).

Alternatively, run via adb:
```bash
adb shell dumpsys alarm | grep com.shape
```
Expected output: two entries referencing `ReminderReceiver`.

- [ ] **Step 3: Test the notification fires when goal is not met**

Set the device clock forward to 8:46 (or use `adb shell am broadcast` to manually trigger the receiver):
```bash
adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p com.shape
```
Then trigger the alarm receiver directly:
```bash
adb shell am broadcast -n com.shape/.notification.ReminderReceiver
```
Expected: a notification appears titled "Shape" with body "Don't forget your exercises today!".

- [ ] **Step 4: Verify tapping the notification opens the app**

Tap the notification in the shade. Expected: `MainActivity` opens.

- [ ] **Step 5: Test that notification is suppressed when goal is reached**

Open the app, tap the main button 5 times (count reaches 5, "Goal reached!" appears). Then trigger the receiver again via adb (same command as Step 3). Expected: no notification appears.

- [ ] **Step 6: Test rescheduling after reboot**

Reboot the emulator/device. After boot, run:
```bash
adb shell dumpsys alarm | grep com.shape
```
Expected: two alarms re-registered by `BootReceiver`.

- [ ] **Step 7: Final commit if all checks pass**

```bash
git add .
git commit -m "feat: add daily exercise notifications at 8:45 and 12:00"
```
