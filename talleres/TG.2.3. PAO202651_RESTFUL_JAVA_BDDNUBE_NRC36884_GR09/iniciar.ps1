param(
    [ValidateSet('Local', 'AWS')]
    [Parameter(Position = 0)]
    [string]$Modo
)

$ErrorActionPreference = 'Stop'
if (!$PSBoundParameters.ContainsKey('Modo')) {
    $seleccion = Read-Host 'Elige modo: [L]ocal (predeterminado) o [A]WS'
    $Modo = if ($seleccion -match '^(a|aws)$') { 'AWS' } else { 'Local' }
}
$raiz = $PSScriptRoot
$servidor = Join-Path $raiz '04. SERVIDOR\EurekaBankRest'
$asadmin = Join-Path $env:USERPROFILE 'Payara_Server\glassfish\bin\asadmin.bat'
$dominio = 'eurekabank-rest'
$dominioConfig = Join-Path $env:USERPROFILE "Payara_Server\glassfish\domains\$dominio\config"
$mysqlCredenciales = Join-Path $dominioConfig 'mysql-local.env'
$appEnv = Join-Path $dominioConfig '.env'
$wslPidFile = Join-Path $dominioConfig 'wsl-ubuntu.pid'
$mvn = 'C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd'
$javaHome = 'C:\Users\GABI\.vscode\extensions\sonarsource.sonarlint-vscode-6.4.0-win32-x64\jre\21.0.13-win32-x86_64.tar'
$mysqlKeys = @('MYSQL_ROOT_PASSWORD', 'MYSQL_USER', 'MYSQL_PASSWORD')
$mysqlEnvAnterior = @{}
foreach ($clave in $mysqlKeys) { $mysqlEnvAnterior[$clave] = [Environment]::GetEnvironmentVariable($clave, 'Process') }

function Leer-Env([string]$ruta) {
    $resultado = @{}
    foreach ($linea in Get-Content -LiteralPath $ruta) {
        if ($linea -match '^\s*([^#=\s]+)\s*=(.*)$') { $resultado[$Matches[1]] = $Matches[2].Trim() }
    }
    return $resultado
}

function Guardar-Env([string]$ruta, [System.Collections.IDictionary]$valores) {
    $lineas = foreach ($clave in $valores.Keys) { "$clave=$($valores[$clave])" }
    [IO.File]::WriteAllLines($ruta, [string[]]$lineas, [Text.UTF8Encoding]::new($false))
}

if (!(Test-Path -LiteralPath $asadmin) -or !(Test-Path -LiteralPath $mvn) -or !(Test-Path -LiteralPath "$javaHome\bin\java.exe")) {
    throw 'No encuentro Payara, Maven de NetBeans o el JDK 21 instalado en este equipo.'
}

if (!(Test-Path -LiteralPath (Join-Path $env:USERPROFILE "Payara_Server\glassfish\domains\$dominio"))) {
    & $asadmin create-domain --portbase 10000 --nopassword $dominio
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear el dominio aislado de EurekaBankRest.' }
}
New-Item -ItemType Directory -Force -Path $dominioConfig | Out-Null
foreach ($archivoPrivado in @($mysqlCredenciales, $appEnv)) {
    if (Test-Path -LiteralPath $archivoPrivado) { icacls $archivoPrivado /grant:r "$env:USERNAME`:(M)" 'SYSTEM:(R)' 'Administrators:(R)' | Out-Null }
}

if ($Modo -eq 'AWS') {
    $origen = $env:EUREKABANK_ENV_FILE
    if (!$origen -or !(Test-Path -LiteralPath $origen)) { throw 'No encuentro el archivo de credenciales AWS indicado por EUREKABANK_ENV_FILE.' }
    $awsEnv = Leer-Env $origen
    if ($awsEnv.DB_URL -cnotmatch '^jdbc:mysql://(?:localhost|127\.0\.0\.1):13306/java_restful_nube\?[^\s]*sslMode=VERIFY_IDENTITY(?:&|$)' -or
        !$awsEnv.DB_TRUSTSTORE_URL -or !$awsEnv.DB_TRUSTSTORE_PASSWORD -or !$awsEnv.DB_USER -or !$awsEnv.DB_PASSWORD) {
        throw 'Configura el túnel MySQL 13306, usuario y truststore para java_restful_nube con VERIFY_IDENTITY.'
    }
    if (!(Test-NetConnection 127.0.0.1 -Port 13306 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
        throw 'El túnel MySQL de Session Manager no está disponible.'
    }
    if (!(Test-Path -LiteralPath $appEnv)) { New-Item -ItemType File -Path $appEnv | Out-Null }
    & icacls.exe $appEnv /inheritance:r /grant:r "${env:USERDOMAIN}\${env:USERNAME}:(F)" 'SYSTEM:(R)' | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo proteger la configuración AWS.' }
    Guardar-Env $appEnv $awsEnv
} else {
    if (!(Test-Path -LiteralPath $mysqlCredenciales)) {
        $envAnterior = wsl.exe -d Ubuntu -- docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' nube_java_restful-mysql-1 2>$null
        if ($LASTEXITCODE -ne 0) { throw 'No hay credenciales locales guardadas ni un contenedor anterior del que recuperarlas; no borraré el volumen.' }
        $mysqlEnv = @{}
        foreach ($linea in $envAnterior) { if ($linea -match '^(MYSQL_ROOT_PASSWORD|MYSQL_USER|MYSQL_PASSWORD)=(.*)$') { $mysqlEnv[$Matches[1]] = $Matches[2] } }
        if (!$mysqlEnv.MYSQL_ROOT_PASSWORD -or !$mysqlEnv.MYSQL_USER -or !$mysqlEnv.MYSQL_PASSWORD) { throw 'El contenedor anterior no tiene todas las credenciales requeridas; no borraré el volumen.' }
        Guardar-Env $mysqlCredenciales $mysqlEnv
        icacls $mysqlCredenciales /inheritance:r /grant:r "$env:USERNAME`:(M)" 'SYSTEM:(R)' 'Administrators:(R)' | Out-Null
    }
    $mysqlEnv = Leer-Env $mysqlCredenciales
    foreach ($clave in $mysqlKeys) {
        if (!$mysqlEnv[$clave]) { throw "Falta $clave en las credenciales locales seguras." }
    }
    Guardar-Env $appEnv @{
        DB_URL = 'jdbc:mysql://127.0.0.1:3307/java_restful_nube?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci'
        DB_USER = $mysqlEnv.MYSQL_USER
        DB_PASSWORD = $mysqlEnv.MYSQL_PASSWORD
    }
    icacls $appEnv /inheritance:r /grant:r "$env:USERNAME`:(M)" 'SYSTEM:(R)' 'Administrators:(R)' | Out-Null
}

$env:JAVA_HOME = $javaHome
$env:Path = "$javaHome\bin;$env:Path"
$env:EUREKABANK_ENV_FILE = ''

$dominioXml = Join-Path $dominioConfig 'domain.xml'
$dominioArriba = (Get-NetTCPConnection -LocalPort 10048 -State Listen -ErrorAction SilentlyContinue | Measure-Object).Count -gt 0
$appRegistrada = Select-String -LiteralPath $dominioXml -Pattern 'name="EurekaBankRest-run"' -Quiet
if ($appRegistrada) {
    if (!$dominioArriba) {
        & $asadmin start-domain $dominio
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar el dominio para retirar el despliegue anterior.' }
        $dominioArriba = $true
    }
    & $asadmin --port 10048 undeploy EurekaBankRest-run
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo retirar la versión anterior de EurekaBankRest.' }
}
if ($dominioArriba) {
    & $asadmin --port 10048 stop-domain $dominio
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo detener el dominio aislado antes de actualizar la aplicación.' }
}

Push-Location $servidor
try {
    & $mvn test package
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación o las pruebas; no se desplegó la aplicación.' }
} finally { Pop-Location }

if ($Modo -eq 'Local') {
    $keepAlive = $null
    if (Test-Path -LiteralPath $wslPidFile) {
        $keepAlive = Get-Process -Id ([int](Get-Content -LiteralPath $wslPidFile)) -ErrorAction SilentlyContinue
        if ($keepAlive -and $keepAlive.ProcessName -ne 'wsl') { $keepAlive = $null }
    }
    if (!$keepAlive) {
        $keepAlive = Start-Process -FilePath 'wsl.exe' -ArgumentList @('-d', 'Ubuntu', '--', 'sleep', 'infinity') -WindowStyle Hidden -PassThru
        Set-Content -LiteralPath $wslPidFile -Value $keepAlive.Id
        Start-Sleep -Seconds 2
    }
    $wslenvAnterior = $env:WSLENV
    foreach ($clave in $mysqlKeys) { [Environment]::SetEnvironmentVariable($clave, $mysqlEnv[$clave], 'Process') }
    $env:WSLENV = (@($env:WSLENV -split ':' | Where-Object { $_ -and $_ -notin $mysqlKeys }) + $mysqlKeys) -join ':'
    Push-Location $servidor
    try {
        wsl.exe -d Ubuntu --cd $servidor sh ./iniciar-local.sh
        if ($LASTEXITCODE -ne 0) { throw 'Falló el reinicio de MySQL local.' }
    } finally {
        Pop-Location
        [Environment]::SetEnvironmentVariable('WSLENV', $wslenvAnterior, 'Process')
        foreach ($clave in $mysqlKeys) { [Environment]::SetEnvironmentVariable($clave, $mysqlEnvAnterior[$clave], 'Process') }
    }
}

& $asadmin start-domain $dominio
if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar el dominio aislado de Payara.' }
& $asadmin --port 10048 deploy --upload=false --force=true --name EurekaBankRest-run --contextroot EurekaBankRest (Join-Path $servidor 'target\EurekaBankRest')
if ($LASTEXITCODE -ne 0) { throw 'Payara no pudo desplegar EurekaBankRest.' }

$url = 'http://localhost:10080/EurekaBankRest/'
$respuesta = Invoke-WebRequest -Uri $url -UseBasicParsing -MaximumRedirection 5 -TimeoutSec 30
Write-Host "EurekaBankRest respondió HTTP $($respuesta.StatusCode): $url"

