package kidfort.rarestudio.com.enforcement

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.ReelsSettings

/**
 * Foreground watch service (Milestone 2): the piece that makes app
 * blocking real.
 *
 * Every 3 seconds it reads the current foreground app from
 * UsageStats and checks it against the stored rules (blocked apps,
 * per-app limits, daily limit, bedtime, school and study mode).
 * When a rule is hit it shows the block screen over that app and
 * records the attempt. It does nothing when no child or no rule
 * exists, and it never blocks KidFort itself.
 *
 * Requirements, all already in the permission checklist: Usage
 * Access (to see the foreground app) and "Display over other apps"
 * (to show the block screen from the background). Without overlay
 * the fallback is a notification plus an alert row, never a
 * silent claim that the app was blocked.
 */
class ForegroundWatchService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Round 7 item 43: the service must come back after Android
     * kills it. The old code never overrode onStartCommand, so it
     * ran with the default compatibility behaviour and a kill (for
     * example Vivo battery management, or swiping KidFort away)
     * ended enforcement until KidFort was opened again. START_STICKY
     * tells the system to recreate the service, and onCreate
     * restarts the poll loop.
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    /**
     * Round 7 item 43: swiping KidFort away from recents must not
     * end enforcement. Re-start the watch when the task is
     * removed; the try/catch keeps a restricted restart from
     * crashing the service on newer Android versions.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        try { start(this) } catch (e: Exception) { /* Restart refused: the worker backstop still runs. */ }
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "KidFort protection", NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("KidFort protection is on")
                .setContentText("App rules, screen time and bedtime are being enforced.")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("KidFort protection is on")
                .setContentText("App rules, screen time and bedtime are being enforced.")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .build()
        }
        startForeground(NOTIFICATION_ID, notification)
        scope.launch {
            while (isActive) {
                try {
                    checkForegroundApp()
                } catch (e: Exception) { /* Never let the watch die on one bad read. */ }
                delay(POLL_MILLIS)
            }
        }
    }

    /**
     * One block event, one block screen, one notification at most.
     * The watch polls every 3 seconds, so without this the same
     * blocked app would re-show the block screen and post a fresh
     * notification on every poll. Round 7 item 43: the old 30
     * second window was a hole, a blocked app reopened right after
     * the block screen sent the user Home stayed usable for up to
     * 30 seconds. 3 seconds is enough to stop poll spam, because
     * once the block screen is up the foreground is KidFort itself
     * and later polls return early anyway.
     */
    private val lastBlockShownAt = mutableMapOf<String, Long>()
    private var lastUsageAccessWarningAt = 0L

    private suspend fun checkForegroundApp() {
        val foreground = try {
            UsageStatsHelper(this).foregroundPackage()
        } catch (e: Exception) { null }
        if (foreground == null) {
            // Round 8 item 46: when Usage Access is not granted,
            // UsageStats returns nothing, so the watch sees no
            // foreground app at all and nothing is ever blocked or
            // counted, with no visible reason. Tell the parent once
            // an hour that Usage Access is off, instead of failing
            // silently while the UI claims blocking is on.
            val now = System.currentTimeMillis()
            if (now - lastUsageAccessWarningAt > 3_600_000L) {
                lastUsageAccessWarningAt = now
                try {
                    if (!UsageStatsHelper(this).hasUsageAccess()) {
                        AlertNotifier.postDeduped(
                            this, "usage-access-off",
                            getString(R.string.usage_access_off_title),
                            getString(R.string.usage_access_off_text),
                            3_600_000L
                        )
                    }
                } catch (e: Exception) { /* Warning is best effort. */ }
            }
            return
        }
        if (foreground.startsWith("kidfort.rarestudio.com")) {
            ReelsCounterOverlay.hide()
            return
        }
        // Round 7 item 45: reels are counted BEFORE the rules are
        // loaded, and for the subject (first child, or "self" when
        // no child exists). The old code counted only after a
        // successful rules load, and EnforcementRules.load returned
        // null whenever nothing was set yet, so seconds were never
        // recorded, the counter stayed at zero and a limit set later
        // started from nothing. Seconds are always recorded while
        // a reels app is open, even with no limit set, so the
        // counter overlay and a limit set later today see the real
        // time already watched.
        val isReels = ReelsGate.isReelsApp(foreground)
        val subjectId = try {
            KidFortDatabase.get(applicationContext).childDao()
                .observeChildren().first().firstOrNull()?.id
        } catch (e: Exception) { null } ?: ReelsSettings.SELF_ID
        val reelsSettings = ReelsSettings(applicationContext)
        if (isReels) {
            try {
                ReelsGate.recordReelsSeconds(
                    reelsSettings,
                    subjectId,
                    (POLL_MILLIS / 1000).toInt()
                )
            } catch (e: Exception) { /* Counting must never crash the watch. */ }
        }
        val rules = EnforcementRules.load(this) ?: run {
            // No rule is set at all, but a reels app is open: still
            // show the live counter with the seconds just recorded,
            // instead of showing nothing until a limit exists.
            if (isReels) {
                try {
                    val watched = ReelsGate.effectiveReelsWatched(
                        reelsSettings.secondsToday(subjectId),
                        reelsSettings.scrollReelsToday(subjectId)
                    )
                    ReelsCounterOverlay.show(
                        this,
                        getString(R.string.overlay_reels_watched, watched),
                        limitReached = false
                    )
                } catch (e: Exception) { /* Counter is best effort. */ }
            } else {
                ReelsCounterOverlay.hide()
            }
            return
        }
        // Item 29: the counter floats over any reels app in the
        // foreground, even when no other rule is set. Only hide it
        // here when no reels app is open at all.
        if (!rules.hasAnyRule() && !isReels) {
            ReelsCounterOverlay.hide()
            return
        }
        val reason = rules.blockReason(foreground, EnforcementRules.nowMinutes())
        if (reason == null) {
            // Reels app open and not yet blocked: show the live
            // premium counter pill at the top. Count form when a
            // count limit is set, time form when only a time limit
            // is set, watched-only when no limit is set at all.
            if (isReels) {
                ReelsCounterOverlay.show(this, overlayText(rules), limitReached = false)
            } else {
                ReelsCounterOverlay.hide()
            }
            return
        }
        // Limit reached: the chip gives way to the block screen.
        ReelsCounterOverlay.hide()
        val blockKey = "$foreground:$reason"
        val now = System.currentTimeMillis()
        // Round 8 item 46: the old 10 second window was a hole, a
        // blocked app reopened right after the block screen sent
        // the user Home stayed usable for up to 10 seconds. The
        // poll itself is 3 seconds, so 3 seconds is the tightest
        // window that still stops poll spam.
        if (now - (lastBlockShownAt[blockKey] ?: 0L) < 3_000L) return
        lastBlockShownAt[blockKey] = now
        val appName = try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(foreground, 0)
            ).toString()
        } catch (e: PackageManager.NameNotFoundException) { foreground }
        val shown = EnforcementActions.showBlockScreen(
            this, appName, reason, rules.blockDetail(reason, foreground)
        )
        if (!shown) {
            // Overlay not granted: one notification per block event,
            // deduplicated for 5 minutes, never one per poll.
            AlertNotifier.postDeduped(
                this, "block:$blockKey",
                "This app has been blocked",
                "$appName is blocked on this phone. ${EnforcementActions.reasonText(reason)} " +
                    "The block screen needs \"Display over other apps\" to appear."
            )
        }
        EnforcementActions.recordBlockedAttempt(this, rules.childId, foreground, appName, reason)
    }

    /** Text for the floating counter pill, from the live snapshot. */
    private fun overlayText(rules: EnforcementSnapshot): String {
        return if (rules.reelsLimit > 0) {
            getString(
                R.string.overlay_reels_count,
                rules.reelsWatched,
                rules.reelsLeft.coerceAtLeast(0)
            )
        } else if (rules.reelsTimeLimitMinutes > 0) {
            getString(
                R.string.overlay_reels_time,
                ReelsGate.minutesWatched(rules.reelsSecondsToday),
                rules.reelsTimeLimitMinutes
            )
        } else {
            getString(R.string.overlay_reels_watched, rules.reelsWatched)
        }
    }

    override fun onDestroy() {
        ReelsCounterOverlay.hide()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "kidfort_protection"
        const val NOTIFICATION_ID = 3001
        const val POLL_MILLIS = 3000L

        fun start(context: Context) {
            val intent = Intent(context, ForegroundWatchService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ForegroundWatchService::class.java))
        }
    }
}
