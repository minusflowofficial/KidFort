package com.minusflow.kidfort.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "kidfort_prefs")

/**
 * Local preferences. The backend base URL is set by the owner in Settings
 * and is never hardcoded. Until it is set, the app runs in local-only mode
 * and says so on the dashboard (PRD Section 8).
 */
class KidFortPreferences(private val context: Context) {
    companion object {
        val MODE = stringPreferencesKey("mode") // unset, parent, child
        val CHILD_ID = stringPreferencesKey("child_id")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val LOCAL_ONLY = booleanPreferencesKey("local_only")
        val LANGUAGE = stringPreferencesKey("language") // en or ur
        val THEME = stringPreferencesKey("theme") // dark, light or system
    }

    val mode: Flow<String?> = context.dataStore.data.map { it[MODE] }
    val backendUrl: Flow<String?> = context.dataStore.data.map { it[BACKEND_URL] }
    val language: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "en" }
    /** Theme preference, "dark" by default (RareVid style). */
    val themePreference: Flow<String> = context.dataStore.data.map { it[THEME] ?: "dark" }

    suspend fun setMode(mode: String) { context.dataStore.edit { it[MODE] = mode } }
    suspend fun setBackendUrl(url: String) { context.dataStore.edit { it[BACKEND_URL] = url } }
    suspend fun setLanguage(code: String) { context.dataStore.edit { it[LANGUAGE] = code } }
    suspend fun setThemePreference(theme: String) {
        val value = when (theme) { "light", "system" -> theme else -> "dark" }
        context.dataStore.edit { it[THEME] = value }
    }
    suspend fun storePinHash(hash: String, salt: String) {
        context.dataStore.edit { it[PIN_HASH] = hash; it[PIN_SALT] = salt }
    }
}
