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
                post(appContext, title, message)
            } catch (e: Exception) { /* Notifications disabled: the Room row still exists. */ }
        }
    }
}
