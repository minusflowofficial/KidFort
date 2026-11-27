package kidfort.rarestudio.com.data.local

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
        val MAINTENANCE_MODE = booleanPreferencesKey("maintenance_mode")
        val PARENT_NAME = stringPreferencesKey("parent_name")
        val PARENT_EMAIL = stringPreferencesKey("parent_email")
    }

    val mode: Flow<String?> = context.dataStore.data.map { it[MODE] }
    val backendUrl: Flow<String?> = context.dataStore.data.map { it[BACKEND_URL] }
    val language: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "en" }
    /** Theme preference, "dark" by default (RareVid style). */
    val themePreference: Flow<String> = context.dataStore.data.map { it[THEME] ?: "dark" }
    /** Maintenance mode preview flag, false by default. When true the app shows the Maintenance screen. */
    val maintenanceMode: Flow<Boolean> = context.dataStore.data.map { it[MAINTENANCE_MODE] ?: false }
    /** Parent profile name and email, shown on the Profile screen. Empty until set. */
    val parentName: Flow<String> = context.dataStore.data.map { it[PARENT_NAME] ?: "" }
    val parentEmail: Flow<String> = context.dataStore.data.map { it[PARENT_EMAIL] ?: "" }

    suspend fun setMode(mode: String) { context.dataStore.edit { it[MODE] = mode } }
    suspend fun setBackendUrl(url: String) { context.dataStore.edit { it[BACKEND_URL] = url } }
    suspend fun setLanguage(code: String) { context.dataStore.edit { it[LANGUAGE] = code } }
    suspend fun setThemePreference(theme: String) {
        val value = when (theme) { "light", "system" -> theme else -> "dark" }
        context.dataStore.edit { it[THEME] = value }
    }
    suspend fun setMaintenanceMode(enabled: Boolean) {
        context.dataStore.edit { it[MAINTENANCE_MODE] = enabled }
    }
    suspend fun setParentName(name: String) { context.dataStore.edit { it[PARENT_NAME] = name } }
    suspend fun setParentEmail(email: String) { context.dataStore.edit { it[PARENT_EMAIL] = email } }
    /** Clears the parent profile and PIN hash. Used by account deletion on this phone. */
    suspend fun clearParentProfile() {
        context.dataStore.edit {
            it.remove(PARENT_NAME)
            it.remove(PARENT_EMAIL)
            it.remove(PIN_HASH)
            it.remove(PIN_SALT)
            it.remove(MODE)
        }
    }
    suspend fun storePinHash(hash: String, salt: String) {
        context.dataStore.edit { it[PIN_HASH] = hash; it[PIN_SALT] = salt }
    }
}
