param(
    [string]$Alias = "j5play",
    [string]$Password = ""
)

$ErrorActionPreference = "Stop"
$keytool = "$env:LOCALAPPDATA\Java\jdk-17\bin\keytool.exe"
if (-not (Test-Path $keytool)) {
    $keytool = "keytool"
}

$keyDir = Join-Path $env:USERPROFILE ".j5play-keys"
New-Item -ItemType Directory -Force -Path $keyDir | Out-Null
$jksPath = Join-Path $keyDir "j5play-release.jks"

if ([string]::IsNullOrWhiteSpace($Password)) {
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $bytes = New-Object byte[] 18
    $rng.GetBytes($bytes)
    $Password = [Convert]::ToBase64String($bytes).Replace('+', 'A').Replace('/', 'B').Replace('=', '9')
}

if (-not (Test-Path $jksPath)) {
    Write-Host "Generating persistent release keystore at: $jksPath" -ForegroundColor Cyan
    & $keytool -genkeypair -v `
        -keystore $jksPath `
        -alias $Alias `
        -keyalg RSA `
        -keysize 2048 `
        -validity 10000 `
        -storepass $Password `
        -keypass $Password `
        -dname "CN=J5PlayM3U, OU=Auto, O=J5Play, L=Bangkok, S=Bangkok, C=TH"
} else {
    Write-Host "Keystore already exists at: $jksPath" -ForegroundColor Yellow
}

$escapedPath = $jksPath.Replace('\', '\\')
$propsContent = @"
storeFile=$escapedPath
storePassword=$Password
keyAlias=$Alias
keyPassword=$Password
"@
Set-Content -Path (Join-Path $PSScriptRoot "keystore.properties") -Value $propsContent

$base64Path = Join-Path $keyDir "SIGNING_KEY_BASE64.txt"
$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($jksPath))
Set-Content -Path $base64Path -Value $base64 -NoNewline

Write-Host "`nDone! Local keystore.properties created (gitignored)." -ForegroundColor Green
Write-Host "To enable matching signed Cloud APKs in GitHub Actions, add these 4 Repository Secrets at:" -ForegroundColor Yellow
Write-Host "https://github.com/phongthep-11/5PlayM3U/settings/secrets/actions`n" -ForegroundColor Cyan
Write-Host "  1. SIGNING_KEY_BASE64     -> (copy full content from: $base64Path)"
Write-Host "  2. SIGNING_KEY_ALIAS      -> $Alias"
Write-Host "  3. SIGNING_STORE_PASSWORD -> (saved in keystore.properties)"
Write-Host "  4. SIGNING_KEY_PASSWORD   -> (saved in keystore.properties)"
