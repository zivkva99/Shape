package com.shape.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme()
private val DarkColors = darkColorScheme()

// Centralized here (not local to a single screen) so CounterScreen and StatsScreen
// can't drift apart on what "success" looks like — found during Design review.
val GoalGreen = Color(0xFF2E7D32)
val HeatmapHit = GoalGreen
val HeatmapMiss = Color(0xFFE0E0E0)
val HeatmapPending = Color(0xFFFFD54F)

@Composable
fun ShapeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
