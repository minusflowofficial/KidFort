package kidfort.rarestudio.com.enforcement

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import kidfort.rarestudio.com.data.local.AlertEntity
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Local alert delivery (Milestone 2).
 *
 * There is still no backend, so no alert can be delivered to a
 * different phone yet. What this does, on this phone, is real:
 * every alert is stored in Room (so the Alerts feed shows it) and
 * posted as a system notification (so the parent sees it even when
 * the app is not open). The sync queue still holds the same alert
 * for the backend, so nothing is lost when the backend arrives.
 * The UI must never claim remote delivery from this helper.
 */
object AlertNotifier {
    const val CHANNEL_ID = "kidfort_alerts"
    private const val CHANNEL_NAME = "KidFort alerts"

    /**
     * Block-event notification flood guard (Run #46 feedback).
     * The foreground watch polls every 3 seconds, so a blocked app
     * used to post a fresh notification on every poll, and a fresh
     * "blocked app opened" notification every minute while the app
     * stayed blocked. One block event gets one notification: repeats
     * of the same key are dropped for [BLOCK_NOTIFICATION_COOLDOWN_MILLIS],
     * and a repeat replaces the old notification instead of stacking
     * a new one, because the notification id is stable per key.
     */
    const val BLOCK_NOTIFICATION_COOLDOWN_MILLIS = 5 * 60 * 1000L
    private val lastNotificationAt = mutableMapOf<String, Long>()

    /** True when [key] was already notified inside the cooldown window. */
    @Synchronized
    fun recentlyNotified(key: String, cooldownMillis: Long = BLOCK_NOTIFICATION_COOLDOWN_MILLIS): Boolean {
        val now = System.currentTimeMillis()
        val last = lastNotificationAt[key] ?: 0L
        if (now - last < cooldownMillis) return true
        lastNotificationAt[key] = now
        return false
    }

    /**
     * Posts a notification at most once per [cooldownMillis] for the
     * same [key]. Repeats inside the window are dropped, and a repeat
     * after the window replaces the old notification (stable id),
     * never stacking a second one. Returns false when dropped.
     * Use this for block/limit events, never for SOS or tamper.
     */
    fun postDeduped(
        context: Context,
        key: String,
        title: String,
        message: String,
        cooldownMillis: Long = BLOCK_NOTIFICATION_COOLDOWN_MILLIS
    ): Boolean {
        if (recentlyNotified(key, cooldownMillis)) return false
        post(context, title, message, id = key.hashCode())
        return true
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    /** Posts a system notification only, no Room write. */
    fun post(context: Context, title: String, message: String, id: Int = System.currentTimeMillis().toInt()) {
        ensureChannel(context)
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
                .setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setAutoCancel(true)
                .build()
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    /**
     * Stores the alert in Room and posts the notification, on IO.
     * Used by SOS, tamper detection, geofence and block events.
     * The Room row is always written (the Alerts feed keeps every
     * event), but the notification is deduplicated: the same
     * child + type within the cooldown window does not post again,
     * so a blocked app left open cannot flood the phone with
     * repeat notifications. SOS and tamper callers pass their own
     * type, so their first notification is never suppressed.
     */
    fun postAlert(context: Context, childId: String, type: String, title: String, message: String) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                KidFortDatabase.get(appContext).alertDao().insert(
                    AlertEntity(
                        id = UUID.randomUUID().toString(), childId = childId, type = type,
                        title = title, message = message,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) { /* Room unavailable: notification below still fires. */ }
            try {
                // One notification per block event: a repeat of the
                // same child + type inside the cooldown is dropped.
                // The stable id also replaces the old notification
                // instead of stacking a new one.
                if (type == "BLOCKED_APP") {
                    postDeduped(appContext, "alert:$childId:$type", title, message)
                } else {
                    post(appContext, title, message)
                }
            } catch (e: Exception) { /* Notifications disabled: the Room row still exists. */ }
        }
    }
}
