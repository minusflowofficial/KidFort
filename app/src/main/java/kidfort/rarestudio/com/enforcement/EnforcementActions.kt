package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.content.Intent
import android.provider.Settings
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.ui.screens.BlockScreenActivity
import kotlinx.coroutines.flow.first

/**
 * The real enforcement actions (Milestone 2). Both the foreground
 * watch service and the periodic worker call these, so a blocked app
 * gets the same treatment whichever path notices it first.
 *
 * Block screen: launched as an activity over the blocked app. That
 * only works from the background when the parent granted "Display
 * over other apps" (overlay). Android blocks background activity
 * starts otherwise. When overlay is not granted, the fallback is a
 * high-priority notification plus an alert row in the Alerts feed,
 * and the UI must say so instead of claiming the app was blocked.
 *
 * Round 10 item 74: ONE neutral block system for every reason. A
 * blocked app, a daily limit, a reels quota, bedtime, school and
 * study time all go through this same screen and the same overlay,
 * with the same neutral wording and the same maroon design. No
 * reason and no app gets its own special screen, and nothing here
 * mentions a parent blocking anything.
 */
object EnforcementActions {
    /**
     * Round 10 item 73: neutral system wording, no parent mention.
     * The child who sees this screen must never read that a parent
     * blocked something, or they will argue to have it opened. The
     * screen says the app is not available right now, the quota is
     * completed, or the reels are turned off by system control.
     */
    fun reasonText(reason: String): String = when (reason) {
        "BLOCKED_APP" -> "This app is not available right now."
        "APP_LIMIT" -> "This app reached its daily limit."
        "DAILY_LIMIT" -> "You have completed your daily view quota."
        "BEDTIME" -> "It is bedtime. Apps are off until morning."
        "SCHOOL" -> "School hours. Only approved learning apps may open."
        "STUDY" -> "Study mode is on. Only your study apps may open."
        "REELS_LIMIT" -> "You have completed your reels quota for today. Complete tasks to unlock more reels."
        "BLOCKED_SITE" -> "This site is not available right now."
        else -> "This app is not available right now."
    }

    /**
     * Round 8 item 49: the big KidFort headline shown on the block
     * screen and the block overlay, one message per reason, in
     * neutral system wording (round 10 item 73: no parent mention).
     * The headline names the reason, the screen below it names
     * the app.
     */
    fun blockHeadline(context: Context, reason: String): String = when (reason) {
        "BLOCKED_APP" -> context.getString(R.string.block_headline_blocked_app)
        "APP_LIMIT" -> context.getString(R.string.block_headline_app_limit)
        "DAILY_LIMIT" -> context.getString(R.string.block_headline_daily_limit)
        "BEDTIME" -> context.getString(R.string.block_headline_bedtime)
        "SCHOOL" -> context.getString(R.string.block_headline_school)
        "STUDY" -> context.getString(R.string.block_headline_study)
        "REELS_LIMIT" -> context.getString(R.string.block_headline_reels_limit)
        "BLOCKED_SITE" -> context.getString(R.string.block_headline_blocked_site)
        else -> context.getString(R.string.block_headline_blocked_app)
    }

    /**
     * Round 9 item 57: Bedtime and Study Time locks are
     * parent-only. A block for one of these reasons can only be
     * cleared by the parent with their PIN or fingerprint, never
     * by the child pressing back or Home, and never by waiting for
     * the time window to end. All other reasons keep the plain Go
     * Home block screen.
     */
    fun needsParentUnlock(reason: String): Boolean =
        reason == "BEDTIME" || reason == "STUDY"

    /** The latched Bedtime / Study lock reason, or null when the phone is not latched. */
    suspend fun latchedReason(context: Context): String? =
        KidFortPreferences(context.applicationContext).lockLatchReason.first()

    /** Latches the Bedtime / Study lock. While latched, every app except KidFort is blocked. */
    suspend fun setLockLatch(context: Context, reason: String) {
        KidFortPreferences(context.applicationContext).setLockLatch(reason)
    }

    /** Clears the Bedtime / Study lock latch. Only the parent unlock, or the parent turning the mode off, calls this. */
    suspend fun clearLockLatch(context: Context) {
        KidFortPreferences(context.applicationContext).clearLockLatch()
    }

    /** True when the block screen can be launched from the background. */
    fun canShowBlockScreen(context: Context): Boolean =
        Settings.canDrawOverlays(context)

    /**
     * Shows the block screen over the blocked app when overlay is
     * granted. Returns false when it could not be shown, in which
     * case the caller must post one deduplicated notification
     * instead, never one per poll. [detail] is the extra line the
     * block screen shows, for example the reels left today or the
     * minutes used against the daily limit, so the person opening
     * the app sees why it is blocked and how much is left.
     * [appPackage] is the blocked app package name, so the block
     * screen can show the app real icon (item 59).
     *
     * Round 8 item 46: Android 13 blocks background activity
     * starts from a service, so the Activity launch can be
     * refused even when the overlay permission is granted, and
     * then the blocked app simply stayed open. When the Activity
     * cannot start, the full-screen block overlay is shown
     * straight from the service instead, which has no activity
     * start restriction. Either path showing the message counts
     * as shown.
     */
    fun showBlockScreen(
        context: Context,
        appName: String,
        reason: String,
        detail: String? = null,
        parentUnlock: Boolean = false,
        appPackage: String? = null
    ): Boolean {
        if (!canShowBlockScreen(context)) return false
        val headline = blockHeadline(context, reason)
        val activityShown = try {
            val intent = Intent(context, BlockScreenActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("app_name", appName)
                putExtra("reason", reason)
                putExtra("headline", headline)
                putExtra("reason_text", reasonText(reason))
                putExtra("parent_unlock", parentUnlock)
                if (appPackage != null) putExtra("app_package", appPackage)
                if (detail != null) putExtra("detail", detail)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) { false }
        if (activityShown) return true
        return BlockOverlayView.show(
            context, appName, headline, detail ?: reasonText(reason), parentUnlock, appPackage
        )
    }

    /** Shows only the full-screen block overlay, for callers that already know the Activity cannot start. */
    fun showBlockOverlay(
        context: Context,
        appName: String,
        reason: String,
        detail: String? = null,
        parentUnlock: Boolean = false,
        appPackage: String? = null
    ): Boolean {
        if (!canShowBlockScreen(context)) return false
        return BlockOverlayView.show(
            context, appName, blockHeadline(context, reason), detail ?: reasonText(reason), parentUnlock, appPackage
        )
    }

    private val lastAttemptAt = mutableMapOf<String, Long>()

    /**
     * Records a blocked attempt: an alert row in Room plus at most
     * one notification per package and reason per 5 minutes, so a
     * blocked app left open does not spam the phone with repeat
     * notifications. The Room row is still written every time the
     * throttle allows it through; AlertNotifier deduplicates the
     * notification itself as well.
     */
    fun recordBlockedAttempt(context: Context, childId: String, packageName: String, appName: String, reason: String) {
        val key = "$packageName:$reason"
        val now = System.currentTimeMillis()
        if (now - (lastAttemptAt[key] ?: 0L) < AlertNotifier.BLOCK_NOTIFICATION_COOLDOWN_MILLIS) return
        lastAttemptAt[key] = now
        AlertNotifier.postAlert(
            context, childId, "BLOCKED_APP",
            "Blocked app opened",
            "$appName was opened and stopped. ${reasonText(reason)}"
        )
    }
}
