package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.util.WebFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.data.local.ReelsSettings

/**
 * Real VPN web filter (Milestone 2, PRD FR-20 to FR-23).
 *
 * Two modes, both with a real TUN interface established through
 * VpnService.Builder. The service only starts after the Android
 * system VPN consent dialog (VpnService.prepare).
 *
 * 1. PAUSED (ACTION_START with paused=true): the default route
 *    0.0.0.0/0 is added, so all traffic enters the tunnel, and
 *    every packet is dropped. The phone has no internet until
 *    Resume is tapped. This is the Pause Internet button.
 * 2. FILTER (ACTION_START with paused=false): only the well-known
 *    DNS servers are routed through the tunnel. Plain DNS queries
 *    (UDP port 53) are read, the hostname is checked against the
 *    blocked keywords, blocked queries are dropped with no answer,
 *    and allowed queries are forwarded to the first upstream that
 *    answers (8.8.8.8, then 1.1.1.1, then 8.8.4.4) through a
 *    protected socket and the real answer is written back into
 *    the tunnel. All other traffic bypasses the tunnel, so the
 *    internet keeps working. Round 18 item 111: ON means armed,
 *    not blocking. The filter starts only after a pre-flight DNS
 *    check proves the upstream answers, and it stops itself
 *    instead of banning the internet if forwarding dies later.
 *    A site is blocked only when it is actually opened.
 *
 * What this does NOT do, honestly: it cannot see DNS over HTTPS,
 * hardcoded DNS to an unlisted server, cached DNS records, or
 * IPv6 (only IPv4 packets are handled). SafeSearch forcing is a
 * URL parameter and cannot be applied at the DNS level. A blocked
 * site fails to resolve and the browser shows that it cannot be
 * reached; the block is at the network level, not a KidFort page.
 */
class KidFortVpnService : VpnService() {
    private var tun: ParcelFileDescriptor? = null
    @Volatile private var running = false
    private var workerThread: Thread? = null
    private var pausedMode = false
    private val blockedAlertAt = mutableMapOf<String, Long>()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** Round 10 item 83: the parent custom blocked sites, loaded
     * when the filter starts and cached, because the packet loop
     * cannot read DataStore on every DNS query. */
    @Volatile private var customBlockedHosts: Set<String> = emptySet()
    /** Round 17 item 106: the parent's category switches, cached
     * when the filter starts, because the packet loop cannot read
     * DataStore on every DNS query. */
    @Volatile private var adultBlocked: Boolean = true
    @Volatile private var gamblingBlocked: Boolean = true
    /** Round 18 item 111: how many DNS forwards in a row
     * answered nothing. At 5 the upstream is treated as dead
     * and the filter stops instead of banning the internet. */
    @Volatile private var consecutiveForwardFailures = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopFilter()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                pausedMode = intent.getBooleanExtra(EXTRA_PAUSED, false)
                if (pausedMode) {
                    startFilter()
                } else {
                    // Round 18 item 111: the filter is armed only
                    // after a pre-flight check proves the DNS path
                    // works. Without it, a dead upstream meant the
                    // tunnel swallowed every lookup and the whole
                    // internet looked banned the moment the filter
                    // was turned on.
                    serviceScope.launch { prepareFilterAndStart() }
                }
                return START_STICKY
            }
            else -> {
                // Restarted by the system after the process died
                // (START_STICKY with a null intent). Restore the
                // persisted pause, and the persisted Web Filter too:
                // round 17 item 106, the old code only restored the
                // pause, so a filter that was on silently stayed off
                // after the process died.
                serviceScope.launch {
                    val prefs = KidFortPreferences(applicationContext)
                    val paused = try {
                        prefs.internetPaused.first()
                    } catch (e: Exception) { false }
                    val filterOn = try {
                        prefs.webFilterEnabled.first()
                    } catch (e: Exception) { false }
                    if (paused) {
                        pausedMode = true
                        startFilter()
                    } else if (filterOn) {
                        pausedMode = false
                        prepareFilterAndStart()
                    } else {
                        stopSelf()
                    }
                }
                return START_STICKY
            }
        }
    }

    /**
     * Round 18 item 111: loads the block lists and proves the DNS
     * path works before the filter tunnel is established. The old
     * code loaded the lists asynchronously after the tunnel was
     * already up, and never checked that DNS forwarding worked at
     * all, so on a phone where the upstream was unreachable the
     * tunnel swallowed every lookup and the internet looked banned
     * the moment the filter was turned on. Now a failed check
     * aborts the start and the internet keeps working.
     */
    private suspend fun prepareFilterAndStart() {
        try {
            val prefs = KidFortPreferences(applicationContext)
            customBlockedHosts = prefs.blockedSites.first()
            adultBlocked = prefs.webFilterAdult.first()
            gamblingBlocked = prefs.webFilterGambling.first()
        } catch (e: Exception) { customBlockedHosts = emptySet() }
        if (!dnsPathWorks()) {
            postFilterFailedAlert()
            stopSelf()
            return
        }
        consecutiveForwardFailures = 0
        startFilter()
    }

    /**
     * Round 18 item 111: proves a DNS query can be answered before
     * the filter is armed. A protected socket sends one real query
     * for example.com to 8.8.8.8 and waits for the answer. When the
     * socket cannot be protected, or no answer comes back, the
     * filter must not start: starting it would route every lookup
     * into a tunnel that cannot answer, which is exactly the
     * "internet banned" the parent saw.
     */
    private fun dnsPathWorks(): Boolean {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            socket.soTimeout = 3000
            if (!protect(socket)) return false
            val query = buildDnsQuery("example.com")
            val server = InetAddress.getByName("8.8.8.8")
            socket.send(DatagramPacket(query, query.size, server, 53))
            val answer = ByteArray(4096)
            val received = DatagramPacket(answer, answer.size)
            socket.receive(received)
            received.length > 12 && readU16(received.data, 0) == 0x1234
        } catch (e: Exception) { false } finally {
            try { socket?.close() } catch (e: Exception) { /* Ignore. */ }
        }
    }

    /** One minimal DNS query (ID 0x1234, one A question) for [host]. */
    private fun buildDnsQuery(host: String): ByteArray {
        val labels = host.split(".").filter { it.isNotEmpty() }
        val out = java.io.ByteArrayOutputStream()
        out.write(0x12); out.write(0x34) // ID.
        out.write(0x01); out.write(0x00) // Standard query, recursion wanted.
        out.write(0x00); out.write(0x01) // QDCOUNT = 1.
        out.write(0x00); out.write(0x00) // ANCOUNT = 0.
        out.write(0x00); out.write(0x00) // NSCOUNT = 0.
        out.write(0x00); out.write(0x00) // ARCOUNT = 0.
        for (label in labels) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00) // End of QNAME.
        out.write(0x00); out.write(0x01) // QTYPE = A.
        out.write(0x00); out.write(0x01) // QCLASS = IN.
        return out.toByteArray()
    }

    /** Round 18 item 111: one alert when the filter cannot start, at most once an hour. */
    private fun postFilterFailedAlert() {
        val now = System.currentTimeMillis()
        if (now - lastFilterFailedAlertAt < 60 * 60 * 1000L) return
        lastFilterFailedAlertAt = now
        try {
            AlertNotifier.post(
                this,
                getString(R.string.web_filter),
                getString(R.string.web_filter_could_not_reach_dns)
            )
        } catch (e: Exception) { /* Best effort. */ }
    }

    private fun startFilter() {
        stopFilter()
        val builder = Builder()
            .setSession("KidFort")
            .addAddress("10.0.0.2", 32)
            .addDnsServer("8.8.8.8")
            .addDnsServer("8.8.4.4")
        if (pausedMode) {
            builder.addRoute("0.0.0.0", 0)
        } else {
            // Round 18 item 111: only the two declared DNS servers
            // are routed through the tunnel. The old code also
            // routed 1.1.1.1, 1.0.0.1 and 9.9.9.9, so any TCP
            // traffic to those addresses (for example Cloudflare
            // services on 1.1.1.1) was routed into the tunnel and
            // dropped, breaking things that had nothing to do with
            // the filter.
            builder.addRoute("8.8.8.8", 32)
            builder.addRoute("8.8.4.4", 32)
        }
        val fd = try {
            builder.establish()
        } catch (e: Exception) { null }
        if (fd == null) {
            // Consent revoked, or another VPN took over: say so
            // instead of leaving the UI claiming the pause works.
            AlertNotifier.post(
                this, getString(R.string.internet_pause_failed),
                getString(R.string.kidfort_could_not_start_the_vpn_check_vpn_con)
            )
            return
        }
        tun = fd
        running = true
        workerThread = Thread({ packetLoop() }, "kidfort-vpn").apply { start() }
    }

    private fun stopFilter() {
        running = false
        try { tun?.close() } catch (e: Exception) { /* Already closed. */ }
        tun = null
        workerThread?.interrupt()
        workerThread = null
    }

    override fun onDestroy() {
        stopFilter()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun packetLoop() {
        val fd = tun ?: return
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        val upstream = DatagramSocket()
        try {
            protect(upstream)
            upstream.soTimeout = 3000
        } catch (e: Exception) { /* Socket stays unprotected: its traffic still goes direct. */ }
        val buffer = ByteArray(32767)
        try {
            while (running) {
                val length = try {
                    input.read(buffer)
                } catch (e: Exception) { break }
                if (length <= 0) continue
                if (pausedMode) continue // Pause Internet: drop every packet.
                val packet = buffer.copyOf(length)
                try {
                    handlePacket(packet, output, upstream)
                } catch (e: Exception) { /* One bad packet must not kill the filter. */ }
            }
        } finally {
            try { upstream.close() } catch (e: Exception) { /* Ignore. */ }
            try { input.close() } catch (e: Exception) { /* Ignore. */ }
            try { output.close() } catch (e: Exception) { /* Ignore. */ }
        }
    }

    /**
     * IPv4 UDP port 53 only. Everything else is left alone: in
     * filter mode only DNS servers are routed here, so non-DNS
     * packets should not arrive at all.
     */
    private fun handlePacket(packet: ByteArray, output: FileOutputStream, upstream: DatagramSocket) {
        if (packet.size < 20) return
        if (packet[0].toInt() shr 4 != 4) return // IPv4 only.
        val headerLength = (packet[0].toInt() and 0x0F) * 4
        if (packet.size < headerLength + 8) return
        if (packet[9].toInt() and 0xFF != 17) return // UDP only.
        val dstPort = readU16(packet, headerLength + 2)
        if (dstPort != 53) return
        val dnsStart = headerLength + 8
        val host = parseDnsHostname(packet, dnsStart) ?: return
        // Round 10 item 83: built-in adult and gambling domains,
        // keyword matching and the parent custom blocked sites.
        // The filter covers the whole phone, browser and in-app
        // browsers alike, because it works on DNS. Round 17 item
        // 106: the category switches decide which lists apply.
        if (WebFilter.isBlocked(host, WebFilter.DEFAULT_BLOCKED_KEYWORDS, customBlockedHosts, adultBlocked, gamblingBlocked)) {
            recordBlockedHost(host)
            return // Drop: no answer, the name does not resolve.
        }
        val query = packet.copyOfRange(dnsStart, packet.size)
        val response = forwardDns(query, upstream)
        if (response == null) {
            // Round 18 item 111: fail open, never fail closed.
            // One dead lookup is a dropped query; five dead
            // lookups in a row means the upstream is gone, and
            // keeping the tunnel up would ban the whole internet
            // while the filter is on. Stop the filter instead and
            // say so, so the internet keeps working.
            if (++consecutiveForwardFailures >= 5) {
                failOpenFilter()
            }
            return
        }
        consecutiveForwardFailures = 0
        val reply = buildDnsReply(packet, headerLength, response) ?: return
        try { output.write(reply) } catch (e: Exception) { /* Tunnel closed. */ }
    }

    /**
     * Round 18 item 111: stops the filter when its DNS path is
     * dead, instead of leaving a tunnel up that answers nothing.
     * Called from the packet loop thread; stopping the service
     * tears the tunnel down and the phone falls back to its
     * normal DNS, so the internet keeps working.
     */
    private fun failOpenFilter() {
        running = false
        try {
            AlertNotifier.post(
                this,
                getString(R.string.web_filter),
                getString(R.string.web_filter_stopped_dns_failed)
            )
        } catch (e: Exception) { /* Best effort. */ }
        stopSelf()
    }

    /**
     * Round 18 item 111: sends the DNS query to the first
     * upstream that answers, instead of betting the whole
     * internet on 8.8.8.8 alone. The old code used one server
     * with one 3 second wait: when that server was unreachable
     * from the phone, every lookup timed out and the internet
     * looked banned the moment the filter was turned on.
     */
    private fun forwardDns(query: ByteArray, upstream: DatagramSocket): ByteArray? {
        for (serverName in listOf("8.8.8.8", "1.1.1.1", "8.8.4.4")) {
            try {
                upstream.soTimeout = 1500
                val server = InetAddress.getByName(serverName)
                upstream.send(DatagramPacket(query, query.size, server, 53))
                val answer = ByteArray(4096)
                val received = DatagramPacket(answer, answer.size)
                upstream.receive(received)
                return received.data.copyOf(received.length)
            } catch (e: Exception) { /* Try the next upstream. */ }
        }
        return null
    }

    /**
     * Rebuilds an IPv4/UDP packet carrying [dnsResponse], with
     * source and destination swapped, so the system resolver
     * accepts it as the answer to its query. UDP checksum is 0,
     * which IPv4 allows; the IP header checksum is recomputed.
     */
    private fun buildDnsReply(query: ByteArray, headerLength: Int, dnsResponse: ByteArray): ByteArray? {
        val totalLength = headerLength + 8 + dnsResponse.size
        val reply = ByteArray(totalLength)
        // IP header: copy the query header, swap addresses, fix length and checksum.
        query.copyInto(reply, 0, 0, headerLength)
        for (i in 0 until 4) {
            reply[12 + i] = query[16 + i] // Source becomes the old destination.
            reply[16 + i] = query[12 + i] // Destination becomes the old source.
        }
        reply[2] = (totalLength shr 8).toByte()
        reply[3] = totalLength.toByte()
        reply[10] = 0
        reply[11] = 0
        writeU16(reply, 10, ipChecksum(reply, headerLength))
        // UDP header: swap ports, fix length, checksum 0.
        val udpStart = headerLength
        val srcPort = readU16(query, udpStart)
        val dstPort = readU16(query, udpStart + 2)
        writeU16(reply, udpStart, dstPort)
        writeU16(reply, udpStart + 2, srcPort)
        writeU16(reply, udpStart + 4, 8 + dnsResponse.size)
        writeU16(reply, udpStart + 6, 0)
        dnsResponse.copyInto(reply, udpStart + 8)
        return reply
    }

    /** Reads the QNAME from a DNS query at [offset], or null when the packet is malformed. */
    private fun parseDnsHostname(packet: ByteArray, offset: Int): String? {
        if (packet.size < offset + 12) return null
        var pos = offset + 12
        val labels = mutableListOf<String>()
        while (pos < packet.size) {
            val length = packet[pos].toInt() and 0xFF
            if (length == 0) break
            if (length > 63 || pos + 1 + length > packet.size) return null
            labels.add(String(packet, pos + 1, length, Charsets.US_ASCII))
            pos += 1 + length
        }
        if (labels.isEmpty()) return null
        return labels.joinToString(".")
    }

    /**
     * Round 10 item 83: a blocked site is not only dropped at
     * DNS level. The parent gets an alert row in the Alerts feed
     * plus a notification, and the person opening the site sees
     * the same neutral KidFort block screen as every other
     * block, with no parent mention. One alert and one overlay
     * per host per minute, so a page retrying its DNS does not
     * spam either. When the overlay permission is off, the
     * overlay call returns false and the notification is all
     * the user sees, which the Controls screen states honestly.
     */
    private fun recordBlockedHost(host: String) {
        val now = System.currentTimeMillis()
        if (now - (blockedAlertAt[host] ?: 0L) < 60_000L) return
        blockedAlertAt[host] = now
        AlertNotifier.postAlert(
            this, ReelsSettings.SELF_ID, "BLOCKED_SITE",
            getString(R.string.blocked_website_attempt),
            getString(R.string.site_blocked_by_web_filter, host)
        )
        EnforcementActions.showBlockOverlay(
            this, host, "BLOCKED_SITE",
            getString(R.string.site_blocked_by_web_filter, host)
        )
    }

    private fun readU16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun writeU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value shr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }

    /** Standard ones-complement IP header checksum over [length] bytes. */
    private fun ipChecksum(header: ByteArray, length: Int): Int {
        var sum = 0
        var i = 0
        while (i + 1 < length) {
            sum += readU16(header, i)
            i += 2
        }
        if (i < length) sum += (header[i].toInt() and 0xFF) shl 8
        while (sum ushr 16 != 0) sum = (sum and 0xFFFF) + (sum ushr 16)
        return sum.inv() and 0xFFFF
    }

    companion object {
        const val ACTION_START = "kidfort.rarestudio.com.action.START_FILTER"
        const val ACTION_STOP = "kidfort.rarestudio.com.action.STOP_FILTER"
        const val EXTRA_PAUSED = "paused"
        /** Round 18 item 111: last filter-failed alert, so a restart
         * loop cannot spam the parent with the same alert. */
        @Volatile private var lastFilterFailedAlertAt = 0L
        // Round 10 item 83: the keyword and domain lists live in
        // WebFilter now, so there is one list, not two copies.

        /** Starts the filter. Call only after VpnService.prepare returned null (consent granted). */
        fun start(context: Context, paused: Boolean) {
            val intent = Intent(context, KidFortVpnService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PAUSED, paused)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, KidFortVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
