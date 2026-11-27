package kidfort.rarestudio.com.enforcement

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * Device Admin receiver. Only force-lock is requested: no wipe and no
 * password reset policies (PRD Section 11).
 * Uninstall protection (FR-03): where Android makes full blocking
 * impossible on a normal install, removal must at minimum be detected
 * and reported (FR-04). That detection lives in TamperMonitor.
 */
class KidFortDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        // Tamper alert: Device Admin disabled. Queued to Room by
        // TamperMonitor in Milestone 2; in Milestone 1 this is a scaffold
        // hook only and must not be claimed as a working alert.
    }
}
