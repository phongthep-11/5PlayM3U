package com.j5play.m3u

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.j5play.m3u.ui.CarHubTab
import com.j5play.m3u.ui.CarTheaterScreen
import com.j5play.m3u.ui.J5AppScreen
import com.j5play.m3u.ui.MainViewModel
import com.j5play.m3u.ui.theme.J5PlayTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var isTheaterMode by mutableStateOf(false)
    private var requestedTheaterTab by mutableStateOf(CarHubTab.SERVICES)
    private var userOpenedSettingsManually by mutableStateOf(false)
    private var pendingLocationPermissionCallback: ((Boolean) -> Unit)? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        pendingLocationPermissionCallback?.invoke(granted)
        pendingLocationPermissionCallback = null
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun requestLocationPermission(onResult: (Boolean) -> Unit) {
        if (hasLocationPermission()) {
            onResult(true)
            return
        }
        pendingLocationPermissionCallback = onResult
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    private val m3uFilePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importM3uFromUri(uri)
        }
    }

    private val localVideoPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalVideoFromUri(uri)
        }
    }

    private fun launchM3uPicker() {
        m3uFilePicker.launch(
            arrayOf(
                "audio/x-mpegurl",
                "application/vnd.apple.mpegurl",
                "application/x-mpegurl",
                "text/plain",
                "*/*"
            )
        )
    }

    private fun launchLocalVideoPicker() {
        localVideoPicker.launch(arrayOf("video/*"))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (isLaunchedOnCarDisplay(intent)) {
            isTheaterMode = true
        }
        handleIncomingViewIntent(intent)

        setContent {
            LaunchedEffect(isTheaterMode) {
                updateSystemBars(hideBars = isTheaterMode)
            }

            J5PlayTheme {
                if (isTheaterMode) {
                    CarTheaterScreen(
                        viewModel = viewModel,
                        initialTab = requestedTheaterTab,
                        onPickM3uFile = ::launchM3uPicker,
                        onPickLocalVideo = ::launchLocalVideoPicker,
                        onRequestLocationPermission = ::requestLocationPermission,
                        onOpenSettingsUi = {
                            userOpenedSettingsManually = true
                            isTheaterMode = false
                        }
                    )
                } else {
                    J5AppScreen(
                        viewModel = viewModel,
                        onEnterTheaterMode = { targetTab ->
                            userOpenedSettingsManually = false
                            requestedTheaterTab = targetTab
                            isTheaterMode = true
                        },
                        onPickM3uFile = ::launchM3uPicker,
                        onPickLocalVideo = ::launchLocalVideoPicker,
                        onRequestLocationPermission = ::requestLocationPermission
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isLaunchedOnCarDisplay(intent)) {
            userOpenedSettingsManually = false
            isTheaterMode = true
        }
        handleIncomingViewIntent(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!userOpenedSettingsManually && isLaunchedOnCarDisplay(intent)) {
            isTheaterMode = true
        }
    }

    private fun isLaunchedOnCarDisplay(launchIntent: Intent?): Boolean {
        val currentDisplayId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { display?.displayId }.getOrNull() ?: Display.DEFAULT_DISPLAY
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.displayId ?: Display.DEFAULT_DISPLAY
        }
        if (currentDisplayId != Display.DEFAULT_DISPLAY) return true

        val uiModeType = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        if (uiModeType == Configuration.UI_MODE_TYPE_CAR) return true

        val cats = launchIntent?.categories ?: return false
        return cats.contains("android.intent.category.CAR_LAUNCHER") ||
            cats.contains("androidx.car.app.category.NAVIGATION") ||
            cats.contains("android.intent.category.APP_MAPS")
    }

    private fun handleIncomingViewIntent(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_VIEW) return
        val url = incoming.dataString?.takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true)
        } ?: return
        viewModel.sendUrlToCar(input = url, desktopMode = false)
        requestedTheaterTab = CarHubTab.BROWSER
        userOpenedSettingsManually = false
        isTheaterMode = true
        incoming.action = Intent.ACTION_MAIN
    }

    private fun updateSystemBars(hideBars: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (hideBars) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
