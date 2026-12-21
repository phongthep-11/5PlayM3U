package com.j5play.m3u.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.j5play.m3u.ui.theme.EvBlue
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvSurfaceElevated
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

/**
 * Lightweight zero-dependency in-memory LRU cache and downsampling loader for M3U tvg-logo images.
 * Caps decoded dimensions to 128x128 px and download size to 2 MB so large IPTV playlists stay fast
 * and memory-safe on both phones and Android Auto screens.
 */
object ChannelLogoLoader {
    private const val MAX_CACHE_KB = 12 * 1024 // 12 MB
    private const val MAX_DOWNLOAD_BYTES = 2 * 1024 * 1024 // 2 MB
    private const val TARGET_PX = 128
    private const val TIMEOUT_MS = 6_000
    private const val MAX_REDIRECTS = 3
    internal const val FAILURE_RETRY_COOLDOWN_MS = 60_000L

    private val loaderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val memoryCacheLazy = lazy {
        object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
            override fun sizeOf(key: String, value: Bitmap): Int {
                return (value.byteCount / 1024).coerceAtLeast(1)
            }
        }
    }
    private val memoryCache: LruCache<String, Bitmap> get() = memoryCacheLazy.value

    private val failedTimestamps = ConcurrentHashMap<String, Long>()
    private val inFlight = ConcurrentHashMap<String, Deferred<Bitmap?>>()

    fun clearCache() {
        if (memoryCacheLazy.isInitialized()) {
            memoryCache.evictAll()
        }
        failedTimestamps.clear()
    }

    internal fun computeSampleSize(srcW: Int, srcH: Int, targetPx: Int = TARGET_PX): Int {
        if (srcW <= 0 || srcH <= 0 || targetPx <= 0) return 1
        val maxDim = maxOf(srcW, srcH)
        var sampleSize = 1
        while (maxDim / (sampleSize * 2) >= targetPx) {
            sampleSize *= 2
        }
        return sampleSize
    }

    internal fun isFailureCooldownActive(
        failedAtMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (failedAtMillis == null) return false
        return (nowMillis - failedAtMillis) < FAILURE_RETRY_COOLDOWN_MS
    }

    private fun recordFailure(url: String) {
        val now = System.currentTimeMillis()
        if (failedTimestamps.size > 400) {
            failedTimestamps.entries.removeIf { !isFailureCooldownActive(it.value, now) }
            if (failedTimestamps.size > 600) {
                failedTimestamps.clear()
            }
        }
        failedTimestamps[url] = now
    }

    fun normalizeUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            null
        }
    }

    fun getCached(url: String?): Bitmap? {
        val clean = normalizeUrl(url) ?: return null
        return memoryCache.get(clean)
    }

    suspend fun load(rawUrl: String?): Bitmap? {
        val url = normalizeUrl(rawUrl) ?: return null
        memoryCache.get(url)?.let { return it }

        val now = System.currentTimeMillis()
        if (isFailureCooldownActive(failedTimestamps[url], now)) {
            return null
        }

        var created: Deferred<Bitmap?>? = null
        val deferred = inFlight.computeIfAbsent(url) { key ->
            loaderScope.async(start = CoroutineStart.LAZY) {
                try {
                    val decoded = fetchAndDecodeBitmap(key)
                    if (decoded != null) {
                        failedTimestamps.remove(key)
                        memoryCache.put(key, decoded)
                    } else {
                        recordFailure(key)
                    }
                    decoded
                } finally {
                    inFlight.remove(key)
                }
            }.also { created = it }
        }
        created?.start()
        return deferred.await()
    }

    private fun fetchAndDecodeBitmap(initialUrl: String): Bitmap? {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) J5PlayM3U/2.2")
                    setRequestProperty("Accept", "image/*,*/*;q=0.8")
                }

                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim()
                    if (!location.isNullOrEmpty()) {
                        currentUrl = URL(URL(currentUrl), location).toString()
                        return@repeat
                    }
                    return null
                }
                if (code !in 200..299) return null

                val bytes = conn.inputStream.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(buf)
                        if (read < 0) break
                        total += read
                        if (total > MAX_DOWNLOAD_BYTES) return null
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
                if (bytes.isEmpty()) return null

                val boundsOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
                val srcW = boundsOpts.outWidth
                val srcH = boundsOpts.outHeight
                if (srcW <= 0 || srcH <= 0) return null

                val sampleSize = computeSampleSize(srcW, srcH, TARGET_PX)

                val decodeOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = false
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            } catch (_: Exception) {
                return null
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }
}

/**
 * Displays a channel's tvg-logo inside a sleek Obsidian Glass tile, falling back cleanly
 * to the LiveTv IconWell whenever the channel has no logo or the logo fails to load.
 */
@Composable
fun ChannelLogoAvatar(
    name: String,
    logoUrl: String?,
    isActive: Boolean,
    size: Dp = 42.dp
) {
    val cleanUrl = remember(logoUrl) { ChannelLogoLoader.normalizeUrl(logoUrl) }
    var bitmap by remember(cleanUrl) { mutableStateOf(ChannelLogoLoader.getCached(cleanUrl)) }

    LaunchedEffect(cleanUrl) {
        if (cleanUrl != null && bitmap == null) {
            bitmap = ChannelLogoLoader.load(cleanUrl)
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        val shape = RoundedCornerShape(11.dp)
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(EvSurfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (isActive) EvCyan.copy(alpha = 0.75f) else EvBorderSubtle,
                    shape = shape
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        IconWell(
            icon = Icons.Rounded.LiveTv,
            tint = if (isActive) EvCyan else EvBlue,
            size = size,
            iconSize = size * 0.5f
        )
    }
}
