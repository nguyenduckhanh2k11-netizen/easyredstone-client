param(
    [string]$RepoName = 'easyredstone-client',
    [ValidateSet('private', 'public')]
    [string]$Visibility = 'private',
    [switch]$DoPush
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $ProjectRoot

try {
    Write-Host '=== Kiem tra cau hinh GitHub Actions cho easyredstone ===' -ForegroundColor Cyan

    # 1. Kiem tra .gitignore
    $gitignorePath = Join-Path $ProjectRoot '.gitignore'
    if (-not (Test-Path $gitignorePath)) {
        Write-Host '[LOI] Thieu file .gitignore!' -ForegroundColor Red
        exit 1
    }
    Write-Host '[OK] Da co .gitignore.' -ForegroundColor Green

    # 2. Quet placeholder trong gradle.properties, build.gradle, workflow
    $scanTargets = @(
        (Join-Path $ProjectRoot 'gradle.properties'),
        (Join-Path $ProjectRoot 'build.gradle')
    )
    $workflowDir = Join-Path $ProjectRoot '.github\workflows'
    if (Test-Path $workflowDir) {
        $wfFiles = Get-ChildItem -Path $workflowDir -Filter '*.yml' -File
        foreach ($wf in $wfFiles) {
            $scanTargets += $wf.FullName
        }
    }

    $placeholders = @()
    $pattern = '<can-dien-va-kiem-chung>|<check-latest-tag>'
    foreach ($file in $scanTargets) {
        if (-not (Test-Path $file)) {
            continue
        }
        $lines = Get-Content -Path $file -Encoding UTF8
        for ($i = 0; $i -lt $lines.Count; $i++) {
            if ($lines[$i] -match $pattern) {
                $rel = $file.Substring($ProjectRoot.Length).TrimStart('\')
                $placeholders += ('{0}:{1}: {2}' -f $rel, ($i + 1), $lines[$i].Trim())
            }
        }
    }

    if ($placeholders.Count -gt 0) {
        Write-Host ''
        Write-Host '[CHAN] Con placeholder chua dien (khong duoc push):' -ForegroundColor Yellow
        foreach ($item in $placeholders) {
            Write-Host ('  - ' + $item) -ForegroundColor Yellow
        }
        if ($DoPush) {
            Write-Host ''
            Write-Host 'Hay dien day du version/tag trong cac file tren roi chay lai voi -DoPush.' -ForegroundColor Red
            exit 2
        }
    } else {
        Write-Host '[OK] Khong con placeholder nao.' -ForegroundColor Green
    }

    # 3. Kiem tra file mat trong git ls-files (neu da co .git)
    $secretPattern = '(^|[\\/])(\.env(\..+)?|.*secret.*|.*token.*|.*\.skvault|\.release_secret\.json|\.release_state\.json)$'
    if (Test-Path (Join-Path $ProjectRoot '.git')) {
        $tracked = & git ls-files
        $badFiles = @()
        foreach ($f in $tracked) {
            if ($f -match $secretPattern) {
                $badFiles += $f
            }
        }
        if ($badFiles.Count -gt 0) {
            Write-Host '[LOI] Phat hien file nhay cam dang duoc Git theo doi:' -ForegroundColor Red
            foreach ($bf in $badFiles) {
                Write-Host ('  - ' + $bf) -ForegroundColor Red
            }
            exit 3
        }
        Write-Host '[OK] Khong lot file mat trong Git.' -ForegroundColor Green
    }

    if (-not $DoPush) {
        Write-Host ''
        Write-Host 'Che do kiem tra (dry-run). Chay lai voi -DoPush sau khi da dien het placeholder.' -ForegroundColor Cyan
        exit 0
    }

    # 4. Khoi tao Git (neu chua co) va commit
    if (-not (Test-Path (Join-Path $ProjectRoot '.git'))) {
        & git init -b main
        if ($LASTEXITCODE -ne 0) {
            throw 'Khong the chay git init -b main'
        }
    }

    & git add -A
    if ($LASTEXITCODE -ne 0) {
        throw 'Khong the chay git add -A'
    }

    $staged = & git diff --cached --name-only
    foreach ($sf in $staged) {
        if ($sf -match $secretPattern) {
            & git reset HEAD -- $sf | Out-Null
            throw ('Da chan file nhay cam khong duoc commit: ' + $sf)
        }
    }

    $hasChanges = & git status --porcelain
    if ($hasChanges) {
        & git commit -m 'Khoi tao du an easyredstone sach kem GitHub Actions'
        if ($LASTEXITCODE -ne 0) {
            throw 'Khong the tao commit Git.'
        }
    }

    # 5. Kiem tra gh CLI
    $ghCmd = Get-Command 'gh' -ErrorAction SilentlyContinue
    $ghReady = $false
    if ($null -ne $ghCmd) {
        & gh auth status 2>&1 | Out-Null
        if ($LASTEXITCODE -eq 0) {
            $ghReady = $true
        }
    }

    if ($ghReady) {
        $flag = '--private'
        if ($Visibility -eq 'public') {
            $flag = '--public'
        }
        & gh repo create $RepoName $flag --source=. --remote=origin --push
        if ($LASTEXITCODE -ne 0) {
            throw 'Khong the tao/push repo bang gh CLI.'
        }
        $repoUrl = (& gh repo view --json url -q .url).Trim()
        Write-Host ''
        Write-Host ('[XONG] Da push len GitHub: ' + $repoUrl) -ForegroundColor Green
        Write-Host ('Mo tab Actions de bam Run workflow: ' + $repoUrl + '/actions') -ForegroundColor Cyan
    } else {
        Write-Host ''
        Write-Host 'Chua co gh CLI hoac chua dang nhap. Lam theo 3 buoc tren web GitHub:' -ForegroundColor Yellow
        Write-Host ('1. Vao https://github.com/new va tao repo ten: ' + $RepoName + ' (' + $Visibility + ', KHONG tick README/.gitignore).')
        Write-Host '2. Copy URL repo (dang https://github.com/<tai-khoan>/' + $RepoName + '.git).'
        Write-Host '3. Chay 2 lenh sau tai thu muc du an:'
        Write-Host ('   git remote add origin https://github.com/<tai-khoan>/' + $RepoName + '.git')
        Write-Host '   git push -u origin main'
    }
} finally {
    Pop-Location
}
