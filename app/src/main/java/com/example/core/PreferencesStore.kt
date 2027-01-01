package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.goalTrackDataStore by preferencesDataStore(name = "goaltrack_prefs")

class PreferencesStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language")
    private val keyThemeMode = stringPreferencesKey("theme_mode")

    val language: Flow<String> = context.goalTrackDataStore.data.map { prefs ->
        prefs[keyLanguage] ?: "en"
    }

    val themeMode: Flow<String> = context.goalTrackDataStore.data.map { prefs ->
        prefs[keyThemeMode] ?: "system"
    }

    suspend fun setLanguage(code: String) {
        context.goalTrackDataStore.edit { it[keyLanguage] = code }
    }

    suspend fun setThemeMode(mode: String) {
        context.goalTrackDataStore.edit { it[keyThemeMode] = mode }
    }
}
