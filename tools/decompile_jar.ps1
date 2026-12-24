param(
    [Parameter(Mandatory = $true)]
    [string]$JarPath,
    [string]$OutDir = '',
    [string]$DecompilerJar = '',
    [int]$MaxEntries = 5000,
    [int64]$MaxTotalBytes = 104857600
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

if (-not (Test-Path -Path $JarPath -PathType Leaf)) {
    Write-Host ('[LOI] Khong tim thay file JAR: ' + $JarPath) -ForegroundColor Red
    exit 1
}

$resolvedJar = (Resolve-Path -Path $JarPath).Path
$ext = [System.IO.Path]::GetExtension($resolvedJar).ToLowerInvariant()
if ($ext -ne '.jar' -and $ext -ne '.zip') {
    Write-Host '[LOI] Chi chap nhan file .jar hoac .zip.' -ForegroundColor Red
    exit 1
}

if ([string]::IsNullOrWhiteSpace($OutDir)) {
    $baseName = [System.IO.Path]::GetFileNameWithoutExtension($resolvedJar)
    $safeName = $baseName -replace '[^a-zA-Z0-9_-]', '_'
    $OutDir = Join-Path (Split-Path -Parent $resolvedJar) ('_decompiled_' + $safeName)
}

if (-not (Test-Path -Path $OutDir)) {
    New-Item -ItemType Directory -Path $OutDir -Force | Out-Null
}
$resolvedOut = [System.IO.Path]::GetFullPath($OutDir).TrimEnd('\') + '\'

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::OpenRead($resolvedJar)
try {
    $entryCount = $zip.Entries.Count
    if ($entryCount -gt $MaxEntries) {
        Write-Host ('[CHAN] File co qua nhieu muc (' + $entryCount + ' > ' + $MaxEntries + ').') -ForegroundColor Red
        exit 2
    }

    $totalBytes = [int64]0
    foreach ($entry in $zip.Entries) {
        $totalBytes += $entry.Length
        if ($totalBytes -gt $MaxTotalBytes) {
            Write-Host '[CHAN] Tong dung luong giai nen vuot gioi han an toan.' -ForegroundColor Red
            exit 3
        }
        $candidate = [System.IO.Path]::GetFullPath((Join-Path $resolvedOut $entry.FullName))
        if (-not $candidate.StartsWith($resolvedOut, [System.StringComparison]::OrdinalIgnoreCase)) {
            Write-Host ('[CHAN] Phat hien duong dan Zip Slip khong an toan: ' + $entry.FullName) -ForegroundColor Red
            exit 4
        }
    }

    $extractDir = Join-Path $resolvedOut 'extracted'
    if (-not (Test-Path -Path $extractDir)) {
        New-Item -ItemType Directory -Path $extractDir -Force | Out-Null
    }
    $extractRoot = [System.IO.Path]::GetFullPath($extractDir).TrimEnd('\') + '\'

    foreach ($entry in $zip.Entries) {
        $destPath = [System.IO.Path]::GetFullPath((Join-Path $extractRoot $entry.FullName))
        if (-not $destPath.StartsWith($extractRoot, [System.StringComparison]::OrdinalIgnoreCase)) {
            throw ('Zip Slip blocked: ' + $entry.FullName)
        }
        if ([string]::IsNullOrEmpty($entry.Name)) {
            if (-not (Test-Path -Path $destPath)) {
                New-Item -ItemType Directory -Path $destPath -Force | Out-Null
            }
            continue
        }
        $parentDir = Split-Path -Parent $destPath
        if (-not (Test-Path -Path $parentDir)) {
            New-Item -ItemType Directory -Path $parentDir -Force | Out-Null
        }
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $destPath, $true)
    }

    Write-Host ('[OK] Da giai nen an toan ' + $entryCount + ' muc vao: ' + $extractDir) -ForegroundColor Green

    # Kiem tra META-INF/MANIFEST.MF de canh bao namespace intermediary
    $manifestPath = Join-Path $extractDir 'META-INF\MANIFEST.MF'
    if (Test-Path -Path $manifestPath) {
        $manifestText = Get-Content -Path $manifestPath -Raw -Encoding UTF8
        if ($manifestText -match 'Fabric-Mapping-Namespace:\s*intermediary') {
            Write-Host '[CANH BAO] JAR nay dung mapping intermediary (class_xxxx / method_xxxx).' -ForegroundColor Yellow
            Write-Host '  Decompile se mat ten goc va co the mat lambda. Chi nen doc de hieu hanh vi.' -ForegroundColor Yellow
        }
    }
} finally {
    $zip.Dispose()
}

# Tuy chon goi decompiler cuc bo do nguoi dung tu cung cap (KHONG tu tai exe/jar tu Internet)
if (-not [string]::IsNullOrWhiteSpace($DecompilerJar)) {
    if (-not (Test-Path -Path $DecompilerJar -PathType Leaf)) {
        Write-Host ('[LOI] Khong tim thay file decompiler cuc bo: ' + $DecompilerJar) -ForegroundColor Red
        exit 5
    }
    $javaCmd = Get-Command 'java' -ErrorAction SilentlyContinue
    if ($null -eq $javaCmd) {
        Write-Host '[LOI] Khong tim thay lenh java tren may.' -ForegroundColor Red
        exit 6
    }
    $srcOut = Join-Path $resolvedOut 'decompiled_src'
    if (-not (Test-Path -Path $srcOut)) {
        New-Item -ItemType Directory -Path $srcOut -Force | Out-Null
    }
    Write-Host ('Dang goi decompiler cuc bo: ' + $DecompilerJar) -ForegroundColor Cyan
    & java -jar $DecompilerJar $resolvedJar $srcOut
    if ($LASTEXITCODE -ne 0) {
        Write-Host '[CANH BAO] Decompiler tra ve ma loi khac 0. Kiem tra lai tham so cua Vineflower/CFR.' -ForegroundColor Yellow
    } else {
        Write-Host ('[OK] Da xuat ma dich nguoc vao: ' + $srcOut) -ForegroundColor Green
    }
} else {
    Write-Host 'Goi y: Truyen -DecompilerJar <duong-dan-vineflower-hoac-cfr.jar> neu ban da tai san tren may.' -ForegroundColor Cyan
}
