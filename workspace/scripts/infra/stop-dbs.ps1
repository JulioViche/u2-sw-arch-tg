# stop-dbs.ps1
# Detiene los contenedores de bases de datos
# Soporta tanto Docker Desktop nativo en Windows como Docker dentro de WSL

$ErrorActionPreference = 'Stop'

$nativeAvailable = $false
if (Get-Command docker -ErrorAction SilentlyContinue) {
    try {
        $daemonCheck = docker version --format '{{.Server.Version}}' 2>$null
        if ($LASTEXITCODE -eq 0 -and -not [string]::IsNullOrWhiteSpace($daemonCheck)) {
            $nativeAvailable = $true
        }
    } catch {}
}

if ($nativeAvailable) {
    Write-Host "[ENTORNO] Usando Docker nativo de Windows."
    docker compose down
} else {
    $repoPath = (Get-Location).Path
    $drive = $repoPath.Substring(0, 1).ToLower()
    $rest = $repoPath.Substring(2).Replace('\', '/')
    $wslPath = "/mnt/$drive$rest"
    
    $wslDistro = 'Ubuntu'
    if (Get-Command wsl -ErrorAction SilentlyContinue) {
        $raw = wsl -l -q 2>$null
        if ($raw) {
            $text = ($raw -join "`n") -replace "`0", ""
            $distros = $text -split "`r?`n" | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | ForEach-Object { $_.Trim() }
            if ($distros -notcontains 'Ubuntu' -and $distros.Count -gt 0) {
                $wslDistro = $distros[0]
            }
        }
    }
    Write-Host "[ENTORNO] Usando Docker dentro de WSL ($wslDistro)."
    $hasPlugin = wsl -d $wslDistro docker compose version 2>$null
    if ($LASTEXITCODE -eq 0) {
        wsl -d $wslDistro docker compose -f "$wslPath/docker-compose.yml" down
    } else {
        wsl -d $wslDistro docker-compose -f "$wslPath/docker-compose.yml" down
    }
}

Write-Host "Contenedores detenidos."
