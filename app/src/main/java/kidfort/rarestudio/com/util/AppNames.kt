package kidfort.rarestudio.com.util

import android.content.Context

/**
 * Round 10 item 75: app display names. Everywhere the app shows
 * an app to a human, it shows the REAL app name from
 * PackageManager, never the raw package name. When the real label
 * cannot be read (the app is gone, or the label IS the package
 * name), the package string is cleaned into a readable name:
 * the last segment after the final dot, underscores and dashes
 * become spaces, camelCase splits into words, first letters are
 * capitalised. "app.entertainment.music" shows as "Music", never
 * as "app.entertainment.music". A raw package string is never
 * shown as a label anywhere: Apps list, Usage, Screen Time,
 * Weekly Report, Block screen, Alerts, everywhere.
 */
object AppNames {
    /** The real label for a package, or a cleaned name when the label cannot be read. */
    fun displayName(context: Context, packageName: String): String {
        val label = try {
            context.packageManager.getApplicationLabel(
                context.packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        } catch (e: Exception) { null }
        if (label != null && label != packageName) return label
        return cleanPackageName(packageName)
    }

    /** Cleans a raw package name into a readable label. No Context needed. */
    fun cleanPackageName(packageName: String): String {
        val last = packageName.substringAfterLast(".")
        val spaced = last.replace('_', ' ').replace('-', ' ')
        // Split camelCase: "myApp" becomes "my App".
        val split = spaced.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
        return split.split(" ").filter { it.isNotEmpty() }
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }
            .ifBlank { "App" }
    }
}
