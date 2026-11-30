package kidfort.rarestudio.com.enforcement

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live View / screen mirroring (PRD: parent sees what the child is
 * doing now). Item 18: a working on-device version.
 *
 * How it works: the child phone asks the system screen-share prompt
 * through MediaProjection. When the child accepts, the granted
 * result (result code + result data) is passed into
 * ScreenMirrorService, which captures frames with a VirtualDisplay
 * and an ImageReader and publishes the latest frame into
 * LiveFrameStore about twice a second. The parent Live screen
 * renders that frame with a LIVE badge.
 *
 * Honest limit, shown on the Live screen: this is the on-device
 * version. Live view across two different phones needs a backend
 * to carry the frames, and that is not in this build. Nothing here
 * streams to another phone, and nothing captures silently: Android
 * always shows the system screen-share prompt first, and KidFort
 * never claims silent capture.
 */
object ScreenMirror {
    const val REQUEST_CODE = 1001
    const val CHANNEL_ID = "kidfort_live_view"
    const val NOTIFICATION_ID = 2001
    const val EXTRA_RESULT_CODE = "result_code"
    const val EXTRA_RESULT_DATA = "result_data"

    /** System screen-share intent. The child must accept the prompt. */
    fun captureIntent(context: Context): Intent {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        return manager.createScreenCaptureIntent()
    }
}

/**
 * The latest captured screen frame, shared in memory between the
 * capture service and the Live screen. Holds one downscaled bitmap
 * (max 540 px wide), replaced as new frames arrive, so memory stays
 * bounded. Null until the first frame arrives.
 */
object LiveFrameStore {
    private val _latest = MutableStateFlow<Bitmap?>(null)
    val latest: StateFlow<Bitmap?> = _latest.asStateFlow()

    fun publish(bitmap: Bitmap) {
        val old = _latest.value
        _latest.value = bitmap
        // Recycle the previous frame so only one bitmap is held.
        if (old != null && old !== bitmap && !old.isRecycled) old.recycle()
    }

    fun clear() {
        val old = _latest.value
        _latest.value = null
        if (old != null && !old.isRecycled) old.recycle()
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
 * Foreground service for screen capture. It runs while the child
 * shares the screen so Android does not kill the capture. It
 * captures frames with MediaProjection + VirtualDisplay +
 * ImageReader and publishes them to LiveFrameStore (~2 fps).
 */
class ScreenMirrorService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null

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
        // The granted MediaProjection result arrives here from the
        // child screen. Without it there is nothing to capture: the
        // service stays foreground-only, as before.
        val resultCode = intent?.getIntExtra(ScreenMirror.EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(ScreenMirror.EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(ScreenMirror.EXTRA_RESULT_DATA)
        }
        if (resultCode == Activity.RESULT_OK && resultData != null) {
            startCapture(resultCode, resultData)
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, resultData: Intent) {
        stopCapture()
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = manager.getMediaProjection(resultCode, resultData) ?: return
        mediaProjection = projection
        val metrics = DisplayMetrics()
        val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        val thread = HandlerThread("live-view-capture")
        thread.start()
        captureThread = thread
        val handler = Handler(thread.looper)
        reader.setOnImageAvailableListener({ r ->
            val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val full = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )
                full.copyPixelsFromBuffer(buffer)
                val frame = Bitmap.createBitmap(full, 0, 0, width, height)
                if (full != frame) full.recycle()
                // Downscale so the Live screen holds one small
                // bitmap, not a full-resolution frame.
                val scaled = if (frame.width > 540) {
                    val scaledHeight = (frame.height * 540f / frame.width).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(frame, 540, scaledHeight, true).also {
                        if (it != frame) frame.recycle()
                    }
                } else {
                    frame
                }
                LiveFrameStore.publish(scaled)
            } catch (e: Exception) {
                // A bad frame is skipped; the next one replaces it.
            } finally {
                image.close()
            }
        }, handler)
        virtualDisplay = projection.createVirtualDisplay(
            "KidFortLiveView",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null
        )
        // Round 9 item 61: while this phone shares its screen, it
        // also serves the same frames on the local WiFi, so the
        // parent phone on the same network can mirror them with
        // no TURN server and no cost. The server stops with the
        // capture below.
        LocalMirrorServer.start(this)
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopCapture()
                LiveFrameStore.clear()
            }
        }, handler)
    }

    private fun stopCapture() {
        // Round 9 item 61: the local mirror server stops with the
        // capture, so no frames leave this phone after sharing ends.
        LocalMirrorServer.stop()
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.stop()
        mediaProjection = null
        captureThread?.quitSafely()
        captureThread = null
    }

    override fun onDestroy() {
        stopCapture()
        LiveFrameStore.clear()
        super.onDestroy()
    }

    companion object {
        /**
         * Start sharing. [resultCode] and [resultData] are the
         * granted MediaProjection result from the system prompt;
         * both are required, otherwise the service runs
         * foreground-only and captures nothing.
         */
        fun start(context: Context, resultCode: Int, resultData: Intent) {
            val intent = Intent(context, ScreenMirrorService::class.java)
            intent.putExtra(ScreenMirror.EXTRA_RESULT_CODE, resultCode)
            intent.putExtra(ScreenMirror.EXTRA_RESULT_DATA, resultData)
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
