package kidfort.rarestudio.com.util

import kidfort.rarestudio.com.data.local.AlertEntity
import kidfort.rarestudio.com.data.local.DailyUsage

/**
 * Weekly report generation (PRD FR-11, FR-37).
 * A real report is built from stored DailyUsage rows, blocked attempts
 * and alerts. A sentence describing a report is not a report.
 * All totals are computed from the rows passed in, so the numbers
 * shown always match the underlying minutes exactly (PRD Section 12).
 */
data class DayTotal(val date: String, val totalMinutes: Int)
data class AppTotal(val packageName: String, val appName: String, val totalMinutes: Int)
/**
 * Round 10 item 81: one reels platform in the report. One row per
 * platform: TikTok, Facebook, Facebook Lite and YouTube. The reels
 * count is estimated from the foreground time in that platform
 * (30 seconds in a reels app counts as one reel, the same estimate
 * the Reels screen uses), and the minutes are the real foreground
 * minutes from UsageStats. [packageName] is the primary package,
 * used to find the real brand icon in the installed-apps list.
 */
data class PlatformReels(
    val platformId: String,
    val platformName: String,
    val packageName: String,
    val reelsWatched: Int,
    val reelsMinutes: Int
)
data class WeeklyReport(
    val childId: String,
    val dates: List<String>,
    val totalsByDay: List<DayTotal>,
    val totalsByApp: List<AppTotal>,
    val totalMinutes: Int,
    val blockedAttempts: Int,
    val alertCount: Int,
    val alertsByType: Map<String, Int>
)

object Reports {
    fun generateWeeklyReport(
        childId: String,
        usage: List<DailyUsage>,
        alerts: List<AlertEntity>,
        blockedAttempts: Int,
        appNames: Map<String, String> = emptyMap()
    ): WeeklyReport {
        val rows = usage.filter { it.childId == childId }
        val byDay = rows.groupBy { it.date }
            .map { (date, dayRows) -> DayTotal(date, dayRows.sumOf { it.minutesUsed }) }
            .sortedBy { it.date }
        val byApp = rows.groupBy { it.packageName }
            .map { (pkg, appRows) ->
                // Round 10 item 75: never show a raw package name
                // as the app name in the weekly report. When no
                // real name is known for the package, clean the
                // package name into a readable name instead.
                AppTotal(pkg, appNames[pkg] ?: AppNames.cleanPackageName(pkg), appRows.sumOf { it.minutesUsed })
            }.sortedByDescending { it.totalMinutes }
        val childAlerts = alerts.filter { it.childId == childId }
        return WeeklyReport(
            childId = childId,
            dates = byDay.map { it.date },
            totalsByDay = byDay,
            totalsByApp = byApp,
            totalMinutes = rows.sumOf { it.minutesUsed },
            blockedAttempts = blockedAttempts,
            alertCount = childAlerts.size,
            alertsByType = childAlerts.groupingBy { it.type }.eachCount()
        )
    }

    /** Total minutes for one day, from stored rows only. Today-only data is not a weekly report. */
    fun totalForDay(usage: List<DailyUsage>, childId: String, date: String): Int =
        usage.filter { it.childId == childId && it.date == date }.sumOf { it.minutesUsed }
}
