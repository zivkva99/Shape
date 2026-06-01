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
import com.shape.notification.NotificationScheduler
import com.shape.ui.CounterScreen
import com.shape.ui.theme.ShapeTheme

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
                exactAlarmSettings.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
            .setNegativeButton("Not now", null)
            .show()
    }
}
