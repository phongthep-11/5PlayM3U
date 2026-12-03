package com.j5play.m3u.car

import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.j5play.m3u.J5Application
import com.j5play.m3u.R
import com.j5play.m3u.data.CarDisplayMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Primary full-screen Android Auto player screen using NavigationTemplate + SurfaceCallback.
 * Provides touch gesture pass-through (via Action.PAN) and quick floating controls for
 * Web/YouTube browsing and M3U IPTV playback.
 */
class CarPlayerScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    private val app = J5Application.from(carContext)
    private val carBridge = app.carBridge
    private val surfaceRenderer = CarSurfaceRenderer(carContext) { invalidate() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceRenderer)
        surfaceRenderer.startListening()

        scope.launch {
            var lastMode = carBridge.state.value.mode
            var lastPlaying = carBridge.state.value.isPlaying
            carBridge.state.collect { state ->
                if (state.mode != lastMode || state.isPlaying != lastPlaying) {
                    lastMode = state.mode
                    lastPlaying = state.isPlaying
                    invalidate()
                }
            }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        scope.cancel()
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(null)
        surfaceRenderer.stopListeningAndCleanup()
    }

    override fun onGetTemplate(): Template {
        val state = carBridge.state.value
        val isM3u = state.mode == CarDisplayMode.M3U_PLAYER

        val actionStripBuilder = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("M3U")
                    .setIcon(carIcon(R.drawable.ic_car_tv))
                    .setOnClickListener {
                        screenManager.push(ChannelListScreen(carContext))
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("เว็บ")
                    .setIcon(carIcon(R.drawable.ic_car_web))
                    .setOnClickListener {
                        screenManager.push(BookmarkListScreen(carContext))
                    }
                    .build()
            )
            .addAction(
                if (isM3u) {
                    Action.Builder()
                        .setIcon(carIcon(if (state.isPlaying) R.drawable.ic_car_pause else R.drawable.ic_car_play))
                        .setOnClickListener { carBridge.togglePlayPause() }
                        .build()
                } else {
                    Action.Builder()
                        .setIcon(carIcon(R.drawable.ic_car_back))
                        .setOnClickListener { carBridge.webBack() }
                        .build()
                }
            )
            .addAction(
                Action.Builder()
                    .setIcon(carIcon(R.drawable.ic_car_tune))
                    .setOnClickListener {
                        screenManager.push(CarControlsScreen(carContext))
                    }
                    .build()
            )

        val templateBuilder = NavigationTemplate.Builder()
            .setActionStrip(actionStripBuilder.build())

        // MapActionStrip + Action.PAN requires Car API Level 2+ and enables SurfaceCallback gestures
        if (carContext.carAppApiLevel >= 2) {
            val mapActions = ActionStrip.Builder()
                .addAction(Action.PAN)
                .apply {
                    if (isM3u) {
                        addAction(
                            Action.Builder()
                                .setIcon(carIcon(R.drawable.ic_car_prev))
                                .setOnClickListener { carBridge.playPreviousChannel() }
                                .build()
                        )
                        addAction(
                            Action.Builder()
                                .setIcon(carIcon(R.drawable.ic_car_next))
                                .setOnClickListener { carBridge.playNextChannel() }
                                .build()
                        )
                        addAction(
                            Action.Builder()
                                .setIcon(carIcon(R.drawable.ic_car_aspect))
                                .setOnClickListener { carBridge.cycleAspectMode() }
                                .build()
                        )
                    } else {
                        addAction(
                            Action.Builder()
                                .setIcon(carIcon(R.drawable.ic_car_fullscreen))
                                .setOnClickListener { carBridge.toggleWebFullscreen() }
                                .build()
                        )
                        addAction(
                            Action.Builder()
                                .setIcon(carIcon(R.drawable.ic_car_refresh))
                                .setOnClickListener { carBridge.webReload() }
                                .build()
                        )
                        addAction(
                            Action.Builder()
                                .setIcon(carIcon(R.drawable.ic_car_home))
                                .setOnClickListener { carBridge.webHome() }
                                .build()
                        )
                    }
                }
                .build()

            templateBuilder.setMapActionStrip(mapActions)
            templateBuilder.setPanModeListener { /* Touch/pan events flow to SurfaceCallback */ }
        }

        return templateBuilder.build()
    }

    private fun carIcon(resId: Int): CarIcon {
        return CarIcon.Builder(IconCompat.createWithResource(carContext, resId)).build()
    }
}
