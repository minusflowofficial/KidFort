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
 * its Activity, and it shows the same KidFort message.
 *
 * Round 9 item 59: the overlay uses the same reference design as
 * the block screen Activity: maroon top with the KidFort shield
 * and name, the blocked app name in big white text, the blocked
 * app real icon in a circle overlapping the maroon area, the
 * KidFort shield, a white card with the per-reason message and a
 * big maroon Go Home button. It never shows without the overlay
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

    /**
     * Round 10 item 80: the status bar height in pixels, so the
     * top row never sits under the battery, time or signal icons.
     * Falls back to 24dp when the system dimension is missing.
     */
    private fun statusBarHeight(context: Context): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else dp(context, 24f)
    }

    /** Shows the full-screen block overlay. Returns false when the overlay permission is missing. */
    fun show(
        context: Context,
        appName: String,
        headline: String,
        detail: String?,
        parentUnlock: Boolean = false,
        appPackage: String? = null
    ): Boolean {
        val appContext = context.applicationContext
        if (!EnforcementActions.canShowBlockScreen(appContext)) return false
        mainHandler.post {
            try { showOnMainThread(appContext, appName, headline, detail, parentUnlock, appPackage) } catch (e: Exception) { /* No overlay, no crash. */ }
        }
        return true
    }

    private fun showOnMainThread(
        appContext: Context,
        appName: String,
        headline: String,
        detail: String?,
        parentUnlock: Boolean = false,
        appPackage: String? = null
    ) {
        hide()
        val manager = (appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).also {
            windowManager = it
        }
        // Item 59: the same reference layout as the block screen
        // Activity. Maroon header, app name, real app icon in a
        // circle overlapping the header, KidFort shield, white
        // message card, big maroon Go Home button.
        val root = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.WHITE)
        }
        val header = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#7A0E1E"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(appContext, 280f)
            )
        }
        val topRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val pad = dp(appContext, 20f)
            // Round 10 item 80: the overlay window draws under
            // the status bar, so the top row used to sit under
            // the battery, time and signal icons. Pad the top by
            // the real status bar height, so the shield, the name
            // and the warning icon stay inside their own limits.
            setPadding(pad, pad + statusBarHeight(appContext), pad, 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val shieldBox = android.widget.FrameLayout(appContext).apply {
            val size = dp(appContext, 40f)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(appContext, 10f).toFloat()
                setColor(Color.WHITE)
            }
            clipToOutline = true
        }
        val shieldTop = ImageView(appContext).apply {
            setImageDrawable(
                ContextCompat.getDrawable(appContext, R.drawable.ic_launcher_foreground)
            )
            // Round 10 item 65: no 1.66x zoom any more. The old
            // zoom cropped a black square out of the OLD png; the
            // new png is a full-bleed maroon tile, so zooming
            // would cut the shield edges off.
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        shieldBox.addView(shieldTop)
        val nameView = TextView(appContext).apply {
            text = "KidFort"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            val left = dp(appContext, 10f)
            setPadding(left, 0, 0, 0)
        }
        val warningView = ImageView(appContext).apply {
            setImageDrawable(
                ContextCompat.getDrawable(appContext, android.R.drawable.ic_dialog_alert)
            )
            setColorFilter(Color.WHITE)
            val size = dp(appContext, 24f)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                weight = 0f
            }
        }
        topRow.addView(shieldBox)
        topRow.addView(nameView)
        // Push the warning icon to the right end of the row.
        val spacer = android.view.View(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        }
        topRow.addView(spacer)
        topRow.addView(warningView)
        val appNameView = TextView(appContext).apply {
            text = appName
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val top = dp(appContext, 48f)
            setPadding(0, top, 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        header.addView(topRow)
        header.addView(appNameView)
        root.addView(header)
        // The blocked app real icon, half out of the maroon area.
        val appIcon = ImageView(appContext).apply {
            val icon = if (appPackage != null) {
                try { appContext.packageManager.getApplicationIcon(appPackage) } catch (e: Exception) { null }
            } else null
            if (icon != null) {
                setImageDrawable(icon)
            } else {
                setImageDrawable(
                    ContextCompat.getDrawable(appContext, R.drawable.ic_launcher_foreground)
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
                scaleX = 1.66f
                scaleY = 1.66f
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }
            val size = dp(appContext, 96f)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                topMargin = -dp(appContext, 48f)
                gravity = Gravity.CENTER_HORIZONTAL
            }
            clipToOutline = true
        }
        root.addView(appIcon)
        val shieldBoxBig = android.widget.FrameLayout(appContext).apply {
            val size = dp(appContext, 72f)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                topMargin = dp(appContext, 20f)
                gravity = Gravity.CENTER_HORIZONTAL
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(appContext, 20f).toFloat()
                setColor(Color.WHITE)
            }
            clipToOutline = true
        }
        val shieldBig = ImageView(appContext).apply {
            setImageDrawable(
                ContextCompat.getDrawable(appContext, R.drawable.ic_launcher_foreground)
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            scaleX = 1.66f
            scaleY = 1.66f
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        shieldBoxBig.addView(shieldBig)
        root.addView(shieldBoxBig)
        // White message card with the per-reason headline and detail.
        val card = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(appContext, 24f).toFloat()
                setColor(Color.WHITE)
            }
            elevation = dp(appContext, 8f).toFloat()
            val horizontal = dp(appContext, 24f)
            val top = dp(appContext, 20f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = horizontal
                rightMargin = horizontal
                topMargin = top
            }
            setPadding(horizontal, dp(appContext, 28f), horizontal, dp(appContext, 28f))
        }
        val headlineView = TextView(appContext).apply {
            text = headline
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        card.addView(headlineView)
        if (!detail.isNullOrBlank()) {
            val detailView = TextView(appContext).apply {
                text = detail
                setTextColor(Color.parseColor("#666666"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                val top = dp(appContext, 12f)
                setPadding(0, top, 0, 0)
            }
            card.addView(detailView)
        }
        root.addView(card)
        val button = Button(appContext).apply {
            // Round 9 item 57: a parent-only lock has no Go Home
            // escape on the overlay. Its button opens the parent
            // unlock screen instead, so the child cannot walk
            // around the lock through the overlay.
            text = if (parentUnlock) appContext.getString(R.string.lock_unlock_with_parent_pin)
            else appContext.getString(R.string.block_go_home)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            val background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(appContext, 28f).toFloat()
                setColor(Color.parseColor("#7A0E1E"))
            }
            this.background = background
            val horizontal = dp(appContext, 24f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(appContext, 56f)
            ).apply {
                leftMargin = horizontal
                rightMargin = horizontal
                topMargin = dp(appContext, 24f)
                bottomMargin = dp(appContext, 32f)
            }
            setOnClickListener {
                if (parentUnlock) openParentUnlock(appContext, appName, headline, detail, appPackage)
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
    private fun openParentUnlock(appContext: Context, appName: String, headline: String, detail: String?, appPackage: String? = null) {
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
                if (appPackage != null) putExtra("app_package", appPackage)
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
