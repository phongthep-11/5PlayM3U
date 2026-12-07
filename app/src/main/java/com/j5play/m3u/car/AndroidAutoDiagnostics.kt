package com.j5play.m3u.car

import android.content.Context
import android.content.Intent
import android.os.Build

data class AndroidAutoDiagnosticReport(
    val androidVersionLabel: String,
    val sdkInt: Int,
    val isAndroid14OrHigher: Boolean,
    val isAndroid15OrHigher: Boolean,
    val androidAutoInstalled: Boolean,
    val androidAutoVersion: String?,
    val parkedCarLauncherRegistered: Boolean,
    val installerPackage: String?,
    val initiatingPackage: String?,
    val isInstalledFromPlayStore: Boolean
) {
    fun toPlainSummary(isCarConnected: Boolean, surfaceInfo: String, errorMessage: String?): String {
        return buildString {
            appendLine("=== J5PlayM3U Android Auto Diagnostic ===")
            appendLine("Android: $androidVersionLabel (API $sdkInt)")
            appendLine("Android Auto: ${if (androidAutoInstalled) "Installed (${androidAutoVersion ?: "unknown"})" else "Not found"}")
            appendLine("Parked Car-Launcher (Full-Screen YouTube + M3U Video): $parkedCarLauncherRegistered")
            appendLine("Installer: ${installerPackage ?: "direct/unknown"} | Initiating: ${initiatingPackage ?: "unknown"}")
            appendLine("Play Store trusted install: $isInstalledFromPlayStore")
            appendLine("Car Theater active: $isCarConnected ($surfaceInfo)")
            if (!errorMessage.isNullOrBlank()) {
                appendLine("Last error: $errorMessage")
            }
        }.trim()
    }
}

object AndroidAutoDiagnostics {

    const val ANDROID_AUTO_PACKAGE = "com.google.android.projection.gearhead"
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
            installerPackage = installerPkg,
            initiatingPackage = initiatingPkg,
            isInstalledFromPlayStore = fromPlayStore
        )
    }
}
