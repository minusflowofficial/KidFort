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
    /** True when no child profile exists and the rules belong to the
     * person using this phone themselves (self mode). Child-only
     * rules (daily limit, bedtime, school, study, per-app limits)
     * do not apply in self mode; the reels limit does. */
    val isSelf: Boolean,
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
    val reelsBonusToday: Int,
    /** Reels counted from scrolls inside reels apps, seen by the
     * AccessibilityService. The watched count is the larger of the
     * time estimate and this scroll count. */
    val reelsScrollToday: Int,
    /** Item 26/28: master "Allow Reels" switch, true by default.
     * When false the reels apps are blocked outright. */
    val reelsAllowed: Boolean,
    /** Item 28: daily reels TIME limit in minutes, 0 means no
     * time limit. Enforced next to the count limit, whichever is
     * reached first. */
    val reelsTimeLimitMinutes: Int
) {
    /** Estimated reels watched today, from time and from scrolls, whichever is larger. */
    val reelsWatched: Int
        get() = ReelsGate.effectiveReelsWatched(reelsSecondsToday, reelsScrollToday)

    /** Reels left today, 0 when the limit is reached, -1 when no limit is set. */
    val reelsLeft: Int
        get() = ReelsGate.reelsLeft(reelsLimit, reelsSecondsToday, reelsBonusToday, reelsScrollToday)

    /**
     * The extra line the block screen shows under the reason, so the
     * person opening the app sees why it is blocked and how much is
     * left. Plain numbers, built here from the snapshot.
     */
    fun blockDetail(reason: String, packageName: String): String? = when (reason) {
        "REELS_LIMIT" -> when {
            !reelsAllowed -> "Reels are turned off by the parent."
            ReelsGate.isTimeLimitReached(reelsTimeLimitMinutes, reelsSecondsToday) ->
                "Reels time used today: ${ReelsGate.minutesWatched(reelsSecondsToday)} of $reelsTimeLimitMinutes minutes."
            else -> "Reels watched today: $reelsWatched of ${reelsLimit + reelsBonusToday}. " +
                "No more reels can be watched today. Complete a task to unlock more reels."
        }
        "APP_LIMIT" -> {
            val limit = perAppLimits[packageName]
            val used = usedMinutesByPackage[packageName] ?: 0
            if (limit != null) "Used $used of $limit minutes today." else null
        }
        "DAILY_LIMIT" -> "Used $dailyUsedMinutes of $dailyLimitMinutes minutes today."
        else -> null
    }
    /** True when any rule exists that could block something. */
    fun hasAnyRule(): Boolean =
        blockedPackages.isNotEmpty() || perAppLimits.isNotEmpty() ||
            bedtimeEnabled || schoolEnabled || studyEnabled || reelsLimit > 0 ||
            !reelsAllowed || reelsTimeLimitMinutes > 0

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
        // time, see ReelsGate, and the block screen says so. This
        // applies in self mode too, see load(). The same block also
        // fires when Allow Reels is off, or when the daily reels
        // TIME limit is reached, whichever comes first.
        if (ReelsGate.isReelsApp(packageName) &&
            (!reelsAllowed ||
                ReelsGate.isLimitReached(reelsLimit, reelsSecondsToday, reelsBonusToday, reelsScrollToday) ||
                ReelsGate.isTimeLimitReached(reelsTimeLimitMinutes, reelsSecondsToday))
        ) return "REELS_LIMIT"
        // The rules below need a child profile. In self mode there
        // is none, so only the reels limit above applies.
        if (isSelf) return null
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
    /**
     * Loads the current rules, or null only when there is nothing to
     * enforce at all. When no child profile exists, the rules belong
     * to the person using this phone themselves (self mode, subject
     * id "self"): the reels limit they set for themselves is
     * enforced for them, with the same task gate as a child. Child
     * profiles, when one exists, keep working exactly as before.
     */
    suspend fun load(context: Context): EnforcementSnapshot? {
        val prefs = KidFortPreferences(context.applicationContext)
        // Master protection switch (red Home card). When the parent
        // turns protection off, there are no rules to enforce: the
        // watch service blocks nothing until it is turned back on.
        val protectionOn = try { prefs.protectionEnabled.first() } catch (e: Exception) { true }
        if (!protectionOn) return null
        val db = KidFortDatabase.get(context.applicationContext)
        val child = try {
            db.childDao().observeChildren().first().firstOrNull()
        } catch (e: Exception) { null }
        val subjectId = child?.id ?: ReelsSettings.SELF_ID
        val rules = if (child == null) emptyList() else try {
            db.appRuleDao().observeRules(child.id).first()
        } catch (e: Exception) { emptyList() }
        val usage = try {
            UsageStatsHelper(context.applicationContext).todayUsage()
        } catch (e: Exception) { emptyList() }
        val reels = ReelsSettings(context.applicationContext)
        val reelsLimit = try { reels.limit(subjectId) } catch (e: Exception) { 0 }
        val reelsSecondsToday = try { reels.secondsToday(subjectId) } catch (e: Exception) { 0 }
        val reelsBonusToday = try { reels.bonusToday(subjectId) } catch (e: Exception) { 0 }
        val reelsScrollToday = try { reels.scrollReelsToday(subjectId) } catch (e: Exception) { 0 }
        val reelsAllowed = try { reels.allowed(subjectId) } catch (e: Exception) { true }
        val reelsTimeLimitMinutes = try { reels.timeLimit(subjectId) } catch (e: Exception) { 0 }
        // In self mode there is no child profile, so return null
        // only when nothing reels-related is set either: no count
        // limit, no time limit, and reels allowed. A time-only
        // limit or Allow Reels off still needs a snapshot, or the
        // watch service would have no rules and enforce nothing.
        if (child == null && reelsLimit <= 0 && reelsTimeLimitMinutes <= 0 && reelsAllowed) return null
        return EnforcementSnapshot(
            childId = subjectId,
            isSelf = child == null,
            blockedPackages = rules.filter { it.blocked }.map { it.packageName }.toSet(),
            perAppLimits = rules.mapNotNull { rule ->
                rule.dailyLimitMinutes?.let { rule.packageName to it }
            }.toMap(),
            usedMinutesByPackage = usage.associate { it.packageName to it.minutes },
            dailyLimitMinutes = child?.dailyLimitMinutes ?: 0,
            dailyUsedMinutes = usage.sumOf { it.minutes },
            rewardMinutes = child?.rewardMinutesToday ?: 0,
            bedtimeEnabled = if (child == null) false else prefs.bedtimeEnabled.first(),
            bedtimeStart = child?.bedtimeStart ?: "",
            bedtimeEnd = child?.bedtimeEnd ?: "",
            schoolEnabled = if (child == null) false else prefs.schoolModeEnabled.first(),
            schoolStart = child?.schoolStart ?: "",
            schoolEnd = child?.schoolEnd ?: "",
            studyEnabled = if (child == null) false else prefs.studyModeEnabled.first(),
            allowedPackages = prefs.allowedLearningPackages.first(),
            studyPackages = prefs.studyPackages.first(),
            reelsLimit = reelsLimit,
            reelsSecondsToday = reelsSecondsToday,
            reelsBonusToday = reelsBonusToday,
            reelsScrollToday = reelsScrollToday,
            reelsAllowed = reelsAllowed,
            reelsTimeLimitMinutes = reelsTimeLimitMinutes
        )
    }

    /** Minutes since midnight, for window checks. */
    fun nowMinutes(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }
}
