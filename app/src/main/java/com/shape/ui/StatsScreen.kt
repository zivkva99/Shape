package com.shape.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shape.data.TrainingStats
import com.shape.ui.theme.HeatmapHit
import com.shape.ui.theme.HeatmapMiss
import com.shape.ui.theme.HeatmapPending
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val TAG = "StatsScreen"

@Composable
fun StatsScreen(rawCompletedDates: String?, isLoaded: Boolean, onBack: () -> Unit) {
    val today = remember { LocalDate.now() }
    // Parsed once per screen entry, not on every recomposition (scroll/rotation).
    val dates = remember(rawCompletedDates) {
        TrainingStats.parseDateSet(rawCompletedDates) { entry ->
            Log.w(TAG, "Skipping malformed date entry: $entry")
        }
    }

    val streak = remember(dates) { TrainingStats.currentStreak(dates, today) }
    val isStreakRecord = remember(dates) { TrainingStats.isNewStreakRecord(dates, today) }
    val monthCount = remember(dates) { TrainingStats.monthCount(dates, today) }
    val isMonthRecord = remember(dates) { TrainingStats.isNewMonthRecord(dates, today) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(text = "Your Progress", style = MaterialTheme.typography.titleMedium)
        }

        // isLoaded distinguishes "DataStore hasn't emitted yet" from "genuinely no
        // history" — without it this screen could flash an empty-history message on
        // cold launch, right after a notification that just reported a real streak.
        if (!isLoaded) {
            return@Column
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Text(
                text = "Streak: $streak day${if (streak == 1) "" else "s"}" + TrainingStats.recordSuffix(isStreakRecord, "record"),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "This month: $monthCount day${if (monthCount == 1) "" else "s"}" + TrainingStats.recordSuffix(isMonthRecord, "best month"),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        Spacer(Modifier.height(16.dp))

        if (dates.isEmpty()) {
            EmptyState()
        } else {
            HeatmapGrid(dates = dates, today = today)
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hit your goal to start your streak",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HeatmapGrid(dates: Set<LocalDate>, today: LocalDate) {
    // Aligned to a fixed 7-column, Sunday-start grid (matching TrainingStats.weekCount's
    // own week model) so rows correspond to real calendar weeks regardless of screen
    // width — previously GridCells.Adaptive sized columns off available width, so the
    // same date landed in a different row/column per device and consecutive Saturdays
    // never lined up (code-review finding).
    val windowStart = remember(today) { today.minusMonths(12) }
    val alignedStart = remember(windowStart) {
        val daysSinceSunday = windowStart.dayOfWeek.value % 7
        windowStart.minusDays(daysSinceSunday.toLong())
    }
    // Weeks are reversed (most recent week first) so today is always near the top of
    // the screen with no scrolling — confirmed on-device that a chronological
    // oldest-first order buries today's cell ~52 rows down in a 12-month window, with
    // no visual indication anything is there. Each week's internal Sun-Sat day order
    // is preserved; only the order of whole weeks is reversed.
    val days = remember(alignedStart, today) {
        generateSequence(alignedStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .toList()
            .chunked(7)
            .reversed()
            .flatten()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        items(days) { day ->
            val color = when {
                day == today && day !in dates -> HeatmapPending
                day in dates -> HeatmapHit
                else -> HeatmapMiss
            }
            val description = "${day.format(DateTimeFormatter.ISO_LOCAL_DATE)}: " +
                if (day == today && day !in dates) "not yet done"
                else if (day in dates) "goal hit" else "missed"

            Column(
                modifier = Modifier
                    .aspectRatio(1f)
                    .padding(1.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
                    .semantics { contentDescription = description }
            ) {}
        }
    }
}
