param(
    [string]$PhoneIp = '192.168.10.165',
    [int]$AdbPort = 5555
)

$ErrorActionPreference = 'Continue'
$mutexCreated = $false
$scriptMutex = New-Object System.Threading.Mutex($true, 'Global\StreamControlAutoSyncWifi', [ref]$mutexCreated)
if (-not $mutexCreated) {
    Write-Host "[AutoSync] Another instance is already running. Exiting to prevent Gradle cache corruption." -ForegroundColor Yellow
    exit 0
}
$projectRoot = Split-Path -Parent $PSScriptRoot
$sdkRoot = 'C:\Users\mahmu\AppData\Local\Android\Sdk'
$jbrPath = 'C:\Program Files\Android\Android Studio\jbr'
$adbExe = Join-Path $sdkRoot 'platform-tools\adb.exe'
$apkPath = Join-Path $projectRoot 'app\build\outputs\apk\debug\app-debug.apk'

$env:JAVA_HOME = $jbrPath
$env:ANDROID_HOME = $sdkRoot
$env:Path = "$jbrPath\bin;$sdkRoot\platform-tools;$env:Path"

$targetWifi = "${PhoneIp}:${AdbPort}"

function Ensure-PhoneTarget {
    $devicesOut = (& $adbExe devices) -join "`n"
    if ($devicesOut -match "(?m)^$([regex]::Escape($targetWifi))\s+device") {
        return $targetWifi
    }
    Write-Host "[AutoSync] Reconnecting to $targetWifi over Wi-Fi..." -ForegroundColor Cyan
    & $adbExe connect $targetWifi | Out-Null
    $devicesOut = (& $adbExe devices) -join "`n"
    if ($devicesOut -match "(?m)^$([regex]::Escape($targetWifi))\s+device") {
        return $targetWifi
    }
    # Fallback to any connected device (e.g. USB or mDNS wireless debugging)
    $m = [regex]::Match($devicesOut, '(?m)^(\S+)\s+device\b')
    if ($m.Success) {
        return $m.Groups[1].Value
    }
    return $null
}

function Get-SourceSignature {
    $watchDirs = @(
        (Join-Path $projectRoot 'app\src'),
        (Join-Path $projectRoot 'app\build.gradle.kts'),
        (Join-Path $projectRoot 'build.gradle.kts')
    )
    $entries = foreach ($item in $watchDirs) {
        if (Test-Path $item -PathType Container) {
            Get-ChildItem -Path $item -Recurse -File -ErrorAction SilentlyContinue
        } elseif (Test-Path $item -PathType Leaf) {
            Get-Item -Path $item -ErrorAction SilentlyContinue
        }
    }
    $raw = ($entries | Sort-Object FullName | ForEach-Object { "$($_.FullName)|$($_.Length)|$($_.LastWriteTimeUtc.Ticks)" }) -join "`n"
    return $raw.GetHashCode()
}

Write-Host "==========================================================" -ForegroundColor Green
Write-Host " StreamControl Wi-Fi Auto-Update Watcher Active" -ForegroundColor Green
Write-Host " Project : $projectRoot"
Write-Host " Target  : $targetWifi (same Wi-Fi network)"
Write-Host " Watching: app\src\** and build.gradle.kts"
Write-Host "==========================================================" -ForegroundColor Green

[void](Ensure-PhoneTarget)
$lastSig = Get-SourceSignature

while ($true) {
    Start-Sleep -Milliseconds 1500
    $currentSig = Get-SourceSignature
    if ($currentSig -ne $lastSig) {
        # Debounce rapid editor saves
        Start-Sleep -Milliseconds 800
        $currentSig = Get-SourceSignature
        $lastSig = $currentSig

        $stamp = Get-Date -Format 'HH:mm:ss'
        Write-Host "`n[$stamp] Change detected! Building updated APK..." -ForegroundColor Yellow

        Push-Location $projectRoot
        cmd.exe /c "gradlew.bat :app:assembleDebug --quiet"
        $buildExit = $LASTEXITCODE
        Pop-Location

        if ($buildExit -ne 0) {
            Write-Host "[$stamp] Build failed (exit $buildExit). Waiting for next save..." -ForegroundColor Red
            continue
        }

        $target = Ensure-PhoneTarget
        if (-not $target) {
            Write-Host "[$stamp] APK built, but phone ($targetWifi) is not reachable on Wi-Fi right now." -ForegroundColor Red
            continue
        }

        Write-Host "[$stamp] Pushing auto-update over network to $target ..." -ForegroundColor Cyan
        & $adbExe -s $target install -r -t $apkPath | Out-Null
        if ($LASTEXITCODE -eq 0) {
            & $adbExe -s $target shell am start -S -n com.streamcontrol.tvremote/.MainActivity | Out-Null
            Write-Host "[$stamp] Auto-updated & refreshed StreamControl on $target!" -ForegroundColor Green
        } else {
            Write-Host "[$stamp] ADB install failed on $target." -ForegroundColor Red
        }
    }
}
