package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.robaPrefsDataStore by preferencesDataStore(name = "robafitness_prefs")

class ThemePreferences(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme_enabled")
    private val affordableModeKey = booleanPreferencesKey("affordable_mode_enabled")

    val darkThemeEnabled: Flow<Boolean> = context.robaPrefsDataStore.data.map { prefs ->
        prefs[darkThemeKey] ?: true
    }

    val affordableModeEnabled: Flow<Boolean> = context.robaPrefsDataStore.data.map { prefs ->
        prefs[affordableModeKey] ?: true
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.robaPrefsDataStore.edit { prefs ->
            prefs[darkThemeKey] = enabled
        }
    }

    suspend fun setAffordableMode(enabled: Boolean) {
        context.robaPrefsDataStore.edit { prefs ->
            prefs[affordableModeKey] = enabled
        }
    }
}
