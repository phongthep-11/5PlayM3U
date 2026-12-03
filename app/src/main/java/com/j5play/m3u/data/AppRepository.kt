package com.j5play.m3u.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class AppRepository(context: Context) {

    private val storageDir: File = File(context.filesDir, "j5_data").apply { mkdirs() }
    private val bookmarksFile = File(storageDir, "bookmarks.json")
    private val historyFile = File(storageDir, "history.json")
    private val playlistsFile = File(storageDir, "playlists.json")
    private val channelsFile = File(storageDir, "channels.json")
    private val settingsFile = File(storageDir, "settings.json")

    private val lock = Any()

    private val _bookmarks = MutableStateFlow<List<BookmarkItem>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

    private val _webHistory = MutableStateFlow<List<WebHistoryItem>>(emptyList())
    val webHistory: StateFlow<List<WebHistoryItem>> = _webHistory.asStateFlow()

    private val _playlists = MutableStateFlow<List<M3uPlaylistSource>>(emptyList())
    val playlists: StateFlow<List<M3uPlaylistSource>> = _playlists.asStateFlow()

    private val _channels = MutableStateFlow<List<M3uChannel>>(emptyList())
    val channels: StateFlow<List<M3uChannel>> = _channels.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        loadAll()
    }

    private fun loadAll() {
        synchronized(lock) {
            val loadedBookmarks = readBookmarks()
            if (loadedBookmarks.isEmpty() && !bookmarksFile.exists()) {
                val defaults = defaultBookmarks()
                _bookmarks.value = defaults
                writeBookmarks(defaults)
            } else {
                _bookmarks.value = loadedBookmarks
            }

            val loadedPlaylists = readPlaylists()
            val loadedChannels = readChannels()
            if (loadedPlaylists.isEmpty() && !playlistsFile.exists()) {
                val (demoPlaylist, demoChannels) = createDemoPlaylist()
                _playlists.value = listOf(demoPlaylist)
                _channels.value = demoChannels
                writePlaylists(_playlists.value)
                writeChannels(_channels.value)
            } else {
                _playlists.value = loadedPlaylists
                _channels.value = loadedChannels
            }

            _webHistory.value = readHistory()
            _settings.value = readSettings()
        }
    }

    // ---- Bookmarks ----

    fun addBookmark(title: String, url: String, category: String = "เว็บ", desktopMode: Boolean = false): BookmarkItem {
        val cleanUrl = M3uNetworkFetcher.normalizeUrl(url)
        val item = BookmarkItem(
            title = title.trim().ifBlank { cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/') },
            url = cleanUrl,
            category = category.trim().ifBlank { "เว็บ" },
            desktopMode = desktopMode
        )
        synchronized(lock) {
            val updated = listOf(item) + _bookmarks.value
            _bookmarks.value = updated
            writeBookmarks(updated)
        }
        return item
    }

    fun deleteBookmark(id: String) {
        synchronized(lock) {
            val updated = _bookmarks.value.filterNot { it.id == id }
            _bookmarks.value = updated
            writeBookmarks(updated)
        }
    }

    // ---- Web History ----

    fun recordWebHistory(title: String, url: String, desktopMode: Boolean = false) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || cleanUrl.startsWith("about:", ignoreCase = true)) return
        val cleanTitle = title.trim().ifBlank {
            cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
        }
        synchronized(lock) {
            val existingWithoutSameUrl = _webHistory.value.filterNot {
                it.url.equals(cleanUrl, ignoreCase = true)
            }
            val item = WebHistoryItem(
                title = cleanTitle,
                url = cleanUrl,
                desktopMode = desktopMode,
                visitedAtMillis = System.currentTimeMillis()
            )
            val updated = (listOf(item) + existingWithoutSameUrl).take(MAX_HISTORY_ITEMS)
            _webHistory.value = updated
            writeHistory(updated)
        }
    }

    fun deleteHistoryItem(id: String) {
        synchronized(lock) {
            val updated = _webHistory.value.filterNot { it.id == id }
            _webHistory.value = updated
            writeHistory(updated)
        }
    }

    fun clearWebHistory() {
        synchronized(lock) {
            _webHistory.value = emptyList()
            writeHistory(emptyList())
        }
    }

    // ---- M3U Playlists & Channels ----

    suspend fun importPlaylistFromUrl(name: String, url: String): Result<M3uPlaylistSource> {
        val normalizedUrl = M3uNetworkFetcher.normalizeUrl(url)
        val fetchResult = M3uNetworkFetcher.fetchText(normalizedUrl)
        val text = fetchResult.getOrElse { return Result.failure(it) }
        val playlistName = name.trim().ifBlank {
            normalizedUrl.substringAfterLast('/').substringBefore('?').ifBlank { "เพลย์ลิสต์ M3U" }
        }
        return withContext(Dispatchers.IO) {
            saveParsedPlaylist(
                name = playlistName,
                content = text,
                sourceUrl = normalizedUrl,
                localFileName = null
            )
        }
    }

    suspend fun importPlaylistFromText(
        name: String,
        content: String,
        localFileName: String? = null
    ): Result<M3uPlaylistSource> = withContext(Dispatchers.IO) {
        val playlistName = name.trim().ifBlank {
            localFileName?.substringBeforeLast('.')?.ifBlank { "ไฟล์ M3U" } ?: "ไฟล์ M3U"
        }
        saveParsedPlaylist(
            name = playlistName,
            content = content,
            sourceUrl = null,
            localFileName = localFileName
        )
    }

    fun addSingleStreamChannel(name: String, streamUrl: String, group: String = "ช่องที่เพิ่มเอง"): M3uChannel {
        val normalizedUrl = M3uNetworkFetcher.normalizeUrl(streamUrl)
        val manualPlaylistId = "manual-channels"
        val channel = M3uChannel(
            id = UUID.randomUUID().toString(),
            playlistId = manualPlaylistId,
            name = name.trim().ifBlank { "ช่องสตรีม" },
            url = normalizedUrl,
            group = group.trim().ifBlank { "ช่องที่เพิ่มเอง" }
        )
        synchronized(lock) {
            val updatedChannels = listOf(channel) + _channels.value
            _channels.value = updatedChannels
            writeChannels(updatedChannels)

            val manualCount = updatedChannels.count { it.playlistId == manualPlaylistId }
            val existingIdx = _playlists.value.indexOfFirst { it.id == manualPlaylistId }
            val manualPlaylist = M3uPlaylistSource(
                id = manualPlaylistId,
                name = "ช่องที่เพิ่มเอง (Single Stream)",
                channelCount = manualCount,
                updatedAtMillis = System.currentTimeMillis()
            )
            val updatedPlaylists = if (existingIdx >= 0) {
                _playlists.value.toMutableList().apply { set(existingIdx, manualPlaylist) }
            } else {
                listOf(manualPlaylist) + _playlists.value
            }
            _playlists.value = updatedPlaylists
            writePlaylists(updatedPlaylists)
        }
        return channel
    }

    suspend fun refreshPlaylist(playlistId: String): Result<M3uPlaylistSource> {
        val target = _playlists.value.firstOrNull { it.id == playlistId }
            ?: return Result.failure(IllegalArgumentException("ไม่พบเพลย์ลิสต์"))
        val url = target.sourceUrl
            ?: return Result.failure(IllegalStateException("เพลย์ลิสต์นี้มาจากการนำเข้าไฟล์ ไม่สามารถรีเฟรชจาก URL ได้"))

        val text = M3uNetworkFetcher.fetchText(url).getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.IO) {
            saveParsedPlaylist(
                existingId = target.id,
                name = target.name,
                content = text,
                sourceUrl = url,
                localFileName = null
            )
        }
    }

    fun deletePlaylist(playlistId: String) {
        synchronized(lock) {
            val updatedPlaylists = _playlists.value.filterNot { it.id == playlistId }
            val updatedChannels = _channels.value.filterNot { it.playlistId == playlistId }
            _playlists.value = updatedPlaylists
            _channels.value = updatedChannels
            writePlaylists(updatedPlaylists)
            writeChannels(updatedChannels)
        }
    }

    fun getChannelById(id: String?): M3uChannel? {
        if (id == null) return null
        return _channels.value.firstOrNull { it.id == id }
    }

    fun getNextChannel(currentId: String?): M3uChannel? {
        val list = _channels.value
        if (list.isEmpty()) return null
        val idx = list.indexOfFirst { it.id == currentId }
        return if (idx < 0) list.first() else list[(idx + 1) % list.size]
    }

    fun getPreviousChannel(currentId: String?): M3uChannel? {
        val list = _channels.value
        if (list.isEmpty()) return null
        val idx = list.indexOfFirst { it.id == currentId }
        return if (idx < 0) list.last() else list[(idx - 1 + list.size) % list.size]
    }

    private fun saveParsedPlaylist(
        existingId: String? = null,
        name: String,
        content: String,
        sourceUrl: String?,
        localFileName: String?
    ): Result<M3uPlaylistSource> {
        val playlistId = existingId ?: UUID.randomUUID().toString()
        val parsed = M3uParser.parse(
            content = content,
            playlistId = playlistId,
            sourceUrl = sourceUrl,
            fallbackName = name
        )
        if (parsed.isEmpty()) {
            return Result.failure(IllegalArgumentException("ไม่พบลิงก์สตรีมวิดีโอในไฟล์หรือ URL M3U นี้"))
        }

        val playlist = M3uPlaylistSource(
            id = playlistId,
            name = name,
            sourceUrl = sourceUrl,
            localFileName = localFileName,
            channelCount = parsed.size,
            updatedAtMillis = System.currentTimeMillis()
        )

        synchronized(lock) {
            val otherPlaylists = _playlists.value.filterNot { it.id == playlistId }
            val otherChannels = _channels.value.filterNot { it.playlistId == playlistId }

            val updatedPlaylists = listOf(playlist) + otherPlaylists
            val updatedChannels = parsed + otherChannels

            _playlists.value = updatedPlaylists
            _channels.value = updatedChannels
            writePlaylists(updatedPlaylists)
            writeChannels(updatedChannels)
        }
        return Result.success(playlist)
    }

    // ---- Settings ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        synchronized(lock) {
            val updated = transform(_settings.value)
            _settings.value = updated
            writeSettings(updated)
        }
    }

    // ---- Defaults ----

    private fun defaultBookmarks(): List<BookmarkItem> = listOf(
        BookmarkItem(
            id = "bm-youtube",
            title = "YouTube",
            url = "https://m.youtube.com",
            category = "วิดีโอ",
            desktopMode = false
        ),
        BookmarkItem(
            id = "bm-yt-music",
            title = "YouTube Music",
            url = "https://music.youtube.com",
            category = "เพลง",
            desktopMode = false
        ),
        BookmarkItem(
            id = "bm-thaipbs",
            title = "Thai PBS Live",
            url = "https://www.thaipbs.or.th/live",
            category = "ทีวีสด",
            desktopMode = false
        ),
        BookmarkItem(
            id = "bm-ch3plus",
            title = "3Plus Live",
            url = "https://ch3plus.com/live",
            category = "ทีวีสด",
            desktopMode = false
        ),
        BookmarkItem(
            id = "bm-twitch",
            title = "Twitch",
            url = "https://m.twitch.tv",
            category = "วิดีโอ",
            desktopMode = false
        ),
        BookmarkItem(
            id = "bm-google",
            title = "Google",
            url = "https://www.google.com",
            category = "เว็บ",
            desktopMode = false
        )
    )

    private fun createDemoPlaylist(): Pair<M3uPlaylistSource, List<M3uChannel>> {
        val playlistId = "demo-hls-playlist"
        val demoChannels = listOf(
            M3uChannel(
                id = "demo-mux-test",
                playlistId = playlistId,
                name = "HLS Test Stream (Mux 1080p)",
                url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                group = "ตัวอย่างทดสอบ (Demo)"
            ),
            M3uChannel(
                id = "demo-apple-bipbop",
                playlistId = playlistId,
                name = "Apple HLS Test (BipBop)",
                url = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                group = "ตัวอย่างทดสอบ (Demo)"
            )
        )
        val playlist = M3uPlaylistSource(
            id = playlistId,
            name = "สตรีมทดสอบเริ่มต้น (Demo HLS)",
            channelCount = demoChannels.size,
            updatedAtMillis = System.currentTimeMillis()
        )
        return playlist to demoChannels
    }

    // ---- JSON Serialization ----

    private fun readBookmarks(): List<BookmarkItem> {
        if (!bookmarksFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(bookmarksFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                BookmarkItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "เว็บ"),
                    url = obj.optString("url", "https://m.youtube.com"),
                    category = obj.optString("category", "เว็บ"),
                    desktopMode = obj.optBoolean("desktopMode", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeBookmarks(items: List<BookmarkItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("category", item.category)
                    put("desktopMode", item.desktopMode)
                }
            )
        }
        bookmarksFile.writeText(arr.toString())
    }

    private fun readPlaylists(): List<M3uPlaylistSource> {
        if (!playlistsFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(playlistsFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                M3uPlaylistSource(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "เพลย์ลิสต์"),
                    sourceUrl = obj.optString("sourceUrl").takeIf { it.isNotBlank() },
                    localFileName = obj.optString("localFileName").takeIf { it.isNotBlank() },
                    channelCount = obj.optInt("channelCount", 0),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writePlaylists(items: List<M3uPlaylistSource>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("sourceUrl", item.sourceUrl ?: "")
                    put("localFileName", item.localFileName ?: "")
                    put("channelCount", item.channelCount)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        playlistsFile.writeText(arr.toString())
    }

    private fun readChannels(): List<M3uChannel> {
        if (!channelsFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(channelsFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                M3uChannel(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    playlistId = obj.optString("playlistId", ""),
                    name = obj.optString("name", "ช่อง"),
                    url = obj.optString("url", ""),
                    group = obj.optString("group", "ทั่วไป"),
                    logoUrl = obj.optString("logoUrl").takeIf { it.isNotBlank() },
                    tvgId = obj.optString("tvgId").takeIf { it.isNotBlank() },
                    userAgent = obj.optString("userAgent").takeIf { it.isNotBlank() },
                    referrer = obj.optString("referrer").takeIf { it.isNotBlank() }
                )
            }.filter { it.url.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeChannels(items: List<M3uChannel>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("playlistId", item.playlistId)
                    put("name", item.name)
                    put("url", item.url)
                    put("group", item.group)
                    put("logoUrl", item.logoUrl ?: "")
                    put("tvgId", item.tvgId ?: "")
                    put("userAgent", item.userAgent ?: "")
                    put("referrer", item.referrer ?: "")
                }
            )
        }
        channelsFile.writeText(arr.toString())
    }

    private fun readSettings(): AppSettings {
        if (!settingsFile.exists()) return AppSettings()
        return try {
            val obj = JSONObject(settingsFile.readText())
            val mode = runCatching {
                CarDisplayMode.valueOf(obj.optString("lastMode", CarDisplayMode.WEB.name))
            }.getOrDefault(CarDisplayMode.WEB)
            val aspect = runCatching {
                VideoAspectMode.valueOf(obj.optString("aspectMode", VideoAspectMode.FIT.name))
            }.getOrDefault(VideoAspectMode.FIT)

            AppSettings(
                homeUrl = obj.optString("homeUrl", "https://m.youtube.com"),
                webZoomPercent = obj.optInt("webZoomPercent", 120).coerceIn(75, 200),
                defaultDesktopMode = obj.optBoolean("defaultDesktopMode", false),
                blockPopups = obj.optBoolean("blockPopups", true),
                adBlockEnabled = obj.optBoolean("adBlockEnabled", true),
                autoFullscreenVideo = obj.optBoolean("autoFullscreenVideo", true),
                lastMode = mode,
                lastUrl = obj.optString("lastUrl", "https://m.youtube.com"),
                lastChannelId = obj.optString("lastChannelId").takeIf { it.isNotBlank() },
                aspectMode = aspect
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    private fun writeSettings(s: AppSettings) {
        val obj = JSONObject().apply {
            put("homeUrl", s.homeUrl)
            put("webZoomPercent", s.webZoomPercent)
            put("defaultDesktopMode", s.defaultDesktopMode)
            put("blockPopups", s.blockPopups)
            put("adBlockEnabled", s.adBlockEnabled)
            put("autoFullscreenVideo", s.autoFullscreenVideo)
            put("lastMode", s.lastMode.name)
            put("lastUrl", s.lastUrl)
            put("lastChannelId", s.lastChannelId ?: "")
            put("aspectMode", s.aspectMode.name)
        }
        settingsFile.writeText(obj.toString())
    }

    private fun readHistory(): List<WebHistoryItem> {
        if (!historyFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(historyFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                WebHistoryItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "เว็บ"),
                    url = obj.optString("url", ""),
                    desktopMode = obj.optBoolean("desktopMode", false),
                    visitedAtMillis = obj.optLong("visitedAtMillis", System.currentTimeMillis())
                )
            }.filter { it.url.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeHistory(items: List<WebHistoryItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("desktopMode", item.desktopMode)
                    put("visitedAtMillis", item.visitedAtMillis)
                }
            )
        }
        historyFile.writeText(arr.toString())
    }

    companion object {
        private const val MAX_HISTORY_ITEMS = 50
    }
}
