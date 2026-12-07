param(
    [switch]$LoginFirst
)

$ErrorActionPreference = "Stop"
$ClientRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ClientRoot

Write-Host "=== ComPOS 3-Tier Launcher ===" -ForegroundColor Cyan

# 1. Cari direktori Application-Tier PHP
$phpDirCandidates = @(
    $env:COMPOS_PHP_DIR,
    "C:\laragon\www\realtime-application-tier-php",
    (Join-Path (Split-Path -Parent $ClientRoot) "realtime-application-tier-php")
) | Where-Object { $_ -and (Test-Path (Join-Path $_ "public\router.php")) }

$PhpDir = $phpDirCandidates | Select-Object -First 1
if (-not $PhpDir) {
    Write-Error "Folder realtime-application-tier-php tidak ditemukan. Set environment variable COMPOS_PHP_DIR jika berada di lokasi lain."
    exit 1
}

# 2. Cari binary php.exe (PATH atau Laragon / XAMPP)
$PhpExe = $null
$phpCmd = Get-Command php -ErrorAction SilentlyContinue
if ($phpCmd) {
    $PhpExe = $phpCmd.Source
} else {
    $laragonPhps = Get-ChildItem "C:\laragon\bin\php\*\php.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending
    if ($laragonPhps) {
        $PhpExe = $laragonPhps[0].FullName
    } elseif (Test-Path "C:\xampp\php\php.exe") {
        $PhpExe = "C:\xampp\php\php.exe"
    }
}

if (-not $PhpExe) {
    Write-Error "Executable php.exe tidak ditemukan di PATH, Laragon, maupun XAMPP."
    exit 1
}

function Test-PhpApiReady {
    foreach ($u in @("http://127.0.0.1:8000/api/menu", "http://localhost:8000/api/menu")) {
        try {
            $resp = Invoke-WebRequest -Uri $u -UseBasicParsing -TimeoutSec 2
            if ($resp.StatusCode -eq 200) { return $true }
        } catch {
        }
    }
    return $false
}

# 3. Cek apakah port 8000 sudah aktif; jika belum, jalankan PHP built-in server di 127.0.0.1:8000
if (-not (Test-PhpApiReady)) {
    Write-Host "[1/3] Menyalakan PHP Application-Tier di http://127.0.0.1:8000 ..." -ForegroundColor Yellow
    Write-Host "      PHP : $PhpExe"
    Write-Host "      Dir : $PhpDir"
    Start-Process -FilePath $PhpExe `
        -ArgumentList "-S", "127.0.0.1:8000", "-t", "public", "public/router.php" `
        -WorkingDirectory $PhpDir `
        -WindowStyle Minimized | Out-Null
} else {
    Write-Host "[1/3] Port 8000 sudah aktif, memverifikasi endpoint PHP..." -ForegroundColor Green
}

# 4. Tunggu hingga http://localhost:8000/api/menu merespons HTTP 200 OK
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    if (Test-PhpApiReady) {
        $ready = $true
        break
    }
    Start-Sleep -Milliseconds 500
}

if (-not $ready) {
    Write-Error "Server PHP gagal merespons HTTP 200 OK di http://localhost:8000/api/menu setelah 15 detik. Pastikan MySQL aktif."
    exit 1
}
Write-Host "[2/3] Application-Tier PHP siap (HTTP 200 OK)." -ForegroundColor Green

# 5. Compile Java Client-Tier jika belum ada atau ada perubahan terbaru
$needsCompile = -not (Test-Path (Join-Path $ClientRoot "bin\ComPosApp.class"))
if (-not $needsCompile) {
    $classTime = (Get-Item (Join-Path $ClientRoot "bin\ComPosApp.class")).LastWriteTimeUtc
    $newerSrc = Get-ChildItem -Path (Join-Path $ClientRoot "src") -Filter *.java -Recurse |
        Where-Object { $_.LastWriteTimeUtc -gt $classTime } |
        Select-Object -First 1
    if ($newerSrc) {
        $needsCompile = $true
    }
}

if ($needsCompile) {
    Write-Host "[2.5/3] Mengompilasi Client-Tier Java Swing..." -ForegroundColor Yellow
    if (-not (Test-Path "bin")) {
        New-Item -ItemType Directory -Path "bin" | Out-Null
    }
    $javaFiles = (Get-ChildItem -Path "src" -Filter *.java -Recurse).FullName
    & javac -encoding UTF-8 -cp "lib/*" -d "bin" $javaFiles
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Kompilasi Java gagal (exit code $LASTEXITCODE)."
        exit $LASTEXITCODE
    }
}

# 6. Jalankan aplikasi desktop Java Swing ComPosApp
Write-Host "[3/3] Menjalankan ComPOS Desktop Client (Java Swing)..." -ForegroundColor Cyan
if ($LoginFirst) {
    & java -cp "bin;lib/*" ComPosApp --login
} else {
    & java -cp "bin;lib/*" ComPosApp
}
