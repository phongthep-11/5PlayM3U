param(
    [switch]$Install
)

$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "$env:LOCALAPPDATA\Java\jdk-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"

Set-Location $PSScriptRoot
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon

$apkPath = Join-Path $PSScriptRoot "app\build\outputs\apk\debug\app-debug.apk"
Write-Host "`nAPK ready: $apkPath" -ForegroundColor Cyan

if ($Install) {
    Write-Host "Installing to connected Android device via ADB..." -ForegroundColor Yellow
    adb install -r $apkPath
}
