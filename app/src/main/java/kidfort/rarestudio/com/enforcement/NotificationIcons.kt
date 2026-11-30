package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kidfort.rarestudio.com.R

/**
 * Round 10 item 79: the notification icon, the NEW maroon shield
 * everywhere. Every notification in the app used an Android system
 * icon (a lock, a location pin, an eye, a warning triangle), so
 * the notification shade still showed the old generic look and
 * never the KidFort shield. Now the small icon and the large icon
 * are both the user's new maroon shield icon
 * (ic_launcher_foreground.png, the Secure_Learning_Shield_Icon
 * artwork uploaded in round 9), in the watch service foreground
 * notification, the location service, Live View, and every alert
 * and block notification from AlertNotifier.
 *
 * One honest Android limit: the status bar small icon is tinted
 * white by the system, so in the thin status bar the shield shows
 * as a white silhouette. The full-colour maroon shield shows in
 * the notification shade, as the large icon, which is where the
 * parent actually sees it. The large icon is decoded once and
 * cached, scaled to 192dp, so a 1.26 MB 1254x1254 PNG is never
 * decoded again per notification.
 */
object NotificationIcons {
    /** The new maroon shield, used as the small notification icon everywhere. */
    fun smallIconRes(): Int = R.drawable.ic_launcher_foreground

    private var cachedLarge: Bitmap? = null

    /** The new maroon shield as a 192px bitmap for the notification large icon, or null when it cannot be decoded. */
    fun largeIcon(context: Context): Bitmap? {
        cachedLarge?.let { return it }
        return try {
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            val raw = BitmapFactory.decodeResource(
                context.resources, R.drawable.ic_launcher_foreground, options
            ) ?: return null
            val scaled = Bitmap.createScaledBitmap(raw, 192, 192, true)
            cachedLarge = scaled
            scaled
        } catch (e: Exception) { null }
    }
}
