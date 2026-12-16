# Levanta los servidores de la Unidad 2 contra la base en la nube (todos o los que elijas):
#   21  TG.2.1 SOAP Java   -> NetBeans + Payara  http://localhost:8080/eurekabank-soap-java-servidor/WSEureka
#   22  TG.2.2 SOAP .NET   -> Visual Studio      http://localhost:5080/WSEureka
#   23  TG.2.3 REST Java   -> NetBeans + Payara  http://localhost:8080/eurekabank-rest-java-servidor/api/eureka
#   24  TG.2.4 REST .NET   -> Visual Studio      http://localhost:5081/api/eureka
#
# Uso (desde la raíz del repo es más corto con just: just up, just up 21 24, just down, just estado):
#   .\levantar-servidores.ps1                 los 4
#   .\levantar-servidores.ps1 21 24           solo TG.2.1 y TG.2.4 (cualquier combinación de 21 22 23 24)
#   .\levantar-servidores.ps1 java | dotnet   los 2 Java o los 2 .NET
#   -SinIde        sin abrir NetBeans ni Visual Studio: .NET en segundo plano (logs en %TEMP%\eurekabank-servidores)
#   -SinCompilar   usa los WAR ya generados en target\
#   -Reiniciar     reinicia también los que ya están levantados (por defecto se dejan como están)
#   -Estado        solo informa: EC2, túneles y servidores (no cambia nada)
#   -Detener       detiene los elegidos (.NET) y repliega sus WAR (Payara sigue encendido)
#
# Antes de levantar nada comprueba la base: si los túneles responden, la EC2 está encendida; si no,
# ejecuta bddnube.ps1, que enciende la EC2 y abre los túneles.
param([Parameter(ValueFromRemainingArguments)][string[]]$Servidores, [switch]$SinIde, [switch]$SinCompilar,
      [switch]$Estado, [switch]$Detener, [switch]$Reiniciar)
$ErrorActionPreference = 'Stop'

$raiz     = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$talleres = Join-Path $raiz 'talleres'
$tools    = 'C:\Users\GABI\Documents\ESPE VIII SII2026\tools'
$jdk      = Join-Path $tools 'mise\installs\java\temurin-21.0.13.1+2.0.LTS'
$mvn      = 'C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd'
$netbeans = 'C:\Program Files\Apache NetBeans\bin\netbeans64.exe'
$devenv   = 'C:\Program Files\Microsoft Visual Studio\18\Community\Common7\IDE\devenv.exe'
$asadmin  = Join-Path $env:USERPROFILE 'Payara_Server\bin\asadmin.bat'
$logs     = Join-Path $env:TEMP 'eurekabank-servidores'

$todos = @(
    @{ Id = '21'; Tipo = 'java'; Nombre = 'TG.2.1 SOAP Java'; Carpeta = 'TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36884_GR09\04. SERVIDOR'
       War = 'WS_EurekaBank_SOAP_JAVA_GR09'; Ruta = '/eurekabank-soap-java-servidor'
       Url = 'http://localhost:8080/eurekabank-soap-java-servidor/WSEureka?wsdl' },
    @{ Id = '22'; Tipo = 'dotnet'; Nombre = 'TG.2.2 SOAP .NET'; Proceso = 'EurekaBank.SoapServer'; Taller = 'TG.2.2.'
       Proyecto = 'TG.2.2. PAO202651_SOAP_DOTNET_BDDNUBE_NRC36884_GR09\04. SERVIDOR\EurekaBank.SoapServer.csproj'
       Solucion = 'TG.2.2. PAO202651_SOAP_DOTNET_BDDNUBE_NRC36884_GR09\04. SERVIDOR\EurekaBank.SoapServer.sln'
       Url = 'http://localhost:5080/WSEureka?wsdl' },
    @{ Id = '23'; Tipo = 'java'; Nombre = 'TG.2.3 REST Java'; Carpeta = 'TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09\04. SERVIDOR'
       War = 'eurekabank-rest-java-gr09'; Ruta = '/eurekabank-rest-java-servidor'
       Url = 'http://localhost:8080/eurekabank-rest-java-servidor/' },  # portada pública: api/eureka/* pide sesión (401)
    @{ Id = '24'; Tipo = 'dotnet'; Nombre = 'TG.2.4 REST .NET'; Proceso = 'EurekaBank.Api'; Taller = 'TG.2.4.'
       Proyecto = 'TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09\04. SERVIDOR\EurekaBank.Api\EurekaBank.Api.csproj'
       Solucion = 'TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09\04. SERVIDOR\EurekaBank.Api.sln'
       Url = 'http://localhost:5081/' }  # portada pública: api/eureka/* pide sesión (401)
)

# Selección: nada o "todos" = los 4; acepta 21, 2.1, tg21, TG.2.1, java, dotnet (separados por espacio o coma).
$pedidos = @($Servidores | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim().ToLower() } | Where-Object { $_ })
$elegidos = if (-not $pedidos -or $pedidos -contains 'todos') { $todos } else {
    foreach ($p in $pedidos) {
        $id = ($p -replace '^tg', '' -replace '[^0-9]', '')
        $s = if ($p -in 'java', 'dotnet', 'net', '.net') { $todos | Where-Object Tipo -eq ($p -replace '^\.?net$', 'dotnet') }
             elseif ($id.Length -eq 2) { $todos | Where-Object Id -eq $id }
        if (-not $s) { throw "No reconozco '$p'. Usa 21 22 23 24, java, dotnet o todos." }
        $s
    }
}
$elegidos = @($todos | Where-Object { $elegidos.Id -contains $_.Id })   # sin repetidos y en orden
$java   = @($elegidos | Where-Object Tipo -eq 'java')
$dotnet = @($elegidos | Where-Object Tipo -eq 'dotnet')

# Responde = la aplicación está en esa ruta: 2xx, o 401/405 (las rutas piden sesión o POST).
# Un 404 (aplicación no desplegada en esa ruta) o un 5xx no cuentan.
# Se consulta 127.0.0.1: "localhost" prueba antes IPv6 (::1) y Kestrel solo escucha en IPv4, lo que suma ~2 s
# por petición y, con Visual Studio ocupado, hacía creer caído a un servidor que estaba arriba.
function Test-Responde([string]$url) {
    try { Invoke-WebRequest ($url -replace '//localhost:', '//127.0.0.1:') -UseBasicParsing -TimeoutSec 10 | Out-Null; return $true }
    catch {
        if ($null -eq $_.Exception.Response) { return $false }
        $codigo = [int]$_.Exception.Response.StatusCode
        return $codigo -ne 404 -and $codigo -lt 500
    }
}
# Nombre con que NetBeans despliega el proyecto (<name> del pom.xml con '_' en lugar de espacios). El script usa
# el mismo para que NetBeans y el script reemplacen la misma aplicación en lugar de crear dos en la misma ruta.
function Get-NombreNetBeans($s) {
    $pom = [xml](Get-Content (Join-Path $talleres "$($s.Carpeta)\pom.xml") -Raw)
    return ($pom.project.name -replace ' ', '_')
}
# Aplicaciones de Payara desplegadas en una ruta (lee domain.xml: es inmediato, asadmin tarda segundos por consulta).
function Get-AppsEnRuta([string]$ruta) {
    $dominio = Join-Path (Split-Path (Split-Path $asadmin)) 'glassfish\domains\domain1\config\domain.xml'
    ([xml](Get-Content $dominio -Raw)).domain.applications.application |
        Where-Object { $_.'context-root' -eq $ruta } | ForEach-Object name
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
    if (-not $env:EUREKABANK_DB_CONNECTION_STRING) { return $false }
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
function Get-EstadoEc2 {
    # El ID de la instancia vive solo en bddnube.ps1.
    $id = [regex]::Match((Get-Content (Join-Path $PSScriptRoot 'bddnube.ps1') -Raw), "\`$instancia = '([^']+)'").Groups[1].Value
    $e = & aws --profile eureka --region us-east-2 ec2 describe-instances --instance-ids $id `
        --query 'Reservations[0].Instances[0].State.Name' --output text 2>$null
    if ($LASTEXITCODE -ne 0) { return 'desconocido (sin sesión AWS)' } else { return $e }
}
function Write-Linea([bool]$ok, [string]$texto) {
    if ($ok) { Write-Host "  [OK] $texto" -ForegroundColor Green } else { Write-Host "  [--] $texto" -ForegroundColor Yellow }
}
function Stop-ServidoresDotnet($lista) {
    foreach ($s in $lista) {
        # Solo los procesos de este repositorio (también por la unión C:\u2).
        Get-CimInstance Win32_Process -Filter "Name = '$($s.Proceso).exe'" |
            Where-Object { $_.ExecutablePath -like "*$($s.Taller)*" } |
            ForEach-Object { Stop-Process -Id $_.ProcessId -Force; Write-Host "Detenido $($s.Nombre) (PID $($_.ProcessId))" }
    }
}

Import-VariablesEureka

if ($Estado) {
    $mysql = Test-MySqlVivo; $sql = Test-SqlServerVivo
    Write-Host 'Base en la nube'
    if ($mysql -or $sql) { Write-Linea $true 'EC2 encendida (los túneles llegan a ella)' } else { Write-Linea $false "EC2: $(Get-EstadoEc2)" }
    Write-Linea $mysql 'Túnel MySQL      127.0.0.1:13306 (TG.2.1 y TG.2.3)'
    Write-Linea $sql   'Túnel SQL Server 127.0.0.1:11433 (TG.2.2 y TG.2.4)'
    Write-Host 'Servidores'
    foreach ($s in $todos) { Write-Linea (Test-Responde $s.Url) "$($s.Id)  $($s.Nombre)  $($s.Url)" }
    return
}

if ($Detener) {
    Stop-ServidoresDotnet $dotnet
    foreach ($s in $java) {
        foreach ($app in Get-AppsEnRuta $s.Ruta) { & $asadmin --interactive=false undeploy $app 2>$null | Out-Null }
        Write-Host "Replegado $($s.Nombre)"
    }
    return
}

# Los que ya responden se dejan arriba (salvo -Reiniciar) y solo se levantan los demás.
if (-not $Reiniciar) {
    $arriba = @($elegidos | Where-Object { Test-Responde $_.Url })
    foreach ($s in $arriba) { Write-Linea $true "$($s.Nombre) ya está levantado: se deja como está" }
    $elegidos = @($elegidos | Where-Object { $arriba.Id -notcontains $_.Id })
    if (-not $elegidos) { Write-Host 'Nada que levantar: todos los elegidos ya responden (usa -Reiniciar para forzar).'; return }
    $java   = @($elegidos | Where-Object Tipo -eq 'java')
    $dotnet = @($elegidos | Where-Object Tipo -eq 'dotnet')
}

$requeridos = @($asadmin, $devenv, $netbeans) + $(if ($java) { $jdk, $mvn })
foreach ($ruta in $requeridos) { if (-not (Test-Path $ruta)) { throw "No existe: $ruta" } }
$env:JAVA_HOME = $jdk
$env:AS_JAVA   = $jdk   # JDK con el que arranca Payara
$env:PATH      = "$jdk\bin;$env:PATH"
Write-Host "Servidores: $(($elegidos | ForEach-Object Nombre) -join ', ')"

# 1) Base en la nube: EC2 encendida y túneles abiertos; si falta algo, bddnube.ps1 lo arregla.
$necesitaMySql = [bool]$java; $necesitaSql = [bool]$dotnet
$basesOk = { (-not $necesitaMySql -or (Test-MySqlVivo)) -and (-not $necesitaSql -or (Test-SqlServerVivo)) }
if (& $basesOk) {
    Write-Linea $true 'EC2 encendida y túneles abiertos'
} else {
    Write-Linea $false 'Túneles cerrados o caducados: encendiendo la EC2 y abriendo los túneles (bddnube.ps1)...'
    & (Join-Path $PSScriptRoot 'bddnube.ps1')
    Import-VariablesEureka
    if (-not (& $basesOk)) { throw 'Los túneles se abrieron pero la base no responde.' }
    Write-Linea $true 'EC2 encendida y túneles abiertos'
}
if (-not $env:EUREKABANK_TG21_DB_URL -or -not $env:EUREKABANK_TG22_DB_CONNECTION_STRING) {
    throw 'Faltan las variables EUREKABANK_TG2x_*: ejecuta bddnube.ps1 una vez.'
}

# 2) Java: compilar, abrir en NetBeans y desplegar en su Payara.
if ($java) {
    if (-not $SinCompilar) {
        foreach ($s in $java) {
            Write-Host "Compilando $($s.Nombre)..."
            & $mvn -o -q -B -DskipTests -f (Join-Path $talleres "$($s.Carpeta)\pom.xml") package
            if ($LASTEXITCODE -ne 0) { throw "Maven no pudo compilar $($s.Nombre)." }
        }
    }
    if (-not $SinIde) {
        # NetBeans tiene una sola instancia: --open añade los proyectos a la ventana abierta (o la abre).
        $proyectos = $java | ForEach-Object { "`"$(Join-Path $talleres $_.Carpeta)`"" }
        Start-Process $netbeans -ArgumentList (@('--open') + $proyectos)
        Write-Host 'Proyectos abiertos en NetBeans (pestaña Servicios > Servers > Payara para verlos desplegados).'
    }
    # Payara (el mismo que usa NetBeans) hereda las variables EUREKABANK_* de esta consola al arrancar. Si ya está
    # encendido se deja así, para no tumbar el otro servidor Java; -Reiniciar lo reinicia.
    $payaraArriba = (& $asadmin --interactive=false list-domains 2>$null) -match 'domain1 running'
    $recienArrancado = $Reiniciar -or -not $payaraArriba
    if ($recienArrancado) {
        Write-Host $(if ($payaraArriba) { 'Reiniciando Payara (domain1)...' } else { 'Iniciando Payara (domain1)...' })
        if ($payaraArriba) { & $asadmin --interactive=false stop-domain domain1 2>$null | Out-Null }
        & $asadmin --interactive=false start-domain domain1
        if ($LASTEXITCODE -ne 0) { throw 'Payara no pudo iniciar domain1.' }
    } else { Write-Host 'Payara ya está encendido.' }
    foreach ($s in $java) {
        $war = Join-Path $talleres "$($s.Carpeta)\target\$($s.War).war"
        if (-not (Test-Path $war)) { throw "No existe $war (quita -SinCompilar)." }
        # start-domain vuelve antes de que Payara cargue sus aplicaciones: desplegar la misma a la vez la registra dos
        # veces en la ruta (404 en ambas) y deja sus JAR bloqueados, con lo que el siguiente deploy tarda minutos.
        if ($recienArrancado -and (Get-AppsEnRuta $s.Ruta)) {
            Write-Host "Esperando a que Payara termine de cargar la versión anterior de $($s.Nombre)..."
            $hasta = (Get-Date).AddMinutes(3)
            while (-not (Test-Responde $s.Url) -and (Get-Date) -lt $hasta) { Start-Sleep 3 }
        }
        $nombre = Get-NombreNetBeans $s
        # Dos aplicaciones en la misma ruta se pisan (404 o la versión vieja): se deja solo la de este proyecto.
        foreach ($otra in Get-AppsEnRuta $s.Ruta | Where-Object { $_ -ne $nombre }) {
            Write-Host "Retirando $otra (ocupaba $($s.Ruta))..."
            & $asadmin --interactive=false undeploy $otra | Out-Null
        }
        Write-Host "Desplegando $($s.Nombre) como $nombre..."
        & $asadmin --interactive=false deploy --force=true --name $nombre $war
        if ($LASTEXITCODE -ne 0) { throw "Payara no pudo desplegar $($s.Nombre)." }
    }
}

# 3) .NET: se detienen los que estén corriendo y se arrancan en Visual Studio (devenv /run compila y ejecuta
#    el proyecto de inicio con su perfil de launchSettings.json) o, con -SinIde, en segundo plano.
if ($dotnet) {
    Stop-ServidoresDotnet $dotnet
    New-Item -ItemType Directory -Force $logs | Out-Null
    foreach ($s in $dotnet) {
        if ($SinIde) {
            $log = Join-Path $logs "$($s.Proceso).log"
            Write-Host "Iniciando $($s.Nombre) en segundo plano (log: $log)..."
            Start-Process dotnet -ArgumentList @('run', '--project', "`"$(Join-Path $talleres $s.Proyecto)`"") `
                -WindowStyle Hidden -RedirectStandardOutput $log -RedirectStandardError "$log.err"
        } else {
            Write-Host "Abriendo $($s.Nombre) en Visual Studio y ejecutándolo..."
            Start-Process $devenv -ArgumentList @("`"$(Join-Path $talleres $s.Solucion)`"", '/run')
        }
    }
}

# 4) Esperar a que respondan los elegidos (Visual Studio tarda más la primera vez: compila y carga la solución).
$pendientes = [System.Collections.ArrayList]@($elegidos)
$limite = (Get-Date).AddMinutes($(if ($SinIde) { 3 } else { 6 }))
while ($pendientes.Count -gt 0 -and (Get-Date) -lt $limite) {
    foreach ($s in @($pendientes)) {
        if (Test-Responde $s.Url) { Write-Linea $true "$($s.Nombre)  $($s.Url)"; $pendientes.Remove($s) }
    }
    if ($pendientes.Count -gt 0) { Start-Sleep 3 }
}
foreach ($s in $pendientes) { Write-Host "  [NO RESPONDE] $($s.Nombre)  $($s.Url)  (revisa Visual Studio, $logs o el log de Payara)" -ForegroundColor Red }
if ($pendientes.Count -gt 0) { exit 1 }
Write-Host "Listo: $($elegidos.Count) servidor(es) levantado(s) contra la base en la nube."
Write-Host 'Si luego fallan con "timeout" al consultar la base, el túnel caducó: just db (o .\bddnube.ps1).'
