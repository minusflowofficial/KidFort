package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.content.Intent
import android.provider.Settings
import kidfort.rarestudio.com.ui.screens.BlockScreenActivity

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
 */
object EnforcementActions {
    /** Reason codes from EnforcementSnapshot.blockReason, in plain words for the block screen. */
    fun reasonText(reason: String): String = when (reason) {
        "BLOCKED_APP" -> "This app is blocked by your parent."
        "APP_LIMIT" -> "This app reached its daily limit."
        "DAILY_LIMIT" -> "Screen time for today is used up."
        "BEDTIME" -> "It is bedtime. Apps are off until morning."
        "SCHOOL" -> "School hours. Only approved learning apps may open."
        "STUDY" -> "Study mode is on. Only your study apps may open."
        "REELS_LIMIT" -> "The reels limit for today is reached. Ask your parent for a task to unlock more reels."
        else -> "This app is blocked by your parent."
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
     */
    fun showBlockScreen(context: Context, appName: String, reason: String, detail: String? = null): Boolean {
        if (!canShowBlockScreen(context)) return false
        return try {
            val intent = Intent(context, BlockScreenActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("app_name", appName)
                putExtra("reason", reason)
                putExtra("reason_text", reasonText(reason))
                if (detail != null) putExtra("detail", detail)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) { false }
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
