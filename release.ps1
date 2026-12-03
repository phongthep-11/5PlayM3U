param(
    [Parameter(Mandatory = $true)]
    [string]$Version,
    [string]$Message = "",
    [switch]$StageAll
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$cleanVersion = $Version.TrimStart('v', 'V')
if ($cleanVersion -notmatch '^[0-9]+\.[0-9]+\.[0-9]+$') {
    throw "Version must be in MAJOR.MINOR.PATCH format (e.g. 1.1.1), got: $Version"
}
$tag = "v$cleanVersion"
if ([string]::IsNullOrWhiteSpace($Message)) {
    $Message = "Release $tag"
}

Write-Host "Preparing release $tag ..." -ForegroundColor Cyan

# Update default fallback version in app/build.gradle.kts safely
$gradleFile = Join-Path $PSScriptRoot "app\build.gradle.kts"
$parts = $cleanVersion.Split('.')
$major = [int]($parts[0])
$minor = [int]($parts[1])
$patch = [int]($parts[2])
$versionCode = $major * 10000 + $minor * 100 + $patch

$content = Get-Content $gradleFile -Raw
$content = [regex]::Replace(
    $content,
    '(val resolvedVersionName: String =\r?\n[^\r\n]*\?: ")([0-9]+\.[0-9]+\.[0-9]+)(")',
    "`${1}$cleanVersion`${3}"
)
$content = [regex]::Replace(
    $content,
    '(val resolvedVersionCode: Int =\r?\n[^\r\n]*\?: )([0-9]+)',
    "`${1}$versionCode"
)
Set-Content -Path $gradleFile -Value $content -NoNewline

if ($StageAll) {
    git add -A
} else {
    git add -u
    git add app/build.gradle.kts
    $untracked = git ls-files --others --exclude-standard
    if ($untracked) {
        Write-Host "Note: untracked files were NOT staged automatically (pass -StageAll to include them):" -ForegroundColor Yellow
        $untracked | ForEach-Object { Write-Host "  $_" -ForegroundColor Yellow }
    }
}

$staged = git diff --cached --name-only
if ($staged) {
    git commit -m "$Message"
}

git tag -a $tag -m "$Message"
git push origin main
git push origin $tag

Write-Host "`nPushed $tag to GitHub! GitHub Actions will build & publish the APK + AAB to:" -ForegroundColor Green
Write-Host "https://github.com/phongthep-11/5PlayM3U/releases/tag/$tag" -ForegroundColor Cyan
