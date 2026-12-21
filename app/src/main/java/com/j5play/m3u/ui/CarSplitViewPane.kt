package com.j5play.m3u.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.SecondaryPaneMode
import com.j5play.m3u.player.CarCommand
import com.j5play.m3u.ui.components.ChannelLogoAvatar
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvSurfaceElevated
import com.j5play.m3u.ui.theme.EvSurfaceHigh
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.ui.theme.LocalJ5Palette
import com.j5play.m3u.web.WebAdBlocker
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay

private data class SecondaryQuickApp(
    val title: String,
    val url: String,
    val accent: Color,
    val icon: ImageVector,
    val desktop: Boolean = false
)

private val secondaryQuickApps = listOf(
    SecondaryQuickApp("Google Maps", "https://www.google.com/maps", Color(0xFF34A853), Icons.Rounded.Map),
    SecondaryQuickApp("YouTube", "https://m.youtube.com", Color(0xFFFF0033), Icons.Rounded.PlayArrow),
    SecondaryQuickApp("Viu", "https://www.viu.com", Color(0xFFFBBF24), Icons.Rounded.Movie),
    SecondaryQuickApp("iQIYI", "https://www.iq.com", Color(0xFF00CC36), Icons.Rounded.Movie),
    SecondaryQuickApp("WeTV", "https://wetv.vip", Color(0xFF38BDF8), Icons.Rounded.Movie),
    SecondaryQuickApp("Bilibili", "https://www.bilibili.tv", Color(0xFFFB7299), Icons.Rounded.Movie),
    SecondaryQuickApp("TrueID", "https://movie.trueid.net", Color(0xFFEF4444), Icons.Rounded.Movie),
    SecondaryQuickApp("Plex", "https://app.plex.tv", Color(0xFFE5A00D), Icons.Rounded.Movie, desktop = true),
    SecondaryQuickApp("Google", "https://www.google.com", Color(0xFF4285F4), Icons.Rounded.Search),
    SecondaryQuickApp("Spotify", "https://open.spotify.com", Color(0xFF1DB954), Icons.Rounded.MusicNote, desktop = true),
    SecondaryQuickApp("YT Music", "https://music.youtube.com", Color(0xFFFF2E55), Icons.Rounded.MusicNote),
    SecondaryQuickApp("TikTok", "https://www.tiktok.com", Color(0xFF25F4EE), Icons.Rounded.MusicNote),
    SecondaryQuickApp("Thai PBS", "https://www.thaipbs.or.th/live", Color(0xFFF97316), Icons.Rounded.LiveTv),
    SecondaryQuickApp("3Plus Live", "https://ch3plus.com/live", Color(0xFF38BDF8), Icons.Rounded.LiveTv)
)

internal fun launchNativeGoogleMaps(context: Context): Boolean {
    val mapsPkg = "com.google.android.apps.maps"
    val pm = context.packageManager
    val launchIntent = pm.getLaunchIntentForPackage(mapsPkg)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (launchIntent != null) {
        return runCatching { context.startActivity(launchIntent) }.isSuccess
    }
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).apply {
        setPackage(mapsPkg)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(geoIntent) }.isSuccess) return true

    val fallbackGeo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(fallbackGeo) }.isSuccess
}

internal const val EV_CHARGER_MAPS_URL = "https://www.google.com/maps/search/EV+charging+station/"

internal const val SECONDARY_MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 16; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
internal const val SECONDARY_DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

@Composable
internal fun SecondarySplitPane(
    modifier: Modifier = Modifier,
    isLandscapeSplit: Boolean,
    secondaryMode: SecondaryPaneMode,
    ratioLabel: String,
    secondaryUrl: String,
    secondaryTitle: String,
    secondaryDesktopMode: Boolean,
    secondaryMuted: Boolean,
    secondaryCanGoBack: Boolean,
    secondaryIsLoading: Boolean,
    secondaryErrorMessage: String?,
    zoomPercent: Int,
    adBlockEnabled: Boolean,
    blockPopups: Boolean,
    redirectShieldEnabled: Boolean,
    bookmarks: List<BookmarkItem>,
    channels: List<M3uChannel>,
    favoriteChannelIds: Set<String>,
    recentChannelIds: List<String>,
    activeChannelId: String?,
    primaryShowsVideoLibrary: Boolean,
    viewModel: MainViewModel,
    onSelectMode: (SecondaryPaneMode) -> Unit,
    onCycleRatio: () -> Unit,
    onSwapPanes: () -> Unit,
    onCloseSplit: () -> Unit,
    onWebViewReady: (WebView) -> Unit,
    onWebStateChanged: (url: String, title: String, canGoBack: Boolean, isLoading: Boolean, error: String?) -> Unit,
    onOpenUrlInSecondary: (url: String, desktop: Boolean, titleHint: String?) -> Unit,
    onWebBack: () -> Unit,
    onWebForward: () -> Unit,
    onWebReload: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleDesktop: () -> Unit,
    onTapAddressBar: () -> Unit,
    onSendCurrentToPrimary: () -> Unit,
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    onPlayChannelInSecondary: (M3uChannel) -> Unit,
    onToggleFavoriteChannel: (M3uChannel) -> Unit,
    embeddedM3uLibraryContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .background(EvBgDeep)
    ) {
        SecondarySplitHeaderBar(
            secondaryMode = secondaryMode,
            ratioLabel = ratioLabel,
            isLandscapeSplit = isLandscapeSplit,
            onSelectMode = onSelectMode,
            onCycleRatio = onCycleRatio,
            onSwapPanes = onSwapPanes,
            onCloseSplit = onCloseSplit
        )

        if (secondaryMode == SecondaryPaneMode.WEB2) {
            SecondaryWebToolbar(
                title = secondaryTitle,
                url = secondaryUrl,
                desktopMode = secondaryDesktopMode,
                isMuted = secondaryMuted,
                canGoBack = secondaryCanGoBack,
                onBack = onWebBack,
                onForward = onWebForward,
                onReload = onWebReload,
                onToggleMute = onToggleMute,
                onSendToTop = onSendCurrentToPrimary,
                onOpenMaps = {
                    onOpenUrlInSecondary("https://www.google.com/maps", false, "Google Maps")
                },
                onOpenEvChargers = {
                    onOpenUrlInSecondary(EV_CHARGER_MAPS_URL, false, "สถานีชาร์จ EV ใกล้ฉัน")
                },
                onToggleDesktop = onToggleDesktop,
                onTapAddressBar = onTapAddressBar
            )

            if (secondaryIsLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = EvEmerald
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            var secondaryBlockedUrl by remember { mutableStateOf<String?>(null) }
            var secondaryAllowedHost by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(secondaryBlockedUrl) {
                if (secondaryBlockedUrl != null) {
                    delay(7_000L)
                    secondaryBlockedUrl = null
                }
            }

            // Keep Secondary WebView mounted (View.GONE when hidden) so switching bottom tabs never reloads it
            SecondaryWebBrowser(
                isVisible = secondaryMode == SecondaryPaneMode.WEB2,
                initialUrl = secondaryUrl.ifBlank { "https://www.google.com/maps" },
                desktopMode = secondaryDesktopMode,
                isMuted = secondaryMuted,
                zoomPercent = zoomPercent,
                adBlockEnabled = adBlockEnabled,
                blockPopups = blockPopups,
                redirectShieldEnabled = redirectShieldEnabled,
                explicitlyAllowedHost = secondaryAllowedHost,
                viewModel = viewModel,
                onRequestLocationPermission = onRequestLocationPermission,
                onBlockedRedirect = { blocked -> secondaryBlockedUrl = blocked },
                onWebViewReady = onWebViewReady,
                onWebStateChanged = onWebStateChanged
            )

            if (secondaryMode == SecondaryPaneMode.WEB2 && secondaryBlockedUrl != null) {
                val blocked = secondaryBlockedUrl.orEmpty()
                val host = WebAdBlocker.extractHost(blocked) ?: blocked
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp),
                    color = Color(0xF0152136),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = null,
                            tint = EvEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "บล็อกลิงก์เด้งออก: $host",
                            modifier = Modifier.weight(1f, fill = false),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = {
                            secondaryAllowedHost = host
                            secondaryBlockedUrl = null
                            onOpenUrlInSecondary(blocked, secondaryDesktopMode, null)
                        }) {
                            Text("เปิด", color = EvCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (secondaryMode == SecondaryPaneMode.WEB2 && !secondaryErrorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = secondaryErrorMessage,
                            modifier = Modifier.weight(1f, fill = false),
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = onWebReload) {
                            Text("ลองใหม่", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (secondaryMode == SecondaryPaneMode.M3U_LIBRARY) {
                if (primaryShowsVideoLibrary) {
                    // Primary pane already mounts ExoPlayer; show lightweight channel picker here to avoid duplicate players
                    SecondaryM3uChannelPicker(
                        channels = channels,
                        favoriteChannelIds = favoriteChannelIds,
                        recentChannelIds = recentChannelIds,
                        activeChannelId = activeChannelId,
                        onPlayChannel = onPlayChannelInSecondary,
                        onToggleFavorite = onToggleFavoriteChannel,
                        onSwitchToWeb2 = { onSelectMode(SecondaryPaneMode.WEB2) }
                    )
                } else {
                    embeddedM3uLibraryContent()
                }
            }

            if (secondaryMode == SecondaryPaneMode.APPS_HUB) {
                SecondaryAppsHub(
                    bookmarks = bookmarks,
                    channels = channels,
                    favoriteChannelIds = favoriteChannelIds,
                    onOpenEvChargers = {
                        onOpenUrlInSecondary(EV_CHARGER_MAPS_URL, false, "สถานีชาร์จ EV ใกล้ฉัน")
                    },
                    onOpenWebApp = { url, title, desktop ->
                        onOpenUrlInSecondary(url, desktop, title)
                    },
                    onPlayChannel = onPlayChannelInSecondary
                )
            }
        }
    }
}

@Composable
private fun SecondarySplitHeaderBar(
    secondaryMode: SecondaryPaneMode,
    ratioLabel: String,
    isLandscapeSplit: Boolean,
    onSelectMode: (SecondaryPaneMode) -> Unit,
    onCycleRatio: () -> Unit,
    onSwapPanes: () -> Unit,
    onCloseSplit: () -> Unit
) {
    val palette = LocalJ5Palette.current
    Column(modifier = Modifier.fillMaxWidth().background(palette.headerBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp)),
                color = palette.headerPillTrack,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryPaneMode.entries.forEach { mode ->
                        val selected = mode == secondaryMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (selected) palette.activePillBg else Color.Transparent)
                                .clickable { onSelectMode(mode) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.activePillText else EvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                    .clickable(onClick = onCycleRatio),
                color = palette.headerPillTrack,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = ratioLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = EvCyan,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                modifier = Modifier.border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp)),
                color = palette.headerPillTrack,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSwapPanes, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (isLandscapeSplit) Icons.Rounded.SwapHoriz else Icons.Rounded.SwapVert,
                            contentDescription = "สลับตำแหน่ง 2 จอ",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCloseSplit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ปิดโหมด 2 จอ",
                            tint = EvTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.divider))
    }
}

@Composable
private fun SecondaryWebToolbar(
    title: String,
    url: String,
    desktopMode: Boolean,
    isMuted: Boolean,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onToggleMute: () -> Unit,
    onSendToTop: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenEvChargers: () -> Unit,
    onToggleDesktop: () -> Unit,
    onTapAddressBar: () -> Unit
) {
    val palette = LocalJ5Palette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.headerBg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "กลับ", tint = if (canGoBack) palette.textPrimary else palette.textMuted, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onForward, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "ถัดไป", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onReload, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Refresh, contentDescription = "รีโหลด", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onToggleMute, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isMuted) "เปิดเสียงจอที่ 2" else "ปิดเสียงจอที่ 2",
                tint = if (isMuted) EvRose else EvTextSecondary,
                modifier = Modifier.size(17.dp)
            )
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                .clickable(onClick = onTapAddressBar),
            color = palette.headerPillTrack,
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Language,
                    contentDescription = null,
                    tint = EvEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title.ifBlank { url },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onSendToTop, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Rounded.ArrowUpward,
                contentDescription = "ส่งหน้านี้ขึ้นจอบน",
                tint = EvCyan,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onOpenMaps, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Rounded.Map,
                contentDescription = "Google Maps เว็บ (จอล่าง)",
                tint = EvEmerald,
                modifier = Modifier.size(17.dp)
            )
        }
        IconButton(onClick = onOpenEvChargers, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Rounded.EvStation,
                contentDescription = "หาสถานีชาร์จ EV ใกล้ฉัน",
                tint = EvAmber,
                modifier = Modifier.size(17.dp)
            )
        }
        IconButton(onClick = onToggleDesktop, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = if (desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                contentDescription = "Desktop/Mobile",
                tint = if (desktopMode) EvCyan else EvTextSecondary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SecondaryWebBrowser(
    isVisible: Boolean,
    initialUrl: String,
    desktopMode: Boolean,
    isMuted: Boolean,
    zoomPercent: Int,
    adBlockEnabled: Boolean,
    blockPopups: Boolean,
    redirectShieldEnabled: Boolean,
    explicitlyAllowedHost: String?,
    viewModel: MainViewModel,
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    onBlockedRedirect: (String) -> Unit,
    onWebViewReady: (WebView) -> Unit,
    onWebStateChanged: (url: String, title: String, canGoBack: Boolean, isLoading: Boolean, error: String?) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val adBlockFlag = remember { AtomicBoolean(adBlockEnabled) }
    val blockPopupsFlag = remember { AtomicBoolean(blockPopups) }
    val redirectShieldFlag = remember { AtomicBoolean(redirectShieldEnabled) }
    val allowedHostRef = remember { AtomicReference<String?>(explicitlyAllowedHost) }
    val mutedFlag = remember { AtomicBoolean(isMuted) }

    LaunchedEffect(isMuted, webViewInstance) {
        mutedFlag.set(isMuted)
        webViewInstance?.evaluateJavascript(WebAdBlocker.applyPaneMuteJs(isMuted), null)
    }

    LaunchedEffect(adBlockEnabled, blockPopups, redirectShieldEnabled, explicitlyAllowedHost, zoomPercent, webViewInstance) {
        adBlockFlag.set(adBlockEnabled)
        blockPopupsFlag.set(blockPopups)
        redirectShieldFlag.set(redirectShieldEnabled)
        allowedHostRef.set(explicitlyAllowedHost)
        webViewInstance?.settings?.apply {
            textZoom = zoomPercent.coerceIn(75, 200)
            javaScriptCanOpenWindowsAutomatically = !blockPopups
            setSupportMultipleWindows(!blockPopups)
        }
    }

    LaunchedEffect(isVisible, webViewInstance) {
        val wv = webViewInstance ?: return@LaunchedEffect
        if (isVisible) {
            wv.onResume()
        } else {
            wv.evaluateJavascript(
                "(function(){ document.querySelectorAll('video,audio').forEach(function(m){ try{ m.pause(); }catch(e){} }); })();",
                null
            )
            wv.onPause()
        }
    }

    LaunchedEffect(webViewInstance) {
        val wv = webViewInstance ?: return@LaunchedEffect
        viewModel.carBridge.commands.collect { cmd ->
            when (cmd) {
                is CarCommand.ClearWebCache -> {
                    wv.clearCache(true)
                    wv.clearHistory()
                }
                CarCommand.PauseAllPlayback -> {
                    wv.evaluateJavascript(
                        "(function(){ document.querySelectorAll('video,audio').forEach(function(m){ try{ m.pause(); }catch(e){} }); })();",
                        null
                    )
                }
                else -> Unit
            }
        }
    }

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

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val container = FrameLayout(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                visibility = if (isVisible) View.VISIBLE else View.GONE
                layoutParams = ViewGroup.LayoutParams(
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
                    userAgentString = if (desktopMode) SECONDARY_DESKTOP_UA else SECONDARY_MOBILE_UA
                }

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
                            viewModel.carBridge.recordBlockedRedirect()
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
                            viewModel.carBridge.recordBlockedAd()
                            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                        onWebStateChanged(
                            url ?: initialUrl,
                            view?.title.orEmpty(),
                            view?.canGoBack() == true,
                            true,
                            null
                        )
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            val desc = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "เครือข่ายขัดข้อง"
                            onWebStateChanged(
                                request.url?.toString() ?: initialUrl,
                                view?.title.orEmpty(),
                                view?.canGoBack() == true,
                                false,
                                "โหลดเว็บที่ 2 ไม่สำเร็จ ($desc)"
                            )
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        CookieManager.getInstance().flush()
                        val finalUrl = url ?: initialUrl
                        val title = view?.title?.takeIf { it.isNotBlank() } ?: finalUrl
                        if (adBlockFlag.get()) {
                            view?.evaluateJavascript(WebAdBlocker.cosmeticAdCleanJs(), null)
                        }
                        view?.evaluateJavascript(
                            WebAdBlocker.installPopupAndOverlayShieldJs(blockPopupsFlag.get() || redirectShieldFlag.get()),
                            null
                        )
                        view?.evaluateJavascript(WebAdBlocker.applyPaneMuteJs(mutedFlag.get()), null)
                        onWebStateChanged(
                            finalUrl,
                            title,
                            view?.canGoBack() == true,
                            false,
                            null
                        )
                    }

                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        if (isReload) return
                        val current = url?.takeIf {
                            it.startsWith("http://", ignoreCase = true) ||
                                it.startsWith("https://", ignoreCase = true)
                        } ?: return
                        val title = view?.title?.takeIf { it.isNotBlank() } ?: current
                        view?.evaluateJavascript(WebAdBlocker.applyPaneMuteJs(mutedFlag.get()), null)
                        onWebStateChanged(
                            current,
                            title,
                            view?.canGoBack() == true,
                            false,
                            null
                        )
                    }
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
                }

                loadUrl(initialUrl)
            }

            container.addView(wv)
            webViewInstance = wv
            onWebViewReady(wv)
            container
        },
        update = { root ->
            val desired = if (isVisible) View.VISIBLE else View.GONE
            if (root.visibility != desired) {
                root.visibility = desired
            }
        },
        onRelease = { root ->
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

@Composable
private fun SecondaryAppsHub(
    bookmarks: List<BookmarkItem>,
    channels: List<M3uChannel>,
    favoriteChannelIds: Set<String>,
    onOpenEvChargers: () -> Unit,
    onOpenWebApp: (url: String, title: String, desktop: Boolean) -> Unit,
    onPlayChannel: (M3uChannel) -> Unit
) {
    val favoriteChannels = remember(channels, favoriteChannelIds) {
        channels.filter { it.id in favoriteChannelIds }.take(6)
    }

    val palette = LocalJ5Palette.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(EvBgDeep),
        contentPadding = PaddingValues(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenEvChargers),
                color = if (palette.isLight) palette.emeraldSoft else Color(0xFF10281F),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EvEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EvStation,
                        contentDescription = null,
                        tint = EvEmerald,
                        modifier = Modifier.size(21.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ค้นหาสถานีชาร์จ EV ใกล้ฉัน",
                            style = MaterialTheme.typography.labelLarge,
                            color = EvTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "เปิด Google Maps + GPS บนจอล่างทันที",
                            style = MaterialTheme.typography.labelSmall,
                            color = EvTextSecondary
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "เปิดแอป / เว็บในจอที่ 2",
                style = MaterialTheme.typography.labelLarge,
                color = EvCyan,
                fontWeight = FontWeight.Bold
            )
        }

        items(secondaryQuickApps, key = { "sqa-${it.title}" }) { app ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                    .clickable { onOpenWebApp(app.url, app.title, app.desktop) },
                colors = CardDefaults.cardColors(containerColor = EvSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(app.accent.copy(alpha = 0.16f))
                            .border(1.dp, app.accent.copy(alpha = 0.40f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = app.icon,
                            contentDescription = app.title,
                            tint = app.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = app.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = EvTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "เว็บโปรดของคุณ",
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = EvTextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(bookmarks.take(8), key = { "sbm-${it.id}" }) { bm ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onOpenWebApp(bm.url, bm.title, bm.desktopMode) },
                    color = EvSurface,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Language,
                            contentDescription = null,
                            tint = EvCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = bm.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = EvTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (favoriteChannels.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "ช่องทีวี M3U โปรด",
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = EvAmber,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(favoriteChannels, key = { "sfav-${it.id}" }) { ch ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onPlayChannel(ch) },
                    color = EvSurface,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChannelLogoAvatar(
                            name = ch.name,
                            logoUrl = ch.logoUrl,
                            isActive = false,
                            size = 28.dp
                        )
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.labelMedium,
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

private enum class SecondaryM3uFilter(val label: String) {
    ALL("ทั้งหมด"),
    FAVORITES("โปรด"),
    RECENT("ล่าสุด")
}

@Composable
private fun SecondaryM3uChannelPicker(
    channels: List<M3uChannel>,
    favoriteChannelIds: Set<String>,
    recentChannelIds: List<String>,
    activeChannelId: String?,
    onPlayChannel: (M3uChannel) -> Unit,
    onToggleFavorite: (M3uChannel) -> Unit,
    onSwitchToWeb2: () -> Unit
) {
    var filter by remember { mutableStateOf(SecondaryM3uFilter.ALL) }
    var search by remember { mutableStateOf("") }

    val channelById = remember(channels) { channels.associateBy { it.id } }
    val recentChannels = remember(channelById, recentChannelIds) {
        recentChannelIds.mapNotNull { channelById[it] }
    }
    val filtered = remember(channels, favoriteChannelIds, recentChannels, filter, search) {
        val base = when (filter) {
            SecondaryM3uFilter.ALL -> channels
            SecondaryM3uFilter.FAVORITES -> channels.filter { it.id in favoriteChannelIds }
            SecondaryM3uFilter.RECENT -> recentChannels
        }
        base.filter {
            search.isBlank() ||
                it.name.contains(search, ignoreCase = true) ||
                it.group.contains(search, ignoreCase = true)
        }
    }

    val palette = LocalJ5Palette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EvBgDeep)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryM3uFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
            TextButton(onClick = onSwitchToWeb2) {
                Text("สลับไปเปิดเว็บ 2", color = EvCyan)
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("ค้นหาช่อง M3U เพื่อเปลี่ยนช่องจอบน...") },
            singleLine = true
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { "spick-${filter.name}-${it.id}" }) { ch ->
                val isSelected = ch.id == activeChannelId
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
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelLogoAvatar(
                            name = ch.name,
                            logoUrl = ch.logoUrl,
                            isActive = isSelected,
                            size = 34.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.titleSmall,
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
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "ช่องโปรด",
                                tint = if (isFav) EvAmber else EvTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
