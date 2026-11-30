package kidfort.rarestudio.com.enforcement

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import kidfort.rarestudio.com.data.local.KidFortDatabase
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
 * apps): it counts one reel per distinct scroll to the next reel
 * and stores that count in ReelsSettings. The enforced reels count
 * is the larger of this scroll count and the foreground-time
 * estimate, so a fast scroller is never under-counted by the clock
 * alone. Scrolls closer than 2 seconds apart count as one swipe,
 * because one swipe fires several scroll events. It does not read
 * captions, messages, passwords or any other app content, and it
 * never acts on the screen. When the service is off, the
 * foreground-time estimate still counts reels, so the limit keeps
 * working without it.
 */
class KidFortAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastScrollAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (!ReelsGate.isReelsApp(packageName)) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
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

    override fun onInterrupt() {
        // Nothing to clean up: the service only observes scrolls.
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val SCROLL_DEBOUNCE_MILLIS = 2000L
    }
}
