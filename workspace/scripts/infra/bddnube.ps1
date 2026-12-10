# bddnube.ps1
# Conecta los servidores locales de TG.2.1-TG.2.4 a las bases en AWS (BDDNUBE).
#   .\bddnube.ps1            Enciende la EC2 de la base, abre los túneles y configura las variables.
#   .\bddnube.ps1 -Detener   Cierra solo tus túneles (la EC2 sigue encendida para tu compañero).
#   .\bddnube.ps1 -ApagarEc2 Cierra tus túneles y apaga la EC2 (solo el dueño de la cuenta; deja de cobrar cómputo).
# Perfil AWS 'eureka': el dueño usa 'aws login'; el compañero, la clave de acceso que le pasó el dueño
# (ver workspace/docs/acceso-companero-bddnube.md).
# Túneles (Session Manager, sin puertos abiertos en AWS):
#   MySQL      127.0.0.1:13306 -> eurekabank_tg21 (TG.2.1 SOAP Java), eurekabank_tg23 (TG.2.3 REST Java)
#   SQL Server 127.0.0.1:11433 -> EurekaBankTG22  (TG.2.2 SOAP .NET), EurekaBankTG24  (TG.2.4 REST .NET)
# Cada taller tiene su propia base y su propia variable (EUREKABANK_TG2x_DB_URL / _CONNECTION_STRING);
# los clientes de un taller comparten la base de su servidor.
# Las credenciales se leen de Secrets Manager (eurekabank/local/tg2-db); no se guardan en el repo.
param([switch]$Detener, [switch]$ApagarEc2)

$ErrorActionPreference = 'Stop'
$perfil = 'eureka'; $region = 'us-east-2'
$instancia = 'i-0d26787f0d039e2b7'   # eurekabank-java-restful-nube-db-primary
$estadoTuneles = Join-Path $env:TEMP 'eurekabank-bddnube-tuneles.json'
$variables = 'EUREKABANK_DB_URL', 'EUREKABANK_DB_USER', 'EUREKABANK_DB_PASSWORD', 'EUREKABANK_DB_CONNECTION_STRING',
    'EUREKABANK_TG21_DB_URL', 'EUREKABANK_TG23_DB_URL', 'EUREKABANK_TG22_DB_CONNECTION_STRING', 'EUREKABANK_TG24_DB_CONNECTION_STRING'

$plugin = 'C:\Program Files\Amazon\SessionManagerPlugin\bin'
if (-not (Test-Path "$plugin\session-manager-plugin.exe")) { throw 'Instala el plugin: winget install Amazon.SessionManagerPlugin' }
if ($env:PATH -notlike "*$plugin*") { $env:PATH += ";$plugin" }

function Invoke-Aws { & aws --profile $perfil --region $region @args; if ($LASTEXITCODE -ne 0) { throw "Falló: aws $args" } }

function Stop-Tuneles {
    if (Test-Path $estadoTuneles) {
        # /T cierra también el session-manager-plugin hijo, que es quien ocupa el puerto local.
        foreach ($id in (Get-Content $estadoTuneles | ConvertFrom-Json)) { cmd /c "taskkill /PID $id /T /F >nul 2>&1" }  # via cmd: en PowerShell 5.1 el stderr de taskkill aborta con Stop
        Remove-Item $estadoTuneles
    }
    Get-NetTCPConnection -LocalPort 13306, 11433 -State Listen -ErrorAction SilentlyContinue |
        Where-Object { (Get-Process -Id $_.OwningProcess).Name -eq 'session-manager-plugin' } |
        ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
}

if ($Detener -or $ApagarEc2) {
    Stop-Tuneles
    if (-not $ApagarEc2) { Write-Host 'Túneles cerrados. La EC2 sigue encendida.'; return }
    Invoke-Aws ec2 stop-instances --instance-ids $instancia --output text | Out-Null
    Write-Host 'Túneles cerrados y EC2 de base de datos apagándose.'
    return
}

& aws sts get-caller-identity --profile $perfil *> $null
if ($LASTEXITCODE -ne 0) {
    # Sesión vencida del dueño: abre el inicio de sesión en el navegador y reintenta una vez.
    & aws login --profile $perfil
    & aws sts get-caller-identity --profile $perfil *> $null
}
if ($LASTEXITCODE -ne 0) {
    throw "El perfil '$perfil' no tiene credenciales válidas. Dueño: aws login --profile $perfil. Compañero: aws configure --profile $perfil con la clave recibida."
}

Write-Host 'Encendiendo la EC2 de la base de datos...'
Invoke-Aws ec2 start-instances --instance-ids $instancia --output text | Out-Null
Invoke-Aws ec2 wait instance-running --instance-ids $instancia
for ($i = 0; $i -lt 30; $i++) {
    $ping = & aws --profile $perfil --region $region ssm describe-instance-information `
        --filters "Key=InstanceIds,Values=$instancia" --query 'InstanceInformationList[0].PingStatus' --output text
    if ($ping -eq 'Online') { break }
    Start-Sleep 10
}
if ($ping -ne 'Online') { throw 'La EC2 no respondió a Session Manager.' }

Stop-Tuneles
# MySQL de la EC2 solo escucha en su IP privada; SQL Server escucha en todas las interfaces.
$pids = foreach ($t in @(@{ Remoto = 3306; Local = 13306; Host = '172.31.6.224' }, @{ Remoto = 1433; Local = 11433; Host = 'localhost' })) {
    $argumentos = "ssm start-session --profile $perfil --region $region --target $instancia " +
        "--document-name AWS-StartPortForwardingSessionToRemoteHost " +
        "--parameters host=$($t.Host),portNumber=$($t.Remoto),localPortNumber=$($t.Local)"
    (Start-Process aws -ArgumentList $argumentos -WindowStyle Hidden -PassThru).Id
}
ConvertTo-Json @($pids) | Set-Content $estadoTuneles

foreach ($puerto in 13306, 11433) {
    $listo = $false
    for ($i = 0; $i -lt 30 -and -not $listo; $i++) {
        $listo = Test-NetConnection 127.0.0.1 -Port $puerto -InformationLevel Quiet -WarningAction SilentlyContinue
        if (-not $listo) { Start-Sleep 2 }
    }
    if (-not $listo) { throw "El túnel del puerto $puerto no abrió." }
}

$s = Invoke-Aws secretsmanager get-secret-value --secret-id eurekabank/local/tg2-db --query SecretString --output text | ConvertFrom-Json
$valores = @{
    EUREKABANK_DB_URL               = 'jdbc:mysql://127.0.0.1:13306/eurekabank_gr09?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    EUREKABANK_DB_USER              = $s.mysqlUser
    EUREKABANK_DB_PASSWORD          = $s.mysqlPassword
    # El certificado de SQL Server es autofirmado; el tráfico ya viaja cifrado por el túnel de Session Manager.
    EUREKABANK_DB_CONNECTION_STRING = "Server=127.0.0.1,11433;Database=EurekaBankGR09;User Id=$($s.sqlUser);Password=$($s.sqlPassword);Encrypt=True;TrustServerCertificate=True"
    EUREKABANK_TG21_DB_URL                = 'jdbc:mysql://127.0.0.1:13306/eurekabank_tg21?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    EUREKABANK_TG23_DB_URL                = 'jdbc:mysql://127.0.0.1:13306/eurekabank_tg23?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    EUREKABANK_TG22_DB_CONNECTION_STRING = "Server=127.0.0.1,11433;Database=EurekaBankTG22;User Id=$($s.sqlUser);Password=$($s.sqlPassword);Encrypt=True;TrustServerCertificate=True"
    EUREKABANK_TG24_DB_CONNECTION_STRING = "Server=127.0.0.1,11433;Database=EurekaBankTG24;User Id=$($s.sqlUser);Password=$($s.sqlPassword);Encrypt=True;TrustServerCertificate=True"
}
# Variables de usuario: las heredan NetBeans/Payara, Visual Studio y dotnet run (reinícialos tras el primer uso).
foreach ($n in $variables) {
    [Environment]::SetEnvironmentVariable($n, $valores[$n], 'User')
    [Environment]::SetEnvironmentVariable($n, $valores[$n], 'Process')
}

Write-Host 'Listo: túneles abiertos (MySQL 13306, SQL Server 11433) y variables EUREKABANK_TG21/22/23/24_* configuradas.'
Write-Host 'Arranca los servidores; los celulares entran por el hotspot 192.168.137.1.'
Write-Host 'Al terminar: .\bddnube.ps1 -Detener (el dueño, para apagar la EC2: .\bddnube.ps1 -ApagarEc2)'
