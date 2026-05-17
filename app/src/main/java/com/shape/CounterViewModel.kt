package com.shape

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shape.data.KEY_COUNT
import com.shape.data.KEY_DATE
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class CounterViewModel(private val dataStore: DataStore<Preferences>) : ViewModel() {

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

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

    companion object {
        fun factory(dataStore: DataStore<Preferences>): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>) =
                    CounterViewModel(dataStore) as T
            }
    }
}
