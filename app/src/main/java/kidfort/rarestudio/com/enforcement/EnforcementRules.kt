package kidfort.rarestudio.com.enforcement

import android.content.Context
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.data.local.ReelsSettings
import kidfort.rarestudio.com.util.Modes
import kidfort.rarestudio.com.util.ScreenTime
import kotlinx.coroutines.flow.first
import java.util.Calendar

/**
 * Enforcement rules, loaded from the real stored state (Milestone 2).
 *
 * One snapshot is loaded by both the foreground watch service and the
 * periodic EnforcementWorker, so the two paths can never disagree
 * about what is blocked. Sources, all on this phone:
 * - Room AppRule rows: blocked packages and per-app daily limits.
 * - Room ChildProfile: daily limit, reward minutes, bedtime and
 *   school windows.
 * - DataStore: bedtime / school / study switches and the allowed
 *   package sets for school and study mode.
 * - UsageStats: real minutes used today, per package.
 *
 * Honest limits: this only enforces rules stored on this phone.
 * Rules set on a different phone still need the backend to arrive.
 */
data class EnforcementSnapshot(
    val childId: String,
    val blockedPackages: Set<String>,
    val perAppLimits: Map<String, Int>,
    val usedMinutesByPackage: Map<String, Int>,
    val dailyLimitMinutes: Int,
    val dailyUsedMinutes: Int,
    val rewardMinutes: Int,
    val bedtimeEnabled: Boolean,
    val bedtimeStart: String,
    val bedtimeEnd: String,
    val schoolEnabled: Boolean,
    val schoolStart: String,
    val schoolEnd: String,
    val studyEnabled: Boolean,
    val allowedPackages: Set<String>,
    val studyPackages: Set<String>,
    /** Reels limit for the selected child, 0 means no limit. Seconds and bonus are today. */
    val reelsLimit: Int,
    val reelsSecondsToday: Int,
    val reelsBonusToday: Int
) {
    /** True when any rule exists that could block something. */
    fun hasAnyRule(): Boolean =
        blockedPackages.isNotEmpty() || perAppLimits.isNotEmpty() ||
            bedtimeEnabled || schoolEnabled || studyEnabled || reelsLimit > 0

    /**
     * The reason [packageName] may not open right now, or null when
     * it may open. KidFort itself, the system UI and the block screen
     * are never blocked, or the parent could not open the app to
     * change the rules.
     */
    fun blockReason(packageName: String, nowMinutes: Int): String? {
        if (packageName.startsWith("kidfort.rarestudio.com")) return null
        if (packageName == "com.android.systemui") return null
        if (packageName in blockedPackages) return "BLOCKED_APP"
        // Reels limit: when the estimated reels watched today reached
        // the parent-set limit, the reels apps are blocked like any
        // other blocked app. The count is an estimate from foreground
        // time, see ReelsGate, and the block screen says so.
        if (ReelsGate.isReelsApp(packageName) &&
            ReelsGate.isLimitReached(reelsLimit, reelsSecondsToday, reelsBonusToday)
        ) return "REELS_LIMIT"
        val limit = perAppLimits[packageName]
        if (Modes.isAppAtLimit(limit, usedMinutesByPackage[packageName] ?: 0)) return "APP_LIMIT"
        if (schoolEnabled && Modes.isSchoolTimeNow(nowMinutes, schoolStart, schoolEnd) &&
            !Modes.mayOpenDuringSchool(packageName, allowedPackages)
        ) return "SCHOOL"
        if (studyEnabled && !Modes.mayOpenDuringStudy(packageName, studyPackages)) return "STUDY"
        if (bedtimeEnabled && Modes.isBedtimeNow(nowMinutes, bedtimeStart, bedtimeEnd)) return "BEDTIME"
        if (ScreenTime.isAtLimit(dailyLimitMinutes, dailyUsedMinutes, rewardMinutes)) return "DAILY_LIMIT"
        return null
    }
}

object EnforcementRules {
    /** Loads the current rules, or null when there is no child to enforce for. */
    suspend fun load(context: Context): EnforcementSnapshot? {
        val db = KidFortDatabase.get(context.applicationContext)
        val child = try {
            db.childDao().observeChildren().first().firstOrNull()
        } catch (e: Exception) { null } ?: return null
        val rules = try {
            db.appRuleDao().observeRules(child.id).first()
        } catch (e: Exception) { emptyList() }
        val prefs = KidFortPreferences(context.applicationContext)
        val usage = try {
            UsageStatsHelper(context.applicationContext).todayUsage()
        } catch (e: Exception) { emptyList() }
        val reels = ReelsSettings(context.applicationContext)
        val reelsLimit = try { reels.limit(child.id) } catch (e: Exception) { 0 }
        val reelsSecondsToday = try { reels.secondsToday(child.id) } catch (e: Exception) { 0 }
        val reelsBonusToday = try { reels.bonusToday(child.id) } catch (e: Exception) { 0 }
        return EnforcementSnapshot(
            childId = child.id,
            blockedPackages = rules.filter { it.blocked }.map { it.packageName }.toSet(),
            perAppLimits = rules.mapNotNull { rule ->
                rule.dailyLimitMinutes?.let { rule.packageName to it }
            }.toMap(),
            usedMinutesByPackage = usage.associate { it.packageName to it.minutes },
            dailyLimitMinutes = child.dailyLimitMinutes,
            dailyUsedMinutes = usage.sumOf { it.minutes },
            rewardMinutes = child.rewardMinutesToday,
            bedtimeEnabled = prefs.bedtimeEnabled.first(),
            bedtimeStart = child.bedtimeStart,
            bedtimeEnd = child.bedtimeEnd,
            schoolEnabled = prefs.schoolModeEnabled.first(),
            schoolStart = child.schoolStart,
            schoolEnd = child.schoolEnd,
            studyEnabled = prefs.studyModeEnabled.first(),
            allowedPackages = prefs.allowedLearningPackages.first(),
            studyPackages = prefs.studyPackages.first(),
            reelsLimit = reelsLimit,
            reelsSecondsToday = reelsSecondsToday,
            reelsBonusToday = reelsBonusToday
        )
    }

    /** Minutes since midnight, for window checks. */
    fun nowMinutes(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }
}
