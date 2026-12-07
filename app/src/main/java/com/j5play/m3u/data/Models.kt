package com.j5play.m3u.data

import java.util.UUID

enum class CarDisplayMode {
    WEB,
    M3U_PLAYER
}

enum class VideoAspectMode(val labelTh: String) {
    FIT("พอดีจอ (Fit)"),
    ZOOM("เต็มจอ (Zoom)"),
    FILL("ยืดเต็มจอ (Fill)");

    fun next(): VideoAspectMode = when (this) {
        FIT -> ZOOM
        ZOOM -> FILL
        FILL -> FIT
    }
}

enum class CarUiScale(
    val label: String,
    val uiMultiplier: Float,
    val defaultWebZoom: Int
) {
    STANDARD("Standard", 1.0f, 105),
    LARGE("Large", 1.14f, 125),
    EXTRA_LARGE("Extra Large", 1.28f, 145)
}

data class LocalVideoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val uriString: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val category: String = "ทั่วไป",
    val desktopMode: Boolean = false
)

data class WebHistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val desktopMode: Boolean = false,
    val visitedAtMillis: Long = System.currentTimeMillis()
)

data class M3uPlaylistSource(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sourceUrl: String? = null,
    val localFileName: String? = null,
    val channelCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class M3uChannel(
    val id: String = UUID.randomUUID().toString(),
    val playlistId: String,
    val name: String,
    val url: String,
    val group: String = "ทั่วไป",
    val logoUrl: String? = null,
    val tvgId: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null
)

data class AppSettings(
    val homeUrl: String = "https://m.youtube.com",
    val webZoomPercent: Int = 120,
    val carUiScale: CarUiScale = CarUiScale.STANDARD,
    val defaultDesktopMode: Boolean = false,
    val blockPopups: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val autoFullscreenVideo: Boolean = true,
    val autoReconnectStreams: Boolean = true,
    val lastMode: CarDisplayMode = CarDisplayMode.WEB,
    val lastUrl: String = "https://m.youtube.com",
    val lastChannelId: String? = null,
    val aspectMode: VideoAspectMode = VideoAspectMode.FIT
)

data class CarRuntimeState(
    val isCarConnected: Boolean = false,
    val surfaceInfo: String = "ยังไม่เชื่อมต่อจอรถ",
    val mode: CarDisplayMode = CarDisplayMode.WEB,
    val currentUrl: String = "https://m.youtube.com",
    val currentTitle: String = "YouTube",
    val desktopMode: Boolean = false,
    val currentChannel: M3uChannel? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val isWebFullscreen: Boolean = false,
    val blockedAdsCount: Int = 0,
    val aspectMode: VideoAspectMode = VideoAspectMode.FIT,
    val webZoomPercent: Int = 120,
    val canGoBack: Boolean = false,
    val errorMessage: String? = null
)
