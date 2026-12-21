package com.j5play.m3u.cast

import com.j5play.m3u.data.ContinueWatchingItem
import com.j5play.m3u.data.M3uChannel
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.SecureRandom
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject

data class PassengerCastState(
    val isRunning: Boolean = false,
    val port: Int = 0,
    val pin: String = "",
    val availableIps: List<String> = emptyList(),
    val selectedIp: String? = null,
    val lastClientAction: String? = null,
    val actionCount: Int = 0,
    val errorMessage: String? = null
) {
    val activeIp: String?
        get() = selectedIp ?: availableIps.firstOrNull()

    val baseUrl: String?
        get() {
            val ip = activeIp ?: return null
            if (!isRunning || port <= 0) return null
            return "http://$ip:$port"
        }

    val qrUrl: String?
        get() {
            val base = baseUrl ?: return null
            return if (pin.isNotBlank()) "$base/?pin=$pin" else base
        }
}

data class PassengerCastStatusSnapshot(
    val mode: String,
    val title: String,
    val url: String,
    val isPlaying: Boolean,
    val splitScreenEnabled: Boolean,
    val nightDimmer: String,
    val sleepTimerRemainingSec: Long,
    val channels: List<M3uChannel>,
    val favoriteChannelIds: Set<String>,
    val continueWatching: List<ContinueWatchingItem>
)

sealed interface PassengerCastAction {
    data class OpenUrl(
        val url: String,
        val title: String? = null,
        val desktopMode: Boolean = false,
        val secondaryPane: Boolean = false
    ) : PassengerCastAction

    data class SearchKaraoke(val query: String) : PassengerCastAction
    data class PlayChannel(val channelId: String) : PassengerCastAction
    data class ResumeContinueWatching(val itemId: String) : PassengerCastAction
    data class Control(val command: String, val minutes: Int = 0) : PassengerCastAction
}

/**
 * Lightweight, zero-dependency local LAN/Hotspot HTTP server powering Passenger Cast.
 * Runs ONLY while explicitly enabled by the user, protected by a fresh 4-digit PIN embedded
 * in the QR code URL.
 */
class PassengerCastServer(
    private val statusProvider: () -> PassengerCastStatusSnapshot,
    private val onAction: (PassengerCastAction) -> String
) {
    private val running = AtomicBoolean(false)
    @Volatile
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var acceptThread: Thread? = null
    @Volatile
    private var workerPool: ExecutorService? = null
    @Volatile
    var pin: String = generatePin()
        private set

    val isRunning: Boolean
        get() = running.get()

    val boundPort: Int
        get() = serverSocket?.localPort ?: 0

    fun start(preferredPort: Int = DEFAULT_PORT): Result<Int> {
        if (running.get()) {
            return Result.success(boundPort)
        }
        return runCatching {
            val socket = bindAvailablePort(preferredPort)
            pin = generatePin()
            serverSocket = socket
            val pool = Executors.newFixedThreadPool(MAX_WORKERS) { r ->
                Thread(r, "j5-cast-worker").apply { isDaemon = true }
            }
            workerPool = pool
            running.set(true)

            val acceptor = Thread({
                while (running.get()) {
                    try {
                        val client = socket.accept()
                        pool.execute { handleClient(client) }
                    } catch (_: Exception) {
                        if (!running.get()) break
                    }
                }
            }, "j5-cast-accept").apply {
                isDaemon = true
                start()
            }
            acceptThread = acceptor
            socket.localPort
        }
    }

    fun regeneratePin(): String {
        val next = generatePin()
        pin = next
        return next
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
        workerPool?.shutdownNow()
        workerPool = null
    }

    private fun bindAvailablePort(preferredPort: Int): ServerSocket {
        if (preferredPort > 0) {
            for (p in preferredPort..(preferredPort + 10)) {
                try {
                    return ServerSocket(p).apply { reuseAddress = true }
                } catch (_: Exception) {
                    // Try next port
                }
            }
        }
        return ServerSocket(0).apply { reuseAddress = true }
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            try {
                client.soTimeout = SOCKET_TIMEOUT_MS
                val input = BufferedInputStream(client.getInputStream())
                val output = client.getOutputStream()

                val request = parseHttpRequest(input) ?: return
                routeRequest(request, output)
            } catch (_: Exception) {
                // Ignore malformed or aborted LAN connections
            }
        }
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val queryParams: Map<String, String>,
        val headers: Map<String, String>,
        val body: String
    )

    private fun parseHttpRequest(input: BufferedInputStream): HttpRequest? {
        val headerBytes = ByteArrayOutputStream()
        var prev1 = 0
        var prev2 = 0
        var prev3 = 0
        while (headerBytes.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b < 0) return null
            headerBytes.write(b)
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                break
            }
            prev3 = prev2
            prev2 = prev1
            prev1 = b
        }

        val headerText = headerBytes.toString(Charsets.UTF_8.name())
        val lines = headerText.split("\r\n")
        if (lines.isEmpty()) return null
        val reqParts = lines[0].trim().split(' ')
        if (reqParts.size < 2) return null

        val method = reqParts[0].uppercase()
        val rawTarget = reqParts[1]
        val path = rawTarget.substringBefore('?')
        val queryString = rawTarget.substringAfter('?', "")
        val queryParams = parseQueryParams(queryString)

        val headers = LinkedHashMap<String, String>()
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colon = line.indexOf(':')
            if (colon > 0) {
                val key = line.substring(0, colon).trim().lowercase()
                val value = line.substring(colon + 1).trim()
                headers[key] = value
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, MAX_BODY_BYTES) ?: 0
        val body = if (contentLength > 0) {
            val buf = ByteArray(contentLength)
            var offset = 0
            while (offset < contentLength) {
                val read = input.read(buf, offset, contentLength - offset)
                if (read < 0) break
                offset += read
            }
            String(buf, 0, offset, Charsets.UTF_8)
        } else {
            ""
        }

        return HttpRequest(method, path, queryParams, headers, body)
    }

    private fun routeRequest(req: HttpRequest, out: OutputStream) {
        if (req.method == "OPTIONS") {
            writeResponse(out, 204, "No Content", "text/plain", ByteArray(0))
            return
        }

        if (req.method == "GET" && (req.path == "/" || req.path == "/index.html")) {
            val html = PassengerCastHtml.renderPage().toByteArray(Charsets.UTF_8)
            writeResponse(out, 200, "OK", "text/html; charset=utf-8", html)
            return
        }

        if (req.path.startsWith("/api/")) {
            val suppliedPin = req.headers["x-j5-pin"] ?: req.queryParams["pin"]
            if (!isPinAuthorized(suppliedPin, pin)) {
                val err = JSONObject().put("error", "unauthorized").toString().toByteArray(Charsets.UTF_8)
                writeResponse(out, 401, "Unauthorized", "application/json; charset=utf-8", err)
                return
            }

            when {
                req.method == "GET" && req.path == "/api/status" -> {
                    val json = buildStatusJson(statusProvider()).toString().toByteArray(Charsets.UTF_8)
                    writeResponse(out, 200, "OK", "application/json; charset=utf-8", json)
                }
                req.method == "POST" && req.path == "/api/action" -> {
                    val parsed = parseActionJson(req.body)
                    if (parsed == null) {
                        val bad = JSONObject().put("error", "invalid_action").toString().toByteArray(Charsets.UTF_8)
                        writeResponse(out, 400, "Bad Request", "application/json; charset=utf-8", bad)
                    } else {
                        val message = onAction(parsed)
                        val ok = JSONObject()
                            .put("ok", true)
                            .put("message", message)
                            .toString()
                            .toByteArray(Charsets.UTF_8)
                        writeResponse(out, 200, "OK", "application/json; charset=utf-8", ok)
                    }
                }
                else -> {
                    val notFound = JSONObject().put("error", "not_found").toString().toByteArray(Charsets.UTF_8)
                    writeResponse(out, 404, "Not Found", "application/json; charset=utf-8", notFound)
                }
            }
            return
        }

        writeResponse(out, 404, "Not Found", "text/plain; charset=utf-8", "Not Found".toByteArray(Charsets.UTF_8))
    }

    private fun buildStatusJson(snap: PassengerCastStatusSnapshot): JSONObject {
        val sortedChannels = snap.channels.sortedByDescending { it.id in snap.favoriteChannelIds }.take(300)
        val chArray = JSONArray()
        sortedChannels.forEach { ch ->
            chArray.put(
                JSONObject()
                    .put("id", ch.id)
                    .put("name", ch.name)
                    .put("group", ch.group)
                    .put("favorite", ch.id in snap.favoriteChannelIds)
            )
        }
        val cwArray = JSONArray()
        snap.continueWatching.take(10).forEach { cw ->
            cwArray.put(
                JSONObject()
                    .put("id", cw.id)
                    .put("title", cw.title)
                    .put("url", cw.url)
                    .put("positionSeconds", cw.positionSeconds)
                    .put("durationSeconds", cw.durationSeconds)
            )
        }
        return JSONObject()
            .put("mode", snap.mode)
            .put("title", snap.title)
            .put("url", snap.url)
            .put("isPlaying", snap.isPlaying)
            .put("splitScreenEnabled", snap.splitScreenEnabled)
            .put("nightDimmer", snap.nightDimmer)
            .put("sleepTimerRemainingSec", snap.sleepTimerRemainingSec)
            .put("channels", chArray)
            .put("continueWatching", cwArray)
    }

    private fun writeResponse(
        out: OutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: ByteArray
    ) {
        val headers = buildString {
            append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        out.write(headers.toByteArray(Charsets.UTF_8))
        if (body.isNotEmpty()) {
            out.write(body)
        }
        out.flush()
    }

    companion object {
        const val DEFAULT_PORT = 8755
        private const val MAX_WORKERS = 4
        private const val SOCKET_TIMEOUT_MS = 5_000
        private const val MAX_HEADER_BYTES = 8 * 1024
        private const val MAX_BODY_BYTES = 16 * 1024

        private val secureRandom = SecureRandom()

        fun generatePin(): String {
            return (1000 + secureRandom.nextInt(9000)).toString()
        }

        fun isPinAuthorized(supplied: String?, expected: String): Boolean {
            if (expected.isBlank() || supplied.isNullOrBlank()) return false
            val a = supplied.trim()
            val b = expected.trim()
            if (a.length != b.length) return false
            var diff = 0
            for (i in a.indices) {
                diff = diff or (a[i].code xor b[i].code)
            }
            return diff == 0
        }

        internal fun parseQueryParams(query: String): Map<String, String> {
            if (query.isBlank()) return emptyMap()
            val map = LinkedHashMap<String, String>()
            query.split('&').forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val k = runCatching { URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrDefault("")
                    val v = runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrDefault("")
                    if (k.isNotBlank()) map[k] = v
                }
            }
            return map
        }

        internal fun parseActionJson(body: String): PassengerCastAction? {
            if (body.isBlank()) return null
            return try {
                val obj = JSONObject(body)
                when (obj.optString("action").trim().lowercase()) {
                    "open_url" -> {
                        val url = obj.optString("url").trim()
                        if (url.isBlank()) return null
                        val title = obj.optString("title").trim().takeIf { it.isNotBlank() }
                        val desktop = obj.optBoolean("desktopMode", false)
                        val secondary = obj.optString("targetPane").equals("secondary", ignoreCase = true)
                        PassengerCastAction.OpenUrl(url, title, desktop, secondary)
                    }
                    "karaoke" -> {
                        val query = obj.optString("query").trim()
                        if (query.isBlank()) null else PassengerCastAction.SearchKaraoke(query)
                    }
                    "play_channel" -> {
                        val id = obj.optString("channelId").trim()
                        if (id.isBlank()) null else PassengerCastAction.PlayChannel(id)
                    }
                    "resume_continue" -> {
                        val id = obj.optString("id").trim()
                        if (id.isBlank()) null else PassengerCastAction.ResumeContinueWatching(id)
                    }
                    "control" -> {
                        val cmd = obj.optString("command").trim().lowercase()
                        if (cmd.isBlank()) null else PassengerCastAction.Control(cmd, obj.optInt("minutes", 0))
                    }
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Discovers active private IPv4 addresses on Wi-Fi and Mobile Hotspot interfaces,
         * ordered with Wi-Fi / Hotspot interfaces first.
         */
        fun discoverLocalIpv4Addresses(): List<String> {
            val candidates = mutableListOf<Pair<Int, String>>()
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
                    val name = nif.name.lowercase()
                    val priority = when {
                        name.startsWith("ap") || name.startsWith("swlan") || name.contains("softap") -> 0
                        name.startsWith("wlan") || name.startsWith("wifi") -> 1
                        name.startsWith("eth") || name.startsWith("rndis") -> 2
                        else -> 3
                    }
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (isPrivateLanIpv4(ip)) {
                                candidates.add(priority to ip)
                            }
                        }
                    }
                }
            }
            return candidates
                .sortedBy { it.first }
                .map { it.second }
                .distinct()
        }

        internal fun isPrivateLanIpv4(ip: String): Boolean {
            val parts = ip.split('.')
            if (parts.size != 4) return false
            val a = parts[0].toIntOrNull() ?: return false
            val b = parts[1].toIntOrNull() ?: return false
            return a == 10 || (a == 192 && b == 168) || (a == 172 && b in 16..31)
        }
    }
}
