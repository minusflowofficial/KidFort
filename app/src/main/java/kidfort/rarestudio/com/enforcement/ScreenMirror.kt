package kidfort.rarestudio.com.enforcement

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * Live View / screen mirroring scaffold (PRD: parent sees what the
 * child is doing now). Honest scope, this build:
 *
 * - The child phone asks the system screen-share prompt through
 *   MediaProjection. Nothing is captured until the child accepts
 *   that prompt on the child phone.
 * - The capture service below holds the granted result and runs in
 *   the foreground. It does NOT stream frames anywhere yet: there
 *   is no backend connection to send frames to the parent, so no
 *   live video reaches the parent in this build.
 * - The parent side can request a live view. The request is stored
 *   in state and queued for sync. The child sees the request and
 *   can accept or decline it.
 *
 * What is NOT done here: frame capture loop, encoding, transport,
 * parent-side video rendering, and any silent capture. Silent
 * screen capture is not possible on Android without the on-device
 * prompt, and KidFort never claims it.
 */
object ScreenMirror {
    const val REQUEST_CODE = 1001
    const val CHANNEL_ID = "kidfort_live_view"
    const val NOTIFICATION_ID = 2001

    /** System screen-share intent. The child must accept the prompt. */
    fun captureIntent(context: Context): Intent {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        return manager.createScreenCaptureIntent()
    }
}

/** Live view request states, shared by parent and child screens. */
enum class LiveViewStatus {
    NOT_REQUESTED,
    REQUESTED,
    WAITING_CHILD,
    SHARING,
    DECLINED,
    NOT_AVAILABLE
}

/** Live View status text, localized. Composable so the text follows the selected language. */
@Composable
fun liveViewStatusText(status: LiveViewStatus): String = when (status) {
    LiveViewStatus.NOT_REQUESTED -> stringResource(R.string.live_view_not_requested)
    LiveViewStatus.REQUESTED -> stringResource(R.string.live_view_requested_waiting_for_the_child_to)
    LiveViewStatus.WAITING_CHILD -> stringResource(R.string.waiting_for_the_child_to_accept_the_screen_sh)
    LiveViewStatus.SHARING -> stringResource(R.string.screen_sharing_is_on_the_child_accepted_the_p)
    LiveViewStatus.DECLINED -> stringResource(R.string.the_child_declined_screen_sharing)
    LiveViewStatus.NOT_AVAILABLE -> stringResource(R.string.live_view_is_not_available_the_child_phone_ne)
}

/**
 * Foreground service stub for screen capture. It runs while the
 * child shares the screen so Android does not kill the capture.
 * Frame capture and streaming are not implemented in this build.
 */
class ScreenMirrorService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ScreenMirror.CHANNEL_ID,
                getString(R.string.live_view),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, ScreenMirror.CHANNEL_ID)
                .setContentTitle(getString(R.string.kidfort_live_view))
                .setContentText(getString(R.string.screen_sharing_is_on_the_parent_can_see_this))
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(getString(R.string.kidfort_live_view))
                .setContentText(getString(R.string.screen_sharing_is_on_the_parent_can_see_this))
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }
        startForeground(ScreenMirror.NOTIFICATION_ID, notification)
        // The granted MediaProjection result (result code and data)
        // arrives here from the child screen. Frame capture and
        // streaming are not implemented in this build, so the service
        // holds the foreground state only and stops on request.
        return START_NOT_STICKY
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, ScreenMirrorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ScreenMirrorService::class.java))
        }
    }
}
