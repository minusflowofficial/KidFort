package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Same-network screen mirroring (round 9 item 61, $0).
 *
 * When both phones are on the same WiFi, the child phone serves
 * its live screen frames on the local network and the parent
 * phone shows them, with no TURN server, no internet server and
 * no cost. The child side is a tiny MJPEG server: it takes the
 * frames ScreenMirrorService already captures into
 * LiveFrameStore, encodes them as JPEG at about 5 frames a
 * second, and serves them as a multipart stream on port 8765. It
 * advertises itself with Network Service Discovery as
 * "_kidfort._tcp.", so the parent phone finds it without typing
 * an IP address. The parent side discovers the service, connects
 * with a plain socket, reads the MJPEG stream and decodes each
 * JPEG frame into a bitmap for the Live screen.
 *
 * Honest limits: this only works when both phones are on the
 * same WiFi network. Mirroring over the internet needs a TURN
 * server to cross NAT, and that is NOT built here, exactly as
 * the user asked. Frames are local only: nothing leaves the
 * WiFi, nothing is recorded, and the stream stops the moment
 * screen sharing stops. A guest on the same WiFi could in
 * theory open the stream URL, so this is for a trusted home
 * network, and the parent is told so on the Live screen.
 */
data class MirrorDevice(val name: String, val host: InetAddress, val port: Int)

object LocalMirrorServer {
    const val PORT = 8765
    const val SERVICE_TYPE = "_kidfort._tcp."
    private const val TAG = "KidFortMirror"

    @Volatile
    var isRunning: Boolean = false
        private set

    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null

    /** Starts the MJPEG server and the NSD advert. Safe to call when already running. */
    fun start(context: Context) {
        if (isRunning) return
        try {
            val socket = ServerSocket(PORT)
            serverSocket = socket
            isRunning = true
            acceptThread = Thread({
                while (isRunning) {
                    try {
                        val client = socket.accept()
                        Thread({ serveClient(client) }, "kidfort-mirror-client").start()
                    } catch (e: IOException) {
                        if (isRunning) Log.w(TAG, "Mirror accept failed", e)
                    }
                }
            }, "kidfort-mirror-accept")
            acceptThread?.start()
            registerNsd(context.applicationContext)
        } catch (e: Exception) {
            Log.w(TAG, "Mirror server could not start", e)
            isRunning = false
            try { serverSocket?.close() } catch (ignored: Exception) { /* Ignore. */ }
            serverSocket = null
        }
    }

    /** Stops the server and removes the NSD advert. Safe to call when not running. */
    fun stop() {
        isRunning = false
        try { serverSocket?.close() } catch (e: Exception) { /* Ignore. */ }
        serverSocket = null
        acceptThread = null
        try {
            val listener = registrationListener
            if (listener != null && nsdManager != null) {
                nsdManager?.unregisterService(listener)
            }
        } catch (e: Exception) { /* Already unregistered. */ }
        registrationListener = null
        nsdManager = null
    }

    private fun registerNsd(appContext: Context) {
        try {
            val manager = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
            nsdManager = manager
            val info = NsdServiceInfo().apply {
                serviceName = "KidFort-" + Build.MODEL
                serviceType = SERVICE_TYPE
                port = PORT
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(service: NsdServiceInfo) { /* Advertised. */ }
                override fun onRegistrationFailed(service: NsdServiceInfo, errorCode: Int) {
                    Log.w(TAG, "Mirror NSD registration failed: $errorCode")
                }
                override fun onServiceUnregistered(service: NsdServiceInfo) { /* Gone. */ }
                override fun onUnregistrationFailed(service: NsdServiceInfo, errorCode: Int) { /* Ignore. */ }
            }
            registrationListener = listener
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            Log.w(TAG, "Mirror NSD unavailable", e)
        }
    }

    private fun serveClient(socket: Socket) {
        try {
            val out = BufferedOutputStream(socket.getOutputStream())
            out.write(
                ("HTTP/1.1 200 OK\r\n" +
                    "Content-Type: multipart/x-mixed-replace; boundary=frame\r\n" +
                    "Cache-Control: no-cache\r\n\r\n").toByteArray()
            )
            out.flush()
            while (isRunning && !socket.isClosed) {
                val bitmap = LiveFrameStore.latest.value
                if (bitmap == null || bitmap.isRecycled) {
                    Thread.sleep(200)
                    continue
                }
                val stream = ByteArrayOutputStream()
                try {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 65, stream)
                } catch (e: Exception) {
                    Thread.sleep(200)
                    continue
                }
                val bytes = stream.toByteArray()
                out.write(
                    ("--frame\r\nContent-Type: image/jpeg\r\n" +
                        "Content-Length: " + bytes.size + "\r\n\r\n").toByteArray()
                )
                out.write(bytes)
                out.write("\r\n".toByteArray())
                out.flush()
                Thread.sleep(200)
            }
        } catch (e: Exception) {
            /* Client went away: the stream just ends. */
        } finally {
            try { socket.close() } catch (e: Exception) { /* Ignore. */ }
        }
    }
}

/** Discovers child phones advertising KidFort mirroring on this WiFi. */
object LocalMirrorDiscovery {
    fun discover(context: Context): Flow<List<MirrorDevice>> = callbackFlow {
        val nsd = try {
            context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
        } catch (e: Exception) {
            close()
            return@callbackFlow
        }
        val found = mutableMapOf<String, MirrorDevice>()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) { /* Listening. */ }
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType != LocalMirrorServer.SERVICE_TYPE) return
                try {
                    nsd.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val host = resolved.host ?: return
                            found[resolved.serviceName] =
                                MirrorDevice(resolved.serviceName, host, resolved.port)
                            trySend(found.values.toList())
                        }
                        override fun onResolveFailed(service: NsdServiceInfo, errorCode: Int) { /* Ignore. */ }
                    })
                } catch (e: Exception) { /* Resolve unavailable. */ }
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                found.remove(service.serviceName)
                trySend(found.values.toList())
            }
            override fun onDiscoveryStopped(serviceType: String) { /* Done. */ }
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { /* No WiFi. */ }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) { /* Ignore. */ }
        }
        try {
            nsd.discoverServices(
                LocalMirrorServer.SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                listener
            )
        } catch (e: Exception) { /* Discovery unavailable. */ }
        awaitClose {
            try { nsd.stopServiceDiscovery(listener) } catch (e: Exception) { /* Ignore. */ }
        }
    }
}

/** Parent side: connects to one child phone and decodes its MJPEG stream into bitmaps. */
object LocalMirrorClient {
    private val _frame = MutableStateFlow<Bitmap?>(null)
    val frame: StateFlow<Bitmap?> = _frame.asStateFlow()

    private val _connected = MutableStateFlow<MirrorDevice?>(null)
    val connected: StateFlow<MirrorDevice?> = _connected.asStateFlow()

    private var job: Job? = null

    /** Connects to a discovered child phone. Replaces any existing connection. */
    fun connect(scope: CoroutineScope, device: MirrorDevice) {
        disconnect()
        _connected.value = device
        job = scope.launch(Dispatchers.IO) {
            var socket: Socket? = null
            try {
                val created = Socket()
                socket = created
                created.connect(InetSocketAddress(device.host, device.port), 5000)
                created.soTimeout = 10000
                val out = created.getOutputStream()
                out.write(
                    ("GET /stream HTTP/1.1\r\nHost: " +
                        device.host.hostAddress + ":" + device.port + "\r\n\r\n").toByteArray()
                )
                out.flush()
                val input = BufferedInputStream(created.getInputStream())
                while (true) {
                    val line = readLine(input) ?: break
                    if (line.isBlank()) break
                }
                while (isActive) {
                    var length = -1
                    while (true) {
                        val line = readLine(input) ?: break
                        if (line.isBlank()) break
                        if (line.startsWith("Content-Length:", ignoreCase = true)) {
                            length = line.substringAfter(":").trim().toIntOrNull() ?: -1
                        }
                    }
                    if (length <= 0) break
                    val bytes = ByteArray(length)
                    var read = 0
                    while (read < length) {
                        val n = input.read(bytes, read, length - read)
                        if (n == -1) break
                        read += n
                    }
                    if (read < length) break
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, read) ?: continue
                    val old = _frame.value
                    _frame.value = bitmap
                    if (old != null && old !== bitmap && !old.isRecycled) old.recycle()
                }
            } catch (e: Exception) {
                /* Connection lost: frames stop until the parent reconnects. */
            } finally {
                try { socket?.close() } catch (e: Exception) { /* Ignore. */ }
                clearFrame()
            }
        }
    }

    /** Disconnects and clears the last frame. Safe to call when not connected. */
    fun disconnect() {
        job?.cancel()
        job = null
        _connected.value = null
        clearFrame()
    }

    private fun clearFrame() {
        val old = _frame.value
        _frame.value = null
        if (old != null && !old.isRecycled) old.recycle()
    }

    private fun readLine(input: BufferedInputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val b = input.read()
            if (b == -1) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) break
            if (b != '\r'.code) sb.append(b.toChar())
        }
        return sb.toString()
    }
}
