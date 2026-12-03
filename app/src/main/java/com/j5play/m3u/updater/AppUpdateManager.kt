package com.j5play.m3u.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ReleaseUpdateInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val htmlUrl: String,
    val publishedAt: String,
    val isNewerAvailable: Boolean
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val checkedVersion: String) : UpdateUiState
    data class UpdateAvailable(val info: ReleaseUpdateInfo) : UpdateUiState
    data class Downloading(val info: ReleaseUpdateInfo, val progressPercent: Int) : UpdateUiState
    data class ReadyToInstall(val info: ReleaseUpdateInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

/**
 * Checks GitHub Releases for new J5PlayM3U APK builds, downloads the APK into cache,
 * and invokes Android's system package installer via FileProvider.
 */
object AppUpdateManager {

    const val GITHUB_OWNER = "phongthep-11"
    const val GITHUB_REPO = "5PlayM3U"
    const val REPO_HTML_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5

    suspend fun checkForUpdate(currentVersion: String): Result<ReleaseUpdateInfo?> =
        withContext(Dispatchers.IO) {
            try {
                val conn = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "J5PlayM3U/$currentVersion")
                }

                try {
                    val code = conn.responseCode
                    if (code == 404) {
                        // Repository exists, no release published yet
                        return@withContext Result.success(null)
                    }
                    if (code !in 200..299) {
                        return@withContext Result.failure(
                            IllegalStateException("ตรวจสอบอัปเดตไม่สำเร็จ (HTTP $code)")
                        )
                    }

                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val parsed = parseLatestReleaseJson(body, currentVersion)
                    Result.success(parsed)
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        "เชื่อมต่อ GitHub ไม่ได้: ${e.localizedMessage ?: e.javaClass.simpleName}",
                        e
                    )
                )
            }
        }

    internal fun parseLatestReleaseJson(jsonText: String, currentVersion: String): ReleaseUpdateInfo {
        val obj = JSONObject(jsonText)
        val tagName = obj.optString("tag_name", "").trim()
        val cleanVersion = normalizeVersionString(tagName)
        val releaseTitle = obj.optString("name", "").trim().ifBlank { tagName.ifBlank { "เวอร์ชันใหม่" } }
        val releaseNotes = obj.optString("body", "").trim()
        val htmlUrl = obj.optString("html_url", "$REPO_HTML_URL/releases").trim()
        val publishedAt = obj.optString("published_at", "").trim()

        var bestApkUrl: String? = null
        var bestApkName: String? = null
        var bestApkSize: Long = 0L

        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                val size = asset.optLong("size", 0L)
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                    val isPreferredRelease = name.contains("release", ignoreCase = true)
                    if (bestApkUrl == null || isPreferredRelease) {
                        bestApkUrl = downloadUrl
                        bestApkName = name
                        bestApkSize = size
                        if (isPreferredRelease) break
                    }
                }
            }
        }

        val isNewer = cleanVersion.isNotBlank() &&
            compareSemanticVersions(currentVersion, cleanVersion) < 0

        return ReleaseUpdateInfo(
            tagName = tagName,
            versionName = cleanVersion.ifBlank { tagName },
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            apkDownloadUrl = bestApkUrl,
            apkFileName = bestApkName,
            apkSizeBytes = bestApkSize,
            htmlUrl = htmlUrl,
            publishedAt = publishedAt,
            isNewerAvailable = isNewer
        )
    }

    /**
     * Compares two semantic version strings (e.g. "1.0.0" vs "v1.0.2", "1.9" vs "1.10.0").
     * Returns negative if current < latest, 0 if equal, positive if current > latest.
     */
    internal fun compareSemanticVersions(current: String, latest: String): Int {
        val cParts = parseNumericSegments(current)
        val lParts = parseNumericSegments(latest)
        val maxLen = maxOf(cParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val cv = cParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (cv != lv) return cv.compareTo(lv)
        }
        return 0
    }

    internal fun normalizeVersionString(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    private fun parseNumericSegments(raw: String): List<Int> {
        val clean = normalizeVersionString(raw)
        if (clean.isBlank()) return listOf(0)
        return clean.split('.').map { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    internal fun isHttpsUrl(url: String?): Boolean {
        return !url.isNullOrBlank() && url.trim().startsWith("https://", ignoreCase = true)
    }

    suspend fun downloadApk(
        context: Context,
        info: ReleaseUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val initialUrl = info.apkDownloadUrl
            ?: return@withContext Result.failure(
                IllegalStateException("Release นี้ยังไม่มีไฟล์ .apk แนบมาด้วย")
            )
        if (!isHttpsUrl(initialUrl)) {
            return@withContext Result.failure(
                IllegalStateException("ปฏิเสธลิงก์ดาวน์โหลดที่ไม่ใช่ HTTPS เพื่อความปลอดภัย")
            )
        }

        var targetFile: File? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Remove older cached APKs
            updatesDir.listFiles()?.forEach { old ->
                if (old.name.endsWith(".apk", ignoreCase = true)) {
                    old.delete()
                }
            }

            val safeName = (info.apkFileName ?: "J5PlayM3U-${info.versionName}.apk")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(updatesDir, safeName)
            targetFile = destFile

            var currentUrl = initialUrl
            var redirects = 0
            while (redirects < MAX_REDIRECTS) {
                if (!isHttpsUrl(currentUrl)) {
                    destFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("ปฏิเสธ Redirect ไปยังลิงก์ที่ไม่ใช่ HTTPS")
                    )
                }

                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "J5PlayM3U-Updater")
                }

                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")
                            ?: return@withContext Result.failure(
                                IllegalStateException("ลิงก์ดาวน์โหลด APK ไม่มีปลายทาง (HTTP $code)")
                            )
                        currentUrl = URL(URL(currentUrl), location).toString()
                        redirects++
                        continue
                    }

                    if (code !in 200..299) {
                        destFile.delete()
                        return@withContext Result.failure(
                            IllegalStateException("ดาวน์โหลด APK ไม่สำเร็จ (HTTP $code)")
                        )
                    }

                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes
                    var downloaded = 0L
                    var lastReported = -1

                    BufferedInputStream(conn.inputStream).use { input ->
                        FileOutputStream(destFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0L) {
                                    val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    if (pct != lastReported) {
                                        lastReported = pct
                                        onProgress(pct)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (downloaded <= 0L || (totalBytes > 0L && downloaded != totalBytes)) {
                        destFile.delete()
                        return@withContext Result.failure(
                            IllegalStateException("ไฟล์อัปเดตดาวน์โหลดไม่สมบูรณ์ กรุณาลองใหม่อีกครั้ง")
                        )
                    }

                    onProgress(100)
                    return@withContext Result.success(destFile)
                } finally {
                    conn.disconnect()
                }
            }

            destFile.delete()
            Result.failure(IllegalStateException("ดาวน์โหลด APK ล้มเหลว: Redirect หลายชั้นเกินไป"))
        } catch (e: Exception) {
            targetFile?.delete()
            Result.failure(
                IllegalStateException(
                    "ดาวน์โหลดไฟล์อัปเดตไม่สำเร็จ: ${e.localizedMessage ?: e.javaClass.simpleName}",
                    e
                )
            )
        }
    }

    /**
     * Launches Android's package installer for the downloaded APK.
     * Returns true if the installer opened, or false if the user was sent to the
     * "Install unknown apps" permission screen first.
     */
    fun installDownloadedApk(context: Context, apkFile: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    fun formatSizeMb(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
