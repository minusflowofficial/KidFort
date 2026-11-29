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
 * Floating reels counter chip (item 29, premium redesign).
 *
 * While a reels app is in the foreground, a small rounded pill
 * floats at the top of the screen over the app: a red circular
 * badge with a white play icon, then clean white text showing
 * how many reels have been watched today and how many are left
 * ("12 watched, 8 left"). It updates on every watch-service
 * poll (3 seconds) as the count changes. When no count limit is
 * set it shows the time form instead ("18 min of 30 min" with a
 * time limit, or "12 watched" with no limit at all), so the
 * counter is never blank while reels are open. When the limit is
 * reached the pill turns solid red and says no more reels can
 * be watched, then the block screen takes over.
 *
 * The pill never takes touches or focus, so it cannot block the
 * reels app underneath, and it is removed the moment the reels
 * app leaves the foreground. It only appears when the overlay
 * permission ("Display over other apps") is granted; without it,
 * nothing is shown instead of crashing.
 *
 * Why it did not show before: the watch service only showed it
 * when a reels COUNT limit was set, and the seconds were only
 * recorded when a count limit was set. A time-only limit, Allow
 * Reels off, or no limit at all meant no chip and no counting.
 * Both are fixed: seconds are always recorded while a reels app
 * is open (ReelsGate), and the watch service shows the chip for
 * any reels app in the foreground.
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
        val view = chip
        if (view == null) {
            val pill = LinearLayout(appContext).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(appContext, 28f).toFloat()
                    setColor(
                        if (limitReached) Color.parseColor("#E11D2E")
                        else Color.parseColor("#E61A1A1A")
                    )
                    setStroke(
                        dp(appContext, 1.5f),
                        if (limitReached) Color.WHITE else Color.parseColor("#E11D2E")
                    )
                }
                this.background = background
                val horizontal = dp(appContext, 12f)
                val vertical = dp(appContext, 7f)
                setPadding(horizontal, vertical, horizontal, vertical)
            }
            val badge = ImageView(appContext).apply {
                setImageDrawable(
                    ContextCompat.getDrawable(appContext, R.drawable.ic_play_small)
                )
                val badgeBackground = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#E11D2E"))
                }
                background = badgeBackground
                val badgeSize = dp(appContext, 26f)
                layoutParams = LinearLayout.LayoutParams(badgeSize, badgeSize)
                val iconPadding = dp(appContext, 6f)
                setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
            }
            val label = TextView(appContext).apply {
                this.text = displayText
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                val left = dp(appContext, 8f)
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
                y = dp(appContext, 48f)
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
                if (limitReached) Color.parseColor("#E11D2E")
                else Color.parseColor("#E61A1A1A")
            )
            background?.setStroke(
                dp(appContext, 1.5f),
                if (limitReached) Color.WHITE else Color.parseColor("#E11D2E")
            )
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
