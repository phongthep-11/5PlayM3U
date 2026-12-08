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

enum class SplitPaneRatio(
    val label: String,
    val topWeight: Float,
    val bottomWeight: Float
) {
    COMPACT_TOP("42:58", 0.42f, 0.58f),
    BALANCED("50:50", 0.50f, 0.50f),
    LARGE_TOP("60:40", 0.60f, 0.40f);

    fun next(): SplitPaneRatio = when (this) {
        COMPACT_TOP -> BALANCED
        BALANCED -> LARGE_TOP
        LARGE_TOP -> COMPACT_TOP
    }
}

object SplitLayoutMath {
    const val MIN_FRACTION = 0.25f
    const val MAX_FRACTION = 0.75f

    fun clampFraction(fraction: Float): Float {
        if (fraction.isNaN() || fraction.isInfinite()) return SplitPaneRatio.COMPACT_TOP.topWeight
        return fraction.coerceIn(MIN_FRACTION, MAX_FRACTION)
    }

    fun applyDragDelta(currentFraction: Float, deltaPx: Float, totalSizePx: Float): Float {
        if (totalSizePx <= 1f || deltaPx.isNaN() || deltaPx.isInfinite()) {
            return clampFraction(currentFraction)
        }
        return clampFraction(currentFraction + (deltaPx / totalSizePx))
    }

    fun formatRatioLabel(topFraction: Float): String {
        val topPct = (clampFraction(topFraction) * 100f).toInt()
        return "$topPct:${100 - topPct}"
    }
}

enum class SecondaryPaneMode(val label: String) {
    WEB2("เว็บ 2"),
    M3U_LIBRARY("ทีวี M3U"),
    APPS_HUB("ทางลัด")
}

enum class NightDimmerLevel(
    val label: String,
    val shortLabel: String,
    val overlayAlpha: Float
) {
    OFF("ปิด (สว่างปกติ)", "ปกติ", 0.0f),
    LOW("ลดแสง 25%", "25%", 0.25f),
    MEDIUM("ลดแสง 45%", "45%", 0.45f),
    DEEP("มืดพิเศษ 65%", "65%", 0.65f);

    fun next(): NightDimmerLevel = when (this) {
        OFF -> LOW
        LOW -> MEDIUM
        MEDIUM -> DEEP
        DEEP -> OFF
    }
}

enum class WebCinemaFitMode(
    val label: String,
    val cssObjectFit: String
) {
    FIT("พอดีจอ", "contain"),
    ZOOM("ตัดขอบดำ", "cover"),
    FILL("ยืดเต็ม", "fill");

    fun next(): WebCinemaFitMode = when (this) {
        FIT -> ZOOM
        ZOOM -> FILL
        FILL -> FIT
    }
}

enum class SleepTimerPreset(
    val minutes: Int,
    val label: String
) {
    OFF(0, "ปิด"),
    MIN_15(15, "15 นาที"),
    MIN_30(30, "30 นาที"),
    MIN_45(45, "45 นาที"),
    MIN_60(60, "60 นาที")
}

object CinemaTimeFormat {
    fun formatTimestamp(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    fun progressFraction(positionSeconds: Long, durationSeconds: Long): Float {
        if (durationSeconds <= 0L || positionSeconds <= 0L) return 0f
        return (positionSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
    }
}

data class ContinueWatchingItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val desktopMode: Boolean = false,
    val positionSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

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
    val redirectShieldEnabled: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val autoFullscreenVideo: Boolean = true,
    val autoReconnectStreams: Boolean = true,
    val lastMode: CarDisplayMode = CarDisplayMode.WEB,
    val lastUrl: String = "https://m.youtube.com",
    val lastChannelId: String? = null,
    val aspectMode: VideoAspectMode = VideoAspectMode.FIT,
    val splitScreenEnabled: Boolean = false,
    val splitPaneRatio: SplitPaneRatio = SplitPaneRatio.COMPACT_TOP,
    val splitTopFraction: Float = SplitPaneRatio.COMPACT_TOP.topWeight,
    val secondaryPaneMode: SecondaryPaneMode = SecondaryPaneMode.WEB2,
    val secondaryWebUrl: String = "https://www.google.com/maps",
    val nightDimmerLevel: NightDimmerLevel = NightDimmerLevel.OFF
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
    val blockedRedirectsCount: Int = 0,
    val aspectMode: VideoAspectMode = VideoAspectMode.FIT,
    val webZoomPercent: Int = 120,
    val canGoBack: Boolean = false,
    val pendingResumeUrl: String? = null,
    val pendingResumeSeconds: Long = 0L,
    val errorMessage: String? = null
)
