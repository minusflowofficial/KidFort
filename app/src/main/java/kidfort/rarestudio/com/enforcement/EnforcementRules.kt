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
     * person using this phone themselves (self mode). Bedtime,
     * school and study modes apply in self mode too, from the
     * DataStore windows, since round 17 item 107. The reels limit
     * applies as well. */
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
            !reelsAllowed -> "Reels are turned off by system control."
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
    /** True when any rule exists that could block something. Round
     * 7 item 44: the daily limit counts too. The old version left
     * it out, so with only a daily limit set (no blocked app, no
     * per-app limit, no reels limit) the watch service and the
     * worker both returned early before blockReason was ever
     * called, and the daily limit was never enforced. */
    fun hasAnyRule(): Boolean =
        blockedPackages.isNotEmpty() || perAppLimits.isNotEmpty() ||
            dailyLimitMinutes > 0 ||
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
        // TIME limit is reached, whichever comes first. Round 9
        // item 58: this is the Facebook Reels auto-block too, no
        // manual block is needed. Facebook (including Facebook
        // Lite), TikTok and YouTube are all reels apps here, and
        // the moment the quota is completed the app is blocked
        // with the quota completed screen.
        if (ReelsGate.isQuotaReachedForPackage(
                packageName, reelsAllowed, reelsLimit,
                reelsSecondsToday, reelsBonusToday, reelsScrollToday,
                reelsTimeLimitMinutes
            )
        ) return "REELS_LIMIT"
        // Round 7 items 43 and 44: blocked apps, per-app limits
        // and the daily limit apply in self mode too. The old code
        // returned null here for self mode, so on a phone with no
        // child profile (the phone Azhar Bhai tests on) a blocked
        // app opened freely and a set time limit was never
        // enforced, even though the UI showed both as set. Only
        // bedtime, school and study stay child-only below, because
        // their windows live on the child profile.
        val limit = perAppLimits[packageName]
        if (Modes.isAppAtLimit(limit, usedMinutesByPackage[packageName] ?: 0)) return "APP_LIMIT"
        if (ScreenTime.isAtLimit(dailyLimitMinutes, dailyUsedMinutes, rewardMinutes)) return "DAILY_LIMIT"
        // Round 17 item 107: bedtime, school and study work in
        // self mode too. The old code returned null here whenever
        // there was no child profile, so on a phone with no child
        // the Bedtime, School and Study switches did nothing at
        // all, even though the UI showed them as on. The windows
        // now come from the snapshot fields, which carry the child
        // times when a child exists and the self-mode times when
        // there is none.
        if (schoolEnabled && Modes.isSchoolTimeNow(nowMinutes, schoolStart, schoolEnd) &&
            !Modes.mayOpenDuringSchool(packageName, allowedPackages)
        ) return "SCHOOL"
        if (studyEnabled && !Modes.mayOpenDuringStudy(packageName, studyPackages)) return "STUDY"
        if (bedtimeEnabled && Modes.isBedtimeNow(nowMinutes, bedtimeStart, bedtimeEnd)) return "BEDTIME"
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
        // Round 7 items 43 and 44: app rules are loaded for the
        // subject, the first child or "self" when no child profile
        // exists. The old code only read rules when a child
        // existed, so a block or per-app limit set on a phone with
        // no child was never loaded by the enforcer at all. App
        // rules are keyed by package name, so one rule row per app
        // is shared by the subject that set it.
        val rules = try {
            db.appRuleDao().observeRules(subjectId).first()
        } catch (e: Exception) { emptyList() }
        val usage = try {
            UsageStatsHelper(context.applicationContext).todayUsage()
        } catch (e: Exception) { emptyList() }
        // KidFort itself and the system UI do not count towards
        // the daily screen-time total: counting them let the
        // parent's own time inside KidFort eat the child's limit.
        val countedUsage = usage.filterNot {
            it.packageName.startsWith("kidfort.rarestudio.com") ||
                it.packageName == "com.android.systemui"
        }
        val reels = ReelsSettings(context.applicationContext)
        val reelsLimit = try { reels.limit(subjectId) } catch (e: Exception) { 0 }
        val reelsSecondsToday = try { reels.secondsToday(subjectId) } catch (e: Exception) { 0 }
        val reelsBonusToday = try { reels.bonusToday(subjectId) } catch (e: Exception) { 0 }
        val reelsScrollToday = try { reels.scrollReelsToday(subjectId) } catch (e: Exception) { 0 }
        val reelsAllowed = try { reels.allowed(subjectId) } catch (e: Exception) { true }
        val reelsTimeLimitMinutes = try { reels.timeLimit(subjectId) } catch (e: Exception) { 0 }
        // Round 18 item 107: read the mode switches BEFORE the
        // nothing-set check below. The old code never looked at
        // them here, so on a phone with no child profile a Bedtime
        // or School window that was set and switched on still
        // returned null from load(), and the watch service and the
        // worker both returned early before blockReason was ever
        // called. The times were saved, the switches showed on,
        // and nothing enforced. That is exactly the bug Azhar
        // Bhai reported: times set, modes never enforce.
        val bedtimeOn = try { prefs.bedtimeEnabled.first() } catch (e: Exception) { true }
        val schoolOn = try { prefs.schoolModeEnabled.first() } catch (e: Exception) { false }
        val studyOn = try { prefs.studyModeEnabled.first() } catch (e: Exception) { false }
        // In self mode there is no child profile, so return null
        // only when nothing is set at all: no blocked app, no
        // per-app limit, no daily limit, no reels limit or time
        // limit, reels allowed, and no mode switched on. A set
        // daily limit, a blocked app or a mode that is on still
        // needs a snapshot, or the watch service would have no
        // rules and enforce nothing.
        val selfDailyLimitMinutes = if (child == null) {
            try { prefs.selfDailyLimitMinutes.first() } catch (e: Exception) { 0 }
        } else 0
        if (child == null && rules.isEmpty() && reelsLimit <= 0 && reelsTimeLimitMinutes <= 0 &&
            reelsAllowed && selfDailyLimitMinutes <= 0 &&
            !bedtimeOn && !schoolOn && !studyOn
        ) return null
        return EnforcementSnapshot(
            childId = subjectId,
            isSelf = child == null,
            blockedPackages = rules.filter { it.blocked }.map { it.packageName }.toSet(),
            perAppLimits = rules.mapNotNull { rule ->
                rule.dailyLimitMinutes?.let { rule.packageName to it }
            }.toMap(),
            usedMinutesByPackage = countedUsage.associate { it.packageName to it.minutes },
            // Round 7 item 44: in self mode the daily limit is the
            // one the parent set in DataStore. The old code used
            // child?.dailyLimitMinutes ?: 0 here and never read the
            // stored self limit, so a set daily limit was stored
            // and then ignored by enforcement.
            dailyLimitMinutes = child?.dailyLimitMinutes ?: selfDailyLimitMinutes,
            dailyUsedMinutes = countedUsage.sumOf { it.minutes },
            rewardMinutes = child?.rewardMinutesToday ?: 0,
            // Round 17 item 107: in self mode there is no child
            // profile, so the mode windows come from the self-mode
            // times in DataStore (same defaults as a child profile).
            // The old code forced all three modes off whenever
            // there was no child, so the switches on the Controls
            // screen did nothing on a phone with no child added.
            // Round 18 item 107: the switches are the ones read
            // before the nothing-set check above, so the snapshot
            // and the check can never disagree about them.
            bedtimeEnabled = bedtimeOn,
            bedtimeStart = child?.bedtimeStart ?: prefs.bedtimeStart.first(),
            bedtimeEnd = child?.bedtimeEnd ?: prefs.bedtimeEnd.first(),
            schoolEnabled = schoolOn,
            schoolStart = child?.schoolStart ?: prefs.schoolStart.first(),
            schoolEnd = child?.schoolEnd ?: prefs.schoolEnd.first(),
            studyEnabled = studyOn,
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
