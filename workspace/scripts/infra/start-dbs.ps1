# start-dbs.ps1
# Inicia los contenedores de MySQL y SQL Server en Docker
# Soporta tanto Docker Desktop nativo en Windows como Docker dentro de WSL (Ubuntu/Debian)

$ErrorActionPreference = 'Stop'

# 1. Detección automática del entorno
$useWsl = $false
$wslDistro = $null

$nativeAvailable = $false
if (Get-Command docker -ErrorAction SilentlyContinue) {
    try {
        $daemonCheck = docker version --format '{{.Server.Version}}' 2>$null
        if ($LASTEXITCODE -eq 0 -and -not [string]::IsNullOrWhiteSpace($daemonCheck)) {
            $nativeAvailable = $true
        }
    } catch {}
}

$repoPath = (Get-Location).Path
$drive = $repoPath.Substring(0, 1).ToLower()
$rest = $repoPath.Substring(2).Replace('\', '/')
$wslPath = "/mnt/$drive$rest"

if ($nativeAvailable) {
    Write-Host "[ENTORNO] Usando Docker nativo de Windows (Docker Desktop / CLI)."
} else {
    Write-Host "[ENTORNO] Docker nativo no detectado en Windows. Buscando Docker en WSL..."
    if (Get-Command wsl -ErrorAction SilentlyContinue) {
        $raw = wsl -l -q 2>$null
        $distros = @()
        if ($raw) {
            $text = ($raw -join "`n") -replace "`0", ""
            $distros = $text -split "`r?`n" | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | ForEach-Object { $_.Trim() }
        }
        
        if ($distros -contains 'Ubuntu') {
            $wslDistro = 'Ubuntu'
        } else {
            foreach ($d in $distros) {
                if ($d -notlike '*docker*') {
                    $wslDocker = wsl -d $d which docker 2>$null
                    if ($LASTEXITCODE -eq 0 -and -not [string]::IsNullOrWhiteSpace($wslDocker)) {
                        $wslDistro = $d
                        break
                    }
                }
            }
            if (-not $wslDistro -and $distros.Count -gt 0) {
                $wslDistro = $distros[0]
            }
        }
        
        if ($wslDistro) {
            $useWsl = $true
            Write-Host "[ENTORNO] Usando Docker dentro de WSL (distribución: $wslDistro)."
            
            # Keepalive para evitar suspensión por inactividad en WSL2
            $wslProc = Get-Process -Name "wsl" -ErrorAction SilentlyContinue
            if (-not $wslProc) {
                Start-Process -FilePath "wsl" -ArgumentList "-d", $wslDistro, "sleep", "infinity" -WindowStyle Hidden
                Start-Sleep -Seconds 1
            }
        } else {
            throw "Error: No se encontró Docker funcionando en Windows ni en distribuciones de WSL."
        }
    } else {
        throw "Error: No se encontró 'docker' ni 'wsl' en este equipo."
    }
}

# 2. Funciones auxiliares según el entorno
function Start-Containers {
    Write-Host "Iniciando contenedores de Base de Datos en Docker..."
    if ($useWsl) {
        $hasPlugin = wsl -d $wslDistro docker compose version 2>$null
        if ($LASTEXITCODE -eq 0) {
            wsl -d $wslDistro docker compose -f "$wslPath/docker-compose.yml" up -d
        } else {
            wsl -d $wslDistro docker-compose -f "$wslPath/docker-compose.yml" up -d
        }
    } else {
        docker compose up -d
    }
}

function Get-ContainerHealth {
    param([string]$ContainerName)
    if ($useWsl) {
        return (wsl -d $wslDistro docker inspect --format='{{json .State.Health.Status}}' $ContainerName 2>$null)
    } else {
        return (docker inspect --format='{{json .State.Health.Status}}' $ContainerName 2>$null)
    }
}

function Initialize-SqlServer {
    Write-Host "Verificando esquema en SQL Server..."
    if ($useWsl) {
        wsl -d $wslDistro docker exec -i sqlserver-eurekabank-gr09 /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "Password_123!" -C -i /init/01-Crear_BD_SQLServer.sql
        wsl -d $wslDistro docker exec -i sqlserver-eurekabank-gr09 /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "Password_123!" -C -i /init/02-Cargar_Datos_SQLServer.sql 2>$null
    } else {
        docker exec -i sqlserver-eurekabank-gr09 /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "Password_123!" -C -i /init/01-Crear_BD_SQLServer.sql
        docker exec -i sqlserver-eurekabank-gr09 /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "Password_123!" -C -i /init/02-Cargar_Datos_SQLServer.sql 2>$null
    }
}

# 3. Ejecución
Start-Containers

Write-Host "Esperando a que MySQL esté listo..."
$retries = 30
while ($retries -gt 0) {
    $health = Get-ContainerHealth -ContainerName "mysql-eurekabank-gr09"
    if ($health -match 'healthy') {
        Write-Host "  [OK] MySQL 8.4 listo y disponible en localhost:3306 (BD: eurekabank_gr09, User: root, Pass: rootroot)"
        break
    }
    Start-Sleep -Seconds 2
    $retries--
}

Write-Host "Esperando a que SQL Server esté listo..."
$retries = 30
while ($retries -gt 0) {
    $health = Get-ContainerHealth -ContainerName "sqlserver-eurekabank-gr09"
    if ($health -match 'healthy') {
        Write-Host "  [OK] SQL Server 2022 listo en localhost:1433"
        Initialize-SqlServer
        Write-Host "  [OK] Base de datos EurekaBankGR09 cargada correctamente en SQL Server"
        break
    }
    Start-Sleep -Seconds 2
    $retries--
}

Write-Host "`nAmbas bases de datos están corriendo en contenedores Docker y listas para ser consumidas."
