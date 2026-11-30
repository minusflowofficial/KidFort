package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kidfort.rarestudio.com.R

/**
 * Full-screen KidFort block overlay (round 8, item 46).
 *
 * Root cause it fixes: the block screen is an Activity, and Android
 * 13 blocks background activity starts from a service. With the
 * overlay permission granted, a TYPE_APPLICATION_OVERLAY window
 * shown straight from the watch service has no such restriction,
 * so the block message appears even when the Activity launch is
 * refused. It is the fallback when showBlockScreen cannot start
 * its Activity, and it shows the same KidFort message: the shield,
 * the per-reason headline, the app name and the reason, with a
 * red Go Home button that sends the user to the launcher and
 * removes the overlay. It never shows without the overlay
 * permission, and it never takes focus, so it cannot trap the
 * user: the Go Home button is always visible.
 */
object BlockOverlayView {
    private var overlay: View? = null
    private var windowManager: WindowManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics
        ).toInt()

    /** Shows the full-screen block overlay. Returns false when the overlay permission is missing. */
    fun show(
        context: Context,
        appName: String,
        headline: String,
        detail: String?,
        parentUnlock: Boolean = false
    ): Boolean {
        val appContext = context.applicationContext
        if (!EnforcementActions.canShowBlockScreen(appContext)) return false
        mainHandler.post {
            try { showOnMainThread(appContext, appName, headline, detail, parentUnlock) } catch (e: Exception) { /* No overlay, no crash. */ }
        }
        return true
    }

    private fun showOnMainThread(
        appContext: Context,
        appName: String,
        headline: String,
        detail: String?,
        parentUnlock: Boolean = false
    ) {
        hide()
        val manager = (appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).also {
            windowManager = it
        }
        val root = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(appContext, 24f), dp(appContext, 64f), dp(appContext, 24f), dp(appContext, 32f))
        }
        val shield = ImageView(appContext).apply {
            setImageDrawable(
                ContextCompat.getDrawable(appContext, R.drawable.ic_launcher_foreground)
            )
            val size = dp(appContext, 96f)
            layoutParams = LinearLayout.LayoutParams(size, size)
        }
        val headlineView = TextView(appContext).apply {
            text = headline
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val top = dp(appContext, 24f)
            setPadding(0, top, 0, 0)
        }
        val appView = TextView(appContext).apply {
            text = appName
            setTextColor(Color.parseColor("#7A0E1E"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val top = dp(appContext, 12f)
            setPadding(0, top, 0, 0)
        }
        root.addView(shield)
        root.addView(headlineView)
        root.addView(appView)
        if (!detail.isNullOrBlank()) {
            val detailView = TextView(appContext).apply {
                text = detail
                setTextColor(Color.parseColor("#666666"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                val top = dp(appContext, 12f)
                setPadding(0, top, 0, 0)
            }
            root.addView(detailView)
        }
        val button = Button(appContext).apply {
            // Round 9 item 57: a parent-only lock has no Go Home
            // escape on the overlay. Its button opens the parent
            // unlock screen instead, so the child cannot walk
            // around the lock through the overlay.
            text = if (parentUnlock) appContext.getString(R.string.lock_unlock_with_parent_pin)
            else appContext.getString(R.string.block_go_home)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            val background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(appContext, 28f).toFloat()
                setColor(Color.parseColor("#7A0E1E"))
            }
            this.background = background
            val top = dp(appContext, 32f)
            val horizontal = dp(appContext, 32f)
            setPadding(horizontal, dp(appContext, 14f), horizontal, dp(appContext, 14f))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { this.topMargin = top; gravity = Gravity.CENTER_HORIZONTAL }
            setOnClickListener {
                if (parentUnlock) openParentUnlock(appContext, appName, headline, detail)
                else goHome(appContext)
            }
        }
        root.addView(button)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
        try {
            manager.addView(root, params)
            overlay = root
        } catch (e: Exception) { /* Overlay not allowed: no block view, no crash. */ }
    }

    private fun goHome(appContext: Context) {
        hide()
        try {
            val home = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            appContext.startActivity(home)
        } catch (e: Exception) { /* Launcher unavailable: overlay is already hidden. */ }
    }

    /** Round 9 item 57: opens the parent unlock screen from the overlay button. */
    private fun openParentUnlock(appContext: Context, appName: String, headline: String, detail: String?) {
        hide()
        try {
            val intent = Intent(
                appContext,
                kidfort.rarestudio.com.ui.screens.BlockScreenActivity::class.java
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("app_name", appName)
                putExtra("headline", headline)
                putExtra("parent_unlock", true)
                if (detail != null) putExtra("detail", detail)
            }
            appContext.startActivity(intent)
        } catch (e: Exception) { /* Unlock screen unavailable: overlay is already hidden. */ }
    }

    /** Removes the overlay when it is showing. Safe to call when it is not. */
    fun hide() {
        val view = overlay ?: return
        overlay = null
        try {
            windowManager?.removeView(view)
        } catch (e: Exception) { /* Already removed. */ }
    }
}
