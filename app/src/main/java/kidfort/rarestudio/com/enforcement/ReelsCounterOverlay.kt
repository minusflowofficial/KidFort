package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.graphics.Color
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
 * Floating reels counter chip (item 29, premium redesign, round 8 item 48).
 *
 * While a reels app is in the foreground, a big premium maroon
 * pill floats at the top of the screen over the app: a white
 * circular badge with a maroon play icon, then bold white text
 * showing how many reels have been watched today and how many
 * are left ("12 watched, 8 left"). It updates on every
 * watch-service poll (3 seconds) as the count changes. When no
 * count limit is set it shows the time form instead ("18 min of
 * 30 min" with a time limit, or "12 watched" with no limit at
 * all), so the counter is never blank while reels are open. When
 * the limit is reached the pill turns a deeper maroon and says no
 * more reels can be watched, then the block screen takes over.
 *
 * Round 9 item 56: the pill is the reference deep maroon, not
 * bright red, like every other KidFort accent now.
 *
 * Round 9 item 62: the pill is BIG and solid, not a tiny bubble.
 * Minimum width 320dp and minimum height 64dp, 20sp bold white
 * text, a 48dp white badge, 20dp side padding and 16dp vertical
 * padding, solid maroon with no transparency at all, so it reads
 * at a glance on top of any reels app. It never hides inside a
 * small transparent bubble.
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
    private var windowManager: WindowManager? = null

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics
        ).toInt()

    /** Shows the pill, or updates its text when it is already showing. */
    fun show(context: Context, text: String, limitReached: Boolean) {
        val appContext = context.applicationContext
        if (!EnforcementActions.canShowBlockScreen(appContext)) return
        val manager = windowManager
            ?: (appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).also {
                windowManager = it
            }
        val displayText = if (limitReached) {
            appContext.getString(R.string.no_more_reels_today)
        } else {
            text
        }
        // Round 9 item 53: if the pill was removed by the system,
        // the old reference points at a dead view. Drop it and
        // build a fresh pill, or later updates go nowhere.
        if (chip != null && chip?.isAttachedToWindow != true) {
            chip = null
            chipText = null
        }
        val view = chip
        if (view == null) {
            val pill = LinearLayout(appContext).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                // Round 9 item 62: BIG and solid, never a tiny
                // transparent bubble. Minimum 320dp wide and 64dp
                // tall, solid maroon, 20sp bold white text, a
                // 48dp white badge. The pill is opaque, and its
                // size is a floor, not a wish: short text still
                // shows a big pill.
                val background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(appContext, 32f).toFloat()
                    setColor(
                        if (limitReached) Color.parseColor("#5A0A16")
                        else Color.parseColor("#7A0E1E")
                    )
                    setStroke(dp(appContext, 3f), Color.WHITE)
                }
                this.background = background
                minimumWidth = dp(appContext, 320f)
                minimumHeight = dp(appContext, 64f)
                val horizontal = dp(appContext, 20f)
                val vertical = dp(appContext, 16f)
                setPadding(horizontal, vertical, horizontal, vertical)
            }
            val badge = ImageView(appContext).apply {
                setImageDrawable(
                    ContextCompat.getDrawable(appContext, R.drawable.ic_play_small)
                )
                // The play icon drawable is white, so tint it red
                // for the white badge, or it would be invisible.
                setColorFilter(Color.parseColor("#7A0E1E"))
                val badgeBackground = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.WHITE)
                }
                background = badgeBackground
                val badgeSize = dp(appContext, 48f)
                layoutParams = LinearLayout.LayoutParams(badgeSize, badgeSize)
                val iconPadding = dp(appContext, 10f)
                setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
            }
            val label = TextView(appContext).apply {
                this.text = displayText
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                val left = dp(appContext, 12f)
                setPadding(left, 0, 0, 0)
            }
            pill.addView(badge)
            pill.addView(label)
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
            } catch (e: Exception) { /* Overlay not allowed: no chip, no crash. */ }
        } else {
            chipText?.text = displayText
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
        try {
            windowManager?.removeView(view)
        } catch (e: Exception) { /* Already removed. */ }
    }
}
