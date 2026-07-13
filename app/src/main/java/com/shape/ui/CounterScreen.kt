package com.shape.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shape.CounterViewModel
import com.shape.R
import com.shape.data.GOAL
import com.shape.ui.theme.GoalGreen

private val exerciseIcons = listOf(
    R.drawable.exercise_weight_side,
    R.drawable.exercise_weight_front,
    R.drawable.exercise_situp,
    R.drawable.exercise_pushup
)

@Composable
fun CounterScreen(viewModel: CounterViewModel, onOpenStats: () -> Unit = {}) {
    val count by viewModel.count.collectAsState()
    val exerciseCounts by viewModel.exerciseCounts.collectAsState()
    val goalReached = count >= GOAL
    val countColor = if (goalReached) GoalGreen else MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 80.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onOpenStats) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Your Progress",
                    tint = GoalGreen
                )
            }
        }

        Text(
            text = "Today's Exercises",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "$count",
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold,
            color = countColor
        )

        Text(
            text = if (goalReached) "Goal reached!" else "goal: $GOAL",
            style = MaterialTheme.typography.bodyLarge,
            color = if (goalReached) GoalGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(48.dp))

        FloatingActionButton(
            onClick = { viewModel.increment() },
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.width(320.dp).height(80.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Increment",
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(Modifier.height(32.dp))

        exerciseIcons.forEachIndexed { index, iconRes ->
            ExerciseRow(
                iconRes = iconRes,
                count = exerciseCounts[index],
                onDecrement = { viewModel.adjustExercise(index, -1) },
                onIncrement = { viewModel.adjustExercise(index, 1) }
            )
        }
    }
}

@Composable
private fun ExerciseRow(
    iconRes: Int,
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(52.dp)
        )

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = onDecrement,
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Text(
            text = count.toString(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(52.dp),
            textAlign = TextAlign.Center
        )

        OutlinedButton(
            onClick = onIncrement,
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}
