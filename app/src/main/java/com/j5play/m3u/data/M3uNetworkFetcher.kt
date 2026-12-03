package com.j5play.m3u.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object M3uNetworkFetcher {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 5
    const val MAX_BYTES = 15 * 1024 * 1024 // 15 MB safeguard

    suspend fun fetchText(urlString: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            var currentUrl = normalizeUrl(urlString)
            var redirects = 0
            while (redirects < MAX_REDIRECTS) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) J5PlayM3U/1.1"
                    )
                    setRequestProperty("Accept", "*/*")
                }

                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")
                            ?: return@withContext Result.failure(IllegalStateException("ลิงก์ Redirect ไม่มีปลายทาง (HTTP $code)"))
                        currentUrl = URL(URL(currentUrl), location).toString()
                        redirects++
                        continue
                    }

                    if (code !in 200..299) {
                        return@withContext Result.failure(
                            IllegalStateException("ดาวน์โหลดเพลย์ลิสต์ไม่สำเร็จ (HTTP $code)")
                        )
                    }

                    val out = ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        val buffer = ByteArray(8192)
                        var totalBytes = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            totalBytes += read
                            if (totalBytes > MAX_BYTES) {
                                return@withContext Result.failure(
                                    IllegalStateException("ไฟล์ M3U มีขนาดใหญ่เกิน 15 MB")
                                )
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                    return@withContext Result.success(out.toString(Charsets.UTF_8.name()))
                } finally {
                    conn.disconnect()
                }
            }
            Result.failure(IllegalStateException("ลิงก์ Redirect หลายชั้นเกินไป"))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("ไม่สามารถเชื่อมต่อลิงก์ M3U ได้: ${e.localizedMessage ?: e.javaClass.simpleName}", e)
            )
        }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("rtsp://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
