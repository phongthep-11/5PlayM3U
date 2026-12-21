package com.j5play.m3u.player

import com.j5play.m3u.data.AppRepository
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.data.CarRuntimeState
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.M3uNetworkFetcher
import com.j5play.m3u.data.VideoAspectMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface CarCommand {
    data class OpenUrl(
        val url: String,
        val desktopMode: Boolean = false,
        val resumePositionSeconds: Long = 0L
    ) : CarCommand
    data class OpenSecondaryUrl(
        val url: String,
        val desktopMode: Boolean = false,
        val titleHint: String? = null
    ) : CarCommand
    data object ResumeWeb : CarCommand
    data class PlayChannel(val channel: M3uChannel) : CarCommand
    data object TogglePlayPause : CarCommand
    data object PauseAllPlayback : CarCommand
    data class SeekWebVideo(val deltaSeconds: Int) : CarCommand
    data object WebBack : CarCommand
    data object WebForward : CarCommand
    data object WebReload : CarCommand
    data object ToggleWebFullscreen : CarCommand
    data object ClearWebCache : CarCommand
    data class SetZoom(val zoomPercent: Int) : CarCommand
    data class SetAspectMode(val aspectMode: VideoAspectMode) : CarCommand
    data class UpdateWebPreferences(
        val adBlockEnabled: Boolean,
        val autoFullscreenVideo: Boolean,
        val blockPopups: Boolean,
        val redirectShieldEnabled: Boolean = true
    ) : CarCommand
}

/**
 * In-process command & telemetry bridge between the Phone companion UI
 * and the Car Theater / Browser screen.
 */
class CarPlaybackBridge(private val repository: AppRepository) {

    private val initialSettings = repository.settings.value

    private val _state = MutableStateFlow(
        CarRuntimeState(
            mode = initialSettings.lastMode,
            currentUrl = initialSettings.lastUrl,
            desktopMode = initialSettings.defaultDesktopMode,
            currentChannel = repository.getChannelById(initialSettings.lastChannelId),
            aspectMode = initialSettings.aspectMode,
            webZoomPercent = initialSettings.webZoomPercent
        )
    )
    val state: StateFlow<CarRuntimeState> = _state.asStateFlow()

    private val _commands = MutableSharedFlow<CarCommand>(
        replay = 0,
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val commands: SharedFlow<CarCommand> = _commands.asSharedFlow()

    fun openUrl(
        url: String,
        desktopMode: Boolean = _state.value.desktopMode,
        titleHint: String? = null,
        resumePositionSeconds: Long = 0L
    ) {
        val cleanUrl = M3uNetworkFetcher.normalizeUrl(url)
        repository.updateSettings {
            it.copy(
                lastMode = CarDisplayMode.WEB,
                lastUrl = cleanUrl
            )
        }
        // When car theater is not active yet, record immediately; when active, TheaterWebBrowser
        // records on page load (and AppRepository deduplicates normalized URLs).
        if (!_state.value.isCarConnected || !titleHint.isNullOrBlank()) {
            repository.recordWebHistory(
                title = titleHint ?: cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/'),
                url = cleanUrl,
                desktopMode = desktopMode
            )
        }
        val safeResume = resumePositionSeconds.coerceAtLeast(0L)
        _state.update {
            it.copy(
                mode = CarDisplayMode.WEB,
                currentUrl = cleanUrl,
                currentTitle = titleHint ?: it.currentTitle,
                desktopMode = desktopMode,
                isWebFullscreen = false,
                pendingResumeUrl = if (safeResume > 0L) cleanUrl else null,
                pendingResumeSeconds = safeResume,
                errorMessage = null
            )
        }
        _commands.tryEmit(CarCommand.OpenUrl(cleanUrl, desktopMode, safeResume))
    }

    fun consumePendingResumeSeconds(loadedUrl: String): Long {
        val current = _state.value
        val targetSec = current.pendingResumeSeconds
        val targetUrl = current.pendingResumeUrl
        if (targetSec <= 0L || targetUrl.isNullOrBlank()) return 0L
        val targetHost = com.j5play.m3u.web.WebAdBlocker.extractHost(targetUrl)
        val loadedHost = com.j5play.m3u.web.WebAdBlocker.extractHost(loadedUrl)
        val sameSite = targetHost != null && loadedHost != null &&
            com.j5play.m3u.web.WebAdBlocker.extractRegistrableDomain(targetHost) ==
            com.j5play.m3u.web.WebAdBlocker.extractRegistrableDomain(loadedHost)
        if (!sameSite) return 0L
        _state.update { it.copy(pendingResumeUrl = null, pendingResumeSeconds = 0L) }
        return targetSec
    }

    fun playChannel(channel: M3uChannel) {
        repository.updateSettings {
            it.copy(
                lastMode = CarDisplayMode.M3U_PLAYER,
                lastChannelId = channel.id
            )
        }
        repository.recordRecentChannel(channel.id)
        _state.update {
            it.copy(
                mode = CarDisplayMode.M3U_PLAYER,
                currentChannel = channel,
                currentTitle = channel.name,
                errorMessage = null
            )
        }
        _commands.tryEmit(CarCommand.PlayChannel(channel))
    }

    fun clearCurrentChannelIfPlaylistDeleted(playlistId: String) {
        if (_state.value.currentChannel?.playlistId == playlistId) {
            _state.update { it.copy(currentChannel = null) }
            repository.updateSettings { settings ->
                if (settings.lastChannelId != null && repository.getChannelById(settings.lastChannelId) == null) {
                    settings.copy(lastChannelId = null)
                } else {
                    settings
                }
            }
        }
    }

    fun playNextChannel() {
        val next = repository.getNextChannel(_state.value.currentChannel?.id) ?: return
        playChannel(next)
    }

    fun playPreviousChannel() {
        val prev = repository.getPreviousChannel(_state.value.currentChannel?.id) ?: return
        playChannel(prev)
    }

    fun togglePlayPause() {
        _commands.tryEmit(CarCommand.TogglePlayPause)
    }

    fun pauseAllPlayback() {
        _state.update { it.copy(isPlaying = false) }
        _commands.tryEmit(CarCommand.PauseAllPlayback)
    }

    fun seekWebVideo(deltaSeconds: Int) {
        _commands.tryEmit(CarCommand.SeekWebVideo(deltaSeconds))
    }

    fun openSecondaryUrl(url: String, desktopMode: Boolean = false, titleHint: String? = null) {
        val cleanUrl = M3uNetworkFetcher.normalizeUrl(url)
        repository.updateSettings { it.copy(secondaryWebUrl = cleanUrl) }
        _commands.tryEmit(CarCommand.OpenSecondaryUrl(cleanUrl, desktopMode, titleHint))
    }

    fun webBack() {
        _commands.tryEmit(CarCommand.WebBack)
    }

    fun webForward() {
        _commands.tryEmit(CarCommand.WebForward)
    }

    fun webReload() {
        _commands.tryEmit(CarCommand.WebReload)
    }

    fun webHome() {
        val home = repository.settings.value.homeUrl
        openUrl(home, repository.settings.value.defaultDesktopMode)
    }

    fun toggleWebFullscreen() {
        _commands.tryEmit(CarCommand.ToggleWebFullscreen)
    }

    fun syncWebPreferences(
        adBlockEnabled: Boolean,
        autoFullscreenVideo: Boolean,
        blockPopups: Boolean = repository.settings.value.blockPopups,
        redirectShieldEnabled: Boolean = repository.settings.value.redirectShieldEnabled
    ) {
        _commands.tryEmit(
            CarCommand.UpdateWebPreferences(
                adBlockEnabled = adBlockEnabled,
                autoFullscreenVideo = autoFullscreenVideo,
                blockPopups = blockPopups,
                redirectShieldEnabled = redirectShieldEnabled
            )
        )
    }

    fun recordBlockedAd() {
        _state.update { it.copy(blockedAdsCount = it.blockedAdsCount + 1) }
    }

    fun recordBlockedRedirect() {
        _state.update { it.copy(blockedRedirectsCount = it.blockedRedirectsCount + 1) }
    }

    fun setZoom(zoomPercent: Int) {
        val clamped = zoomPercent.coerceIn(75, 200)
        repository.updateSettings { it.copy(webZoomPercent = clamped) }
        _state.update { it.copy(webZoomPercent = clamped) }
        _commands.tryEmit(CarCommand.SetZoom(clamped))
    }

    fun adjustZoom(delta: Int) {
        setZoom(_state.value.webZoomPercent + delta)
    }

    fun cycleAspectMode() {
        val nextAspect = _state.value.aspectMode.next()
        repository.updateSettings { it.copy(aspectMode = nextAspect) }
        _state.update { it.copy(aspectMode = nextAspect) }
        _commands.tryEmit(CarCommand.SetAspectMode(nextAspect))
    }

    fun clearWebCache() {
        _commands.tryEmit(CarCommand.ClearWebCache)
    }

    fun switchToWeb() {
        val url = _state.value.currentUrl.ifBlank { repository.settings.value.homeUrl }
        repository.updateSettings {
            it.copy(
                lastMode = CarDisplayMode.WEB,
                lastUrl = url
            )
        }
        _state.update {
            it.copy(
                mode = CarDisplayMode.WEB,
                currentUrl = url,
                errorMessage = null
            )
        }
        _commands.tryEmit(CarCommand.ResumeWeb)
    }

    fun switchToM3uOrFirst() {
        val channel = _state.value.currentChannel
            ?: repository.getChannelById(repository.settings.value.lastChannelId)
            ?: repository.channels.value.firstOrNull()
        if (channel != null) {
            playChannel(channel)
        }
    }

    fun updateRuntimeState(transform: (CarRuntimeState) -> CarRuntimeState) {
        _state.update(transform)
    }
}
