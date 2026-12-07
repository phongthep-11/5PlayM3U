package com.j5play.m3u.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.j5play.m3u.BuildConfig
import com.j5play.m3u.car.AndroidAutoDiagnostics
import com.j5play.m3u.data.AppSettings
import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.data.CarRuntimeState
import com.j5play.m3u.data.CarUiScale
import com.j5play.m3u.data.LocalVideoItem
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.M3uPlaylistSource
import com.j5play.m3u.data.WebHistoryItem
import com.j5play.m3u.updater.AppUpdateManager
import com.j5play.m3u.updater.ReleaseUpdateInfo
import com.j5play.m3u.updater.UpdateUiState
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvSurfaceHigh
import com.j5play.m3u.ui.theme.EvTextSecondary

private enum class AppTab(val label: String) {
    WEB("เว็บ / YouTube"),
    M3U("ช่อง M3U"),
    REMOTE("รีโมทจอรถ"),
    GUIDE("ตั้งค่า & คู่มือ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun J5AppScreen(
    viewModel: MainViewModel,
    onEnterTheaterMode: (CarHubTab) -> Unit = {},
    onPickM3uFile: () -> Unit,
    onPickLocalVideo: () -> Unit = {}
) {
    val bookmarks by viewModel.bookmarks.collectAsState()
    val webHistory by viewModel.webHistory.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val localVideos by viewModel.localVideos.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val carState by viewModel.carState.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val previewTarget by viewModel.previewTarget.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var selectedTab by remember { mutableStateOf(AppTab.WEB) }
    var showUpdateDialogFor by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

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

    Scaffold(
        containerColor = EvBgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = EvCyan,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "J5PlayM3U",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Android Auto YouTube & IPTV • ใช้ขณะจอดรถ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EvTextSecondary
                                )
                            }
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = { onEnterTheaterMode(CarHubTab.SERVICES) },
                            modifier = Modifier.padding(end = 8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Car Browser", style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EvSurface)
                )
                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = EvCyan
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = EvSurface) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.WEB,
                    onClick = { selectedTab = AppTab.WEB },
                    icon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                    label = { Text(AppTab.WEB.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.M3U,
                    onClick = { selectedTab = AppTab.M3U },
                    icon = { Icon(Icons.Rounded.LiveTv, contentDescription = null) },
                    label = { Text(AppTab.M3U.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.REMOTE,
                    onClick = { selectedTab = AppTab.REMOTE },
                    icon = { Icon(Icons.Rounded.Gamepad, contentDescription = null) },
                    label = { Text(AppTab.REMOTE.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.GUIDE,
                    onClick = { selectedTab = AppTab.GUIDE },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text(AppTab.GUIDE.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CarStatusBanner(
                carState = carState,
                onPlayPause = { viewModel.carBridge.togglePlayPause() },
                onBack = { viewModel.carBridge.webBack() },
                onReload = { viewModel.carBridge.webReload() }
            )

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
                    AppTab.WEB -> WebBookmarksTab(
                        bookmarks = bookmarks,
                        webHistory = webHistory,
                        defaultDesktopMode = settings.defaultDesktopMode,
                        blockedAdsCount = carState.blockedAdsCount,
                        adBlockEnabled = settings.adBlockEnabled,
                        onSearchYouTube = { viewModel.searchYouTubeOnCar(it) },
                        onPreviewYouTubeSearch = { viewModel.previewYouTubeSearch(it) },
                        onSendUrl = { url, desktop, title -> viewModel.sendUrlToCar(url, desktop, title) },
                        onPreviewUrl = { url, title, desktop -> viewModel.openWebPreview(url, title, desktop) },
                        onAddBookmark = { t, u, c, d -> viewModel.addBookmark(t, u, c, d) },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onSaveHistoryBookmark = { viewModel.saveHistoryAsBookmark(it) },
                        onDeleteHistory = { viewModel.deleteHistoryItem(it) },
                        onClearHistory = { viewModel.clearWebHistory() }
                    )

                    AppTab.M3U -> M3uPlaylistsTab(
                        playlists = playlists,
                        channels = channels,
                        localVideos = localVideos,
                        activeChannelId = carState.currentChannel?.id,
                        onPickFile = onPickM3uFile,
                        onPickLocalVideo = onPickLocalVideo,
                        onImportUrl = { name, url -> viewModel.importM3uFromUrl(name, url) },
                        onAddSingle = { name, url, group -> viewModel.addSingleChannel(name, url, group) },
                        onRefreshPlaylist = { viewModel.refreshPlaylist(it) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onPlayChannelOnCar = { viewModel.playChannelOnCar(it) },
                        onPreviewChannel = { viewModel.openChannelPreview(it) },
                        onPlayLocalVideo = {
                            viewModel.playLocalVideo(it)
                            onEnterTheaterMode(CarHubTab.VIDEO_LIBRARY)
                        },
                        onDeleteLocalVideo = { viewModel.deleteLocalVideo(it) }
                    )

                    AppTab.REMOTE -> CarRemoteTab(
                        carState = carState,
                        onSwitchWeb = { viewModel.carBridge.switchToWeb() },
                        onSwitchM3u = { viewModel.carBridge.switchToM3uOrFirst() },
                        onBack = { viewModel.carBridge.webBack() },
                        onForward = { viewModel.carBridge.webForward() },
                        onReload = { viewModel.carBridge.webReload() },
                        onHome = { viewModel.carBridge.webHome() },
                        onToggleFullscreen = { viewModel.carBridge.toggleWebFullscreen() },
                        onZoomIn = { viewModel.carBridge.adjustZoom(+15) },
                        onZoomOut = { viewModel.carBridge.adjustZoom(-15) },
                        onToggleDesktop = {
                            viewModel.carBridge.openUrl(carState.currentUrl, !carState.desktopMode)
                        },
                        onPrevChannel = { viewModel.carBridge.playPreviousChannel() },
                        onPlayPause = { viewModel.carBridge.togglePlayPause() },
                        onNextChannel = { viewModel.carBridge.playNextChannel() },
                        onCycleAspect = { viewModel.carBridge.cycleAspectMode() }
                    )

                    AppTab.GUIDE -> SettingsAndGuideTab(
                        settings = settings,
                        carState = carState,
                        updateState = updateState,
                        onCheckUpdate = { viewModel.checkForCloudUpdate(silent = false) },
                        onDownloadUpdate = { viewModel.downloadAndInstallUpdate(it) },
                        onInstallReady = { viewModel.installUpdateFile(it) },
                        onSaveHomeUrl = { viewModel.updateHomeUrl(it) },
                        onCarUiScaleChanged = { viewModel.updateCarUiScale(it) },
                        onZoomChanged = { viewModel.updateDefaultZoom(it) },
                        onDesktopChanged = { viewModel.updateDefaultDesktopMode(it) },
                        onBlockPopupsChanged = { viewModel.updateBlockPopups(it) },
                        onAdBlockChanged = { viewModel.updateAdBlockEnabled(it) },
                        onAutoFullscreenChanged = { viewModel.updateAutoFullscreenVideo(it) },
                        onClearWebsiteData = { viewModel.clearWebsiteDataAndCache() },
                        onNotify = { viewModel.showToastMessage(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CarStatusBanner(
    carState: CarRuntimeState,
    onPlayPause: () -> Unit,
    onBack: () -> Unit,
    onReload: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = EvSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (carState.isCarConnected) EvEmerald else EvAmber)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (carState.isCarConnected) {
                            "เชื่อมต่อจอรถแล้ว (${carState.surfaceInfo})"
                        } else {
                            "พร้อมใช้งาน • รอเชื่อมต่อ Android Auto"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (carState.isCarConnected) EvEmerald else EvAmber,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val nowPlaying = when (carState.mode) {
                        CarDisplayMode.WEB -> "เว็บ: ${carState.currentTitle.ifBlank { carState.currentUrl }}"
                        CarDisplayMode.M3U_PLAYER -> "M3U: ${carState.currentChannel?.name ?: "ยังไม่ได้เลือกช่อง"}"
                    }
                    Text(
                        text = nowPlaying,
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (carState.mode == CarDisplayMode.M3U_PLAYER) {
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            imageVector = if (carState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "เล่น/หยุด",
                            tint = EvCyan
                        )
                    }
                } else {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ย้อนกลับ", tint = EvCyan)
                    }
                }
                IconButton(onClick = onReload) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "รีโหลด", tint = EvCyan)
                }
            }
            if (!carState.errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ข้อผิดพลาดจอรถ: ${carState.errorMessage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =========================================================================
// TAB 1: WEB & YOUTUBE BOOKMARKS
// =========================================================================

@Composable
private fun WebBookmarksTab(
    bookmarks: List<BookmarkItem>,
    webHistory: List<WebHistoryItem>,
    defaultDesktopMode: Boolean,
    blockedAdsCount: Int,
    adBlockEnabled: Boolean,
    onSearchYouTube: (String) -> Unit,
    onPreviewYouTubeSearch: (String) -> Unit,
    onSendUrl: (String, Boolean, String?) -> Unit,
    onPreviewUrl: (String, String, Boolean) -> Unit,
    onAddBookmark: (String, String, String, Boolean) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onSaveHistoryBookmark: (WebHistoryItem) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var youtubeQuery by remember { mutableStateOf("") }
    var quickUrl by remember { mutableStateOf("https://m.youtube.com") }
    var desktopMode by remember(defaultDesktopMode) { mutableStateOf(defaultDesktopMode) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showHistorySection by remember { mutableStateOf(false) }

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
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // YouTube Quick Search Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EvSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ค้นหา YouTube ส่งขึ้นจอรถ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = EvCyan
                        )
                        if (adBlockEnabled) {
                            Surface(
                                color = Color(0xFF0E3346),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = EvEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "AdBlock ($blockedAdsCount)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EvEmerald
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = youtubeQuery,
                        onValueChange = { youtubeQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("พิมพ์ชื่อคลิป เพลง หรือช่อง YouTube...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSearchYouTube(youtubeQuery) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ค้นหาขึ้นจอรถ")
                        }
                        OutlinedButton(onClick = { onPreviewYouTubeSearch(youtubeQuery) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("พรีวิว")
                        }
                    }
                }
            }
        }

        // Direct URL Launcher Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EvSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "เปิดลิงก์เว็บโดยตรง",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = quickUrl,
                        onValueChange = { quickUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ลิงก์ URL (เช่น m.youtube.com)") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "โหมดหน้าเว็บ Desktop",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EvTextSecondary
                        )
                        Switch(checked = desktopMode, onCheckedChange = { desktopMode = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSendUrl(quickUrl, desktopMode, null) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ส่งขึ้นจอรถ")
                        }
                        OutlinedButton(
                            onClick = { onPreviewUrl(quickUrl, quickUrl, desktopMode) }
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("พรีวิว")
                        }
                    }
                }
            }
        }

        // Switcher between Bookmarks and History
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showHistorySection,
                        onClick = { showHistorySection = false },
                        label = { Text("Bookmarks (${bookmarks.size})") }
                    )
                    FilterChip(
                        selected = showHistorySection,
                        onClick = { showHistorySection = true },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("ประวัติ (${webHistory.size})") }
                    )
                }
                if (!showHistorySection) {
                    FilledTonalButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("เพิ่ม")
                    }
                } else if (webHistory.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text("ล้างประวัติ")
                    }
                }
            }
        }

        if (!showHistorySection) {
            items(bookmarks, key = { it.id }) { bm ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = EvSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = bm.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = EvSurfaceHigh,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = bm.category,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EvCyan
                                    )
                                }
                            }
                            Text(
                                text = bm.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = EvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onPreviewUrl(bm.url, bm.title, bm.desktopMode) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "พรีวิวบนมือถือ", tint = EvEmerald)
                        }
                        IconButton(onClick = { onSendUrl(bm.url, bm.desktopMode, bm.title) }) {
                            Icon(Icons.Rounded.Cast, contentDescription = "ส่งขึ้นจอรถ", tint = EvCyan)
                        }
                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextSecondary)
                        }
                    }
                }
            }
        } else if (webHistory.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EvSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "ยังไม่มีประวัติการเข้าชม เว็บและคลิป YouTube ที่คุณเปิดจะถูกบันทึกไว้อัตโนมัติที่นี่",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
            }
        } else {
            items(webHistory, key = { "hist-${it.id}" }) { hist ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = EvSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hist.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = hist.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = EvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onSaveHistoryBookmark(hist) }) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "บันทึกเป็น Bookmark", tint = EvAmber)
                        }
                        IconButton(onClick = { onSendUrl(hist.url, hist.desktopMode, hist.title) }) {
                            Icon(Icons.Rounded.Cast, contentDescription = "ส่งขึ้นจอรถ", tint = EvCyan)
                        }
                        IconButton(onClick = { onDeleteHistory(hist.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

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
        title = { Text("เพิ่มเว็บ Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ชื่อเว็บ (เช่น YouTube)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (เช่น https://...)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("หมวดหมู่") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("เปิดแบบ Desktop Mode")
                    Switch(checked = desktopMode, onCheckedChange = { desktopMode = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, url, category, desktopMode) },
                enabled = url.isNotBlank()
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

// =========================================================================
// TAB 2: M3U PLAYLISTS & CHANNELS
// =========================================================================

@Composable
private fun M3uPlaylistsTab(
    playlists: List<M3uPlaylistSource>,
    channels: List<M3uChannel>,
    localVideos: List<LocalVideoItem>,
    activeChannelId: String?,
    onPickFile: () -> Unit,
    onPickLocalVideo: () -> Unit,
    onImportUrl: (name: String, url: String) -> Unit,
    onAddSingle: (name: String, url: String, group: String) -> Unit,
    onRefreshPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayChannelOnCar: (M3uChannel) -> Unit,
    onPreviewChannel: (M3uChannel) -> Unit,
    onPlayLocalVideo: (LocalVideoItem) -> Unit,
    onDeleteLocalVideo: (String) -> Unit
) {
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

    val groups = remember(channels) {
        channels.map { it.group.ifBlank { "ทั่วไป" } }.distinct()
    }
    LaunchedEffect(groups) {
        if (selectedGroup != null && selectedGroup !in groups) {
            selectedGroup = null
        }
    }
    val filteredChannels = remember(channels, searchQuery, selectedGroup) {
        channels.filter { ch ->
            val matchGroup = selectedGroup == null || ch.group == selectedGroup
            val matchQuery = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.group.contains(searchQuery, ignoreCase = true)
            matchGroup && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EvSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "นำเข้าเพลย์ลิสต์ M3U / IPTV",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showImportUrlDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ใส่ลิงก์ M3U")
                        }
                        FilledTonalButton(
                            onClick = onPickFile,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ไฟล์ .m3u")
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddSingleDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("เพิ่มช่องสตรีมเดี่ยว (.m3u8 / HTTP)")
                    }
                    OutlinedButton(
                        onClick = onPickLocalVideo,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("นำเข้าไฟล์วิดีโอจากเครื่อง (MP4 / MKV)")
                    }
                }
            }
        }

        if (localVideos.isNotEmpty()) {
            item {
                Text(
                    text = "คลังวิดีโอในเครื่อง (${localVideos.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = EvTextSecondary
                )
            }
            items(localVideos, key = { "localvid-${it.id}" }) { vid ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = EvSurface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = EvCyan)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = vid.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { onPlayLocalVideo(vid) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "เล่น", tint = EvEmerald)
                        }
                        IconButton(onClick = { onDeleteLocalVideo(vid.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextSecondary)
                        }
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            item {
                Text(
                    text = "เพลย์ลิสต์ที่บันทึกไว้ (${playlists.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = EvTextSecondary
                )
            }
            items(playlists, key = { "pl-${it.id}" }) { pl ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = EvSurfaceHigh),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pl.channelCount} ช่อง" +
                                    (pl.sourceUrl?.let { " • URL" } ?: pl.localFileName?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = EvTextSecondary
                            )
                        }
                        if (pl.sourceUrl != null) {
                            IconButton(onClick = { onRefreshPlaylist(pl.id) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "รีเฟรช", tint = EvCyan)
                            }
                        }
                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextSecondary)
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ค้นหาช่อง (${channels.size} ช่อง)") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }
            )
        }

        if (groups.size > 1) {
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
                        label = { Text("ทั้งหมด (${channels.size})") }
                    )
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

        items(filteredChannels, key = { it.id }) { ch ->
            val isActive = ch.id == activeChannelId
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isActive) Color(0xFF123247) else EvSurface
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) EvCyan else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${ch.group} • ${ch.url}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onPreviewChannel(ch) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "พรีวิวบนมือถือ", tint = EvEmerald)
                    }
                    IconButton(onClick = { onPlayChannelOnCar(ch) }) {
                        Icon(Icons.Rounded.Cast, contentDescription = "ส่งขึ้นจอรถ", tint = EvCyan)
                    }
                }
            }
        }
    }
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
        title = { Text("นำเข้าเพลย์ลิสต์จากลิงก์ M3U") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ชื่อเพลย์ลิสต์ (ไม่บังคับ)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("ลิงก์ .m3u หรือ .m3u8") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, url) },
                enabled = url.isNotBlank()
            ) { Text("ดาวน์โหลด & นำเข้า") }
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
        title = { Text("เพิ่มช่องสตรีมเดี่ยว") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ชื่อช่อง") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL สตรีม (.m3u8 / .mp4 / .ts)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text("หมวดหมู่") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, url, group) },
                enabled = url.isNotBlank()
            ) { Text("เพิ่มช่อง") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

// =========================================================================
// TAB 3: CAR REMOTE CONTROL
// =========================================================================

@Composable
private fun CarRemoteTab(
    carState: CarRuntimeState,
    onSwitchWeb: () -> Unit,
    onSwitchM3u: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onToggleDesktop: () -> Unit,
    onPrevChannel: () -> Unit,
    onPlayPause: () -> Unit,
    onNextChannel: () -> Unit,
    onCycleAspect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = EvSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "สลับโหมดบนหน้าจอรถ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isWeb = carState.mode == CarDisplayMode.WEB
                    if (isWeb) {
                        Button(onClick = onSwitchWeb, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Language, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("เว็บ / YouTube")
                        }
                        OutlinedButton(onClick = onSwitchM3u, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ทีวี M3U")
                        }
                    } else {
                        OutlinedButton(onClick = onSwitchWeb, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Language, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("เว็บ / YouTube")
                        }
                        Button(onClick = onSwitchM3u, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ทีวี M3U")
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = EvSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ควบคุมตัวเล่นวิดีโอ / ช่อง M3U",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = onPrevChannel, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = null)
                        Text(" ก่อนหน้า")
                    }
                    Button(onClick = onPlayPause, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (carState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Text(if (carState.isPlaying) " หยุด" else " เล่น")
                    }
                    FilledTonalButton(onClick = onNextChannel, modifier = Modifier.weight(1f)) {
                        Text("ถัดไป ")
                        Icon(Icons.Rounded.SkipNext, contentDescription = null)
                    }
                }
                OutlinedButton(
                    onClick = onCycleAspect,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AspectRatio, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("สัดส่วนภาพ: ${carState.aspectMode.labelTh}")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = EvSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ควบคุมเบราว์เซอร์เว็บ (Zoom: ${carState.webZoomPercent}% • บล็อกโฆษณาแล้ว ${carState.blockedAdsCount})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Button(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        if (carState.isWebFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (carState.isWebFullscreen) "ออกจากโหมดเต็มจอวิดีโอ" else "ขยายเต็มจอวิดีโอ (YouTube / Web)"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "กลับ")
                    }
                    FilledTonalButton(onClick = onForward, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "ไปหน้า")
                    }
                    FilledTonalButton(onClick = onReload, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "รีโหลด")
                    }
                    FilledTonalButton(onClick = onHome, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Home, contentDescription = "หน้าแรก")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onZoomOut, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("ย่อ -15%")
                    }
                    OutlinedButton(onClick = onZoomIn, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("ขยาย +15%")
                    }
                }
                OutlinedButton(
                    onClick = onToggleDesktop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (carState.desktopMode) {
                            "ตอนนี้: Desktop Mode (แตะเพื่อสลับเป็น Mobile)"
                        } else {
                            "ตอนนี้: Mobile Mode (แตะเพื่อสลับเป็น Desktop)"
                        }
                    )
                }
            }
        }
    }
}

// =========================================================================
// TAB 4: SETTINGS & ANDROID AUTO SETUP GUIDE
// =========================================================================

@Composable
private fun SettingsAndGuideTab(
    settings: AppSettings,
    carState: CarRuntimeState,
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (ReleaseUpdateInfo) -> Unit,
    onInstallReady: (java.io.File) -> Unit,
    onSaveHomeUrl: (String) -> Unit,
    onCarUiScaleChanged: (CarUiScale) -> Unit,
    onZoomChanged: (Int) -> Unit,
    onDesktopChanged: (Boolean) -> Unit,
    onBlockPopupsChanged: (Boolean) -> Unit,
    onAdBlockChanged: (Boolean) -> Unit,
    onAutoFullscreenChanged: (Boolean) -> Unit,
    onClearWebsiteData: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var homeUrlInput by remember(settings.homeUrl) { mutableStateOf(settings.homeUrl) }
    var zoomSlider by remember(settings.webZoomPercent) { mutableIntStateOf(settings.webZoomPercent) }
    val diagnosticReport = remember(context) { AndroidAutoDiagnostics.inspect(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        Card(
            colors = CardDefaults.cardColors(containerColor = EvSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ตรวจสอบความพร้อม Android Auto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = EvCyan
                )
                Text(
                    text = "• ระบบปฏิบัติการ: ${diagnosticReport.androidVersionLabel} (API ${diagnosticReport.sdkInt})\n" +
                        "• แอป Android Auto: ${if (diagnosticReport.androidAutoInstalled) "ติดตั้งแล้ว (${diagnosticReport.androidAutoVersion ?: "ไม่ทราบเวอร์ชัน"})" else "ไม่พบในเครื่อง"}\n" +
                        "• โหมดจอภาพเต็มจอ YouTube + M3U (Parked Car-Launcher): ${if (diagnosticReport.parkedCarLauncherRegistered) "พร้อมใช้งาน (ตัดบริการเสียงเก่าที่ทำให้ขึ้นเชื่อมต่อไม่ได้ออกแล้ว)" else "ไม่พบการลงทะเบียน"}\n" +
                        "• แหล่งที่ติดตั้งแอป: ${if (diagnosticReport.isInstalledFromPlayStore) "Google Play Store" else "ติดตั้งจากไฟล์ APK โดยตรง (${diagnosticReport.installerPackage ?: "sideload"})"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
                if (diagnosticReport.isAndroid15OrHigher && diagnosticReport.parkedCarLauncherRegistered) {
                    Text(
                        text = "แก้ไขอาการ 'เชื่อมต่อไม่ได้' แล้ว (v1.3.1): หากอัปเดตมาจาก v1.2.0/v1.3.0 กรุณากดปุ่ม 'ล้างแคชแอป Android Auto' ด้านล่าง 1 ครั้ง (เลือก บังคับหยุด + ล้างแคช) เพื่อให้ Android Auto ล้างค่าบริการเสียงตัวเก่าออก จากนั้นจอดรถเข้าเกียร์ P แล้วเปิด J5PlayM3U บนจอรถเพื่อดู YouTube เต็มจอได้ทันที!",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvEmerald
                    )
                }
                Button(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${AndroidAutoDiagnostics.ANDROID_AUTO_PACKAGE}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("เปิดข้อมูลแอป Android Auto (กด บังคับหยุด + ล้างแคช)")
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val summary = diagnosticReport.toPlainSummary(
                            isCarConnected = carState.isCarConnected,
                            surfaceInfo = carState.surfaceInfo,
                            errorMessage = carState.errorMessage
                        )
                        cm?.setPrimaryClip(ClipData.newPlainText("J5PlayM3U Diagnostic", summary))
                        onNotify("คัดลอกข้อมูลตรวจสอบ Android Auto แล้ว")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("คัดลอกผลตรวจสอบ Android Auto")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = EvSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ตั้งค่าเริ่มต้น",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = homeUrlInput,
                    onValueChange = { homeUrlInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("หน้าแรกเว็บ (Home URL)") },
                    singleLine = true
                )
                Button(onClick = { onSaveHomeUrl(homeUrlInput) }) {
                    Text("บันทึกหน้าแรก")
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "AA ขนาดหน้าจอรถ (Car Screen UI Scale)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    color = EvSurfaceHigh,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CarUiScale.entries.forEach { scale ->
                            val selected = settings.carUiScale == scale
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color(0xFF2C3E5C) else Color.Transparent)
                                    .clickable { onCarUiScaleChanged(scale) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scale.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) Color.White else EvTextSecondary
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "ขยายขนาดข้อความ ไอคอน และปุ่มกดบนหน้าจอ Car Browser",
                    style = MaterialTheme.typography.labelSmall,
                    color = EvTextSecondary
                )

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ขนาดตัวอักษร / ซูมเว็บ: $zoomSlider%",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = zoomSlider.toFloat(),
                    onValueChange = { zoomSlider = (it.toInt() / 5) * 5 },
                    onValueChangeFinished = { onZoomChanged(zoomSlider) },
                    valueRange = 75f..200f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("เปิดเว็บโหมด Desktop เป็นค่าเริ่มต้น")
                    Switch(checked = settings.defaultDesktopMode, onCheckedChange = onDesktopChanged)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("บล็อกป๊อปอัป / ลิงก์เด้งออกนอกแอป")
                    Switch(checked = settings.blockPopups, onCheckedChange = onBlockPopupsChanged)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("เต็มจอวิดีโออัตโนมัติ (YouTube / Web)")
                        Text(
                            text = "ขยายคลิปเต็มจอรถอัตโนมัติเมื่อกดเล่นวิดีโอ",
                            style = MaterialTheme.typography.labelSmall,
                            color = EvTextSecondary
                        )
                    }
                    Switch(checked = settings.autoFullscreenVideo, onCheckedChange = onAutoFullscreenChanged)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ตัวกรองโฆษณาเว็บเบื้องต้น (AdBlock)")
                        Text(
                            text = "บล็อกโดเมนโฆษณาและแบนเนอร์กวนใจ (บล็อกแล้ว ${carState.blockedAdsCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = EvTextSecondary
                        )
                    }
                    Switch(checked = settings.adBlockEnabled, onCheckedChange = onAdBlockChanged)
                }

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onClearWebsiteData,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ล้างข้อมูลเว็บไซต์ คุกกี้ และแคช",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = EvSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "วิธีตั้งค่า Android Auto บนจอ JAECOO 5 EV",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = EvCyan
                )
                Text(
                    text = "1. เปิดตั้งค่า Android Auto บนมือถือ -> เลื่อนลงล่างสุดแตะที่ \"Version\" ซ้ำ 10 ครั้งเพื่อเปิดโหมด Developer Settings\n" +
                        "2. กดเมนู 3 จุดมุมขวาบน -> เลือก Developer settings -> ติ๊กเปิด \"Unknown sources\"\n" +
                        "3. เข้าเมนู \"ปรับแต่งตัวเปิดแอป (Customize launcher)\" -> ติ๊กเปิด J5PlayM3U\n" +
                        "4. เชื่อมต่อรถ JAECOO 5 EV ขณะจอดเข้าเกียร์ P -> กดเปิดไอคอน J5PlayM3U บนจอรถ จะเข้าโหมด YouTube & M3U เต็มจอ สัมผัสเลื่อนและกดเลือกคลิปจากจอรถได้ทันที (แตะปุ่ม J5 มุมขวาบนเพื่อสลับช่อง M3U หรือค้นหา)\n" +
                        "5. ทริคเสริม: เปิดแอป YouTube บนมือถือ -> กดปุ่ม \"แชร์ (Share)\" -> เลือก J5PlayM3U เพื่อส่งคลิปนั้นไปเตรียมเปิดบนจอรถทันที!",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("เปิดหน้าตั้งค่ามือถือ (ค้นหา Android Auto)")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF23191D)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "คำแนะนำเพื่อความปลอดภัย",
                    style = MaterialTheme.typography.titleSmall,
                    color = EvAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "แอปนี้พัฒนาเพื่อการใช้งานขณะจอดรถ (Parked) หรือระหว่างรอชาร์จรถยนต์ไฟฟ้าเท่านั้น กรุณาไม่รับชมวิดีโอหรือใช้งานหน้าเว็บขณะขับขี่",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
                if (carState.errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "สถานะล่าสุด: ${carState.errorMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
