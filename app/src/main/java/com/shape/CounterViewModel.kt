package com.shape

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shape.data.KEY_COUNT
import com.shape.data.KEY_DATE
import com.shape.data.KEY_EX1
import com.shape.data.KEY_EX2
import com.shape.data.KEY_EX3
import com.shape.data.KEY_EX4
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class CounterViewModel(private val dataStore: DataStore<Preferences>) : ViewModel() {

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    private val _exerciseCounts = MutableStateFlow(listOf(5, 5, 5, 5))
    val exerciseCounts: StateFlow<List<Int>> = _exerciseCounts.asStateFlow()

    private val exerciseKeys = listOf(KEY_EX1, KEY_EX2, KEY_EX3, KEY_EX4)

    init {
        viewModelScope.launch {
            dataStore.data.collect { prefs ->
                val storedDate = prefs[KEY_DATE] ?: ""
                val today = LocalDate.now().toString()
                if (storedDate != today) {
                    dataStore.edit { it[KEY_COUNT] = 0; it[KEY_DATE] = today }
                } else {
                    _count.value = prefs[KEY_COUNT] ?: 0
                }
                _exerciseCounts.value = exerciseKeys.map { prefs[it] ?: 5 }
            }
        }
    }

    fun increment() {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            dataStore.edit { prefs ->
                prefs[KEY_COUNT] = (prefs[KEY_COUNT] ?: 0) + 1
                prefs[KEY_DATE] = today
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
        fun factory(dataStore: DataStore<Preferences>): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>) =
                    CounterViewModel(dataStore) as T
            }
    }
}
