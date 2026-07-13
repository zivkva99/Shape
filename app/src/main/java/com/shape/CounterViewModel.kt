package com.shape

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shape.data.GOAL
import com.shape.data.KEY_COMPLETED_DATES
import com.shape.data.KEY_COUNT
import com.shape.data.KEY_DATE
import com.shape.data.KEY_EX1
import com.shape.data.KEY_EX2
import com.shape.data.KEY_EX3
import com.shape.data.KEY_EX4
import com.shape.data.TrainingStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class CounterViewModel(private val dataStore: DataStore<Preferences>) : ViewModel() {

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    private val _completedDatesRaw = MutableStateFlow<String?>(null)
    val completedDatesRaw: StateFlow<String?> = _completedDatesRaw.asStateFlow()

    // Distinguishes "DataStore hasn't emitted yet" from "genuinely no history" — both
    // look like completedDatesRaw == null otherwise, which caused StatsScreen to flash
    // an empty-history message on cold launch, even right after a notification that
    // just reported a real streak (code-review finding).
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _exerciseCounts = MutableStateFlow(listOf(5, 5, 5, 5))
    val exerciseCounts: StateFlow<List<Int>> = _exerciseCounts.asStateFlow()

    private val exerciseKeys = listOf(KEY_EX1, KEY_EX2, KEY_EX3, KEY_EX4)

    init {
        viewModelScope.launch {
            dataStore.data.collect { prefs ->
                val storedDate = prefs[KEY_DATE] ?: ""
                val today = LocalDate.now().toString()
                if (storedDate != today) {
                    // Update the in-memory value immediately rather than waiting on the
                    // edit's own re-emission — closes a brief stale-count window if the
                    // app is already showing a nonzero count from the prior day.
                    _count.value = 0
                    dataStore.edit { it[KEY_COUNT] = 0; it[KEY_DATE] = today }
                } else {
                    _count.value = prefs[KEY_COUNT] ?: 0
                }
                _exerciseCounts.value = exerciseKeys.map { prefs[it] ?: 5 }
                _completedDatesRaw.value = prefs[KEY_COMPLETED_DATES]
                _isLoaded.value = true
            }
        }
    }

    fun increment() {
        viewModelScope.launch {
            dataStore.edit { prefs ->
                // Captured inside the edit transform, not before it — DataStore writes
                // are serialized behind a single-writer actor, so evaluating "today"
                // before a suspend point risked stamping a pre-midnight date on a write
                // that actually executes after midnight (code-review finding).
                val today = LocalDate.now()
                val newCount = (prefs[KEY_COUNT] ?: 0) + 1
                prefs[KEY_COUNT] = newCount
                prefs[KEY_DATE] = today.toString()
                // Same transform as the count write — atomic, avoids a race where a
                // concurrent read sees the new count but not yet the recorded date.
                if (newCount == GOAL) {
                    prefs[KEY_COMPLETED_DATES] = TrainingStats.addDate(prefs[KEY_COMPLETED_DATES], today) { entry ->
                        Log.w(TAG, "Skipping malformed date entry: $entry")
                    }
                }
            }
        }
    }

    fun adjustExercise(index: Int, delta: Int) {
        viewModelScope.launch {
            dataStore.edit { prefs ->
                val current = prefs[exerciseKeys[index]] ?: 5
                prefs[exerciseKeys[index]] = (current + delta).coerceIn(0, 99)
            }
        }
    }

    companion object {
        private const val TAG = "CounterViewModel"

        fun factory(dataStore: DataStore<Preferences>): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>) =
                    CounterViewModel(dataStore) as T
            }
    }
}
