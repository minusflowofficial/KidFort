package kidfort.rarestudio.com.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        // Round 12 item 86: remembers that Device Admin was once
        // active on this phone. If it later turns inactive without
        // the app, the admin was removed in Android Settings, which
        // needs no PIN by itself, so the app must notice it, alert
        // the parent and force a PIN plus biometric sign in again.
        val DEVICE_ADMIN_WAS_ACTIVE = booleanPreferencesKey("device_admin_was_active")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val LOCAL_ONLY = booleanPreferencesKey("local_only")
        val LANGUAGE = stringPreferencesKey("language") // one of the 64 codes in LocaleHelper.SUPPORTED
        val THEME = stringPreferencesKey("theme") // dark, light or system
        val MAINTENANCE_MODE = booleanPreferencesKey("maintenance_mode")
        val PARENT_NAME = stringPreferencesKey("parent_name")
        val PARENT_EMAIL = stringPreferencesKey("parent_email")
        // Round 10 item 76: the parent profile photo. The download
        // URL comes from Firebase Storage, and the local file path
        // is the cached copy on this phone, so the photo shows
        // offline too and survives a restart.
        val PROFILE_PHOTO_URL = stringPreferencesKey("profile_photo_url")
        val PROFILE_PHOTO_LOCAL_PATH = stringPreferencesKey("profile_photo_local_path")
        // Round 18 item 112: the registration selfie, stored like
        // the profile photo: a Firebase Storage URL plus a cached
        // local copy, so it shows offline too.
        val PARENT_SELFIE_URL = stringPreferencesKey("parent_selfie_url")
        val PARENT_SELFIE_LOCAL_PATH = stringPreferencesKey("parent_selfie_local_path")
        // Update source: the owner publishes an update.json file
        // next to the APK. Empty until the owner sets it, so the
        // app never checks an invented URL.
        val UPDATE_URL = stringPreferencesKey("update_url")
        // Enforcement state, read by the watch service and the
        // worker as well as the UI, so a rule set in the UI is
        // enforced in the background too (Milestone 2).
        val INTERNET_PAUSED = booleanPreferencesKey("internet_paused")
        /** Master protection switch, on by default. The red
         * "Protection is ON" card on Home toggles it. When off,
         * EnforcementRules.load returns no rules, so the watch
         * service blocks nothing until the parent turns it on. */
        val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
        val BEDTIME_ENABLED = booleanPreferencesKey("bedtime_enabled")
        val SCHOOL_MODE_ENABLED = booleanPreferencesKey("school_mode_enabled")
        val STUDY_MODE_ENABLED = booleanPreferencesKey("study_mode_enabled")
        // Allowed packages for school mode, comma separated.
        val ALLOWED_LEARNING_PACKAGES = stringPreferencesKey("allowed_learning_packages")
        // Allowed packages for study mode, comma separated.
        val STUDY_PACKAGES = stringPreferencesKey("study_packages")
        /** Daily screen-time limit, in minutes, for the person
         * using this phone themselves (self mode, no child). The
         * child's limit lives on the child row in Room; the
         * parent's own limit lives here, so Screen Time shows
         * real usage and a real limit for the parent too. */
        val SELF_DAILY_LIMIT = intPreferencesKey("self_daily_limit_minutes")
        /** Round 9 item 57: Bedtime / Study Time auto-lock latch.
         * When bedtime or study time starts, the phone locks and
         * this latch is set. While it is set, every app except
         * KidFort is blocked with the parent-unlock screen. The
         * latch clears only when the parent unlocks with their PIN
         * or fingerprint, or when the parent turns the mode off or
         * changes the time. The time window ending does not clear
         * it, so a child cannot just wait the lock out. */
        val LOCK_LATCHED = booleanPreferencesKey("lock_latched")
        val LOCK_LATCH_REASON = stringPreferencesKey("lock_latch_reason")
        /** Round 9 item 52: Settings push notifications toggle. */
        val PUSH_NOTIFICATIONS_ENABLED = booleanPreferencesKey("push_notifications_enabled")
        /** Round 10 item 83: parent custom blocked websites, comma joined like the learning packages. */
        val BLOCKED_SITES = stringPreferencesKey("blocked_sites")
        /**
         * Round 17 item 106: Web Filter master switch and category
         * switches. Root cause of "Web Filter does not work": the
         * VPN filter engine existed, but nothing ever started it.
         * The only caller of KidFortVpnService.start was Pause
         * Internet, and there was no on/off switch for the filter
         * itself, so adult sites were never blocked. The master
         * switch starts the filter VPN (paused=false, DNS only);
         * the category switches choose which lists apply.
         */
        val WEB_FILTER_ENABLED = booleanPreferencesKey("web_filter_enabled")
        val WEB_FILTER_ADULT = booleanPreferencesKey("web_filter_adult")
        val WEB_FILTER_GAMBLING = booleanPreferencesKey("web_filter_gambling")
        /**
         * Round 17 item 107: self-mode mode times. Bedtime, school
         * and study windows used to live only on the child profile,
         * so on a phone with no child (self mode) the switches did
         * nothing at all: EnforcementRules forced them off and the
         * enforcer returned early. These are the self-mode windows,
         * with the same defaults as a child profile.
         */
        val BEDTIME_START = stringPreferencesKey("bedtime_start")
        val BEDTIME_END = stringPreferencesKey("bedtime_end")
        val SCHOOL_START = stringPreferencesKey("school_start")
        val SCHOOL_END = stringPreferencesKey("school_end")
        /**
         * Round 9 item 61: the pairing link. When the child phone
         * claims a pairing code, the parentUid and the parent
         * childId from the Firestore pairing record are stored
         * here, so the child phone knows which parent account to
         * sync its location to. Empty until a code is claimed.
         */
        val LINKED_PARENT_UID = stringPreferencesKey("linked_parent_uid")
        val LINKED_CHILD_ID = stringPreferencesKey("linked_child_id")
    }

    val mode: Flow<String?> = context.dataStore.data.map { it[MODE] }
    /** Stored PIN hash and salt. The plain PIN is never stored. Null until a PIN is set. */
    val pinHash: Flow<String?> = context.dataStore.data.map { it[PIN_HASH] }
    val pinSalt: Flow<String?> = context.dataStore.data.map { it[PIN_SALT] }
    /** True when the parent chose biometrics as an unlock method at PIN setup. */
    val biometricUnlockEnabled: Flow<Boolean> = context.dataStore.data.map { it[BIOMETRIC_UNLOCK_ENABLED] ?: false }
    val backendUrl: Flow<String?> = context.dataStore.data.map { it[BACKEND_URL] }
    val language: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "en" }
    /** Theme preference, "light" by default: the default theme is white, and the parent can switch to dark in Settings or from Home. */
    val themePreference: Flow<String> = context.dataStore.data.map { it[THEME] ?: "light" }
    /** Maintenance mode preview flag, false by default. When true the app shows the Maintenance screen. */
    val maintenanceMode: Flow<Boolean> = context.dataStore.data.map { it[MAINTENANCE_MODE] ?: false }
    /** Parent profile name and email, shown on the Profile screen. Empty until set. */
    val parentName: Flow<String> = context.dataStore.data.map { it[PARENT_NAME] ?: "" }
    val parentEmail: Flow<String> = context.dataStore.data.map { it[PARENT_EMAIL] ?: "" }
    // Round 10 item 76: the parent profile photo, cached locally.
    val profilePhotoUrl: Flow<String?> = context.dataStore.data.map { it[PROFILE_PHOTO_URL] }
    val profilePhotoLocalPath: Flow<String?> = context.dataStore.data.map { it[PROFILE_PHOTO_LOCAL_PATH] }
    // Round 18 item 112: the registration selfie, cached locally.
    val parentSelfieUrl: Flow<String?> = context.dataStore.data.map { it[PARENT_SELFIE_URL] }
    val parentSelfieLocalPath: Flow<String?> = context.dataStore.data.map { it[PARENT_SELFIE_LOCAL_PATH] }
    /** Internet pause, persisted so the Home toggle survives a restart (Milestone 2). */
    val internetPaused: Flow<Boolean> = context.dataStore.data.map { it[INTERNET_PAUSED] ?: false }
    /** Master protection switch, on by default. */
    val protectionEnabled: Flow<Boolean> = context.dataStore.data.map { it[PROTECTION_ENABLED] ?: true }
    /** Bedtime switch, on by default to match the UI starting state. */
    val bedtimeEnabled: Flow<Boolean> = context.dataStore.data.map { it[BEDTIME_ENABLED] ?: true }
    val schoolModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[SCHOOL_MODE_ENABLED] ?: false }
    val studyModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[STUDY_MODE_ENABLED] ?: false }
    val allowedLearningPackages: Flow<Set<String>> = context.dataStore.data.map {
        it[ALLOWED_LEARNING_PACKAGES].orEmpty().split(",").filter { pkg -> pkg.isNotBlank() }.toSet()
    }
    val studyPackages: Flow<Set<String>> = context.dataStore.data.map {
        it[STUDY_PACKAGES].orEmpty().split(",").filter { pkg -> pkg.isNotBlank() }.toSet()
    }

    /** Daily screen-time limit for self mode, in minutes. 0 means
     * no limit was ever set, so nothing is enforced until the
     * parent actually sets one. Round 7 item 44: the old default
     * of 120 meant a limit the parent never chose, and
     * EnforcementRules never even read this value, so a limit the
     * parent DID set was stored and then ignored. */
    val selfDailyLimitMinutes: Flow<Int> = context.dataStore.data.map { it[SELF_DAILY_LIMIT] ?: 0 }
    suspend fun setSelfDailyLimitMinutes(minutes: Int) {
        context.dataStore.edit { it[SELF_DAILY_LIMIT] = minutes.coerceIn(1, 1440) }
    }

    /** Update source URL, empty until the owner sets it in Settings. */
    val updateUrl: Flow<String> = context.dataStore.data.map { it[UPDATE_URL] ?: "" }
    suspend fun setUpdateUrl(url: String) { context.dataStore.edit { it[UPDATE_URL] = url } }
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
    // Round 10 item 76: save the photo URL from Firebase Storage
    // and the cached copy on this phone.
    suspend fun setProfilePhoto(url: String?, localPath: String?) {
        context.dataStore.edit {
            if (url == null) it.remove(PROFILE_PHOTO_URL) else it[PROFILE_PHOTO_URL] = url
            if (localPath == null) it.remove(PROFILE_PHOTO_LOCAL_PATH) else it[PROFILE_PHOTO_LOCAL_PATH] = localPath
        }
    }
    // Round 18 item 112: save the registration selfie URL from
    // Firebase Storage and the cached copy on this phone.
    suspend fun setParentSelfie(url: String?, localPath: String?) {
        context.dataStore.edit {
            if (url == null) it.remove(PARENT_SELFIE_URL) else it[PARENT_SELFIE_URL] = url
            if (localPath == null) it.remove(PARENT_SELFIE_LOCAL_PATH) else it[PARENT_SELFIE_LOCAL_PATH] = localPath
        }
    }
    suspend fun setInternetPaused(paused: Boolean) { context.dataStore.edit { it[INTERNET_PAUSED] = paused } }
    suspend fun setProtectionEnabled(enabled: Boolean) { context.dataStore.edit { it[PROTECTION_ENABLED] = enabled } }
    suspend fun setBedtimeEnabled(enabled: Boolean) { context.dataStore.edit { it[BEDTIME_ENABLED] = enabled } }
    suspend fun setSchoolModeEnabled(enabled: Boolean) { context.dataStore.edit { it[SCHOOL_MODE_ENABLED] = enabled } }
    suspend fun setStudyModeEnabled(enabled: Boolean) { context.dataStore.edit { it[STUDY_MODE_ENABLED] = enabled } }
    /** Round 17 item 107: self-mode Bedtime and School windows. */
    val bedtimeStart: Flow<String> = context.dataStore.data.map { it[BEDTIME_START] ?: "21:00" }
    val bedtimeEnd: Flow<String> = context.dataStore.data.map { it[BEDTIME_END] ?: "07:00" }
    val schoolStart: Flow<String> = context.dataStore.data.map { it[SCHOOL_START] ?: "08:00" }
    val schoolEnd: Flow<String> = context.dataStore.data.map { it[SCHOOL_END] ?: "15:00" }
    suspend fun setBedtimeTime(start: String, end: String) {
        context.dataStore.edit { it[BEDTIME_START] = start; it[BEDTIME_END] = end }
    }
    suspend fun setSchoolTime(start: String, end: String) {
        context.dataStore.edit { it[SCHOOL_START] = start; it[SCHOOL_END] = end }
    }
    /** Round 17 item 106: Web Filter switches. */
    val webFilterEnabled: Flow<Boolean> = context.dataStore.data.map { it[WEB_FILTER_ENABLED] ?: false }
    val webFilterAdult: Flow<Boolean> = context.dataStore.data.map { it[WEB_FILTER_ADULT] ?: true }
    val webFilterGambling: Flow<Boolean> = context.dataStore.data.map { it[WEB_FILTER_GAMBLING] ?: true }
    suspend fun setWebFilterEnabled(enabled: Boolean) { context.dataStore.edit { it[WEB_FILTER_ENABLED] = enabled } }
    suspend fun setWebFilterAdult(enabled: Boolean) { context.dataStore.edit { it[WEB_FILTER_ADULT] = enabled } }
    suspend fun setWebFilterGambling(enabled: Boolean) { context.dataStore.edit { it[WEB_FILTER_GAMBLING] = enabled } }
    suspend fun setAllowedLearningPackages(packages: Set<String>) {
        context.dataStore.edit { it[ALLOWED_LEARNING_PACKAGES] = packages.joinToString(",") }
    }
    suspend fun setStudyPackages(packages: Set<String>) {
        context.dataStore.edit { it[STUDY_PACKAGES] = packages.joinToString(",") }
    }
    /** Clears the parent profile and PIN hash. Used by account deletion on this phone. */
    suspend fun clearParentProfile() {
        context.dataStore.edit {
            it.remove(PARENT_NAME)
            it.remove(PARENT_EMAIL)
            it.remove(PIN_HASH)
            it.remove(PIN_SALT)
            it.remove(BIOMETRIC_UNLOCK_ENABLED)
            it.remove(MODE)
        }
    }
    suspend fun storePinHash(hash: String, salt: String) {
        context.dataStore.edit { it[PIN_HASH] = hash; it[PIN_SALT] = salt }
    }
    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[BIOMETRIC_UNLOCK_ENABLED] = enabled }
    }

    /** Round 12 item 86: Device Admin was active on this phone before. */
    val deviceAdminWasActive: Flow<Boolean> = context.dataStore.data.map { it[DEVICE_ADMIN_WAS_ACTIVE] ?: false }
    suspend fun setDeviceAdminWasActive(active: Boolean) {
        context.dataStore.edit { it[DEVICE_ADMIN_WAS_ACTIVE] = active }
    }

    /** Round 9 item 57: the Bedtime / Study Time lock latch. */
    val lockLatched: Flow<Boolean> = context.dataStore.data.map { it[LOCK_LATCHED] ?: false }
    val lockLatchReason: Flow<String?> = context.dataStore.data.map { it[LOCK_LATCH_REASON] }
    suspend fun setLockLatch(reason: String) {
        context.dataStore.edit { it[LOCK_LATCHED] = true; it[LOCK_LATCH_REASON] = reason }
    }
    suspend fun clearLockLatch() {
        context.dataStore.edit { it[LOCK_LATCHED] = false; it.remove(LOCK_LATCH_REASON) }
    }

    /** Round 10 item 83: the parent custom blocked websites. */
    val blockedSites: Flow<Set<String>> = context.dataStore.data.map {
        it[BLOCKED_SITES].orEmpty().split(",").map { site -> site.trim().lowercase() }
            .filter { site -> site.isNotBlank() }.toSet()
    }
    suspend fun setBlockedSites(sites: Set<String>) {
        context.dataStore.edit { it[BLOCKED_SITES] = sites.joinToString(",") }
    }
    suspend fun addBlockedSite(site: String) {
        val host = site.trim().lowercase()
            .removePrefix("https://").removePrefix("http://")
            .substringBefore("/").substringBefore("?").removePrefix("www.")
        if (host.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[BLOCKED_SITES].orEmpty().split(",")
                .map { s -> s.trim().lowercase() }.filter { s -> s.isNotBlank() }.toMutableSet()
            current.add(host)
            prefs[BLOCKED_SITES] = current.joinToString(",")
        }
    }
    suspend fun removeBlockedSite(site: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[BLOCKED_SITES].orEmpty().split(",")
                .map { s -> s.trim().lowercase() }.filter { s -> s.isNotBlank() }.toMutableSet()
            current.remove(site.trim().lowercase())
            prefs[BLOCKED_SITES] = current.joinToString(",")
        }
    }

    /** Round 9 item 52: Settings push notifications toggle, on by default. */
    val pushNotificationsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[PUSH_NOTIFICATIONS_ENABLED] ?: true }
    suspend fun setPushNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PUSH_NOTIFICATIONS_ENABLED] = enabled }
    }

    /** Round 9 item 61: the pairing link from a claimed pairing code. */
    val linkedParentUid: Flow<String?> = context.dataStore.data.map { it[LINKED_PARENT_UID] }
    val linkedChildId: Flow<String?> = context.dataStore.data.map { it[LINKED_CHILD_ID] }
    suspend fun setPairingLink(parentUid: String, childId: String) {
        context.dataStore.edit {
            it[LINKED_PARENT_UID] = parentUid
            it[LINKED_CHILD_ID] = childId
        }
    }
    suspend fun clearPairingLink() {
        context.dataStore.edit {
            it.remove(LINKED_PARENT_UID)
            it.remove(LINKED_CHILD_ID)
        }
    }
}
