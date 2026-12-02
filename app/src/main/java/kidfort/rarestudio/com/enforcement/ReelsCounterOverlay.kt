package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kidfort.rarestudio.com.R

/**
 * Floating reels counter pill (item 29, premium redesign, round 8 item 48).
 *
 * While a reels app is in the foreground, a big premium maroon
 * pill floats at the top of the screen over the app. It updates
 * on every watch-service poll (3 seconds) as the count changes.
 *
 * Round 10 item 67: the pill is a proper two-line premium card
 * now, not a single line of text in a bubble. A white circular
 * badge with a maroon play icon on the left, then two lines of
 * white text: a big bold 20sp line with the numbers ("12 watched,
 * 8 left") and a smaller 13sp line under it saying what the
 * numbers are ("Reels watched today"). Time form shows
 * "18 min of 30 min" with "Reels time today" under it. When the
 * quota is completed the pill turns a deeper maroon, the big line
 * says "Your Daily Quota is completed" and the small line says
 * "Complete tasks to unlock more reels". Solid maroon, 3dp white
 * border, minimum 320dp wide and 72dp tall, so it reads at a
 * glance on top of any reels app, never a tiny bubble.
 *
 * Round 9 item 56: the pill is the reference deep maroon, not
 * bright red, like every other KidFort accent now.
 *
 * Round 9 item 62: the pill is BIG and solid, not a tiny bubble.
 * Minimum width 320dp and minimum height 72dp, 20sp bold white
 * text, a 48dp white badge, 20dp side padding and 16dp vertical
 * padding, solid maroon with no transparency at all. It never
 * hides inside a small transparent bubble.
 *
 * Round 9 item 53: show() is now robust when the system removed
 * the pill behind our back. The old code kept the old view
 * reference forever, so if Android removed the overlay window
 * (for example when KidFort was swiped away), later show() calls
 * only updated the text of a dead view and nothing appeared on
 * screen. Now a view that is no longer attached to a window is
 * dropped and recreated, and a failed addView clears the stale
 * reference instead of keeping it.
 *
 * The pill never takes focus, so it cannot block the reels app
 * underneath, and it is removed the moment the reels app leaves
 * the foreground. It only appears when the overlay permission
 * ("Display over other apps") is granted; without it, nothing is
 * shown instead of crashing.
 */
object ReelsCounterOverlay {
    private var chip: LinearLayout? = null
    private var chipText: TextView? = null
    private var chipSubtitle: TextView? = null
    private var windowManager: WindowManager? = null

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics
        ).toInt()

    /**
     * Shows the pill, or updates its two lines when it is already
     * showing. [mode] is "count" (a reels count limit is set),
     * "time" (a reels time limit is set) or "watched" (no limit).
     * The big line carries the numbers, the small line says what
     * they are, so the pill is readable at a glance.
     */
    fun show(
        context: Context,
        watched: Int,
        left: Int,
        limit: Int,
        secondsToday: Int,
        mode: String
    ) {
        val appContext = context.applicationContext
        if (!EnforcementActions.canShowBlockScreen(appContext)) return
        val manager = windowManager
            ?: (appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).also {
                windowManager = it
            }
        val limitReached = limit > 0 && left <= 0
        val mainText: String
        val subText: String
        when {
            limitReached -> {
                mainText = appContext.getString(R.string.reels_quota_completed_title)
                subText = appContext.getString(R.string.overlay_quota_completed_subtitle)
            }
            mode == "time" -> {
                mainText = appContext.getString(
                    R.string.overlay_reels_time,
                    secondsToday / 60, limit
                )
                subText = appContext.getString(R.string.overlay_reels_time_subtitle)
            }
            mode == "count" -> {
                mainText = appContext.getString(R.string.overlay_reels_count, watched, left)
                subText = appContext.getString(R.string.overlay_reels_today_subtitle)
            }
            else -> {
                mainText = appContext.getString(R.string.overlay_reels_watched, watched)
                subText = appContext.getString(R.string.overlay_reels_today_subtitle)
            }
        }
        // Round 9 item 53: if the pill was removed by the system,
        // the old reference points at a dead view. Drop it and
        // build a fresh pill, or later updates go nowhere.
        if (chip != null && chip?.isAttachedToWindow != true) {
            chip = null
            chipText = null
            chipSubtitle = null
        }
        val view = chip
        if (view == null) {
            val pill = LinearLayout(appContext).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                // Round 10 item 67: BIG and solid, never a tiny
                // transparent bubble. Minimum 320dp wide and 72dp
                // tall for the two lines, solid maroon, 20sp bold
                // white text, a 48dp white badge. The pill is
                // opaque, and its size is a floor, not a wish:
                // short text still shows a big pill.
                val background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(appContext, 36f).toFloat()
                    setColor(
                        if (limitReached) Color.parseColor("#5A0A16")
                        else Color.parseColor("#7A0E1E")
                    )
                    setStroke(dp(appContext, 3f), Color.WHITE)
                }
                this.background = background
                minimumWidth = dp(appContext, 320f)
                minimumHeight = dp(appContext, 72f)
                val horizontal = dp(appContext, 20f)
                val vertical = dp(appContext, 14f)
                setPadding(horizontal, vertical, horizontal, vertical)
            }
            // Round 17 follow-up: the pill carries THIS APP'S ICON,
            // the KidFort shield, next to the count, so opening any
            // social app shows the KidFort icon plus the live reels
            // count. The old badge was a generic play triangle.
            val badge = ImageView(appContext).apply {
                setImageDrawable(
                    ContextCompat.getDrawable(appContext, R.drawable.ic_launcher_foreground)
                )
                // The shield PNG is full colour (the app's identity)
                // and already has transparent padding baked in, so
                // no tint and only a small inner padding here.
                val badgeBackground = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.WHITE)
                }
                background = badgeBackground
                val badgeSize = dp(appContext, 48f)
                layoutParams = LinearLayout.LayoutParams(badgeSize, badgeSize)
                val iconPadding = dp(appContext, 6f)
                setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            val textColumn = LinearLayout(appContext).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                val left = dp(appContext, 14f)
                setPadding(left, 0, 0, 0)
            }
            val label = TextView(appContext).apply {
                text = mainText
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.DEFAULT_BOLD
            }
            val subtitle = TextView(appContext).apply {
                text = subText
                setTextColor(Color.parseColor("#E8D5D8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT
            }
            textColumn.addView(label)
            textColumn.addView(subtitle)
            pill.addView(badge)
            pill.addView(textColumn)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(appContext, 56f)
            }
            try {
                manager.addView(pill, params)
                chip = pill
                chipText = label
                chipSubtitle = subtitle
            } catch (e: Exception) { /* Overlay not allowed: no chip, no crash. */ }
        } else {
            chipText?.text = mainText
            chipSubtitle?.text = subText
            val background = view.background as? GradientDrawable
            background?.setColor(
                if (limitReached) Color.parseColor("#5A0A16")
                else Color.parseColor("#7A0E1E")
            )
            background?.setStroke(dp(appContext, 3f), Color.WHITE)
        }
    }

    /** Removes the pill when it is showing. Safe to call when it is not. */
    fun hide() {
        val view = chip ?: return
        chip = null
        chipText = null
        chipSubtitle = null
        try {
            windowManager?.removeView(view)
        } catch (e: Exception) { /* Already removed. */ }
    }
}
