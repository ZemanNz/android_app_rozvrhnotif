package com.example.rozvrhnotif.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore("schedule_prefs")

object ScheduleStorage {
    private val KEY = stringPreferencesKey("schedule_json")
    private val gson = Gson()
    private val listType = object : com.google.gson.reflect.TypeToken<List<ScheduleEntry>>() {}.type

    suspend fun load(context: Context): List<ScheduleEntry> {
        val prefs = context.dataStore.data.first()
        val json = prefs[KEY] ?: "[]"
        return gson.fromJson(json, listType)
    }

    suspend fun save(context: Context, list: List<ScheduleEntry>) {
        val json = gson.toJson(list)
        context.dataStore.edit { it[KEY] = json }
    }
}
