package kidfort.rarestudio.com.enforcement

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kidfort.rarestudio.com.R

/**
 * Permission actions: every permission row in the setup checklist and in
 * Settings opens the exact Android settings screen for that permission,
 * and the granted state is re-read from the system, not from a stored
 * flag. Before this file the buttons called an empty lambda, so nothing
 * happened when the parent tapped them.
 *
 * No new permissions are declared here. Battery optimisation uses the
 * settings page (ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), which
 * needs no manifest permission; the request variant would need one.
 */
enum class PermissionKey(val id: String, val title: String, val why: String) {
    USAGE_ACCESS(
        "usage_access", "Usage Access",
        "Needed for screen time totals and app blocking."
    ),
    DEVICE_ADMIN(
        "device_admin", "Device Admin",
        "Needed for remote lock and uninstall protection. Force-lock only."
    ),
    VPN(
        "vpn", "VPN consent",
        "Needed for the web filter. Starts only after the system consent dialog."
    ),
    LOCATION(
        "location", "Location",
        "Needed for live location, safe zones and SOS."
    ),
    NOTIFICATIONS(
        "notifications", "Notifications",
        "Needed so the parent sees alerts."
    ),
    BATTERY(
        "battery", "Battery optimisation",
        "Needed so protection keeps running in the background. Turn optimisation off for KidFort."
    ),
    OVERLAY(
        "overlay", "Display over other apps",
        "Needed for the block screen to appear over a blocked app."
    ),
    ACCESSIBILITY(
        "accessibility", "Accessibility",
        "Needed to detect a blocked app opening and show the block screen."
    )
}

object PermissionActions {

    /** The exact Android settings screen for [key], or null when no screen exists. */
    fun openSettings(context: Context, key: PermissionKey) {
        val packageName = context.packageName
        val intent: Intent? = when (key) {
            PermissionKey.USAGE_ACCESS ->
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            PermissionKey.DEVICE_ADMIN -> deviceAdminIntent(context)
            // Item 20, the real bug: VpnService.prepare() returns
            // null when VPN consent is ALREADY granted, and the old
            // code then opened nothing at all, so tapping "Open
            // settings" did nothing. When consent is already
            // granted the button now opens the app details page
            // instead, so it always opens a real screen.
            PermissionKey.VPN -> vpnPrepareIntent(context) ?: appDetailsIntent(packageName)
            PermissionKey.LOCATION ->
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
            PermissionKey.NOTIFICATIONS ->
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
            PermissionKey.BATTERY ->
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            PermissionKey.OVERLAY ->
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
            PermissionKey.ACCESSIBILITY ->
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        }
        // Item 20: a button must never silently do nothing. If the
        // exact screen cannot open on this phone (some OEM ROMs
        // drop a settings action), fall back to the app details
        // page, which always exists.
        // Item 34: check the intent resolves first. An unresolvable
        // add-admin intent used to be fired anyway and vanished
        // without opening anything; now it falls back to app details.
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolves = try {
                intent.resolveActivity(context.packageManager) != null
            } catch (e: Exception) {
                false
            }
            try {
                if (resolves) context.startActivity(intent) else throw IllegalStateException("No activity for $key")
            } catch (e: Exception) {
                try {
                    val fallback = appDetailsIntent(packageName)
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                } catch (e2: Exception) {
                    // No settings screen could open; do not crash.
                }
            }
        }
    }

    /**
     * Items 34 and 35: the system activities for Device Admin and
     * VPN consent must be launched from an Activity with
     * startActivityForResult, not with a plain startActivity from a
     * context. Plain startActivity opened nothing on the parent
     * phone and the result was lost, so the checklist never
     * refreshed. The checklist launches these two intents through
     * Activity result launchers; other call sites keep using
     * openSettings above as a fallback.
     */
    fun deviceAdminIntent(context: Context): Intent {
        val admin = ComponentName(context, KidFortDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "KidFort uses Device Admin for remote lock only. It never wipes the phone."
            )
        }
    }

    /** The system VPN consent intent, or null when consent is already granted. */
    fun vpnPrepareIntent(context: Context): Intent? = VpnService.prepare(context)

    private fun appDetailsIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }

    /**
     * Item 20: why the app may not even appear in Accessibility.
     * On Android 13 and later, an app installed outside the Play
     * Store cannot be turned on in Accessibility until the user
     * taps "Allow restricted settings" in App info (three dots).
     * The checklist shows this hint under the Accessibility row,
     * so the parent knows where to look instead of thinking the
     * button is broken. Only Accessibility is affected this way;
     * the other permissions open their screens directly.
     */
    fun restrictedSettingsHint(context: Context, key: PermissionKey): String? {
        if (key != PermissionKey.ACCESSIBILITY) return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return context.getString(R.string.accessibility_restricted_settings_hint)
    }

    /** Re-reads the real granted state from the system. Never trusts a stored flag. */
    fun isGranted(context: Context, key: PermissionKey): Boolean {
        return when (key) {
            PermissionKey.USAGE_ACCESS -> UsageStatsHelper(context).hasUsageAccess()
            PermissionKey.DEVICE_ADMIN -> {
                val manager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                manager.isAdminActive(ComponentName(context, KidFortDeviceAdminReceiver::class.java))
            }
            PermissionKey.VPN -> VpnService.prepare(context) == null
            PermissionKey.LOCATION -> ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            PermissionKey.NOTIFICATIONS -> NotificationManagerCompat.from(context).areNotificationsEnabled()
            PermissionKey.BATTERY -> {
                val manager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.isIgnoringBatteryOptimizations(context.packageName)
                } else {
                    true
                }
            }
            PermissionKey.OVERLAY -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.canDrawOverlays(context)
                } else {
                    true
                }
            }
            PermissionKey.ACCESSIBILITY -> {
                val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
                val enabled = manager.getEnabledAccessibilityServiceList(
                    AccessibilityServiceInfo.FEEDBACK_ALL_MASK
                )
                enabled.any { it.resolveInfo.serviceInfo.packageName == context.packageName }
            }
        }
    }

    /** Usage Access through AppOps is stricter than the UsageStats query alone. */
    @Suppress("unused")
    fun hasUsageAccessStrict(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(), context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
