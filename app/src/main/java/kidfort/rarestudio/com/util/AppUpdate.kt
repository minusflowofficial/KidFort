package kidfort.rarestudio.com.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app update flow for the Direct APK track.
 *
 * How updates work here: KidFort is installed directly from an APK,
 * not from Play, so there is no Play in-app update API to call. The
 * owner publishes a small update.json file next to the APK with the
 * new version code, version name, download link and notes. The app
 * shows the installed version, checks that file when the parent asks
 * in Settings, and when a newer version exists it shows the new
 * version and a Download button. Downloading opens the link in the
 * browser, and Android's own package installer shows the install
 * screen, so an update is never installed silently over the old
 * version without the user seeing it. Tapping Later dismisses the
 * prompt and nothing changes.
 *
 * update.json format, published by the owner:
 * {"versionCode": 2, "versionName": "1.0.1", "downloadUrl": "https://example.com/kidfort.apk", "notes": "Fixes..."}
 *
 * No update URL is built in: until the owner sets one in Settings,
 * the check reports that no update source is set, instead of
 * checking an invented address. Once KidFort is on Play, the Play
 * in-app update API is the right path instead of this file.
 */
data class LatestVersion(
    val versionCode: Long,
    val versionName: String,
    val downloadUrl: String,
    val notes: String = ""
)

sealed class UpdateCheckResult {
    /** No update URL is set yet. */
    data object NoSource : UpdateCheckResult()
    /** The installed version is the newest one the source knows about. */
    data class UpToDate(val installedVersionName: String) : UpdateCheckResult()
    /** A newer version is published. Nothing is downloaded until the parent taps Download. */
    data class Available(val latest: LatestVersion, val installedVersionName: String) : UpdateCheckResult()
    /** The check itself failed, for example no internet. Nothing was changed. */
    data class Failed(val message: String) : UpdateCheckResult()
}

object AppUpdate {
    data class InstalledVersion(val versionCode: Long, val versionName: String)

    /** Installed version from PackageManager, never guessed. */
    fun installedVersion(context: Context): InstalledVersion {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            InstalledVersion(code, info.versionName ?: "1.0.0")
        } catch (e: Exception) {
            InstalledVersion(1L, "1.0.0")
        }
    }

    /** True when the published version is newer than the installed one. Pure, no network. */
    fun isUpdateAvailable(installedCode: Long, latestCode: Long): Boolean = latestCode > installedCode

    /** Fetches update.json from the owner-set URL and compares it with the installed version. */
    suspend fun checkForUpdate(context: Context, updateUrl: String): UpdateCheckResult {
        if (updateUrl.isBlank()) return UpdateCheckResult.NoSource
        val installed = installedVersion(context)
        return try {
            val json = withContext(Dispatchers.IO) {
                val connection = URL(updateUrl).openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 8000
                    connection.readTimeout = 8000
                    connection.requestMethod = "GET"
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw IllegalStateException("Update check returned ${connection.responseCode}.")
                    }
                    connection.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    connection.disconnect()
                }
            }
            val parsed = JSONObject(json)
            val latest = LatestVersion(
                versionCode = parsed.optLong("versionCode", 0L),
                versionName = parsed.optString("versionName", ""),
                downloadUrl = parsed.optString("downloadUrl", ""),
                notes = parsed.optString("notes", "")
            )
            if (latest.versionCode <= 0L || latest.downloadUrl.isBlank()) {
                UpdateCheckResult.Failed("The update file is missing a version or a download link.")
            } else if (isUpdateAvailable(installed.versionCode, latest.versionCode)) {
                UpdateCheckResult.Available(latest, installed.versionName)
            } else {
                UpdateCheckResult.UpToDate(installed.versionName)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Failed(e.message ?: "Update check failed.")
        }
    }

    /** Opens the APK download link in the browser. The system installer handles the install. */
    fun openDownload(context: Context, downloadUrl: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) { /* No browser: the prompt stays, nothing is downloaded. */ }
    }
}
