package kidfort.rarestudio.com.enforcement

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kidfort.rarestudio.com.R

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
        // Tamper alert, Milestone 2: Device Admin was disabled, so
        // protection is weakened. Stored in Room and posted as a
        // notification on this phone; remote delivery still needs
        // the backend. Round 12 item 86: the old code dropped the
        // alert entirely when no child existed yet
        // (firstOrNull() ?: return), which is exactly the user's
        // phone: no child added, so no alert ever appeared. The
        // alert now falls back to the "parent" id, and the Alerts
        // feed shows every alert, so it is always visible.
        try {
            val db = kidfort.rarestudio.com.data.local.KidFortDatabase.get(context)
            CoroutineScope(Dispatchers.IO).launch {
                val childId = try {
                    db.childDao().observeChildren().first().firstOrNull()?.id
                } catch (e: Exception) { null } ?: "parent"
                AlertNotifier.postAlert(
                    context, childId, "TAMPER",
                    UninstallProtection.tamperTitle(UninstallProtection.TamperReason.DEVICE_ADMIN_DISABLED),
                    context.getString(R.string.protection_was_weakened_on_the_child_phone_ch)
                )
            }
        } catch (e: Exception) { /* Never crash the receiver on a tamper alert. */ }
    }
}
