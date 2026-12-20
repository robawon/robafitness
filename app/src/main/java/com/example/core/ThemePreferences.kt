package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.robaPrefsDataStore by preferencesDataStore(name = "robafitness_prefs")

data class LocalSession(
    val active: Boolean = false,
    val id: String = "local_user",
    val displayName: String = "",
    val email: String = ""
)

class ThemePreferences(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme_enabled")
    private val affordableModeKey = booleanPreferencesKey("affordable_mode_enabled")
    private val localActiveKey = booleanPreferencesKey("local_session_active")
    private val localNameKey = stringPreferencesKey("local_session_name")
    private val localEmailKey = stringPreferencesKey("local_session_email")
    private val localIdKey = stringPreferencesKey("local_session_id")

    val darkThemeEnabled: Flow<Boolean> = context.robaPrefsDataStore.data.map { prefs ->
        prefs[darkThemeKey] ?: true
    }

    val affordableModeEnabled: Flow<Boolean> = context.robaPrefsDataStore.data.map { prefs ->
        prefs[affordableModeKey] ?: true
    }

    val localSession: Flow<LocalSession> = context.robaPrefsDataStore.data.map { prefs ->
        LocalSession(
            active = prefs[localActiveKey] ?: false,
            id = prefs[localIdKey]?.ifBlank { "local_user" } ?: "local_user",
            displayName = prefs[localNameKey].orEmpty(),
            email = prefs[localEmailKey].orEmpty()
        )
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

    suspend fun saveLocalSession(displayName: String, email: String) {
        val cleanName = displayName.trim().ifBlank {
            email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Athlete" }
        }
        val cleanEmail = email.trim().lowercase()
        val stableId = if (cleanEmail.isNotBlank()) {
            "local_${cleanEmail.hashCode().toUInt()}"
        } else {
            "local_user"
        }
        context.robaPrefsDataStore.edit { prefs ->
            prefs[localActiveKey] = true
            prefs[localNameKey] = cleanName
            prefs[localEmailKey] = cleanEmail
            prefs[localIdKey] = stableId
        }
    }

    suspend fun clearLocalSession() {
        context.robaPrefsDataStore.edit { prefs ->
            prefs[localActiveKey] = false
        }
    }
}
