package kidfort.rarestudio.com.enforcement

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager

/**
 * Reads real per-app minutes from Android UsageStats (PRD FR-10).
 * Requires Usage Access, granted by the parent through the guided
 * setup checklist. No usage data is read before that permission is granted.
 * UI-ONLY in Milestone 1: the helper is written, but the dashboard in
 * this milestone shows sample data clearly labelled as sample until the
 * helper is wired to Room and verified on a real device.
 */
class UsageStatsHelper(private val context: Context) {
    data class AppUsage(val packageName: String, val appName: String, val minutes: Int)

    fun hasUsageAccess(): Boolean {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now)
        // Without Usage Access the query returns an empty list, not null,
        // so an empty result means not granted. A non-empty result means
        // the system really returned usage data.
        return !stats.isNullOrEmpty()
    }

    fun todayUsage(): List<AppUsage> {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val start = now - 86_400_000L
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now) ?: return emptyList()
        val pm = context.packageManager
        return stats.filter { it.totalTimeInForeground > 0 }
            .mapNotNull { stat ->
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(stat.packageName, 0)).toString()
                } catch (e: PackageManager.NameNotFoundException) { stat.packageName }
                AppUsage(stat.packageName, label, (stat.totalTimeInForeground / 60_000L).toInt())
            }.sortedByDescending { it.minutes }
    }

    /**
     * The package currently in the foreground, from UsageEvents.
     * Walks the last 60 seconds of events and returns the package of
     * the most recent MOVE_TO_FOREGROUND event. Null when Usage
     * Access is not granted or no foreground event is recorded.
     */
    fun foregroundPackage(): String? {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - 60_000L, now) ?: return null
        var current: String? = null
        val event = android.app.usage.UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND) {
                current = event.packageName
            }
        }
        return current
    }
}
