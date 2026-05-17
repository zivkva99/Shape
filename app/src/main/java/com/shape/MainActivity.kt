package com.shape

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shape.data.dataStore
import com.shape.ui.CounterScreen
import com.shape.ui.theme.ShapeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShapeTheme {
                val viewModel: CounterViewModel = viewModel(
                    factory = CounterViewModel.factory(applicationContext.dataStore)
                )
                CounterScreen(viewModel)
            }
        }
    }
}
