package com.j5play.m3u.ui

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.media3.ui.PlayerView
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.player.StreamReconnectPolicy
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.web.WebAdBlocker
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * In-phone full-screen preview modal so the user can test M3U streams or Web/YouTube URLs
 * right on their phone before sending the exact viewed page/channel to the car screen.
 */
@Composable
fun PhonePreviewDialog(
    target: PreviewTarget,
    adBlockEnabled: Boolean,
    blockPopups: Boolean,
    autoReconnectStreams: Boolean = true,
    onSendWebToCar: (url: String, desktopMode: Boolean, title: String) -> Unit,
    onSendChannelToCar: (M3uChannel) -> Unit,
    onDismiss: () -> Unit
) {
    var currentWebUrl by remember(target) {
        mutableStateOf((target as? PreviewTarget.Web)?.url.orEmpty())
    }
    var currentWebTitle by remember(target) {
        mutableStateOf((target as? PreviewTarget.Web)?.title.orEmpty())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = EvBgDeep
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EvSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "ปิด")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (target) {
                                is PreviewTarget.Web -> currentWebTitle.ifBlank { target.title }
                                is PreviewTarget.Channel -> target.channel.name
                            },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "พรีวิวบนมือถือ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = {
                        when (target) {
                            is PreviewTarget.Web -> onSendWebToCar(
                                currentWebUrl.ifBlank { target.url },
                                target.desktopMode,
                                currentWebTitle.ifBlank { target.title }
                            )
                            is PreviewTarget.Channel -> onSendChannelToCar(target.channel)
                        }
                        onDismiss()
                    }) {
                        Icon(Icons.Rounded.Cast, contentDescription = null)
                        Text("  ส่งขึ้นจอรถ")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black)
                ) {
                    when (target) {
                        is PreviewTarget.Web -> WebPreviewPlayer(
                            target = target,
                            adBlockEnabled = adBlockEnabled,
                            blockPopups = blockPopups,
                            onPageChanged = { url, title ->
                                if (url.isNotBlank()) currentWebUrl = url
                                if (title.isNotBlank()) currentWebTitle = title
                            }
                        )
                        is PreviewTarget.Channel -> M3uPreviewPlayer(
                            target = target,
                            autoReconnectEnabled = autoReconnectStreams
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPreviewPlayer(
    target: PreviewTarget.Web,
    adBlockEnabled: Boolean,
    blockPopups: Boolean,
    onPageChanged: (url: String, title: String) -> Unit
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    allowFileAccess = false
                    javaScriptCanOpenWindowsAutomatically = !blockPopups
                    setSupportMultipleWindows(!blockPopups)
                    if (target.desktopMode) {
                        userAgentString =
                            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                    }
                }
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
                            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (adBlockEnabled) {
                            view?.evaluateJavascript(WebAdBlocker.cosmeticAdCleanJs(), null)
                        }
                        onPageChanged(url.orEmpty(), view?.title.orEmpty())
                    }

                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        onPageChanged(url.orEmpty(), view?.title.orEmpty())
                    }
                }
                loadUrl(target.url)
            }
        },
        onRelease = { wv ->
            wv.stopLoading()
            wv.onPause()
            wv.destroy()
        }
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun M3uPreviewPlayer(
    target: PreviewTarget.Channel,
    autoReconnectEnabled: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val autoReconnectState = rememberUpdatedState(autoReconnectEnabled)

    var errorMsg by remember(target.channel.id, target.channel.url) { mutableStateOf<String?>(null) }
    var retryAttempt by remember(target.channel.id, target.channel.url) { mutableIntStateOf(0) }
    var reconnectCountdownSec by remember(target.channel.id, target.channel.url) { mutableIntStateOf(0) }
    var reconnectJob by remember(target.channel.id, target.channel.url) { mutableStateOf<Job?>(null) }
    var isPausedByLifecycle by remember(target.channel.id, target.channel.url) { mutableStateOf(false) }

    val isLocalContentUri = remember(target.channel.url) {
        target.channel.url.startsWith("content://", ignoreCase = true) ||
            target.channel.url.startsWith("file://", ignoreCase = true)
    }

    val exoPlayer = remember(target.channel.id, target.channel.url) {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val builder = ExoPlayer.Builder(context)
            .setWakeMode(C.WAKE_MODE_NETWORK)

        if (!isLocalContentUri) {
            val headers = mutableMapOf<String, String>()
            target.channel.referrer?.let { headers["Referer"] = it }
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(target.channel.userAgent ?: "Mozilla/5.0 (Linux; Android 16) J5PlayM3U/2.2")
                .setAllowCrossProtocolRedirects(true)
                .apply {
                    if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
                }
            builder.setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
        }

        builder.build().apply {
            setAudioAttributes(audioAttrs, true)
            setMediaItem(MediaItem.fromUri(target.channel.url))
            prepare()
            playWhenReady = true
        }
    }

    fun reconnectNow(resetAttempts: Boolean) {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectCountdownSec = 0
        if (resetAttempts) retryAttempt = 0
        errorMsg = null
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
                    errorMsg = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val canAutoRetry = autoReconnectState.value &&
                    !isPausedByLifecycle &&
                    StreamReconnectPolicy.isRetryableErrorCode(error.errorCode, isLocalContentUri)
                val nextAttempt = retryAttempt + 1
                val delayMs = if (canAutoRetry) StreamReconnectPolicy.nextDelayMs(nextAttempt) else null

                if (delayMs != null) {
                    retryAttempt = nextAttempt
                    errorMsg = null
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
                    errorMsg = if (canAutoRetry && retryAttempt >= StreamReconnectPolicy.MAX_AUTO_RETRIES) {
                        "สัญญาณขาดหาย ลองเชื่อมต่อใหม่ครบ ${StreamReconnectPolicy.MAX_AUTO_RETRIES} ครั้งแล้ว (${error.errorCodeName})"
                    } else {
                        "เล่นสตรีมไม่ได้ (${error.errorCodeName}): ${error.localizedMessage ?: ""}"
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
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
                }
            },
            update = { pv ->
                if (pv.player !== exoPlayer) {
                    pv.player = exoPlayer
                }
            }
        )

        if (reconnectCountdownSec > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                color = Color(0xEB1E293B),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = EvAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "สัญญาณสะดุด • เชื่อมต่อใหม่อัตโนมัติ ($retryAttempt/${StreamReconnectPolicy.MAX_AUTO_RETRIES}) ใน ${reconnectCountdownSec} วิ",
                        modifier = Modifier.weight(1f, fill = false),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { reconnectNow(resetAttempts = false) }) {
                        Text("ลองทันที", color = EvCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            errorMsg?.let { msg ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.weight(1f, fill = false),
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = { reconnectNow(resetAttempts = true) }) {
                            Text("ลองใหม่", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
