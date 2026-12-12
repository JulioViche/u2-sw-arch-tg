# Levanta los 4 servidores de la Unidad 2 contra la base en la nube:
#   TG.2.1 SOAP Java   -> Payara  http://localhost:8080/eurekabank-soap-java-servidor/WSEureka
#   TG.2.3 REST Java   -> Payara  http://localhost:8080/eurekabank-rest-java-servidor/api/eureka
#   TG.2.2 SOAP .NET   -> dotnet  http://localhost:5080/WSEureka
#   TG.2.4 REST .NET   -> dotnet  http://localhost:5081/api/eureka
#
# Uso:  .\levantar-servidores.ps1               compila, (re)despliega y arranca los 4
#       .\levantar-servidores.ps1 -SinCompilar  usa los WAR ya generados en target\
#       .\levantar-servidores.ps1 -Detener      detiene los 2 .NET y repliega los 2 WAR (Payara sigue encendido)
param([switch]$SinCompilar, [switch]$Detener)
$ErrorActionPreference = 'Stop'

$raiz     = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$talleres = Join-Path $raiz 'talleres'
$tools    = 'C:\Users\GABI\Documents\ESPE VIII SII2026\tools'
$jdk      = Join-Path $tools 'mise\installs\java\temurin-21.0.13.1+2.0.LTS'
$mvn      = 'C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd'
$asadmin  = Join-Path $env:USERPROFILE 'Payara_Server\bin\asadmin.bat'
$logs     = Join-Path $env:TEMP 'eurekabank-servidores'

$java = @(
    @{ Nombre = 'TG.2.1 SOAP Java'; Carpeta = 'TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36884_GR09\04. SERVIDOR'
       War = 'WS_EurekaBank_SOAP_JAVA_GR09'; Url = 'http://localhost:8080/eurekabank-soap-java-servidor/WSEureka?wsdl' },
    @{ Nombre = 'TG.2.3 REST Java'; Carpeta = 'TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09\04. SERVIDOR'
       War = 'eurekabank-rest-java-gr09'; Url = 'http://localhost:8080/eurekabank-rest-java-servidor/api/eureka/agencias' }
)
$dotnet = @(
    @{ Nombre = 'TG.2.2 SOAP .NET'; Proceso = 'EurekaBank.SoapServer'; Taller = 'TG.2.2.'
       Proyecto = 'TG.2.2. PAO202651_SOAP_DOTNET_BDDNUBE_NRC36884_GR09\04. SERVIDOR\EurekaBank.SoapServer.csproj'
       Url = 'http://localhost:5080/WSEureka' },
    @{ Nombre = 'TG.2.4 REST .NET'; Proceso = 'EurekaBank.Api'; Taller = 'TG.2.4.'
       Proyecto = 'TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09\04. SERVIDOR\EurekaBank.Api\EurekaBank.Api.csproj'
       Url = 'http://localhost:5081/api/eureka/agencias' }
)

foreach ($ruta in $jdk, $mvn, $asadmin) { if (-not (Test-Path $ruta)) { throw "No existe: $ruta" } }
$env:JAVA_HOME = $jdk
$env:AS_JAVA   = $jdk   # JDK con el que arranca Payara
$env:PATH      = "$jdk\bin;$env:PATH"

function Stop-ServidoresDotnet {
    foreach ($s in $dotnet) {
        # Solo los procesos de este repositorio (también por la unión C:\u2).
        Get-CimInstance Win32_Process -Filter "Name = '$($s.Proceso).exe'" |
            Where-Object { $_.ExecutablePath -like "*$($s.Taller)*" } |
            ForEach-Object { Stop-Process -Id $_.ProcessId -Force; Write-Host "Detenido $($s.Nombre) (PID $($_.ProcessId))" }
    }
}

# Responde = el servidor está escuchando; un 401/404/405 también cuenta (las rutas piden sesión o POST).
function Test-Responde([string]$url) {
    try { Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 5 | Out-Null; return $true }
    catch { return $null -ne $_.Exception.Response }
}

if ($Detener) {
    Stop-ServidoresDotnet
    foreach ($s in $java) { & $asadmin --interactive=false undeploy $s.War 2>$null | Out-Null; Write-Host "Replegado $($s.Nombre)" }
    return
}

# Un túnel SSM caducado sigue escuchando en el puerto pero corta la conexión: hay que probar la base de verdad.
function Test-MySqlVivo {
    # MySQL saluda primero al conectar; sin saludo, el túnel está muerto.
    $tcp = New-Object System.Net.Sockets.TcpClient
    try {
        if (-not $tcp.ConnectAsync('127.0.0.1', 13306).Wait(3000)) { return $false }
        $tcp.GetStream().ReadTimeout = 5000
        return $tcp.GetStream().Read((New-Object byte[] 64), 0, 64) -gt 0
    } catch { return $false } finally { $tcp.Dispose() }
}
function Test-SqlServerVivo {
    $partes = @{}
    foreach ($p in ($env:EUREKABANK_DB_CONNECTION_STRING -split ';')) { $k, $v = $p -split '=', 2; if ($v) { $partes[$k.Trim()] = $v } }
    & sqlcmd -S '127.0.0.1,11433' -U $partes['User Id'] -P $partes['Password'] -C -l 10 -h -1 -Q 'SET NOCOUNT ON; SELECT 1' 2>$null | Out-Null
    return $LASTEXITCODE -eq 0
}
function Import-VariablesEureka {
    [Environment]::GetEnvironmentVariables('User').GetEnumerator() |
        Where-Object { $_.Key -like 'EUREKABANK_*' } |
        ForEach-Object { [Environment]::SetEnvironmentVariable($_.Key, $_.Value, 'Process') }
}

# 1) Base en la nube: túneles y variables EUREKABANK_* (las deja bddnube.ps1 a nivel de usuario).
Import-VariablesEureka
if (-not $env:EUREKABANK_DB_CONNECTION_STRING -or -not (Test-MySqlVivo) -or -not (Test-SqlServerVivo)) {
    Write-Host 'Abriendo los túneles a la base en la nube...'
    & (Join-Path $PSScriptRoot 'bddnube.ps1')
    Import-VariablesEureka
    if (-not (Test-MySqlVivo) -or -not (Test-SqlServerVivo)) { throw 'Los túneles se abrieron pero la base no responde.' }
}
if (-not $env:EUREKABANK_TG21_DB_URL -or -not $env:EUREKABANK_TG22_DB_CONNECTION_STRING) {
    throw 'Faltan las variables EUREKABANK_TG2x_*: ejecuta bddnube.ps1 una vez.'
}

# 2) Servidores Java: compilar los WAR.
if (-not $SinCompilar) {
    foreach ($s in $java) {
        Write-Host "Compilando $($s.Nombre)..."
        & $mvn -o -q -B -DskipTests -f (Join-Path $talleres "$($s.Carpeta)\pom.xml") package
        if ($LASTEXITCODE -ne 0) { throw "Maven no pudo compilar $($s.Nombre)." }
    }
}

# 3) Payara: se reinicia para que herede las variables EUREKABANK_* de esta consola, y se despliegan los WAR
#    (la ruta de cada uno sale de su glassfish-web.xml).
Write-Host 'Reiniciando Payara (domain1)...'
& $asadmin --interactive=false stop-domain domain1 2>$null | Out-Null
& $asadmin --interactive=false start-domain domain1
if ($LASTEXITCODE -ne 0) { throw 'Payara no pudo iniciar domain1.' }
foreach ($s in $java) {
    $war = Join-Path $talleres "$($s.Carpeta)\target\$($s.War).war"
    if (-not (Test-Path $war)) { throw "No existe $war (quita -SinCompilar)." }
    Write-Host "Desplegando $($s.Nombre)..."
    & $asadmin --interactive=false deploy --force=true --name $s.War $war
    if ($LASTEXITCODE -ne 0) { throw "Payara no pudo desplegar $($s.Nombre)." }
}

# 4) Servidores .NET: se detienen los que estén corriendo y se lanzan en segundo plano con su perfil
#    de launchSettings.json (puertos 5080 y 5081). La salida queda en %TEMP%\eurekabank-servidores.
Stop-ServidoresDotnet
New-Item -ItemType Directory -Force $logs | Out-Null
foreach ($s in $dotnet) {
    $log = Join-Path $logs "$($s.Proceso).log"
    Write-Host "Iniciando $($s.Nombre) (log: $log)..."
    Start-Process dotnet -ArgumentList @('run', '--project', "`"$(Join-Path $talleres $s.Proyecto)`"") `
        -WindowStyle Hidden -RedirectStandardOutput $log -RedirectStandardError "$log.err"
}

# 5) Esperar a que los 4 respondan.
$pendientes = [System.Collections.ArrayList]@($java + $dotnet)
$limite = (Get-Date).AddMinutes(3)
while ($pendientes.Count -gt 0 -and (Get-Date) -lt $limite) {
    foreach ($s in @($pendientes)) {
        if (Test-Responde $s.Url) { Write-Host "[OK] $($s.Nombre)  $($s.Url)" -ForegroundColor Green; $pendientes.Remove($s) }
    }
    if ($pendientes.Count -gt 0) { Start-Sleep 3 }
}
foreach ($s in $pendientes) { Write-Host "[NO RESPONDE] $($s.Nombre)  $($s.Url)  (revisa $logs o el log de Payara)" -ForegroundColor Red }
if ($pendientes.Count -gt 0) { exit 1 }
Write-Host 'Listo: los 4 servidores están levantados contra la base en la nube.'
Write-Host 'Si después de un rato fallan con "timeout" al consultar la base, el túnel caducó: vuelve a ejecutar .\bddnube.ps1.'
