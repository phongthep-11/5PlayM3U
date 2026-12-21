package com.j5play.m3u.data

import android.content.Context
import android.util.Log
import com.j5play.m3u.ev.EvChargeRecord
import com.j5play.m3u.ev.EvTripRecord
import com.j5play.m3u.ev.EvVehicleProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

class AppRepository(context: Context) {

    private val storageDir: File = File(context.filesDir, "j5_data").apply { mkdirs() }
    private val bookmarksFile = File(storageDir, "bookmarks.json")
    private val historyFile = File(storageDir, "history.json")
    private val playlistsFile = File(storageDir, "playlists.json")
    private val channelsFile = File(storageDir, "channels.json")
    private val favoritesFile = File(storageDir, "favorite_channels.json")
    private val recentChannelsFile = File(storageDir, "recent_channels.json")
    private val continueWatchingFile = File(storageDir, "continue_watching.json")
    private val localVideosFile = File(storageDir, "local_videos.json")
    private val settingsFile = File(storageDir, "settings.json")
    private val evProfileFile = File(storageDir, "ev_profile.json")
    private val evTripsFile = File(storageDir, "ev_trips.json")
    private val evChargesFile = File(storageDir, "ev_charges.json")

    private val lock = Any()
    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "j5-repo-io").apply { isDaemon = true }
    }

    private val _bookmarks = MutableStateFlow<List<BookmarkItem>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

    private val _webHistory = MutableStateFlow<List<WebHistoryItem>>(emptyList())
    val webHistory: StateFlow<List<WebHistoryItem>> = _webHistory.asStateFlow()

    private val _playlists = MutableStateFlow<List<M3uPlaylistSource>>(emptyList())
    val playlists: StateFlow<List<M3uPlaylistSource>> = _playlists.asStateFlow()

    private val _channels = MutableStateFlow<List<M3uChannel>>(emptyList())
    val channels: StateFlow<List<M3uChannel>> = _channels.asStateFlow()

    private val _favoriteChannelIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteChannelIds: StateFlow<Set<String>> = _favoriteChannelIds.asStateFlow()

    private val _recentChannelIds = MutableStateFlow<List<String>>(emptyList())
    val recentChannelIds: StateFlow<List<String>> = _recentChannelIds.asStateFlow()

    private val _continueWatching = MutableStateFlow<List<ContinueWatchingItem>>(emptyList())
    val continueWatching: StateFlow<List<ContinueWatchingItem>> = _continueWatching.asStateFlow()

    private val _localVideos = MutableStateFlow<List<LocalVideoItem>>(emptyList())
    val localVideos: StateFlow<List<LocalVideoItem>> = _localVideos.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _evProfile = MutableStateFlow(EvVehicleProfile())
    val evProfile: StateFlow<EvVehicleProfile> = _evProfile.asStateFlow()

    private val _evTrips = MutableStateFlow<List<EvTripRecord>>(emptyList())
    val evTrips: StateFlow<List<EvTripRecord>> = _evTrips.asStateFlow()

    private val _evCharges = MutableStateFlow<List<EvChargeRecord>>(emptyList())
    val evCharges: StateFlow<List<EvChargeRecord>> = _evCharges.asStateFlow()

    init {
        loadAll()
    }

    private fun loadAll() {
        synchronized(lock) {
            val loadedBookmarks = readBookmarks()
            if (loadedBookmarks.isEmpty() && !bookmarksFile.exists()) {
                val defaults = defaultBookmarks()
                _bookmarks.value = defaults
                persistBookmarksAsync(defaults)
            } else {
                _bookmarks.value = loadedBookmarks
            }

            val loadedPlaylists = readPlaylists()
            val loadedChannels = readChannels()
            if (loadedPlaylists.isEmpty() && !playlistsFile.exists()) {
                val (demoPlaylist, demoChannels) = createDemoPlaylist()
                _playlists.value = listOf(demoPlaylist)
                _channels.value = demoChannels
                persistPlaylistsAsync(_playlists.value)
                persistChannelsAsync(_channels.value)
            } else {
                _playlists.value = loadedPlaylists
                _channels.value = loadedChannels
            }

            val validIds = _channels.value.map { it.id }.toSet()
            _favoriteChannelIds.value = readStringList(favoritesFile).filter { it in validIds }.toSet()
            _recentChannelIds.value = readStringList(recentChannelsFile).filter { it in validIds }.take(MAX_RECENT_CHANNELS)
            _continueWatching.value = readContinueWatching()
            _localVideos.value = readLocalVideos()
            _webHistory.value = readHistory()
            _settings.value = readSettings()
            _evProfile.value = readEvProfile()
            _evTrips.value = readEvTrips()
            _evCharges.value = readEvCharges()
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
        val updated = synchronized(lock) {
            val next = listOf(item) + _bookmarks.value
            _bookmarks.value = next
            next
        }
        persistBookmarksAsync(updated)
        return item
    }

    fun deleteBookmark(id: String) {
        val updated = synchronized(lock) {
            val next = _bookmarks.value.filterNot { it.id == id }
            _bookmarks.value = next
            next
        }
        persistBookmarksAsync(updated)
    }

    // ---- Web History ----

    fun recordWebHistory(title: String, url: String, desktopMode: Boolean = false) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || cleanUrl.startsWith("about:", ignoreCase = true)) return
        val normalizedKey = normalizeHistoryKey(cleanUrl)
        val hostFallback = cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
        val incomingTitle = title.trim().ifBlank { hostFallback }

        val updated = synchronized(lock) {
            val existingMatch = _webHistory.value.firstOrNull {
                normalizeHistoryKey(it.url) == normalizedKey
            }
            val looksGeneric = incomingTitle.equals(cleanUrl, ignoreCase = true) ||
                incomingTitle.equals(hostFallback, ignoreCase = true)
            val resolvedTitle = if (looksGeneric && existingMatch != null && existingMatch.title.isNotBlank()) {
                existingMatch.title
            } else {
                incomingTitle
            }

            val existingWithoutSameUrl = _webHistory.value.filterNot {
                normalizeHistoryKey(it.url) == normalizedKey
            }
            val item = WebHistoryItem(
                title = resolvedTitle,
                url = cleanUrl,
                desktopMode = desktopMode,
                visitedAtMillis = System.currentTimeMillis()
            )
            val next = (listOf(item) + existingWithoutSameUrl).take(MAX_HISTORY_ITEMS)
            _webHistory.value = next
            next
        }
        persistHistoryAsync(updated)
    }

    fun deleteHistoryItem(id: String) {
        val updated = synchronized(lock) {
            val next = _webHistory.value.filterNot { it.id == id }
            _webHistory.value = next
            next
        }
        persistHistoryAsync(updated)
    }

    fun clearWebHistory() {
        synchronized(lock) {
            _webHistory.value = emptyList()
        }
        persistHistoryAsync(emptyList())
    }

    // ---- Continue Watching (Online Movies & Series) ----

    fun saveContinueWatching(
        title: String,
        url: String,
        desktopMode: Boolean = false,
        positionSeconds: Long = 0L,
        durationSeconds: Long = 0L
    ): ContinueWatchingItem {
        val cleanUrl = M3uNetworkFetcher.normalizeUrl(url)
        val hostFallback = cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
        val cleanTitle = title.trim().ifBlank { hostFallback }
        val safePos = positionSeconds.coerceAtLeast(0L)
        val safeDur = durationSeconds.coerceAtLeast(0L)
        val key = normalizeHistoryKey(cleanUrl)

        val (saved, updated) = synchronized(lock) {
            val existing = _continueWatching.value.firstOrNull { normalizeHistoryKey(it.url) == key }
            val item = ContinueWatchingItem(
                id = existing?.id ?: UUID.randomUUID().toString(),
                title = cleanTitle,
                url = cleanUrl,
                desktopMode = desktopMode,
                positionSeconds = safePos,
                durationSeconds = safeDur,
                updatedAtMillis = System.currentTimeMillis()
            )
            val rest = _continueWatching.value.filterNot { normalizeHistoryKey(it.url) == key }
            val next = (listOf(item) + rest).take(MAX_CONTINUE_WATCHING)
            _continueWatching.value = next
            item to next
        }
        persistContinueWatchingAsync(updated)
        return saved
    }

    fun deleteContinueWatching(id: String) {
        val updated = synchronized(lock) {
            val next = _continueWatching.value.filterNot { it.id == id }
            _continueWatching.value = next
            next
        }
        persistContinueWatchingAsync(updated)
    }

    fun clearContinueWatching() {
        synchronized(lock) {
            _continueWatching.value = emptyList()
        }
        persistContinueWatchingAsync(emptyList())
    }

    // ---- EV Smart Dashboard Telemetry ----

    fun updateEvProfile(transform: (EvVehicleProfile) -> EvVehicleProfile) {
        val updated = synchronized(lock) {
            val next = transform(_evProfile.value).let { p ->
                p.copy(
                    vehicleName = p.vehicleName.trim().ifBlank { "JAECOO 5 EV" },
                    batteryCapacityKwh = p.batteryCapacityKwh.coerceIn(15.0, 150.0),
                    reservePercent = p.reservePercent.coerceIn(0, 40),
                    electricityRateBahtPerKwh = p.electricityRateBahtPerKwh.coerceIn(0.5, 25.0),
                    currentSocPercent = p.currentSocPercent.coerceIn(0, 100),
                    baselineKmPerPercent = p.baselineKmPerPercent.coerceIn(1.5, 8.0)
                )
            }
            _evProfile.value = next
            next
        }
        ioExecutor.execute {
            runCatching { writeEvProfile(updated) }
                .onFailure { Log.w(TAG, "Failed to persist EV profile", it) }
        }
    }

    fun addEvTrip(trip: EvTripRecord) {
        val updated = synchronized(lock) {
            val next = (listOf(trip) + _evTrips.value).take(MAX_EV_TRIPS)
            _evTrips.value = next
            next
        }
        ioExecutor.execute {
            runCatching { writeEvTrips(updated) }
                .onFailure { Log.w(TAG, "Failed to persist EV trips", it) }
        }
    }

    fun deleteEvTrip(id: String) {
        val updated = synchronized(lock) {
            val next = _evTrips.value.filterNot { it.id == id }
            _evTrips.value = next
            next
        }
        ioExecutor.execute {
            runCatching { writeEvTrips(updated) }
                .onFailure { Log.w(TAG, "Failed to persist EV trips", it) }
        }
    }

    fun addEvCharge(record: EvChargeRecord) {
        val updated = synchronized(lock) {
            val next = (listOf(record) + _evCharges.value).take(MAX_EV_CHARGES)
            _evCharges.value = next
            next
        }
        ioExecutor.execute {
            runCatching { writeEvCharges(updated) }
                .onFailure { Log.w(TAG, "Failed to persist EV charges", it) }
        }
    }

    fun deleteEvCharge(id: String) {
        val updated = synchronized(lock) {
            val next = _evCharges.value.filterNot { it.id == id }
            _evCharges.value = next
            next
        }
        ioExecutor.execute {
            runCatching { writeEvCharges(updated) }
                .onFailure { Log.w(TAG, "Failed to persist EV charges", it) }
        }
    }

    // ---- Local Video Library ----

    fun addLocalVideo(title: String, uriString: String): LocalVideoItem {
        val cleanTitle = title.trim().ifBlank { "วิดีโอในเครื่อง" }
        val item = LocalVideoItem(title = cleanTitle, uriString = uriString)
        val updated = synchronized(lock) {
            val withoutDuplicate = _localVideos.value.filterNot { it.uriString == uriString }
            val next = listOf(item) + withoutDuplicate
            _localVideos.value = next
            next
        }
        persistLocalVideosAsync(updated)
        return item
    }

    fun deleteLocalVideo(id: String) {
        val updated = synchronized(lock) {
            val next = _localVideos.value.filterNot { it.id == id }
            _localVideos.value = next
            next
        }
        persistLocalVideosAsync(updated)
    }

    // ---- Favorite & Recent M3U Channels ----

    fun toggleFavoriteChannel(channelId: String): Boolean {
        var added = false
        val updated = synchronized(lock) {
            val current = _favoriteChannelIds.value
            val next = if (channelId in current) {
                added = false
                current - channelId
            } else {
                added = true
                current + channelId
            }
            _favoriteChannelIds.value = next
            next
        }
        persistStringListAsync(favoritesFile, updated.toList(), "favorites")
        return added
    }

    fun recordRecentChannel(channelId: String) {
        if (channelId.isBlank() || channelId.startsWith("local-")) return
        val updated = synchronized(lock) {
            val next = (listOf(channelId) + _recentChannelIds.value.filterNot { it == channelId })
                .take(MAX_RECENT_CHANNELS)
            _recentChannelIds.value = next
            next
        }
        persistStringListAsync(recentChannelsFile, updated, "recent channels")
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
        val (updatedPlaylists, updatedChannels) = synchronized(lock) {
            val nextChannels = listOf(channel) + _channels.value
            _channels.value = nextChannels

            val manualCount = nextChannels.count { it.playlistId == manualPlaylistId }
            val existingIdx = _playlists.value.indexOfFirst { it.id == manualPlaylistId }
            val manualPlaylist = M3uPlaylistSource(
                id = manualPlaylistId,
                name = "ช่องที่เพิ่มเอง (Single Stream)",
                channelCount = manualCount,
                updatedAtMillis = System.currentTimeMillis()
            )
            val nextPlaylists = if (existingIdx >= 0) {
                _playlists.value.toMutableList().apply { set(existingIdx, manualPlaylist) }
            } else {
                listOf(manualPlaylist) + _playlists.value
            }
            _playlists.value = nextPlaylists
            nextPlaylists to nextChannels
        }
        persistPlaylistsAsync(updatedPlaylists)
        persistChannelsAsync(updatedChannels)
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

    private data class PlaylistMutationSnapshot(
        val playlists: List<M3uPlaylistSource>,
        val channels: List<M3uChannel>,
        val favorites: Set<String>,
        val recents: List<String>,
        val settings: AppSettings? = null,
        val favoritesChanged: Boolean = false,
        val recentsChanged: Boolean = false
    )

    fun deletePlaylist(playlistId: String) {
        val snapshot = synchronized(lock) {
            val nextPlaylists = _playlists.value.filterNot { it.id == playlistId }
            val nextChannels = _channels.value.filterNot { it.playlistId == playlistId }
            val remainingIds = nextChannels.map { it.id }.toSet()
            val nextFavs = _favoriteChannelIds.value.filter { it in remainingIds }.toSet()
            val nextRecents = _recentChannelIds.value.filter { it in remainingIds }
            _playlists.value = nextPlaylists
            _channels.value = nextChannels
            _favoriteChannelIds.value = nextFavs
            _recentChannelIds.value = nextRecents
            PlaylistMutationSnapshot(
                playlists = nextPlaylists,
                channels = nextChannels,
                favorites = nextFavs,
                recents = nextRecents,
                favoritesChanged = true,
                recentsChanged = true
            )
        }
        persistPlaylistsAsync(snapshot.playlists)
        persistChannelsAsync(snapshot.channels)
        persistStringListAsync(favoritesFile, snapshot.favorites.toList(), "favorites")
        persistStringListAsync(recentChannelsFile, snapshot.recents, "recent channels")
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

        val snapshot = synchronized(lock) {
            val oldPlaylistChannels = _channels.value.filter { it.playlistId == playlistId }
            val otherPlaylists = _playlists.value.filterNot { it.id == playlistId }
            val otherChannels = _channels.value.filterNot { it.playlistId == playlistId }

            val nextPlaylists = listOf(playlist) + otherPlaylists
            val nextChannels = parsed + otherChannels
            val validIds = nextChannels.map { it.id }.toSet()

            // Preserve Favorites / Recents / lastChannelId across playlist refreshes and legacy index-based IDs
            val idRemap = buildChannelIdRemap(oldPlaylistChannels, parsed)
            val prevFavs = _favoriteChannelIds.value
            val prevRecents = _recentChannelIds.value
            val nextFavs = prevFavs
                .map { idRemap[it] ?: it }
                .filter { it in validIds }
                .toSet()
            val nextRecents = prevRecents
                .map { idRemap[it] ?: it }
                .filter { it in validIds }
                .distinct()
                .take(MAX_RECENT_CHANNELS)

            val prevSettings = _settings.value
            val remappedLastChannel = prevSettings.lastChannelId?.let { idRemap[it] ?: it }
            val updatedSettings = if (remappedLastChannel != prevSettings.lastChannelId) {
                prevSettings.copy(lastChannelId = remappedLastChannel?.takeIf { it in validIds })
            } else {
                null
            }

            _playlists.value = nextPlaylists
            _channels.value = nextChannels
            _favoriteChannelIds.value = nextFavs
            _recentChannelIds.value = nextRecents
            if (updatedSettings != null) {
                _settings.value = updatedSettings
            }

            PlaylistMutationSnapshot(
                playlists = nextPlaylists,
                channels = nextChannels,
                favorites = nextFavs,
                recents = nextRecents,
                settings = updatedSettings,
                favoritesChanged = nextFavs != prevFavs,
                recentsChanged = nextRecents != prevRecents
            )
        }
        persistPlaylistsAsync(snapshot.playlists)
        persistChannelsAsync(snapshot.channels)
        if (snapshot.favoritesChanged) {
            persistStringListAsync(favoritesFile, snapshot.favorites.toList(), "favorites")
        }
        if (snapshot.recentsChanged) {
            persistStringListAsync(recentChannelsFile, snapshot.recents, "recent channels")
        }
        snapshot.settings?.let { persistSettingsAsync(it) }
        return Result.success(playlist)
    }

    private fun buildChannelIdRemap(
        oldChannels: List<M3uChannel>,
        newChannels: List<M3uChannel>
    ): Map<String, String> {
        if (oldChannels.isEmpty() || newChannels.isEmpty()) return emptyMap()
        val newById = newChannels.associateBy { it.id }
        val newByUrl = newChannels.associateBy { it.url }
        val newByTvgId = newChannels.mapNotNull { ch -> ch.tvgId?.takeIf { it.isNotBlank() }?.let { it to ch } }.toMap()
        val newByName = newChannels.associateBy { it.name.trim().lowercase() }

        val remap = mutableMapOf<String, String>()
        for (old in oldChannels) {
            if (old.id in newById) continue
            val matched = newByUrl[old.url]
                ?: old.tvgId?.takeIf { it.isNotBlank() }?.let { newByTvgId[it] }
                ?: newByName[old.name.trim().lowercase()]
            if (matched != null && matched.id != old.id) {
                remap[old.id] = matched.id
            }
        }
        return remap
    }

    // ---- Settings ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = synchronized(lock) {
            val next = transform(_settings.value)
            _settings.value = next
            next
        }
        persistSettingsAsync(updated)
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

    // ---- Async Atomic JSON Persistence ----

    private fun persistBookmarksAsync(items: List<BookmarkItem>) {
        ioExecutor.execute {
            runCatching { writeBookmarks(items) }
                .onFailure { Log.w(TAG, "Failed writing bookmarks", it) }
        }
    }

    private fun persistHistoryAsync(items: List<WebHistoryItem>) {
        ioExecutor.execute {
            runCatching { writeHistory(items) }
                .onFailure { Log.w(TAG, "Failed writing history", it) }
        }
    }

    private fun persistPlaylistsAsync(items: List<M3uPlaylistSource>) {
        ioExecutor.execute {
            runCatching { writePlaylists(items) }
                .onFailure { Log.w(TAG, "Failed writing playlists", it) }
        }
    }

    private fun persistChannelsAsync(items: List<M3uChannel>) {
        ioExecutor.execute {
            runCatching { writeChannels(items) }
                .onFailure { Log.w(TAG, "Failed writing channels", it) }
        }
    }

    private fun persistSettingsAsync(s: AppSettings) {
        ioExecutor.execute {
            runCatching { writeSettings(s) }
                .onFailure { Log.w(TAG, "Failed writing settings", it) }
        }
    }

    private fun persistLocalVideosAsync(items: List<LocalVideoItem>) {
        ioExecutor.execute {
            runCatching { writeLocalVideos(items) }
                .onFailure { Log.w(TAG, "Failed writing local videos", it) }
        }
    }

    private fun persistStringListAsync(file: File, items: List<String>, label: String) {
        ioExecutor.execute {
            runCatching { writeStringList(file, items) }
                .onFailure { Log.w(TAG, "Failed writing $label", it) }
        }
    }

    private fun writeTextAtomic(target: File, content: String) {
        val parent = target.parentFile ?: storageDir
        if (!parent.exists()) parent.mkdirs()
        val tmp = File(parent, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        }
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
        writeTextAtomic(bookmarksFile, arr.toString())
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
        writeTextAtomic(playlistsFile, arr.toString())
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
        writeTextAtomic(channelsFile, arr.toString())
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
            val uiScale = runCatching {
                CarUiScale.valueOf(obj.optString("carUiScale", CarUiScale.STANDARD.name))
            }.getOrDefault(CarUiScale.STANDARD)
            val splitRatio = runCatching {
                SplitPaneRatio.valueOf(obj.optString("splitPaneRatio", SplitPaneRatio.COMPACT_TOP.name))
            }.getOrDefault(SplitPaneRatio.COMPACT_TOP)
            val secondaryMode = runCatching {
                SecondaryPaneMode.valueOf(obj.optString("secondaryPaneMode", SecondaryPaneMode.WEB2.name))
            }.getOrDefault(SecondaryPaneMode.WEB2)
            val nightDimmer = runCatching {
                NightDimmerLevel.valueOf(obj.optString("nightDimmerLevel", NightDimmerLevel.OFF.name))
            }.getOrDefault(NightDimmerLevel.OFF)

            AppSettings(
                homeUrl = obj.optString("homeUrl", "https://m.youtube.com"),
                webZoomPercent = obj.optInt("webZoomPercent", 120).coerceIn(75, 200),
                carUiScale = uiScale,
                defaultDesktopMode = obj.optBoolean("defaultDesktopMode", false),
                blockPopups = obj.optBoolean("blockPopups", true),
                redirectShieldEnabled = obj.optBoolean("redirectShieldEnabled", true),
                adBlockEnabled = obj.optBoolean("adBlockEnabled", true),
                autoFullscreenVideo = obj.optBoolean("autoFullscreenVideo", true),
                autoReconnectStreams = obj.optBoolean("autoReconnectStreams", true),
                lastMode = mode,
                lastUrl = obj.optString("lastUrl", "https://m.youtube.com"),
                lastChannelId = obj.optString("lastChannelId").takeIf { it.isNotBlank() },
                aspectMode = aspect,
                splitScreenEnabled = obj.optBoolean("splitScreenEnabled", false),
                splitPaneRatio = splitRatio,
                splitTopFraction = SplitLayoutMath.clampFraction(
                    obj.optDouble("splitTopFraction", splitRatio.topWeight.toDouble()).toFloat()
                ),
                secondaryPaneMode = secondaryMode,
                secondaryWebUrl = obj.optString("secondaryWebUrl", "https://www.google.com/maps")
                    .ifBlank { "https://www.google.com/maps" },
                nightDimmerLevel = nightDimmer
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    private fun writeSettings(s: AppSettings) {
        val obj = JSONObject().apply {
            put("homeUrl", s.homeUrl)
            put("webZoomPercent", s.webZoomPercent)
            put("carUiScale", s.carUiScale.name)
            put("defaultDesktopMode", s.defaultDesktopMode)
            put("blockPopups", s.blockPopups)
            put("redirectShieldEnabled", s.redirectShieldEnabled)
            put("adBlockEnabled", s.adBlockEnabled)
            put("autoFullscreenVideo", s.autoFullscreenVideo)
            put("autoReconnectStreams", s.autoReconnectStreams)
            put("lastMode", s.lastMode.name)
            put("lastUrl", s.lastUrl)
            put("lastChannelId", s.lastChannelId ?: "")
            put("aspectMode", s.aspectMode.name)
            put("splitScreenEnabled", s.splitScreenEnabled)
            put("splitPaneRatio", s.splitPaneRatio.name)
            put("splitTopFraction", SplitLayoutMath.clampFraction(s.splitTopFraction).toDouble())
            put("secondaryPaneMode", s.secondaryPaneMode.name)
            put("secondaryWebUrl", s.secondaryWebUrl)
            put("nightDimmerLevel", s.nightDimmerLevel.name)
        }
        writeTextAtomic(settingsFile, obj.toString())
    }

    private fun readLocalVideos(): List<LocalVideoItem> {
        if (!localVideosFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(localVideosFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                LocalVideoItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "วิดีโอ"),
                    uriString = obj.optString("uriString", ""),
                    addedAtMillis = obj.optLong("addedAtMillis", System.currentTimeMillis())
                )
            }.filter { it.uriString.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeLocalVideos(items: List<LocalVideoItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("uriString", item.uriString)
                    put("addedAtMillis", item.addedAtMillis)
                }
            )
        }
        writeTextAtomic(localVideosFile, arr.toString())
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
        writeTextAtomic(historyFile, arr.toString())
    }

    private fun readStringList(file: File): List<String> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeStringList(file: File, items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        writeTextAtomic(file, arr.toString())
    }

    private fun persistContinueWatchingAsync(snapshot: List<ContinueWatchingItem>) {
        ioExecutor.execute {
            runCatching { writeContinueWatching(snapshot) }
                .onFailure { Log.w(TAG, "Failed to persist continue watching", it) }
        }
    }

    private fun readContinueWatching(): List<ContinueWatchingItem> {
        if (!continueWatchingFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(continueWatchingFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                ContinueWatchingItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "หนัง/ซีรีส์"),
                    url = obj.optString("url", ""),
                    desktopMode = obj.optBoolean("desktopMode", false),
                    positionSeconds = obj.optLong("positionSeconds", 0L).coerceAtLeast(0L),
                    durationSeconds = obj.optLong("durationSeconds", 0L).coerceAtLeast(0L),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            }.filter { it.url.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeContinueWatching(items: List<ContinueWatchingItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("desktopMode", item.desktopMode)
                    put("positionSeconds", item.positionSeconds)
                    put("durationSeconds", item.durationSeconds)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        writeTextAtomic(continueWatchingFile, arr.toString())
    }

    private fun readEvProfile(): EvVehicleProfile {
        if (!evProfileFile.exists()) return EvVehicleProfile()
        return try {
            val obj = JSONObject(evProfileFile.readText())
            EvVehicleProfile(
                vehicleName = obj.optString("vehicleName", "JAECOO 5 EV").ifBlank { "JAECOO 5 EV" },
                batteryCapacityKwh = obj.optDouble("batteryCapacityKwh", 60.9).coerceIn(15.0, 150.0),
                reservePercent = obj.optInt("reservePercent", 20).coerceIn(0, 40),
                electricityRateBahtPerKwh = obj.optDouble("electricityRateBahtPerKwh", 4.5).coerceIn(0.5, 25.0),
                currentSocPercent = obj.optInt("currentSocPercent", 80).coerceIn(0, 100),
                baselineKmPerPercent = obj.optDouble("baselineKmPerPercent", 4.0).coerceIn(1.5, 8.0),
                lightDashboardTheme = obj.optBoolean("lightDashboardTheme", true)
            )
        } catch (_: Exception) {
            EvVehicleProfile()
        }
    }

    private fun writeEvProfile(p: EvVehicleProfile) {
        val obj = JSONObject().apply {
            put("vehicleName", p.vehicleName)
            put("batteryCapacityKwh", p.batteryCapacityKwh)
            put("reservePercent", p.reservePercent)
            put("electricityRateBahtPerKwh", p.electricityRateBahtPerKwh)
            put("currentSocPercent", p.currentSocPercent)
            put("baselineKmPerPercent", p.baselineKmPerPercent)
            put("lightDashboardTheme", p.lightDashboardTheme)
        }
        writeTextAtomic(evProfileFile, obj.toString())
    }

    private fun readEvTrips(): List<EvTripRecord> {
        if (!evTripsFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(evTripsFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val secMap = LinkedHashMap<String, Long>()
                obj.optJSONObject("speedBandSeconds")?.let { sb ->
                    val keys = sb.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        secMap[k] = sb.optLong(k, 0L).coerceAtLeast(0L)
                    }
                }
                val kmMap = LinkedHashMap<String, Double>()
                obj.optJSONObject("speedBandKm")?.let { sb ->
                    val keys = sb.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        kmMap[k] = sb.optDouble(k, 0.0).coerceAtLeast(0.0)
                    }
                }
                EvTripRecord(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    startedAtMillis = obj.optLong("startedAtMillis", System.currentTimeMillis()),
                    endedAtMillis = obj.optLong("endedAtMillis", System.currentTimeMillis()),
                    distanceKm = obj.optDouble("distanceKm", 0.0).coerceAtLeast(0.0),
                    startSocPercent = obj.optInt("startSocPercent", 80).coerceIn(0, 100),
                    endSocPercent = obj.optInt("endSocPercent", 80).coerceIn(0, 100),
                    avgSpeedKmh = obj.optDouble("avgSpeedKmh", 0.0).coerceAtLeast(0.0),
                    maxSpeedKmh = obj.optDouble("maxSpeedKmh", 0.0).coerceAtLeast(0.0),
                    durationSeconds = obj.optLong("durationSeconds", 0L).coerceAtLeast(0L),
                    hardBrakeCount = obj.optInt("hardBrakeCount", 0).coerceAtLeast(0),
                    hardAccelCount = obj.optInt("hardAccelCount", 0).coerceAtLeast(0),
                    ecoScore = obj.optInt("ecoScore", 92).coerceIn(40, 100),
                    speedBandSeconds = secMap,
                    speedBandKm = kmMap,
                    costBaht = obj.optDouble("costBaht", 0.0).coerceAtLeast(0.0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeEvTrips(items: List<EvTripRecord>) {
        val arr = JSONArray()
        items.forEach { t ->
            val secObj = JSONObject().apply { t.speedBandSeconds.forEach { (k, v) -> put(k, v) } }
            val kmObj = JSONObject().apply { t.speedBandKm.forEach { (k, v) -> put(k, v) } }
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("startedAtMillis", t.startedAtMillis)
                    put("endedAtMillis", t.endedAtMillis)
                    put("distanceKm", t.distanceKm)
                    put("startSocPercent", t.startSocPercent)
                    put("endSocPercent", t.endSocPercent)
                    put("avgSpeedKmh", t.avgSpeedKmh)
                    put("maxSpeedKmh", t.maxSpeedKmh)
                    put("durationSeconds", t.durationSeconds)
                    put("hardBrakeCount", t.hardBrakeCount)
                    put("hardAccelCount", t.hardAccelCount)
                    put("ecoScore", t.ecoScore)
                    put("speedBandSeconds", secObj)
                    put("speedBandKm", kmObj)
                    put("costBaht", t.costBaht)
                }
            )
        }
        writeTextAtomic(evTripsFile, arr.toString())
    }

    private fun readEvCharges(): List<EvChargeRecord> {
        if (!evChargesFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(evChargesFile.readText())
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                EvChargeRecord(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                    stationName = obj.optString("stationName", "ชาร์จ EV"),
                    startSocPercent = obj.optInt("startSocPercent", 20).coerceIn(0, 100),
                    endSocPercent = obj.optInt("endSocPercent", 80).coerceIn(0, 100),
                    energyKwh = obj.optDouble("energyKwh", 0.0).coerceAtLeast(0.0),
                    costBaht = obj.optDouble("costBaht", 0.0).coerceAtLeast(0.0),
                    rateBahtPerKwh = obj.optDouble("rateBahtPerKwh", 4.5).coerceAtLeast(0.0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeEvCharges(items: List<EvChargeRecord>) {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("timestampMillis", c.timestampMillis)
                    put("stationName", c.stationName)
                    put("startSocPercent", c.startSocPercent)
                    put("endSocPercent", c.endSocPercent)
                    put("energyKwh", c.energyKwh)
                    put("costBaht", c.costBaht)
                    put("rateBahtPerKwh", c.rateBahtPerKwh)
                }
            )
        }
        writeTextAtomic(evChargesFile, arr.toString())
    }

    companion object {
        private const val TAG = "J5AppRepository"
        private const val MAX_HISTORY_ITEMS = 50
        private const val MAX_RECENT_CHANNELS = 15
        private const val MAX_CONTINUE_WATCHING = 20
        private const val MAX_EV_TRIPS = 500
        private const val MAX_EV_CHARGES = 200

        internal fun normalizeHistoryKey(url: String): String {
            return url.trim().trimEnd('/').lowercase()
        }
    }
}
