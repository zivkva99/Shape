# Daily Exercise Notification — Design Spec

**Date:** 2026-05-31  
**Status:** Approved

## Overview

Add two daily local notifications to the Shape Android app. If the user has not reached their exercise goal of 5 for the day, a notification fires at **8:45 AM** and again at **12:00 PM**. Tapping the notification opens the app. Notifications fire every day of the week.

---

## Architecture

Three new Kotlin files, plus changes to `ShapeApplication` and `AndroidManifest.xml`.

| Component | File | Responsibility |
|---|---|---|
| `NotificationScheduler` | `notification/NotificationScheduler.kt` | Schedules / cancels the two daily `AlarmManager` alarms |
| `ReminderReceiver` | `notification/ReminderReceiver.kt` | `BroadcastReceiver` — fires at alarm time, checks DataStore, posts notification if `count < 5` |
| `BootReceiver` | `notification/BootReceiver.kt` | `BroadcastReceiver` — listens for `BOOT_COMPLETED`, re-schedules alarms after device restart |
| `ShapeApplication` | *(existing)* | On app start: schedules alarms, checks exact-alarm permission |
| `AndroidManifest.xml` | *(existing)* | Declares permissions and both receivers |

Data flow:

```
AlarmManager
  → ReminderReceiver
      → reads DataStore (KEY_COUNT, KEY_DATE)
      → if count < 5: post notification
      → reschedule for same time tomorrow
```

---

## Permissions

Three additions to `AndroidManifest.xml`:

| Permission | Reason |
|---|---|
| `POST_NOTIFICATIONS` | Required on Android 13+ (API 33+) to show notifications. Requested at runtime on first launch. If denied, alarms still schedule silently. |
| `SCHEDULE_EXACT_ALARM` | Required on Android 12+ (API 31+) for `setExact()`. Granted by default on API 31–32; on API 33+ the user must enable it in Settings → Special app access → Alarms & Reminders. |
| `RECEIVE_BOOT_COMPLETED` | Allows `BootReceiver` to wake after device restart. |

Both receivers are declared in the manifest with their intent filters:
- `ReminderReceiver`: custom action `com.shape.ACTION_REMINDER`
- `BootReceiver`: `android.intent.action.BOOT_COMPLETED`

---

## Component Details

### `NotificationScheduler`

Plain Kotlin object (no lifecycle dependency).

**`schedule(context: Context)`**
- Computes next occurrence of 08:45 today; if already past, uses 08:45 tomorrow.
- Same logic for 12:00.
- Calls `alarmManager.setExact(RTC_WAKEUP, triggerAtMillis, pendingIntent)` for each.
- Each alarm uses a unique `PendingIntent` request code (1 for 08:45, 2 for 12:00) to prevent collisions.
- Safe to call multiple times — re-scheduling the same intent simply overwrites the previous one.

**`cancel(context: Context)`**
- Cancels both `PendingIntent`s.
- Not used in MVP but included for a future "disable notifications" toggle.

### `ReminderReceiver`

`BroadcastReceiver` that fires at each alarm time.

Steps on `onReceive`:
1. Read `KEY_COUNT` and `KEY_DATE` from DataStore using `runBlocking` (acceptable here — fast local read, receiver has no coroutine scope).
2. Compare `KEY_DATE` to `LocalDate.now().toString()`. If dates differ, count is effectively 0 (new day, not yet opened).
3. If `count >= 5` → skip. Goal already reached.
4. Otherwise → build and post a `NotificationCompat` notification:
   - **Title:** "Shape"
   - **Body:** "Don't forget your exercises today!"
   - **Channel ID:** `"shape_reminders"`
   - **Tap action:** `PendingIntent` that opens `MainActivity`
   - **Auto-cancel:** true
5. Call `NotificationScheduler.schedule(context)` to re-schedule for the same time tomorrow.

### `BootReceiver`

`BroadcastReceiver` with a single job: call `NotificationScheduler.schedule(context)`.

### `ShapeApplication`

On `onCreate()`:
1. Create the notification channel (`shape_reminders`, importance HIGH) — safe to call repeatedly; Android ignores duplicate channel creation.
2. Check `alarmManager.canScheduleExactAlarms()`. If false, store a `SharedPreferences` flag `needs_alarm_permission = true`.
3. Call `NotificationScheduler.schedule(context)`.

### `MainActivity`

On `onCreate()`:
1. If Android 13+ and `POST_NOTIFICATIONS` not yet granted → request it via `ActivityResultContracts.RequestPermission`.
2. If `needs_alarm_permission` flag is set → show a one-time `AlertDialog` explaining why the permission is needed, with a button that opens `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`. Clear the flag after showing.

---

## Edge Cases

| Scenario | Behaviour |
|---|---|
| Goal reached before 8:45 | `ReminderReceiver` checks count at fire time → skips notification |
| Goal reached between 8:45 and 12:00 | 12:00 notification is skipped |
| Device rebooted | `BootReceiver` re-schedules both alarms |
| App never opened | No notifications until first launch (alarms require `ShapeApplication.onCreate`) |
| `POST_NOTIFICATIONS` denied | Alarms still schedule; notifications silently fail — no crash |
| `SCHEDULE_EXACT_ALARM` not granted | `MainActivity` prompts user once to open Settings |
| Date changes mid-day (edge case) | DataStore `KEY_DATE` check in `ReminderReceiver` treats a stale date as count = 0 |

---

## Files Changed / Created

```
app/src/main/java/com/shape/
  notification/
    NotificationScheduler.kt     (new)
    ReminderReceiver.kt          (new)
    BootReceiver.kt              (new)
  ShapeApplication.kt            (modified)
  MainActivity.kt                (modified)
app/src/main/AndroidManifest.xml (modified)
```

No new dependencies required — `AlarmManager`, `NotificationCompat`, and `BroadcastReceiver` are all part of the Android SDK and AndroidX already in the project.
