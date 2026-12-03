package com.j5play.m3u.car

import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import com.j5play.m3u.J5Application
import com.j5play.m3u.data.CarDisplayMode
import com.j5play.m3u.player.CarCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Bridges Android Auto's SurfaceCallback with a VirtualDisplay + CarPresentation pipeline
 * and listens to live commands from both the Car UI and the Phone companion UI.
 */
class CarSurfaceRenderer(
    private val carContext: CarContext,
    private val onTemplateInvalidate: () -> Unit
) : SurfaceCallback {

    private val app = J5Application.from(carContext)
    private val carBridge = app.carBridge
    private val repository = app.repository

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var commandJob: Job? = null

    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: CarPresentation? = null
    private var lastVisibleArea: Rect? = null

    fun startListening() {
        commandJob?.cancel()
        commandJob = scope.launch {
            carBridge.commands.collect { cmd ->
                handleCommand(cmd)
            }
        }
    }

    fun stopListeningAndCleanup() {
        commandJob?.cancel()
        commandJob = null
        scope.cancel()
        mainHandler.post { teardownDisplay() }
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val surface = surfaceContainer.surface
        val width = surfaceContainer.width
        val height = surfaceContainer.height
        val dpi = surfaceContainer.dpi.takeIf { it > 0 }
            ?: carContext.resources.displayMetrics.densityDpi

        if (surface == null || width <= 0 || height <= 0) {
            Log.w(TAG, "Surface invalid: surface=$surface width=$width height=$height")
            return
        }

        mainHandler.post {
            teardownDisplay()

            val displayManager = carContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val vd = try {
                displayManager.createVirtualDisplay(
                    "J5PlayM3UCarDisplay",
                    width,
                    height,
                    dpi,
                    surface,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create VirtualDisplay", e)
                null
            }

            val display = vd?.display
            if (vd == null || display == null) {
                vd?.release()
                carBridge.updateRuntimeState {
                    it.copy(
                        isCarConnected = false,
                        surfaceInfo = "ไม่สามารถสร้าง VirtualDisplay ได้",
                        errorMessage = "ไม่สามารถสร้างจอจำลองสำหรับ Android Auto ได้"
                    )
                }
                return@post
            }

            virtualDisplay = vd
            try {
                val displayContext = carContext.createDisplayContext(display)
                val pres = CarPresentation(
                    outerContext = displayContext,
                    display = display,
                    repository = repository,
                    carBridge = carBridge,
                    onStateChangedForTemplate = onTemplateInvalidate
                )
                pres.show()
                presentation = pres
                lastVisibleArea?.let { pres.updateVisibleArea(it) }

                carBridge.updateRuntimeState {
                    it.copy(
                        isCarConnected = true,
                        surfaceInfo = "${width}x${height} @ ${dpi}dpi",
                        errorMessage = null
                    )
                }

                restoreCurrentContent(pres)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to show CarPresentation", e)
                teardownDisplay()
                carBridge.updateRuntimeState {
                    it.copy(
                        isCarConnected = false,
                        errorMessage = "แสดงผลบนจอรถไม่สำเร็จ: ${e.localizedMessage ?: e.javaClass.simpleName}"
                    )
                }
            }
        }
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        lastVisibleArea = visibleArea
        mainHandler.post {
            presentation?.updateVisibleArea(visibleArea)
        }
    }

    override fun onStableAreaChanged(stableArea: Rect) {
        // Stable area tracked automatically; full-bleed surface kept for video playback
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        mainHandler.post {
            teardownDisplay()
            carBridge.updateRuntimeState {
                it.copy(
                    isCarConnected = false,
                    isPlaying = false,
                    surfaceInfo = "ตัดการเชื่อมต่อจอรถแล้ว"
                )
            }
            onTemplateInvalidate()
        }
    }

    override fun onClick(x: Float, y: Float) {
        mainHandler.post { presentation?.handleCarTap(x, y) }
    }

    override fun onScroll(distanceX: Float, distanceY: Float) {
        mainHandler.post { presentation?.handleCarScroll(distanceX, distanceY) }
    }

    override fun onFling(velocityX: Float, velocityY: Float) {
        mainHandler.post { presentation?.handleCarFling(velocityX, velocityY) }
    }

    override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
        mainHandler.post { presentation?.handleCarScale(scaleFactor) }
    }

    private fun restoreCurrentContent(pres: CarPresentation) {
        val state = carBridge.state.value
        val settings = repository.settings.value
        when (state.mode) {
            CarDisplayMode.M3U_PLAYER -> {
                val channel = state.currentChannel
                    ?: repository.getChannelById(settings.lastChannelId)
                    ?: repository.channels.value.firstOrNull()
                if (channel != null) {
                    pres.playChannel(channel)
                } else {
                    pres.loadUrl(state.currentUrl.ifBlank { settings.homeUrl }, state.desktopMode)
                }
            }

            CarDisplayMode.WEB -> {
                pres.loadUrl(state.currentUrl.ifBlank { settings.homeUrl }, state.desktopMode)
            }
        }
    }

    private fun handleCommand(cmd: CarCommand) {
        val pres = presentation ?: return
        when (cmd) {
            is CarCommand.OpenUrl -> pres.loadUrl(cmd.url, cmd.desktopMode)
            is CarCommand.PlayChannel -> pres.playChannel(cmd.channel)
            CarCommand.TogglePlayPause -> pres.togglePlayPause()
            CarCommand.WebBack -> pres.webBack()
            CarCommand.WebForward -> pres.webForward()
            CarCommand.WebReload -> pres.webReload()
            CarCommand.WebHome -> pres.loadUrl(
                repository.settings.value.homeUrl,
                repository.settings.value.defaultDesktopMode
            )
            CarCommand.ToggleWebFullscreen -> pres.toggleWebFullscreen()
            is CarCommand.UpdateWebPreferences -> pres.updateWebPreferences(
                cmd.adBlockEnabled,
                cmd.autoFullscreenVideo
            )
            is CarCommand.SetZoom -> pres.applyZoom(cmd.zoomPercent)
            is CarCommand.SetAspectMode -> pres.applyAspectMode(cmd.aspectMode)
            CarCommand.SwitchToWeb -> pres.loadUrl(
                carBridge.state.value.currentUrl,
                carBridge.state.value.desktopMode
            )
            CarCommand.SwitchToM3u -> {
                carBridge.state.value.currentChannel?.let { pres.playChannel(it) }
            }
        }
    }

    private fun teardownDisplay() {
        try {
            presentation?.releaseResources()
            presentation?.dismiss()
        } catch (e: Exception) {
            Log.w(TAG, "Error dismissing CarPresentation", e)
        } finally {
            presentation = null
        }

        try {
            virtualDisplay?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing VirtualDisplay", e)
        } finally {
            virtualDisplay = null
        }
    }

    companion object {
        private const val TAG = "J5CarSurfaceRenderer"
    }
}
