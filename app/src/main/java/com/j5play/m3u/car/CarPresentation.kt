package com.j5play.m3u.car

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.OptIn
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
import com.j5play.m3u.R
import com.j5play.m3u.data.AppRepository
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.VideoAspectMode
import com.j5play.m3u.player.CarPlaybackBridge
import com.j5play.m3u.web.WebAdBlocker
import java.io.ByteArrayInputStream

/**
 * Secondary display Presentation rendered onto the VirtualDisplay backed by Android Auto's Surface.
 * Hosts both a hardware-accelerated WebView (for YouTube / Web) and a Media3 ExoPlayer PlayerView
 * (using TextureView so video composites reliably into the VirtualDisplay surface).
 */
class CarPresentation(
    outerContext: Context,
    display: Display,
    private val repository: AppRepository,
    private val carBridge: CarPlaybackBridge,
    private val onStateChangedForTemplate: () -> Unit
) : Presentation(outerContext, display, R.style.Theme_J5CarPresentation) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val hideBannerRunnable = Runnable {
        statusOverlay?.visibility = View.GONE
    }

    private var webView: WebView? = null
    private var fullscreenContainer: FrameLayout? = null
    private var customFullscreenView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private var playerView: PlayerView? = null
    private var exoPlayer: ExoPlayer? = null

    private var statusOverlay: LinearLayout? = null
    private var loadingSpinner: ProgressBar? = null
    private var statusText: TextView? = null

    private var currentMode: CarDisplayMode = CarDisplayMode.WEB
    private var isReleased: Boolean = false
    @Volatile
    private var adBlockEnabled: Boolean = repository.settings.value.adBlockEnabled
    @Volatile
    private var autoFullscreenVideo: Boolean = repository.settings.value.autoFullscreenVideo

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.car_presentation_layout)

        webView = findViewById(R.id.car_web_view)
        fullscreenContainer = findViewById(R.id.car_fullscreen_video_container)
        playerView = findViewById(R.id.car_player_view)
        statusOverlay = findViewById(R.id.car_status_overlay)
        loadingSpinner = findViewById(R.id.car_loading_spinner)
        statusText = findViewById(R.id.car_status_text)

        setupWebView()
        applyAspectMode(carBridge.state.value.aspectMode)
        applyZoom(carBridge.state.value.webZoomPercent)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val wv = webView ?: return
        wv.setBackgroundColor(android.graphics.Color.BLACK)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false
            allowFileAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            userAgentString = MOBILE_CHROME_UA
        }

        wv.addJavascriptInterface(
            object {
                @JavascriptInterface
                fun onFullscreenChanged(active: Boolean) {
                    mainHandler.post {
                        carBridge.updateRuntimeState { it.copy(isWebFullscreen = active) }
                        if (active) {
                            showBanner("เต็มจอวิดีโออัตโนมัติ (แตะปุ่มเต็มจอเพื่อออก)", loading = false, autoHide = true)
                        }
                        onStateChangedForTemplate()
                    }
                }
            },
            "J5CarBridge"
        )

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                // Keep HTTP/HTTPS navigation inside WebView; block intent:// / app-launch hijacks
                return scheme != "http" && scheme != "https"
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                if (adBlockEnabled && request != null) {
                    val reqUrl = request.url?.toString()
                    if (WebAdBlocker.shouldBlock(reqUrl, request.isForMainFrame)) {
                        carBridge.recordBlockedAd()
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val targetUrl = url ?: return
                carBridge.updateRuntimeState {
                    it.copy(
                        currentUrl = targetUrl,
                        isLoading = true,
                        isWebFullscreen = false,
                        errorMessage = null,
                        canGoBack = view?.canGoBack() == true
                    )
                }
                showBanner("กำลังโหลดเว็บ...", loading = true, autoHide = false)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val finalUrl = url ?: carBridge.state.value.currentUrl
                val title = view?.title?.takeIf { it.isNotBlank() } ?: finalUrl
                repository.recordWebHistory(
                    title = title,
                    url = finalUrl,
                    desktopMode = carBridge.state.value.desktopMode
                )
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
                showBanner(title, loading = false, autoHide = true)
                onStateChangedForTemplate()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    val msg = "โหลดหน้าเว็บไม่สำเร็จ: ${error?.description ?: "ข้อผิดพลาดเครือข่าย"}"
                    carBridge.updateRuntimeState {
                        it.copy(isLoading = false, errorMessage = msg)
                    }
                    showBanner(msg, loading = false, autoHide = true)
                }
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                val container = fullscreenContainer ?: return
                if (customFullscreenView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customFullscreenView = view
                customViewCallback = callback
                container.removeAllViews()
                if (view != null) {
                    container.addView(
                        view,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
                container.visibility = View.VISIBLE
                webView?.visibility = View.GONE
                carBridge.updateRuntimeState { it.copy(isWebFullscreen = true) }
                onStateChangedForTemplate()
            }

            override fun onHideCustomView() {
                exitCustomFullscreenView()
            }
        }
    }

    private fun exitCustomFullscreenView() {
        val container = fullscreenContainer ?: return
        val wasActive = customFullscreenView != null
        customFullscreenView?.let { container.removeView(it) }
        customFullscreenView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        container.visibility = View.GONE
        if (currentMode == CarDisplayMode.WEB) {
            webView?.visibility = View.VISIBLE
        }
        if (wasActive) {
            carBridge.updateRuntimeState { it.copy(isWebFullscreen = false) }
            onStateChangedForTemplate()
        }
    }

    fun updateWebPreferences(adBlock: Boolean, autoFs: Boolean) {
        adBlockEnabled = adBlock
        autoFullscreenVideo = autoFs
        webView?.evaluateJavascript(
            "window.__j5AutoFsEnabled = ${if (autoFs) "true" else "false"};",
            null
        )
    }

    fun toggleWebFullscreen() {
        if (isReleased || currentMode != CarDisplayMode.WEB) return
        if (customFullscreenView != null) {
            exitCustomFullscreenView()
            showBanner("ออกจากโหมดเต็มจอ", loading = false, autoHide = true)
            return
        }
        val wv = webView ?: return
        wv.evaluateJavascript(
            "(function(){ if(!window.__j5ToggleImmersiveFullscreen){ return 'NO_HELPER'; } return window.__j5ToggleImmersiveFullscreen() ? 'ON' : 'OFF'; })()"
        ) { raw ->
            val result = raw?.trim('"') ?: ""
            when (result) {
                "ON" -> {
                    carBridge.updateRuntimeState { it.copy(isWebFullscreen = true) }
                    showBanner("เต็มจอวิดีโอแล้ว", loading = false, autoHide = true)
                    onStateChangedForTemplate()
                }
                "OFF" -> {
                    carBridge.updateRuntimeState { it.copy(isWebFullscreen = false) }
                    showBanner("ออกจากโหมดเต็มจอ", loading = false, autoHide = true)
                    onStateChangedForTemplate()
                }
                else -> {
                    wv.evaluateJavascript(WebAdBlocker.installVideoFullscreenHelperJs(autoFullscreenVideo), null)
                    showBanner("ไม่พบวิดีโอบนหน้านี้", loading = false, autoHide = true)
                }
            }
        }
    }

    // ---- Mode & Playback Commands ----

    fun loadUrl(url: String, desktopMode: Boolean) {
        if (isReleased) return
        currentMode = CarDisplayMode.WEB
        stopAndHidePlayer()

        exitCustomFullscreenView()
        webView?.visibility = View.VISIBLE
        webView?.onResume()
        webView?.settings?.userAgentString = if (desktopMode) DESKTOP_CHROME_UA else MOBILE_CHROME_UA
        webView?.loadUrl(url)

        carBridge.updateRuntimeState {
            it.copy(
                mode = CarDisplayMode.WEB,
                currentUrl = url,
                desktopMode = desktopMode,
                isPlaying = false,
                errorMessage = null
            )
        }
        onStateChangedForTemplate()
    }

    @OptIn(UnstableApi::class)
    fun playChannel(channel: M3uChannel) {
        if (isReleased) return
        currentMode = CarDisplayMode.M3U_PLAYER

        // Pause WebView audio/JS while playing M3U stream
        exitCustomFullscreenView()
        webView?.onPause()
        webView?.visibility = View.GONE
        playerView?.visibility = View.VISIBLE

        releaseExoPlayer()

        val headers = mutableMapOf<String, String>()
        if (!channel.referrer.isNullOrBlank()) {
            headers["Referer"] = channel.referrer
        }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(channel.userAgent ?: DEFAULT_PLAYER_UA)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
            .apply {
                setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
                setHandleAudioBecomingNoisy(true)
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                carBridge.updateRuntimeState {
                                    it.copy(isLoading = true, errorMessage = null)
                                }
                                showBanner("กำลังบัฟเฟอร์: ${channel.name}", loading = true, autoHide = false)
                            }

                            Player.STATE_READY -> {
                                carBridge.updateRuntimeState {
                                    it.copy(isLoading = false, isPlaying = playWhenReady, errorMessage = null)
                                }
                                showBanner("กำลังเล่น: ${channel.name}", loading = false, autoHide = true)
                                onStateChangedForTemplate()
                            }

                            Player.STATE_ENDED -> {
                                carBridge.updateRuntimeState {
                                    it.copy(isLoading = false, isPlaying = false)
                                }
                                showBanner("สตรีมจบแล้ว: ${channel.name}", loading = false, autoHide = true)
                                onStateChangedForTemplate()
                            }

                            Player.STATE_IDLE -> Unit
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        carBridge.updateRuntimeState { it.copy(isPlaying = isPlaying) }
                        onStateChangedForTemplate()
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        val msg = "เล่นช่อง ${channel.name} ไม่ได้ (${error.errorCodeName})"
                        carBridge.updateRuntimeState {
                            it.copy(isLoading = false, isPlaying = false, errorMessage = msg)
                        }
                        showBanner(msg, loading = false, autoHide = false)
                        onStateChangedForTemplate()
                    }
                })
            }

        exoPlayer = player
        playerView?.player = player
        applyAspectMode(carBridge.state.value.aspectMode)

        player.setMediaItem(MediaItem.fromUri(channel.url))
        player.prepare()
        player.playWhenReady = true

        carBridge.updateRuntimeState {
            it.copy(
                mode = CarDisplayMode.M3U_PLAYER,
                currentChannel = channel,
                currentTitle = channel.name,
                isLoading = true,
                errorMessage = null
            )
        }
        showBanner("กำลังเปิดช่อง: ${channel.name}", loading = true, autoHide = false)
        onStateChangedForTemplate()
    }

    fun togglePlayPause() {
        if (currentMode == CarDisplayMode.M3U_PLAYER) {
            val player = exoPlayer ?: return
            if (player.isPlaying) {
                player.pause()
                showBanner("หยุดชั่วคราว", loading = false, autoHide = true)
            } else {
                player.play()
                showBanner("กำลังเล่นต่อ", loading = false, autoHide = true)
            }
            onStateChangedForTemplate()
        } else {
            // In Web mode, toggle HTML5 <video> play/pause via JS if present
            webView?.evaluateJavascript(
                "(function(){var v=document.querySelector('video'); if(v){ if(v.paused){v.play();}else{v.pause();} }})();",
                null
            )
        }
    }

    fun webBack() {
        if (customFullscreenView != null) {
            exitCustomFullscreenView()
            return
        }
        val wv = webView ?: return
        if (wv.canGoBack()) {
            wv.goBack()
        } else {
            showBanner("อยู่หน้าแรกแล้ว", loading = false, autoHide = true)
        }
    }

    fun webForward() {
        val wv = webView ?: return
        if (wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun webReload() {
        if (currentMode == CarDisplayMode.WEB) {
            webView?.reload()
        } else {
            carBridge.state.value.currentChannel?.let { playChannel(it) }
        }
    }

    fun applyZoom(zoomPercent: Int) {
        webView?.settings?.textZoom = zoomPercent.coerceIn(75, 200)
    }

    @OptIn(UnstableApi::class)
    fun applyAspectMode(aspectMode: VideoAspectMode) {
        val pv = playerView ?: return
        pv.resizeMode = when (aspectMode) {
            VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        }
        if (currentMode == CarDisplayMode.M3U_PLAYER) {
            showBanner("สัดส่วนภาพ: ${aspectMode.labelTh}", loading = false, autoHide = true)
        }
    }

    fun updateVisibleArea(visibleArea: Rect) {
        val overlay = statusOverlay ?: return
        val lp = overlay.layoutParams as? FrameLayout.LayoutParams ?: return
        val rootHeight = findViewById<View>(R.id.car_root_container)?.height ?: 0
        if (rootHeight > 0 && visibleArea.bottom in 1..rootHeight) {
            val bottomInset = (rootHeight - visibleArea.bottom).coerceAtLeast(0)
            lp.bottomMargin = bottomInset + 18
            overlay.layoutParams = lp
        }
    }

    // ---- Android Auto Surface Gesture Forwarding ----

    fun handleCarTap(x: Float, y: Float) {
        if (isReleased) return
        if (currentMode == CarDisplayMode.M3U_PLAYER) {
            togglePlayPause()
            return
        }

        val targetView: View = if (customFullscreenView != null) {
            fullscreenContainer ?: return
        } else {
            webView ?: return
        }

        val downTime = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEvent = MotionEvent.obtain(downTime, downTime + 45L, MotionEvent.ACTION_UP, x, y, 0)
        try {
            targetView.dispatchTouchEvent(downEvent)
            targetView.dispatchTouchEvent(upEvent)
        } finally {
            downEvent.recycle()
            upEvent.recycle()
        }
    }

    fun handleCarScroll(distanceX: Float, distanceY: Float) {
        if (isReleased || currentMode != CarDisplayMode.WEB) return
        val wv = webView ?: return
        val dx = distanceX.toInt()
        val dy = distanceY.toInt()
        wv.scrollBy(dx, dy)
        // Also scroll inner scrollable containers (e.g. YouTube mobile feed) if root didn't move
        if (dy != 0) {
            wv.evaluateJavascript("window.scrollBy($dx, $dy);", null)
        }
    }

    fun handleCarFling(velocityX: Float, velocityY: Float) {
        if (isReleased || currentMode != CarDisplayMode.WEB) return
        webView?.flingScroll((-velocityX * 0.45f).toInt(), (-velocityY * 0.45f).toInt())
    }

    fun handleCarScale(scaleFactor: Float) {
        if (isReleased || currentMode != CarDisplayMode.WEB) return
        if (scaleFactor > 1.08f) {
            carBridge.adjustZoom(+10)
        } else if (scaleFactor < 0.92f) {
            carBridge.adjustZoom(-10)
        }
    }

    private fun showBanner(message: String, loading: Boolean, autoHide: Boolean) {
        mainHandler.removeCallbacks(hideBannerRunnable)
        statusText?.text = message
        loadingSpinner?.visibility = if (loading) View.VISIBLE else View.GONE
        statusOverlay?.visibility = View.VISIBLE
        if (autoHide) {
            mainHandler.postDelayed(hideBannerRunnable, 3_500L)
        }
    }

    private fun stopAndHidePlayer() {
        releaseExoPlayer()
        playerView?.visibility = View.GONE
    }

    private fun releaseExoPlayer() {
        playerView?.player = null
        exoPlayer?.release()
        exoPlayer = null
    }

    fun releaseResources() {
        if (isReleased) return
        isReleased = true
        mainHandler.removeCallbacksAndMessages(null)
        releaseExoPlayer()
        exitCustomFullscreenView()
        webView?.apply {
            stopLoading()
            onPause()
            destroy()
        }
        webView = null
    }

    companion object {
        private const val MOBILE_CHROME_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val DESKTOP_CHROME_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val DEFAULT_PLAYER_UA =
            "Mozilla/5.0 (Linux; Android 14) J5PlayM3U/1.0 ExoPlayer"
    }
}
