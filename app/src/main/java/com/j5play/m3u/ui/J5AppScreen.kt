package com.j5play.m3u.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.j5play.m3u.car.AndroidAutoDiagnostics
import com.j5play.m3u.cast.PassengerCastState
import com.j5play.m3u.data.AppSettings
import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.data.CarRuntimeState
import com.j5play.m3u.data.CarUiScale
import com.j5play.m3u.data.CinemaTimeFormat
import com.j5play.m3u.data.ContinueWatchingItem
import com.j5play.m3u.data.LocalVideoItem
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.M3uPlaylistSource
import com.j5play.m3u.data.NightDimmerLevel
import com.j5play.m3u.data.SleepTimerPreset
import com.j5play.m3u.data.SplitPaneRatio
import com.j5play.m3u.data.WebHistoryItem
import com.j5play.m3u.ui.components.ChannelLogoAvatar
import com.j5play.m3u.ui.components.GlassCard
import com.j5play.m3u.ui.components.IconWell
import com.j5play.m3u.ui.components.SectionHeader
import com.j5play.m3u.ui.components.SegmentedPillRow
import com.j5play.m3u.ui.components.SettingRowItem
import com.j5play.m3u.ui.components.StatusPillBadge
import com.j5play.m3u.ui.components.SubtleDivider
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvBlue
import com.j5play.m3u.ui.theme.EvBorderHighlight
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvIndigo
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvSurfaceElevated
import com.j5play.m3u.ui.theme.EvSurfaceHigh
import com.j5play.m3u.ui.theme.EvTextMuted
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.ui.theme.LocalJ5Palette
import com.j5play.m3u.updater.ReleaseUpdateInfo
import com.j5play.m3u.updater.UpdateUiState
import com.j5play.m3u.voice.VoiceAction
import com.j5play.m3u.voice.VoiceCommandParser

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("หน้าหลัก", Icons.Rounded.Home),
    LIBRARY("คลังสื่อ", Icons.Rounded.VideoLibrary),
    EV("EV", Icons.Rounded.Bolt),
    REMOTE("รีโมท", Icons.Rounded.Gamepad),
    SETTINGS("ตั้งค่า", Icons.Rounded.Settings)
}

private enum class LibraryFilter(val label: String) {
    CHANNELS("ช่อง M3U"),
    LOCAL("วิดีโอ"),
    PLAYLISTS("เพลย์ลิสต์")
}

private const val GROUP_FILTER_FAVORITES = "__j5_favorites__"
private const val GROUP_FILTER_RECENT = "__j5_recent__"

private data class QuickPortal(
    val title: String,
    val url: String,
    val tint: Color,
    val icon: ImageVector,
    val desktop: Boolean = false
)

private val homeQuickPortals = listOf(
    QuickPortal("YouTube", "https://m.youtube.com", Color(0xFFFF0033), Icons.Rounded.PlayArrow),
    QuickPortal("Google Maps", "https://www.google.com/maps", Color(0xFF34A853), Icons.Rounded.Map),
    QuickPortal("Spotify", "https://open.spotify.com", Color(0xFF1ED760), Icons.Rounded.MusicNote, desktop = true),
    QuickPortal("YT Music", "https://music.youtube.com", Color(0xFFFF2E55), Icons.Rounded.MusicNote),
    QuickPortal("Viu", "https://www.viu.com", Color(0xFFFBBF24), Icons.Rounded.Movie),
    QuickPortal("iQIYI", "https://www.iq.com", Color(0xFF00CC36), Icons.Rounded.Movie),
    QuickPortal("WeTV", "https://wetv.vip", Color(0xFF38BDF8), Icons.Rounded.Movie),
    QuickPortal("Bilibili", "https://www.bilibili.tv", Color(0xFFFB7299), Icons.Rounded.Movie),
    QuickPortal("TrueID", "https://movie.trueid.net", Color(0xFFEF4444), Icons.Rounded.Movie),
    QuickPortal("Plex", "https://app.plex.tv", Color(0xFFE5A00D), Icons.Rounded.Movie, desktop = true),
    QuickPortal("Thai PBS", "https://www.thaipbs.or.th/live", Color(0xFFF97316), Icons.Rounded.LiveTv),
    QuickPortal("3Plus", "https://ch3plus.com/live", Color(0xFF38BDF8), Icons.Rounded.LiveTv)
)

@Composable
fun J5AppScreen(
    viewModel: MainViewModel,
    onEnterTheaterMode: (CarHubTab) -> Unit = {},
    onPickM3uFile: () -> Unit,
    onPickLocalVideo: () -> Unit = {},
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit = { it(false) },
    onRequestAudioPermission: ((Boolean) -> Unit) -> Unit = { it(false) },
    onLaunchSystemVoiceFallback: ((List<String>) -> Unit) -> Unit = {}
) {
    val bookmarks by viewModel.bookmarks.collectAsState()
    val webHistory by viewModel.webHistory.collectAsState()
    val continueWatching by viewModel.continueWatching.collectAsState()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsState()
    val passengerCastState by viewModel.passengerCastState.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val favoriteChannelIds by viewModel.favoriteChannelIds.collectAsState()
    val recentChannelIds by viewModel.recentChannelIds.collectAsState()
    val localVideos by viewModel.localVideos.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val evProfile by viewModel.evProfile.collectAsState()
    val openEvTabSignal by viewModel.openEvTabSignal.collectAsState()
    val carState by viewModel.carState.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val previewTarget by viewModel.previewTarget.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var showUpdateDialogFor by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    var showPassengerCastDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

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
            viewModel.showToastMessage("🎙️ ${VoiceCommandParser.describeAction(action)}")
            when (action) {
                is VoiceAction.OpenUrl -> {
                    viewModel.sendUrlToCar(action.url, action.desktopMode || settings.defaultDesktopMode, action.title)
                    onEnterTheaterMode(CarHubTab.BROWSER)
                }
                is VoiceAction.SearchYouTube -> {
                    viewModel.searchYouTubeOnCar(action.query)
                    onEnterTheaterMode(CarHubTab.BROWSER)
                }
                is VoiceAction.PlayChannel -> {
                    viewModel.playChannelOnCar(action.channel)
                    onEnterTheaterMode(CarHubTab.VIDEO_LIBRARY)
                }
                VoiceAction.OpenVideoLibrary -> {
                    onEnterTheaterMode(CarHubTab.VIDEO_LIBRARY)
                }
                VoiceAction.OpenServicesHub -> {
                    onEnterTheaterMode(CarHubTab.SERVICES)
                }
                VoiceAction.OpenEvDashboard -> {
                    selectedTab = AppTab.EV
                }
                VoiceAction.OpenEvTripPlanner -> {
                    selectedTab = AppTab.EV
                    viewModel.requestEvDashboardPage(5)
                }
                VoiceAction.OpenEvChargers -> {
                    viewModel.updateSecondaryWebUrl(EV_CHARGER_MAPS_URL)
                    viewModel.updateSecondaryPaneMode(com.j5play.m3u.data.SecondaryPaneMode.WEB2)
                    viewModel.updateSplitScreenEnabled(true)
                    onEnterTheaterMode(CarHubTab.BROWSER)
                }
                VoiceAction.NextChannel -> viewModel.carBridge.playNextChannel()
                VoiceAction.PreviousChannel -> viewModel.carBridge.playPreviousChannel()
                VoiceAction.PausePlayback -> viewModel.carBridge.pauseAllPlayback()
                VoiceAction.ResumePlayback -> viewModel.carBridge.togglePlayPause()
                is VoiceAction.SetSplitScreen -> viewModel.updateSplitScreenEnabled(action.enabled)
                is VoiceAction.SetNightDimmer -> {
                    viewModel.updateNightDimmerLevel(
                        if (action.enabled) NightDimmerLevel.MEDIUM else NightDimmerLevel.OFF
                    )
                }
                is VoiceAction.SetSleepTimer -> viewModel.setSleepTimerMinutes(action.minutes)
                VoiceAction.Reload -> viewModel.carBridge.webReload()
                else -> onEnterTheaterMode(CarHubTab.BROWSER)
            }
        }
    )

    LaunchedEffect(openEvTabSignal) {
        if (openEvTabSignal > 0) {
            selectedTab = AppTab.EV
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    previewTarget?.let { target ->
        PhonePreviewDialog(
            target = target,
            adBlockEnabled = settings.adBlockEnabled,
            blockPopups = settings.blockPopups,
            autoReconnectStreams = settings.autoReconnectStreams,
            onSendWebToCar = { url, desktop, title -> viewModel.sendUrlToCar(url, desktop, title) },
            onSendChannelToCar = { viewModel.playChannelOnCar(it) },
            onDismiss = { viewModel.closePreview() }
        )
    }

    showUpdateDialogFor?.let { releaseInfo ->
        CloudUpdateDialog(
            info = releaseInfo,
            onDownload = {
                showUpdateDialogFor = null
                viewModel.downloadAndInstallUpdate(releaseInfo)
            },
            onDismiss = { showUpdateDialogFor = null }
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

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = EvBgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            val palette = LocalJ5Palette.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.headerBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.linearGradient(listOf(palette.blue, palette.indigo))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "J5PlayM3U",
                                style = MaterialTheme.typography.titleLarge,
                                color = EvTextPrimary
                            )
                            Text(
                                text = "Car Browser & EV Cockpit",
                                style = MaterialTheme.typography.labelSmall,
                                color = EvTextMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.surfaceHigh)
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(50))
                                .clickable { viewModel.toggleEvDashboardLightTheme() }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (evProfile.lightDashboardTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = "สลับโหมดสี",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        StatusPillBadge(
                            text = if (carState.isCarConnected) "เชื่อมต่อจอรถแล้ว" else "พร้อมขึ้นจอรถ",
                            dotColor = if (carState.isCarConnected) EvEmerald else EvCyan
                        )
                    }
                }

                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = EvCyan
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.divider)
                    )
                }
            }
        },
        bottomBar = {
            FloatingGlassBottomBar(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CloudUpdateBanner(
                updateState = updateState,
                onOpenDetails = { showUpdateDialogFor = it },
                onInstallReady = { viewModel.installUpdateFile(it) }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    AppTab.HOME -> HomeTab(
                        bookmarks = bookmarks,
                        webHistory = webHistory,
                        continueWatching = continueWatching,
                        channelCount = channels.size,
                        localVideoCount = localVideos.size,
                        defaultDesktopMode = settings.defaultDesktopMode,
                        adBlockEnabled = settings.adBlockEnabled,
                        blockedAdsCount = carState.blockedAdsCount,
                        onLaunchCarBrowser = { onEnterTheaterMode(it) },
                        onStartVoiceCommand = { voiceController.startVoiceCommand() },
                        onOpenPortal = { url, title, desktop ->
                            viewModel.sendUrlToCar(url, desktop, title)
                            onEnterTheaterMode(CarHubTab.BROWSER)
                        },
                        onResumeContinueWatching = { item ->
                            viewModel.resumeContinueWatching(item)
                            onEnterTheaterMode(CarHubTab.BROWSER)
                        },
                        onDeleteContinueWatching = { viewModel.deleteContinueWatching(it) },
                        onSendUrl = { url, desktop, title ->
                            viewModel.sendUrlToCar(url, desktop, title)
                            onEnterTheaterMode(CarHubTab.BROWSER)
                        },
                        onPreviewUrl = { url, title, desktop -> viewModel.openWebPreview(url, title, desktop) },
                        onAddBookmark = { t, u, c, d -> viewModel.addBookmark(t, u, c, d) },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onSaveHistoryBookmark = { viewModel.saveHistoryAsBookmark(it) },
                        onDeleteHistory = { viewModel.deleteHistoryItem(it) },
                        onClearHistory = { viewModel.clearWebHistory() }
                    )

                    AppTab.LIBRARY -> MediaLibraryTab(
                        playlists = playlists,
                        channels = channels,
                        favoriteChannelIds = favoriteChannelIds,
                        recentChannelIds = recentChannelIds,
                        localVideos = localVideos,
                        activeChannelId = carState.currentChannel?.id,
                        onPickFile = onPickM3uFile,
                        onPickLocalVideo = onPickLocalVideo,
                        onImportUrl = { name, url -> viewModel.importM3uFromUrl(name, url) },
                        onAddSingle = { name, url, group -> viewModel.addSingleChannel(name, url, group) },
                        onRefreshPlaylist = { viewModel.refreshPlaylist(it) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onToggleFavoriteChannel = { viewModel.toggleFavoriteChannel(it) },
                        onPlayChannelInTheater = {
                            viewModel.playChannelOnCar(it)
                            onEnterTheaterMode(CarHubTab.VIDEO_LIBRARY)
                        },
                        onPreviewChannel = { viewModel.openChannelPreview(it) },
                        onPlayLocalVideo = {
                            viewModel.playLocalVideo(it)
                            onEnterTheaterMode(CarHubTab.VIDEO_LIBRARY)
                        },
                        onDeleteLocalVideo = { viewModel.deleteLocalVideo(it) }
                    )

                    AppTab.EV -> EvDashboardScreen(
                        viewModel = viewModel,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenEvChargersMap = {
                            viewModel.updateSecondaryWebUrl(EV_CHARGER_MAPS_URL)
                            viewModel.updateSecondaryPaneMode(com.j5play.m3u.data.SecondaryPaneMode.WEB2)
                            viewModel.updateSplitScreenEnabled(true)
                            onEnterTheaterMode(CarHubTab.BROWSER)
                        },
                        onOpenQuickUrl = { url, title, desktop ->
                            viewModel.sendUrlToCar(url, desktop || settings.defaultDesktopMode, title)
                            onEnterTheaterMode(CarHubTab.BROWSER)
                        },
                        onOpenM3uLibrary = { onEnterTheaterMode(CarHubTab.VIDEO_LIBRARY) },
                        onStartVoiceCommand = { voiceController.startVoiceCommand() },
                        onOpenPassengerCast = { showPassengerCastDialog = true }
                    )

                    AppTab.REMOTE -> CarRemoteTab(
                        carState = carState,
                        splitScreenEnabled = settings.splitScreenEnabled,
                        passengerCastState = passengerCastState,
                        onOpenPassengerCast = { showPassengerCastDialog = true },
                        onOpenTheater = {
                            val target = if (carState.mode == CarDisplayMode.M3U_PLAYER) {
                                CarHubTab.VIDEO_LIBRARY
                            } else {
                                CarHubTab.BROWSER
                            }
                            onEnterTheaterMode(target)
                        },
                        onToggleSplitScreen = {
                            viewModel.updateSplitScreenEnabled(!settings.splitScreenEnabled)
                        },
                        onSwitchWeb = { viewModel.carBridge.switchToWeb() },
                        onSwitchM3u = { viewModel.carBridge.switchToM3uOrFirst() },
                        onBack = { viewModel.carBridge.webBack() },
                        onForward = { viewModel.carBridge.webForward() },
                        onReload = { viewModel.carBridge.webReload() },
                        onHome = { viewModel.carBridge.webHome() },
                        onToggleFullscreen = { viewModel.carBridge.toggleWebFullscreen() },
                        onZoomIn = { viewModel.carBridge.adjustZoom(+15) },
                        onZoomOut = { viewModel.carBridge.adjustZoom(-15) },
                        onResetZoom = { viewModel.carBridge.setZoom(100) },
                        onToggleDesktop = {
                            viewModel.carBridge.openUrl(carState.currentUrl, !carState.desktopMode)
                        },
                        onPrevChannel = { viewModel.carBridge.playPreviousChannel() },
                        onPlayPause = { viewModel.carBridge.togglePlayPause() },
                        onNextChannel = { viewModel.carBridge.playNextChannel() },
                        onCycleAspect = { viewModel.carBridge.cycleAspectMode() }
                    )

                    AppTab.SETTINGS -> SettingsTab(
                        settings = settings,
                        lightThemeEnabled = evProfile.lightDashboardTheme,
                        carState = carState,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        updateState = updateState,
                        onToggleLightTheme = { enabled ->
                            if (enabled != evProfile.lightDashboardTheme) {
                                viewModel.toggleEvDashboardLightTheme()
                            }
                        },
                        onCheckUpdate = { viewModel.checkForCloudUpdate(silent = false) },
                        onDownloadUpdate = { viewModel.downloadAndInstallUpdate(it) },
                        onInstallReady = { viewModel.installUpdateFile(it) },
                        onSaveHomeUrl = { viewModel.updateHomeUrl(it) },
                        onCarUiScaleChanged = { viewModel.updateCarUiScale(it) },
                        onSplitScreenChanged = { viewModel.updateSplitScreenEnabled(it) },
                        onSplitRatioChanged = { viewModel.updateSplitPaneRatio(it) },
                        onNightDimmerChanged = { viewModel.updateNightDimmerLevel(it) },
                        onSleepTimerSelected = { viewModel.setSleepTimerMinutes(it) },
                        onZoomChanged = { viewModel.updateDefaultZoom(it) },
                        onDesktopChanged = { viewModel.updateDefaultDesktopMode(it) },
                        onBlockPopupsChanged = { viewModel.updateBlockPopups(it) },
                        onRedirectShieldChanged = { viewModel.updateRedirectShieldEnabled(it) },
                        onAdBlockChanged = { viewModel.updateAdBlockEnabled(it) },
                        onAutoFullscreenChanged = { viewModel.updateAutoFullscreenVideo(it) },
                        onAutoReconnectChanged = { viewModel.updateAutoReconnectStreams(it) },
                        onRequestLocationPermission = onRequestLocationPermission,
                        onRequestAudioPermission = onRequestAudioPermission,
                        onClearWebsiteData = { viewModel.clearWebsiteDataAndCache() },
                        onNotify = { viewModel.showToastMessage(it) }
                    )
                }
            }
        }
    }
    VoiceAssistantOverlay(controller = voiceController)
    }
}

@Composable
private fun FloatingGlassBottomBar(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val palette = LocalJ5Palette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(EvBgDeep)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            shadowElevation = if (palette.isLight) 4.dp else 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) palette.activeTintBg else Color.Transparent)
                            .clickable { onSelect(tab) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) palette.accent else palette.textMuted,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.accent else palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 1: HOME (Hero Car Browser Launch + Smart Search + Branded Services + Bookmarks/History)
// =========================================================================

@Composable
private fun HomeTab(
    bookmarks: List<BookmarkItem>,
    webHistory: List<WebHistoryItem>,
    continueWatching: List<ContinueWatchingItem>,
    channelCount: Int,
    localVideoCount: Int,
    defaultDesktopMode: Boolean,
    adBlockEnabled: Boolean,
    blockedAdsCount: Int,
    onLaunchCarBrowser: (CarHubTab) -> Unit,
    onStartVoiceCommand: () -> Unit,
    onOpenPortal: (url: String, title: String, desktop: Boolean) -> Unit,
    onResumeContinueWatching: (ContinueWatchingItem) -> Unit,
    onDeleteContinueWatching: (String) -> Unit,
    onSendUrl: (String, Boolean, String?) -> Unit,
    onPreviewUrl: (String, String, Boolean) -> Unit,
    onAddBookmark: (String, String, String, Boolean) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onSaveHistoryBookmark: (WebHistoryItem) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var searchInput by remember { mutableStateOf("") }
    var desktopMode by remember(defaultDesktopMode) { mutableStateOf(defaultDesktopMode) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddBookmarkDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, url, cat, desktop ->
                onAddBookmark(title, url, cat, desktop)
                showAddDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Flagship Car Browser Launcher Card
        item {
            val palette = LocalJ5Palette.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        if (palette.isLight) palette.borderHighlight else EvBorderHighlight,
                        RoundedCornerShape(22.dp)
                    )
                    .clickable { onLaunchCarBrowser(CarHubTab.SERVICES) },
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                shadowElevation = if (palette.isLight) 2.dp else 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (palette.isLight) {
                                Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEFF6FF), Color(0xFFE6F0FE)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFF0F294A), Color(0xFF1A224B), Color(0xFF0C1526)))
                            }
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Car Browser",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary
                                )
                                if (adBlockEnabled) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        color = palette.emeraldSoft,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = EvEmerald,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = if (blockedAdsCount > 0) "AdBlock $blockedAdsCount" else "AdBlock",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EvEmerald,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "YouTube • ทีวี M3U ($channelCount ช่อง) • วิดีโอ ($localVideoCount)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "แตะเพื่อเปิดโหมดเต็มจอสำหรับรถ →",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(palette.blue, palette.indigo))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "เปิด Car Browser",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // Unified Smart Search / URL Pill Bar
        item {
            GlassCard(contentPadding = 12.dp, cornerRadius = 22.dp) {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("ค้นหา YouTube หรือวางลิงก์เว็บ...", color = EvTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EvCyan) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onStartVoiceCommand) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = "สั่งงานด้วยเสียง",
                                    tint = EvCyan,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            if (searchInput.isNotBlank()) {
                                IconButton(onClick = { onSendUrl(searchInput, desktopMode, null) }) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(EvCyan),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "เปิด",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EvCyan.copy(alpha = 0.7f),
                        unfocusedBorderColor = EvBorderSubtle,
                        focusedContainerColor = EvSurfaceElevated,
                        unfocusedContainerColor = EvSurfaceElevated
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchInput.isNotBlank()) onSendUrl(searchInput, desktopMode, null)
                        }
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = desktopMode,
                        onClick = { desktopMode = !desktopMode },
                        leadingIcon = {
                            Icon(Icons.Rounded.DesktopWindows, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Desktop") }
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            val target = searchInput.ifBlank { "https://m.youtube.com" }
                            onPreviewUrl(target, target, desktopMode)
                        }
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("พรีวิว")
                    }
                    Button(
                        onClick = {
                            val target = searchInput.ifBlank { "https://m.youtube.com" }
                            onSendUrl(target, desktopMode, null)
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("เปิดเลย")
                    }
                }
            }
        }

        // Continue Watching Strip (Online Movies & Series)
        if (continueWatching.isNotEmpty()) {
            item {
                SectionHeader(title = "ดูต่อจากที่ค้างไว้")
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    continueWatching.take(5).forEach { cw ->
                        val progress = CinemaTimeFormat.progressFraction(cw.positionSeconds, cw.durationSeconds)
                        GlassCard(
                            contentPadding = 12.dp,
                            cornerRadius = 16.dp,
                            borderColor = EvAmber.copy(alpha = 0.25f),
                            onClick = { onResumeContinueWatching(cw) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconWell(icon = Icons.Rounded.Movie, tint = EvAmber, size = 38.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cw.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EvTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (cw.positionSeconds > 0L) {
                                            "ค้างที่ ${CinemaTimeFormat.formatTimestamp(cw.positionSeconds)}" +
                                                if (cw.durationSeconds > 0L) " / ${CinemaTimeFormat.formatTimestamp(cw.durationSeconds)}" else "" +
                                                " • ${cleanDomain(cw.url)}"
                                        } else {
                                            cleanDomain(cw.url)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EvCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (progress > 0f) {
                                        Spacer(Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = EvAmber,
                                            trackColor = LocalJ5Palette.current.trackBg
                                        )
                                    }
                                }
                                IconButton(onClick = { onResumeContinueWatching(cw) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "ดูต่อ", tint = EvCyan)
                                }
                                IconButton(onClick = { onDeleteContinueWatching(cw.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Streaming & Movie Services Grid (3 rows of 4 clean glass tiles)
        item {
            SectionHeader(title = "หนัง ซีรีส์ และบริการยอดนิยม")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                homeQuickPortals.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { portal ->
                            val palette = LocalJ5Palette.current
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        1.dp,
                                        if (palette.isLight) palette.borderSubtle else portal.tint.copy(alpha = 0.24f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        onOpenPortal(portal.url, portal.title, portal.desktop || desktopMode)
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = if (palette.isLight) palette.surface else EvSurface,
                                shadowElevation = if (palette.isLight) 1.5.dp else 0.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (palette.isLight) {
                                                Brush.verticalGradient(listOf(portal.tint.copy(alpha = 0.08f), palette.surface))
                                            } else {
                                                Brush.verticalGradient(listOf(portal.tint.copy(alpha = 0.16f), EvSurface))
                                            }
                                        )
                                        .padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(portal.tint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = portal.icon,
                                            contentDescription = portal.title,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    Text(
                                        text = portal.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EvTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bookmarks & History Switcher
        item {
            SectionHeader(
                title = if (showHistory) "ประวัติล่าสุด" else "เว็บที่บันทึกไว้",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!showHistory) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showAddDialog = true },
                                color = EvSurfaceHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = EvCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("เพิ่มเว็บ", style = MaterialTheme.typography.labelMedium, color = EvCyan)
                                }
                            }
                        } else if (webHistory.isNotEmpty()) {
                            TextButton(onClick = onClearHistory) {
                                Text("ล้างทั้งหมด", color = EvRose)
                            }
                        }
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            SegmentedPillRow(
                items = listOf(false, true),
                selectedItem = showHistory,
                labelProvider = { isHist ->
                    if (isHist) "ประวัติ (${webHistory.size})" else "Bookmarks (${bookmarks.size})"
                },
                onSelect = { showHistory = it }
            )
        }

        if (!showHistory) {
            items(bookmarks, key = { it.id }) { bm ->
                GlassCard(
                    contentPadding = 12.dp,
                    cornerRadius = 16.dp,
                    onClick = { onOpenPortal(bm.url, bm.title, bm.desktopMode) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconWell(icon = Icons.Rounded.Language, tint = EvCyan, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bm.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = EvTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bm.category} • ${cleanDomain(bm.url)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onPreviewUrl(bm.url, bm.title, bm.desktopMode) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "พรีวิว", tint = EvEmerald)
                        }
                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted)
                        }
                    }
                }
            }
        } else if (webHistory.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp) {
                    Text(
                        text = "ยังไม่มีประวัติการเข้าชม คลิป YouTube และเว็บไซต์ที่เปิดจะแสดงที่นี่โดยอัตโนมัติ",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
            }
        } else {
            items(webHistory, key = { "hist-${it.id}" }) { hist ->
                GlassCard(
                    contentPadding = 12.dp,
                    cornerRadius = 16.dp,
                    onClick = { onOpenPortal(hist.url, hist.title, hist.desktopMode) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconWell(icon = Icons.Rounded.History, tint = EvAmber, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hist.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = EvTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cleanDomain(hist.url),
                                style = MaterialTheme.typography.bodySmall,
                                color = EvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onSaveHistoryBookmark(hist) }) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "บันทึก", tint = EvAmber)
                        }
                        IconButton(onClick = { onDeleteHistory(hist.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

// =========================================================================
// TAB 2: MEDIA LIBRARY (M3U Channels, Local Videos, Playlists)
// =========================================================================

@Composable
private fun MediaLibraryTab(
    playlists: List<M3uPlaylistSource>,
    channels: List<M3uChannel>,
    favoriteChannelIds: Set<String>,
    recentChannelIds: List<String>,
    localVideos: List<LocalVideoItem>,
    activeChannelId: String?,
    onPickFile: () -> Unit,
    onPickLocalVideo: () -> Unit,
    onImportUrl: (name: String, url: String) -> Unit,
    onAddSingle: (name: String, url: String, group: String) -> Unit,
    onRefreshPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onToggleFavoriteChannel: (M3uChannel) -> Unit,
    onPlayChannelInTheater: (M3uChannel) -> Unit,
    onPreviewChannel: (M3uChannel) -> Unit,
    onPlayLocalVideo: (LocalVideoItem) -> Unit,
    onDeleteLocalVideo: (String) -> Unit
) {
    var activeFilter by remember { mutableStateOf(LibraryFilter.CHANNELS) }
    var showImportUrlDialog by remember { mutableStateOf(false) }
    var showAddSingleDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }

    if (showImportUrlDialog) {
        ImportM3uUrlDialog(
            onDismiss = { showImportUrlDialog = false },
            onConfirm = { name, url ->
                onImportUrl(name, url)
                showImportUrlDialog = false
            }
        )
    }

    if (showAddSingleDialog) {
        AddSingleChannelDialog(
            onDismiss = { showAddSingleDialog = false },
            onConfirm = { name, url, group ->
                onAddSingle(name, url, group)
                showAddSingleDialog = false
            }
        )
    }

    val channelById = remember(channels) { channels.associateBy { it.id } }
    val favoriteCount = remember(channels, favoriteChannelIds) {
        channels.count { it.id in favoriteChannelIds }
    }
    val recentChannels = remember(channelById, recentChannelIds) {
        recentChannelIds.mapNotNull { channelById[it] }
    }
    val groups = remember(channels) {
        channels.map { it.group.ifBlank { "ทั่วไป" } }.distinct()
    }
    LaunchedEffect(groups) {
        if (selectedGroup != null &&
            selectedGroup != GROUP_FILTER_FAVORITES &&
            selectedGroup != GROUP_FILTER_RECENT &&
            selectedGroup !in groups
        ) {
            selectedGroup = null
        }
    }
    val filteredChannels = remember(channels, favoriteChannelIds, recentChannels, searchQuery, selectedGroup) {
        val baseList = when (selectedGroup) {
            GROUP_FILTER_FAVORITES -> channels.filter { it.id in favoriteChannelIds }
            GROUP_FILTER_RECENT -> recentChannels
            null -> channels
            else -> channels.filter { it.group.ifBlank { "ทั่วไป" } == selectedGroup }
        }
        baseList.filter { ch ->
            searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.group.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 3 Clean Quick Import Action Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ImportActionTile(
                    icon = Icons.Rounded.Link,
                    tint = EvCyan,
                    label = "ลิงก์ M3U",
                    modifier = Modifier.weight(1f),
                    onClick = { showImportUrlDialog = true }
                )
                ImportActionTile(
                    icon = Icons.Rounded.FileOpen,
                    tint = EvEmerald,
                    label = "ไฟล์ .m3u",
                    modifier = Modifier.weight(1f),
                    onClick = onPickFile
                )
                ImportActionTile(
                    icon = Icons.Rounded.VideoFile,
                    tint = EvAmber,
                    label = "วิดีโอ MP4",
                    modifier = Modifier.weight(1f),
                    onClick = onPickLocalVideo
                )
            }
        }

        // Segmented Filter Bar
        item {
            SegmentedPillRow(
                items = LibraryFilter.entries,
                selectedItem = activeFilter,
                labelProvider = { f ->
                    when (f) {
                        LibraryFilter.CHANNELS -> "ช่องทีวี (${channels.size})"
                        LibraryFilter.LOCAL -> "วิดีโอ (${localVideos.size})"
                        LibraryFilter.PLAYLISTS -> "เพลย์ลิสต์ (${playlists.size})"
                    }
                },
                onSelect = { activeFilter = it }
            )
        }

        when (activeFilter) {
            LibraryFilter.CHANNELS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("ค้นหาช่องทีวี...", color = EvTextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EvCyan) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EvCyan.copy(alpha = 0.6f),
                                unfocusedBorderColor = EvBorderSubtle,
                                focusedContainerColor = EvSurface,
                                unfocusedContainerColor = EvSurface
                            )
                        )
                        Surface(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showAddSingleDialog = true },
                            color = EvSurfaceHigh
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "เพิ่มช่องเดี่ยว", tint = EvCyan)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                            label = { Text("ทั้งหมด") }
                        )
                        FilterChip(
                            selected = selectedGroup == GROUP_FILTER_FAVORITES,
                            onClick = {
                                selectedGroup = if (selectedGroup == GROUP_FILTER_FAVORITES) null else GROUP_FILTER_FAVORITES
                            },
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
                            selected = selectedGroup == GROUP_FILTER_RECENT,
                            onClick = {
                                selectedGroup = if (selectedGroup == GROUP_FILTER_RECENT) null else GROUP_FILTER_RECENT
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("ล่าสุด (${recentChannels.size})") }
                        )
                        if (groups.size > 1) {
                            groups.forEach { grp ->
                                FilterChip(
                                    selected = selectedGroup == grp,
                                    onClick = { selectedGroup = if (selectedGroup == grp) null else grp },
                                    label = { Text(grp) }
                                )
                            }
                        }
                    }
                }

                if (filteredChannels.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 18.dp) {
                            val hint = when (selectedGroup) {
                                GROUP_FILTER_FAVORITES -> "ยังไม่มีช่องโปรด แตะไอคอนดาว ★ หลังชื่อช่องเพื่อปักหมุดไว้ดูด่วนทั้งบนมือถือและจอรถ"
                                GROUP_FILTER_RECENT -> "ยังไม่มีประวัติช่องที่เปิดดูล่าสุด ลองแตะเล่นช่องใดก็ได้เพื่อบันทึก"
                                else -> "ไม่พบช่องทีวีที่ตรงกับคำค้นหา"
                            }
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = EvTextSecondary
                            )
                        }
                    }
                }

                items(filteredChannels, key = { "${selectedGroup ?: "all"}-${it.id}" }) { ch ->
                    val isActive = ch.id == activeChannelId
                    val isFav = ch.id in favoriteChannelIds
                    val palette = LocalJ5Palette.current
                    GlassCard(
                        containerColor = if (isActive) palette.activeTintBg else EvSurface,
                        borderColor = if (isActive) EvBorderHighlight else EvBorderSubtle,
                        contentPadding = 12.dp,
                        cornerRadius = 16.dp,
                        onClick = { onPlayChannelInTheater(ch) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelLogoAvatar(
                                name = ch.name,
                                logoUrl = ch.logoUrl,
                                isActive = isActive,
                                size = 42.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isActive) EvCyan else EvTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ch.group,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EvTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleFavoriteChannel(ch) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFav) "นำออกจากช่องโปรด" else "เพิ่มในช่องโปรด",
                                    tint = if (isFav) EvAmber else EvTextMuted
                                )
                            }
                            IconButton(onClick = { onPreviewChannel(ch) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "พรีวิว", tint = EvEmerald)
                            }
                            IconButton(onClick = { onPlayChannelInTheater(ch) }) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "เล่นเต็มจอ", tint = EvCyan)
                            }
                        }
                    }
                }
            }

            LibraryFilter.LOCAL -> {
                if (localVideos.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IconWell(icon = Icons.Rounded.VideoFile, tint = EvAmber, size = 48.dp, iconSize = 24.dp)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "ยังไม่มีวิดีโอในคลัง",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EvTextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "แตะ 'วิดีโอ MP4' ด้านบนเพื่อเลือกหนังหรือคลิปจากในเครื่อง",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EvTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(localVideos, key = { "lv-${it.id}" }) { vid ->
                        GlassCard(
                            contentPadding = 12.dp,
                            cornerRadius = 16.dp,
                            onClick = { onPlayLocalVideo(vid) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconWell(icon = Icons.Rounded.VideoFile, tint = EvAmber, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = vid.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EvTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { onPlayLocalVideo(vid) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "เล่น", tint = EvEmerald)
                                }
                                IconButton(onClick = { onDeleteLocalVideo(vid.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted)
                                }
                            }
                        }
                    }
                }
            }

            LibraryFilter.PLAYLISTS -> {
                items(playlists, key = { "pl-${it.id}" }) { pl ->
                    GlassCard(contentPadding = 14.dp, cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconWell(icon = Icons.Rounded.VideoLibrary, tint = EvIndigo, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EvTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.channelCount} ช่อง" +
                                        (pl.sourceUrl?.let { " • URL" } ?: pl.localFileName?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EvTextSecondary
                                )
                            }
                            if (pl.sourceUrl != null) {
                                IconButton(onClick = { onRefreshPlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "อัปเดต", tint = EvCyan)
                                }
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportActionTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        contentPadding = 12.dp,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconWell(icon = icon, tint = tint, size = 38.dp, iconSize = 20.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = EvTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =========================================================================
// TAB 3: APPLE TV / TESLA-STYLE CAR REMOTE DECK
// =========================================================================

@Composable
private fun CarRemoteTab(
    carState: CarRuntimeState,
    splitScreenEnabled: Boolean,
    passengerCastState: PassengerCastState,
    onOpenPassengerCast: () -> Unit,
    onOpenTheater: () -> Unit,
    onToggleSplitScreen: () -> Unit,
    onSwitchWeb: () -> Unit,
    onSwitchM3u: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onToggleDesktop: () -> Unit,
    onPrevChannel: () -> Unit,
    onPlayPause: () -> Unit,
    onNextChannel: () -> Unit,
    onCycleAspect: () -> Unit
) {
    val isWeb = carState.mode == CarDisplayMode.WEB

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Now Playing Hero Deck
        val palette = LocalJ5Palette.current
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, if (palette.isLight) palette.borderSubtle else EvBorderHighlight, RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = if (palette.isLight) 2.dp else 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (palette.isLight) {
                            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3F7FD)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF13223D), EvSurface))
                        }
                    )
                    .padding(20.dp)
            ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusPillBadge(
                    text = if (isWeb) "โหมด YouTube / เว็บ" else "โหมดทีวี M3U",
                    dotColor = if (carState.isPlaying || carState.isCarConnected) EvEmerald else EvCyan
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (isWeb) {
                        carState.currentTitle.ifBlank { cleanDomain(carState.currentUrl) }
                    } else {
                        carState.currentChannel?.name ?: "ยังไม่ได้เลือกช่อง"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = EvTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isWeb) cleanDomain(carState.currentUrl) else carState.aspectMode.labelTh,
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(20.dp))

                // Tactile Circular Primary Transport Deck
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    CircleDeckButton(
                        icon = if (isWeb) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.SkipPrevious,
                        contentDescription = "ก่อนหน้า",
                        onClick = if (isWeb) onBack else onPrevChannel
                    )
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(EvCyan, EvIndigo)))
                            .clickable { if (isWeb) onToggleFullscreen() else onPlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isWeb && carState.isWebFullscreen -> Icons.Rounded.FullscreenExit
                                isWeb -> Icons.Rounded.Fullscreen
                                carState.isPlaying -> Icons.Rounded.Pause
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = "ควบคุมหลัก",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    CircleDeckButton(
                        icon = if (isWeb) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.SkipNext,
                        contentDescription = "ถัดไป",
                        onClick = if (isWeb) onForward else onNextChannel
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenTheater,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, EvBorderHighlight)
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("เปิด Car Browser")
                    }
                    OutlinedButton(
                        onClick = onToggleSplitScreen,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (splitScreenEnabled) EvCyan else EvBorderHighlight
                        )
                    ) {
                        Icon(
                            Icons.Rounded.Splitscreen,
                            contentDescription = null,
                            tint = if (splitScreenEnabled) EvCyan else EvTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (splitScreenEnabled) "2 จอ: เปิด" else "แบ่ง 2 จอ",
                            color = if (splitScreenEnabled) EvCyan else EvTextPrimary
                        )
                    }
                }
            }
            }
        }

        // Car Error Alert Banner (surface playback / web errors directly on phone remote)
        carState.errorMessage?.takeIf { it.isNotBlank() }?.let { errMsg ->
            GlassCard(
                contentPadding = 14.dp,
                cornerRadius = 18.dp,
                borderColor = EvRose.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconWell(
                        icon = Icons.Rounded.Warning,
                        tint = EvRose,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "พบข้อผิดพลาดบนหน้าจอรถ",
                            style = MaterialTheme.typography.labelMedium,
                            color = EvRose,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextPrimary
                        )
                    }
                    TextButton(onClick = onReload) {
                        Text("ลองใหม่", color = EvCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Mode Switcher Pill
        SegmentedPillRow(
            items = listOf(CarDisplayMode.WEB, CarDisplayMode.M3U_PLAYER),
            selectedItem = carState.mode,
            labelProvider = { if (it == CarDisplayMode.WEB) "YouTube / เว็บ" else "ทีวี M3U" },
            onSelect = { if (it == CarDisplayMode.WEB) onSwitchWeb() else onSwitchM3u() }
        )

        // Passenger Cast QR Remote Card
        GlassCard(
            contentPadding = 14.dp,
            cornerRadius = 20.dp,
            borderColor = if (passengerCastState.isRunning) EvEmerald.copy(alpha = 0.45f) else EvBorderSubtle,
            onClick = onOpenPassengerCast
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconWell(
                    icon = Icons.Rounded.QrCode2,
                    tint = if (passengerCastState.isRunning) EvEmerald else EvCyan,
                    size = 42.dp,
                    iconSize = 22.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "รีโมทผู้โดยสารผ่าน QR Code",
                        style = MaterialTheme.typography.titleSmall,
                        color = EvTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (passengerCastState.isRunning) {
                            "เปิดอยู่ • PIN ${passengerCastState.pin} • แตะเพื่อแสดง QR Code"
                        } else {
                            "ให้คนนั่งข้าง (iPhone / Android) สแกน QR ส่งคลิปหรือเปลี่ยนช่องขึ้นจอรถ"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (passengerCastState.isRunning) EvEmerald else EvTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = EvTextMuted
                )
            }
        }

        // Quick Controls Grid
        GlassCard(contentPadding = 14.dp, cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RemoteQuickCell(Icons.Rounded.Refresh, "รีโหลด", Modifier.weight(1f), onReload)
                RemoteQuickCell(Icons.Rounded.Home, "หน้าแรก", Modifier.weight(1f), onHome)
                RemoteQuickCell(
                    icon = if (isWeb) Icons.Rounded.DesktopWindows else Icons.Rounded.AspectRatio,
                    label = if (isWeb) (if (carState.desktopMode) "Desktop" else "Mobile") else "สัดส่วนภาพ",
                    modifier = Modifier.weight(1f),
                    onClick = if (isWeb) onToggleDesktop else onCycleAspect
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RemoteQuickCell(Icons.Rounded.ZoomOut, "ย่อเว็บ", Modifier.weight(1f), onZoomOut)
                RemoteQuickCell(Icons.Rounded.Tune, "รีเซ็ต ${carState.webZoomPercent}%", Modifier.weight(1f), onResetZoom)
                RemoteQuickCell(Icons.Rounded.ZoomIn, "ขยายเว็บ", Modifier.weight(1f), onZoomIn)
            }
        }
    }
}

@Composable
private fun CircleDeckButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(EvSurfaceHigh)
            .border(1.dp, EvBorderSubtle, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = EvTextPrimary, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun RemoteQuickCell(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EvSurfaceElevated)
            .border(1.dp, EvBorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = EvCyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = EvTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =========================================================================
// TAB 4: FLAGSHIP GROUPED SETTINGS (Apple / JN-PLAY Settings Style)
// =========================================================================

@Composable
private fun SettingsTab(
    settings: AppSettings,
    lightThemeEnabled: Boolean,
    carState: CarRuntimeState,
    sleepTimerRemainingSec: Long,
    updateState: UpdateUiState,
    onToggleLightTheme: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (ReleaseUpdateInfo) -> Unit,
    onInstallReady: (java.io.File) -> Unit,
    onSaveHomeUrl: (String) -> Unit,
    onCarUiScaleChanged: (CarUiScale) -> Unit,
    onSplitScreenChanged: (Boolean) -> Unit,
    onSplitRatioChanged: (SplitPaneRatio) -> Unit,
    onNightDimmerChanged: (NightDimmerLevel) -> Unit,
    onSleepTimerSelected: (Int) -> Unit,
    onZoomChanged: (Int) -> Unit,
    onDesktopChanged: (Boolean) -> Unit,
    onBlockPopupsChanged: (Boolean) -> Unit,
    onRedirectShieldChanged: (Boolean) -> Unit,
    onAdBlockChanged: (Boolean) -> Unit,
    onAutoFullscreenChanged: (Boolean) -> Unit,
    onAutoReconnectChanged: (Boolean) -> Unit,
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    onRequestAudioPermission: ((Boolean) -> Unit) -> Unit,
    onClearWebsiteData: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var zoomSlider by remember(settings.webZoomPercent) { mutableIntStateOf(settings.webZoomPercent) }
    var showHomeUrlDialog by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var hasGpsPermission by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val diagnosticReport = remember(context) { AndroidAutoDiagnostics.inspect(context) }

    if (showHomeUrlDialog) {
        var input by remember(settings.homeUrl) { mutableStateOf(settings.homeUrl) }
        AlertDialog(
            onDismissRequest = { showHomeUrlDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("หน้าแรกเบราว์เซอร์") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("URL หน้าแรก") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = input.isNotBlank(),
                    onClick = {
                        onSaveHomeUrl(input)
                        showHomeUrlDialog = false
                    }
                ) { Text("บันทึก") }
            },
            dismissButton = {
                TextButton(onClick = { showHomeUrlDialog = false }) { Text("ยกเลิก") }
            }
        )
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("ล้างข้อมูลเว็บไซต์?") },
            text = {
                Text(
                    text = "คุกกี้การล็อกอิน แคชเว็บไซต์ และประวัติการเข้าชมทั้งหมดจะถูกล้างออก (Bookmarks และช่อง M3U ยังอยู่ครบ)",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearWebsiteData()
                        showClearCacheConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EvRose)
                ) { Text("ล้างข้อมูล", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) { Text("ยกเลิก") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Cloud Updater Card
        CloudUpdaterCard(
            updateState = updateState,
            onCheckUpdate = onCheckUpdate,
            onDownloadUpdate = onDownloadUpdate,
            onInstallReady = onInstallReady,
            onOpenReleasesPage = { url ->
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
        )

        // 2. Car Display Scale & Browser Appearance
        SectionHeader(title = "หน้าจอรถยนต์และธีมแอป")
        GlassCard(contentPadding = 16.dp, cornerRadius = 22.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconWell(
                    icon = if (lightThemeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    tint = if (lightThemeEnabled) EvAmber else EvCyan,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "ธีมหน้าตาแอปทั้งระบบ (OEM UI Theme)",
                        style = MaterialTheme.typography.titleSmall,
                        color = EvTextPrimary
                    )
                    Text(
                        text = "โทนขาวมุกสว่างแบบจอรถ EV แท้ หรือโหมดมืดสำหรับขับกลางคืน",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SegmentedPillRow(
                items = listOf(true, false),
                selectedItem = lightThemeEnabled,
                labelProvider = { isLight -> if (isLight) "ขาวมุก OEM (สว่าง)" else "ดำมืด (Obsidian)" },
                onSelect = onToggleLightTheme
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconWell(icon = Icons.Rounded.TextFields, tint = EvCyan, size = 34.dp, iconSize = 18.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "ขนาดการแสดงผลบนจอรถ (Car UI Scale)",
                        style = MaterialTheme.typography.titleSmall,
                        color = EvTextPrimary
                    )
                    Text(
                        text = "ขยายปุ่ม ไอคอน และตัวอักษรให้อ่านง่ายบนจอรถ",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SegmentedPillRow(
                items = CarUiScale.entries,
                selectedItem = settings.carUiScale,
                labelProvider = { it.label },
                onSelect = onCarUiScaleChanged
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ซูมหน้าเว็บ", style = MaterialTheme.typography.bodySmall, color = EvTextSecondary)
                Text("$zoomSlider%", style = MaterialTheme.typography.labelLarge, color = EvCyan)
            }
            Slider(
                value = zoomSlider.toFloat(),
                onValueChange = { zoomSlider = (it.toInt() / 5) * 5 },
                onValueChangeFinished = { onZoomChanged(zoomSlider) },
                valueRange = 75f..200f
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconWell(icon = Icons.Rounded.Splitscreen, tint = EvEmerald, size = 34.dp, iconSize = 18.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "โหมดแบ่ง 2 จอบน–ล่าง (Split View)",
                            style = MaterialTheme.typography.titleSmall,
                            color = EvTextPrimary
                        )
                        Text(
                            text = "เหมาะสำหรับจอแนวตั้ง: บนดู YouTube ล่างเปิด Maps/เว็บ/M3U",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = settings.splitScreenEnabled,
                    onCheckedChange = onSplitScreenChanged
                )
            }
            AnimatedVisibility(visible = settings.splitScreenEnabled) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        text = "สัดส่วนหน้าจอ บน : ล่าง",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    SegmentedPillRow(
                        items = SplitPaneRatio.entries,
                        selectedItem = settings.splitPaneRatio,
                        labelProvider = { it.label },
                        onSelect = onSplitRatioChanged
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconWell(icon = Icons.Rounded.DarkMode, tint = EvAmber, size = 34.dp, iconSize = 18.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "โหมดกลางคืนลดแสงจอ (Night Dimmer)",
                        style = MaterialTheme.typography.titleSmall,
                        color = EvTextPrimary
                    )
                    Text(
                        text = "ลดความจ้าหน้าจอตอนกลางคืนโดยยังแตะควบคุมได้ปกติ",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SegmentedPillRow(
                items = NightDimmerLevel.entries,
                selectedItem = settings.nightDimmerLevel,
                labelProvider = { it.shortLabel },
                onSelect = onNightDimmerChanged
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconWell(icon = Icons.Rounded.Bedtime, tint = EvIndigo, size = 34.dp, iconSize = 18.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "ตั้งเวลาหยุดเล่นอัตโนมัติ (Sleep Timer)",
                        style = MaterialTheme.typography.titleSmall,
                        color = EvTextPrimary
                    )
                    Text(
                        text = if (sleepTimerRemainingSec > 0L) {
                            "กำลังนับถอยหลัง: เหลืออีก ${CinemaTimeFormat.formatTimestamp(sleepTimerRemainingSec)}"
                        } else {
                            "หยุดเล่นหนัง/YouTube/ทีวีอัตโนมัติเมื่อครบเวลาพักผ่อน"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sleepTimerRemainingSec > 0L) EvCyan else EvTextSecondary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SleepTimerPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = preset == SleepTimerPreset.OFF && sleepTimerRemainingSec == 0L,
                        onClick = { onSleepTimerSelected(preset.minutes) },
                        label = { Text(preset.label) }
                    )
                }
            }
        }

        // 3. Grouped Browser Preferences (Apple Settings style)
        SectionHeader(title = "เบราว์เซอร์และความเป็นส่วนตัว")
        GlassCard(contentPadding = 0.dp, cornerRadius = 22.dp) {
            SettingRowItem(
                icon = Icons.Rounded.Home,
                iconTint = EvCyan,
                title = "หน้าแรกเว็บไซต์",
                subtitle = cleanDomain(settings.homeUrl),
                onClick = { showHomeUrlDialog = true },
                trailing = {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = EvTextMuted)
                }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.DesktopWindows,
                iconTint = EvBlue,
                title = "เปิดเว็บโหมด Desktop เป็นค่าเริ่มต้น",
                trailing = { Switch(checked = settings.defaultDesktopMode, onCheckedChange = onDesktopChanged) }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Fullscreen,
                iconTint = EvIndigo,
                title = "เต็มจอวิดีโออัตโนมัติ",
                subtitle = "ขยายคลิป YouTube เต็มจอเมื่อเริ่มเล่น",
                trailing = { Switch(checked = settings.autoFullscreenVideo, onCheckedChange = onAutoFullscreenChanged) }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Sync,
                iconTint = EvCyan,
                title = "เชื่อมต่อสตรีม M3U ใหม่อัตโนมัติ",
                subtitle = "ลองเชื่อมต่อใหม่อัตโนมัติสูงสุด 5 ครั้งเมื่อเน็ตสะดุด",
                trailing = { Switch(checked = settings.autoReconnectStreams, onCheckedChange = onAutoReconnectChanged) }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Shield,
                iconTint = EvEmerald,
                title = "ตัวกรองโฆษณาเว็บ (AdBlock)",
                subtitle = "บล็อกแล้ว ${carState.blockedAdsCount} รายการ",
                trailing = { Switch(checked = settings.adBlockEnabled, onCheckedChange = onAdBlockChanged) }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Security,
                iconTint = EvEmerald,
                title = "เกราะกันเด้งออกนอกเว็บดูหนัง (Redirect Shield)",
                subtitle = "บล็อกป๊อปอัปแฝงและลิงก์พาหลุดหน้า (บล็อกแล้ว ${carState.blockedRedirectsCount} ครั้ง)",
                trailing = { Switch(checked = settings.redirectShieldEnabled, onCheckedChange = onRedirectShieldChanged) }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Block,
                iconTint = EvAmber,
                title = "บล็อกป๊อปอัปและหน้าต่างเด้งใหม่",
                trailing = { Switch(checked = settings.blockPopups, onCheckedChange = onBlockPopupsChanged) }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.MyLocation,
                iconTint = if (hasGpsPermission) EvEmerald else EvAmber,
                title = "สิทธิ์ GPS สำหรับ Google Maps เว็บ",
                subtitle = if (hasGpsPermission) {
                    "อนุญาตแล้ว — จอล่างจับตำแหน่งรถปัจจุบันได้ทันที"
                } else {
                    "แตะเพื่ออนุญาตให้แผนที่จอล่างจับพิกัด GPS ของคุณ"
                },
                onClick = {
                    onRequestLocationPermission { granted ->
                        hasGpsPermission = granted
                        onNotify(
                            if (granted) "เปิดสิทธิ์ GPS สำหรับ Google Maps เว็บแล้ว"
                            else "ยังไม่ได้รับอนุญาตสิทธิ์ตำแหน่ง (Location)"
                        )
                    }
                },
                trailing = {
                    Text(
                        text = if (hasGpsPermission) "เปิดอยู่" else "อนุญาต",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasGpsPermission) EvEmerald else EvCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Bolt,
                iconTint = EvEmerald,
                title = "ตั้งค่าไม่จำกัดแบต (จับทริป GPS ตอนขับเกียร์ D)",
                subtitle = "แนะนำตั้งค่าแอป J5PlayM3U เป็น \"ไม่จำกัด\" เพื่อให้ GPS เบื้องหลังทำงานต่อเนื่องไม่หลุดบน Android 16",
                onClick = {
                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val ok = runCatching { context.startActivity(intent) }.isSuccess
                    if (!ok) {
                        val fallback = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(fallback) }
                    }
                },
                trailing = {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = EvTextMuted)
                }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Mic,
                iconTint = if (hasMicPermission) EvEmerald else EvCyan,
                title = "สิทธิ์ไมโครโฟนสำหรับสั่งงานด้วยเสียง",
                subtitle = if (hasMicPermission) {
                    "อนุญาตแล้ว — พูด \"เปิด YouTube\" หรือค้นหาคลิปบนจอรถได้ทันที"
                } else {
                    "แตะเพื่ออนุญาตสิทธิ์ไมโครโฟนสำหรับปุ่มสั่งงานด้วยเสียง"
                },
                onClick = {
                    onRequestAudioPermission { granted ->
                        hasMicPermission = granted
                        onNotify(
                            if (granted) "เปิดสิทธิ์ไมโครโฟนสำหรับสั่งงานด้วยเสียงแล้ว"
                            else "ยังไม่ได้รับอนุญาตสิทธิ์ไมโครโฟน"
                        )
                    }
                },
                trailing = {
                    Text(
                        text = if (hasMicPermission) "เปิดอยู่" else "อนุญาต",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasMicPermission) EvEmerald else EvCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.Navigation,
                iconTint = Color(0xFF60A5FA),
                title = "เปิดแอป Google Maps ตัวจริง",
                subtitle = "สลับไปยังแอปนำทาง Google Maps",
                onClick = {
                    if (!launchNativeGoogleMaps(context)) {
                        onNotify("ไม่พบแอป Google Maps ในเครื่อง")
                    }
                },
                trailing = {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = EvTextMuted)
                }
            )
            SubtleDivider()
            SettingRowItem(
                icon = Icons.Rounded.CleaningServices,
                iconTint = EvRose,
                title = "ล้างข้อมูลเว็บไซต์ คุกกี้ และแคช",
                titleColor = EvRose,
                onClick = { showClearCacheConfirm = true }
            )
        }

        // 4. Android Auto Connection Helper & Collapsible Diagnostics
        SectionHeader(title = "การเชื่อมต่อ Android Auto")
        GlassCard(contentPadding = 16.dp, cornerRadius = 22.dp) {
            Text(
                text = "1. เปิด Developer settings ใน Android Auto → ติ๊ก Unknown sources\n" +
                    "2. เข้า Customize launcher → ติ๊กเปิด J5PlayM3U\n" +
                    "3. จอดรถเข้าเกียร์ P แล้วเปิด J5PlayM3U บนหน้าจอรถ",
                style = MaterialTheme.typography.bodySmall,
                color = EvTextSecondary
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${AndroidAutoDiagnostics.ANDROID_AUTO_PACKAGE}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("ล้างแคช Android Auto")
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EvBorderSubtle)
                ) {
                    Text("ตั้งค่าเครื่อง")
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDiagnostics = !showDiagnostics }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ข้อมูลตรวจสอบระบบ (${diagnosticReport.androidVersionLabel})",
                    style = MaterialTheme.typography.labelLarge,
                    color = EvTextMuted
                )
                Icon(
                    imageVector = if (showDiagnostics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = EvTextMuted
                )
            }

            AnimatedVisibility(visible = showDiagnostics) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "• ระบบ: ${diagnosticReport.androidVersionLabel} (API ${diagnosticReport.sdkInt})\n" +
                            "• Android Auto: ${diagnosticReport.androidAutoVersion ?: "ไม่พบ"}\n" +
                            "• โหมดจอรถ (CAR_LAUNCHER): ${if (diagnosticReport.parkedCarLauncherRegistered) "พร้อมใช้งาน" else "ไม่พบ"}\n" +
                            "• แหล่งติดตั้ง: ${if (diagnosticReport.isInstalledFromPlayStore) "Google Play" else "APK (${diagnosticReport.installerPackage ?: "sideload"})"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val summary = diagnosticReport.toPlainSummary(
                                isCarConnected = carState.isCarConnected,
                                surfaceInfo = carState.surfaceInfo,
                                errorMessage = carState.errorMessage
                            )
                            cm?.setPrimaryClip(ClipData.newPlainText("J5PlayM3U Diagnostic", summary))
                            onNotify("คัดลอกข้อมูลตรวจสอบแล้ว")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("คัดลอกผลตรวจสอบ")
                    }
                }
            }
        }

        // Compact Safety Footer
        Text(
            text = "เพื่อความปลอดภัย กรุณารับชมวิดีโอเฉพาะขณะจอดรถ (เกียร์ P) หรือระหว่างรอชาร์จไฟเท่านั้น",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = EvTextMuted
        )
        Spacer(Modifier.height(6.dp))
    }
}

// =========================================================================
// CLEAN DIALOGS & HELPERS
// =========================================================================

@Composable
private fun AddBookmarkDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String, category: String, desktopMode: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("วิดีโอ") }
    var desktopMode by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("เพิ่มเว็บโปรด") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("ชื่อเว็บ") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL (เช่น https://...)") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("หมวดหมู่") }, singleLine = true)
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
                onClick = { onConfirm(title, url, category, desktopMode) }
            ) { Text("บันทึก") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
private fun ImportM3uUrlDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("นำเข้าเพลย์ลิสต์ M3U") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ชื่อเพลย์ลิสต์ (ไม่บังคับ)") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("ลิงก์ .m3u หรือ .m3u8") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = url.isNotBlank(),
                onClick = { onConfirm(name, url) }
            ) { Text("นำเข้า") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
private fun AddSingleChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, group: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("ช่องที่เพิ่มเอง") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("เพิ่มช่องสตรีมเดี่ยว") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ชื่อช่อง") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL สตรีม (.m3u8 / HTTP)") }, singleLine = true)
                OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("หมวดหมู่") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = url.isNotBlank(),
                onClick = { onConfirm(name, url, group) }
            ) { Text("เพิ่มช่อง") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

private fun cleanDomain(url: String): String {
    return url.removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .substringBefore('/')
        .ifBlank { url }
}
