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
    /**
     * Round 18 item 113: exact foreground seconds ride along
     * with the whole minutes. minutes stays truncated, because
     * the limit checks read it; seconds is the exact total the
     * Screen Time screen shows, so no app loses up to 59 seconds
     * to integer division any more.
     */
    data class AppUsage(val packageName: String, val appName: String, val minutes: Int, val seconds: Int = 0)

    fun hasUsageAccess(): Boolean {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now)
        // Without Usage Access the query returns an empty list, not null,
        // so an empty result means not granted. A non-empty result means
        // the system really returned usage data.
        return !stats.isNullOrEmpty()
    }

    /**
     * Real minutes used today, per package, from UsageStats.
     *
     * Round 7 item 44: the old query covered the last 24 hours
     * with INTERVAL_DAILY, so across midnight it returned two
     * rows per package (yesterday and today) and the list was
     * never grouped: the daily total double-counted and the
     * per-app map kept an arbitrary one of the two rows, so a
     * per-app limit could be under-counted while the daily limit
     * fired early. Now the window starts at midnight today and
     * the rows are summed per package, so one package has exactly
     * one entry with its real minutes today.
     */
    fun todayUsage(): List<AppUsage> {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calendar.timeInMillis, now)
            ?: return emptyList()
        val pm = context.packageManager
        // Round 17 item 103: day-boundary guard. The INTERVAL_DAILY
        // query can hand back the previous day's bucket as well, and
        // a row whose last use was before midnight is yesterday's
        // usage, not today's. Without this filter yesterday's
        // minutes were summed into today, so the daily numbers
        // never reset at midnight.
        val midnight = calendar.timeInMillis
        return stats.filter { it.totalTimeInForeground > 0 && it.lastTimeUsed >= midnight }
            // Round 18 item 113: KidFort itself and the system UI
            // are not screen time. The enforcement path already
            // excludes them from the daily total, but the display
            // summed them, so the total on Screen Time was
            // inflated by the parent's own time inside KidFort
            // and by System UI time, and it disagreed with the
            // total the daily limit enforces on. The launcher
            // stays: home screen time is real usage.
            .filterNot {
                it.packageName.startsWith("kidfort.rarestudio.com") ||
                    it.packageName == "com.android.systemui"
            }
            .groupBy { it.packageName }
            .mapNotNull { (packageName, rows) ->
                // Round 10 item 75: never show a raw package name
                // as the label. When the real label cannot be read,
                // clean the package name into a readable name.
                val rawLabel = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
                } catch (e: PackageManager.NameNotFoundException) { null }
                val label = if (rawLabel != null && rawLabel != packageName) rawLabel
                    else kidfort.rarestudio.com.util.AppNames.cleanPackageName(packageName)
                // Round 18 item 113: exact seconds, not truncated
                // minutes. The old code divided by 60_000 and
                // dropped the remainder, so every app lost up to
                // 59 seconds, and any app used for under a minute
                // vanished from Screen Time entirely (minutes 0
                // was filtered out). minutes stays truncated for
                // the limit checks that read it; the screen shows
                // the exact seconds.
                val totalSeconds = (rows.sumOf { it.totalTimeInForeground } / 1000L).toInt()
                if (totalSeconds <= 0) null
                else AppUsage(packageName, label, totalSeconds / 60, totalSeconds)
            }.sortedByDescending { it.seconds }
    }

    /**
     * Round 10 item 68: the same window as todayUsage, but in
     * SECONDS per package. todayUsage rounds to whole minutes,
     * so a Facebook session under a minute reconciled to 0 and
     * reels were never counted on social media at all when the
     * watch service was dead. The reels reconcile in ReelsGate
     * uses this, so every second in a reels app counts.
     */
    fun todayUsageSeconds(): Map<String, Int> {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calendar.timeInMillis, now)
            ?: return emptyMap()
        // Round 17 item 103: same day-boundary guard as todayUsage.
        // A previous-day bucket leaking into this query was written
        // into today's reels count by the reconcile, and the
        // reconcile only ever raises the stored value, so
        // yesterday's reels stayed all day and never reset.
        val midnight = calendar.timeInMillis
        return stats.filter { it.totalTimeInForeground > 0 && it.lastTimeUsed >= midnight }
            .groupBy { it.packageName }
            .mapValues { (_, rows) ->
                (rows.sumOf { it.totalTimeInForeground } / 1000L).toInt()
            }.filterValues { it > 0 }
    }

    /**
     * The package currently in the foreground, from UsageEvents.
     *
     * Round 7 item 43: the old version only looked at the last
     * 60 seconds of events, so once a blocked app had been open
     * for more than a minute without a fresh MOVE_TO_FOREGROUND
     * event, the watch went blind and stopped blocking it. Now
     * the window is 10 minutes, a MOVE_TO_BACKGROUND clears the
     * current package, and when no event survives in the window
     * the most recently used package from UsageStats is the
     * fallback, so a blocked app open for a long session keeps
     * being seen as the foreground app.
     */
    fun foregroundPackage(): String? {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val windowStart = now - 600_000L
        val events = manager.queryEvents(windowStart, now)
        var current: String? = null
        if (events != null) {
            val event = android.app.usage.UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                when (event.eventType) {
                    android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        current = event.packageName
                    }
                    android.app.usage.UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (current == event.packageName) current = null
                    }
                }
            }
        }
        if (current != null) return current
        // No foreground event in the window: fall back to the most
        // recently used package, so a long open session is still
        // seen. Only packages actually used in the window count.
        return try {
            val stats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, windowStart, now
            ) ?: return null
            stats.filter { it.totalTimeInForeground > 0 && it.lastTimeUsed >= windowStart }
                .maxByOrNull { it.lastTimeUsed }?.packageName
        } catch (e: Exception) { null }
    }
}
