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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shape.data.dataStore
import com.shape.notification.NotificationScheduler
import com.shape.ui.CounterScreen
import com.shape.ui.StatsScreen
import com.shape.ui.theme.ShapeTheme

private enum class AppScreen { Counter, Stats }

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    // Used only when opening Settings to grant SCHEDULE_EXACT_ALARM.
    // Rescheduling here (not in onResume) prevents alarm resets on every app open.
    private val exactAlarmSettings =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            NotificationScheduler.schedule(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        promptExactAlarmPermissionIfNeeded()
        val openStats = intent?.getBooleanExtra(EXTRA_OPEN_STATS, false) ?: false
        setContent {
            ShapeTheme {
                val viewModel: CounterViewModel = viewModel(
                    factory = CounterViewModel.factory(applicationContext.dataStore)
                )
                var screen by rememberSaveable { mutableStateOf(if (openStats) AppScreen.Stats else AppScreen.Counter) }

                BackHandler(enabled = screen == AppScreen.Stats) {
                    screen = AppScreen.Counter
                }

                when (screen) {
                    AppScreen.Counter -> CounterScreen(viewModel, onOpenStats = { screen = AppScreen.Stats })
                    AppScreen.Stats -> {
                        val completedDatesRaw by viewModel.completedDatesRaw.collectAsState()
                        val isLoaded by viewModel.isLoaded.collectAsState()
                        StatsScreen(
                            rawCompletedDates = completedDatesRaw,
                            isLoaded = isLoaded,
                            onBack = { screen = AppScreen.Counter }
                        )
                    }
                }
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
        // Re-checked (and re-prompted if still missing) on every cold start, not just
        // once ever — previously a single dismissal silently disabled every alarm
        // feature (daily reminders and the weekly summary alike) with no way to find
        // out short of manually opening system Settings (code-review finding).
        if (alarmManager.canScheduleExactAlarms()) return

        AlertDialog.Builder(this)
            .setTitle("Enable Exact Alarms")
            .setMessage(
                "Shape needs permission to remind you at exact times. " +
                "Please enable \"Alarms & Reminders\" in Settings."
            )
            .setPositiveButton("Open Settings") { _, _ ->
                exactAlarmSettings.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
            .setNegativeButton("Not now", null)
            .show()
    }

    companion object {
        const val EXTRA_OPEN_STATS = "com.shape.EXTRA_OPEN_STATS"
    }
}
