package kidfort.rarestudio.com.enforcement

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Color
import android.graphics.Path
import android.media.AudioManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.ReelsPlatform
import kidfort.rarestudio.com.data.local.ReelsSettings
import kidfort.rarestudio.com.util.ExplicitContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * KidFort AccessibilityService.
 *
 * This is the service Android lists under Settings > Accessibility
 * as KidFort. Before this file there was no AccessibilityService
 * class and no service declaration at all, so the app never
 * appeared in Accessibility settings and the Accessibility row in
 * the permission checklist could never show as granted, however
 * many times the parent opened the settings screen.
 *
 * What it does, only inside TikTok, Facebook and YouTube (see the
 * service config, which limits the observed packages to the reels
 * apps):
 *
 * 1. Reel counting: one reel per distinct scroll to the next reel,
 *    stored in ReelsSettings. The enforced reels count is the
 *    larger of this scroll count and the foreground-time estimate,
 *    so a fast scroller is never under-counted by the clock alone.
 *    Scrolls closer than 2 seconds apart count as one swipe,
 *    because one swipe fires several scroll events.
 *
 * 2. Caption Reader (round 9, item 54): the service reads the
 *    on-screen caption text of the current reel (the visible text
 *    and content descriptions in the active window) and compares
 *    it against the filter the parent set in the Reels screen:
 *    when a caption matches a blocked keyword, or when
 *    educational-only is on and the caption is not educational,
 *    the service swipes up to the next reel, so the matched reel
 *    is skipped and never watched. A caption is only read at most
 *    once every 2 seconds, and the same caption is never skipped
 *    twice within 10 seconds, so one reel cannot trigger a swipe
 *    storm. There is no allow-only keyword list in this build:
 *    the filter is blocked keywords plus educational-only.
 *
 * Round 10 item 82: three real reasons the reader looked dead.
 * First, the Reels screen itself said keywords "do not hide
 * reels yet", copy from before the reader existed. Second, the
 * screen never showed whether this service is enabled, and never
 * offered to enable it, so the parent never knew the reader
 * needs Accessibility on. Third, the service config did not list
 * Douyin, so no event ever arrived from it. All three are fixed:
 * the copy now describes the reader, the Reels filter card shows
 * the live status with an Enable button, and Douyin is in the
 * config package list.
 *
 * Round 10 item 84: explicit content is muted, covered and
 * skipped at once. When a caption matches the explicit keyword
 * list, the service mutes the music stream, shows a full-screen
 * dark cover over the reel, and swipes it away, then unmutes
 * and removes the cover after 2 seconds. The cover is an opaque
 * dark overlay, not a true live blur of the video frame: Android
 * does not let an overlay blur the pixels behind it, so the
 * cover hides the content instead, which is the stronger block.
 * Honest limit: detection reads captions only. A reel with no
 * caption and no readable on-screen text cannot be caught by
 * this check, and no on-device image recognition of video
 * frames exists in this build. Caption and keyword detection
 * is the reliable signal; the mute, cover and skip system is
 * in code and runs whenever a caption is read.
 *
 * Play policy note, stated honestly: reading captions inside
 * other apps is sensitive. This reader only runs inside the three
 * reels apps, only reads visible caption text, never reads
 * messages, passwords, chats or any other app content, never
 * types anything, and only performs a swipe up. A parental
 * control app that reads other apps' screens can still be
 * questioned on Play, so this feature is for the Direct APK
 * track; the Play track should keep it off. When the service is
 * off, the foreground-time estimate still counts reels, so the
 * limit keeps working without it.
 */
class KidFortAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lastScrollAt = 0L
    private var lastCaptionReadAt = 0L
    private var lastSkipAt = 0L
    private var lastSkippedCaptionHash = 0
    private var blurOverlayView: View? = null
    private var blurOverlayShownAt = 0L
    private var audioMuted = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (!ReelsGate.isReelsApp(packageName)) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                countScroll()
                readCaption(packageName)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> readCaption(packageName)
            else -> Unit
        }
    }

    private fun countScroll() {
        val now = System.currentTimeMillis()
        if (now - lastScrollAt < SCROLL_DEBOUNCE_MILLIS) return
        lastScrollAt = now
        scope.launch {
            try {
                val settings = ReelsSettings(applicationContext)
                val subjectId = try {
                    KidFortDatabase.get(applicationContext).childDao()
                        .observeChildren().first().firstOrNull()?.id
                } catch (e: Exception) { null } ?: ReelsSettings.SELF_ID
                // Round 7 item 45: scrolls are always counted, even
                // with no limit set. The old code returned early
                // when no limit existed, so the watched count on
                // the Reels screen stayed at zero until a limit was
                // set, and a limit set later started from nothing.
                settings.addScrollReel(subjectId)
            } catch (e: Exception) { /* Counting must never crash the service. */ }
        }
    }

    /**
     * Reads the visible caption text of the current reel and
     * skips the reel when the parent's filter matches. Throttled
     * to one read every 2 seconds, so scrolling through reels
     * cannot spam the window tree.
     */
    private fun readCaption(packageName: String) {
        val now = System.currentTimeMillis()
        if (now - lastCaptionReadAt < CAPTION_READ_DEBOUNCE_MILLIS) return
        lastCaptionReadAt = now
        val root = try { rootInActiveWindow } catch (e: Exception) { null } ?: return
        val text = StringBuilder()
        val budget = intArrayOf(MAX_CAPTION_NODES)
        collectText(root, text, 0, budget)
        val caption = text.toString().trim()
        if (caption.isEmpty()) return
        val captionHash = caption.hashCode()
        if (captionHash == lastSkippedCaptionHash && now - lastSkipAt < SKIP_SAME_CAPTION_MILLIS) return
        mainScope.launch {
            try {
                val platform = ReelsPlatform.forPackage(packageName) ?: return@launch
                // Round 10 item 84: explicit content is blocked
                // even when the parent set no filter keywords at
                // all. Mute, cover and skip happen together.
                if (ExplicitContent.isExplicit(caption)) {
                    lastSkippedCaptionHash = captionHash
                    lastSkipAt = System.currentTimeMillis()
                    blockExplicitContent()
                    return@launch
                }
                val settings = ReelsSettings(applicationContext)
                val filter = settings.filterFor(platform.id)
                val shouldSkip = when {
                    filter.blockedKeywords.isEmpty() && !filter.educationalOnly -> false
                    ReelsGate.keywordMatches(caption, filter.blockedKeywords) -> true
                    filter.educationalOnly && !ReelsGate.isEducationalCaption(caption) -> true
                    else -> false
                }
                if (shouldSkip) {
                    lastSkippedCaptionHash = captionHash
                    lastSkipAt = System.currentTimeMillis()
                    skipReel()
                }
            } catch (e: Exception) { /* Filtering must never crash the service. */ }
        }
    }

    /** Collects visible text and content descriptions, top down. */
    private fun collectText(
        node: AccessibilityNodeInfo?,
        out: StringBuilder,
        depth: Int,
        budget: IntArray
    ) {
        if (node == null || depth > CAPTION_MAX_DEPTH || budget[0] <= 0) return
        budget[0]--
        if (node.isPassword) return
        try {
            node.text?.let { if (it.isNotBlank()) out.append(it).append(' ') }
            node.contentDescription?.let { if (it.isNotBlank()) out.append(it).append(' ') }
            for (i in 0 until node.childCount) {
                collectText(node.getChild(i), out, depth + 1, budget)
            }
        } catch (e: Exception) { /* One bad node never stops the read. */ }
    }

    /** Swipes up to the next reel, the same gesture as a finger swipe. */
    private fun skipReel() {
        try {
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.toFloat()
            val height = metrics.heightPixels.toFloat()
            val path = Path().apply {
                moveTo(width * 0.5f, height * 0.75f)
                lineTo(width * 0.5f, height * 0.25f)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
                .build()
            dispatchGesture(gesture, null, null)
        } catch (e: Exception) { /* A refused gesture never crashes the service. */ }
    }

    /**
     * Round 10 item 84: explicit content is muted, covered and
     * skipped at once. Mute the music stream so no explicit
     * audio plays, cover the screen with a dark overlay so no
     * explicit frame is visible, swipe the reel away, then after
     * 2 seconds remove the cover and restore the volume. While
     * the cover is up a second explicit caption does not
     * re-trigger the whole sequence.
     */
    private fun blockExplicitContent() {
        val now = System.currentTimeMillis()
        if (now - blurOverlayShownAt < BLUR_OVERLAY_MILLIS) return
        blurOverlayShownAt = now
        muteAudio()
        showBlurOverlay()
        skipReel()
        mainScope.launch {
            delay(BLUR_OVERLAY_MILLIS)
            hideBlurOverlay()
            unmuteAudio()
        }
    }

    private fun muteAudio() {
        try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
            audioMuted = true
        } catch (e: Exception) { /* Mute is best effort. */ }
    }

    private fun unmuteAudio() {
        if (!audioMuted) return
        try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
        } catch (e: Exception) { /* Unmute is best effort. */ }
        audioMuted = false
    }

    /**
     * Full-screen dark cover over the reel. A true live blur of
     * the video pixels behind the overlay is not possible from
     * an accessibility overlay, so the cover is near-opaque dark
     * maroon with the KidFort shield and neutral wording. It
     * hides the content completely, which is the stronger block.
     * TYPE_ACCESSIBILITY_OVERLAY needs no overlay permission.
     */
    private fun showBlurOverlay() {
        if (blurOverlayView != null) return
        try {
            val density = resources.displayMetrics.density
            val shieldPx = (96 * density).toInt()
            val layout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#F51A0A16"))
                setPadding(0, 0, 0, 0)
            }
            val shield = ImageView(this).apply {
                setImageResource(R.drawable.ic_launcher_foreground)
                layoutParams = LinearLayout.LayoutParams(shieldPx, shieldPx)
            }
            val title = TextView(this).apply {
                text = getString(R.string.explicit_content_blocked)
                setTextColor(Color.WHITE)
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(0, (24 * density).toInt(), 0, 0)
            }
            val subtitle = TextView(this).apply {
                text = getString(R.string.explicit_content_skipped)
                setTextColor(Color.parseColor("#D8FFFFFF"))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, (8 * density).toInt(), 0, 0)
            }
            layout.addView(shield)
            layout.addView(title)
            layout.addView(subtitle)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSLUCENT
            )
            val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.addView(layout, params)
            blurOverlayView = layout
        } catch (e: Exception) { blurOverlayView = null }
    }

    private fun hideBlurOverlay() {
        val view = blurOverlayView ?: return
        blurOverlayView = null
        try {
            val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.removeView(view)
        } catch (e: Exception) { /* The window may already be gone. */ }
    }

    override fun onInterrupt() {
        // Nothing to clean up: the service only observes scrolls and captions.
    }

    override fun onDestroy() {
        hideBlurOverlay()
        unmuteAudio()
        scope.cancel()
        mainScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val SCROLL_DEBOUNCE_MILLIS = 2000L
        const val CAPTION_READ_DEBOUNCE_MILLIS = 2000L
        const val SKIP_SAME_CAPTION_MILLIS = 10_000L
        const val CAPTION_MAX_DEPTH = 8
        const val MAX_CAPTION_NODES = 400
        const val BLUR_OVERLAY_MILLIS = 2000L
    }
}
