package com.j5play.m3u.ui

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.VideoAspectMode
import com.j5play.m3u.player.CarCommand
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvSurfaceHigh
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.web.WebAdBlocker
import java.io.ByteArrayInputStream

private enum class DrawerSection(val label: String) {
    BOOKMARKS("เว็บ"),
    HISTORY("ประวัติ"),
    CHANNELS("ช่อง M3U")
}

/**
 * Full-screen interactive Car Display Theater UI designed for Android 15/16+ Parked App mode
 * (CAR_LAUNCHER) on wide infotainment displays like JAECOO 5 EV.
 * Supports direct native touchscreen scrolling/tapping on YouTube, full-screen HTML5 video,
 * and full-screen Media3 M3U/IPTV video playback with a collapsible quick drawer.
 */
@Composable
fun CarTheaterScreen(
    viewModel: MainViewModel,
    onOpenSettingsUi: () -> Unit
) {
    val carState by viewModel.carState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val webHistory by viewModel.webHistory.collectAsState()
    val channels by viewModel.channels.collectAsState()

    var drawerOpen by remember { mutableStateOf(false) }
    var drawerSection by remember { mutableStateOf(DrawerSection.BOOKMARKS) }
    var youtubeSearchInput by remember { mutableStateOf("") }
    var channelSearchInput by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var exitHtml5FullscreenCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    DisposableEffect(Unit) {
        viewModel.carBridge.updateRuntimeState {
            it.copy(
                isCarConnected = true,
                surfaceInfo = "โหมดจอรถเต็มจอ (Parked Theater)"
            )
        }
        onDispose {
            viewModel.carBridge.updateRuntimeState {
                it.copy(
                    isCarConnected = false,
                    surfaceInfo = "ออกจากโหมดจอรถเต็มจอ"
                )
            }
        }
    }

    BackHandler(enabled = drawerOpen || exitHtml5FullscreenCallback != null || carState.canGoBack) {
        when {
            drawerOpen -> drawerOpen = false
            exitHtml5FullscreenCallback != null -> exitHtml5FullscreenCallback?.invoke()
            carState.mode == CarDisplayMode.WEB && webViewRef?.canGoBack() == true -> {
                webViewRef?.goBack()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (carState.mode == CarDisplayMode.M3U_PLAYER && carState.currentChannel != null) {
            TheaterM3uPlayer(
                channel = carState.currentChannel!!,
                aspectMode = carState.aspectMode,
                viewModel = viewModel
            )
        } else {
            TheaterWebBrowser(
                initialUrl = carState.currentUrl.ifBlank { settings.homeUrl },
                desktopMode = carState.desktopMode,
                zoomPercent = carState.webZoomPercent,
                adBlockEnabled = settings.adBlockEnabled,
                autoFullscreenVideo = settings.autoFullscreenVideo,
                blockPopups = settings.blockPopups,
                viewModel = viewModel,
                onWebViewReady = { webViewRef = it },
                onFullscreenExitHookChanged = { exitHtml5FullscreenCallback = it }
            )
        }

        if (carState.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = EvCyan
            )
        }

        // Translucent floating corner quick-pill so 98% of the car display stays unobstructed
        if (!drawerOpen) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .alpha(0.76f),
                color = EvBgDeep,
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (carState.mode == CarDisplayMode.WEB) {
                        IconButton(
                            onClick = {
                                if (exitHtml5FullscreenCallback != null) {
                                    exitHtml5FullscreenCallback?.invoke()
                                } else {
                                    viewModel.carBridge.webBack()
                                }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "ย้อนกลับ",
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { viewModel.carBridge.playNextChannel() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "ช่องถัดไป",
                                tint = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clickable { drawerOpen = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = "เมนู",
                            tint = EvCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "J5",
                            style = MaterialTheme.typography.labelLarge,
                            color = EvCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Slide-over quick control drawer on the right side of the car display
        if (drawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { drawerOpen = false }
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(390.dp)
                    .clickable(enabled = false) {},
                color = EvBgDeep
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "J5PlayM3U • จอรถเต็มจอ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EvCyan
                            )
                            Text(
                                text = "สำหรับใช้งานขณะจอดรถ / ชาร์จไฟเท่านั้น",
                                style = MaterialTheme.typography.labelSmall,
                                color = EvTextSecondary
                            )
                        }
                        IconButton(onClick = onOpenSettingsUi) {
                            Icon(Icons.Rounded.Settings, contentDescription = "ตั้งค่าเต็มรูปแบบ", tint = EvCyan)
                        }
                        IconButton(onClick = { drawerOpen = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "ปิดเมนู")
                        }
                    }

                    // Mode Switcher: YouTube/Web <-> M3U TV
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isWeb = carState.mode == CarDisplayMode.WEB
                        if (isWeb) {
                            Button(
                                onClick = { viewModel.carBridge.switchToWeb() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("YouTube / เว็บ")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.carBridge.switchToM3uOrFirst()
                                    drawerSection = DrawerSection.CHANNELS
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ทีวี M3U")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    viewModel.carBridge.switchToWeb()
                                    drawerSection = DrawerSection.BOOKMARKS
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("YouTube / เว็บ")
                            }
                            Button(
                                onClick = { viewModel.carBridge.switchToM3uOrFirst() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ทีวี M3U")
                            }
                        }
                    }

                    // Quick Action Strip depending on active mode
                    if (carState.mode == CarDisplayMode.WEB) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = youtubeSearchInput,
                                onValueChange = { youtubeSearchInput = it },
                                modifier = Modifier.weight(1f),
                                label = { Text("ค้นหา YouTube / URL") },
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    if (youtubeSearchInput.isNotBlank()) {
                                        viewModel.sendUrlToCar(youtubeSearchInput, carState.desktopMode)
                                        drawerOpen = false
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "ค้นหา")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.carBridge.webBack()
                                    drawerOpen = false
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "กลับ")
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.carBridge.webReload()
                                    drawerOpen = false
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "รีโหลด")
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.carBridge.webHome()
                                    drawerOpen = false
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = "หน้าแรก")
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.carBridge.toggleWebFullscreen()
                                    drawerOpen = false
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "เต็มจอ")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.carBridge.playPreviousChannel() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า")
                            }
                            Button(
                                onClick = { viewModel.carBridge.togglePlayPause() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (carState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "เล่น/หยุด"
                                )
                            }
                            FilledTonalButton(
                                onClick = { viewModel.carBridge.playNextChannel() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป")
                            }
                            FilledTonalButton(
                                onClick = { viewModel.carBridge.cycleAspectMode() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "สัดส่วนภาพ")
                            }
                        }
                    }

                    // Drawer Content Selector Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DrawerSection.entries.forEach { sec ->
                            FilterChip(
                                selected = drawerSection == sec,
                                onClick = { drawerSection = sec },
                                label = { Text(sec.label) }
                            )
                        }
                    }

                    if (drawerSection == DrawerSection.CHANNELS) {
                        OutlinedTextField(
                            value = channelSearchInput,
                            onValueChange = { channelSearchInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("ค้นหาช่อง (${channels.size})") },
                            singleLine = true
                        )
                    }

                    val filteredChannels = remember(channels, channelSearchInput) {
                        if (channelSearchInput.isBlank()) channels
                        else channels.filter {
                            it.name.contains(channelSearchInput, ignoreCase = true) ||
                                it.group.contains(channelSearchInput, ignoreCase = true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (drawerSection) {
                            DrawerSection.BOOKMARKS -> {
                                items(bookmarks, key = { "car-bm-${it.id}" }) { bm ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.sendUrlToCar(bm.url, bm.desktopMode, bm.title)
                                                drawerOpen = false
                                            },
                                        colors = CardDefaults.cardColors(containerColor = EvSurface),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = bm.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = bm.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EvTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            DrawerSection.HISTORY -> {
                                items(webHistory, key = { "car-hist-${it.id}" }) { hist ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.sendUrlToCar(hist.url, hist.desktopMode, hist.title)
                                                drawerOpen = false
                                            },
                                        colors = CardDefaults.cardColors(containerColor = EvSurface),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = hist.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = hist.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EvTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            DrawerSection.CHANNELS -> {
                                items(filteredChannels, key = { "car-ch-${it.id}" }) { ch ->
                                    val active = ch.id == carState.currentChannel?.id
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.playChannelOnCar(ch)
                                                drawerOpen = false
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (active) EvSurfaceHigh else EvSurface
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = ch.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (active) EvCyan else Color.White,
                                                fontWeight = FontWeight.SemiBold,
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
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TheaterWebBrowser(
    initialUrl: String,
    desktopMode: Boolean,
    zoomPercent: Int,
    adBlockEnabled: Boolean,
    autoFullscreenVideo: Boolean,
    blockPopups: Boolean,
    viewModel: MainViewModel,
    onWebViewReady: (WebView) -> Unit,
    onFullscreenExitHookChanged: ((() -> Unit)?) -> Unit
) {
    val carBridge = viewModel.carBridge
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(webViewInstance) {
        val wv = webViewInstance ?: return@LaunchedEffect
        carBridge.commands.collect { cmd ->
            when (cmd) {
                is CarCommand.OpenUrl -> {
                    wv.settings.userAgentString = if (cmd.desktopMode) DESKTOP_UA else MOBILE_UA
                    wv.loadUrl(cmd.url)
                }
                CarCommand.WebBack -> if (wv.canGoBack()) wv.goBack()
                CarCommand.WebForward -> if (wv.canGoForward()) wv.goForward()
                CarCommand.WebReload -> wv.reload()
                CarCommand.ToggleWebFullscreen -> {
                    wv.evaluateJavascript(
                        "(function(){ return window.__j5ToggleImmersiveFullscreen ? window.__j5ToggleImmersiveFullscreen() : false; })()"
                    ) { res ->
                        val active = res == "true"
                        carBridge.updateRuntimeState { it.copy(isWebFullscreen = active) }
                    }
                }
                is CarCommand.SetZoom -> {
                    wv.settings.textZoom = cmd.zoomPercent.coerceIn(75, 200)
                }
                is CarCommand.UpdateWebPreferences -> {
                    wv.settings.javaScriptCanOpenWindowsAutomatically = !cmd.blockPopups
                    wv.settings.setSupportMultipleWindows(!cmd.blockPopups)
                    wv.evaluateJavascript(
                        "window.__j5AutoFsEnabled = ${if (cmd.autoFullscreenVideo) "true" else "false"};",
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
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    allowFileAccess = false
                    textZoom = zoomPercent.coerceIn(75, 200)
                    javaScriptCanOpenWindowsAutomatically = !blockPopups
                    setSupportMultipleWindows(!blockPopups)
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
                        val scheme = request?.url?.scheme?.lowercase() ?: return false
                        return scheme != "http" && scheme != "https"
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        if (adBlockEnabled && request != null &&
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
                                canGoBack = view?.canGoBack() == true,
                                errorMessage = null
                            )
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        val finalUrl = url ?: initialUrl
                        val title = view?.title?.takeIf { it.isNotBlank() } ?: finalUrl
                        view?.evaluateJavascript(
                            WebAdBlocker.installVideoFullscreenHelperJs(autoFullscreenVideo),
                            null
                        )
                        if (adBlockEnabled) {
                            view?.evaluateJavascript(WebAdBlocker.cosmeticAdCleanJs(), null)
                        }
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
                        val current = url ?: return
                        val title = view?.title?.takeIf { it.isNotBlank() } ?: current
                        carBridge.updateRuntimeState {
                            it.copy(
                                currentUrl = current,
                                currentTitle = title,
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
                    onFullscreenExitHookChanged(null)
                }

                webChromeClient = object : WebChromeClient() {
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
                        onFullscreenExitHookChanged { exitHtml5Fullscreen() }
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
        onRelease = { root ->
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
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val carBridge = viewModel.carBridge
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    val exoPlayer = remember(channel.id) {
        val headers = mutableMapOf<String, String>()
        channel.referrer?.let { headers["Referer"] = it }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(channel.userAgent ?: "Mozilla/5.0 (Linux; Android 16) J5PlayM3U/1.3")
            .setAllowCrossProtocolRedirects(true)
            .apply {
                if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
            }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                setAudioAttributes(audioAttrs, true)
                setHandleAudioBecomingNoisy(true)
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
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
                        carBridge.updateRuntimeState {
                            it.copy(
                                isLoading = false,
                                isPlaying = false,
                                errorMessage = "เล่นช่อง ${channel.name} ไม่ได้ (${error.errorCodeName})"
                            )
                        }
                    }
                })
                setMediaItem(MediaItem.fromUri(channel.url))
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(exoPlayer) {
        carBridge.commands.collect { cmd ->
            when (cmd) {
                CarCommand.TogglePlayPause -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                CarCommand.WebReload -> {
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                }
                is CarCommand.SetAspectMode -> {
                    playerViewRef?.resizeMode = cmd.aspectMode.toResizeMode()
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(aspectMode, playerViewRef) {
        playerViewRef?.resizeMode = aspectMode.toResizeMode()
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerViewRef?.player = null
            exoPlayer.release()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
                resizeMode = aspectMode.toResizeMode()
                playerViewRef = this
            }
        }
    )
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
