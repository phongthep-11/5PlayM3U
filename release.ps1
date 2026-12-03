param(
    [Parameter(Mandatory = $true)]
    [string]$Version,
    [string]$Message = ""
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$cleanVersion = $Version.TrimStart('v', 'V')
$tag = "v$cleanVersion"
if ([string]::IsNullOrWhiteSpace($Message)) {
    $Message = "Release $tag"
}

Write-Host "Preparing release $tag ..." -ForegroundColor Cyan

# Update default fallback version in app/build.gradle.kts
$gradleFile = Join-Path $PSScriptRoot "app\build.gradle.kts"
$parts = $cleanVersion.Split('.')
$major = [int]($parts[0])
$minor = if ($parts.Length -gt 1) { [int]$parts[1] } else { 0 }
$patch = if ($parts.Length -gt 2) { [int]$parts[2] } else { 0 }
$versionCode = $major * 10000 + $minor * 100 + $patch

$content = Get-Content $gradleFile -Raw
$content = [regex]::Replace($content, '(\?: ")([0-9]+\.[0-9]+\.[0-9]+)(")', "`${1}$cleanVersion`${3}")
$content = [regex]::Replace($content, '(\?: )([0-9]+)(\r?\n)', "`${1}$versionCode`${3}")
Set-Content -Path $gradleFile -Value $content -NoNewline

git add -A
$status = git status --porcelain
if ($status) {
    git commit -m "$Message"
}

git tag -a $tag -m "$Message"
git push origin main
git push origin $tag

Write-Host "`nPushed $tag to GitHub! GitHub Actions will build & publish the APK to:" -ForegroundColor Green
Write-Host "https://github.com/phongthep-11/5PlayM3U/releases/tag/$tag" -ForegroundColor Cyan
