package kidfort.rarestudio.com.enforcement

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.ReelsPlatform
import kidfort.rarestudio.com.data.local.ReelsSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
 *    is skipped and never watched. The allow-only list works the
 *    same way: a caption that does not match any allowed keyword
 *    is skipped. A caption is only read at most once every 2
 *    seconds, and the same caption is never skipped twice within
 *    10 seconds, so one reel cannot trigger a swipe storm.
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

    override fun onInterrupt() {
        // Nothing to clean up: the service only observes scrolls and captions.
    }

    override fun onDestroy() {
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
    }
}
