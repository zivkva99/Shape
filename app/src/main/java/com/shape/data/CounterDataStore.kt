package com.shape.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "counter")

val KEY_COUNT = intPreferencesKey("count")
val KEY_DATE = stringPreferencesKey("date")
val KEY_COMPLETED_DATES = stringPreferencesKey("completed_dates")

val KEY_EX1 = intPreferencesKey("ex_lateral_raise")
val KEY_EX2 = intPreferencesKey("ex_arm_rotation")
val KEY_EX3 = intPreferencesKey("ex_situp")
val KEY_EX4 = intPreferencesKey("ex_pushup")

const val GOAL = 5
