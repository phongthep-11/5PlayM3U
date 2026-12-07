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
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    private val memoryCache = object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private val failedUrls: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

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
        if (failedUrls.contains(url)) return null

        val decoded = withContext(Dispatchers.IO) {
            fetchAndDecodeBitmap(url)
        }

        if (decoded != null) {
            memoryCache.put(url, decoded)
            return decoded
        } else {
            if (failedUrls.size > 600) {
                failedUrls.clear()
            }
            failedUrls.add(url)
            return null
        }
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

                var sampleSize = 1
                while (srcW / (sampleSize * 2) >= TARGET_PX && srcH / (sampleSize * 2) >= TARGET_PX) {
                    sampleSize *= 2
                }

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
                .background(Color(0xFF1E293B))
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
