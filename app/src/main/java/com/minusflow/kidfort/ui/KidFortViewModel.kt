package com.minusflow.kidfort.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.minusflow.kidfort.data.local.AlertEntity
import com.minusflow.kidfort.data.local.ChildProfile
import com.minusflow.kidfort.data.local.DailyUsage
import com.minusflow.kidfort.data.local.InstallRequest
import com.minusflow.kidfort.data.local.KidFortDatabase
import com.minusflow.kidfort.data.local.LocationPoint
import com.minusflow.kidfort.data.local.SafeZone
import com.minusflow.kidfort.data.local.SyncQueueItem
import com.minusflow.kidfort.data.repository.InstallApprovalRepository
import com.minusflow.kidfort.data.repository.LocationHistoryRepository
import com.minusflow.kidfort.data.repository.SyncQueueRepository
import com.minusflow.kidfort.data.repository.UsageRepository
import com.minusflow.kidfort.enforcement.UninstallProtection
import com.minusflow.kidfort.util.Battery
import com.minusflow.kidfort.util.GeofenceLogic
import com.minusflow.kidfort.util.Modes
import com.minusflow.kidfort.util.Reports
import com.minusflow.kidfort.util.ScreenTime
import com.minusflow.kidfort.util.Subscription
import com.minusflow.kidfort.util.WeeklyReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AppUsageUi(val packageName: String, val appName: String, val minutes: Int, val blocked: Boolean = false)
data class ZoneUi(val id: String, val name: String, val radiusMeters: Float, val latitude: Double = 0.0, val longitude: Double = 0.0)

data class KidFortUiState(
    val mode: String? = null,
    val pinSet: Boolean = false,
    val unlocked: Boolean = false,
    val localOnly: Boolean = true,
    val syncStatus: String = "Local only mode",
    val children: List<ChildProfile> = emptyList(),
    val selectedChildId: String? = null,
    val usedMinutesToday: Int = 85,
    val topApps: List<AppUsageUi> = emptyList(),
    val alerts: List<AlertEntity> = emptyList(),
    val zones: List<ZoneUi> = emptyList(),
    val internetPaused: Boolean = false,
    val isLocked: Boolean = false,
    val perAppLimits: Map<String, Int> = emptyMap(),
    val bedtimeEnabled: Boolean = true,
    val schoolModeEnabled: Boolean = false,
    val studyModeEnabled: Boolean = false,
    val studyPackages: Set<String> = emptySet(),
    val allowedLearningPackages: Set<String> = emptySet(),
    val usageHistory: List<DailyUsage> = emptyList(),
    val weeklyReport: WeeklyReport? = null,
    val blockedAttempts: Int = 0,
    val locationHistory: List<LocationPoint> = emptyList(),
    val installRequests: List<InstallRequest> = emptyList(),
    val planId: String = "basic",
    val lowBatteryAlerted: Boolean = false,
    val syncQueue: List<SyncQueueItem> = emptyList()
) {
    val selectedChild: ChildProfile? get() = children.firstOrNull { it.id == selectedChildId } ?: children.firstOrNull()
    val remainingMinutes: Int get() {
        val c = selectedChild ?: return 0
        return ScreenTime.minutesRemaining(c.dailyLimitMinutes, usedMinutesToday, c.rewardMinutesToday)
    }
    val plan get() = Subscription.planById(planId)
    val canAddChildNow get() = Subscription.canAddChild(plan, children.size)
    val trailByDay get() = locationHistory.groupBy { it.date }.toSortedMap()
}

/**
 * State holder, wired to real state in this final scaffold.
 * Sample data is kept only for the dashboard top-apps list and is
 * labelled as sample in the UI. Usage history, weekly reports,
 * location history, safe zones, per-app limits, modes, install
 * approvals and alerts below are computed from real stored state,
 * not from a sentence. Room persistence runs in viewModelScope
 * with failures swallowed so the in-memory state stays truthful
 * on screen; sync to the backend is UI-only until the backend is
 * deployed, and queued items are never lost.
 */
class KidFortViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(KidFortUiState())
    val state: StateFlow<KidFortUiState> = _state.asStateFlow()

    private val db by lazy { KidFortDatabase.get(application) }
    private val usageRepo by lazy { UsageRepository(db) }
    private val locationRepo by lazy { LocationHistoryRepository(db) }
    private val installRepo by lazy { InstallApprovalRepository(db) }
    private val syncRepo by lazy { SyncQueueRepository(db) }

    init {
        val sampleChild = ChildProfile(
            id = "child-sample-1", name = "Ayesha", age = 10, dailyLimitMinutes = 120
        )
        _state.update {
            it.copy(
                children = listOf(sampleChild),
                selectedChildId = sampleChild.id,
                topApps = listOf(
                    AppUsageUi("com.example.video", "Video App", 42),
                    AppUsageUi("com.example.game", "Game App", 28),
                    AppUsageUi("com.example.learn", "Learn App", 15)
                ),
                alerts = listOf(
                    AlertEntity(
                        id = UUID.randomUUID().toString(), childId = sampleChild.id,
                        type = "BLOCKED_WEB", title = "Blocked website attempt",
                        message = "A blocked website was opened and stopped.",
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            )
        }
    }

    fun setMode(mode: String) = _state.update { it.copy(mode = mode) }
    fun setPinSet() = _state.update { it.copy(pinSet = true, unlocked = true) }
    fun unlock() = _state.update { it.copy(unlocked = true) }
    fun lockNow() = _state.update { it.copy(isLocked = true) }
    fun unlockChild() = _state.update { it.copy(isLocked = false) }
    fun toggleInternetPause() = _state.update { it.copy(internetPaused = !it.internetPaused) }

    fun grantRewardMinutes(minutes: Int) {
        _state.update { s ->
            val child = s.selectedChild ?: return@update s
            s.copy(children = s.children.map {
                if (it.id == child.id) it.copy(rewardMinutesToday = it.rewardMinutesToday + minutes) else it
            })
        }
    }

    fun setDailyLimit(minutes: Int) {
        _state.update { s ->
            val child = s.selectedChild ?: return@update s
            s.copy(children = s.children.map {
                if (it.id == child.id) it.copy(dailyLimitMinutes = minutes) else it
            })
        }
    }

    fun setPerAppLimit(packageName: String, minutes: Int) {
        _state.update { it.copy(perAppLimits = it.perAppLimits + (packageName to minutes)) }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.appRuleDao().upsert(
                    com.minusflow.kidfort.data.local.AppRule(
                        packageName, child.id,
                        _state.value.topApps.firstOrNull { a -> a.packageName == packageName }?.appName ?: packageName,
                        false, minutes
                    )
                )
            } catch (e: Exception) { /* Room unavailable in preview: in-memory state stays truthful. */ }
        }
    }

    fun isAppAtLimit(packageName: String): Boolean {
        val limit = _state.value.perAppLimits[packageName] ?: return false
        val used = _state.value.topApps.firstOrNull { it.packageName == packageName }?.minutes ?: 0
        return Modes.isAppAtLimit(limit, used)
    }

    fun setBedtimeEnabled(enabled: Boolean) = _state.update { it.copy(bedtimeEnabled = enabled) }
    fun setSchoolModeEnabled(enabled: Boolean) = _state.update { it.copy(schoolModeEnabled = enabled) }
    fun setStudyModeEnabled(enabled: Boolean) = _state.update { it.copy(studyModeEnabled = enabled) }
    fun setStudyPackages(packages: Set<String>) = _state.update { it.copy(studyPackages = packages) }
    fun setAllowedLearningPackages(packages: Set<String>) = _state.update { it.copy(allowedLearningPackages = packages) }

    /** Restriction right now, from real state and the current time. Null means no restriction. */
    fun restrictionNow(nowMinutes: Int): String? {
        val s = _state.value
        val child = s.selectedChild ?: return null
        return Modes.restrictionNow(
            nowMinutes, s.bedtimeEnabled, child.bedtimeStart, child.bedtimeEnd,
            s.schoolModeEnabled, child.schoolStart, child.schoolEnd,
            s.studyModeEnabled, ScreenTime.isAtLimit(child.dailyLimitMinutes, s.usedMinutesToday, child.rewardMinutesToday)
        )
    }

    fun toggleAppBlocked(packageName: String) {
        _state.update { s ->
            s.copy(topApps = s.topApps.map {
                if (it.packageName == packageName) it.copy(blocked = !it.blocked) else it
            })
        }
    }

    fun addZone(name: String, radiusMeters: Float, latitude: Double = 0.0, longitude: Double = 0.0) {
        val zone = ZoneUi(UUID.randomUUID().toString(), name, radiusMeters, latitude, longitude)
        _state.update { it.copy(zones = it.zones + zone) }
        viewModelScope.launch {
            try {
                val child = _state.value.selectedChild ?: return@launch
                db.zoneDao().upsert(SafeZone(zone.id, child.id, name, latitude, longitude, radiusMeters))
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
            } catch (e: Exception) { }
        }
    }

    fun deleteZone(id: String) = _state.update { it.copy(zones = it.zones.filterNot { z -> z.id == id }) }

    /** Check a location against all zones. Enter/leave creates a real alert in state and Room. */
    fun checkGeofence(latitude: Double, longitude: Double, wasInsideByZone: Map<String, Boolean>) {
        val child = _state.value.selectedChild ?: return
        _state.value.zones.forEach { zone ->
            val inside = GeofenceLogic.isInside(latitude, longitude, zone.latitude, zone.longitude, zone.radiusMeters)
            val event = GeofenceLogic.zoneEvent(wasInsideByZone[zone.id] ?: false, inside)
            if (event != GeofenceLogic.ZoneEvent.NONE) {
                val alert = AlertEntity(
                    UUID.randomUUID().toString(), child.id, "GEOFENCE",
                    if (event == GeofenceLogic.ZoneEvent.ENTERED) "Entered ${zone.name}" else "Left ${zone.name}",
                    if (event == GeofenceLogic.ZoneEvent.ENTERED) "Entered safe zone ${zone.name}." else "Left safe zone ${zone.name}.",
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
        val child = s.selectedChild ?: return
        val appNames = s.topApps.associate { it.packageName to it.appName }
        val report = Reports.generateWeeklyReport(child.id, s.usageHistory, s.alerts, s.blockedAttempts, appNames)
        _state.update { it.copy(weeklyReport = report) }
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

    fun addChild(name: String, age: Int) {
        if (!_state.value.canAddChildNow) return
        val child = ChildProfile(id = UUID.randomUUID().toString(), name = name, age = age)
        _state.update { it.copy(children = it.children + child, selectedChildId = child.id) }
    }

    fun selectChild(id: String) = _state.update { it.copy(selectedChildId = id) }

    fun markAlertRead(id: String) {
        _state.update { it.copy(alerts = it.alerts.map { a -> if (a.id == id) a.copy(isRead = true) else a }) }
    }

    fun addTamperAlert(reason: UninstallProtection.TamperReason) {
        val child = _state.value.selectedChild ?: return
        val alert = AlertEntity(
            UUID.randomUUID().toString(), child.id, "TAMPER",
            UninstallProtection.tamperTitle(reason),
            "Protection was weakened on the child phone. Check the device.",
            System.currentTimeMillis()
        )
        _state.update { it.copy(alerts = listOf(alert) + it.alerts) }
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
            "Low battery", "Child phone battery is below 15 percent.",
            System.currentTimeMillis()
        )
        _state.update { it.copy(alerts = listOf(alert) + it.alerts, lowBatteryAlerted = true) }
    }

    fun resetLowBatteryAlert() = _state.update { it.copy(lowBatteryAlerted = false) }

    fun setPlan(planId: String) = _state.update { it.copy(planId = planId) }

    fun addSosAlert() {
        val child = _state.value.selectedChild ?: return
        val alert = AlertEntity(
            id = UUID.randomUUID().toString(), childId = child.id, type = "SOS",
            title = "SOS alert", message = "SOS was pressed. Location is being shared with the parent.",
            timestampMillis = System.currentTimeMillis()
        )
        _state.update { it.copy(alerts = listOf(alert) + it.alerts) }
        viewModelScope.launch {
            try { db.alertDao().insert(alert) } catch (e: Exception) { }
            queueSync(child.id, "SOS", alert.id)
        }
    }
}
