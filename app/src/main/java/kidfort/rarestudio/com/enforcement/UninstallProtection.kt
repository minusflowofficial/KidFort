package kidfort.rarestudio.com.enforcement

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context

/**
 * Uninstall and delete protection on the child phone (PRD FR-03, FR-04).
 *
 * HONEST LIMIT, PLAY TRACK:
 * Full uninstall blocking is impossible on a normal Play install
 * without Device Owner provisioning. A normal install cannot stop
 * Android from uninstalling an app once Device Admin is removed.
 * The Play-track fallback is therefore:
 *   1. Device Admin with force-lock only (no wipe, no password reset).
 *      Removing Device Admin requires the parent PIN in the app, and
 *      the app asks for Device Admin again on next launch.
 *   2. Detection plus parent alert when Device Admin is disabled,
 *      when a protection permission is revoked, when the app is
 *      force-stopped repeatedly, or when uninstall is attempted.
 *   3. Re-registration on boot and on launch, so protection restarts
 *      unaided after reboot.
 * Do not claim full uninstall blocking for the Play build. It is not
 * true on a normal install, and claiming it would mislead the parent.
 */
object UninstallProtection {
    fun isDeviceAdminActive(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val component = ComponentName(context, KidFortDeviceAdminReceiver::class.java)
            dpm.isAdminActive(component)
        } catch (e: Exception) { false }
    }

    /** Locks the device now when Device Admin is active. Returns true only when lockNow was actually called. */
    fun lockDeviceNow(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            if (isDeviceAdminActive(context)) {
                dpm.lockNow()
                true
            } else {
                false
            }
        } catch (e: Exception) { false }
    }

    /** Tamper reasons that must create a parent alert (FR-04). */
    enum class TamperReason {
        DEVICE_ADMIN_DISABLED,
        PERMISSION_REVOKED,
        FORCE_STOPPED,
        UNINSTALL_ATTEMPTED,
        CLOCK_CHANGED
    }

    fun tamperTitle(reason: TamperReason): String = when (reason) {
        TamperReason.DEVICE_ADMIN_DISABLED -> "Protection was turned off"
        TamperReason.PERMISSION_REVOKED -> "A protection permission was removed"
        TamperReason.FORCE_STOPPED -> "KidFort was stopped"
        TamperReason.UNINSTALL_ATTEMPTED -> "Uninstall was attempted"
        TamperReason.CLOCK_CHANGED -> "Device clock was changed"
    }
}
