package com.j5play.m3u.ui

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.j5play.m3u.data.AppSettings
import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.data.CarRuntimeState
import com.j5play.m3u.data.CinemaTimeFormat
import com.j5play.m3u.data.ContinueWatchingItem
import com.j5play.m3u.data.LocalVideoItem
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.NightDimmerLevel
import com.j5play.m3u.data.SecondaryPaneMode
import com.j5play.m3u.data.SleepTimerPreset
import com.j5play.m3u.data.SplitLayoutMath
import com.j5play.m3u.data.VideoAspectMode
import com.j5play.m3u.data.WebCinemaFitMode
import com.j5play.m3u.data.WebHistoryItem
import com.j5play.m3u.player.CarCommand
import com.j5play.m3u.player.StreamReconnectPolicy
import com.j5play.m3u.ui.components.ChannelLogoAvatar
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvIndigo
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvSurfaceHigh
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.ui.theme.LocalJ5Palette
import com.j5play.m3u.voice.VoiceAction
import com.j5play.m3u.voice.VoiceCommandParser
import com.j5play.m3u.web.WebAdBlocker
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class CarHubTab(val title: String) {
    SERVICES("Services"),
    VIDEO_LIBRARY("Video Library"),
    BROWSER("Browser"),
    EV_DASHBOARD("EV")
}

private data class StreamingServiceTile(
    val id: String,
    val title: String,
    val url: String,
    val cardColor: Color,
    val badgeColor: Color,
    val icon: ImageVector,
    val desktopByDefault: Boolean = false
)

private val featuredServiceTiles = listOf(
    StreamingServiceTile(
        id = "svc-youtube",
        title = "YouTube",
        url = "https://m.youtube.com",
        cardColor = Color(0xFF281317),
        badgeColor = Color(0xFFFF0033),
        icon = Icons.Rounded.PlayArrow
    ),
    StreamingServiceTile(
        id = "svc-viu",
        title = "Viu",
        url = "https://www.viu.com",
        cardColor = Color(0xFF2B220E),
        badgeColor = Color(0xFFFBBF24),
        icon = Icons.Rounded.Movie
    ),
    StreamingServiceTile(
        id = "svc-iqiyi",
        title = "iQIYI",
        url = "https://www.iq.com",
        cardColor = Color(0xFF0E2918),
        badgeColor = Color(0xFF00CC36),
        icon = Icons.Rounded.Movie
    ),
    StreamingServiceTile(
        id = "svc-wetv",
        title = "WeTV",
        url = "https://wetv.vip",
        cardColor = Color(0xFF102338),
        badgeColor = Color(0xFF38BDF8),
        icon = Icons.Rounded.Movie
    ),
    StreamingServiceTile(
        id = "svc-bilibili",
        title = "Bilibili",
        url = "https://www.bilibili.tv",
        cardColor = Color(0xFF2B1422),
        badgeColor = Color(0xFFFB7299),
        icon = Icons.Rounded.Movie
    ),
    StreamingServiceTile(
        id = "svc-trueid",
        title = "TrueID",
        url = "https://movie.trueid.net",
        cardColor = Color(0xFF2C1317),
        badgeColor = Color(0xFFEF4444),
        icon = Icons.Rounded.Movie
    ),
    StreamingServiceTile(
        id = "svc-plex",
        title = "Plex",
        url = "https://app.plex.tv",
        cardColor = Color(0xFF292110),
        badgeColor = Color(0xFFE5A00D),
        icon = Icons.Rounded.Movie,
        desktopByDefault = true
    ),
    StreamingServiceTile(
        id = "svc-maps",
        title = "Google Maps",
        url = "https://www.google.com/maps",
        cardColor = Color(0xFF0E261B),
        badgeColor = Color(0xFF34A853),
        icon = Icons.Rounded.Map
    ),
    StreamingServiceTile(
        id = "svc-spotify",
        title = "Spotify",
        url = "https://open.spotify.com",
        cardColor = Color(0xFF10281B),
        badgeColor = Color(0xFF1ED760),
        icon = Icons.Rounded.MusicNote,
        desktopByDefault = true
    ),
    StreamingServiceTile(
        id = "svc-ytmusic",
        title = "YT Music",
        url = "https://music.youtube.com",
        cardColor = Color(0xFF28151D),
        badgeColor = Color(0xFFFF2E55),
        icon = Icons.Rounded.MusicNote
    ),
    StreamingServiceTile(
        id = "svc-tiktok",
        title = "TikTok",
        url = "https://www.tiktok.com",
        cardColor = Color(0xFF221426),
        badgeColor = Color(0xFF25F4EE),
        icon = Icons.Rounded.MusicNote
    ),
    StreamingServiceTile(
        id = "svc-thaipbs",
        title = "Thai PBS",
        url = "https://www.thaipbs.or.th/live",
        cardColor = Color(0xFF291A10),
        badgeColor = Color(0xFFF97316),
        icon = Icons.Rounded.LiveTv
    ),
    StreamingServiceTile(
        id = "svc-ch3",
        title = "3Plus Live",
        url = "https://ch3plus.com/live",
        cardColor = Color(0xFF102234),
        badgeColor = Color(0xFF38BDF8),
        icon = Icons.Rounded.LiveTv
    ),
    StreamingServiceTile(
        id = "svc-twitch",
        title = "Twitch",
        url = "https://m.twitch.tv",
        cardColor = Color(0xFF1D1432),
        badgeColor = Color(0xFF9146FF),
        icon = Icons.Rounded.LiveTv
    ),
    StreamingServiceTile(
        id = "svc-google",
        title = "Google",
        url = "https://www.google.com",
        cardColor = Color(0xFF132033),
        badgeColor = Color(0xFF60A5FA),
        icon = Icons.Rounded.Search
    )
)

private data class PrimaryPaneProps(
    val modifier: Modifier,
    val activeTab: CarHubTab,
    val carState: CarRuntimeState,
    val settings: AppSettings,
    val bookmarks: List<BookmarkItem>,
    val webHistory: List<WebHistoryItem>,
    val continueWatching: List<ContinueWatchingItem>,
    val channels: List<M3uChannel>,
    val favoriteChannelIds: Set<String>,
    val recentChannelIds: List<String>,
    val localVideos: List<LocalVideoItem>,
    val immersiveFullscreen: Boolean,
    val primaryWebMuted: Boolean,
    val m3uMuted: Boolean,
    val allowedRedirectHost: String?,
    val blockedRedirectUrl: String?,
    val onToggleM3uMute: () -> Unit,
    val onSelectTab: (CarHubTab) -> Unit,
    val onWebViewReady: (WebView) -> Unit,
    val onFullscreenExitHookChanged: ((() -> Unit)?) -> Unit,
    val onEnterFullscreen: () -> Unit,
    val onOpenEvChargers: () -> Unit,
    val onOpenPassengerCast: () -> Unit,
    val onStartVoiceCommand: () -> Unit,
    val passengerCastRunning: Boolean,
    val onOpenAddBookmark: () -> Unit,
    val onBlockedRedirect: (String) -> Unit,
    val onAllowBlockedRedirect: (String) -> Unit,
    val onDismissBlockedRedirect: () -> Unit,
    val onResumeContinueWatching: (ContinueWatchingItem) -> Unit,
    val onDeleteContinueWatching: (String) -> Unit,
    val onRequestLocationPermission: ((Boolean) -> Unit) -> Unit
)

private data class SecondaryPaneProps(
    val modifier: Modifier,
    val isLandscapeSplit: Boolean,
    val secondaryMode: SecondaryPaneMode,
    val ratioLabel: String,
    val secondaryUrl: String,
    val secondaryTitle: String,
    val secondaryDesktopMode: Boolean,
    val secondaryMuted: Boolean,
    val secondaryCanGoBack: Boolean,
    val secondaryIsLoading: Boolean,
    val secondaryErrorMessage: String?,
    val carState: CarRuntimeState,
    val settings: AppSettings,
    val bookmarks: List<BookmarkItem>,
    val channels: List<M3uChannel>,
    val favoriteChannelIds: Set<String>,
    val recentChannelIds: List<String>,
    val localVideos: List<LocalVideoItem>,
    val primaryShowsVideoLibrary: Boolean,
    val m3uMuted: Boolean,
    val onToggleM3uMute: () -> Unit,
    val onSelectMode: (SecondaryPaneMode) -> Unit,
    val onCycleRatio: () -> Unit,
    val onSwapPanes: () -> Unit,
    val onCloseSplit: () -> Unit,
    val onWebViewReady: (WebView) -> Unit,
    val onWebStateChanged: (String, String, Boolean, Boolean, String?) -> Unit,
    val onOpenUrlInSecondary: (String, Boolean, String?) -> Unit,
    val onWebBack: () -> Unit,
    val onWebForward: () -> Unit,
    val onWebReload: () -> Unit,
    val onToggleSecondaryMute: () -> Unit,
    val onToggleDesktop: () -> Unit,
    val onTapAddressBar: () -> Unit,
    val onSendCurrentToPrimary: () -> Unit,
    val onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    val onPlayChannelInSecondary: (M3uChannel) -> Unit,
    val onEnterFullscreen: () -> Unit
)

/**
 * Car Browser & Video Library UI with Dual Split View (ideal for portrait EV screens like JAECOO 5 EV):
 * - 3-tab top pill bar: Services | Video Library | Browser + Split View, Search, Fullscreen & Settings
 * - Dual Split View: Top YouTube/M3U + Bottom independent Web 2 (Maps/YouTube/News) or M3U/Apps Hub
 * - Persistent WebViews with View.GONE hiding, audio isolation, Widevine L3, and lifecycle pause
 * - Car UI Scale (Standard / Large / Extra Large)
 */
@Composable
fun CarTheaterScreen(
    viewModel: MainViewModel,
    initialTab: CarHubTab = CarHubTab.SERVICES,
    onPickM3uFile: () -> Unit = {},
    onPickLocalVideo: () -> Unit = {},
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit = { it(false) },
    onRequestAudioPermission: ((Boolean) -> Unit) -> Unit = { it(false) },
    onLaunchSystemVoiceFallback: ((List<String>) -> Unit) -> Unit = {},
    onOpenSettingsUi: () -> Unit
) {
    val carState by viewModel.carState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val evProfile by viewModel.evProfile.collectAsState()
    val openEvTabSignal by viewModel.openEvTabSignal.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val webHistory by viewModel.webHistory.collectAsState()
    val continueWatching by viewModel.continueWatching.collectAsState()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsState()
    val passengerCastState by viewModel.passengerCastState.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val favoriteChannelIds by viewModel.favoriteChannelIds.collectAsState()
    val recentChannelIds by viewModel.recentChannelIds.collectAsState()
    val localVideos by viewModel.localVideos.collectAsState()

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var immersiveFullscreen by remember { mutableStateOf(false) }
    var showCinemaControls by remember { mutableStateOf(false) }
    var webCinemaRate by remember { mutableFloatStateOf(1.0f) }
    var webCinemaFit by remember { mutableStateOf(WebCinemaFitMode.FIT) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showPassengerCastDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showSecondarySearchDialog by remember { mutableStateOf(false) }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var showSafetyBanner by remember { mutableStateOf(true) }
    var blockedRedirectUrl by remember { mutableStateOf<String?>(null) }
    var allowedRedirectHost by remember { mutableStateOf<String?>(null) }
    var carToastMessage by remember { mutableStateOf<String?>(null) }

    val splitEnabled = settings.splitScreenEnabled
    val secondaryMode = settings.secondaryPaneMode
    val nightDimmer = settings.nightDimmerLevel
    var splitSwapped by remember { mutableStateOf(false) }
    var primaryWebMuted by remember { mutableStateOf(false) }
    var secondaryWebMuted by remember { mutableStateOf(false) }
    var m3uMuted by remember { mutableStateOf(false) }
    var liveTopFraction by remember(settings.splitTopFraction) {
        mutableFloatStateOf(SplitLayoutMath.clampFraction(settings.splitTopFraction))
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var exitHtml5FullscreenCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    var secondaryWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var secondaryUrl by remember { mutableStateOf(settings.secondaryWebUrl) }
    var secondaryTitle by remember {
        mutableStateOf(
            settings.secondaryWebUrl
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .ifBlank { "เว็บที่ 2" }
        )
    }
    var secondaryDesktopMode by remember { mutableStateOf(false) }
    var secondaryCanGoBack by remember { mutableStateOf(false) }
    var secondaryIsLoading by remember { mutableStateOf(false) }
    var secondaryErrorMessage by remember { mutableStateOf<String?>(null) }

    val splitEnabledState = rememberUpdatedState(splitEnabled)
    val secondaryModeState = rememberUpdatedState(secondaryMode)

    fun openUrlInSecondary(rawInput: String, desktop: Boolean = secondaryDesktopMode, titleHint: String? = null) {
        val resolved = WebAdBlocker.resolveUrlOrYouTubeSearch(rawInput)
        secondaryUrl = resolved
        secondaryDesktopMode = desktop
        secondaryErrorMessage = null
        if (!titleHint.isNullOrBlank()) {
            secondaryTitle = titleHint
        }
        viewModel.updateSecondaryWebUrl(resolved)
        viewModel.updateSecondaryPaneMode(SecondaryPaneMode.WEB2)
        secondaryWebViewRef?.apply {
            onResume()
            this.settings.userAgentString = if (desktop) SECONDARY_DESKTOP_UA else SECONDARY_MOBILE_UA
            loadUrl(resolved)
        }
    }

    val openEvChargersInSplitAction: () -> Unit = {
        openUrlInSecondary(EV_CHARGER_MAPS_URL, false, "สถานีชาร์จ EV ใกล้ฉัน")
        if (!splitEnabled) {
            viewModel.updateSplitScreenEnabled(true)
        }
    }

    LaunchedEffect(openEvTabSignal) {
        if (openEvTabSignal > 0) {
            immersiveFullscreen = false
            activeTab = CarHubTab.EV_DASHBOARD
        }
    }

    LaunchedEffect(Unit) {
        delay(5_000L)
        showSafetyBanner = false
    }

    LaunchedEffect(blockedRedirectUrl) {
        if (blockedRedirectUrl != null) {
            delay(7_000L)
            blockedRedirectUrl = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            carToastMessage = msg
        }
    }

    LaunchedEffect(carToastMessage) {
        if (carToastMessage != null) {
            delay(3_200L)
            carToastMessage = null
        }
    }

    val cycleWebCinemaSpeed: () -> Unit = {
        val nextRate = when {
            webCinemaRate < 1.0f -> 1.0f
            webCinemaRate < 1.25f -> 1.25f
            webCinemaRate < 1.5f -> 1.5f
            webCinemaRate < 2.0f -> 2.0f
            else -> 0.75f
        }
        webCinemaRate = nextRate
        webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSetPlaybackRateJs(nextRate), null)
        carToastMessage = "ความเร็ววิดีโอ ${formatSpeedLabel(nextRate)}"
    }

    val cycleWebCinemaFit: () -> Unit = {
        val nextFit = webCinemaFit.next()
        webCinemaFit = nextFit
        webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSetFitModeJs(nextFit.cssObjectFit), null)
        carToastMessage = "สัดส่วนภาพ: ${nextFit.label}"
    }

    val saveCurrentContinueWatching: () -> Unit = {
        val wv = webViewRef
        val urlSnapshot = wv?.url?.takeIf {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        } ?: carState.currentUrl
        val titleSnapshot = wv?.title?.takeIf { it.isNotBlank() } ?: carState.currentTitle
        if (wv != null) {
            wv.evaluateJavascript(WebAdBlocker.capturePlaybackProgressJs()) { raw ->
                val (pos, dur) = WebAdBlocker.parseCapturedProgress(raw)
                viewModel.saveContinueWatching(
                    title = titleSnapshot,
                    url = urlSnapshot,
                    desktopMode = carState.desktopMode,
                    positionSeconds = pos,
                    durationSeconds = dur
                )
            }
        } else {
            viewModel.saveContinueWatching(
                title = titleSnapshot,
                url = urlSnapshot,
                desktopMode = carState.desktopMode,
                positionSeconds = 0L,
                durationSeconds = 0L
            )
        }
    }

    val voiceController = rememberVoiceAssistantController(
        onRequestAudioPermission = onRequestAudioPermission,
        onLaunchSystemVoiceFallback = onLaunchSystemVoiceFallback,
        onHypothesesReady = { hypotheses ->
            val parsed = VoiceCommandParser.parseBest(
                hypotheses = hypotheses,
                channels = channels,
                bookmarks = bookmarks
            ) ?: return@rememberVoiceAssistantController
            val (_, action) = parsed
            carToastMessage = "🎙️ ${VoiceCommandParser.describeAction(action)}"
            when (action) {
                is VoiceAction.OpenUrl -> {
                    viewModel.sendUrlToCar(action.url, action.desktopMode || settings.defaultDesktopMode, action.title)
                    activeTab = CarHubTab.BROWSER
                }
                is VoiceAction.SearchYouTube -> {
                    viewModel.searchYouTubeOnCar(action.query)
                    activeTab = CarHubTab.BROWSER
                }
                is VoiceAction.PlayChannel -> {
                    viewModel.playChannelOnCar(action.channel)
                    activeTab = CarHubTab.VIDEO_LIBRARY
                }
                VoiceAction.OpenVideoLibrary -> {
                    activeTab = CarHubTab.VIDEO_LIBRARY
                }
                VoiceAction.OpenServicesHub -> {
                    immersiveFullscreen = false
                    activeTab = CarHubTab.SERVICES
                }
                VoiceAction.OpenEvDashboard -> {
                    immersiveFullscreen = false
                    activeTab = CarHubTab.EV_DASHBOARD
                }
                VoiceAction.OpenEvTripPlanner -> {
                    immersiveFullscreen = false
                    activeTab = CarHubTab.EV_DASHBOARD
                    viewModel.requestEvDashboardPage(5)
                }
                VoiceAction.OpenEvChargers -> {
                    openEvChargersInSplitAction()
                }
                VoiceAction.NextChannel -> {
                    viewModel.carBridge.playNextChannel()
                }
                VoiceAction.PreviousChannel -> {
                    viewModel.carBridge.playPreviousChannel()
                }
                VoiceAction.PausePlayback -> {
                    viewModel.carBridge.pauseAllPlayback()
                }
                VoiceAction.ResumePlayback -> {
                    if (activeTab == CarHubTab.VIDEO_LIBRARY || carState.mode == CarDisplayMode.M3U_PLAYER) {
                        if (!carState.isPlaying) viewModel.carBridge.togglePlayPause()
                    } else {
                        webViewRef?.evaluateJavascript(
                            "(function(){ var v=document.querySelector('video,audio'); if(v && v.paused) v.play(); })();",
                            null
                        )
                    }
                }
                is VoiceAction.SeekRelative -> {
                    webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSeekJs(action.deltaSeconds), null)
                }
                is VoiceAction.SetFullscreen -> {
                    if (action.enabled) {
                        if (activeTab == CarHubTab.BROWSER) {
                            viewModel.carBridge.toggleWebFullscreen()
                        }
                        immersiveFullscreen = true
                    } else {
                        exitHtml5FullscreenCallback?.invoke()
                        if (activeTab == CarHubTab.BROWSER && carState.isWebFullscreen) {
                            webViewRef?.evaluateJavascript(
                                "window.__j5ExitImmersiveFullscreen && window.__j5ExitImmersiveFullscreen();",
                                null
                            )
                        }
                        immersiveFullscreen = false
                    }
                }
                is VoiceAction.SetMute -> {
                    if (activeTab == CarHubTab.VIDEO_LIBRARY) {
                        m3uMuted = action.muted
                    } else {
                        primaryWebMuted = action.muted
                    }
                }
                is VoiceAction.SetSplitScreen -> {
                    viewModel.updateSplitScreenEnabled(action.enabled)
                }
                is VoiceAction.SetNightDimmer -> {
                    if (action.enabled) {
                        if (nightDimmer == NightDimmerLevel.OFF) {
                            viewModel.updateNightDimmerLevel(NightDimmerLevel.MEDIUM)
                        } else {
                            viewModel.cycleNightDimmerLevel()
                        }
                    } else {
                        viewModel.updateNightDimmerLevel(NightDimmerLevel.OFF)
                    }
                }
                is VoiceAction.SetSleepTimer -> {
                    viewModel.setSleepTimerMinutes(action.minutes)
                }
                VoiceAction.SaveContinueWatching -> {
                    saveCurrentContinueWatching()
                }
                VoiceAction.Reload -> {
                    viewModel.carBridge.webReload()
                }
            }
        }
    )

    // Automatically switch to Browser or Video Library when an external command arrives
    LaunchedEffect(Unit) {
        viewModel.carBridge.commands.collect { cmd ->
            when (cmd) {
                is CarCommand.OpenUrl, CarCommand.ResumeWeb -> activeTab = CarHubTab.BROWSER
                is CarCommand.OpenSecondaryUrl -> {
                    openUrlInSecondary(cmd.url, cmd.desktopMode, cmd.titleHint)
                }
                is CarCommand.PlayChannel -> {
                    val playingInSecondaryPane = splitEnabledState.value &&
                        secondaryModeState.value == SecondaryPaneMode.M3U_LIBRARY
                    if (!playingInSecondaryPane) {
                        activeTab = CarHubTab.VIDEO_LIBRARY
                    }
                }
                else -> Unit
            }
        }
    }

    // Pause Primary WebView HTML5 media cleanly ONLY when Primary WebView is hidden while M3U plays
    val isPrimaryM3uActive = activeTab == CarHubTab.VIDEO_LIBRARY &&
        carState.mode == CarDisplayMode.M3U_PLAYER &&
        carState.currentChannel != null

    LaunchedEffect(isPrimaryM3uActive, activeTab, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isPrimaryM3uActive) {
            wv.evaluateJavascript(
                "(function(){ document.querySelectorAll('video,audio').forEach(function(m){ try{ m.pause(); }catch(e){} }); })();",
                null
            )
            wv.onPause()
        } else if (activeTab == CarHubTab.BROWSER) {
            wv.onResume()
        }
    }

    DisposableEffect(Unit) {
        viewModel.carBridge.updateRuntimeState {
            it.copy(
                isCarConnected = true,
                surfaceInfo = "Car Browser (${settings.carUiScale.label})"
            )
        }
        onDispose {
            viewModel.carBridge.updateRuntimeState {
                it.copy(
                    isCarConnected = false,
                    surfaceInfo = "ออกจากโหมด Car Browser"
                )
            }
        }
    }

    BackHandler(
        enabled = voiceController.isOverlayVisible ||
            exitHtml5FullscreenCallback != null ||
            immersiveFullscreen ||
            (activeTab == CarHubTab.BROWSER && (carState.isWebFullscreen || carState.canGoBack)) ||
            (splitEnabled && secondaryMode == SecondaryPaneMode.WEB2 && secondaryCanGoBack) ||
            activeTab != CarHubTab.SERVICES
    ) {
        when {
            voiceController.isOverlayVisible -> voiceController.dismiss()
            exitHtml5FullscreenCallback != null -> exitHtml5FullscreenCallback?.invoke()
            immersiveFullscreen -> {
                if (activeTab == CarHubTab.BROWSER && carState.isWebFullscreen) {
                    webViewRef?.evaluateJavascript(
                        "window.__j5ExitImmersiveFullscreen && window.__j5ExitImmersiveFullscreen();",
                        null
                    )
                }
                immersiveFullscreen = false
            }
            activeTab == CarHubTab.BROWSER && (carState.isWebFullscreen || webViewRef?.canGoBack() == true) -> {
                viewModel.carBridge.webBack()
            }
            splitEnabled && secondaryMode == SecondaryPaneMode.WEB2 && secondaryWebViewRef?.canGoBack() == true -> {
                secondaryWebViewRef?.goBack()
            }
            activeTab != CarHubTab.SERVICES -> activeTab = CarHubTab.SERVICES
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, settings.carUiScale) {
        Density(
            density = baseDensity.density * settings.carUiScale.uiMultiplier,
            fontScale = baseDensity.fontScale
        )
    }

    if (showSearchDialog) {
        QuickSearchOrUrlDialog(
            initialText = "",
            title = "ค้นหา YouTube หรือเปิดเว็บไซต์",
            onDismiss = { showSearchDialog = false },
            onSubmit = { queryOrUrl ->
                showSearchDialog = false
                viewModel.sendUrlToCar(queryOrUrl, carState.desktopMode)
                activeTab = CarHubTab.BROWSER
            }
        )
    }

    if (showSecondarySearchDialog) {
        QuickSearchOrUrlDialog(
            initialText = "",
            title = "ค้นหา YouTube หรือเปิดเว็บ (จอที่ 2)",
            onDismiss = { showSecondarySearchDialog = false },
            onSubmit = { queryOrUrl ->
                showSecondarySearchDialog = false
                openUrlInSecondary(queryOrUrl, secondaryDesktopMode)
            }
        )
    }

    if (showAddBookmarkDialog) {
        CarAddBookmarkDialog(
            onDismiss = { showAddBookmarkDialog = false },
            onConfirm = { title, url, desktop ->
                showAddBookmarkDialog = false
                viewModel.addBookmark(title = title, url = url, category = "เว็บ", desktopMode = desktop)
            }
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            remainingSeconds = sleepTimerRemainingSec,
            onSelectMinutes = { minutes ->
                viewModel.setSleepTimerMinutes(minutes)
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    if (showPassengerCastDialog) {
        PassengerCastDialog(
            state = passengerCastState,
            onStart = { viewModel.startPassengerCast() },
            onRefreshNetwork = { viewModel.refreshPassengerCastNetwork() },
            onSelectIp = { viewModel.selectPassengerCastIp(it) },
            onRegeneratePin = { viewModel.regeneratePassengerCastPin() },
            onStop = { viewModel.stopPassengerCast() },
            onDismiss = { showPassengerCastDialog = false }
        )
    }

    // Preserve both live WebViews and ExoPlayer seamlessly across Split View toggles and Top/Bottom swaps
    val primaryPaneSlot = remember(viewModel, onPickM3uFile, onPickLocalVideo) {
        movableContentOf<PrimaryPaneProps> { p ->
            Box(modifier = p.modifier) {
                TheaterWebBrowser(
                    isVisible = p.activeTab == CarHubTab.BROWSER,
                    initialUrl = p.carState.currentUrl.ifBlank { p.settings.homeUrl },
                    desktopMode = p.carState.desktopMode,
                    isMuted = p.primaryWebMuted,
                    zoomPercent = p.carState.webZoomPercent,
                    adBlockEnabled = p.settings.adBlockEnabled,
                    autoFullscreenVideo = p.settings.autoFullscreenVideo,
                    blockPopups = p.settings.blockPopups,
                    redirectShieldEnabled = p.settings.redirectShieldEnabled,
                    explicitlyAllowedHost = p.allowedRedirectHost,
                    viewModel = viewModel,
                    onRequestLocationPermission = p.onRequestLocationPermission,
                    onBlockedRedirect = p.onBlockedRedirect,
                    onWebViewReady = p.onWebViewReady,
                    onFullscreenExitHookChanged = p.onFullscreenExitHookChanged
                )

                if (p.activeTab == CarHubTab.SERVICES) {
                    ServicesHubPanel(
                        bookmarks = p.bookmarks,
                        webHistory = p.webHistory,
                        continueWatching = p.continueWatching,
                        channels = p.channels,
                        favoriteChannelIds = p.favoriteChannelIds,
                        recentChannelIds = p.recentChannelIds,
                        currentWebTitle = p.carState.currentTitle,
                        currentWebUrl = p.carState.currentUrl,
                        localVideoCount = p.localVideos.size,
                        defaultDesktopMode = p.settings.defaultDesktopMode,
                        onOpenServiceUrl = { url, title, desktop ->
                            viewModel.sendUrlToCar(url, desktop, title)
                            p.onSelectTab(CarHubTab.BROWSER)
                        },
                        onResumeContinueWatching = { item ->
                            p.onResumeContinueWatching(item)
                            p.onSelectTab(CarHubTab.BROWSER)
                        },
                        onDeleteContinueWatching = p.onDeleteContinueWatching,
                        onResumeBrowser = {
                            if (p.carState.mode != CarDisplayMode.WEB) {
                                viewModel.carBridge.switchToWeb()
                            }
                            p.onSelectTab(CarHubTab.BROWSER)
                        },
                        onOpenVideoLibrary = {
                            p.onSelectTab(CarHubTab.VIDEO_LIBRARY)
                        },
                        onOpenEvChargers = p.onOpenEvChargers,
                        onOpenPassengerCast = p.onOpenPassengerCast,
                        passengerCastRunning = p.passengerCastRunning,
                        onAddCustomWebsite = p.onOpenAddBookmark,
                        onPlayQuickChannel = { ch ->
                            viewModel.playChannelOnCar(ch)
                            p.onSelectTab(CarHubTab.VIDEO_LIBRARY)
                        }
                    )
                }

                if (p.activeTab == CarHubTab.VIDEO_LIBRARY) {
                    VideoLibraryPanel(
                        channels = p.channels,
                        favoriteChannelIds = p.favoriteChannelIds,
                        recentChannelIds = p.recentChannelIds,
                        localVideos = p.localVideos,
                        activeChannel = p.carState.currentChannel.takeIf { p.carState.mode == CarDisplayMode.M3U_PLAYER },
                        isPlaying = p.carState.isPlaying,
                        isMuted = p.m3uMuted,
                        aspectMode = p.carState.aspectMode,
                        errorMessage = p.carState.errorMessage,
                        autoReconnectStreams = p.settings.autoReconnectStreams,
                        immersiveFullscreen = p.immersiveFullscreen,
                        viewModel = viewModel,
                        onToggleMute = p.onToggleM3uMute,
                        onPickLocalVideo = onPickLocalVideo,
                        onPickM3uFile = onPickM3uFile,
                        onPlayChannel = { viewModel.playChannelOnCar(it) },
                        onToggleFavorite = { viewModel.toggleFavoriteChannel(it) },
                        onPlayLocalVideo = { viewModel.playLocalVideo(it) },
                        onDeleteLocalVideo = { viewModel.deleteLocalVideo(it) },
                        onEnterFullscreen = p.onEnterFullscreen
                    )
                }

                if (p.activeTab == CarHubTab.EV_DASHBOARD) {
                    EvDashboardScreen(
                        viewModel = viewModel,
                        onRequestLocationPermission = p.onRequestLocationPermission,
                        onOpenEvChargersMap = p.onOpenEvChargers,
                        onOpenQuickUrl = { url, title, desktop ->
                            viewModel.sendUrlToCar(url, desktop || p.settings.defaultDesktopMode, title)
                            p.onSelectTab(CarHubTab.BROWSER)
                        },
                        onOpenM3uLibrary = { p.onSelectTab(CarHubTab.VIDEO_LIBRARY) },
                        onStartVoiceCommand = p.onStartVoiceCommand,
                        onOpenPassengerCast = p.onOpenPassengerCast
                    )
                }

                if (p.activeTab == CarHubTab.BROWSER && !p.blockedRedirectUrl.isNullOrBlank()) {
                    val blockedUrl = p.blockedRedirectUrl
                    val blockedHost = WebAdBlocker.extractHost(blockedUrl) ?: blockedUrl
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(14.dp),
                        color = Color(0xF2152238),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = null,
                                tint = EvEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "กันเด้งออก: $blockedHost",
                                modifier = Modifier.weight(1f, fill = false),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = { p.onAllowBlockedRedirect(blockedUrl) }) {
                                Text("เปิดลิงก์นี้", color = EvCyan, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = p.onDismissBlockedRedirect,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "ปิด",
                                    tint = EvTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else if (p.activeTab == CarHubTab.BROWSER && !p.carState.errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(14.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = p.carState.errorMessage.orEmpty(),
                                modifier = Modifier.weight(1f, fill = false),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { viewModel.carBridge.webReload() }) {
                                Text("ลองใหม่", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    val secondaryPaneSlot = remember(viewModel, onPickM3uFile, onPickLocalVideo) {
        movableContentOf<SecondaryPaneProps> { p ->
            SecondarySplitPane(
                modifier = p.modifier,
                isLandscapeSplit = p.isLandscapeSplit,
                secondaryMode = p.secondaryMode,
                ratioLabel = p.ratioLabel,
                secondaryUrl = p.secondaryUrl,
                secondaryTitle = p.secondaryTitle,
                secondaryDesktopMode = p.secondaryDesktopMode,
                secondaryMuted = p.secondaryMuted,
                secondaryCanGoBack = p.secondaryCanGoBack,
                secondaryIsLoading = p.secondaryIsLoading,
                secondaryErrorMessage = p.secondaryErrorMessage,
                zoomPercent = p.carState.webZoomPercent,
                adBlockEnabled = p.settings.adBlockEnabled,
                blockPopups = p.settings.blockPopups,
                redirectShieldEnabled = p.settings.redirectShieldEnabled,
                bookmarks = p.bookmarks,
                channels = p.channels,
                favoriteChannelIds = p.favoriteChannelIds,
                recentChannelIds = p.recentChannelIds,
                activeChannelId = p.carState.currentChannel?.id,
                primaryShowsVideoLibrary = p.primaryShowsVideoLibrary,
                viewModel = viewModel,
                onSelectMode = p.onSelectMode,
                onCycleRatio = p.onCycleRatio,
                onSwapPanes = p.onSwapPanes,
                onCloseSplit = p.onCloseSplit,
                onWebViewReady = p.onWebViewReady,
                onWebStateChanged = p.onWebStateChanged,
                onOpenUrlInSecondary = p.onOpenUrlInSecondary,
                onWebBack = p.onWebBack,
                onWebForward = p.onWebForward,
                onWebReload = p.onWebReload,
                onToggleMute = p.onToggleSecondaryMute,
                onToggleDesktop = p.onToggleDesktop,
                onTapAddressBar = p.onTapAddressBar,
                onSendCurrentToPrimary = p.onSendCurrentToPrimary,
                onRequestLocationPermission = p.onRequestLocationPermission,
                onPlayChannelInSecondary = p.onPlayChannelInSecondary,
                onToggleFavoriteChannel = { viewModel.toggleFavoriteChannel(it) },
                embeddedM3uLibraryContent = {
                    VideoLibraryPanel(
                        channels = p.channels,
                        favoriteChannelIds = p.favoriteChannelIds,
                        recentChannelIds = p.recentChannelIds,
                        localVideos = p.localVideos,
                        activeChannel = p.carState.currentChannel.takeIf { p.carState.mode == CarDisplayMode.M3U_PLAYER },
                        isPlaying = p.carState.isPlaying,
                        isMuted = p.m3uMuted,
                        aspectMode = p.carState.aspectMode,
                        errorMessage = p.carState.errorMessage,
                        autoReconnectStreams = p.settings.autoReconnectStreams,
                        immersiveFullscreen = false,
                        viewModel = viewModel,
                        onToggleMute = p.onToggleM3uMute,
                        onPickLocalVideo = onPickLocalVideo,
                        onPickM3uFile = onPickM3uFile,
                        onPlayChannel = { viewModel.playChannelOnCar(it) },
                        onToggleFavorite = { viewModel.toggleFavoriteChannel(it) },
                        onPlayLocalVideo = { viewModel.playLocalVideo(it) },
                        onDeleteLocalVideo = { viewModel.deleteLocalVideo(it) },
                        onEnterFullscreen = p.onEnterFullscreen
                    )
                }
            )
        }
    }

    val primaryProps = PrimaryPaneProps(
        modifier = Modifier.fillMaxSize(),
        activeTab = activeTab,
        carState = carState,
        settings = settings,
        bookmarks = bookmarks,
        webHistory = webHistory,
        continueWatching = continueWatching,
        channels = channels,
        favoriteChannelIds = favoriteChannelIds,
        recentChannelIds = recentChannelIds,
        localVideos = localVideos,
        immersiveFullscreen = immersiveFullscreen,
        primaryWebMuted = primaryWebMuted || voiceController.isListening,
        m3uMuted = m3uMuted || voiceController.isListening,
        allowedRedirectHost = allowedRedirectHost,
        blockedRedirectUrl = blockedRedirectUrl,
        onToggleM3uMute = { m3uMuted = !m3uMuted },
        onSelectTab = { activeTab = it },
        onWebViewReady = { webViewRef = it },
        onFullscreenExitHookChanged = { exitHtml5FullscreenCallback = it },
        onEnterFullscreen = { immersiveFullscreen = true },
        onOpenEvChargers = openEvChargersInSplitAction,
        onOpenPassengerCast = { showPassengerCastDialog = true },
        onStartVoiceCommand = { voiceController.startVoiceCommand() },
        passengerCastRunning = passengerCastState.isRunning,
        onOpenAddBookmark = { showAddBookmarkDialog = true },
        onBlockedRedirect = { blocked -> blockedRedirectUrl = blocked },
        onAllowBlockedRedirect = { url ->
            allowedRedirectHost = WebAdBlocker.extractHost(url)
            blockedRedirectUrl = null
            viewModel.carBridge.openUrl(url, carState.desktopMode)
        },
        onDismissBlockedRedirect = { blockedRedirectUrl = null },
        onResumeContinueWatching = { item -> viewModel.resumeContinueWatching(item) },
        onDeleteContinueWatching = { id -> viewModel.deleteContinueWatching(id) },
        onRequestLocationPermission = onRequestLocationPermission
    )

    val secondaryProps = SecondaryPaneProps(
        modifier = Modifier.fillMaxSize(),
        isLandscapeSplit = false,
        secondaryMode = secondaryMode,
        ratioLabel = SplitLayoutMath.formatRatioLabel(liveTopFraction),
        secondaryUrl = secondaryUrl,
        secondaryTitle = secondaryTitle,
        secondaryDesktopMode = secondaryDesktopMode,
        secondaryMuted = secondaryWebMuted || voiceController.isListening,
        secondaryCanGoBack = secondaryCanGoBack,
        secondaryIsLoading = secondaryIsLoading,
        secondaryErrorMessage = secondaryErrorMessage,
        carState = carState,
        settings = settings,
        bookmarks = bookmarks,
        channels = channels,
        favoriteChannelIds = favoriteChannelIds,
        recentChannelIds = recentChannelIds,
        localVideos = localVideos,
        primaryShowsVideoLibrary = activeTab == CarHubTab.VIDEO_LIBRARY,
        m3uMuted = m3uMuted || voiceController.isListening,
        onToggleM3uMute = { m3uMuted = !m3uMuted },
        onSelectMode = { viewModel.updateSecondaryPaneMode(it) },
        onCycleRatio = { viewModel.cycleSplitPaneRatio() },
        onSwapPanes = { splitSwapped = !splitSwapped },
        onCloseSplit = { viewModel.updateSplitScreenEnabled(false) },
        onWebViewReady = { secondaryWebViewRef = it },
        onWebStateChanged = { url, title, canBack, loading, err ->
            secondaryUrl = url
            if (title.isNotBlank()) secondaryTitle = title
            secondaryCanGoBack = canBack
            secondaryIsLoading = loading
            secondaryErrorMessage = err
            if (!loading && err == null &&
                (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true))
            ) {
                viewModel.updateSecondaryWebUrl(url)
            }
        },
        onOpenUrlInSecondary = { url, desktop, titleHint ->
            openUrlInSecondary(url, desktop, titleHint)
        },
        onWebBack = {
            if (secondaryWebViewRef?.canGoBack() == true) secondaryWebViewRef?.goBack()
        },
        onWebForward = {
            if (secondaryWebViewRef?.canGoForward() == true) secondaryWebViewRef?.goForward()
        },
        onWebReload = { secondaryWebViewRef?.reload() },
        onToggleSecondaryMute = { secondaryWebMuted = !secondaryWebMuted },
        onToggleDesktop = {
            val nextDesktop = !secondaryDesktopMode
            openUrlInSecondary(secondaryUrl, nextDesktop, secondaryTitle)
        },
        onTapAddressBar = { showSecondarySearchDialog = true },
        onSendCurrentToPrimary = {
            if (secondaryUrl.isNotBlank()) {
                viewModel.sendUrlToCar(secondaryUrl, secondaryDesktopMode, secondaryTitle)
                activeTab = CarHubTab.BROWSER
            }
        },
        onRequestLocationPermission = onRequestLocationPermission,
        onPlayChannelInSecondary = { ch ->
            if (activeTab != CarHubTab.VIDEO_LIBRARY) {
                viewModel.updateSecondaryPaneMode(SecondaryPaneMode.M3U_LIBRARY)
            }
            viewModel.playChannelOnCar(ch)
        },
        onEnterFullscreen = {
            viewModel.updateSplitScreenEnabled(false)
            activeTab = CarHubTab.VIDEO_LIBRARY
            immersiveFullscreen = true
        }
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(EvBgDeep)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Segmented Car Bar (hidden during immersive fullscreen or HTML5 video fullscreen)
                if (!immersiveFullscreen && exitHtml5FullscreenCallback == null) {
                    CarSegmentedHeaderBar(
                        activeTab = activeTab,
                        lightThemeEnabled = evProfile.lightDashboardTheme,
                        splitScreenEnabled = splitEnabled,
                        nightDimmerLevel = nightDimmer,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        passengerCastRunning = passengerCastState.isRunning,
                        onSelectTab = { tab ->
                            activeTab = tab
                            if (tab == CarHubTab.BROWSER && carState.mode != CarDisplayMode.WEB) {
                                viewModel.carBridge.switchToWeb()
                            }
                        },
                        onToggleLightTheme = { viewModel.toggleEvDashboardLightTheme() },
                        onToggleSplitScreen = {
                            viewModel.updateSplitScreenEnabled(!splitEnabled)
                        },
                        onCycleNightDimmer = {
                            viewModel.cycleNightDimmerLevel()
                        },
                        onOpenSleepTimer = { showSleepTimerDialog = true },
                        onOpenPassengerCast = { showPassengerCastDialog = true },
                        onStartVoiceCommand = { voiceController.startVoiceCommand() },
                        onOpenSearch = { showSearchDialog = true },
                        onToggleImmersive = { immersiveFullscreen = true },
                        onOpenSettings = onOpenSettingsUi
                    )

                    if (activeTab == CarHubTab.BROWSER) {
                        BrowserCompactToolbar(
                            currentTitle = carState.currentTitle,
                            currentUrl = carState.currentUrl,
                            desktopMode = carState.desktopMode,
                            isMuted = primaryWebMuted,
                            canGoBack = carState.canGoBack,
                            splitScreenEnabled = splitEnabled,
                            cinemaControlsVisible = showCinemaControls,
                            redirectShieldEnabled = settings.redirectShieldEnabled,
                            onBack = { viewModel.carBridge.webBack() },
                            onForward = { viewModel.carBridge.webForward() },
                            onReload = { viewModel.carBridge.webReload() },
                            onHome = { viewModel.carBridge.webHome() },
                            onToggleMute = { primaryWebMuted = !primaryWebMuted },
                            onToggleCinemaControls = { showCinemaControls = !showCinemaControls },
                            onToggleRedirectShield = {
                                viewModel.updateRedirectShieldEnabled(!settings.redirectShieldEnabled)
                            },
                            onToggleDesktop = {
                                viewModel.carBridge.openUrl(carState.currentUrl, !carState.desktopMode)
                            },
                            onSendToSecondaryOrEv = {
                                if (splitEnabled) {
                                    openUrlInSecondary(
                                        carState.currentUrl,
                                        carState.desktopMode,
                                        carState.currentTitle
                                    )
                                } else {
                                    openEvChargersInSplitAction()
                                }
                            },
                            onTapAddressBar = { showSearchDialog = true }
                        )

                        if (showCinemaControls) {
                            WebCinemaControlsBar(
                                playbackRate = webCinemaRate,
                                fitMode = webCinemaFit,
                                onSeekBackward = {
                                    webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSeekJs(-10), null)
                                },
                                onTogglePlayPause = {
                                    webViewRef?.evaluateJavascript(WebAdBlocker.cinemaTogglePlayJs(), null)
                                },
                                onSeekForward = {
                                    webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSeekJs(+10), null)
                                },
                                onCycleSpeed = cycleWebCinemaSpeed,
                                onCycleFit = cycleWebCinemaFit,
                                onSaveContinueWatching = saveCurrentContinueWatching,
                                onForceFullscreen = {
                                    viewModel.carBridge.toggleWebFullscreen()
                                    immersiveFullscreen = true
                                }
                            )
                        }
                    }

                    if (carState.isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = EvCyan
                        )
                    }
                }

                // Content Area: Single Pane or Responsive Draggable Dual Split View
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val isLandscapeSplit = maxWidth > maxHeight * 1.15f
                    val totalSplitPx = with(LocalDensity.current) {
                        (if (isLandscapeSplit) maxWidth else maxHeight).toPx()
                    }
                    if (!splitEnabled || exitHtml5FullscreenCallback != null) {
                        primaryPaneSlot(primaryProps.copy(modifier = Modifier.fillMaxSize()))
                    } else {
                        val clampedTop = SplitLayoutMath.clampFraction(liveTopFraction)
                        val firstWeight = if (splitSwapped) 1f - clampedTop else clampedTop
                        val secondWeight = if (splitSwapped) clampedTop else 1f - clampedTop
                        val onDragDelta: (Float) -> Unit = { deltaPx ->
                            val signedDelta = if (splitSwapped) -deltaPx else deltaPx
                            liveTopFraction = SplitLayoutMath.applyDragDelta(
                                currentFraction = liveTopFraction,
                                deltaPx = signedDelta,
                                totalSizePx = totalSplitPx
                            )
                        }
                        val onDragFinished: () -> Unit = {
                            viewModel.updateSplitTopFraction(liveTopFraction)
                        }

                        if (isLandscapeSplit) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (!splitSwapped) {
                                    primaryPaneSlot(primaryProps.copy(modifier = Modifier.weight(firstWeight).fillMaxSize()))
                                    SplitDragDividerHandle(
                                        isLandscape = true,
                                        onDragDeltaPx = onDragDelta,
                                        onDragFinished = onDragFinished
                                    )
                                    secondaryPaneSlot(
                                        secondaryProps.copy(
                                            modifier = Modifier.weight(secondWeight).fillMaxSize(),
                                            isLandscapeSplit = true
                                        )
                                    )
                                } else {
                                    secondaryPaneSlot(
                                        secondaryProps.copy(
                                            modifier = Modifier.weight(firstWeight).fillMaxSize(),
                                            isLandscapeSplit = true
                                        )
                                    )
                                    SplitDragDividerHandle(
                                        isLandscape = true,
                                        onDragDeltaPx = onDragDelta,
                                        onDragFinished = onDragFinished
                                    )
                                    primaryPaneSlot(primaryProps.copy(modifier = Modifier.weight(secondWeight).fillMaxSize()))
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (!splitSwapped) {
                                    primaryPaneSlot(primaryProps.copy(modifier = Modifier.weight(firstWeight).fillMaxWidth()))
                                    SplitDragDividerHandle(
                                        isLandscape = false,
                                        onDragDeltaPx = onDragDelta,
                                        onDragFinished = onDragFinished
                                    )
                                    secondaryPaneSlot(
                                        secondaryProps.copy(
                                            modifier = Modifier.weight(secondWeight).fillMaxWidth(),
                                            isLandscapeSplit = false
                                        )
                                    )
                                } else {
                                    secondaryPaneSlot(
                                        secondaryProps.copy(
                                            modifier = Modifier.weight(firstWeight).fillMaxWidth(),
                                            isLandscapeSplit = false
                                        )
                                    )
                                    SplitDragDividerHandle(
                                        isLandscape = false,
                                        onDragDeltaPx = onDragDelta,
                                        onDragFinished = onDragFinished
                                    )
                                    primaryPaneSlot(primaryProps.copy(modifier = Modifier.weight(secondWeight).fillMaxWidth()))
                                }
                            }
                        }
                    }
                }
            }

            // Floating restore pill when in Immersive Fullscreen mode
            if (immersiveFullscreen || exitHtml5FullscreenCallback != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .alpha(0.84f),
                    color = Color(0xE00B1120),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activeTab == CarHubTab.BROWSER) {
                            IconButton(
                                onClick = {
                                    if (exitHtml5FullscreenCallback != null) {
                                        exitHtml5FullscreenCallback?.invoke()
                                    } else {
                                        viewModel.carBridge.webBack()
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "ย้อนกลับ",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { showCinemaControls = !showCinemaControls },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Movie,
                                    contentDescription = "แถบควบคุมหนัง",
                                    tint = if (showCinemaControls) EvCyan else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { voiceController.startVoiceCommand() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = "สั่งงานด้วยเสียง",
                                tint = EvCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (sleepTimerRemainingSec > 0L) {
                            Text(
                                text = CinemaTimeFormat.formatTimestamp(sleepTimerRemainingSec),
                                modifier = Modifier
                                    .clickable { showSleepTimerDialog = true }
                                    .padding(horizontal = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = EvAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { viewModel.cycleNightDimmerLevel() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DarkMode,
                                contentDescription = "โหมดกลางคืนลดแสง",
                                tint = if (nightDimmer != NightDimmerLevel.OFF) EvAmber else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                exitHtml5FullscreenCallback?.invoke()
                                if (activeTab == CarHubTab.BROWSER && carState.isWebFullscreen) {
                                    webViewRef?.evaluateJavascript(
                                        "window.__j5ExitImmersiveFullscreen && window.__j5ExitImmersiveFullscreen();",
                                        null
                                    )
                                }
                                immersiveFullscreen = false
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FullscreenExit,
                                contentDescription = "แสดงแถบเมนู",
                                tint = EvCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (activeTab == CarHubTab.BROWSER && showCinemaControls) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        color = Color(0xE80D1524),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        WebCinemaControlsBar(
                            playbackRate = webCinemaRate,
                            fitMode = webCinemaFit,
                            overVideo = true,
                            onSeekBackward = {
                                webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSeekJs(-10), null)
                            },
                            onTogglePlayPause = {
                                webViewRef?.evaluateJavascript(WebAdBlocker.cinemaTogglePlayJs(), null)
                            },
                            onSeekForward = {
                                webViewRef?.evaluateJavascript(WebAdBlocker.cinemaSeekJs(+10), null)
                            },
                            onCycleSpeed = cycleWebCinemaSpeed,
                            onCycleFit = cycleWebCinemaFit,
                            onSaveContinueWatching = saveCurrentContinueWatching,
                            onForceFullscreen = {
                                exitHtml5FullscreenCallback?.invoke()
                                viewModel.carBridge.toggleWebFullscreen()
                            }
                        )
                    }
                }
            }

            // Brief non-intrusive feedback toast inside Car Browser (e.g. saved Continue Watching / Sleep Timer)
            carToastMessage?.let { toast ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 16.dp, end = 16.dp),
                    color = Color(0xEB15243A),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = toast,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Parked Safety Reminder toast banner on initial connect
            if (showSafetyBanner) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp),
                    color = Color(0xE6141E30),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "เพื่อความปลอดภัย: กรุณารับชมวิดีโอเฉพาะขณะจอดรถอย่างปลอดภัย (เกียร์ P) เท่านั้น",
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodySmall,
                            color = EvAmber
                        )
                        Text(
                            text = "รับทราบ",
                            modifier = Modifier.clickable { showSafetyBanner = false },
                            style = MaterialTheme.typography.labelMedium,
                            color = EvCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // In-app Obsidian Glass Voice Listening Overlay
            VoiceAssistantOverlay(controller = voiceController)

            // Touch-transparent Night Dimmer overlay (never intercepts taps or drags)
            if (nightDimmer.overlayAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = nightDimmer.overlayAlpha))
                )
            }
        }
    }
}

@Composable
private fun SplitDragDividerHandle(
    isLandscape: Boolean,
    onDragDeltaPx: (Float) -> Unit,
    onDragFinished: () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    val latestDelta by rememberUpdatedState(onDragDeltaPx)
    val latestFinish by rememberUpdatedState(onDragFinished)

    val containerMod = if (isLandscape) {
        Modifier
            .width(16.dp)
            .fillMaxSize()
    } else {
        Modifier
            .fillMaxWidth()
            .height(16.dp)
    }

    val palette = LocalJ5Palette.current
    Box(
        modifier = containerMod
            .background(if (isDragging) palette.activeTintBg else palette.divider)
            .pointerInput(isLandscape) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        latestFinish()
                    },
                    onDragCancel = {
                        isDragging = false
                        latestFinish()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        latestDelta(if (isLandscape) dragAmount.x else dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = if (isLandscape) {
                Modifier
                    .width(if (isDragging) 5.dp else 4.dp)
                    .height(if (isDragging) 56.dp else 44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isDragging) EvCyan else EvCyan.copy(alpha = 0.65f))
            } else {
                Modifier
                    .width(if (isDragging) 56.dp else 44.dp)
                    .height(if (isDragging) 5.dp else 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isDragging) EvCyan else EvCyan.copy(alpha = 0.65f))
            }
        )
    }
}

@Composable
private fun CarSegmentedHeaderBar(
    activeTab: CarHubTab,
    lightThemeEnabled: Boolean,
    splitScreenEnabled: Boolean,
    nightDimmerLevel: NightDimmerLevel,
    sleepTimerRemainingSec: Long,
    passengerCastRunning: Boolean,
    onSelectTab: (CarHubTab) -> Unit,
    onToggleLightTheme: () -> Unit,
    onToggleSplitScreen: () -> Unit,
    onCycleNightDimmer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenPassengerCast: () -> Unit,
    onStartVoiceCommand: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleImmersive: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalJ5Palette.current
    Column(modifier = Modifier.fillMaxWidth().background(palette.headerBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
                color = palette.headerPillTrack,
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarHubTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) palette.activePillBg else Color.Transparent)
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.activePillText else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.border(1.dp, palette.borderSubtle, RoundedCornerShape(20.dp)),
                color = palette.headerPillTrack,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .padding(start = 3.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (splitScreenEnabled) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable(onClick = onToggleSplitScreen)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Splitscreen,
                                contentDescription = "แบ่ง 2 จอ",
                                tint = if (splitScreenEnabled) palette.accent else palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "2 จอ",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (splitScreenEnabled) palette.accent else palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = onToggleLightTheme, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (lightThemeEnabled) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = "สลับโหมดสี",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (nightDimmerLevel != NightDimmerLevel.OFF) EvAmber.copy(alpha = 0.18f)
                                else Color.Transparent
                            )
                            .clickable(onClick = onCycleNightDimmer)
                            .padding(horizontal = 7.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DarkMode,
                                contentDescription = "ลดแสงกลางคืน",
                                tint = if (nightDimmerLevel != NightDimmerLevel.OFF) EvAmber else EvTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            if (nightDimmerLevel != NightDimmerLevel.OFF) {
                                Text(
                                    text = nightDimmerLevel.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EvAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (sleepTimerRemainingSec > 0L) EvIndigo.copy(alpha = 0.20f)
                                else Color.Transparent
                            )
                            .clickable(onClick = onOpenSleepTimer)
                            .padding(horizontal = 7.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Bedtime,
                                contentDescription = "ตั้งเวลาหยุดเล่น",
                                tint = if (sleepTimerRemainingSec > 0L) EvCyan else EvTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            if (sleepTimerRemainingSec > 0L) {
                                Text(
                                    text = CinemaTimeFormat.formatTimestamp(sleepTimerRemainingSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EvCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    IconButton(onClick = onOpenPassengerCast, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.QrCode2,
                            contentDescription = "รีโมทผู้โดยสาร QR",
                            tint = if (passengerCastRunning) EvEmerald else EvTextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onStartVoiceCommand, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = "สั่งงานด้วยเสียง",
                            tint = EvCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onOpenSearch, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "ค้นหา",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onToggleImmersive, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Fullscreen,
                            contentDescription = "เต็มจอ",
                            tint = EvCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "ตั้งค่า",
                            tint = EvTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.divider)
        )
    }
}

@Composable
private fun BrowserCompactToolbar(
    currentTitle: String,
    currentUrl: String,
    desktopMode: Boolean,
    isMuted: Boolean,
    canGoBack: Boolean,
    splitScreenEnabled: Boolean,
    cinemaControlsVisible: Boolean,
    redirectShieldEnabled: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleCinemaControls: () -> Unit,
    onToggleRedirectShield: () -> Unit,
    onToggleDesktop: () -> Unit,
    onSendToSecondaryOrEv: () -> Unit,
    onTapAddressBar: () -> Unit
) {
    val palette = LocalJ5Palette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.headerBg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "กลับ", tint = if (canGoBack) palette.textPrimary else palette.textMuted, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onForward, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "ถัดไป", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onReload, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Refresh, contentDescription = "รีโหลด", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onHome, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Home, contentDescription = "หน้าแรก", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onToggleMute, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isMuted) "เปิดเสียงจอบน" else "ปิดเสียงจอบน",
                tint = if (isMuted) EvRose else EvTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                .clickable { onTapAddressBar() },
            color = palette.headerPillTrack,
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Language,
                    contentDescription = null,
                    tint = EvCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = currentTitle.ifBlank { currentUrl },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onToggleCinemaControls, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = "แถบควบคุมหนัง (±10 วิ / ความเร็ว / ตัดขอบดำ / ดูค้าง)",
                tint = if (cinemaControlsVisible) EvCyan else EvTextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(onClick = onToggleRedirectShield, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = if (redirectShieldEnabled) "ปิดเกราะกันเด้งออก" else "เปิดเกราะกันเด้งออก",
                tint = if (redirectShieldEnabled) EvEmerald else EvTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onSendToSecondaryOrEv, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = if (splitScreenEnabled) Icons.Rounded.ArrowDownward else Icons.Rounded.EvStation,
                contentDescription = if (splitScreenEnabled) "ส่งหน้านี้ลงจอล่าง" else "หาสถานีชาร์จ EV ใกล้ฉัน",
                tint = if (splitScreenEnabled) EvEmerald else EvAmber,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onToggleDesktop, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = if (desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                contentDescription = "สลับ Desktop/Mobile",
                tint = if (desktopMode) EvCyan else EvTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun WebCinemaControlsBar(
    playbackRate: Float,
    fitMode: WebCinemaFitMode,
    overVideo: Boolean = false,
    onSeekBackward: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekForward: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleFit: () -> Unit,
    onSaveContinueWatching: () -> Unit,
    onForceFullscreen: () -> Unit
) {
    val palette = LocalJ5Palette.current
    val neutralTint = if (overVideo) Color.White else palette.textPrimary
    val barBg = if (overVideo) Color.Transparent else palette.surfaceElevated
    val pillBg = if (overVideo) Color(0xFF172336) else palette.surface
    val pillBorder = if (overVideo) Color(0x22FFFFFF) else palette.borderSubtle

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CinemaPillButton(
            icon = Icons.Rounded.Replay10,
            label = "-10 วิ",
            tint = neutralTint,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onSeekBackward
        )
        CinemaPillButton(
            icon = Icons.Rounded.PlayArrow,
            label = "เล่น/หยุด",
            tint = if (overVideo) Color(0xFF38BDF8) else EvCyan,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onTogglePlayPause
        )
        CinemaPillButton(
            icon = Icons.Rounded.Forward10,
            label = "+10 วิ",
            tint = neutralTint,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onSeekForward
        )
        CinemaPillButton(
            icon = Icons.Rounded.Speed,
            label = formatSpeedLabel(playbackRate),
            tint = if (playbackRate != 1.0f) EvAmber else neutralTint,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onCycleSpeed
        )
        CinemaPillButton(
            icon = Icons.Rounded.AspectRatio,
            label = fitMode.label,
            tint = if (fitMode != WebCinemaFitMode.FIT) EvEmerald else neutralTint,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onCycleFit
        )
        CinemaPillButton(
            icon = Icons.Rounded.BookmarkAdded,
            label = "บันทึกดูค้าง",
            tint = EvAmber,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onSaveContinueWatching
        )
        CinemaPillButton(
            icon = Icons.Rounded.Fullscreen,
            label = "เต็มจอหนัง",
            tint = if (overVideo) Color(0xFF38BDF8) else EvCyan,
            bgColor = pillBg,
            borderColor = pillBorder,
            onClick = onForceFullscreen
        )
    }
}

@Composable
private fun CinemaPillButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SleepTimerDialog(
    remainingSeconds: Long,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = EvCyan)
                Text("ตั้งเวลาหยุดเล่น (Sleep Timer)")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (remainingSeconds > 0L) {
                        "กำลังนับถอยหลัง: เหลืออีก ${CinemaTimeFormat.formatTimestamp(remainingSeconds)} จะหยุดเล่นวิดีโอทั้งหมดอัตโนมัติ"
                    } else {
                        "เมื่อครบเวลา แอปจะหยุดเล่นวิดีโอทั้ง YouTube / เว็บหนัง และทีวี M3U ให้อัตโนมัติ เหมาะสำหรับพักผ่อนในรถ"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SleepTimerPreset.entries.forEach { preset ->
                        val isOffSelected = preset == SleepTimerPreset.OFF && remainingSeconds == 0L
                        FilterChip(
                            selected = isOffSelected,
                            onClick = { onSelectMinutes(preset.minutes) },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ปิดหน้าต่าง")
            }
        }
    )
}

private fun formatSpeedLabel(rate: Float): String {
    return if (rate == 1.0f || rate == 2.0f) {
        "${rate.toInt()}x"
    } else {
        "${rate}x"
    }
}

@Composable
private fun ServicesHubPanel(
    bookmarks: List<BookmarkItem>,
    webHistory: List<WebHistoryItem>,
    continueWatching: List<ContinueWatchingItem>,
    channels: List<M3uChannel>,
    favoriteChannelIds: Set<String>,
    recentChannelIds: List<String>,
    currentWebTitle: String,
    currentWebUrl: String,
    localVideoCount: Int,
    defaultDesktopMode: Boolean,
    onOpenServiceUrl: (url: String, title: String, desktop: Boolean) -> Unit,
    onResumeContinueWatching: (ContinueWatchingItem) -> Unit,
    onDeleteContinueWatching: (String) -> Unit,
    onResumeBrowser: () -> Unit,
    onOpenVideoLibrary: () -> Unit,
    onOpenEvChargers: () -> Unit,
    onOpenPassengerCast: () -> Unit,
    passengerCastRunning: Boolean,
    onAddCustomWebsite: () -> Unit,
    onPlayQuickChannel: (M3uChannel) -> Unit
) {
    val presetUrls = remember {
        featuredServiceTiles.map { it.url.lowercase().trimEnd('/') }.toSet()
    }
    val customBookmarks = remember(bookmarks) {
        bookmarks.filterNot { it.url.lowercase().trimEnd('/') in presetUrls }
    }
    val quickTvChannels = remember(channels, favoriteChannelIds, recentChannelIds) {
        val byId = channels.associateBy { it.id }
        val result = LinkedHashMap<String, M3uChannel>()
        channels.filter { it.id in favoriteChannelIds }.forEach { result[it.id] = it }
        recentChannelIds.mapNotNull { byId[it] }.forEach { result.putIfAbsent(it.id, it) }
        result.values.take(8)
    }

    val palette = LocalJ5Palette.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 144.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(EvBgDeep),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (continueWatching.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = EvAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "ดูต่อจากที่ค้างไว้ (Continue Watching)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EvTextPrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        continueWatching.take(10).forEach { cw ->
                            val progress = CinemaTimeFormat.progressFraction(cw.positionSeconds, cw.durationSeconds)
                            Surface(
                                modifier = Modifier
                                    .width(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, EvAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .clickable { onResumeContinueWatching(cw) },
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surface,
                                shadowElevation = if (palette.isLight) 1.5.dp else 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cw.title,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EvTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = { onDeleteContinueWatching(cw.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "ลบ",
                                                tint = EvTextSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = EvCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (cw.positionSeconds > 0L) {
                                                "ค้างที่ ${CinemaTimeFormat.formatTimestamp(cw.positionSeconds)}" +
                                                    if (cw.durationSeconds > 0L) " / ${CinemaTimeFormat.formatTimestamp(cw.durationSeconds)}" else ""
                                            } else {
                                                "แตะเพื่อเปิดดูต่อ"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EvCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (progress > 0f) {
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = EvAmber,
                                            trackColor = palette.trackBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        items(featuredServiceTiles, key = { it.id }) { tile ->
            Surface(
                modifier = Modifier
                    .height(98.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.dp,
                        if (palette.isLight) palette.borderSubtle else tile.badgeColor.copy(alpha = 0.24f),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable {
                        onOpenServiceUrl(
                            tile.url,
                            tile.title,
                            tile.desktopByDefault || defaultDesktopMode
                        )
                    },
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                shadowElevation = if (palette.isLight) 1.5.dp else 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (palette.isLight) {
                                Brush.verticalGradient(listOf(tile.badgeColor.copy(alpha = 0.08f), palette.surface))
                            } else {
                                Brush.verticalGradient(listOf(tile.cardColor.copy(alpha = 0.95f), Color(0xFF0D1320)))
                            }
                        )
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tile.badgeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EvTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        items(customBookmarks, key = { "cust-${it.id}" }) { bm ->
            Surface(
                modifier = Modifier
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                    .clickable { onOpenServiceUrl(bm.url, bm.title, bm.desktopMode) },
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                shadowElevation = if (palette.isLight) 1.dp else 0.dp
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = null,
                                tint = EvCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = bm.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = EvTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item(key = "add-custom-web") {
            Surface(
                modifier = Modifier
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, EvCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onAddCustomWebsite),
                shape = RoundedCornerShape(16.dp),
                color = if (palette.isLight) palette.activeTintBg else Color(0xFF101929)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(EvCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "เพิ่มเว็บเอง",
                                tint = EvCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "+ เพิ่มเว็บเอง",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = EvCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EvEmerald.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .clickable { onOpenEvChargers() },
                colors = CardDefaults.cardColors(
                    containerColor = if (palette.isLight) palette.emeraldSoft else Color(0xFF10281F)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.EvStation,
                        contentDescription = null,
                        tint = EvEmerald,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ค้นหาสถานีชาร์จ EV ใกล้ฉัน (Google Maps + GPS)",
                            style = MaterialTheme.typography.titleSmall,
                            color = EvTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "เปิดแผนที่สถานีชาร์จบนจอล่างทันทีด้วยตำแหน่ง GPS ปัจจุบัน",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = EvTextSecondary
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (passengerCastRunning) EvEmerald.copy(alpha = 0.4f) else palette.borderSubtle,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onOpenPassengerCast() },
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        palette.isLight && passengerCastRunning -> palette.emeraldSoft
                        palette.isLight -> palette.surface
                        passengerCastRunning -> Color(0xFF102A24)
                        else -> Color(0xFF141C30)
                    }
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = if (passengerCastRunning) EvEmerald else EvCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (passengerCastRunning) {
                                "รีโมทผู้โดยสาร (QR Code) — เปิดใช้งานอยู่"
                            } else {
                                "รีโมทผู้โดยสารผ่าน QR Code (iPhone / Android)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = EvTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ให้คนนั่งข้างสแกน QR ส่ง YouTube / ลิงก์หนัง / ช่อง M3U ขึ้นจอรถโดยไม่ต้องลงแอป",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = EvTextSecondary
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                    .clickable { onOpenVideoLibrary() },
                colors = CardDefaults.cardColors(
                    containerColor = if (palette.isLight) palette.surface else Color(0xFF141D2E)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = EvCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "คลังวิดีโอและเพลย์ลิสต์ M3U (Video Library)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EvTextPrimary
                        )
                        Text(
                            text = "ช่องทีวี M3U ${channels.size} ช่อง • วิดีโอในเครื่อง $localVideoCount ไฟล์",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = EvTextSecondary
                    )
                }
            }
        }

        if (quickTvChannels.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickTvChannels.forEach { ch ->
                        val isFav = ch.id in favoriteChannelIds
                        FilterChip(
                            selected = isFav,
                            onClick = { onPlayQuickChannel(ch) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.LiveTv,
                                    contentDescription = null,
                                    tint = if (isFav) EvAmber else EvCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = ch.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        if (currentWebUrl.isNotBlank()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                        .clickable { onResumeBrowser() },
                    colors = CardDefaults.cardColors(
                        containerColor = if (palette.isLight) palette.surface else Color(0xFF121A28)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = EvAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "เปิดหน้าเว็บล่าสุดต่อ: ${currentWebTitle.ifBlank { currentWebUrl }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = EvTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentWebUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = EvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = EvTextSecondary
                        )
                    }
                }
            }
        }

        if (webHistory.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    webHistory.take(8).forEach { hist ->
                        FilterChip(
                            selected = false,
                            onClick = { onOpenServiceUrl(hist.url, hist.title, hist.desktopMode) },
                            label = {
                                Text(
                                    text = hist.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

private enum class CarLibraryTab {
    ALL_M3U,
    FAVORITES,
    RECENT,
    LOCAL
}

private data class PlayerRenderProps(
    val channel: M3uChannel,
    val aspectMode: VideoAspectMode,
    val isMuted: Boolean,
    val errorMessage: String?,
    val autoReconnectEnabled: Boolean
)

@Composable
private fun VideoLibraryPanel(
    channels: List<M3uChannel>,
    favoriteChannelIds: Set<String>,
    recentChannelIds: List<String>,
    localVideos: List<LocalVideoItem>,
    activeChannel: M3uChannel?,
    isPlaying: Boolean,
    isMuted: Boolean,
    aspectMode: VideoAspectMode,
    errorMessage: String?,
    autoReconnectStreams: Boolean,
    immersiveFullscreen: Boolean,
    viewModel: MainViewModel,
    onToggleMute: () -> Unit,
    onPickLocalVideo: () -> Unit,
    onPickM3uFile: () -> Unit,
    onPlayChannel: (M3uChannel) -> Unit,
    onToggleFavorite: (M3uChannel) -> Unit,
    onPlayLocalVideo: (LocalVideoItem) -> Unit,
    onDeleteLocalVideo: (String) -> Unit,
    onEnterFullscreen: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(CarLibraryTab.ALL_M3U) }
    var searchQuery by remember { mutableStateOf("") }

    val channelById = remember(channels) { channels.associateBy { it.id } }
    val favoriteCount = remember(channels, favoriteChannelIds) {
        channels.count { it.id in favoriteChannelIds }
    }
    val recentChannels = remember(channelById, recentChannelIds) {
        recentChannelIds.mapNotNull { channelById[it] }
    }

    // Preserve the exact ExoPlayer & PlayerView instance across fullscreen toggles and orientation switches
    val sharedM3uPlayer = remember(viewModel) {
        movableContentOf<PlayerRenderProps> { props ->
            TheaterM3uPlayer(
                channel = props.channel,
                aspectMode = props.aspectMode,
                isMuted = props.isMuted,
                errorMessage = props.errorMessage,
                autoReconnectEnabled = props.autoReconnectEnabled,
                viewModel = viewModel
            )
        }
    }

    val palette = LocalJ5Palette.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(EvBgDeep)
    ) {
        val isWideCarLayout = maxWidth >= 600.dp

        val playerSection: @Composable (Modifier) -> Unit = { mod ->
            if (activeChannel != null) {
                val isLocalActive = activeChannel.id.startsWith("local-")
                val isActiveFav = !isLocalActive && activeChannel.id in favoriteChannelIds
                Column(modifier = mod.background(Color.Black)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        sharedM3uPlayer(
                            PlayerRenderProps(
                                channel = activeChannel,
                                aspectMode = aspectMode,
                                isMuted = isMuted,
                                errorMessage = errorMessage,
                                autoReconnectEnabled = autoReconnectStreams
                            )
                        )
                    }
                    if (!immersiveFullscreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EvSurface)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeChannel.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                color = EvCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isLocalActive) {
                                IconButton(
                                    onClick = { onToggleFavorite(activeChannel) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isActiveFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "ช่องโปรด",
                                        tint = if (isActiveFav) EvAmber else EvTextSecondary
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.carBridge.playPreviousChannel() }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า")
                            }
                            IconButton(onClick = { viewModel.carBridge.togglePlayPause() }, modifier = Modifier.size(34.dp)) {
                                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "เล่น/หยุด")
                            }
                            IconButton(onClick = { viewModel.carBridge.playNextChannel() }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป")
                            }
                            IconButton(onClick = onToggleMute, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "เปิดเสียง M3U" else "ปิดเสียง M3U",
                                    tint = if (isMuted) EvRose else EvTextSecondary
                                )
                            }
                            IconButton(onClick = { viewModel.carBridge.cycleAspectMode() }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "สัดส่วนภาพ")
                            }
                            IconButton(onClick = onEnterFullscreen, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "เต็มจอ", tint = EvCyan)
                            }
                        }
                    }
                }
            }
        }

        val listSection: @Composable (Modifier) -> Unit = { mod ->
            val isLocalTab = selectedTab == CarLibraryTab.LOCAL
            Column(
                modifier = mod.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedTab == CarLibraryTab.ALL_M3U,
                        onClick = { selectedTab = CarLibraryTab.ALL_M3U },
                        label = { Text("ช่อง M3U (${channels.size})") }
                    )
                    FilterChip(
                        selected = selectedTab == CarLibraryTab.FAVORITES,
                        onClick = { selectedTab = CarLibraryTab.FAVORITES },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = EvAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("โปรด ($favoriteCount)") }
                    )
                    FilterChip(
                        selected = selectedTab == CarLibraryTab.RECENT,
                        onClick = { selectedTab = CarLibraryTab.RECENT },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("ล่าสุด (${recentChannels.size})") }
                    )
                    FilterChip(
                        selected = isLocalTab,
                        onClick = { selectedTab = CarLibraryTab.LOCAL },
                        label = { Text("วิดีโอ (${localVideos.size})") }
                    )
                    FilledTonalButton(
                        onClick = if (isLocalTab) onPickLocalVideo else onPickM3uFile,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            if (isLocalTab) Icons.Rounded.VideoFile else Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isLocalTab) "+ วิดีโอ" else "+ .m3u")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ค้นหาในคลัง...") },
                    singleLine = true
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLocalTab) {
                        if (localVideos.isEmpty()) {
                            item {
                                Text(
                                    text = "ยังไม่มีวิดีโอที่นำเข้า กด '+ วิดีโอ' เพื่อเลือกไฟล์ MP4/MKV จากในเครื่อง",
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EvTextSecondary
                                )
                            }
                        } else {
                            val filteredVideos = localVideos.filter {
                                searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true)
                            }
                            items(filteredVideos, key = { "lv-${it.id}" }) { vid ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                                        .clickable { onPlayLocalVideo(vid) },
                                    colors = CardDefaults.cardColors(containerColor = EvSurface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = EvCyan)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = vid.title,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = EvTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = { onDeleteLocalVideo(vid.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val sourceList = when (selectedTab) {
                            CarLibraryTab.FAVORITES -> channels.filter { it.id in favoriteChannelIds }
                            CarLibraryTab.RECENT -> recentChannels
                            else -> channels
                        }
                        val filteredChannels = sourceList.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, ignoreCase = true) ||
                                it.group.contains(searchQuery, ignoreCase = true)
                        }
                        if (filteredChannels.isEmpty()) {
                            item {
                                val emptyHint = when (selectedTab) {
                                    CarLibraryTab.FAVORITES -> "ยังไม่มีช่องโปรด แตะรูปดาว ★ หลังชื่อช่องเพื่อบันทึกไว้ดูเร็ว"
                                    CarLibraryTab.RECENT -> "ยังไม่มีประวัติช่องที่ดูล่าสุด ลองเปิดดูช่องทีวีสักช่องก่อน"
                                    else -> "ไม่พบช่องที่ตรงกับคำค้นหา"
                                }
                                Text(
                                    text = emptyHint,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EvTextSecondary
                                )
                            }
                        } else {
                            items(filteredChannels, key = { "ch-${selectedTab.name}-${it.id}" }) { ch ->
                                val isSelected = activeChannel?.id == ch.id
                                val isFav = ch.id in favoriteChannelIds
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (isSelected) palette.borderHighlight else palette.borderSubtle,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onPlayChannel(ch) },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) palette.activeTintBg else EvSurface
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ChannelLogoAvatar(
                                            name = ch.name,
                                            logoUrl = ch.logoUrl,
                                            isActive = isSelected,
                                            size = 38.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ch.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) EvCyan else EvTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = ch.group,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EvTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleFavorite(ch) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = if (isFav) "นำออกจากช่องโปรด" else "เพิ่มในช่องโปรด",
                                                tint = if (isFav) EvAmber else EvTextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isWideCarLayout) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (activeChannel != null) {
                    val playerMod = if (immersiveFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.weight(1.35f).fillMaxSize()
                    }
                    playerSection(playerMod)
                }
                if (!immersiveFullscreen || activeChannel == null) {
                    listSection(Modifier.weight(1f).fillMaxSize())
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (activeChannel != null) {
                    val playerMod = if (immersiveFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.fillMaxWidth().height(240.dp)
                    }
                    playerSection(playerMod)
                }
                if (!immersiveFullscreen || activeChannel == null) {
                    listSection(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CarAddBookmarkDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String, desktopMode: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var desktopMode by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("เพิ่มเว็บโปรดบนหน้า Services") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ชื่อเว็บ (ไม่บังคับ)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ลิงก์ URL (เช่น https://...)") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("เปิดแบบ Desktop")
                    Switch(checked = desktopMode, onCheckedChange = { desktopMode = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = url.isNotBlank(),
                onClick = { onConfirm(title, url, desktopMode) }
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}

@Composable
private fun QuickSearchOrUrlDialog(
    initialText: String,
    title: String = "ค้นหา YouTube หรือเปิดเว็บไซต์",
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var input by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("พิมพ์ชื่อคลิป YouTube หรือ URL (เช่น youtube.com)") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                enabled = input.isNotBlank(),
                onClick = { if (input.isNotBlank()) onSubmit(input) }
            ) {
                Text("เปิดบนเบราว์เซอร์")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TheaterWebBrowser(
    isVisible: Boolean,
    initialUrl: String,
    desktopMode: Boolean,
    isMuted: Boolean,
    zoomPercent: Int,
    adBlockEnabled: Boolean,
    autoFullscreenVideo: Boolean,
    blockPopups: Boolean,
    redirectShieldEnabled: Boolean,
    explicitlyAllowedHost: String?,
    viewModel: MainViewModel,
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    onBlockedRedirect: (String) -> Unit,
    onWebViewReady: (WebView) -> Unit,
    onFullscreenExitHookChanged: ((() -> Unit)?) -> Unit
) {
    val carBridge = viewModel.carBridge
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var exitHtml5FsAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val isVisibleState = rememberUpdatedState(isVisible)

    // Atomic flags so WebViewClient callbacks always read live settings even across threads
    val adBlockFlag = remember { AtomicBoolean(adBlockEnabled) }
    val autoFsFlag = remember { AtomicBoolean(autoFullscreenVideo) }
    val blockPopupsFlag = remember { AtomicBoolean(blockPopups) }
    val redirectShieldFlag = remember { AtomicBoolean(redirectShieldEnabled) }
    val allowedHostRef = remember { AtomicReference<String?>(explicitlyAllowedHost) }
    val pendingResumeSec = remember { AtomicLong(0L) }
    val mutedFlag = remember { AtomicBoolean(isMuted) }

    LaunchedEffect(isMuted, webViewInstance) {
        mutedFlag.set(isMuted)
        webViewInstance?.evaluateJavascript(WebAdBlocker.applyPaneMuteJs(isMuted), null)
    }

    LaunchedEffect(adBlockEnabled, autoFullscreenVideo, blockPopups, redirectShieldEnabled, explicitlyAllowedHost) {
        adBlockFlag.set(adBlockEnabled)
        autoFsFlag.set(autoFullscreenVideo)
        blockPopupsFlag.set(blockPopups)
        redirectShieldFlag.set(redirectShieldEnabled)
        allowedHostRef.set(explicitlyAllowedHost)
    }

    // Pause WebView cleanly when Android Auto closes/stops the activity (e.g. shifting out of Park)
    DisposableEffect(lifecycleOwner, webViewInstance, isVisible) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewInstance ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wv.evaluateJavascript(
                        "(function(){ document.querySelectorAll('video,audio').forEach(function(m){ try{ m.pause(); }catch(e){} }); })();",
                        null
                    )
                    wv.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (isVisible) wv.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(webViewInstance) {
        val wv = webViewInstance ?: return@LaunchedEffect
        carBridge.commands.collect { cmd ->
            val isWebActive = isVisibleState.value || carBridge.state.value.mode == CarDisplayMode.WEB
            when (cmd) {
                is CarCommand.OpenUrl -> {
                    wv.onResume()
                    pendingResumeSec.set(cmd.resumePositionSeconds.coerceAtLeast(0L))
                    wv.settings.userAgentString = if (cmd.desktopMode) DESKTOP_UA else MOBILE_UA
                    wv.loadUrl(cmd.url)
                }
                CarCommand.PauseAllPlayback -> {
                    wv.evaluateJavascript(
                        "(function(){ document.querySelectorAll('video,audio').forEach(function(m){ try{ m.pause(); }catch(e){} }); })();",
                        null
                    )
                }
                CarCommand.ResumeWeb -> {
                    wv.onResume()
                    if (wv.url.isNullOrBlank()) {
                        wv.loadUrl(carBridge.state.value.currentUrl.ifBlank { initialUrl })
                    }
                }
                CarCommand.ClearWebCache -> {
                    wv.clearCache(true)
                    wv.clearHistory()
                }
                CarCommand.WebBack -> {
                    if (!isWebActive) return@collect
                    val html5Exit = exitHtml5FsAction
                    if (html5Exit != null) {
                        html5Exit.invoke()
                    } else {
                        wv.evaluateJavascript(
                            "(function(){ return window.__j5ExitImmersiveFullscreen ? window.__j5ExitImmersiveFullscreen() : false; })()"
                        ) { res ->
                            if (res == "true") {
                                carBridge.updateRuntimeState { it.copy(isWebFullscreen = false) }
                            } else if (wv.canGoBack()) {
                                wv.goBack()
                            }
                        }
                    }
                }
                CarCommand.WebForward -> {
                    if (isWebActive && wv.canGoForward()) wv.goForward()
                }
                CarCommand.WebReload -> {
                    if (isWebActive) wv.reload()
                }
                CarCommand.TogglePlayPause -> {
                    if (!isWebActive) return@collect
                    wv.evaluateJavascript(
                        "(function(){ var v=document.querySelector('video,audio'); if(!v) return 'none'; if(v.paused){ v.play(); return 'playing'; } else { v.pause(); return 'paused'; } })()"
                    ) { res ->
                        val cleaned = res?.trim('"')
                        if (cleaned == "playing" || cleaned == "paused") {
                            carBridge.updateRuntimeState { it.copy(isPlaying = cleaned == "playing") }
                        }
                    }
                }
                is CarCommand.SeekWebVideo -> {
                    if (!isWebActive) return@collect
                    wv.evaluateJavascript(WebAdBlocker.cinemaSeekJs(cmd.deltaSeconds), null)
                }
                CarCommand.ToggleWebFullscreen -> {
                    if (!isWebActive) return@collect
                    val html5Exit = exitHtml5FsAction
                    if (html5Exit != null) {
                        html5Exit.invoke()
                    } else {
                        wv.evaluateJavascript(
                            "(function(){ return window.__j5ToggleImmersiveFullscreen ? window.__j5ToggleImmersiveFullscreen() : false; })()"
                        ) { res ->
                            val active = res == "true"
                            carBridge.updateRuntimeState { it.copy(isWebFullscreen = active) }
                        }
                    }
                }
                is CarCommand.SetZoom -> {
                    wv.settings.textZoom = cmd.zoomPercent.coerceIn(75, 200)
                }
                is CarCommand.UpdateWebPreferences -> {
                    adBlockFlag.set(cmd.adBlockEnabled)
                    autoFsFlag.set(cmd.autoFullscreenVideo)
                    blockPopupsFlag.set(cmd.blockPopups)
                    redirectShieldFlag.set(cmd.redirectShieldEnabled)
                    wv.settings.javaScriptCanOpenWindowsAutomatically = !cmd.blockPopups
                    wv.settings.setSupportMultipleWindows(!cmd.blockPopups)
                    wv.evaluateJavascript(
                        "window.__j5AutoFsEnabled = ${if (cmd.autoFullscreenVideo) "true" else "false"};" +
                            "window.__j5BlockPopups = ${if (cmd.blockPopups || cmd.redirectShieldEnabled) "true" else "false"};",
                        null
                    )
                }
                else -> Unit
            }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val rootContainer = FrameLayout(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                visibility = if (isVisible) View.VISIBLE else View.GONE
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val fullscreenVideoHolder = FrameLayout(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                visibility = View.GONE
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val wv = WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    setGeolocationEnabled(true)
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    allowFileAccess = false
                    textZoom = zoomPercent.coerceIn(75, 200)
                    javaScriptCanOpenWindowsAutomatically = !blockPopupsFlag.get()
                    setSupportMultipleWindows(!blockPopupsFlag.get())
                    userAgentString = if (desktopMode) DESKTOP_UA else MOBILE_UA
                }

                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onFullscreenChanged(active: Boolean) {
                            carBridge.updateRuntimeState { it.copy(isWebFullscreen = active) }
                        }
                    },
                    "J5CarBridge"
                )

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val req = request ?: return false
                        val targetUrl = req.url?.toString() ?: return false
                        val scheme = req.url?.scheme?.lowercase() ?: return false
                        if (scheme != "http" && scheme != "https") return true
                        if (req.isForMainFrame && WebAdBlocker.shouldBlockNavigationRedirect(
                                currentPageUrl = view?.url,
                                targetUrl = targetUrl,
                                hasUserGesture = req.hasGesture(),
                                isRedirect = req.isRedirect,
                                shieldEnabled = redirectShieldFlag.get(),
                                explicitlyAllowedHost = allowedHostRef.get()
                            )
                        ) {
                            carBridge.recordBlockedRedirect()
                            view?.post { onBlockedRedirect(targetUrl) }
                            return true
                        }
                        return false
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        if (adBlockFlag.get() && request != null &&
                            WebAdBlocker.shouldBlock(request.url?.toString(), request.isForMainFrame)
                        ) {
                            carBridge.recordBlockedAd()
                            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                        carBridge.updateRuntimeState {
                            it.copy(
                                currentUrl = url ?: it.currentUrl,
                                isLoading = true,
                                isWebFullscreen = false,
                                canGoBack = view?.canGoBack() == true,
                                errorMessage = null
                            )
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            val desc = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "เครือข่ายขัดข้อง"
                            carBridge.updateRuntimeState {
                                it.copy(
                                    isLoading = false,
                                    isWebFullscreen = false,
                                    errorMessage = "โหลดหน้าเว็บไม่สำเร็จ ($desc)"
                                )
                            }
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        CookieManager.getInstance().flush()
                        val finalUrl = url ?: initialUrl
                        val title = view?.title?.takeIf { it.isNotBlank() } ?: finalUrl
                        view?.evaluateJavascript(
                            WebAdBlocker.installVideoFullscreenHelperJs(autoFsFlag.get()),
                            null
                        )
                        if (adBlockFlag.get()) {
                            view?.evaluateJavascript(WebAdBlocker.cosmeticAdCleanJs(), null)
                        }
                        view?.evaluateJavascript(
                            WebAdBlocker.installPopupAndOverlayShieldJs(blockPopupsFlag.get() || redirectShieldFlag.get()),
                            null
                        )
                        view?.evaluateJavascript(WebAdBlocker.applyPaneMuteJs(mutedFlag.get()), null)
                        val resumeAt = pendingResumeSec.getAndSet(0L)
                            .takeIf { it > 0L }
                            ?: carBridge.consumePendingResumeSeconds(finalUrl)
                        if (resumeAt > 0L) {
                            view?.evaluateJavascript(WebAdBlocker.resumeVideoAtJs(resumeAt), null)
                        }
                        viewModel.recordCarWebHistory(
                            title = title,
                            url = finalUrl,
                            desktopMode = carBridge.state.value.desktopMode
                        )
                        carBridge.updateRuntimeState {
                            it.copy(
                                currentUrl = finalUrl,
                                currentTitle = title,
                                isLoading = false,
                                canGoBack = view?.canGoBack() == true
                            )
                        }
                    }

                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        if (isReload) return
                        val current = url?.takeIf {
                            it.startsWith("http://", ignoreCase = true) ||
                                it.startsWith("https://", ignoreCase = true)
                        } ?: return
                        val isYouTubeNonWatch = current.contains("youtube.com", ignoreCase = true) &&
                            !current.contains("/watch", ignoreCase = true) &&
                            !current.contains("/shorts", ignoreCase = true)
                        if (isYouTubeNonWatch) {
                            view?.evaluateJavascript(
                                "window.__j5ExitImmersiveFullscreen && window.__j5ExitImmersiveFullscreen();",
                                null
                            )
                        }
                        val title = view?.title?.takeIf { it.isNotBlank() } ?: current
                        view?.evaluateJavascript(WebAdBlocker.applyPaneMuteJs(mutedFlag.get()), null)
                        viewModel.recordCarWebHistory(
                            title = title,
                            url = current,
                            desktopMode = carBridge.state.value.desktopMode
                        )
                        carBridge.updateRuntimeState {
                            it.copy(
                                currentUrl = current,
                                currentTitle = title,
                                isWebFullscreen = if (isYouTubeNonWatch) false else it.isWebFullscreen,
                                canGoBack = view?.canGoBack() == true
                            )
                        }
                    }
                }

                var customView: View? = null
                var customCallback: WebChromeClient.CustomViewCallback? = null

                fun exitHtml5Fullscreen() {
                    customView?.let { fullscreenVideoHolder.removeView(it) }
                    customView = null
                    customCallback?.onCustomViewHidden()
                    customCallback = null
                    fullscreenVideoHolder.visibility = View.GONE
                    visibility = View.VISIBLE
                    carBridge.updateRuntimeState { it.copy(isWebFullscreen = false) }
                    exitHtml5FsAction = null
                    onFullscreenExitHookChanged(null)
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onGeolocationPermissionsShowPrompt(
                        origin: String?,
                        callback: GeolocationPermissions.Callback?
                    ) {
                        if (WebAdBlocker.isTrustedLocationOrigin(origin)) {
                            onRequestLocationPermission { granted ->
                                callback?.invoke(origin, granted, false)
                            }
                        } else {
                            callback?.invoke(origin, false, false)
                        }
                    }

                    override fun onPermissionRequest(request: PermissionRequest?) {
                        val req = request ?: return
                        val protectedMedia = req.resources.filter {
                            it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                        }
                        if (protectedMedia.isNotEmpty()) {
                            req.grant(protectedMedia.toTypedArray())
                        } else {
                            req.deny()
                        }
                    }

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (customView != null) {
                            callback?.onCustomViewHidden()
                            return
                        }
                        customView = view
                        customCallback = callback
                        fullscreenVideoHolder.removeAllViews()
                        if (view != null) {
                            fullscreenVideoHolder.addView(
                                view,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                        fullscreenVideoHolder.visibility = View.VISIBLE
                        this@apply.visibility = View.GONE
                        carBridge.updateRuntimeState { it.copy(isWebFullscreen = true) }
                        val exitHook = { exitHtml5Fullscreen() }
                        exitHtml5FsAction = exitHook
                        onFullscreenExitHookChanged(exitHook)
                    }

                    override fun onHideCustomView() {
                        exitHtml5Fullscreen()
                    }
                }

                loadUrl(initialUrl)
            }

            rootContainer.addView(wv)
            rootContainer.addView(fullscreenVideoHolder)
            webViewInstance = wv
            onWebViewReady(wv)
            rootContainer
        },
        update = { root ->
            // Truly hide WebView with View.GONE when inactive so it never steals touch/focus
            val desired = if (isVisible) View.VISIBLE else View.GONE
            if (root.visibility != desired) {
                root.visibility = desired
            }
        },
        onRelease = { root ->
            exitHtml5FsAction = null
            onFullscreenExitHookChanged(null)
            webViewInstance?.apply {
                stopLoading()
                onPause()
                destroy()
            }
            webViewInstance = null
            root.removeAllViews()
        }
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun TheaterM3uPlayer(
    channel: M3uChannel,
    aspectMode: VideoAspectMode,
    isMuted: Boolean,
    errorMessage: String?,
    autoReconnectEnabled: Boolean,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val carBridge = viewModel.carBridge
    val coroutineScope = rememberCoroutineScope()
    val autoReconnectState = rememberUpdatedState(autoReconnectEnabled)

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    var retryAttempt by remember(channel.id, channel.url) { mutableIntStateOf(0) }
    var reconnectCountdownSec by remember(channel.id, channel.url) { mutableIntStateOf(0) }
    var reconnectJob by remember(channel.id, channel.url) { mutableStateOf<Job?>(null) }
    var isPausedByLifecycle by remember(channel.id, channel.url) { mutableStateOf(false) }

    val isLocalContentUri = remember(channel.url) {
        channel.url.startsWith("content://", ignoreCase = true) ||
            channel.url.startsWith("file://", ignoreCase = true)
    }

    val exoPlayer = remember(channel.id, channel.url) {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val builder = ExoPlayer.Builder(context)
            .setWakeMode(C.WAKE_MODE_NETWORK)

        if (!isLocalContentUri) {
            val headers = mutableMapOf<String, String>()
            channel.referrer?.let { headers["Referer"] = it }
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(channel.userAgent ?: "Mozilla/5.0 (Linux; Android 16) J5PlayM3U/2.2")
                .setAllowCrossProtocolRedirects(true)
                .apply {
                    if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
                }
            builder.setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
        }

        builder.build().apply {
            setAudioAttributes(audioAttrs, !isMuted)
            volume = if (isMuted) 0f else 1f
            setHandleAudioBecomingNoisy(true)
            setMediaItem(MediaItem.fromUri(channel.url))
            prepare()
            playWhenReady = true
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        exoPlayer.setAudioAttributes(audioAttrs, !isMuted)
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    fun triggerImmediateReconnect(resetAttempts: Boolean) {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectCountdownSec = 0
        if (resetAttempts) retryAttempt = 0
        carBridge.updateRuntimeState { it.copy(errorMessage = null, isLoading = true) }
        exoPlayer.seekToDefaultPosition()
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    reconnectJob?.cancel()
                    reconnectJob = null
                    retryAttempt = 0
                    reconnectCountdownSec = 0
                }
                carBridge.updateRuntimeState {
                    it.copy(
                        isLoading = playbackState == Player.STATE_BUFFERING,
                        errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                    )
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                carBridge.updateRuntimeState { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlayerError(error: PlaybackException) {
                val canAutoRetry = autoReconnectState.value &&
                    !isPausedByLifecycle &&
                    StreamReconnectPolicy.isRetryable(error, isLocalContentUri)
                val nextAttempt = retryAttempt + 1
                val delayMs = if (canAutoRetry) StreamReconnectPolicy.nextDelayMs(nextAttempt) else null

                if (delayMs != null) {
                    retryAttempt = nextAttempt
                    carBridge.updateRuntimeState {
                        it.copy(isLoading = true, isPlaying = false, errorMessage = null)
                    }
                    reconnectJob?.cancel()
                    reconnectJob = coroutineScope.launch {
                        val totalSec = (delayMs / 1000L).toInt().coerceAtLeast(1)
                        for (sec in totalSec downTo 1) {
                            reconnectCountdownSec = sec
                            delay(1_000L)
                        }
                        reconnectCountdownSec = 0
                        exoPlayer.seekToDefaultPosition()
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                } else {
                    reconnectJob?.cancel()
                    reconnectJob = null
                    reconnectCountdownSec = 0
                    val msg = if (canAutoRetry && retryAttempt >= StreamReconnectPolicy.MAX_AUTO_RETRIES) {
                        "สัญญาณ ${channel.name} ขาดหาย ลองเชื่อมต่อใหม่ครบ ${StreamReconnectPolicy.MAX_AUTO_RETRIES} ครั้งแล้ว"
                    } else {
                        "เล่น ${channel.name} ไม่ได้ (${error.errorCodeName})"
                    }
                    carBridge.updateRuntimeState {
                        it.copy(
                            isLoading = false,
                            isPlaying = false,
                            errorMessage = msg
                        )
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(exoPlayer) {
        carBridge.commands.collect { cmd ->
            if (cmd is CarCommand.PauseAllPlayback) {
                exoPlayer.pause()
                return@collect
            }
            if (carBridge.state.value.mode != CarDisplayMode.M3U_PLAYER) return@collect
            when (cmd) {
                CarCommand.TogglePlayPause -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                is CarCommand.SeekWebVideo -> {
                    val target = (exoPlayer.currentPosition + cmd.deltaSeconds * 1000L).coerceAtLeast(0L)
                    exoPlayer.seekTo(target)
                }
                CarCommand.WebReload -> {
                    triggerImmediateReconnect(resetAttempts = true)
                }
                is CarCommand.SetAspectMode -> {
                    playerViewRef?.resizeMode = cmd.aspectMode.toResizeMode()
                }
                else -> Unit
            }
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    isPausedByLifecycle = true
                    reconnectJob?.cancel()
                    reconnectJob = null
                    reconnectCountdownSec = 0
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_START -> {
                    isPausedByLifecycle = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            reconnectJob?.cancel()
            reconnectJob = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (playerViewRef?.player === exoPlayer) {
                playerViewRef?.player = null
            }
            exoPlayer.release()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    resizeMode = aspectMode.toResizeMode()
                    playerViewRef = this
                }
            },
            update = { pv ->
                // Rebind new ExoPlayer whenever user switches M3U channel or local video!
                if (pv.player !== exoPlayer) {
                    pv.player = exoPlayer
                }
                val desiredMode = aspectMode.toResizeMode()
                if (pv.resizeMode != desiredMode) {
                    pv.resizeMode = desiredMode
                }
                playerViewRef = pv
            }
        )

        if (reconnectCountdownSec > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
                color = Color(0xEB1E293B),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = EvAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "สัญญาณสะดุด • เชื่อมต่อใหม่อัตโนมัติ ($retryAttempt/${StreamReconnectPolicy.MAX_AUTO_RETRIES}) ใน ${reconnectCountdownSec} วินาที",
                        modifier = Modifier.weight(1f, fill = false),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { triggerImmediateReconnect(resetAttempts = false) }) {
                        Text("ลองทันที", color = EvCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (!errorMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = errorMessage,
                        modifier = Modifier.weight(1f, fill = false),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { triggerImmediateReconnect(resetAttempts = true) }) {
                        Text("ลองใหม่", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun VideoAspectMode.toResizeMode(): Int = when (this) {
    VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
}

private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 16; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
