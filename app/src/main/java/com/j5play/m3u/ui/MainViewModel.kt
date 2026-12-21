package com.j5play.m3u.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.j5play.m3u.BuildConfig
import com.j5play.m3u.J5Application
import com.j5play.m3u.cast.PassengerCastAction
import com.j5play.m3u.cast.PassengerCastServer
import com.j5play.m3u.cast.PassengerCastState
import com.j5play.m3u.cast.PassengerCastStatusSnapshot
import com.j5play.m3u.data.AppSettings
import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.CarRuntimeState
import com.j5play.m3u.data.CarUiScale
import com.j5play.m3u.data.CinemaTimeFormat
import com.j5play.m3u.data.ContinueWatchingItem
import com.j5play.m3u.data.LocalVideoItem
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.M3uNetworkFetcher
import com.j5play.m3u.data.M3uPlaylistSource
import com.j5play.m3u.data.NightDimmerLevel
import com.j5play.m3u.data.SecondaryPaneMode
import com.j5play.m3u.data.SplitLayoutMath
import com.j5play.m3u.data.SplitPaneRatio
import com.j5play.m3u.data.WebHistoryItem
import com.j5play.m3u.ev.EvAnalyticsEngine
import com.j5play.m3u.ev.EvChargeRecord
import com.j5play.m3u.ev.EvSpeedBand
import com.j5play.m3u.ev.EvTripForegroundService
import com.j5play.m3u.ev.EvTripRecord
import com.j5play.m3u.ev.EvVehicleProfile
import com.j5play.m3u.ev.LiveEvTripState
import com.j5play.m3u.ui.components.ChannelLogoLoader
import com.j5play.m3u.updater.AppUpdateManager
import com.j5play.m3u.updater.ReleaseUpdateInfo
import com.j5play.m3u.updater.UpdateUiState
import com.j5play.m3u.web.WebAdBlocker
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PreviewTarget {
    data class Web(val url: String, val title: String, val desktopMode: Boolean) : PreviewTarget
    data class Channel(val channel: M3uChannel) : PreviewTarget
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as J5Application
    private val repository = app.repository
    val carBridge = app.carBridge

    val bookmarks: StateFlow<List<BookmarkItem>> = repository.bookmarks
    val webHistory: StateFlow<List<WebHistoryItem>> = repository.webHistory
    val playlists: StateFlow<List<M3uPlaylistSource>> = repository.playlists
    val channels: StateFlow<List<M3uChannel>> = repository.channels
    val favoriteChannelIds: StateFlow<Set<String>> = repository.favoriteChannelIds
    val recentChannelIds: StateFlow<List<String>> = repository.recentChannelIds
    val continueWatching: StateFlow<List<ContinueWatchingItem>> = repository.continueWatching
    val localVideos: StateFlow<List<LocalVideoItem>> = repository.localVideos
    val settings: StateFlow<AppSettings> = repository.settings
    val carState: StateFlow<CarRuntimeState> = carBridge.state
    val evProfile: StateFlow<EvVehicleProfile> = repository.evProfile
    val evTrips: StateFlow<List<EvTripRecord>> = repository.evTrips
    val evCharges: StateFlow<List<EvChargeRecord>> = repository.evCharges
    private val gpsTripTracker = app.gpsTripTracker
    val liveEvTrip: StateFlow<LiveEvTripState> = gpsTripTracker.state

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _previewTarget = MutableStateFlow<PreviewTarget?>(null)
    val previewTarget: StateFlow<PreviewTarget?> = _previewTarget.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow(0L)
    val sleepTimerRemainingSec: StateFlow<Long> = _sleepTimerRemainingSec.asStateFlow()
    private var sleepTimerJob: Job? = null

    private val _passengerCastState = MutableStateFlow(PassengerCastState())
    val passengerCastState: StateFlow<PassengerCastState> = _passengerCastState.asStateFlow()
    private var passengerCastServer: PassengerCastServer? = null

    init {
        checkForCloudUpdate(silent = true)
        if (gpsTripTracker.state.value.isTracking && !gpsTripTracker.state.value.isBackgroundServiceActive) {
            EvTripForegroundService.startTracking(app, gpsTripTracker.state.value.startSocPercent)
        }
    }

    // ---- Cloud Auto-Updater (GitHub Releases) ----

    fun checkForCloudUpdate(silent: Boolean = false) {
        if (_updateState.value is UpdateUiState.Checking || _updateState.value is UpdateUiState.Downloading) {
            return
        }
        viewModelScope.launch {
            if (!silent) {
                _updateState.value = UpdateUiState.Checking
            }
            val result = AppUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
            result.onSuccess { info ->
                when {
                    info != null && info.isNewerAvailable -> {
                        _updateState.value = UpdateUiState.UpdateAvailable(info)
                        if (!silent) {
                            notify("พบเวอร์ชันใหม่ ${info.tagName} บน GitHub")
                        }
                    }

                    !silent -> {
                        _updateState.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                        notify("แอปเป็นเวอร์ชันล่าสุดแล้ว (v${BuildConfig.VERSION_NAME})")
                    }

                    else -> {
                        _updateState.value = UpdateUiState.Idle
                    }
                }
            }.onFailure { err ->
                if (!silent) {
                    val msg = err.message ?: "ตรวจสอบอัปเดตไม่สำเร็จ"
                    _updateState.value = UpdateUiState.Error(msg)
                    notify(msg)
                }
            }
        }
    }

    fun downloadAndInstallUpdate(info: ReleaseUpdateInfo) {
        if (_updateState.value is UpdateUiState.Downloading) return
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(info, 0)
            val result = AppUpdateManager.downloadApk(app, info) { pct ->
                _updateState.value = UpdateUiState.Downloading(info, pct)
            }
            result.onSuccess { apkFile ->
                _updateState.value = UpdateUiState.ReadyToInstall(info, apkFile)
                installUpdateFile(apkFile)
            }.onFailure { err ->
                val msg = err.message ?: "ดาวน์โหลดไฟล์อัปเดตไม่สำเร็จ"
                _updateState.value = UpdateUiState.Error(msg)
                notify(msg)
            }
        }
    }

    fun installUpdateFile(apkFile: File) {
        try {
            val launched = AppUpdateManager.installDownloadedApk(app, apkFile)
            if (!launched) {
                notify("กรุณาเปิดสิทธิ์ \"อนุญาตจากแหล่งนี้\" แล้วกลับมากดติดตั้งอีกครั้ง")
            }
        } catch (e: Exception) {
            notify("เปิดหน้าติดตั้งไม่สำเร็จ: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    // ---- Web, YouTube Search, Bookmarks & History ----

    fun sendUrlToCar(input: String, desktopMode: Boolean, titleHint: String? = null) {
        if (input.isBlank()) {
            notify("กรุณาใส่ลิงก์ URL หรือคำค้นหา")
            return
        }
        val resolvedUrl = WebAdBlocker.resolveUrlOrYouTubeSearch(input)
        carBridge.openUrl(resolvedUrl, desktopMode, titleHint = titleHint)
        val status = if (carState.value.isCarConnected) {
            "ส่งขึ้นจอรถแล้ว"
        } else {
            "ตั้งหน้าเว็บพร้อมเปิดเมื่อเชื่อมต่อจอรถแล้ว"
        }
        notify(status)
    }

    fun searchYouTubeOnCar(query: String) {
        if (query.isBlank()) {
            notify("กรุณาพิมพ์คำค้นหา YouTube")
            return
        }
        val url = WebAdBlocker.buildYouTubeSearchUrl(query)
        carBridge.openUrl(url, desktopMode = false, titleHint = "ค้นหา YouTube: ${query.trim()}")
        val status = if (carState.value.isCarConnected) {
            "ค้นหา \"${query.trim()}\" บน YouTube ขึ้นจอรถแล้ว"
        } else {
            "เตรียมหน้าค้นหา YouTube พร้อมเปิดบนจอรถแล้ว"
        }
        notify(status)
    }

    fun previewYouTubeSearch(query: String) {
        if (query.isBlank()) {
            notify("กรุณาพิมพ์คำค้นหา YouTube")
            return
        }
        val url = WebAdBlocker.buildYouTubeSearchUrl(query)
        repository.recordWebHistory("ค้นหา YouTube: ${query.trim()}", url, desktopMode = false)
        _previewTarget.value = PreviewTarget.Web(url, "YouTube: ${query.trim()}", desktopMode = false)
    }

    fun addBookmark(title: String, url: String, category: String, desktopMode: Boolean) {
        if (url.isBlank()) {
            notify("กรุณาใส่ลิงก์ URL")
            return
        }
        repository.addBookmark(title, url, category, desktopMode)
        notify("บันทึก Bookmark แล้ว")
    }

    fun deleteBookmark(id: String) {
        repository.deleteBookmark(id)
        notify("ลบ Bookmark แล้ว")
    }

    fun recordCarWebHistory(title: String, url: String, desktopMode: Boolean) {
        repository.recordWebHistory(title = title, url = url, desktopMode = desktopMode)
    }

    fun deleteHistoryItem(id: String) {
        repository.deleteHistoryItem(id)
    }

    fun clearWebHistory() {
        repository.clearWebHistory()
        notify("ล้างประวัติการเข้าชมแล้ว")
    }

    fun saveHistoryAsBookmark(item: WebHistoryItem) {
        repository.addBookmark(
            title = item.title,
            url = item.url,
            category = if (item.url.contains("youtube.com", ignoreCase = true)) "วิดีโอ" else "เว็บ",
            desktopMode = item.desktopMode
        )
        notify("บันทึก \"${item.title}\" เป็น Bookmark แล้ว")
    }

    // ---- Continue Watching & Sleep Timer (Online Cinema) ----

    fun saveContinueWatching(
        title: String,
        url: String,
        desktopMode: Boolean,
        positionSeconds: Long,
        durationSeconds: Long
    ) {
        if (url.isBlank() || url.startsWith("about:", ignoreCase = true)) {
            notify("ยังไม่มีหน้าหนัง/วิดีโอที่พร้อมบันทึก")
            return
        }
        val saved = repository.saveContinueWatching(
            title = title,
            url = url,
            desktopMode = desktopMode,
            positionSeconds = positionSeconds,
            durationSeconds = durationSeconds
        )
        val suffix = if (saved.positionSeconds > 0L) {
            " ที่เวลา ${CinemaTimeFormat.formatTimestamp(saved.positionSeconds)}"
        } else {
            ""
        }
        notify("บันทึกดูค้างไว้ \"${saved.title}\"$suffix แล้ว")
    }

    fun resumeContinueWatching(item: ContinueWatchingItem) {
        carBridge.openUrl(
            url = item.url,
            desktopMode = item.desktopMode,
            titleHint = item.title,
            resumePositionSeconds = item.positionSeconds
        )
        val suffix = if (item.positionSeconds > 0L) {
            " (ต่อที่ ${CinemaTimeFormat.formatTimestamp(item.positionSeconds)})"
        } else {
            ""
        }
        notify("กำลังเปิดดูต่อ \"${item.title}\"$suffix")
    }

    fun deleteContinueWatching(id: String) {
        repository.deleteContinueWatching(id)
        notify("ลบออกจากรายการดูค้างไว้แล้ว")
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = 0L
            notify("ปิดตัวตั้งเวลาหยุดเล่น (Sleep Timer) แล้ว")
            return
        }
        val totalSeconds = minutes.toLong() * 60L
        _sleepTimerRemainingSec.value = totalSeconds
        notify("ตั้งเวลาหยุดเล่นอัตโนมัติใน $minutes นาทีแล้ว")
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0L) {
                delay(1_000L)
                remaining -= 1L
                _sleepTimerRemainingSec.value = remaining
            }
            carBridge.pauseAllPlayback()
            notify("ครบเวลา Sleep Timer แล้ว — หยุดเล่นวิดีโออัตโนมัติ")
        }
    }

    // ---- M3U Playlists & Channels ----

    fun importM3uFromUrl(name: String, url: String) {
        if (url.isBlank()) {
            notify("กรุณาใส่ลิงก์ไฟล์ .m3u หรือ .m3u8")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importPlaylistFromUrl(name, url)
            _isBusy.value = false
            result.onSuccess { pl ->
                notify("นำเข้า \"${pl.name}\" สำเร็จ (${pl.channelCount} ช่อง)")
            }.onFailure { err ->
                notify(err.message ?: "นำเข้า M3U ไม่สำเร็จ")
            }
        }
    }

    fun importM3uFromUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = withContext(Dispatchers.IO) {
                try {
                    val resolver = app.contentResolver
                    val displayName = resolveDisplayName(uri)
                    val input = resolver.openInputStream(uri)
                        ?: return@withContext Result.failure<M3uPlaylistSource>(
                            IllegalStateException("อ่านไฟล์ไม่ได้")
                        )

                    val out = ByteArrayOutputStream()
                    input.use { stream ->
                        val buffer = ByteArray(8192)
                        var totalBytes = 0
                        while (true) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            totalBytes += read
                            if (totalBytes > M3uNetworkFetcher.MAX_BYTES) {
                                return@withContext Result.failure<M3uPlaylistSource>(
                                    IllegalStateException("ไฟล์ M3U มีขนาดใหญ่เกิน 15 MB")
                                )
                            }
                            out.write(buffer, 0, read)
                        }
                    }

                    val content = out.toString(Charsets.UTF_8.name())
                    repository.importPlaylistFromText(
                        name = displayName?.substringBeforeLast('.') ?: "ไฟล์ M3U",
                        content = content,
                        localFileName = displayName
                    )
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            _isBusy.value = false
            result.onSuccess { pl ->
                notify("นำเข้าไฟล์ \"${pl.name}\" สำเร็จ (${pl.channelCount} ช่อง)")
            }.onFailure { err ->
                notify(err.message ?: "ไม่สามารถอ่านไฟล์ M3U ได้")
            }
        }
    }

    fun addSingleChannel(name: String, url: String, group: String) {
        if (url.isBlank()) {
            notify("กรุณาใส่ลิงก์สตรีม")
            return
        }
        val ch = repository.addSingleStreamChannel(name, url, group)
        notify("เพิ่มช่อง \"${ch.name}\" แล้ว")
    }

    fun refreshPlaylist(playlistId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.refreshPlaylist(playlistId)
            _isBusy.value = false
            result.onSuccess { pl ->
                notify("อัปเดต \"${pl.name}\" แล้ว (${pl.channelCount} ช่อง)")
            }.onFailure { err ->
                notify(err.message ?: "รีเฟรชไม่สำเร็จ")
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        repository.deletePlaylist(playlistId)
        carBridge.clearCurrentChannelIfPlaylistDeleted(playlistId)
        notify("ลบเพลย์ลิสต์แล้ว")
    }

    fun playChannelOnCar(channel: M3uChannel) {
        carBridge.playChannel(channel)
        val status = if (carState.value.isCarConnected) {
            "กำลังส่งช่อง \"${channel.name}\" ขึ้นจอรถ"
        } else {
            "เลือกช่อง \"${channel.name}\" ไว้พร้อมเล่นบนจอรถแล้ว"
        }
        notify(status)
    }

    fun toggleFavoriteChannel(channel: M3uChannel) {
        val added = repository.toggleFavoriteChannel(channel.id)
        notify(
            if (added) "เพิ่ม \"${channel.name}\" ในช่องโปรดแล้ว"
            else "นำ \"${channel.name}\" ออกจากช่องโปรดแล้ว"
        )
    }

    // ---- Local Video Files Library ----

    fun importLocalVideoFromUri(uri: Uri) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val title = resolveDisplayName(uri) ?: "วิดีโอในเครื่อง"
        val saved = repository.addLocalVideo(title = title, uriString = uri.toString())
        notify("นำเข้าวิดีโอ \"${saved.title}\" เข้าคลังแล้ว")
    }

    fun playLocalVideo(video: LocalVideoItem) {
        val asChannel = M3uChannel(
            id = "local-${video.id}",
            playlistId = "local-video-library",
            name = video.title,
            url = video.uriString,
            group = "วิดีโอในเครื่อง"
        )
        carBridge.playChannel(asChannel)
    }

    fun deleteLocalVideo(id: String) {
        repository.deleteLocalVideo(id)
        notify("ลบวิดีโอออกจากคลังแล้ว")
    }

    // ---- Settings ----

    fun updateHomeUrl(url: String) {
        if (url.isBlank()) return
        val normalized = M3uNetworkFetcher.normalizeUrl(url)
        repository.updateSettings { it.copy(homeUrl = normalized) }
        notify("บันทึกหน้าแรกเว็บแล้ว")
    }

    fun updateDefaultZoom(zoom: Int) {
        carBridge.setZoom(zoom)
    }

    fun updateCarUiScale(scale: CarUiScale) {
        repository.updateSettings { it.copy(carUiScale = scale) }
        carBridge.setZoom(scale.defaultWebZoom)
        notify("ตั้งขนาดจอรถเป็น ${scale.label} แล้ว")
    }

    fun clearWebsiteDataAndCache() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        carBridge.clearWebCache()
        ChannelLogoLoader.clearCache()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                listOf("WebView", "org.chromium.android_webview").forEach { dirName ->
                    val dir = File(app.cacheDir, dirName)
                    if (dir.exists()) dir.deleteRecursively()
                }
            }
        }
        repository.clearWebHistory()
        notify("ล้างข้อมูลเว็บไซต์ คุกกี้ และแคชเรียบร้อยแล้ว")
    }

    fun updateDefaultDesktopMode(enabled: Boolean) {
        repository.updateSettings { it.copy(defaultDesktopMode = enabled) }
    }

    fun updateBlockPopups(enabled: Boolean) {
        repository.updateSettings { it.copy(blockPopups = enabled) }
        carBridge.syncWebPreferences(
            adBlockEnabled = settings.value.adBlockEnabled,
            autoFullscreenVideo = settings.value.autoFullscreenVideo,
            blockPopups = enabled,
            redirectShieldEnabled = settings.value.redirectShieldEnabled
        )
        notify(if (enabled) "เปิดบล็อกป๊อปอัปแล้ว" else "ปิดบล็อกป๊อปอัปแล้ว")
    }

    fun updateRedirectShieldEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(redirectShieldEnabled = enabled) }
        carBridge.syncWebPreferences(
            adBlockEnabled = settings.value.adBlockEnabled,
            autoFullscreenVideo = settings.value.autoFullscreenVideo,
            blockPopups = settings.value.blockPopups,
            redirectShieldEnabled = enabled
        )
        notify(
            if (enabled) "เปิดเกราะกันเด้งออกนอกเว็บดูหนัง (Redirect Shield) แล้ว"
            else "ปิดเกราะกันเด้งออกนอกเว็บดูหนังแล้ว"
        )
    }

    fun updateAdBlockEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(adBlockEnabled = enabled) }
        carBridge.syncWebPreferences(
            adBlockEnabled = enabled,
            autoFullscreenVideo = settings.value.autoFullscreenVideo,
            blockPopups = settings.value.blockPopups,
            redirectShieldEnabled = settings.value.redirectShieldEnabled
        )
        notify(if (enabled) "เปิดตัวกรองโฆษณาเว็บแล้ว" else "ปิดตัวกรองโฆษณาเว็บแล้ว")
    }

    fun updateAutoFullscreenVideo(enabled: Boolean) {
        repository.updateSettings { it.copy(autoFullscreenVideo = enabled) }
        carBridge.syncWebPreferences(
            adBlockEnabled = settings.value.adBlockEnabled,
            autoFullscreenVideo = enabled,
            blockPopups = settings.value.blockPopups,
            redirectShieldEnabled = settings.value.redirectShieldEnabled
        )
        notify(if (enabled) "เปิดเต็มจอวิดีโออัตโนมัติแล้ว" else "ปิดเต็มจอวิดีโออัตโนมัติแล้ว")
    }

    fun updateAutoReconnectStreams(enabled: Boolean) {
        repository.updateSettings { it.copy(autoReconnectStreams = enabled) }
        notify(if (enabled) "เปิดเชื่อมต่อสตรีม M3U ใหม่อัตโนมัติแล้ว" else "ปิดเชื่อมต่อสตรีม M3U ใหม่อัตโนมัติแล้ว")
    }

    fun updateSplitScreenEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(splitScreenEnabled = enabled) }
        notify(if (enabled) "เปิดโหมดแบ่ง 2 จอบน–ล่างแล้ว" else "กลับสู่โหมดหน้าจอเดียวแล้ว")
    }

    fun updateSplitPaneRatio(ratio: SplitPaneRatio) {
        repository.updateSettings {
            it.copy(
                splitPaneRatio = ratio,
                splitTopFraction = ratio.topWeight
            )
        }
    }

    fun updateSplitTopFraction(fraction: Float) {
        val clamped = SplitLayoutMath.clampFraction(fraction)
        repository.updateSettings { it.copy(splitTopFraction = clamped) }
    }

    fun cycleSplitPaneRatio() {
        val next = settings.value.splitPaneRatio.next()
        repository.updateSettings {
            it.copy(
                splitPaneRatio = next,
                splitTopFraction = next.topWeight
            )
        }
    }

    fun updateSecondaryPaneMode(mode: SecondaryPaneMode) {
        repository.updateSettings { it.copy(secondaryPaneMode = mode) }
    }

    fun updateSecondaryWebUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        val resolved = WebAdBlocker.resolveUrlOrYouTubeSearch(clean)
        repository.updateSettings { it.copy(secondaryWebUrl = resolved) }
    }

    fun updateNightDimmerLevel(level: NightDimmerLevel) {
        repository.updateSettings { it.copy(nightDimmerLevel = level) }
    }

    fun cycleNightDimmerLevel() {
        val next = settings.value.nightDimmerLevel.next()
        repository.updateSettings { it.copy(nightDimmerLevel = next) }
    }

    // ---- Phone Preview ----

    fun openWebPreview(url: String, title: String, desktopMode: Boolean) {
        if (url.isBlank()) return
        val normalized = WebAdBlocker.resolveUrlOrYouTubeSearch(url)
        repository.recordWebHistory(title.ifBlank { normalized }, normalized, desktopMode)
        _previewTarget.value = PreviewTarget.Web(normalized, title.ifBlank { normalized }, desktopMode)
    }

    fun openChannelPreview(channel: M3uChannel) {
        repository.recordRecentChannel(channel.id)
        _previewTarget.value = PreviewTarget.Channel(channel)
    }

    fun closePreview() {
        _previewTarget.value = null
    }

    fun showToastMessage(message: String) {
        notify(message)
    }

    // ---- Passenger Cast (QR Code Local Wi-Fi Web Remote) ----

    fun startPassengerCast() {
        val existing = passengerCastServer
        if (existing != null && existing.isRunning) {
            refreshPassengerCastNetwork()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val server = PassengerCastServer(
                statusProvider = { buildPassengerCastSnapshot() },
                onAction = { action -> handlePassengerCastAction(action) }
            )
            val result = server.start()
            result.onSuccess { port ->
                passengerCastServer = server
                val ips = PassengerCastServer.discoverLocalIpv4Addresses()
                _passengerCastState.value = PassengerCastState(
                    isRunning = true,
                    port = port,
                    pin = server.pin,
                    availableIps = ips,
                    selectedIp = ips.firstOrNull(),
                    errorMessage = if (ips.isEmpty()) {
                        "ยังไม่พบวง Wi-Fi / Hotspot กรุณาเปิด Hotspot หรือเชื่อม Wi-Fi เดียวกันแล้วกดรีเฟรช"
                    } else {
                        null
                    }
                )
            }.onFailure { err ->
                _passengerCastState.value = PassengerCastState(
                    isRunning = false,
                    errorMessage = "เปิดรีโมทผู้โดยสารไม่สำเร็จ: ${err.localizedMessage ?: err.javaClass.simpleName}"
                )
            }
        }
    }

    fun refreshPassengerCastNetwork() {
        val server = passengerCastServer
        if (server == null || !server.isRunning) {
            startPassengerCast()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val ips = PassengerCastServer.discoverLocalIpv4Addresses()
            val prev = _passengerCastState.value
            val keptSelected = prev.selectedIp?.takeIf { it in ips } ?: ips.firstOrNull()
            _passengerCastState.value = prev.copy(
                availableIps = ips,
                selectedIp = keptSelected,
                errorMessage = if (ips.isEmpty()) {
                    "ยังไม่พบวง Wi-Fi / Hotspot กรุณาเปิด Hotspot หรือเชื่อม Wi-Fi เดียวกันแล้วกดรีเฟรช"
                } else {
                    null
                }
            )
        }
    }

    fun selectPassengerCastIp(ip: String) {
        val prev = _passengerCastState.value
        if (ip in prev.availableIps) {
            _passengerCastState.value = prev.copy(selectedIp = ip)
        }
    }

    fun regeneratePassengerCastPin() {
        val server = passengerCastServer ?: return
        if (!server.isRunning) return
        val newPin = server.regeneratePin()
        _passengerCastState.value = _passengerCastState.value.copy(pin = newPin)
        notify("สุ่มรหัส PIN ใหม่เป็น $newPin แล้ว")
    }

    fun stopPassengerCast() {
        passengerCastServer?.stop()
        passengerCastServer = null
        _passengerCastState.value = PassengerCastState(isRunning = false)
        notify("ปิดรีโมทผู้โดยสารแล้ว")
    }

    private fun buildPassengerCastSnapshot(): PassengerCastStatusSnapshot {
        val st = carState.value
        val cfg = settings.value
        return PassengerCastStatusSnapshot(
            mode = st.mode.name,
            title = if (st.mode == com.j5play.m3u.data.CarDisplayMode.M3U_PLAYER) {
                st.currentChannel?.name ?: "ทีวี M3U"
            } else {
                st.currentTitle.ifBlank { st.currentUrl }
            },
            url = st.currentUrl,
            isPlaying = st.isPlaying,
            splitScreenEnabled = cfg.splitScreenEnabled,
            nightDimmer = cfg.nightDimmerLevel.name,
            sleepTimerRemainingSec = sleepTimerRemainingSec.value,
            channels = channels.value,
            favoriteChannelIds = favoriteChannelIds.value,
            continueWatching = continueWatching.value
        )
    }

    private fun handlePassengerCastAction(action: PassengerCastAction): String {
        val summary: String
        when (action) {
            is PassengerCastAction.OpenUrl -> {
                val resolved = WebAdBlocker.resolveUrlOrYouTubeSearch(action.url)
                val label = action.title ?: action.url.take(40)
                if (action.secondaryPane) {
                    summary = "ส่ง \"$label\" ลงจอล่าง (2 จอ)"
                    viewModelScope.launch(Dispatchers.Main) {
                        updateSecondaryWebUrl(resolved)
                        updateSecondaryPaneMode(SecondaryPaneMode.WEB2)
                        if (!settings.value.splitScreenEnabled) {
                            updateSplitScreenEnabled(true)
                        }
                        carBridge.openSecondaryUrl(resolved, action.desktopMode, action.title)
                    }
                } else {
                    summary = "เปิด \"$label\""
                    viewModelScope.launch(Dispatchers.Main) {
                        carBridge.openUrl(
                            url = resolved,
                            desktopMode = action.desktopMode || settings.value.defaultDesktopMode,
                            titleHint = action.title
                        )
                    }
                }
            }
            is PassengerCastAction.SearchKaraoke -> {
                val q = "${action.query.trim()} คาราโอเกะ"
                summary = "คาราโอเกะ: ${action.query.trim()}"
                viewModelScope.launch(Dispatchers.Main) {
                    val url = WebAdBlocker.buildYouTubeSearchUrl(q)
                    carBridge.openUrl(url, desktopMode = false, titleHint = "คาราโอเกะ: ${action.query.trim()}")
                }
            }
            is PassengerCastAction.PlayChannel -> {
                val ch = channels.value.firstOrNull { it.id == action.channelId }
                if (ch == null) {
                    return "ไม่พบช่องทีวีที่เลือก"
                }
                summary = "เปิดช่อง ${ch.name}"
                viewModelScope.launch(Dispatchers.Main) {
                    carBridge.playChannel(ch)
                }
            }
            is PassengerCastAction.ResumeContinueWatching -> {
                val item = continueWatching.value.firstOrNull { it.id == action.itemId }
                if (item == null) {
                    return "ไม่พบรายการที่บันทึกไว้"
                }
                summary = "ดูต่อ \"${item.title}\""
                viewModelScope.launch(Dispatchers.Main) {
                    resumeContinueWatching(item)
                }
            }
            is PassengerCastAction.Control -> {
                summary = when (action.command) {
                    "play_pause" -> "เล่น/หยุด"
                    "pause_all" -> "หยุดเล่นทั้งหมด"
                    "seek_back" -> "ย้อนกลับ 10 วิ"
                    "seek_fwd" -> "ข้ามไปข้างหน้า 10 วิ"
                    "prev_channel" -> "ช่องก่อนหน้า"
                    "next_channel" -> "ช่องถัดไป"
                    "back" -> "ย้อนกลับหน้าเว็บ"
                    "forward" -> "หน้าถัดไป"
                    "reload" -> "รีโหลด"
                    "home" -> "กลับหน้าแรก"
                    "fullscreen" -> "สลับเต็มจอ"
                    "split_toggle" -> "สลับโหมด 2 จอ"
                    "dimmer_cycle" -> "เปลี่ยนระดับลดแสงกลางคืน"
                    "sleep_timer" -> if (action.minutes > 0) "ตั้งเวลาปิด ${action.minutes} นาที" else "ปิดตั้งเวลา"
                    else -> action.command
                }
                viewModelScope.launch(Dispatchers.Main) {
                    when (action.command) {
                        "play_pause" -> carBridge.togglePlayPause()
                        "pause_all" -> carBridge.pauseAllPlayback()
                        "seek_back" -> carBridge.seekWebVideo(-10)
                        "seek_fwd" -> carBridge.seekWebVideo(+10)
                        "prev_channel" -> carBridge.playPreviousChannel()
                        "next_channel" -> carBridge.playNextChannel()
                        "back" -> carBridge.webBack()
                        "forward" -> carBridge.webForward()
                        "reload" -> carBridge.webReload()
                        "home" -> carBridge.webHome()
                        "fullscreen" -> carBridge.toggleWebFullscreen()
                        "split_toggle" -> updateSplitScreenEnabled(!settings.value.splitScreenEnabled)
                        "dimmer_cycle" -> cycleNightDimmerLevel()
                        "sleep_timer" -> setSleepTimerMinutes(action.minutes)
                    }
                }
            }
        }

        _passengerCastState.update { prev ->
            prev.copy(
                lastClientAction = summary,
                actionCount = prev.actionCount + 1
            )
        }
        notify("📱 ผู้โดยสาร: $summary")
        return "ส่งขึ้นจอรถแล้ว: $summary"
    }

    override fun onCleared() {
        // Keep gpsTripTracker & EvTripForegroundService running when Android Auto closes UI in Drive (D)
        passengerCastServer?.stop()
        passengerCastServer = null
        super.onCleared()
    }

    // ---- EV Smart Dashboard Actions ----

    private val _requestedEvPage = MutableStateFlow<Int?>(null)
    val requestedEvPage: StateFlow<Int?> = _requestedEvPage.asStateFlow()

    private val _openEvTabSignal = MutableStateFlow(0)
    val openEvTabSignal: StateFlow<Int> = _openEvTabSignal.asStateFlow()

    private val _openFinishTripRequest = MutableStateFlow(false)
    val openFinishTripRequest: StateFlow<Boolean> = _openFinishTripRequest.asStateFlow()

    fun requestEvDashboardPage(pageIndex: Int) {
        _requestedEvPage.value = pageIndex.coerceIn(0, 5)
    }

    fun clearRequestedEvPage() {
        _requestedEvPage.value = null
    }

    fun requestOpenEvTab() {
        _openEvTabSignal.update { it + 1 }
    }

    fun requestOpenFinishTripDialog() {
        if (gpsTripTracker.state.value.isTracking) {
            _openFinishTripRequest.value = true
        }
    }

    fun consumeOpenFinishTripDialog() {
        _openFinishTripRequest.value = false
    }

    fun updateEvCurrentSoc(socPercent: Int) {
        val clamped = socPercent.coerceIn(0, 100)
        repository.updateEvProfile { it.copy(currentSocPercent = clamped) }
    }

    fun updateEvReservePercent(reservePercent: Int) {
        val clamped = reservePercent.coerceIn(0, 40)
        repository.updateEvProfile { it.copy(reservePercent = clamped) }
        notify("ตั้งแบตสำรองเป็น $clamped% แล้ว")
    }

    fun toggleEvDashboardLightTheme() {
        val next = !evProfile.value.lightDashboardTheme
        repository.updateEvProfile { it.copy(lightDashboardTheme = next) }
    }

    fun updateEvVehicleSettings(
        vehicleName: String,
        batteryCapacityKwh: Double,
        electricityRateBahtPerKwh: Double,
        reservePercent: Int,
        baselineKmPerPercent: Double
    ) {
        repository.updateEvProfile {
            it.copy(
                vehicleName = vehicleName,
                batteryCapacityKwh = batteryCapacityKwh,
                electricityRateBahtPerKwh = electricityRateBahtPerKwh,
                reservePercent = reservePercent,
                baselineKmPerPercent = baselineKmPerPercent
            )
        }
        notify("บันทึกข้อมูลรถ EV แล้ว")
    }

    fun startEvGpsTrip(startSocPercent: Int = evProfile.value.currentSocPercent) {
        val clampedSoc = startSocPercent.coerceIn(0, 100)
        repository.updateEvProfile { it.copy(currentSocPercent = clampedSoc) }
        val started = gpsTripTracker.start(clampedSoc)
        if (started) {
            val fgsOk = EvTripForegroundService.startTracking(app, clampedSoc)
            notify(
                if (fgsOk) {
                    "เริ่มจับทริป GPS เบื้องหลังแล้ว (เข้าเกียร์ D เก็บข้อมูลต่อเนื่องไม่หลุด)"
                } else {
                    "เริ่มจับทริปด้วย GPS แล้ว (แบตเริ่มต้น $clampedSoc%)"
                }
            )
        } else {
            EvTripForegroundService.stopService(app)
            notify("เปิด GPS ไม่สำเร็จ กรุณาตรวจสอบสิทธิ์ตำแหน่ง (Location)")
        }
    }

    fun finishEvGpsTrip(endSocPercent: Int) {
        val profile = evProfile.value
        val record = gpsTripTracker.finishAndBuildTrip(endSocPercent, profile)
        EvTripForegroundService.stopService(app)
        repository.updateEvProfile { it.copy(currentSocPercent = endSocPercent.coerceIn(0, 100)) }
        if (record != null) {
            repository.addEvTrip(record)
            notify("บันทึกทริป ${"%.1f".format(record.distanceKm)} กม. (ใช้แบต ${record.socUsedPercent}% • Eco ${record.ecoScore}) แล้ว")
        }
    }

    fun cancelEvGpsTrip() {
        gpsTripTracker.cancel()
        EvTripForegroundService.stopService(app)
        notify("ยกเลิกการจับทริป GPS แล้ว")
    }

    fun addManualEvTrip(
        distanceKm: Double,
        startSocPercent: Int,
        endSocPercent: Int,
        avgSpeedKmh: Double,
        durationMinutes: Int
    ) {
        if (distanceKm <= 0.1) {
            notify("กรุณากรอกระยะทางมากกว่า 0 กม.")
            return
        }
        val profile = evProfile.value
        val sSoc = startSocPercent.coerceIn(0, 100)
        val eSoc = endSocPercent.coerceIn(0, sSoc)
        val socUsed = (sSoc - eSoc).coerceAtLeast(0)
        val durSec = (durationMinutes.coerceAtLeast(1) * 60L)
        val speed = if (avgSpeedKmh > 1.0) avgSpeedKmh else (distanceKm / (durSec / 3600.0)).coerceIn(5.0, 160.0)
        val bandKey = EvSpeedBand.forSpeedKmh(speed).key
        val now = System.currentTimeMillis()
        val trip = EvTripRecord(
            startedAtMillis = now - (durSec * 1000L),
            endedAtMillis = now,
            distanceKm = distanceKm,
            startSocPercent = sSoc,
            endSocPercent = eSoc,
            avgSpeedKmh = speed,
            maxSpeedKmh = (speed * 1.15).coerceAtMost(160.0),
            durationSeconds = durSec,
            ecoScore = EvAnalyticsEngine.computeEcoScore(0, 0, mapOf(bandKey to durSec), durSec),
            speedBandSeconds = mapOf(bandKey to durSec),
            speedBandKm = mapOf(bandKey to distanceKm),
            costBaht = EvAnalyticsEngine.computeTripCostBaht(socUsed, profile)
        )
        repository.addEvTrip(trip)
        repository.updateEvProfile { it.copy(currentSocPercent = eSoc) }
        notify("จดทริป ${"%.1f".format(distanceKm)} กม. (ใช้แบต $socUsed%) แล้ว")
    }

    fun deleteEvTrip(id: String) {
        repository.deleteEvTrip(id)
        notify("ลบประวัติทริปแล้ว")
    }

    fun addEvChargeRecord(
        stationName: String,
        startSocPercent: Int,
        endSocPercent: Int,
        energyKwh: Double,
        costBaht: Double
    ) {
        val sSoc = startSocPercent.coerceIn(0, 100)
        val eSoc = endSocPercent.coerceIn(sSoc, 100)
        val profile = evProfile.value
        val kwh = if (energyKwh > 0.1) energyKwh else ((eSoc - sSoc) / 100.0) * profile.batteryCapacityKwh
        val cost = if (costBaht > 0.0) costBaht else kwh * profile.electricityRateBahtPerKwh
        val rate = if (kwh > 0.1) cost / kwh else profile.electricityRateBahtPerKwh
        val record = EvChargeRecord(
            stationName = stationName.trim().ifBlank { "ชาร์จ EV" },
            startSocPercent = sSoc,
            endSocPercent = eSoc,
            energyKwh = kwh,
            costBaht = cost,
            rateBahtPerKwh = rate
        )
        repository.addEvCharge(record)
        repository.updateEvProfile { it.copy(currentSocPercent = eSoc) }
        notify("บันทึกการชาร์จ $sSoc% → $eSoc% (${"%.1f".format(kwh)} kWh • ${"%.0f".format(cost)} ฿) แล้ว")
    }

    fun deleteEvChargeRecord(id: String) {
        repository.deleteEvCharge(id)
        notify("ลบประวัติการชาร์จแล้ว")
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun notify(msg: String) {
        _messages.tryEmit(msg)
    }
}
