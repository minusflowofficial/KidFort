package kidfort.rarestudio.com.enforcement

import kidfort.rarestudio.com.data.local.ReelsPlatform
import kidfort.rarestudio.com.data.local.ReelsSettings

/**
 * Reels gate: the honest enforcement piece for the reels control.
 *
 * What the app can know: which app is in the foreground, from
 * UsageStats, and how long it has been there. What it cannot know:
 * how many individual reels were watched inside TikTok, Facebook or
 * YouTube, or what any caption said. Those apps do not report reel
 * counts or captions to KidFort, and reading them would need an
 * AccessibilityService watching the screen, which is not in this
 * build and carries Play policy risk for a parental control app.
 *
 * So the count has two signals, and the enforced count is the
 * larger of the two: every 30 seconds in a reels app counts as one
 * reel watched, and the AccessibilityService also counts one reel
 * per distinct scroll to the next reel inside TikTok, Facebook or
 * YouTube. When the count reaches the parent-set limit plus any
 * bonus from completed tasks, the reels apps are blocked through
 * EnforcementRules, the same path as any blocked app, and the block
 * screen says the reels limit is reached. A task grants reels only
 * when the parent marks it done, never when the child taps it. In
 * self mode the user is the parent, so they mark their own task
 * done after completing it.
 *
 * Keyword filtering: keywordMatches is a pure function that checks
 * a caption against the stored blocked keywords, ready for a future
 * caption reader. It is not wired to any live caption feed today,
 * because there is no caption feed in this build, and the Reels
 * screen says so instead of pretending reels are being hidden.
 */
object ReelsGate {
    /** Seconds of reels-app foreground time counted as one reel watched. Shown on screen. */
    const val SECONDS_PER_REEL = 30

    /** Bonus reels granted when the parent marks one assigned task done. Shown on screen. */
    const val BONUS_PER_TASK = 10

    fun isReelsApp(packageName: String): Boolean = ReelsPlatform.isReelsApp(packageName)

    fun platformFor(packageName: String): ReelsPlatform? = ReelsPlatform.forPackage(packageName)

    /** Estimated reels watched from foreground seconds. Integer division, never rounded up. */
    fun estimatedReelsWatched(secondsToday: Int): Int = (secondsToday.coerceAtLeast(0)) / SECONDS_PER_REEL

    /**
     * Reels watched today, from both signals, whichever is larger:
     * the time estimate and the scroll count recorded by the
     * AccessibilityService inside reels apps. Either signal alone
     * can reach the limit.
     */
    fun effectiveReelsWatched(secondsToday: Int, scrollReelsToday: Int = 0): Int =
        maxOf(estimatedReelsWatched(secondsToday), scrollReelsToday.coerceAtLeast(0))

    /** True when the estimated count, minus task bonus, reached the parent-set limit. */
    fun isLimitReached(limit: Int, secondsToday: Int, bonusToday: Int, scrollReelsToday: Int = 0): Boolean {
        if (limit <= 0) return false
        return effectiveReelsWatched(secondsToday, scrollReelsToday) >= limit + bonusToday.coerceAtLeast(0)
    }

    /** Item 28: true when the minutes spent in reels apps today reached the daily time limit. */
    fun isTimeLimitReached(timeLimitMinutes: Int, secondsToday: Int): Boolean {
        if (timeLimitMinutes <= 0) return false
        return secondsToday.coerceAtLeast(0) / 60 >= timeLimitMinutes
    }

    /** Whole minutes spent in reels apps today. */
    fun minutesWatched(secondsToday: Int): Int = secondsToday.coerceAtLeast(0) / 60

    /** Minutes of reels time left today, 0 when the time limit is reached, -1 when no time limit is set. */
    fun timeMinutesLeft(timeLimitMinutes: Int, secondsToday: Int): Int {
        if (timeLimitMinutes <= 0) return -1
        val left = timeLimitMinutes - minutesWatched(secondsToday)
        return if (left < 0) 0 else left
    }

    /** Reels left today, 0 when the limit is reached. -1 when no limit is set. */
    fun reelsLeft(limit: Int, secondsToday: Int, bonusToday: Int, scrollReelsToday: Int = 0): Int {
        if (limit <= 0) return -1
        val left = limit + bonusToday.coerceAtLeast(0) - effectiveReelsWatched(secondsToday, scrollReelsToday)
        return if (left < 0) 0 else left
    }

    /**
     * Records foreground seconds in a reels app. Callers pass the
     * poll interval (3 seconds from the watch service). Returns the
     * new estimated count. Seconds are always recorded while a
     * reels app is open, even with no limit set: the time limit,
     * the counter overlay and the "watched today" line all need
     * the real seconds, and a limit set later today must count
     * the time already watched. Before this fix the seconds were
     * only recorded when a count limit was set, so a time-only
     * limit could never be reached and the overlay showed nothing.
     */
    suspend fun recordReelsSeconds(
        settings: ReelsSettings,
        childId: String,
        seconds: Int
    ): Int {
        settings.addSeconds(childId, seconds)
        val total = settings.secondsToday(childId)
        return estimatedReelsWatched(total)
    }

    /**
     * Round 8 item 47: reels counting must survive the watch
     * service being killed. The watch only counts while it is
     * alive, and on Vivo it is killed often, so a dead service
     * meant zero reels counted all day. UsageStats keeps the real
     * foreground minutes for every app whether KidFort is alive
     * or not, so this reconciles the stored seconds from it: the
     * minutes spent in reels apps today, times 60, is the floor
     * for the stored seconds. It only ever raises the stored
     * value, so scroll counts and watch counts already stored are
     * never erased. Callers: the 15 minute enforcement worker and
     * the app when it opens, so the Reels screen and the counter
     * show the real time even after the service died.
     */
    suspend fun syncSecondsFromUsageStats(context: android.content.Context, childId: String) {
        try {
            val usage = UsageStatsHelper(context).todayUsage()
            val reelsMinutes = usage
                .filter { isReelsApp(it.packageName) }
                .sumOf { it.minutes }
            if (reelsMinutes > 0) {
                ReelsSettings(context).setSecondsAtLeast(childId, reelsMinutes * 60)
            }
        } catch (e: Exception) { /* No Usage Access: nothing to reconcile from. */ }
    }
    fun keywordMatches(caption: String, blockedKeywords: List<String>): Boolean {
        if (blockedKeywords.isEmpty()) return false
        val text = caption.lowercase()
        return blockedKeywords.any { keyword ->
            val clean = keyword.trim().lowercase()
            clean.isNotEmpty() && text.contains(clean)
        }
    }

    fun isEducationalCaption(caption: String): Boolean {
        val text = caption.lowercase()
        return listOf("learn", "education", "educational", "study", "science", "math", "history", "language")
            .any { text.contains(it) }
    }
}
