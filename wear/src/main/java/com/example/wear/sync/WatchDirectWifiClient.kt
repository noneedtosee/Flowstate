package com.example.wear.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.wear.model.DiscoveredPhone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

object WatchDirectWifiClient {

    private const val NSD_SERVICE_TYPE = "_flowstate._tcp."
    private const val DEFAULT_PORT = 8765
    private const val CONNECT_TIMEOUT_MS = 3500
    private const val READ_TIMEOUT_MS = 4500

    class WrongPinException : IOException("Wrong 4-digit PIN")

    suspend fun discoverPhones(context: Context, durationMs: Long = 4000L): List<DiscoveredPhone> =
        withContext(Dispatchers.IO) {
            val found = ConcurrentHashMap<String, DiscoveredPhone>()

            // 1. Fast check on active Wi-Fi gateway IP (handles Mobile Hotspot where mDNS can be filtered)
            findGatewayIpCandidates(context).forEach { gatewayIp ->
                pingHost(gatewayIp, DEFAULT_PORT)?.let { discovered ->
                    found["${discovered.host}:${discovered.port}"] = discovered
                }
            }

            // 2. Standard mDNS / NSD discovery on shared Wi-Fi
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            var discoveryListener: NsdManager.DiscoveryListener? = null
            if (manager != null) {
                try {
                    discoveryListener = object : NsdManager.DiscoveryListener {
                        override fun onDiscoveryStarted(regType: String) {}
                        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                            if (!serviceInfo.serviceType.contains("_flowstate")) return
                            try {
                                @Suppress("DEPRECATION")
                                manager.resolveService(
                                    serviceInfo,
                                    object : NsdManager.ResolveListener {
                                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                                            @Suppress("DEPRECATION")
                                            val host = resolved.host?.hostAddress ?: return
                                            val port = resolved.port.takeIf { it > 0 } ?: DEFAULT_PORT
                                            val label = resolved.serviceName
                                                .removePrefix("Flowstate-")
                                                .ifBlank { "Flowstate Phone" }
                                            found["$host:$port"] = DiscoveredPhone(
                                                name = label,
                                                host = host,
                                                port = port
                                            )
                                        }
                                    }
                                )
                            } catch (_: Throwable) {
                            }
                        }

                        override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                        override fun onDiscoveryStopped(serviceType: String) {}
                        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                    }
                    manager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
                    delay(durationMs)
                } catch (_: Throwable) {
                } finally {
                    try {
                        discoveryListener?.let { manager.stopServiceDiscovery(it) }
                    } catch (_: Throwable) {
                    }
                }
            } else {
                delay(600L)
            }

            found.values.sortedBy { it.name }
        }

    suspend fun fetchSnapshot(host: String, port: Int, pin: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            val safePort = port.coerceIn(1, 65535)
            val cleanPin = pin.trim()
            if (cleanHost.isEmpty() || cleanPin.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Enter phone IP and PIN"))
            }

            var conn: HttpURLConnection? = null
            try {
                val url = URL("http://$cleanHost:$safePort/sync")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("X-Flowstate-Pin", cleanPin)
                }
                val code = conn.responseCode
                when (code) {
                    200 -> {
                        val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                        Result.success(body)
                    }
                    401 -> Result.failure(WrongPinException())
                    else -> Result.failure(IOException("Phone returned HTTP $code"))
                }
            } catch (e: Throwable) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun syncWithPhone(
        host: String,
        port: Int,
        pin: String,
        uploadPayloadJson: String
    ): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            val safePort = port.coerceIn(1, 65535)
            val cleanPin = pin.trim()
            if (cleanHost.isEmpty() || cleanPin.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Enter phone IP and PIN"))
            }

            var conn: HttpURLConnection? = null
            try {
                val url = URL("http://$cleanHost:$safePort/sync")
                val payload = uploadPayloadJson.toByteArray(StandardCharsets.UTF_8)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("X-Flowstate-Pin", cleanPin)
                    setFixedLengthStreamingMode(payload.size)
                }
                conn.outputStream.use { it.write(payload) }
                val code = conn.responseCode
                when (code) {
                    200 -> {
                        val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                        Result.success(body)
                    }
                    401 -> Result.failure(WrongPinException())
                    else -> Result.failure(IOException("Phone returned HTTP $code"))
                }
            } catch (e: Throwable) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun sendCommand(host: String, port: Int, pin: String, command: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            val safePort = port.coerceIn(1, 65535)
            val cleanPin = pin.trim()
            if (cleanHost.isEmpty() || cleanPin.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Phone not linked"))
            }

            var conn: HttpURLConnection? = null
            try {
                val url = URL("http://$cleanHost:$safePort/command")
                val payload = JSONObject().apply {
                    put("command", command)
                    put("pin", cleanPin)
                }.toString().toByteArray(StandardCharsets.UTF_8)

                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("X-Flowstate-Pin", cleanPin)
                    setFixedLengthStreamingMode(payload.size)
                }
                conn.outputStream.use { it.write(payload) }
                val code = conn.responseCode
                when (code) {
                    200 -> {
                        val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                        Result.success(body)
                    }
                    401 -> Result.failure(WrongPinException())
                    else -> Result.failure(IOException("Phone returned HTTP $code"))
                }
            } catch (e: Throwable) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

    private fun pingHost(host: String, port: Int): DiscoveredPhone? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("http://$host:$port/ping")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 900
                readTimeout = 900
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                val json = JSONObject(body)
                if (json.optString("app") == "Flowstate") {
                    DiscoveredPhone(
                        name = json.optString("device", "Flowstate Phone").ifBlank { "Flowstate Phone" },
                        host = host,
                        port = port
                    )
                } else {
                    null
                }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun findGatewayIpCandidates(context: Context): List<String> {
        val ips = linkedSetOf<String>()
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val linkProps = if (network != null) cm.getLinkProperties(network) else null
            linkProps?.routes?.forEach { route ->
                val gw = route.gateway
                if (gw is Inet4Address && !gw.isLoopbackAddress) {
                    gw.hostAddress?.let { ips.add(it) }
                }
            }
            linkProps?.dhcpServerAddress?.let { dhcp ->
                if (dhcp is Inet4Address && !dhcp.isLoopbackAddress) {
                    dhcp.hostAddress?.let { ips.add(it) }
                }
            }
        } catch (_: Throwable) {
        }
        return ips.toList()
    }
}
