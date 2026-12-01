package com.example.wearsync

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.data.OpalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom

data class WatchBridgeState(
    val isEnabled: Boolean = false,
    val isRunning: Boolean = false,
    val port: Int = LocalWatchSyncServer.DEFAULT_PORT,
    val hostAddresses: List<String> = emptyList(),
    val pairingPin: String = "0000",
    val lastWatchIp: String? = null,
    val lastSyncAtMillis: Long = 0L,
    val errorMessage: String? = null
) {
    val primaryHost: String?
        get() = hostAddresses.firstOrNull()
}

object LocalWatchSyncServer {

    const val DEFAULT_PORT = 8765
    const val NSD_SERVICE_TYPE = "_flowstate._tcp."
    private const val PREFS_NAME = "flowstate_watch_bridge"
    private const val PREF_ENABLED = "bridge_enabled"
    private const val PREF_PIN = "pairing_pin"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val secureRandom = SecureRandom()

    private val _state = MutableStateFlow(WatchBridgeState())
    val state: StateFlow<WatchBridgeState> = _state.asStateFlow()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var acceptJob: Job? = null

    @Volatile
    private var nsdManager: NsdManager? = null

    @Volatile
    private var registrationListener: NsdManager.RegistrationListener? = null

    fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPin = prefs.getString(PREF_PIN, null)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
            ?: generatePin().also { prefs.edit().putString(PREF_PIN, it).apply() }
        val wasEnabled = prefs.getBoolean(PREF_ENABLED, false)
        val ips = discoverLocalIpv4Addresses()
        _state.value = _state.value.copy(
            isEnabled = wasEnabled,
            pairingPin = savedPin,
            hostAddresses = ips
        )
        if (wasEnabled && !_state.value.isRunning) {
            start(appContext)
        }
    }

    fun start(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val pin = prefs.getString(PREF_PIN, null)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
                ?: generatePin().also { prefs.edit().putString(PREF_PIN, it).apply() }
            prefs.edit().putBoolean(PREF_ENABLED, true).apply()

            if (acceptJob?.isActive == true && serverSocket?.isClosed == false) {
                _state.value = _state.value.copy(
                    isEnabled = true,
                    isRunning = true,
                    pairingPin = pin,
                    hostAddresses = discoverLocalIpv4Addresses(),
                    errorMessage = null
                )
                return
            }

            try {
                val socket = try {
                    ServerSocket(DEFAULT_PORT).apply { reuseAddress = true }
                } catch (_: Throwable) {
                    ServerSocket(0).apply { reuseAddress = true }
                }
                val boundPort = socket.localPort
                serverSocket = socket

                val ips = discoverLocalIpv4Addresses()
                _state.value = _state.value.copy(
                    isEnabled = true,
                    isRunning = true,
                    port = boundPort,
                    hostAddresses = ips,
                    pairingPin = pin,
                    errorMessage = null
                )

                registerNsdService(appContext, boundPort)

                acceptJob = scope.launch {
                    while (isActive && !socket.isClosed) {
                        try {
                            val client = socket.accept()
                            launch { handleClientSocket(appContext, client) }
                        } catch (_: Throwable) {
                            if (socket.isClosed) break
                        }
                    }
                }
            } catch (e: Throwable) {
                _state.value = _state.value.copy(
                    isEnabled = true,
                    isRunning = false,
                    pairingPin = pin,
                    hostAddresses = discoverLocalIpv4Addresses(),
                    errorMessage = e.message ?: "Unable to start Wi-Fi bridge"
                )
            }
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_ENABLED, false)
                .apply()

            unregisterNsdService()
            acceptJob?.cancel()
            acceptJob = null
            try {
                serverSocket?.close()
            } catch (_: Throwable) {
            }
            serverSocket = null

            _state.value = _state.value.copy(
                isEnabled = false,
                isRunning = false,
                errorMessage = null
            )
        }
    }

    fun refreshNetworkAddresses() {
        _state.value = _state.value.copy(hostAddresses = discoverLocalIpv4Addresses())
    }

    fun regeneratePin(context: Context) {
        val newPin = generatePin()
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_PIN, newPin)
            .apply()
        _state.value = _state.value.copy(pairingPin = newPin)
    }

    private fun handleClientSocket(appContext: Context, socket: Socket) {
        socket.use { s ->
            try {
                s.soTimeout = 5000
                val input = BufferedInputStream(s.getInputStream())
                val requestLine = readAsciiLine(input) ?: return
                val parts = requestLine.trim().split(' ')
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val rawTarget = parts[1]

                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = readAsciiLine(input) ?: break
                    if (line.isEmpty()) break
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        val key = line.substring(0, idx).trim().lowercase()
                        val value = line.substring(idx + 1).trim()
                        headers[key] = value
                    }
                }

                val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 65_536) ?: 0
                val bodyText = if (contentLength > 0) {
                    val buf = ByteArray(contentLength)
                    var readTotal = 0
                    while (readTotal < contentLength) {
                        val n = input.read(buf, readTotal, contentLength - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }
                    String(buf, 0, readTotal, StandardCharsets.UTF_8)
                } else {
                    ""
                }

                val path = rawTarget.substringBefore('?')
                val query = rawTarget.substringAfter('?', "")
                val queryPin = extractQueryParam(query, "pin")

                if (method == "GET" && path == "/ping") {
                    val pingBody = JSONObject().apply {
                        put("app", "Flowstate")
                        put("device", Build.MODEL ?: "Android Phone")
                    }.toString()
                    writeHttpResponse(s, 200, "OK", pingBody)
                    return
                }

                val bodyJson = if (bodyText.isNotBlank() && bodyText.trimStart().startsWith("{")) {
                    try {
                        JSONObject(bodyText)
                    } catch (_: Throwable) {
                        null
                    }
                } else {
                    null
                }

                val suppliedPin = (headers["x-flowstate-pin"]
                    ?: queryPin
                    ?: bodyJson?.optString("pin", ""))
                    ?.trim()
                    .orEmpty()

                if (suppliedPin != _state.value.pairingPin) {
                    writeHttpResponse(s, 401, "Unauthorized", """{"error":"invalid_pin"}""")
                    return
                }

                val remoteIp = s.inetAddress?.hostAddress
                when {
                    method == "GET" && path == "/sync" -> {
                        val snapshotJson = buildCurrentPhoneSnapshotJson(appContext)
                        recordWatchActivity(remoteIp)
                        writeHttpResponse(s, 200, "OK", snapshotJson)
                    }
                    method == "POST" && path == "/sync" -> {
                        if (bodyText.isNotBlank()) {
                            WearableCommandHandler.ingestWatchUploadBlocking(appContext, bodyText)
                        }
                        val snapshotJson = buildCurrentPhoneSnapshotJson(appContext)
                        recordWatchActivity(remoteIp)
                        writeHttpResponse(s, 200, "OK", snapshotJson)
                    }
                    method == "POST" && path == "/command" -> {
                        val command = (bodyJson?.optString("command", "") ?: bodyText).trim()
                        if (command.isNotEmpty()) {
                            WearableCommandHandler.executeCommandBlocking(appContext, command)
                        }
                        val snapshotJson = buildCurrentPhoneSnapshotJson(appContext)
                        recordWatchActivity(remoteIp)
                        writeHttpResponse(s, 200, "OK", snapshotJson)
                    }
                    else -> {
                        writeHttpResponse(s, 404, "Not Found", """{"error":"not_found"}""")
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildCurrentPhoneSnapshotJson(appContext: Context): String {
        val repo = OpalRepository.getInstance(appContext)
        val nowMillis = System.currentTimeMillis()
        return WearablePhoneSyncManager.buildSnapshotJson(
            session = repo.focusSession.value,
            progress = repo.focusProgress.value,
            stats = repo.stats.value,
            focusHistory = repo.focusHistory.value,
            weeklyGoal = repo.weeklyScreenTimeGoal.value,
            dailyScreenTimeHistory = repo.dailyScreenTimeHistory.value,
            distractingUsageHistory = repo.distractingAppUsageHistory.value,
            apps = repo.apps.value,
            syncedWatchSessionIds = repo.ingestedWatchSessionIds.value,
            nowMillis = nowMillis
        )
    }

    private fun recordWatchActivity(remoteIp: String?) {
        _state.value = _state.value.copy(
            lastWatchIp = remoteIp ?: _state.value.lastWatchIp,
            lastSyncAtMillis = System.currentTimeMillis()
        )
    }

    private fun writeHttpResponse(socket: Socket, code: Int, reason: String, jsonBody: String) {
        val payload = jsonBody.toByteArray(StandardCharsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ").append(payload.size).append("\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(StandardCharsets.US_ASCII)
        val out = socket.getOutputStream()
        out.write(header)
        out.write(payload)
        out.flush()
    }

    private fun readAsciiLine(input: BufferedInputStream): String? {
        val bytes = ByteArrayOutputStream(128)
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (!sawAny) null else bytes.toString(StandardCharsets.US_ASCII.name())
            }
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) {
                bytes.write(b)
            }
        }
        return bytes.toString(StandardCharsets.US_ASCII.name())
    }

    private fun extractQueryParam(query: String, key: String): String? {
        if (query.isBlank()) return null
        return query.split('&')
            .asSequence()
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .firstOrNull { it.first == key }
            ?.second
            ?.let {
                try {
                    URLDecoder.decode(it, StandardCharsets.UTF_8.name())
                } catch (_: Throwable) {
                    it
                }
            }
    }

    private fun registerNsdService(appContext: Context, port: Int) {
        try {
            unregisterNsdService()
            val manager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            val modelTag = (Build.MODEL ?: "Phone")
                .replace(Regex("[^A-Za-z0-9-]"), "")
                .take(18)
                .ifBlank { "Phone" }
            val info = NsdServiceInfo().apply {
                serviceName = "Flowstate-$modelTag"
                serviceType = NSD_SERVICE_TYPE
                setPort(port)
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            nsdManager = manager
            registrationListener = listener
        } catch (_: Throwable) {
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager
        val listener = registrationListener
        registrationListener = null
        if (manager != null && listener != null) {
            try {
                manager.unregisterService(listener)
            } catch (_: Throwable) {
            }
        }
    }

    fun discoverLocalIpv4Addresses(): List<String> {
        return try {
            val candidates = mutableListOf<Pair<Int, String>>()
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase()
                val priority = when {
                    name.startsWith("wlan") -> 0
                    name.startsWith("ap") || name.startsWith("swlan") -> 1
                    name.startsWith("eth") -> 2
                    name.startsWith("rmnet") || name.startsWith("ccmni") -> 4
                    else -> 3
                }
                val addrs = iface.inetAddresses.toList()
                for (addr in addrs) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && isPrivateLanAddress(addr)) {
                        val host = addr.hostAddress ?: continue
                        candidates.add(priority to host)
                    }
                }
            }
            candidates
                .sortedBy { it.first }
                .map { it.second }
                .distinct()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun isPrivateLanAddress(address: InetAddress): Boolean {
        val raw = address.address
        if (raw.size != 4) return false
        val b0 = raw[0].toInt() and 0xFF
        val b1 = raw[1].toInt() and 0xFF
        return b0 == 10 ||
            (b0 == 192 && b1 == 168) ||
            (b0 == 172 && b1 in 16..31)
    }

    private fun generatePin(): String {
        val num = 1000 + secureRandom.nextInt(9000)
        return num.toString()
    }
}
