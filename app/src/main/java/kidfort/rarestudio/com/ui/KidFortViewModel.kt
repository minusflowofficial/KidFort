package kidfort.rarestudio.com.ui

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kidfort.rarestudio.com.data.auth.FirebaseAuthRepository
import kidfort.rarestudio.com.data.local.AlertEntity
import kidfort.rarestudio.com.data.local.ChildProfile
import kidfort.rarestudio.com.data.local.DailyUsage
import kidfort.rarestudio.com.data.local.InstallRequest
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.data.local.LocationPoint
import kidfort.rarestudio.com.data.local.ReelsSettings
import kidfort.rarestudio.com.data.local.SafeZone
import kidfort.rarestudio.com.data.local.SyncQueueItem
import kidfort.rarestudio.com.data.repository.InstallApprovalRepository
import kidfort.rarestudio.com.data.repository.LocationHistoryRepository
import kidfort.rarestudio.com.data.repository.SyncQueueRepository
import kidfort.rarestudio.com.data.repository.UsageRepository
import kidfort.rarestudio.com.data.sync.FirebaseLocationSync
import kidfort.rarestudio.com.data.sync.FirebaseProfileSync
import kidfort.rarestudio.com.data.sync.SyncedLocation
import kidfort.rarestudio.com.data.sync.SyncedZone
import kidfort.rarestudio.com.enforcement.AlertNotifier
import kidfort.rarestudio.com.enforcement.KidFortDeviceAdminReceiver
import kidfort.rarestudio.com.enforcement.KidFortVpnService
import kidfort.rarestudio.com.enforcement.LiveViewStatus
import kidfort.rarestudio.com.enforcement.ReelsGate
import kidfort.rarestudio.com.enforcement.UninstallProtection
import kidfort.rarestudio.com.enforcement.UsageStatsHelper
import kidfort.rarestudio.com.util.AppNames
import kidfort.rarestudio.com.util.Battery
import kidfort.rarestudio.com.util.PlatformReels
import kidfort.rarestudio.com.util.GeofenceLogic
import kidfort.rarestudio.com.util.Modes
import kidfort.rarestudio.com.util.PairingCode
import kidfort.rarestudio.com.util.PinSecurity
import kidfort.rarestudio.com.util.Reports
import kidfort.rarestudio.com.util.ScreenTime
import kidfort.rarestudio.com.util.Subscription
import kidfort.rarestudio.com.util.WeeklyReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kidfort.rarestudio.com.enforcement.LiveFrameStore
import kidfort.rarestudio.com.enforcement.ScreenMirrorService
import kidfort.rarestudio.com.R
import androidx.annotation.StringRes

data class AppUsageUi(val packageName: String, val appName: String, val minutes: Int, val blocked: Boolean = false, val seconds: Int = 0)
data class InstalledAppUi(val packageName: String, val appName: String, val minutes: Int = 0, val blocked: Boolean = false, val isSystem: Boolean = false, val icon: ImageBitmap? = null)
data class ZoneUi(val id: String, val name: String, val radiusMeters: Float, val latitude: Double = 0.0, val longitude: Double = 0.0)

data class KidFortUiState(
    val mode: String? = null,
    val pinSet: Boolean = false,
    val unlocked: Boolean = false,
    /** Wrong PIN attempts since the last success. 5 attempts lock PIN entry for 60 seconds. */
    val pinUnlockFailedAttempts: Int = 0,
    /** Epoch millis until which PIN entry is locked after too many wrong attempts. 0 means not locked. */
    val pinLockedUntilMillis: Long = 0L,
    /** True when the parent chose biometrics as an unlock method at PIN setup. */
    val biometricUnlockEnabled: Boolean = false,
    val localOnly: Boolean = true,
    val syncStatus: String = "Local only mode",
    val children: List<ChildProfile> = emptyList(),
    val selectedChildId: String? = null,
    /** Daily screen-time limit, in minutes, for the person using
     * this phone themselves (self mode, no child). Stored in
     * DataStore, loaded in init. 0 means no limit set yet. The
     * child's limit lives on the child row; this one makes Screen
     * Time real for the parent. */
    val selfDailyLimitMinutes: Int = 0,
    val usedMinutesToday: Int = 0,
    /** Round 18 item 113: exact foreground seconds today, the
     * sum of the per-app seconds. The screen shows this, not the
     * truncated whole minutes, so the total is exact. */
    val usedSecondsToday: Int = 0,
    val topApps: List<AppUsageUi> = emptyList(),
    /** Real installed apps from PackageManager. Empty until loaded. */
    val installedApps: List<InstalledAppUi> = emptyList(),
    val blockedPackages: Set<String> = emptySet(),
    /** "SAMPLE" until UsageStats returns real minutes, then "REAL". */
    val usageSource: String = "SAMPLE",
    /** Current foreground app from UsageStats, null when unknown. */
    val currentAppName: String? = null,
    val currentAppPackage: String? = null,
    /** Last time real usage or location data was seen, null = no data yet. */
    val lastSeenMillis: Long? = null,
    val liveViewStatus: LiveViewStatus = LiveViewStatus.NOT_REQUESTED,
    /** Pairing code issued on the parent phone, null until generated. */
    val pairingCode: String? = null,
    val pairingCreatedMillis: Long = 0L,
    val alerts: List<AlertEntity> = emptyList(),
    val zones: List<ZoneUi> = emptyList(),
    val internetPaused: Boolean = false,
    /** Master protection switch from the red Home card. On by
     * default; when off, no rule is enforced. */
    val protectionEnabled: Boolean = true,
    val isLocked: Boolean = false,
    /** Shown when Lock Now could not lock, for example Device Admin is off. Null when no error. */
    val lockError: String? = null,
    /** Result message of the last device action (power off, restart). Null when none. */
    val deviceActionMessage: String? = null,
    /** Shown when Pause Internet could not start, for example VPN consent was declined. */
    val internetError: String? = null,
    val perAppLimits: Map<String, Int> = emptyMap(),
    val bedtimeEnabled: Boolean = true,
    val schoolModeEnabled: Boolean = false,
    val studyModeEnabled: Boolean = false,
    val studyPackages: Set<String> = emptySet(),
    val allowedLearningPackages: Set<String> = emptySet(),
    /** Round 17 item 107: self-mode Bedtime and School windows
     * (child times live on the child profile). */
    val bedtimeStart: String = "21:00",
    val bedtimeEnd: String = "07:00",
    val schoolStart: String = "08:00",
    val schoolEnd: String = "15:00",
    /** Round 17 item 106: Web Filter switches. */
    val webFilterEnabled: Boolean = false,
    val webFilterAdult: Boolean = true,
    val webFilterGambling: Boolean = true,
    /** Shown when the Web Filter VPN consent was declined. */
    val webFilterError: String? = null,
    /** Round 17 item 105: real icons for apps that have no
     * launcher row (the system launcher, Facebook Lite when it
     * is not installed), keyed by package name. The Apps screen
     * list only holds launchable apps, so the report looks icons
     * up here instead of falling back to a letter tile. */
    val allAppIcons: Map<String, ImageBitmap> = emptyMap(),
    /** Package of the current home launcher, resolved from the
     * HOME intent, so the "System Home Screen" usage row can
     * show the launcher's real icon. */
    val homePackage: String? = null,
    /** Round 10 item 83: the parent custom blocked websites. */
    val customBlockedSites: List<String> = emptyList(),
    val usageHistory: List<DailyUsage> = emptyList(),
    val weeklyReport: WeeklyReport? = null,
    /** Round 10 item 81: reels by platform for the report, one row
     * per platform with its reels count and time, plus the total
     * and the shared reels limit for the quota status. */
    val weeklyPlatformReels: List<PlatformReels> = emptyList(),
    val weeklyReelsTotal: Int = 0,
    val weeklyReelsLimit: Int = 0,
    val blockedAttempts: Int = 0,
    val locationHistory: List<LocationPoint> = emptyList(),
    /** Round 9 item 61: latest point synced from the child phone
     * through Firebase, null when nothing synced yet. The
     * Location screen shows this pin first, local Room points
     * are the fallback. */
    val syncedLocation: SyncedLocation? = null,
    /** Safe zones synced from Firebase, merged into zones. */
    val syncedZones: List<SyncedZone> = emptyList(),
    /** True while the parent phone is listening to Firebase for this child. */
    val firebaseSyncActive: Boolean = false,
    val installRequests: List<InstallRequest> = emptyList(),
    val planId: String = "basic",
    val lowBatteryAlerted: Boolean = false,
    val syncQueue: List<SyncQueueItem> = emptyList(),
    /** Theme preference: "dark" (default), "light" or "system". */
    val themePreference: String = "dark",
    /** Maintenance mode preview flag, false by default. */
    val maintenanceMode: Boolean = false,
    /** Parent profile, stored in DataStore. Empty until the parent sets it on the Profile screen. */
    val parentName: String = "",
    val parentEmail: String = "",
    /** Round 10 item 76: the parent profile photo. The URL comes
     * from Firebase Storage, the local path is the cached copy on
     * this phone, so the photo shows offline too. */
    val parentPhotoUrl: String? = null,
    val parentPhotoLocalPath: String? = null,
    /** Round 18 item 112: the registration selfie. The URL comes
     * from Firebase Storage under the parent account, the local
     * path is the cached copy on this phone. A selfie is a
     * captured verification photo only: KidFort does no on-device
     * face match, so it never unlocks the app by itself. It is
     * shown on the unlock screen next to the PIN field, and the
     * parent can replace it from the Profile screen. */
    val parentSelfieUrl: String? = null,
    val parentSelfieLocalPath: String? = null,
    /** Firebase Auth (project KidFort). Signed in parents stay signed in across restarts. */
    val authSignedIn: Boolean = false,
    val authEmail: String? = null,
    /** Round 10 item 69: the signed-in account display name from
     * Firebase Auth (the Google account name when signed in with
     * Google), so Home can greet the parent by name. */
    val authDisplayName: String? = null,
    val authLoading: Boolean = false,
    /** Round 12 item 86: Device Admin was removed in Android
     * Settings after being active. The app must force a PIN plus
     * biometric sign in and show the turn-protection-back-on
     * banner until the admin is granted again. */
    val adminRemovedWarning: Boolean = false,
    /** Round 10 item 68: live reels numbers, refreshed every 3
     * seconds by the ViewModel ticker, so the Reels screen moves
     * in real time while a reels app is open. */
    val reelsSecondsLive: Int = 0,
    val reelsScrollsLive: Int = 0
) {
    val selectedChild: ChildProfile? get() = children.firstOrNull { it.id == selectedChildId } ?: children.firstOrNull()
    /**
     * Round 10 item 69: the name Home greets and the drawer shows.
     * The parent profile name first, then the signed-in account
     * display name from Firebase Auth, then the email prefix, so
     * Home says "Hello, Emily!" instead of a generic "Hello,
     * Parent!". Never a generic parent greeting when a real name
     * is known.
     */
    val parentDisplayName: String
        get() {
            if (parentName.isNotBlank()) return parentName.trim()
            if (!authDisplayName.isNullOrBlank()) return authDisplayName.trim()
            val prefix = (authEmail?.substringBefore("@") ?: parentEmail.substringBefore("@"))
            if (prefix.isNotBlank()) {
                return prefix.split(".", "_", "-").filter { it.isNotEmpty() }
                    .joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }
            }
            return "Parent"
        }
    val remainingMinutes: Int get() {
        val c = selectedChild
        return if (c != null) {
            ScreenTime.minutesRemaining(c.dailyLimitMinutes, usedMinutesToday, c.rewardMinutesToday)
        } else {
            // Self mode: the parent's own limit applies to the
            // usage on this phone, so Home shows real time left
            // for them too.
            ScreenTime.minutesRemaining(selfDailyLimitMinutes, usedMinutesToday, 0)
        }
    }
    val plan get() = Subscription.planById(planId)
    val canAddChildNow get() = Subscription.canAddChild(plan, children.size)
    val trailByDay get() = locationHistory.groupBy { it.date }.toSortedMap()
}

/**
 * State holder, wired to real state in this final scaffold.
 * No sample child ships with the app: children start empty and the
 * parent adds a real child from Home. The dashboard top-apps list
 * also starts empty and is filled only by loadUsageToday with real
 * UsageStats minutes. Installed apps come from PackageManager
 * through loadInstalledApps. Usage history, weekly reports,
 * location history, safe zones, per-app limits, modes, install
 * approvals and alerts below are computed from real stored state,
 * not from a sentence. Room persistence runs in viewModelScope
 * with failures swallowed so the in-memory state stays truthful
 * on screen; sync to the backend is UI-only until the backend is
 * deployed, and queued items are never lost.
 */
class KidFortViewModel(application: Application) : AndroidViewModel(application) {
    /** Localized user-visible string, for messages from the ViewModel. */
    private fun s(@StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    private val _state = MutableStateFlow(KidFortUiState(syncStatus = s(R.string.local_only)))
    val state: StateFlow<KidFortUiState> = _state.asStateFlow()

    private val db by lazy { KidFortDatabase.get(application) }
    private val prefs by lazy { KidFortPreferences(application) }
    /** Stored PIN hash and salt, read from DataStore. The plain PIN is never held here. */
    private var storedPinHash: String? = null
    private var storedPinSalt: String? = null
    private val usageRepo by lazy { UsageRepository(db) }
    private val locationRepo by lazy { LocationHistoryRepository(db) }
    private val installRepo by lazy { InstallApprovalRepository(db) }
    private val syncRepo by lazy { SyncQueueRepository(db) }
    /** Firebase Auth. Kept in a try block: without google-services.json it is unavailable, never a crash. */
    private val authRepo: FirebaseAuthRepository? = try {
        FirebaseAuthRepository()
    } catch (e: Exception) {
        null
    }
    private val authStateListener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
        val email = auth.currentUser?.email
        val displayName = auth.currentUser?.displayName
        val wasSignedIn = _state.value.authSignedIn
        _state.update { it.copy(authSignedIn = email != null, authEmail = email, authDisplayName = displayName) }
        if (email != null && _state.value.parentEmail.isBlank()) {
            _state.update { it.copy(parentEmail = email) }
            viewModelScope.launch { prefs.setParentEmail(email) }
        }
        // Round 10 items 76-77: on sign in, restore the PIN from
        // the account when this phone has none, and refresh the
        // profile photo from the account.
        if (email != null && !wasSignedIn) {
            viewModelScope.launch { restorePinFromCloud() }
            viewModelScope.launch { refreshPhotoFromCloud() }
        }
    }

    init {
        // Firebase Auth session, restored after a restart when
        // the parent signed in before. Auth is login; the PIN
        // is still the local unlock after login.
        try {
            authRepo?.addAuthStateListener(authStateListener)
        } catch (e: Exception) {
            // Auth unavailable on this install: email sign in
            // reports it on the Auth screen, the app still runs.
        }
        // PIN state is restored from DataStore, so a returning
        // parent is asked to unlock, never to create a new PIN.
        // Round 12 item 87: hash and salt are read TOGETHER in
        // one combined flow. Two separate collectors raced: the
        // hash could arrive while the salt was still null, so
        // pinSet flipped false and a correct PIN was rejected.
        viewModelScope.launch {
            combine(prefs.pinHash, prefs.pinSalt) { hash, salt -> hash to salt }
                .collect { (hash, salt) ->
                    storedPinHash = hash
                    storedPinSalt = salt
                    _state.update { it.copy(pinSet = hash != null && salt != null) }
                }
        }
        viewModelScope.launch {
            prefs.biometricUnlockEnabled.collect { enabled ->
                _state.update { it.copy(biometricUnlockEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.themePreference.collect { theme ->
                _state.update { it.copy(themePreference = theme) }
            }
        }
        viewModelScope.launch {
            prefs.maintenanceMode.collect { enabled ->
                _state.update { it.copy(maintenanceMode = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.parentName.collect { name ->
                _state.update { it.copy(parentName = name) }
            }
        }
        viewModelScope.launch {
            prefs.parentEmail.collect { email ->
                _state.update { it.copy(parentEmail = email) }
            }
        }
        // Round 10 item 76: the parent profile photo, cached locally.
        viewModelScope.launch {
            prefs.profilePhotoUrl.collect { url ->
                _state.update { it.copy(parentPhotoUrl = url) }
            }
        }
        viewModelScope.launch {
            prefs.profilePhotoLocalPath.collect { path ->
                _state.update { it.copy(parentPhotoLocalPath = path) }
            }
        }
        // Round 18 item 112: the registration selfie, cached locally.
        viewModelScope.launch {
            prefs.parentSelfieUrl.collect { url ->
                _state.update { it.copy(parentSelfieUrl = url) }
            }
        }
        viewModelScope.launch {
            prefs.parentSelfieLocalPath.collect { path ->
                _state.update { it.copy(parentSelfieLocalPath = path) }
            }
        }
        // Round 10 item 68: live reels numbers. The Reels screen
        // used to read the seconds once when it opened, so while
        // it stayed open the numbers never moved, and the parent
        // saw no real-time update even while Facebook was open.
        // This ticker re-reads the stored reels seconds and scroll
        // count every 3 seconds, the same interval the watch
        // service counts on, so the Reels screen and the counter
        // move live while a reels app is open.
        viewModelScope.launch {
            val reelsSettings = ReelsSettings(getApplication())
            while (true) {
                try {
                    val subjectId = _state.value.selectedChild?.id ?: ReelsSettings.SELF_ID
                    val seconds = reelsSettings.secondsToday(subjectId)
                    val scrolls = reelsSettings.scrollReelsToday(subjectId)
                    if (seconds != _state.value.reelsSecondsLive || scrolls != _state.value.reelsScrollsLive) {
                        _state.update { it.copy(reelsSecondsLive = seconds, reelsScrollsLive = scrolls) }
                    }
                } catch (e: Exception) { /* Live numbers are best effort. */ }
                kotlinx.coroutines.delay(3000)
            }
        }
        viewModelScope.launch {
            prefs.selfDailyLimitMinutes.collect { minutes ->
                _state.update { it.copy(selfDailyLimitMinutes = minutes) }
            }
        }
        // Enforcement state is restored from DataStore so rules set
        // in the UI are still enforced after a restart (Milestone 2).
        viewModelScope.launch {
            prefs.internetPaused.collect { paused ->
                _state.update { it.copy(internetPaused = paused) }
            }
        }
        viewModelScope.launch {
            prefs.protectionEnabled.collect { enabled ->
                _state.update { it.copy(protectionEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.bedtimeEnabled.collect { enabled ->
                _state.update { it.copy(bedtimeEnabled = enabled) }
            }
        }
        // Round 17 item 107: self-mode mode windows.
        viewModelScope.launch {
            prefs.bedtimeStart.collect { time ->
                _state.update { it.copy(bedtimeStart = time) }
            }
        }
        viewModelScope.launch {
            prefs.bedtimeEnd.collect { time ->
                _state.update { it.copy(bedtimeEnd = time) }
            }
        }
        viewModelScope.launch {
            prefs.schoolStart.collect { time ->
                _state.update { it.copy(schoolStart = time) }
            }
        }
        viewModelScope.launch {
            prefs.schoolEnd.collect { time ->
                _state.update { it.copy(schoolEnd = time) }
            }
        }
        // Round 17 item 106: Web Filter switches.
        viewModelScope.launch {
            prefs.webFilterEnabled.collect { enabled ->
                _state.update { it.copy(webFilterEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.webFilterAdult.collect { enabled ->
                _state.update { it.copy(webFilterAdult = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.webFilterGambling.collect { enabled ->
                _state.update { it.copy(webFilterGambling = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.schoolModeEnabled.collect { enabled ->
                _state.update { it.copy(schoolModeEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.studyModeEnabled.collect { enabled ->
                _state.update { it.copy(studyModeEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.allowedLearningPackages.collect { packages ->
                _state.update { it.copy(allowedLearningPackages = packages) }
            }
        }
        viewModelScope.launch {
            prefs.studyPackages.collect { packages ->
                _state.update { it.copy(studyPackages = packages) }
            }
        }
        // Round 10 item 83: the parent custom blocked websites.
        viewModelScope.launch {
            prefs.blockedSites.collect { sites ->
                _state.update { it.copy(customBlockedSites = sites.sorted()) }
            }
        }
        // Children and their app rules are loaded from Room, so a
        // child and its limits survive a restart. Without this,
        // addChild only lived in memory and enforcement, which
        // reads Room, saw no child at all.
        viewModelScope.launch {
            try {
                db.childDao().observeChildren().collect { children ->
                    val selectedId = _state.value.selectedChildId
                        ?: children.firstOrNull()?.id
                    _state.update {
                        it.copy(children = children, selectedChildId = selectedId)
                    }
                    val child = children.firstOrNull { c -> c.id == selectedId }
                        ?: children.firstOrNull()
                    // Round 7 items 43 and 44: when no child
                    // exists, the rules belong to "self", the person
                    // using this phone. The old code only loaded
                    // rules inside `if (child != null)`, so a block
                    // or per-app limit set with no child was never
                    // restored into state after a restart, and the
                    // Apps screen showed the app as allowed again.
                    val ruleSubjectId = child?.id ?: ReelsSettings.SELF_ID
                    try {
                        val rules = db.appRuleDao().observeRules(ruleSubjectId).first()
                        _state.update {
                            it.copy(
                                perAppLimits = rules.mapNotNull { rule ->
                                    rule.dailyLimitMinutes?.let { rule.packageName to it }
                                }.toMap(),
                                blockedPackages = rules.filter { r -> r.blocked }
                                    .map { r -> r.packageName }.toSet()
                            )
                        }
                    } catch (e: Exception) { /* Rules stay in memory. */ }
                }
            } catch (e: Exception) { /* Children stay in memory. */ }
        }
        // No sample child ships with the app. Children start empty
        // and the parent adds a real child from Home. The dashboard
        // top-apps list and the alerts feed also start empty; real
        // usage arrives through loadUsageToday and real alerts are
        // created by the rules that fire. Nothing here pretends to
        // be a real child, a real app, or a real alert.
        _state.update {
            it.copy(
                children = emptyList(),
                selectedChildId = null,
                topApps = emptyList(),
                alerts = emptyList()
            )
        }
    }

    fun setMode(mode: String) = _state.update { it.copy(mode = mode) }

    /** Saves the theme preference (dark, light or system) to DataStore. */
    fun setThemePreference(theme: String) {
        val value = when (theme) { "light", "system" -> theme else -> "dark" }
        _state.update { it.copy(themePreference = value) }
        viewModelScope.launch { prefs.setThemePreference(value) }
    }

    /** Turns the Maintenance screen preview on or off, saved to DataStore. */
    fun setMaintenanceMode(enabled: Boolean) {
        _state.update { it.copy(maintenanceMode = enabled) }
        viewModelScope.launch { prefs.setMaintenanceMode(enabled) }
    }

    /** Saves the parent profile name and email to DataStore. Shown on the Profile screen. */
    fun setParentName(name: String) {
        _state.update { it.copy(parentName = name) }
        viewModelScope.launch { prefs.setParentName(name) }
    }

    fun setParentEmail(email: String) {
        _state.update { it.copy(parentEmail = email) }
        viewModelScope.launch { prefs.setParentEmail(email) }
    }

    /**
     * Firebase Auth, project KidFort. Each call reports
     * through onResult; the AuthStateListener also updates
     * authSignedIn and authEmail on success. Loading is in
     * state so the Auth screen can show a spinner.
     */
    fun signInWithEmail(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val repo = authRepo
        if (repo == null || !repo.isAvailable) {
            onResult(false, s(R.string.account_sign_in_is_not_available_on_this_inst))
            return
        }
        _state.update { it.copy(authLoading = true) }
        repo.signIn(email, password) { ok, message ->
            _state.update { it.copy(authLoading = false) }
            onResult(ok, message)
        }
    }

    fun signUpWithEmail(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val repo = authRepo
        if (repo == null || !repo.isAvailable) {
            onResult(false, s(R.string.account_sign_up_is_not_available_on_this_inst))
            return
        }
        _state.update { it.copy(authLoading = true) }
        repo.signUp(email, password) { ok, message ->
            _state.update { it.copy(authLoading = false) }
            onResult(ok, message)
        }
    }

    fun sendPasswordReset(email: String, onResult: (Boolean, String?) -> Unit) {
        val repo = authRepo
        if (repo == null || !repo.isAvailable) {
            onResult(false, s(R.string.password_reset_is_not_available_on_this_insta))
            return
        }
        repo.sendPasswordReset(email, onResult)
    }

    /** Real Google sign in through Credential Manager. See FirebaseAuthRepository. */
    fun signInWithGoogle(activity: android.app.Activity, onResult: (Boolean, String?) -> Unit) {
        val repo = authRepo
        if (repo == null || !repo.isAvailable) {
            onResult(false, s(R.string.google_sign_in_is_not_available_on_this_insta))
            return
        }
        _state.update { it.copy(authLoading = true) }
        repo.signInWithGoogle(activity) { ok, message ->
            _state.update { it.copy(authLoading = false) }
            onResult(ok, message)
        }
    }

    /**
     * Sign out: signs out of Firebase Auth as well as locking
     * Parent Mode and clearing the mode, so the next open
     * starts at onboarding. The stored PIN hash is NOT
     * cleared: a returning parent must unlock with the same PIN.
     * Only account deletion clears the PIN.
     */
    fun signOut() {
        try {
            authRepo?.signOut()
        } catch (e: Exception) {
            // Local lock still applies even if Firebase sign out fails.
        }
        _state.update { it.copy(unlocked = false, mode = null, authSignedIn = false, authEmail = null) }
        viewModelScope.launch { prefs.setMode("") }
    }

    /**
     * Delete the account on this phone: clears the parent profile and PIN,
     * removes all children and their stored data from state. Backend
     * deletion is a separate request and is still pending, so the UI says
     * so. This is local deletion only, never silent and never hidden.
     */
    fun deleteAccount() {
        try {
            authRepo?.signOut()
        } catch (e: Exception) {
            // Local deletion still applies.
        }
        _state.update {
            it.copy(
                parentName = "", parentEmail = "", pinSet = false, unlocked = false, mode = null,
                authSignedIn = false, authEmail = null,
                pinUnlockFailedAttempts = 0, pinLockedUntilMillis = 0L, biometricUnlockEnabled = false,
                children = emptyList(), selectedChildId = null, alerts = emptyList(),
                zones = emptyList(), locationHistory = emptyList(), installRequests = emptyList(),
                usageHistory = emptyList(), pairingCode = null
            )
        }
        viewModelScope.launch { prefs.clearParentProfile() }
    }

    companion object {
        /** Wrong PIN attempts before PIN entry locks. */
        const val MAX_PIN_ATTEMPTS = 5
        /** Lockout after too many wrong PIN attempts, in millis. */
        const val PIN_LOCKOUT_MILLIS = 60_000L
    }

    /**
     * Saves a new parent PIN. The typed PIN is hashed with a fresh
     * random salt (PinSecurity, salted SHA-256) and only the hash
     * and salt are stored in DataStore. The plain PIN is never
     * stored, logged, or kept in state. Calls back with true when
     * the hash was stored, false when the PIN is not 4 digits.
     * Saving a PIN also unlocks, so setup flows straight on.
     *
     * Round 15 item 97: the success callback used to sit behind
     * the Firebase cloud backup, an unbounded Firestore await
     * with no timeout. When that write could not reach the
     * backend it hung, so onResult(true) never fired: the PIN
     * was already stored locally, but the setup screen looked
     * completely dead, no error, no navigation, and every extra
     * tap only stacked another hung save. The cloud backup is
     * best effort and now runs after the callback, in its own
     * coroutine, so it can never block setup. The local write is
     * also wrapped, so a storage failure reports false instead
     * of dying silently, and the just saved PIN is read back
     * from DataStore and verified before success is reported,
     * so a PIN that saves can never fail to unlock afterwards.
     */
    fun setPin(pin: String, onResult: (Boolean) -> Unit) {
        // Round 12 item 87: trim stray whitespace first, so a
        // PIN typed with a trailing space still saves and verifies.
        val cleanPin = pin.trim()
        if (!PinSecurity.isValidPin(cleanPin)) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            try {
                val salt = PinSecurity.generateSalt()
                val hash = PinSecurity.hashPin(cleanPin, salt)
                prefs.storePinHash(hash, salt)
                // Round 15 item 97: prove the save before
                // reporting it. Read the hash and salt back from
                // DataStore and check the typed PIN against them,
                // exactly as unlock does, so a saved PIN can never
                // be rejected at unlock.
                val savedHash = try { prefs.pinHash.first() } catch (e: Exception) { null }
                val savedSalt = try { prefs.pinSalt.first() } catch (e: Exception) { null }
                if (savedHash == null || savedSalt == null ||
                    !PinSecurity.verifyPin(cleanPin, savedSalt, savedHash)
                ) {
                    onResult(false)
                    return@launch
                }
                storedPinHash = savedHash
                storedPinSalt = savedSalt
                _state.update {
                    it.copy(pinSet = true, unlocked = true, pinUnlockFailedAttempts = 0, pinLockedUntilMillis = 0L)
                }
                onResult(true)
                // Round 10 item 77, round 15 item 97: back the PIN
                // hash up to the parent account, so it survives a
                // reinstall. Only the salted hash leaves the phone,
                // never the plain PIN. Best effort, in its own
                // coroutine after success is reported: a slow or
                // unreachable backend can never stall setup again.
                viewModelScope.launch {
                    try {
                        val uid = FirebaseProfileSync.currentUid()
                        if (uid != null) FirebaseProfileSync.savePinToCloud(uid, hash, salt)
                    } catch (e: Exception) { /* Offline or no rules: the local PIN still works. */ }
                }
            } catch (e: Exception) {
                // Round 15 item 97: a storage failure used to kill
                // this coroutine silently, so the setup screen
                // looked dead with no error at all. Report it.
                onResult(false)
            }
        }
    }

    /**
     * Round 10 item 76: saves a new parent profile photo. The
     * picked image is downscaled and compressed to JPEG, written
     * to the local cache at once so the photo shows immediately,
     * and uploaded to Firebase Storage under the signed-in
     * account, so it survives restart, phone change and reinstall.
     * When nobody is signed in, or the upload fails, the local
     * copy still shows. Calls back with true when the photo is
     * saved locally, false when the picked image could not be
     * read at all.
     */
    fun setProfilePhoto(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { readAndCompressPhoto(uri) }
                if (bytes == null) { onResult(false); return@launch }
                val localPath = withContext(Dispatchers.IO) { savePhotoBytesToCache(bytes) }
                if (localPath == null) { onResult(false); return@launch }
                var url = _state.value.parentPhotoUrl
                val uid = FirebaseProfileSync.currentUid()
                if (uid != null) {
                    url = FirebaseProfileSync.uploadProfilePhoto(uid, bytes) ?: url
                }
                prefs.setProfilePhoto(url, localPath)
                onResult(true)
            } catch (e: Exception) { onResult(false) }
        }
    }

    /**
     * Round 18 item 112: saves the registration selfie. The
     * camera photo is downscaled and compressed to JPEG, written
     * to the local cache at once so it shows immediately, and
     * uploaded to Firebase Storage under the signed-in account
     * as the parent's registered identity, so it survives
     * restart, phone change and reinstall. When nobody is signed
     * in, or the upload fails, the local copy still shows and
     * registration continues: the selfie is a verification
     * photo, not a gate. Calls back with true when the selfie
     * is saved locally, false when the image could not be read
     * at all. Honest limit: no on-device face match exists, so
     * this selfie never unlocks the app on its own.
     */
    fun saveParentSelfie(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { readAndCompressPhoto(uri) }
                if (bytes == null) { onResult(false); return@launch }
                val localPath = withContext(Dispatchers.IO) {
                    saveSelfieBytesToCache(bytes)
                }
                if (localPath == null) { onResult(false); return@launch }
                var url = _state.value.parentSelfieUrl
                val uid = FirebaseProfileSync.currentUid()
                if (uid != null) {
                    url = FirebaseProfileSync.uploadParentSelfie(uid, bytes) ?: url
                }
                prefs.setParentSelfie(url, localPath)
                _state.update { it.copy(parentSelfieUrl = url, parentSelfieLocalPath = localPath) }
                onResult(true)
            } catch (e: Exception) { onResult(false) }
        }
    }

    /** Writes selfie bytes to the app private cache file and returns its path, or null when the write failed. */
    private fun saveSelfieBytesToCache(bytes: ByteArray): String? {
        return try {
            val file = java.io.File(getApplication<Application>().filesDir, "parent_selfie.jpg")
            file.writeBytes(bytes)
            file.absolutePath
        } catch (e: Exception) { null }
    }

    /**
     * Round 18 item 112: saves a selfie taken at unlock time as
     * a verification record, next to the registration selfie, so
     * the parent has a dated record of who unlocked the app.
     * The PIN is still required to unlock: the selfie alone
     * never opens Parent Mode, because KidFort does no on-device
     * face match. Calls back with true when the record is saved
     * locally, false when the image could not be read.
     */
    fun saveSelfieUnlockRecord(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { readAndCompressPhoto(uri) }
                if (bytes == null) { onResult(false); return@launch }
                val uid = FirebaseProfileSync.currentUid()
                if (uid != null) {
                    FirebaseProfileSync.uploadSelfieUnlockRecord(uid, bytes)
                }
                onResult(true)
            } catch (e: Exception) { onResult(false) }
        }
    }

    /** Downscales a picked image to at most 1024px and compresses it to JPEG, so uploads stay small. */
    private fun readAndCompressPhoto(uri: Uri): ByteArray? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val input = resolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(input)
            input.close()
            if (original == null) return null
            val maxSide = 1024
            val scale = minOf(1f, maxSide / maxOf(original.width, original.height).toFloat())
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt(),
                    (original.height * scale).toInt(),
                    true
                )
            } else original
            val out = java.io.ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        } catch (e: Exception) { null }
    }

    /** Writes photo bytes to the app private cache file and returns its path, or null when the write failed. */
    private fun savePhotoBytesToCache(bytes: ByteArray): String? {
        return try {
            val file = java.io.File(getApplication<Application>().filesDir, "parent_photo.jpg")
            file.writeBytes(bytes)
            file.absolutePath
        } catch (e: Exception) { null }
    }

    /**
     * Round 10 item 77: restores the PIN hash from the parent
     * account when this phone has none, so a reinstall asks for
     * the existing PIN instead of a fresh setup. No local PIN
     * means no restore is needed.
     */
    private suspend fun restorePinFromCloud() {
        try {
            if (storedPinHash != null) return
            val uid = FirebaseProfileSync.currentUid() ?: return
            val (hash, salt) = FirebaseProfileSync.fetchPinFromCloud(uid) ?: return
            prefs.storePinHash(hash, salt)
            storedPinHash = hash
            storedPinSalt = salt
            _state.update { it.copy(pinSet = true) }
        } catch (e: Exception) { /* Offline or no rules: local state stays truthful. */ }
    }

    /**
     * Round 10 item 76: downloads the profile photo from the
     * account when the saved URL is newer than the cached copy,
     * so a fresh phone shows the photo after sign in.
     */
    private suspend fun refreshPhotoFromCloud() {
        try {
            val uid = FirebaseProfileSync.currentUid() ?: return
            val url = FirebaseProfileSync.fetchProfilePhotoUrl(uid) ?: return
            if (url == _state.value.parentPhotoUrl) return
            val localPath = downloadPhotoToCache(url) ?: return
            prefs.setProfilePhoto(url, localPath)
        } catch (e: Exception) { /* Offline or no rules: the cached photo stays. */ }
    }

    private suspend fun downloadPhotoToCache(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            val bytes = connection.inputStream.use { it.readBytes() }
            connection.disconnect()
            savePhotoBytesToCache(bytes)
        } catch (e: Exception) { null }
    }

    /**
     * Round 10 item 78: submits an ID card photo plus a selfie
     * for a PIN reset. Both are compressed, uploaded to the
     * parent's own Firebase Storage folder, and a pending request
     * is written to Firestore. The request waits for review: it
     * does NOT reset the PIN by itself. Calls back with true when
     * the request was submitted, false when sign in, the photos,
     * or the upload failed.
     */
    fun submitVerification(idUri: Uri, selfieUri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val uid = FirebaseProfileSync.currentUid()
                if (uid == null) { onResult(false); return@launch }
                val idBytes = withContext(Dispatchers.IO) { readAndCompressPhoto(idUri) }
                val selfieBytes = withContext(Dispatchers.IO) { readAndCompressPhoto(selfieUri) }
                if (idBytes == null || selfieBytes == null) { onResult(false); return@launch }
                val ok = FirebaseProfileSync.submitVerificationRequest(uid, idBytes, selfieBytes)
                onResult(ok)
            } catch (e: Exception) { onResult(false) }
        }
    }

    /**
     * Verifies a typed PIN against the stored salted hash. Calls
     * back with true and no message on a match, which unlocks
     * Parent Mode. On a wrong PIN it calls back with false and a
     * message naming the attempts left; after 5 wrong attempts PIN
     * entry locks for 60 seconds. A wrong PIN never unlocks and
     * the entered digits are cleared by the caller.
     */
    fun verifyPin(pin: String, onResult: (Boolean, String?) -> Unit) {
        val now = System.currentTimeMillis()
        val lockedUntil = _state.value.pinLockedUntilMillis
        if (lockedUntil > now) {
            val seconds = (lockedUntil - now + 999) / 1000
            onResult(false, s(R.string.too_many_wrong_attempts_try_again_in_0_second, seconds))
            return
        }
        // Round 12 item 87: trim, then read the hash and salt
        // straight from DataStore, not from the in-memory copies.
        // The in-memory copies are only filled by a collector
        // that may not have fired yet on a fresh process, so a
        // correct 4 digit PIN was rejected as "no PIN set" and
        // the user could only get in with fingerprint.
        val cleanPin = pin.trim()
        if (!PinSecurity.isValidPin(cleanPin)) {
            onResult(false, s(R.string.enter_a_4_digit_pin))
            return
        }
        viewModelScope.launch {
            val hash = try { prefs.pinHash.first() } catch (e: Exception) { null } ?: storedPinHash
            val salt = try { prefs.pinSalt.first() } catch (e: Exception) { null } ?: storedPinSalt
            if (hash == null || salt == null) {
                onResult(false, s(R.string.no_pin_set_use_fingerprint_or_set_pin))
                return@launch
            }
            storedPinHash = hash
            storedPinSalt = salt
            if (PinSecurity.verifyPin(cleanPin, salt, hash)) {
                _state.update { it.copy(unlocked = true, pinUnlockFailedAttempts = 0, pinLockedUntilMillis = 0L) }
                onResult(true, null)
                return@launch
            }
            val attempts = _state.value.pinUnlockFailedAttempts + 1
            if (attempts >= MAX_PIN_ATTEMPTS) {
                _state.update {
                    it.copy(pinUnlockFailedAttempts = attempts, pinLockedUntilMillis = now + PIN_LOCKOUT_MILLIS)
                }
                onResult(false, s(R.string.wrong_pin_too_many_wrong_attempts_locked_for))
            } else {
                _state.update { it.copy(pinUnlockFailedAttempts = attempts) }
                val left = MAX_PIN_ATTEMPTS - attempts
                onResult(false, s(R.string.wrong_pin_0_1_left, left, if (left == 1) "attempt" else "attempts"))
            }
        }
    }

    /**
     * Unlocks after a successful Android BiometricPrompt. Only
     * call this from the prompt success callback, never from a
     * plain button tap. Resets the wrong PIN counter.
     */
    fun unlockWithBiometrics() {
        _state.update { it.copy(unlocked = true, pinUnlockFailedAttempts = 0, pinLockedUntilMillis = 0L) }
    }

    /**
     * Round 12 item 86: notices when Device Admin was removed
     * in Android Settings. Removing the admin there asks for no
     * PIN and no biometric, so this is the only gate left: when
     * the admin was active before and is inactive now, raise the
     * tamper alert, lock Parent Mode and show the warning banner
     * until the admin is granted again. When the admin is active,
     * remember that, so a later removal is caught. A phone that
     * never had the admin is not warned. Honest limit: on a
     * normal install Android cannot stop the removal itself
     * without Device Owner, so detection plus forced re-sign-in
     * is the strongest available protection.
     */
    fun checkDeviceAdminState() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val nowActive = UninstallProtection.isDeviceAdminActive(app)
            if (nowActive) {
                prefs.setDeviceAdminWasActive(true)
                if (_state.value.adminRemovedWarning) {
                    _state.update { it.copy(adminRemovedWarning = false) }
                }
                return@launch
            }
            val wasActive = try { prefs.deviceAdminWasActive.first() } catch (e: Exception) { false }
            if (!wasActive) return@launch
            prefs.setDeviceAdminWasActive(false)
            try {
                val childId = try {
                    KidFortDatabase.get(app).childDao().observeChildren().first().firstOrNull()?.id
                } catch (e: Exception) { null } ?: "parent"
                AlertNotifier.postAlert(
                    app, childId, "TAMPER",
                    UninstallProtection.tamperTitle(UninstallProtection.TamperReason.DEVICE_ADMIN_DISABLED),
                    app.getString(R.string.protection_was_weakened_on_the_child_phone_ch)
                )
            } catch (e: Exception) { /* Alert failed: the warning banner below still shows. */ }
            _state.update { it.copy(adminRemovedWarning = true, unlocked = false) }
        }
    }

    /** Locks Parent Mode again, for example when leaving Child Mode to unlock as a parent. */
    fun lockParentMode() {
        _state.update { it.copy(unlocked = false) }
    }

    /** Remembers that the parent chose biometrics as an unlock method at PIN setup. */
    fun setBiometricUnlockEnabled(enabled: Boolean) {
        _state.update { it.copy(biometricUnlockEnabled = enabled) }
        viewModelScope.launch { prefs.setBiometricUnlockEnabled(enabled) }
    }

    /**
     * Lock Now, Milestone 2: calls DevicePolicyManager.lockNow()
     * through UninstallProtection, which only returns true when
     * Device Admin is active and the lock was actually requested.
     * When Device Admin is not active the button does NOT flip the
     * flag: it shows an error and the parent must enable Device
     * Admin first. The old flag-only lockNow is gone.
     */
    fun lockNow() {
        val locked = UninstallProtection.lockDeviceNow(getApplication())
        if (locked) {
            _state.update { it.copy(isLocked = true, lockError = null) }
            viewModelScope.launch {
                try {
                    val child = _state.value.selectedChild ?: return@launch
                    db.childDao().update(child.copy(isLocked = true))
                } catch (e: Exception) { /* In-memory state stays truthful. */ }
            }
        } else {
            _state.update {
                it.copy(
                    lockError = s(R.string.device_admin_is_not_active_enable_device_admi)
                )
            }
        }
    }

    fun clearLockError() = _state.update { it.copy(lockError = null) }

    fun clearDeviceActionMessage() = _state.update { it.copy(deviceActionMessage = null) }

    /**
     * Item 32: Power off. Android does not let any app switch the
     * phone fully off, so the real action is the closest one the
     * system allows: lock the device now with Device Admin, which
     * turns the screen off at once, and mark the child locked.
     * The screen says plainly what happened, it never claims the
     * phone powered off by itself.
     */
    fun powerOffChild() {
        val locked = UninstallProtection.lockDeviceNow(getApplication())
        if (locked) {
            _state.update { it.copy(isLocked = true, lockError = null, deviceActionMessage = s(R.string.phone_locked_now)) }
            viewModelScope.launch {
                try {
                    val child = _state.value.selectedChild ?: return@launch
                    db.childDao().update(child.copy(isLocked = true))
                } catch (e: Exception) { /* In-memory state stays truthful. */ }
            }
        } else {
            _state.update {
                it.copy(lockError = s(R.string.device_admin_is_not_active_enable_device_admi))
            }
        }
    }

    /**
     * Item 32: Restart. DevicePolicyManager.reboot only works when
     * KidFort is the device owner or profile owner. When it is,
     * the phone really restarts. Otherwise the phone is locked
     * instead and the screen says restart needs device owner
     * setup, so the button always does something real and never
     * pretends to restart.
     */
    fun restartChild() {
        val app = getApplication<Application>()
        val dpm = app.getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
        val isOwner = try {
            dpm.isDeviceOwnerApp(app.packageName) || dpm.isProfileOwnerApp(app.packageName)
        } catch (e: Exception) { false }
        if (isOwner) {
            _state.update { it.copy(deviceActionMessage = s(R.string.phone_restarting)) }
            try {
                dpm.reboot(android.content.ComponentName(app, KidFortDeviceAdminReceiver::class.java))
            } catch (e: Exception) {
                _state.update {
                    it.copy(deviceActionMessage = s(R.string.restart_needs_device_owner))
                }
            }
            return
        }
        val locked = UninstallProtection.lockDeviceNow(app)
        _state.update {
            it.copy(
                isLocked = it.isLocked || locked,
                deviceActionMessage = s(R.string.restart_needs_device_owner)
            )
        }
    }

    fun unlockChild() {
        _state.update { it.copy(isLocked = false) }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.childDao().update(child.copy(isLocked = false))
            } catch (e: Exception) { /* In-memory state stays truthful. */ }
        }
    }

    /**
     * Pause / Resume Internet, Milestone 2: starts the real VPN
     * service in block-all mode when pausing, stops it when
     * resuming. The caller must have VPN consent already (the
     * Home screen asks for it through the system dialog first).
     * The paused state is persisted, so a restart does not
     * silently unpause the internet.
     */
    fun setInternetPaused(context: Context, paused: Boolean) {
        // Never store a pause the VPN cannot start: without VPN
        // consent, Builder.establish returns null and the internet
        // keeps working while the UI claims it is paused.
        if (paused && android.net.VpnService.prepare(context) != null) {
            _state.update {
                it.copy(internetError = s(R.string.vpn_consent_is_needed_first_pause_internet_ne))
            }
            return
        }
        _state.update { it.copy(internetPaused = paused, internetError = null) }
        viewModelScope.launch { prefs.setInternetPaused(paused) }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.childDao().upsert(child.copy(internetPaused = paused))
            } catch (e: Exception) { /* In-memory state stays truthful. */ }
        }
        // Round 17 item 106: one place decides what the VPN does,
        // so pausing, resuming and the Web Filter can never fight.
        applyVpnState(context)
    }

    /**
     * Round 17 item 106: the single place that decides what the
     * VPN service does. Pause wins over the filter (paused mode
     * drops everything), the filter runs on its own when the
     * internet is not paused, and the service stops when neither
     * is on. Called from setInternetPaused, setWebFilterEnabled
     * and app start, never directly from a button.
     */
    fun applyVpnState(context: Context) {
        try {
            val s = _state.value
            when {
                s.internetPaused -> KidFortVpnService.start(context, paused = true)
                s.webFilterEnabled -> KidFortVpnService.start(context, paused = false)
                else -> KidFortVpnService.stop(context)
            }
        } catch (e: Exception) {
            _state.update {
                it.copy(internetError = s(R.string.internet_pause_could_not_start_check_vpn_cons))
            }
        }
    }

    /** Round 17 item 106: the VPN consent intent for the Web
     * Filter, or null when consent is already granted. The screen
     * launches it and calls setWebFilterEnabled on success. */
    fun webFilterConsentIntent(context: Context): android.content.Intent? =
        android.net.VpnService.prepare(context)

    /** Round 17 item 106: turns the Web Filter on or off for real.
     * On starts the DNS filter VPN (paused=false); off stops the
     * service unless the internet is paused, which keeps its own
     * VPN. The filter also restarts itself after a reboot or a
     * process death from the persisted flag. */
    fun setWebFilterEnabled(context: Context, enabled: Boolean) {
        _state.update { it.copy(webFilterEnabled = enabled, webFilterError = null) }
        viewModelScope.launch { prefs.setWebFilterEnabled(enabled) }
        applyVpnState(context)
    }

    fun setWebFilterError(message: String) = _state.update { it.copy(webFilterError = message) }

    /** Round 17 item 106: Adult sites category switch. Round 18
     * item 111: a category change goes through applyVpnState, so
     * it can never overwrite a Pause Internet. The old code
     * restarted the VPN with paused=false directly, which
     * un-paused the internet whenever the parent flipped a
     * category switch while the internet was paused. */
    fun setWebFilterAdult(enabled: Boolean) {
        _state.update { it.copy(webFilterAdult = enabled) }
        viewModelScope.launch { prefs.setWebFilterAdult(enabled) }
        if (_state.value.webFilterEnabled) {
            applyVpnState(getApplication())
        }
    }

    fun setWebFilterGambling(enabled: Boolean) {
        _state.update { it.copy(webFilterGambling = enabled) }
        viewModelScope.launch { prefs.setWebFilterGambling(enabled) }
        if (_state.value.webFilterEnabled) {
            applyVpnState(getApplication())
        }
    }

    fun setInternetError(message: String) = _state.update { it.copy(internetError = message) }
    fun clearInternetError() = _state.update { it.copy(internetError = null) }

    fun grantRewardMinutes(minutes: Int) {
        _state.update { s ->
            val child = s.selectedChild ?: return@update s
            s.copy(children = s.children.map {
                if (it.id == child.id) it.copy(rewardMinutesToday = it.rewardMinutesToday + minutes) else it
            })
        }
        viewModelScope.launch {
            try {
                // The state above already added the minutes, so
                // store the updated child as it is, never add twice.
                val child = _state.value.selectedChild ?: return@launch
                db.childDao().upsert(child)
            } catch (e: Exception) { /* In-memory state stays truthful. */ }
        }
    }

    /**
     * Saves the daily limit to Room, not just to memory.
     * Enforcement reads the limit from the stored child row, so
     * the old memory-only version never changed what the watch
     * service enforced. Values are clamped to 1 to 1440 minutes.
     * With no child selected, the limit belongs to the person
     * using this phone themselves and is saved to DataStore
     * instead, so the parent's own Screen Time limit is real too.
     */
    fun setDailyLimit(minutes: Int) {
        val value = minutes.coerceIn(1, 1440)
        if (_state.value.selectedChild == null) {
            _state.update { it.copy(selfDailyLimitMinutes = value) }
            viewModelScope.launch { prefs.setSelfDailyLimitMinutes(value) }
            return
        }
        _state.update { s ->
            val child = s.selectedChild ?: return@update s
            s.copy(children = s.children.map {
                if (it.id == child.id) it.copy(dailyLimitMinutes = value) else it
            })
        }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.childDao().upsert(child.copy(dailyLimitMinutes = value))
            } catch (e: Exception) { /* In-memory state stays truthful. */ }
        }
    }

    /**
     * Saves a per-app limit to Room. The existing rule is read
     * first and its blocked flag kept: the old upsert always
     * wrote blocked=false, so setting a limit silently unblocked
     * a blocked app. Values are clamped to 1 to 1440 minutes.
     * Round 7 item 44: with no child selected the limit belongs
     * to "self" and is stored under that subject. The old code
     * returned early with no child, so a limit set on a phone
     * with no child was memory-only and never enforced.
     */
    fun setPerAppLimit(packageName: String, minutes: Int) {
        val value = minutes.coerceIn(1, 1440)
        _state.update { it.copy(perAppLimits = it.perAppLimits + (packageName to value)) }
        viewModelScope.launch {
            try {
                val subjectId = _state.value.selectedChild?.id ?: ReelsSettings.SELF_ID
                val existing = db.appRuleDao().getRule(packageName)
                val appName = existing?.appName
                    ?: _state.value.installedApps.firstOrNull { a -> a.packageName == packageName }?.appName
                    ?: _state.value.topApps.firstOrNull { a -> a.packageName == packageName }?.appName
                    // Round 10 item 75: never store a raw package
                    // name as the app name in a rule.
                    ?: AppNames.cleanPackageName(packageName)
                db.appRuleDao().upsert(
                    kidfort.rarestudio.com.data.local.AppRule(
                        packageName, subjectId, appName,
                        existing?.blocked ?: false, value
                    )
                )
            } catch (e: Exception) { /* Room unavailable in preview: in-memory state stays truthful. */ }
        }
    }

    /** Removes a per-app limit, from memory and from Room. The old
     * version only removed it from memory, so the stored rule kept
     * enforcing a limit the parent had removed. */
    fun removePerAppLimit(packageName: String) {
        _state.update { it.copy(perAppLimits = it.perAppLimits - packageName) }
        viewModelScope.launch {
            try { db.appRuleDao().deleteRule(packageName) } catch (e: Exception) { }
        }
    }

    fun isAppAtLimit(packageName: String): Boolean {
        val limit = _state.value.perAppLimits[packageName] ?: return false
        val used = _state.value.topApps.firstOrNull { it.packageName == packageName }?.minutes ?: 0
        return Modes.isAppAtLimit(limit, used)
    }

    fun setBedtimeEnabled(enabled: Boolean) {
        _state.update { it.copy(bedtimeEnabled = enabled) }
        viewModelScope.launch {
            prefs.setBedtimeEnabled(enabled)
            // Round 9 item 57: turning bedtime off is the parent
            // ending the lock, so the latch clears with it.
            if (!enabled) prefs.clearLockLatch()
        }
    }

    /** Round 17 item 107: the parent sets the Bedtime window.
     * Changing the time ends a lock, like turning the mode off. */
    fun setBedtimeTime(start: String, end: String) {
        _state.update { it.copy(bedtimeStart = start, bedtimeEnd = end) }
        viewModelScope.launch {
            prefs.setBedtimeTime(start, end)
            prefs.clearLockLatch()
        }
    }

    /** Round 17 item 107: the parent sets the School window. */
    fun setSchoolTime(start: String, end: String) {
        _state.update { it.copy(schoolStart = start, schoolEnd = end) }
        viewModelScope.launch {
            prefs.setSchoolTime(start, end)
            prefs.clearLockLatch()
        }
    }

    /** Master protection switch: persisted, and the watch service
     * reads the same flag, so turning protection off really stops
     * enforcement until the parent turns it back on. Round 7 item
     * 43: turning protection back on also (re)starts the watch
     * service, and turning it off stops it. The old code only
     * flipped the flag, so if the service had been killed, turning
     * protection on changed nothing until KidFort was reopened. */
    fun setProtectionEnabled(enabled: Boolean) {
        _state.update { it.copy(protectionEnabled = enabled) }
        viewModelScope.launch {
            prefs.setProtectionEnabled(enabled)
            // Round 9 item 57: turning protection off ends every
            // lock, so the latch clears with it.
            if (!enabled) prefs.clearLockLatch()
        }
        try {
            if (enabled) {
                kidfort.rarestudio.com.enforcement.ForegroundWatchService.start(getApplication())
            } else {
                kidfort.rarestudio.com.enforcement.ForegroundWatchService.stop(getApplication())
            }
        } catch (e: Exception) { /* Watch service unavailable: the worker still enforces every 15 minutes. */ }
    }
    fun setSchoolModeEnabled(enabled: Boolean) {
        _state.update { it.copy(schoolModeEnabled = enabled) }
        viewModelScope.launch { prefs.setSchoolModeEnabled(enabled) }
    }
    fun setStudyModeEnabled(enabled: Boolean) {
        _state.update { it.copy(studyModeEnabled = enabled) }
        viewModelScope.launch {
            prefs.setStudyModeEnabled(enabled)
            // Round 9 item 57: turning study mode off is the parent
            // ending the lock, so the latch clears with it.
            if (!enabled) prefs.clearLockLatch()
        }
    }
    fun setStudyPackages(packages: Set<String>) {
        _state.update { it.copy(studyPackages = packages) }
        viewModelScope.launch { prefs.setStudyPackages(packages) }
    }
    fun setAllowedLearningPackages(packages: Set<String>) {
        _state.update { it.copy(allowedLearningPackages = packages) }
        viewModelScope.launch { prefs.setAllowedLearningPackages(packages) }
    }

    /** Round 10 item 83: the parent adds or removes their own blocked websites. */
    fun addBlockedSite(site: String) {
        viewModelScope.launch { prefs.addBlockedSite(site) }
    }
    fun removeBlockedSite(site: String) {
        viewModelScope.launch { prefs.removeBlockedSite(site) }
    }

    /** Restriction right now, from real state and the current time. Null means no restriction. */
    fun restrictionNow(nowMinutes: Int): String? {
        val s = _state.value
        // Round 17 item 107: works in self mode too, with the
        // self-mode windows. The old code returned null whenever
        // there was no child, so the status never showed a mode.
        val child = s.selectedChild
        val bedtimeStart = child?.bedtimeStart ?: s.bedtimeStart
        val bedtimeEnd = child?.bedtimeEnd ?: s.bedtimeEnd
        val schoolStart = child?.schoolStart ?: s.schoolStart
        val schoolEnd = child?.schoolEnd ?: s.schoolEnd
        val dailyAtLimit = if (child != null) {
            ScreenTime.isAtLimit(child.dailyLimitMinutes, s.usedMinutesToday, child.rewardMinutesToday)
        } else {
            ScreenTime.isAtLimit(s.selfDailyLimitMinutes, s.usedMinutesToday, 0)
        }
        return Modes.restrictionNow(
            nowMinutes, s.bedtimeEnabled, bedtimeStart, bedtimeEnd,
            s.schoolModeEnabled, schoolStart, schoolEnd,
            s.studyModeEnabled, dailyAtLimit
        )
    }

    fun toggleAppBlocked(packageName: String) {
        _state.update { s ->
            s.copy(topApps = s.topApps.map {
                if (it.packageName == packageName) it.copy(blocked = !it.blocked) else it
            })
        }
    }

    /**
     * Round 17 item 105: one icon loader for every lookup, with a
     * fallback chain so one bad icon can never blank a row:
     * ApplicationInfo.loadIcon first (the canonical API, handles
     * adaptive icons), then getApplicationIcon by info, then by
     * package name, then the drawable at its natural size. 144px
     * so the 48dp row icon stays crisp on xxhdpi screens.
     */
    private fun loadAppIconBitmap(pm: PackageManager, packageName: String): ImageBitmap? {
        val sized = { drawable: android.graphics.drawable.Drawable ->
            try { drawable.toBitmap(144, 144).asImageBitmap() } catch (e: Exception) {
                try { drawable.toBitmap().asImageBitmap() } catch (e2: Exception) { null }
            }
        }
        try {
            val info = pm.getApplicationInfo(packageName, 0)
            sized(info.loadIcon(pm))?.let { return it }
            sized(pm.getApplicationIcon(info))?.let { return it }
        } catch (e: Exception) { /* Fall through to the package lookup. */ }
        return try {
            sized(pm.getApplicationIcon(packageName))
        } catch (e: Exception) { null }
    }

    /**
     * Round 17 item 105: loads real icons on demand for packages
     * the Apps list does not cover. The Apps list only holds apps
     * with a launch intent, so the system launcher ("System Home
     * Screen" in the usage list) and uninstalled platform apps
     * (Facebook Lite when only Facebook is installed) never got
     * an icon and fell back to a letter tile. The report screens
     * call this with the packages they show, and the icons land
     * in allAppIcons for the rows to use.
     */
    fun ensureAppIcons(packageNames: Collection<String>) {
        val missing = packageNames.filter { it.isNotBlank() && it !in _state.value.allAppIcons }
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val pm = getApplication<Application>().packageManager
                missing.mapNotNull { pkg ->
                    loadAppIconBitmap(pm, pkg)?.let { pkg to it }
                }.toMap()
            }
            if (loaded.isNotEmpty()) {
                _state.update { it.copy(allAppIcons = it.allAppIcons + loaded) }
            }
        }
    }

    /** Round 17 item 105: the package of the current home
     * launcher, from the HOME intent, so the "System Home Screen"
     * usage row can show the launcher's real icon. */
    fun resolveHomePackage(): String? {
        return try {
            val pm = getApplication<Application>().packageManager
            val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME)
            val resolved = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName
        } catch (e: Exception) { null }
    }

    /**
     * Real installed apps from PackageManager (PRD FR-15). Only apps
     * with a launcher icon are listed, system apps are marked. Runs
     * on Dispatchers.IO so the list never blocks the UI. Blocked
     * state comes from blockedPackages, minutes from real usage
     * when it has been loaded.
     */
    fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                val pm = getApplication<Application>().packageManager
                val minutesByPackage = _state.value.topApps.associate { it.packageName to it.minutes }
                val blocked = _state.value.blockedPackages
                try {
                    pm.getInstalledApplications(PackageManager.GET_META_DATA)
                        .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                        .map { info ->
                            val label = try {
                                pm.getApplicationLabel(info).toString()
                            } catch (e: Exception) { info.packageName }
                            // Item 41: the real brand icon from
                            // PackageManager, so the Apps rows show
                            // the YouTube, TikTok, Instagram and
                            // other icons exactly as the reference
                            // screens do, not an initial letter.
                            // Root cause found in the build Azhar
                            // Bhai tested (Run #59): this loader
                            // never called getApplicationIcon at
                            // all, so every row fell back to the
                            // initial letter.
                            val iconBitmap = loadAppIconBitmap(pm, info.packageName)
                            InstalledAppUi(
                                packageName = info.packageName,
                                appName = label,
                                minutes = minutesByPackage[info.packageName] ?: 0,
                                blocked = info.packageName in blocked,
                                isSystem = (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                                icon = iconBitmap
                            )
                        }
                        .sortedBy { it.appName.lowercase() }
                } catch (e: Exception) {
                    emptyList()
                }
            }
            if (apps.isNotEmpty()) _state.update { it.copy(installedApps = apps) }
        }
    }

    /**
     * Real usage from UsageStats (PRD FR-10). Replaces the sample
     * top-apps list only when UsageStats actually returns minutes.
     * When Usage Access is not granted the query returns nothing and
     * the sample list stays, labelled as sample in the UI.
     */
    fun loadUsageToday() {
        viewModelScope.launch {
            val helper = UsageStatsHelper(getApplication())
            val usage = withContext(Dispatchers.IO) {
                try { helper.todayUsage() } catch (e: Exception) { emptyList() }
            }
            // Round 18 item 113: when UsageStats returns nothing,
            // clear the shown numbers instead of leaving stale
            // ones on screen. The old code returned early here, so
            // yesterday's numbers (or numbers from before Usage
            // Access was revoked) stayed on Screen Time as if they
            // were today's. Empty means no verified usage today:
            // the screen then honestly shows its "no usage yet"
            // state. The stored daily rows are replaced on the
            // next successful load.
            if (usage.isEmpty()) {
                _state.update { s ->
                    s.copy(
                        topApps = emptyList(),
                        usedMinutesToday = 0,
                        usedSecondsToday = 0,
                        lastSeenMillis = System.currentTimeMillis()
                    )
                }
                return@launch
            }
            val foreground = withContext(Dispatchers.IO) {
                try { helper.foregroundPackage() } catch (e: Exception) { null }
            }
            val pm = getApplication<Application>().packageManager
            val foregroundName = foreground?.let {
                // Round 10 item 75: never show a raw package name
                // as the current app name.
                try { pm.getApplicationLabel(pm.getApplicationInfo(it, 0)).toString() } catch (e: Exception) { AppNames.cleanPackageName(it) }
            }
            val blocked = _state.value.blockedPackages
            _state.update { s ->
                s.copy(
                    topApps = usage.take(10).map {
                        AppUsageUi(it.packageName, it.appName, it.minutes, it.packageName in blocked, it.seconds)
                    },
                    installedApps = s.installedApps.map { app ->
                        val minutes = usage.firstOrNull { u -> u.packageName == app.packageName }?.minutes ?: app.minutes
                        app.copy(minutes = minutes)
                    },
                    usedMinutesToday = usage.sumOf { it.minutes },
                    // Round 18 item 113: the exact total, from
                    // per-app seconds, not from truncated minutes.
                    usedSecondsToday = usage.sumOf { it.seconds },
                    usageSource = "REAL",
                    currentAppPackage = foreground,
                    currentAppName = foregroundName,
                    lastSeenMillis = System.currentTimeMillis()
                )
            }
            // Persist today's real usage as DailyUsage rows for the
            // current subject, the selected child or "self" when no
            // child exists, so the weekly report is built from real
            // stored usage instead of staying empty forever. The
            // row id is stable per subject, day and app, so the
            // upsert replaces today's row instead of duplicating
            // it on every load.
            val subjectId = _state.value.selectedChild?.id ?: ReelsSettings.SELF_ID
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(java.util.Date())
            val rows = usage.map {
                DailyUsage("$subjectId-$today-${it.packageName}", subjectId, today, it.packageName, it.minutes)
            }
            _state.update { s ->
                val kept = s.usageHistory.filterNot { it.childId == subjectId && it.date == today }
                s.copy(usageHistory = kept + rows)
            }
            withContext(Dispatchers.IO) {
                try { usageRepo.saveUsage(rows) } catch (e: Exception) { /* In-memory rows stay truthful. */ }
            }
            // Round 17 item 105: resolve the home launcher package
            // once, so the "System Home Screen" usage row shows the
            // launcher's real icon instead of an "S" letter tile.
            val homePkg = try { resolveHomePackage() } catch (e: Exception) { null }
            if (homePkg != null) {
                _state.update { it.copy(homePackage = homePkg) }
                ensureAppIcons(listOf(homePkg))
            }
            // Round 17 item 103: midnight reset runs on app open
            // too, so the reels count resets even if the worker has
            // not run yet today.
            withContext(Dispatchers.IO) {
                try { ReelsGate.rolloverIfNewDay(getApplication(), subjectId) } catch (e: Exception) { /* Reset is best effort. */ }
            }
            // Round 8 item 47: reconcile reels seconds from the
            // real UsageStats minutes when the app opens, so the
            // Reels screen shows the real time watched even when
            // the watch service was killed while reels were open.
            withContext(Dispatchers.IO) {
                try { ReelsGate.syncSecondsFromUsageStats(getApplication(), subjectId) } catch (e: Exception) { /* Reconcile is best effort. */ }
            }
            refreshWeeklyReport()
        }
    }

    /** Block or allow one installed app. Persists the rule in Room.
     * Round 7 item 43: with no child selected the rule belongs to
     * "self" and is stored under that subject. The old code
     * returned early with no child, so a block set on a phone with
     * no child was memory-only, lost on relaunch, and never seen by
     * the enforcer, which reads Room. */
    fun toggleInstalledAppBlocked(packageName: String) {
        val blocked = _state.value.blockedPackages.contains(packageName)
        val next = if (blocked) {
            _state.value.blockedPackages - packageName
        } else {
            _state.value.blockedPackages + packageName
        }
        _state.update { s ->
            s.copy(
                blockedPackages = next,
                installedApps = s.installedApps.map {
                    if (it.packageName == packageName) it.copy(blocked = !blocked) else it
                },
                topApps = s.topApps.map {
                    if (it.packageName == packageName) it.copy(blocked = !blocked) else it
                }
            )
        }
        viewModelScope.launch {
            try {
                val subjectId = _state.value.selectedChild?.id ?: ReelsSettings.SELF_ID
                val app = _state.value.installedApps.firstOrNull { it.packageName == packageName }
                // Keep any per-app limit already stored for this
                // app: the old upsert wrote null and silently
                // removed the limit when an app was blocked.
                val existing = db.appRuleDao().getRule(packageName)
                db.appRuleDao().upsert(
                    kidfort.rarestudio.com.data.local.AppRule(
                        packageName, subjectId,
                        // Round 10 item 75: never store a raw
                        // package name as the app name in a rule.
                        existing?.appName ?: app?.appName ?: AppNames.cleanPackageName(packageName),
                        !blocked, existing?.dailyLimitMinutes
                    )
                )
            } catch (e: Exception) { /* In-memory state stays truthful. */ }
        }
    }

    /** Issues a new 6 digit pairing code, valid for 10 minutes. */
    fun generatePairingCode(): String {
        val code = (100000..999999).random().toString()
        _state.update { it.copy(pairingCode = code, pairingCreatedMillis = System.currentTimeMillis()) }
        // Round 9 item 61: publish the pairing to Firestore, so
        // the child phone can claim it by code and learn the
        // parentUid and childId. No signed-in parent means
        // local-only pairing, as before.
        viewModelScope.launch {
            try {
                val parentUid = FirebaseLocationSync.currentUid() ?: return@launch
                val child = _state.value.selectedChild ?: return@launch
                FirebaseLocationSync.publishPairing(
                    code, parentUid, child.id, child.name,
                    PairingCode.expiresAt(System.currentTimeMillis())
                )
            } catch (e: Exception) { /* Local-only pairing still works. */ }
        }
        return code
    }

    /**
     * Round 9 item 61: claims a pairing code on the child phone.
     * On success the pairing link is stored in DataStore, so this
     * phone syncs its location to that parent. Calls [onResult]
     * with true when the code was real, false when it was not
     * found or expired.
     */
    fun claimPairingCode(code: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val claim = FirebaseLocationSync.claimPairing(code)
                if (claim == null) {
                    onResult(false)
                    return@launch
                }
                KidFortPreferences(getApplication()).setPairingLink(claim.parentUid, claim.childId)
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    /** Seconds left before the current pairing code expires, 0 or less when expired. */
    fun pairingSecondsLeft(nowMillis: Long = System.currentTimeMillis()): Long {
        val created = _state.value.pairingCreatedMillis
        if (_state.value.pairingCode == null || created == 0L) return 0
        val left = (PairingCode.expiresAt(created) - nowMillis) / 1000
        return if (left < 0) 0 else left
    }

    // Live View / screen mirroring request state. The request is
    // stored locally and queued for sync; the child must accept the
    // system screen-share prompt before anything is shared.
    fun requestLiveView() {
        _state.update { it.copy(liveViewStatus = LiveViewStatus.REQUESTED) }
        _state.value.selectedChild?.let { queueSync(it.id, "LIVE_VIEW", "REQUESTED") }
    }

    // Item 31: stopping Live View must also stop the capture
    // service and clear the last frame, otherwise the service
    // kept capturing after the parent pressed Stop.
    fun cancelLiveView() {
        _state.update { it.copy(liveViewStatus = LiveViewStatus.NOT_REQUESTED) }
        try {
            ScreenMirrorService.stop(getApplication())
        } catch (e: Exception) { /* Service was not running. */ }
        LiveFrameStore.clear()
    }
    fun setLiveViewStatus(status: LiveViewStatus) = _state.update { it.copy(liveViewStatus = status) }

    fun addZone(name: String, radiusMeters: Float, latitude: Double = 0.0, longitude: Double = 0.0) {
        val zone = ZoneUi(UUID.randomUUID().toString(), name, radiusMeters, latitude, longitude)
        _state.update { it.copy(zones = it.zones + zone) }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.zoneDao().upsert(SafeZone(zone.id, child.id, name, latitude, longitude, radiusMeters))
                // Round 9 item 61: the zone also syncs to Firebase,
                // so the child phone and the parent phone agree.
                val parentUid = FirebaseLocationSync.currentUid() ?: return@launch
                FirebaseLocationSync.pushZone(
                    parentUid, child.id, zone.id, name, radiusMeters, latitude, longitude
                )
            } catch (e: Exception) { }
        }
    }

    fun editZone(id: String, name: String, radiusMeters: Float, latitude: Double, longitude: Double) {
        _state.update { s ->
            s.copy(zones = s.zones.map {
                if (it.id == id) it.copy(name = name, radiusMeters = radiusMeters, latitude = latitude, longitude = longitude) else it
            })
        }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.zoneDao().upsert(SafeZone(id, child.id, name, latitude, longitude, radiusMeters))
                val parentUid = FirebaseLocationSync.currentUid() ?: return@launch
                FirebaseLocationSync.pushZone(
                    parentUid, child.id, id, name, radiusMeters, latitude, longitude
                )
            } catch (e: Exception) { }
        }
    }

    /** Round 9 item 61: deleting a zone also deletes it from Firebase. */
    fun deleteZone(id: String) {
        _state.update { it.copy(zones = it.zones.filterNot { z -> z.id == id }) }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                val parentUid = FirebaseLocationSync.currentUid() ?: return@launch
                FirebaseLocationSync.deleteZone(parentUid, child.id, id)
            } catch (e: Exception) { }
        }
    }

    /** Check a location against all zones. Enter/leave creates a real alert in state and Room. */
    fun checkGeofence(latitude: Double, longitude: Double, wasInsideByZone: Map<String, Boolean>) {
        val child = _state.value.selectedChild ?: return
        _state.value.zones.forEach { zone ->
            val inside = GeofenceLogic.isInside(latitude, longitude, zone.latitude, zone.longitude, zone.radiusMeters)
            val event = GeofenceLogic.zoneEvent(wasInsideByZone[zone.id] ?: false, inside)
            if (event != GeofenceLogic.ZoneEvent.NONE) {
                val alert = AlertEntity(
                    UUID.randomUUID().toString(), child.id, "GEOFENCE",
                    if (event == GeofenceLogic.ZoneEvent.ENTERED) s(R.string.entered_0, zone.name) else s(R.string.left_0, zone.name),
                    if (event == GeofenceLogic.ZoneEvent.ENTERED) s(R.string.entered_safe_zone_0, zone.name) else s(R.string.left_safe_zone_0, zone.name),
                    System.currentTimeMillis(), latitude, longitude
                )
                _state.update { it.copy(alerts = listOf(alert) + it.alerts) }
                viewModelScope.launch { try { db.alertDao().insert(alert) } catch (e: Exception) { } }
            }
        }
    }

    fun addLocationPoint(latitude: Double, longitude: Double, date: String, timestampMillis: Long) {
        val child = _state.value.selectedChild ?: return
        val point = LocationPoint(UUID.randomUUID().toString(), child.id, date, latitude, longitude, timestampMillis)
        _state.update { it.copy(locationHistory = it.locationHistory + point) }
        viewModelScope.launch { try { locationRepo.addPoint(point) } catch (e: Exception) { } }
    }

    fun recordUsage(date: String, packageName: String, minutes: Int) {
        val child = _state.value.selectedChild ?: return
        val row = DailyUsage(UUID.randomUUID().toString(), child.id, date, packageName, minutes)
        _state.update { it.copy(usageHistory = it.usageHistory + row) }
        viewModelScope.launch { try { usageRepo.saveUsage(listOf(row)) } catch (e: Exception) { } }
        refreshWeeklyReport()
    }

    fun refreshWeeklyReport() {
        val s = _state.value
        // The report belongs to the selected child, or to the
        // person using this phone themselves when no child exists.
        val subjectId = s.selectedChild?.id ?: ReelsSettings.SELF_ID
        // Round 8 item 50: app names come from the real installed
        // apps list first, so the report shows real names, never a
        // package name when an app is not in the top list.
        val appNames = s.installedApps.associate { it.packageName to it.appName } +
            s.topApps.associate { it.packageName to it.appName }
        val report = Reports.generateWeeklyReport(subjectId, s.usageHistory, s.alerts, s.blockedAttempts, appNames)
        _state.update { it.copy(weeklyReport = report) }
        // Round 10 item 81: reels by platform. The per-platform
        // rows come from real UsageStats foreground seconds today,
        // one row per platform (TikTok, Facebook, Facebook Lite,
        // YouTube), so the report shows how many reels were
        // watched on each. The count is the same 30 second estimate
        // the Reels screen uses, and the limit is the shared reels
        // limit for the quota status.
        viewModelScope.launch {
            try {
                val secondsByPackage = withContext(Dispatchers.IO) {
                    UsageStatsHelper(getApplication()).todayUsageSeconds()
                }
                val reels = ReelsSettings(getApplication())
                val limit = reels.limit(subjectId)
                fun row(id: String, name: String, primary: String, packages: List<String>): PlatformReels {
                    val seconds = packages.sumOf { secondsByPackage[it] ?: 0 }
                    return PlatformReels(id, name, primary, seconds / 30, seconds / 60)
                }
                val rows = listOf(
                    row("tiktok", "TikTok", "com.zhiliaoapp.musically", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.aweme")),
                    row("facebook", "Facebook", "com.facebook.katana", listOf("com.facebook.katana")),
                    row("facebook_lite", "Facebook Lite", "com.facebook.lite", listOf("com.facebook.lite")),
                    row("youtube", "YouTube", "com.google.android.youtube", listOf("com.google.android.youtube"))
                )
                _state.update {
                    it.copy(
                        weeklyPlatformReels = rows,
                        weeklyReelsTotal = rows.sumOf { r -> r.reelsWatched },
                        weeklyReelsLimit = limit
                    )
                }
            } catch (e: Exception) { /* No Usage Access: the report keeps working without the reels rows. */ }
        }
    }

    fun recordBlockedAttempt() {
        _state.update { it.copy(blockedAttempts = it.blockedAttempts + 1) }
        refreshWeeklyReport()
    }

    fun submitInstallRequest(appName: String, packageName: String) {
        val child = _state.value.selectedChild ?: return
        val request = InstallRequest(UUID.randomUUID().toString(), child.id, appName, packageName, "PENDING", System.currentTimeMillis())
        _state.update { it.copy(installRequests = listOf(request) + it.installRequests) }
        viewModelScope.launch {
            try { installRepo.submitRequest(child.id, appName, packageName) } catch (e: Exception) { }
            queueSync(child.id, "REQUEST", request.id)
        }
    }

    fun approveInstallRequest(id: String) {
        _state.update { s -> s.copy(installRequests = s.installRequests.map { if (it.id == id) it.copy(status = "APPROVED") else it }) }
        viewModelScope.launch { try { installRepo.approve(id) } catch (e: Exception) { } }
    }

    fun rejectInstallRequest(id: String) {
        _state.update { s -> s.copy(installRequests = s.installRequests.map { if (it.id == id) it.copy(status = "REJECTED") else it }) }
        viewModelScope.launch { try { installRepo.reject(id) } catch (e: Exception) { } }
    }

    fun queueSync(childId: String, type: String, payload: String) {
        viewModelScope.launch {
            try {
                val item = syncRepo.queue(childId, type, payload)
                _state.update { it.copy(syncQueue = it.syncQueue + item) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(syncQueue = it.syncQueue + SyncQueueItem(UUID.randomUUID().toString(), childId, type, payload, System.currentTimeMillis(), false))
                }
            }
        }
    }

    /**
     * Adds a child and stores it in Room. The old version only
     * updated in-memory state, so the child was lost on relaunch
     * and enforcement, which reads Room, saw no child at all:
     * no daily limit, no app block and no per-app limit could
     * ever be enforced.
     */
    fun addChild(name: String, age: Int) {
        if (!_state.value.canAddChildNow) return
        val child = ChildProfile(id = UUID.randomUUID().toString(), name = name, age = age)
        _state.update { it.copy(children = it.children + child, selectedChildId = child.id) }
        viewModelScope.launch {
            try { db.childDao().upsert(child) } catch (e: Exception) { }
        }
    }

    /**
     * Selects a child by id. Unknown ids are ignored, so a stale id
     * can never select a child that does not exist. The Children
     * screen calls this when the parent taps a child; the added
     * child becomes the selected child in addChild.
     */
    fun selectChild(id: String) {
        if (_state.value.children.any { it.id == id }) {
            _state.update { it.copy(selectedChildId = id) }
        }
    }

    fun markAlertRead(id: String) {
        _state.update { it.copy(alerts = it.alerts.map { a -> if (a.id == id) a.copy(isRead = true) else a }) }
    }

    fun addTamperAlert(reason: UninstallProtection.TamperReason) {
        val child = _state.value.selectedChild ?: return
        val alert = AlertEntity(
            UUID.randomUUID().toString(), child.id, "TAMPER",
            UninstallProtection.tamperTitle(reason),
            s(R.string.protection_was_weakened_on_the_child_phone_ch),
            System.currentTimeMillis()
        )
        _state.update { it.copy(alerts = listOf(alert) + it.alerts) }
        AlertNotifier.postAlert(
            getApplication(), child.id, "TAMPER", alert.title, alert.message
        )
        viewModelScope.launch {
            try { db.alertDao().insert(alert) } catch (e: Exception) { }
            queueSync(child.id, "ALERT", alert.id)
        }
    }

    /** Low-battery check. Alerts once per episode, at below 15 percent. */
    fun checkBattery(levelPercent: Int) {
        val s = _state.value
        val child = s.selectedChild ?: return
        if (!Battery.shouldAlert(levelPercent, s.lowBatteryAlerted)) return
        val alert = AlertEntity(
            UUID.randomUUID().toString(), child.id, "LOW_BATTERY",
            s(R.string.low_battery), s(R.string.child_phone_battery_is_below_15_percent),
            System.currentTimeMillis()
        )
        _state.update { it.copy(alerts = listOf(alert) + it.alerts, lowBatteryAlerted = true) }
    }

    fun resetLowBatteryAlert() = _state.update { it.copy(lowBatteryAlerted = false) }

    // No setPlan function exists on purpose. A plan must only change
    // when Google Play Billing confirms a real purchase, or the owner
    // API confirms a real grant. A local setter that flips the plan
    // without payment used to grant paid plans for free from the
    // Subscription screen, so it was removed. Do not add a local
    // plan setter back: wire Play Billing first, then grant the plan
    // from the verified purchase only.

    fun addSosAlert() {
        val child = _state.value.selectedChild ?: return
        val alert = AlertEntity(
            id = UUID.randomUUID().toString(), childId = child.id, type = "SOS",
            title = s(R.string.sos_alert), message = s(R.string.sos_was_pressed_location_is_being_shared_with),
            timestampMillis = System.currentTimeMillis()
        )
        _state.update { it.copy(alerts = listOf(alert) + it.alerts) }
        // Local delivery, Milestone 2: a system notification on
        // this phone plus the alert row. Remote delivery to a
        // parent on another phone still needs the backend.
        AlertNotifier.postAlert(
            getApplication(), child.id, "SOS", alert.title, alert.message
        )
        viewModelScope.launch {
            try { db.alertDao().insert(alert) } catch (e: Exception) { }
            queueSync(child.id, "SOS", alert.id)
        }
    }

    /** Loads the stored location trail so the Location screen shows real points, not a placeholder. */
    fun loadLocationHistory() {
        viewModelScope.launch {
            val child = _state.value.selectedChild ?: return@launch
            val points = try {
                locationRepo.historyForChild(child.id)
            } catch (e: Exception) { return@launch }
            _state.update {
                it.copy(
                    locationHistory = points,
                    lastSeenMillis = points.lastOrNull()?.timestampMillis ?: it.lastSeenMillis
                )
            }
        }
    }

    private var locationSyncJob: Job? = null

    /**
     * Round 9 item 61: starts listening to the child live
     * location, safe zones and trail on Firebase for the selected
     * child. No signed-in parent means no sync: the screen keeps
     * showing the local Room points. Safe to call repeatedly: the
     * old listeners are cancelled first. The synced trail only
     * replaces the local trail when it is non-empty, so an empty
     * Firestore history never wipes points already stored on
     * this phone.
     */
    fun startLocationSync() {
        locationSyncJob?.cancel()
        val child = _state.value.selectedChild ?: return
        val parentUid = FirebaseLocationSync.currentUid() ?: return
        _state.update { it.copy(firebaseSyncActive = true) }
        locationSyncJob = viewModelScope.launch {
            launch {
                try {
                    FirebaseLocationSync.observeLocation(parentUid, child.id).collect { point ->
                        _state.update { it.copy(syncedLocation = point) }
                    }
                } catch (e: Exception) { /* Listener died: local points stay. */ }
            }
            launch {
                try {
                    FirebaseLocationSync.observeZones(parentUid, child.id).collect { synced ->
                        _state.update { state ->
                            val merged = (state.zones + synced.map {
                                ZoneUi(it.id, it.name, it.radiusMeters, it.latitude, it.longitude)
                            }).distinctBy { it.id }
                            state.copy(zones = merged, syncedZones = synced)
                        }
                    }
                } catch (e: Exception) { /* Ignore. */ }
            }
            launch {
                try {
                    FirebaseLocationSync.observeHistory(parentUid, child.id).collect { points ->
                        if (points.isEmpty()) return@collect
                        val mapped = points.map {
                            LocationPoint(
                                id = "sync-" + it.timestampMillis,
                                childId = child.id,
                                date = java.time.LocalDate.ofInstant(
                                    java.time.Instant.ofEpochMilli(it.timestampMillis),
                                    java.time.ZoneId.systemDefault()
                                ).toString(),
                                latitude = it.latitude,
                                longitude = it.longitude,
                                timestampMillis = it.timestampMillis
                            )
                        }.sortedBy { it.timestampMillis }
                        _state.update {
                            it.copy(
                                locationHistory = mapped,
                                lastSeenMillis = mapped.lastOrNull()?.timestampMillis ?: it.lastSeenMillis
                            )
                        }
                    }
                } catch (e: Exception) { /* Ignore. */ }
            }
        }
    }
}
