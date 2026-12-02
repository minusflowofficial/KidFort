package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kidfort.rarestudio.com.R
import kotlinx.coroutines.flow.first

/**
 * Periodic enforcement worker (Milestone 2).
 *
 * Every 15 minutes it loads the stored rules and the real usage
 * from UsageStats, checks the current foreground app, and acts:
 * a blocked, at-limit, bedtime, school or study app gets the block
 * screen (when overlay is granted) or a notification plus an alert
 * row (when it is not). The foreground watch service does the same
 * check every 3 seconds while the app is running; this worker is
 * the backstop that keeps enforcement alive between app launches.
 * It never just computes a limit and stores it unused.
 */
class EnforcementWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val context = applicationContext
            // Round 7 item 43: the worker is the backstop that keeps
            // enforcement alive between app launches, so it also
            // restarts the foreground watch when it finds it dead.
            // A 15 minute check alone let a blocked app stay open
            // for up to 15 minutes after the service was killed.
            try { ForegroundWatchService.start(context) } catch (e: Exception) { /* Watch restarts on the next launch. */ }
            // Round 8 item 47: the watch service counts reels only
            // while it is alive, and on Vivo it is killed often, so
            // a dead service meant zero reels counted all day.
            // UsageStats keeps the real foreground minutes whether
            // KidFort is alive or not, so every worker run
            // reconciles the stored reels seconds from it. The
            // reconcile only ever raises the stored value, so
            // scroll counts already stored are never erased.
            try {
                val subjectId = try {
                    kidfort.rarestudio.com.data.local.KidFortDatabase.get(context)
                        .childDao().observeChildren().first().firstOrNull()?.id
                } catch (e: Exception) { null }
                    ?: kidfort.rarestudio.com.data.local.ReelsSettings.SELF_ID
                // Round 17 item 103: midnight reset runs here too,
                // so the reels count resets even if the app is never
                // opened after midnight.
                ReelsGate.rolloverIfNewDay(context, subjectId)
                ReelsGate.syncSecondsFromUsageStats(context, subjectId)
            } catch (e: Exception) { /* Reconcile is best effort. */ }
            val rules = EnforcementRules.load(context) ?: return Result.success()
            if (!rules.hasAnyRule()) return Result.success()
            val foreground = try {
                UsageStatsHelper(context).foregroundPackage()
            } catch (e: Exception) { null } ?: return Result.success()
            if (foreground.startsWith("kidfort.rarestudio.com")) return Result.success()
            val reason = rules.blockReason(foreground, EnforcementRules.nowMinutes())
                ?: return Result.success()
            val appName = try {
                context.packageManager.getApplicationLabel(
                    context.packageManager.getApplicationInfo(foreground, 0)
                ).toString()
            } catch (e: PackageManager.NameNotFoundException) {
                // Round 10 item 75: never show a raw package name
                // on the block screen or in an alert.
                kidfort.rarestudio.com.util.AppNames.cleanPackageName(foreground)
            }
            val shown = EnforcementActions.showBlockScreen(
                context, appName, reason, rules.blockDetail(reason, foreground), false, foreground
            )
            if (!shown) {
                // Overlay not granted: one notification per block
                // event, deduplicated for 5 minutes, never one per
                // worker run.
                AlertNotifier.postDeduped(
                    context, "block:$foreground:$reason",
                    context.getString(R.string.blocked_app_opened),
                    context.getString(R.string.app_opened_block_screen_note, appName, EnforcementActions.reasonText(reason))
                )
            }
            EnforcementActions.recordBlockedAttempt(context, rules.childId, foreground, appName, reason)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
