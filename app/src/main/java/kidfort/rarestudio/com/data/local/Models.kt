package kidfort.rarestudio.com.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A child profile. Plan cap (1, 3 or 5) is enforced in the repository. */
@Entity(tableName = "children")
data class ChildProfile(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val dailyLimitMinutes: Int = 120,
    val bedtimeStart: String = "21:00",
    val bedtimeEnd: String = "07:00",
    val schoolModeEnabled: Boolean = false,
    val schoolStart: String = "08:00",
    val schoolEnd: String = "15:00",
    val webFilterEnabled: Boolean = true,
    val locationEnabled: Boolean = true,
    val isLocked: Boolean = false,
    val internetPaused: Boolean = false,
    val rewardMinutesToday: Int = 0
)

/** One day of usage for one child, stored so weekly reports have real data. */
@Entity(tableName = "daily_usage")
data class DailyUsage(
    @PrimaryKey val id: String,
    val childId: String,
    val date: String, // yyyy-MM-dd
    val packageName: String,
    val minutesUsed: Int
)

/** Alerts shown in the parent Alerts feed. Generated on device from KidFort rules only. */
@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val type: String, // SOS, GEOFENCE, BLOCKED_WEB, TAMPER, LOW_BATTERY
    val title: String,
    val message: String,
    val timestampMillis: Long,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isRead: Boolean = false,
    val synced: Boolean = false
)

/** A safe zone created by the parent. No hardcoded zones: empty list is valid. */
@Entity(tableName = "safe_zones")
data class SafeZone(
    @PrimaryKey val id: String,
    val childId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float
)

/** Blocked or allowed app entry, from the real installed-apps list. */
@Entity(tableName = "app_rules")
data class AppRule(
    @PrimaryKey val packageName: String,
    val childId: String,
    val appName: String,
    val blocked: Boolean,
    val dailyLimitMinutes: Int? = null
)

/** Pairing code record. Codes are single use and expire after 10 minutes. */
@Entity(tableName = "pairing_codes")
data class PairingCode(
    @PrimaryKey val code: String,
    val childId: String,
    val createdMillis: Long,
    val expiresMillis: Long,
    val used: Boolean = false
)

/** One stored location point for one child, grouped by day for the trail view (PRD FR-31). */
@Entity(tableName = "location_history")
data class LocationPoint(
    @PrimaryKey val id: String,
    val childId: String,
    val date: String, // yyyy-MM-dd
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long
)

/** A child request for a new app (PRD FR-17). Real app name and package, never guessed. */
@Entity(tableName = "install_requests")
data class InstallRequest(
    @PrimaryKey val id: String,
    val childId: String,
    val appName: String,
    val packageName: String,
    val status: String, // PENDING, APPROVED, REJECTED
    val timestampMillis: Long
)

/** Queued sync item (PRD Section 8). Failed sync never loses data: items stay queued and retry. */
@Entity(tableName = "sync_queue")
data class SyncQueueItem(
    @PrimaryKey val id: String,
    val childId: String,
    val type: String, // SOS, ALERT, USAGE, REQUEST, RULE
    val payload: String,
    val createdMillis: Long,
    val synced: Boolean = false
)
