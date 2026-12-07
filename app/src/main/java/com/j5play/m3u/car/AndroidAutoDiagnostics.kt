package com.j5play.m3u.car

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.j5play.m3u.media.J5MediaLibraryService

data class AndroidAutoDiagnosticReport(
    val androidVersionLabel: String,
    val sdkInt: Int,
    val isAndroid14OrHigher: Boolean,
    val isAndroid15OrHigher: Boolean,
    val androidAutoInstalled: Boolean,
    val androidAutoVersion: String?,
    val parkedCarLauncherRegistered: Boolean,
    val mediaServiceRegistered: Boolean,
    val carServiceRegistered: Boolean,
    val installerPackage: String?,
    val initiatingPackage: String?,
    val isInstalledFromPlayStore: Boolean,
    val likelyHiddenBySideloadPolicy: Boolean
) {
    fun toPlainSummary(isCarConnected: Boolean, surfaceInfo: String, errorMessage: String?): String {
        return buildString {
            appendLine("=== J5PlayM3U Android Auto Diagnostic ===")
            appendLine("Android: $androidVersionLabel (API $sdkInt)")
            appendLine("Android Auto: ${if (androidAutoInstalled) "Installed (${androidAutoVersion ?: "unknown"})" else "Not found"}")
            appendLine("Parked Car-Launcher (Full-Screen YouTube + M3U Video): $parkedCarLauncherRegistered")
            appendLine("MediaBrowserService (Audio-only M3U mode) enabled: $mediaServiceRegistered")
            appendLine("CarAppService (Template mode) enabled: $carServiceRegistered")
            appendLine("Installer: ${installerPackage ?: "direct/unknown"} | Initiating: ${initiatingPackage ?: "unknown"}")
            appendLine("Play Store trusted install: $isInstalledFromPlayStore")
            appendLine("Car video surface connected: $isCarConnected ($surfaceInfo)")
            if (!errorMessage.isNullOrBlank()) {
                appendLine("Last error: $errorMessage")
            }
        }.trim()
    }
}

object AndroidAutoDiagnostics {

    private const val ANDROID_AUTO_PACKAGE = "com.google.android.projection.gearhead"
    private const val PLAY_STORE_PACKAGE = "com.android.vending"

    fun inspect(context: Context): AndroidAutoDiagnosticReport {
        val pm = context.packageManager
        val sdkInt = Build.VERSION.SDK_INT
        val isAndroid14OrHigher = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        val isAndroid15OrHigher = sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM

        val aaVersion = try {
            pm.getPackageInfo(ANDROID_AUTO_PACKAGE, 0).versionName
        } catch (_: Exception) {
            null
        }
        val aaInstalled = aaVersion != null

        val parkedCarLauncherRegistered = try {
            val intent = Intent(Intent.ACTION_MAIN)
                .addCategory("android.intent.category.CAR_LAUNCHER")
                .setPackage(context.packageName)
            pm.queryIntentActivities(intent, 0).isNotEmpty()
        } catch (_: Exception) {
            false
        }

        val mediaServiceRegistered = try {
            val intent = Intent("android.media.browse.MediaBrowserService").setPackage(context.packageName)
            pm.queryIntentServices(intent, 0).isNotEmpty()
        } catch (_: Exception) {
            false
        }

        val carServiceRegistered = try {
            val intent = Intent("androidx.car.app.CarAppService").setPackage(context.packageName)
            pm.queryIntentServices(intent, 0).isNotEmpty()
        } catch (_: Exception) {
            false
        }

        var installerPkg: String? = null
        var initiatingPkg: String? = null
        try {
            if (sdkInt >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(context.packageName)
                installerPkg = info.installingPackageName
                initiatingPkg = info.initiatingPackageName
            } else {
                @Suppress("DEPRECATION")
                installerPkg = pm.getInstallerPackageName(context.packageName)
                initiatingPkg = installerPkg
            }
        } catch (_: Exception) {
            // Keep null
        }

        val fromPlayStore = installerPkg == PLAY_STORE_PACKAGE &&
            (initiatingPkg == null || initiatingPkg == PLAY_STORE_PACKAGE)

        return AndroidAutoDiagnosticReport(
            androidVersionLabel = "Android ${Build.VERSION.RELEASE}",
            sdkInt = sdkInt,
            isAndroid14OrHigher = isAndroid14OrHigher,
            isAndroid15OrHigher = isAndroid15OrHigher,
            androidAutoInstalled = aaInstalled,
            androidAutoVersion = aaVersion,
            parkedCarLauncherRegistered = parkedCarLauncherRegistered,
            mediaServiceRegistered = mediaServiceRegistered,
            carServiceRegistered = carServiceRegistered,
            installerPackage = installerPkg,
            initiatingPackage = initiatingPkg,
            isInstalledFromPlayStore = fromPlayStore,
            likelyHiddenBySideloadPolicy = !isAndroid15OrHigher && isAndroid14OrHigher && !fromPlayStore
        )
    }

    fun isAudioOnlyMediaServiceEnabled(context: Context): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(
            ComponentName(context, J5MediaLibraryService::class.java)
        )
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    fun setAudioOnlyMediaServiceEnabled(context: Context, enabled: Boolean) {
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, J5MediaLibraryService::class.java),
            newState,
            PackageManager.DONT_KILL_APP
        )
    }
}
