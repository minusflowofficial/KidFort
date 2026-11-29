package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * Floating reels counter chip.
 *
 * While a reels app is in the foreground and a reels limit is set,
 * a small rounded chip sits at the top of the screen and shows the
 * live count: how many reels have been watched today and how many
 * are left. It updates on every watch-service poll (3 seconds) as
 * the count changes, and when the limit is reached it says no more
 * reels can be watched, then the block screen takes over. The chip
 * never takes touches or focus, so it cannot block the reels app
 * underneath, and it is removed the moment the reels app leaves
 * the foreground. It only appears when the overlay permission
 * ("Display over other apps") is granted; without it, nothing is
 * shown instead of crashing.
 */
object ReelsCounterOverlay {
    private var chip: TextView? = null
    private var windowManager: WindowManager? = null

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics
        ).toInt()

    /** Shows the chip, or updates its text when it is already showing. */
    fun show(context: Context, watched: Int, left: Int, limitReached: Boolean) {
        val appContext = context.applicationContext
        if (!EnforcementActions.canShowBlockScreen(appContext)) return
        val manager = windowManager
            ?: (appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).also {
                windowManager = it
            }
        val text = if (limitReached) {
            appContext.getString(kidfort.rarestudio.com.R.string.no_more_reels_today)
        } else {
            appContext.getString(
                kidfort.rarestudio.com.R.string.reels_counter_watched_left, watched, left
            )
        }
        val view = chip
        if (view == null) {
            val chipView = TextView(appContext).apply {
                this.text = text
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                val background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(appContext, 24f).toFloat()
                    setColor(Color.parseColor("#CC111111"))
                }
                this.background = background
                val horizontal = dp(appContext, 14f)
                val vertical = dp(appContext, 8f)
                setPadding(horizontal, vertical, horizontal, vertical)
            }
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
                manager.addView(chipView, params)
                chip = chipView
            } catch (e: Exception) { /* Overlay not allowed: no chip, no crash. */ }
        } else {
            view.text = text
        }
    }

    /** Removes the chip when it is showing. Safe to call when it is not. */
    fun hide() {
        val view = chip ?: return
        chip = null
        try {
            windowManager?.removeView(view)
        } catch (e: Exception) { /* Already removed. */ }
    }
}
