package kidfort.rarestudio.com.util

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/**
 * App language, applied at the very start.
 *
 * The language is stored in plain SharedPreferences, not DataStore,
 * because MainActivity must read it synchronously in
 * attachBaseContext, before any coroutine can run. The DataStore
 * LANGUAGE key is also written by the picker so the stored language
 * stays in one place in both stores, but SharedPreferences is the
 * source of truth for applying the locale.
 *
 * Honest limit: only strings in res/values translate. Most Compose
 * screens still use hardcoded English text in Kotlin, so picking a
 * language changes the resource strings (app name, tab labels and
 * the few shared strings) and the system locale for dates, but the
 * bulk of the screens stays in English until those literals are
 * moved to string resources. The picker says this on screen.
 */
object LocaleHelper {
    data class AppLanguage(val code: String, val nativeName: String, val englishName: String)

    val SUPPORTED = listOf(
        AppLanguage("en", "English", "English"),
        AppLanguage("ur", "اردو", "Urdu"),
        AppLanguage("ar", "العربية", "Arabic"),
        AppLanguage("es", "Español", "Spanish"),
        AppLanguage("fr", "Français", "French"),
        AppLanguage("hi", "हिन्दी", "Hindi")
    )

    private const val PREFS_NAME = "kidfort_locale"
    private const val KEY_LANGUAGE = "language_code"

    fun languageCode(context: Context): String {
        val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "en") ?: "en"
        return if (SUPPORTED.any { it.code == code }) code else "en"
    }

    fun languageFor(code: String): AppLanguage =
        SUPPORTED.firstOrNull { it.code == code } ?: SUPPORTED[0]

    /** Stores the language. Callers must recreate the activity for it to take effect. */
    fun setLanguageCode(context: Context, code: String) {
        val value = if (SUPPORTED.any { it.code == code }) code else "en"
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, value).apply()
    }

    /** Wraps a context with the stored language applied. Used in attachBaseContext. */
    fun wrap(context: Context): Context {
        val locale = Locale(languageCode(context))
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return context.createConfigurationContext(config)
    }

    /** Applies the stored language and restarts the current activity so every screen reloads. */
    fun applyAndRestart(activity: Activity, code: String) {
        setLanguageCode(activity, code)
        activity.recreate()
    }
}
