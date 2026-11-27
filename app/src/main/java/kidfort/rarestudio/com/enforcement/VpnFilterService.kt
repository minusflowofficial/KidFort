package kidfort.rarestudio.com.enforcement

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

/**
 * DNS web filter skeleton (PRD FR-20 to FR-23).
 * Starts only after the Android system VPN consent dialog. Blocked
 * domains return no result; allowed traffic is forwarded.
 * SKELETON in Milestone 1: the service, consent flow and on/off switch
 * are present in the UI, but DNS parsing and forwarding are not yet
 * implemented. Known limits must be stated honestly in the app:
 * hardcoded DNS, DNS over HTTPS, cached records, and no IPv6 in v1.
 * Do not claim web filtering as done until this service is verified
 * on a real device.
 */
class KidFortVpnService : VpnService() {
    private var tun: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Milestone 2: build the TUN interface, read DNS queries, check
        // them against the keyword and category lists, and forward the rest.
        return START_STICKY
    }

    override fun onDestroy() {
        tun?.close()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "kidfort.rarestudio.com.action.START_FILTER"
        const val ACTION_STOP = "kidfort.rarestudio.com.action.STOP_FILTER"
        // Default blocked keywords, hostname matching only, not page content.
        val DEFAULT_BLOCKED_KEYWORDS = listOf("porn", "xxx", "casino", "betting", "gambling")
    }
}
