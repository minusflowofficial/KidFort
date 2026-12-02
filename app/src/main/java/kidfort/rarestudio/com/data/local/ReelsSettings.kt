package kidfort.rarestudio.com.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.reelsDataStore by preferencesDataStore(name = "kidfort_reels")

/**
 * Reels control settings, stored per child in DataStore.
 *
 * Honest scope, read this before assuming what the numbers mean:
 * TikTok, Facebook and YouTube do not tell KidFort how many
 * individual reels a child watched. The count here has two
 * signals, whichever is larger: every 30 seconds in a reels app
 * counts as one reel watched (see ReelsGate.SECONDS_PER_REEL),
 * and the AccessibilityService counts one reel per distinct scroll
 * to the next reel inside those apps. The screen says "estimated"
 * next to the count, so the parent is never told an exact reel
 * count the app cannot know. Reading the on-screen caption of
 * the current reel is now in this build: the Caption Reader in
 * the AccessibilityService reads caption text inside TikTok,
 * Facebook and YouTube only, and skips reels whose captions match
 * the blocked keywords, or that are not educational when
 * educational-only is on. Reading captions inside other apps
 * carries Play policy risk for a parental control app, so the
 * Caption Reader never reads messages, passwords or other app
 * content.
 * The same limit applies to caption filtering below: KidFort
 * cannot read captions inside third-party apps, so keyword
 * filters are stored and matched by a pure function ready for a
 * future caption reader, but they do not hide individual reels
 * today. What IS enforced today is the reels limit itself: when
 * the count reaches the parent-set limit, the reels apps are
 * blocked through the same enforcement path as any other blocked
 * app. The same limit also applies in self mode, when no child
 * profile exists: the limit is stored under the subject id
 * "self" (SELF_ID) and enforced for the person using the phone.
 */
enum class ReelsPlatform(val id: String, val label: String, val packageNames: List<String>) {
    TIKTOK(
        "tiktok", "TikTok",
        listOf(
            "com.zhiliaoapp.musically",
            // Round 10 item 68: Douyin was missing. The user's
            // phone shows Douyin (the Chinese TikTok app) installed,
            // and its reels were never counted or blocked because
            // the package was not in the list.
            "com.ss.android.ugc.aweme"
        )
    ),
    FACEBOOK("facebook", "Facebook", listOf("com.facebook.katana", "com.facebook.lite")),
    YOUTUBE("youtube", "YouTube", listOf("com.google.android.youtube"));

    companion object {
        fun forPackage(packageName: String): ReelsPlatform? =
            entries.firstOrNull { it.packageNames.contains(packageName) }

        fun isReelsApp(packageName: String): Boolean = forPackage(packageName) != null

        fun allPackages(): Set<String> = entries.flatMap { it.packageNames }.toSet()
    }
}

data class ReelsTask(val id: String, val title: String, val done: Boolean)

/** Keyword filter for one platform, plus the shared global list. */
data class ReelsFilter(
    val platformId: String,
    val blockedKeywords: List<String>,
    val educationalOnly: Boolean
)

class ReelsSettings(private val context: Context) {
    companion object {
        /**
         * Subject id used when no child profile exists: the person
         * using this phone themselves. A reels limit set for "self"
         * is enforced for that person exactly like a child limit,
         * and completing an assigned task unlocks the same 10 bonus
         * reels. In self mode the user is the parent, so they mark
         * their own task done after completing it.
         */
        const val SELF_ID = "self"

        fun todayDate(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        private fun limitKey(childId: String) = intPreferencesKey("reels_limit_$childId")
        private fun allowedKey(childId: String) = booleanPreferencesKey("reels_allowed_$childId")
        private fun timeLimitKey(childId: String) = intPreferencesKey("reels_time_limit_$childId")
        private fun secondsKey(childId: String, date: String) =
            intPreferencesKey("reels_seconds_${childId}_$date")
        private fun bonusKey(childId: String, date: String) =
            intPreferencesKey("reels_bonus_${childId}_$date")
        private fun scrollKey(childId: String, date: String) =
            intPreferencesKey("reels_scroll_${childId}_$date")
        private fun tasksKey(childId: String) = stringPreferencesKey("reels_tasks_$childId")
        private fun globalKeywordsKey() = stringPreferencesKey("reels_keywords_global")
        private fun counterPinnedKey() = booleanPreferencesKey("reels_counter_pinned")
        private fun platformKeywordsKey(platformId: String) =
            stringPreferencesKey("reels_keywords_$platformId")
        private fun educationalOnlyKey(platformId: String) =
            booleanPreferencesKey("reels_educational_only_$platformId")

        /** Encodes tasks as one line each: id|title|done. Titles keep their text, pipes are stripped. */
        fun encodeTasks(tasks: List<ReelsTask>): String =
            tasks.joinToString("\n") { "${it.id}|${it.title.replace("|", " ").replace("\n", " ")}|${it.done}" }

        fun decodeTasks(raw: String): List<ReelsTask> =
            raw.lines().filter { it.isNotBlank() }.mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size >= 3) ReelsTask(parts[0], parts[1], parts[2].toBooleanStrictOrNull() ?: false)
                else null
            }
    }

    /** Reels limit for this child, 0 means no limit is set and reels are not limited. */
    val limitFlow: (String) -> Flow<Int> = { childId ->
        context.reelsDataStore.data.map { it[limitKey(childId)] ?: 0 }
    }

    suspend fun limit(childId: String): Int =
        context.reelsDataStore.data.map { it[limitKey(childId)] ?: 0 }.first()

    suspend fun setLimit(childId: String, count: Int) {
        val value = count.coerceIn(0, 1000)
        context.reelsDataStore.edit { it[limitKey(childId)] = value }
    }

    /**
     * Item 26/28, second UI kit: the master "Allow Reels" switch.
     * True by default. When the parent turns it off, the reels apps
     * (TikTok, Facebook, YouTube) are blocked outright through the
     * normal enforcement path, the same as a reached limit.
     */
    val allowedFlow: (String) -> Flow<Boolean> = { childId ->
        context.reelsDataStore.data.map { it[allowedKey(childId)] ?: true }
    }

    suspend fun allowed(childId: String): Boolean =
        context.reelsDataStore.data.map { it[allowedKey(childId)] ?: true }.first()

    suspend fun setAllowed(childId: String, allowed: Boolean) {
        context.reelsDataStore.edit { it[allowedKey(childId)] = allowed }
    }

    /**
     * Round 9 item 53: the floating counter stays visible while a
     * reels app is open. Root cause of the old bug: the "Show
     * counter now" button only called ReelsCounterOverlay.show()
     * once, and the watch service hid the overlay on its very
     * next 3 second poll whenever KidFort itself was in the
     * foreground, which is exactly where the user was when they
     * tapped the button. So the pill showed once at the top and
     * then vanished. This flag is persisted in DataStore, so the
     * watch service knows the counter was pinned and keeps
     * re-showing it on every poll instead of hiding it. "Hide
     * counter" clears the flag again.
     */
    val counterPinnedFlow: Flow<Boolean> =
        context.reelsDataStore.data.map { it[counterPinnedKey()] ?: false }

    suspend fun isCounterPinned(): Boolean =
        context.reelsDataStore.data.map { it[counterPinnedKey()] ?: false }.first()

    suspend fun setCounterPinned(pinned: Boolean) {
        context.reelsDataStore.edit { it[counterPinnedKey()] = pinned }
    }

    /**
     * Round 12b item 90: the "Show Reels Counter" ON/OFF option.
     * Root cause of "counter still not shown": there was no
     * user-controlled switch at all. The pill only appeared when
     * the hidden "Show counter now" button had been tapped once
     * (the pinned flag) and the watch service happened to be
     * alive. The parent had no way to turn the counter on or off
     * themselves. This flag is the master switch: ON means the
     * pill floats at the top of every social media app (TikTok,
     * Facebook, Facebook Lite, YouTube) and counts reels live;
     * OFF means no pill is shown anywhere. Persisted in DataStore,
     * so the choice survives restart. Default ON, so the counter
     * shows without the parent having to find the switch first.
     */
    private fun counterEnabledKey() = booleanPreferencesKey("reels_counter_enabled")

    val counterEnabledFlow: Flow<Boolean> =
        context.reelsDataStore.data.map { it[counterEnabledKey()] ?: true }

    suspend fun isCounterEnabled(): Boolean =
        context.reelsDataStore.data.map { it[counterEnabledKey()] ?: true }.first()

    suspend fun setCounterEnabled(enabled: Boolean) {
        context.reelsDataStore.edit { it[counterEnabledKey()] = enabled }
    }

    /**
     * Item 28: the reels DAILY TIME limit, in minutes per day, next
     * to the reels COUNT limit. 0 means no time limit is set. When
     * the time spent in reels apps today reaches this, the reels
     * apps are blocked, exactly like the count limit. Both limits
     * are enforced, whichever is reached first.
     */
    val timeLimitFlow: (String) -> Flow<Int> = { childId ->
        context.reelsDataStore.data.map { it[timeLimitKey(childId)] ?: 0 }
    }

    suspend fun timeLimit(childId: String): Int =
        context.reelsDataStore.data.map { it[timeLimitKey(childId)] ?: 0 }.first()

    suspend fun setTimeLimit(childId: String, minutes: Int) {
        val value = minutes.coerceIn(0, 1440)
        context.reelsDataStore.edit { it[timeLimitKey(childId)] = value }
    }

    /** Foreground seconds spent in reels apps today, for the estimate. */
    suspend fun secondsToday(childId: String, date: String = todayDate()): Int =
        context.reelsDataStore.data.map { it[secondsKey(childId, date)] ?: 0 }.first()

    suspend fun addSeconds(childId: String, seconds: Int, date: String = todayDate()) {
        if (seconds <= 0) return
        context.reelsDataStore.edit {
            val key = secondsKey(childId, date)
            it[key] = (it[key] ?: 0) + seconds
        }
    }

    /**
     * Round 8 item 47: sets the stored seconds for today, used by
     * the UsageStats reconciliation. Only ever raises the stored
     * value, never lowers it, so a reconcile can never erase
     * seconds the watch service or the AccessibilityService
     * already counted.
     */
    suspend fun setSecondsAtLeast(childId: String, seconds: Int, date: String = todayDate()) {
        if (seconds <= 0) return
        context.reelsDataStore.edit {
            val key = secondsKey(childId, date)
            val current = it[key] ?: 0
            if (seconds > current) it[key] = seconds
        }
    }

    /** Bonus reels granted by completed tasks today. */
    suspend fun bonusToday(childId: String, date: String = todayDate()): Int =
        context.reelsDataStore.data.map { it[bonusKey(childId, date)] ?: 0 }.first()

    /**
     * Round 17 item 103: the daily reels reset, made explicit.
     * The seconds, scroll and bonus keys are all date-keyed, so a
     * new day already reads 0, but nothing ever recorded the
     * rollover, and the UsageStats reconcile could still carry
     * yesterday's minutes into the new day's count (it only ever
     * raises the stored value). This is the single documented
     * reset point: when the stored reels date for this child is
     * not today, the new day starts at 0. Returns true only when
     * the day actually changed, so callers re-derive today's
     * floor from the UsageStats window after a rollover.
     */
    private fun activeDateKey(childId: String) =
        stringPreferencesKey("reels_active_date_$childId")

    suspend fun rolloverIfNewDay(childId: String): Boolean {
        val today = todayDate()
        var changed = false
        context.reelsDataStore.edit {
            if ((it[activeDateKey(childId)] ?: "") != today) {
                it[activeDateKey(childId)] = today
                it.remove(secondsKey(childId, today))
                it.remove(scrollKey(childId, today))
                it.remove(bonusKey(childId, today))
                changed = true
            }
        }
        return changed
    }

    /**
     * Reels counted from scrolls inside reels apps today, recorded
     * by the AccessibilityService (one counted reel per distinct
     * scroll to the next reel). The watched count shown and
     * enforced is the larger of this and the time estimate, so a
     * fast scroller is never under-counted by the clock alone.
     */
    suspend fun scrollReelsToday(childId: String, date: String = todayDate()): Int =
        context.reelsDataStore.data.map { it[scrollKey(childId, date)] ?: 0 }.first()

    suspend fun addScrollReel(childId: String, date: String = todayDate()) {
        context.reelsDataStore.edit {
            val key = scrollKey(childId, date)
            it[key] = (it[key] ?: 0) + 1
        }
    }

    suspend fun addBonus(childId: String, bonus: Int, date: String = todayDate()) {
        if (bonus <= 0) return
        context.reelsDataStore.edit {
            val key = bonusKey(childId, date)
            it[key] = (it[key] ?: 0) + bonus
        }
    }

    fun tasksFlow(childId: String): Flow<List<ReelsTask>> =
        context.reelsDataStore.data.map { decodeTasks(it[tasksKey(childId)].orEmpty()) }

    suspend fun tasks(childId: String): List<ReelsTask> = tasksFlow(childId).first()

    /** Adds a task the parent assigns. A task grants reels only when the parent marks it done. */
    suspend fun addTask(childId: String, title: String): ReelsTask? {
        val clean = title.trim()
        if (clean.isEmpty()) return null
        val task = ReelsTask(UUID.randomUUID().toString(), clean, false)
        val updated = tasks(childId) + task
        context.reelsDataStore.edit { it[tasksKey(childId)] = encodeTasks(updated) }
        return task
    }

    /**
     * Marks a task done and grants the bonus reels for it. The bonus
     * is 10 reels per completed task, shown on the screen, so the
     * parent knows exactly what completing a task unlocks.
     */
    suspend fun completeTask(childId: String, taskId: String, bonusPerTask: Int = 10): Boolean {
        val updated = tasks(childId).map {
            if (it.id == taskId) it.copy(done = true) else it
        }
        val changed = updated.any { it.id == taskId && it.done } &&
            tasks(childId).firstOrNull { it.id == taskId }?.done != true
        if (!changed) return false
        context.reelsDataStore.edit { it[tasksKey(childId)] = encodeTasks(updated) }
        addBonus(childId, bonusPerTask)
        return true
    }

    suspend fun deleteTask(childId: String, taskId: String) {
        val updated = tasks(childId).filterNot { it.id == taskId }
        context.reelsDataStore.edit { it[tasksKey(childId)] = encodeTasks(updated) }
    }

    /** Blocked keywords, comma separated. Empty means no keywords are blocked. */
    fun globalKeywordsFlow(): Flow<List<String>> =
        context.reelsDataStore.data.map {
            it[globalKeywordsKey()].orEmpty().split(",").map { kw -> kw.trim() }.filter { kw -> kw.isNotBlank() }
        }

    suspend fun setGlobalKeywords(keywords: String) {
        context.reelsDataStore.edit { it[globalKeywordsKey()] = keywords }
    }

    fun platformKeywordsFlow(platformId: String): Flow<List<String>> =
        context.reelsDataStore.data.map {
            it[platformKeywordsKey(platformId)].orEmpty().split(",").map { kw -> kw.trim() }.filter { kw -> kw.isNotBlank() }
        }

    suspend fun setPlatformKeywords(platformId: String, keywords: String) {
        context.reelsDataStore.edit { it[platformKeywordsKey(platformId)] = keywords }
    }

    fun educationalOnlyFlow(platformId: String): Flow<Boolean> =
        context.reelsDataStore.data.map { it[educationalOnlyKey(platformId)] ?: false }

    suspend fun setEducationalOnly(platformId: String, enabled: Boolean) {
        context.reelsDataStore.edit { it[educationalOnlyKey(platformId)] = enabled }
    }

    suspend fun filterFor(platformId: String): ReelsFilter {
        val global = globalKeywordsFlow().first()
        val platform = platformKeywordsFlow(platformId).first()
        val educationalOnly = educationalOnlyFlow(platformId).first()
        return ReelsFilter(platformId, (global + platform).distinct(), educationalOnly)
    }
}
