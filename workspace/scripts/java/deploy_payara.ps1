$userDir = $env:USERPROFILE

if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $candidates = @(
        "$userDir\.jdks\jbr-21.0.11",
        "$userDir\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.11.10-hotspot",
        "C:\Program Files\Java\jdk-21",
        "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
    )
    foreach ($cand in $candidates) {
        if (Test-Path "$cand\bin\java.exe") {
            $env:JAVA_HOME = $cand
            break
        }
    }
}
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

$asadminCandidates = @(
    "$userDir\Payara_Server\bin\asadmin.bat",
    "$userDir\Payara_Server\glassfish\bin\asadmin.bat",
    "C:\Payara_Server\bin\asadmin.bat"
)
$asadmin = $null
foreach ($cand in $asadminCandidates) {
    if (Test-Path $cand) {
        $asadmin = $cand
        break
    }
}

if (-not $asadmin) {
    throw "No se encontró asadmin.bat de Payara Server en las rutas estándar."
}

$running = Get-NetTCPConnection -LocalPort 4848 -ErrorAction SilentlyContinue
if (-not $running) {
    Write-Host "Iniciando Payara Server (domain1)..."
    & $asadmin start-domain domain1
} else {
    Write-Host "Payara Server (domain1) ya está en ejecución."
}

Write-Host "`nDesplegando TG.1.1 SOAP Java SERVIDOR WAR..."
$warSoap = Resolve-Path "TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. SERVIDOR\target\WS_EurekaBank_SOAP_JAVA_GR09.war"
& $asadmin deploy --force=true --contextroot "WS_EurekaBank_SOAP_JAVA_GR09" $warSoap

Write-Host "`nDesplegando TG.1.1 SOAP Java CLIWEB WAR (/04. CLIWEB)..."
$warWebSoap = Resolve-Path "TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09\04. CLIWEB\target\ClienteWebEurekaBank.war"
& $asadmin deploy --force=true --name "ClienteWebEurekaBank" --contextroot "04. CLIWEB" $warWebSoap

Write-Host "`nDesplegando TG.1.3 RESTful Java SERVIDOR WAR..."
$warRest = Resolve-Path "TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. SERVIDOR\target\eurekabank-rest-java-gr09.war"
if (Test-Path $warRest) {
    & $asadmin deploy --force=true --name "WS_EurekaBank_REST_JAVA" --contextroot "WS_EurekaBank_REST_JAVA" $warRest
}

Write-Host "`nDesplegando TG.1.3 RESTful Java CLIWEB WAR..."
$warWebRest = Resolve-Path "TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09\04. CLIWEB\target\cliente-web-eurekabank-rest.war"
if (Test-Path $warWebRest) {
    & $asadmin deploy --force=true --contextroot "eurekabank-web-java-gr09" $warWebRest
}

$fwdScript = ".\scripts\create_forwarder_war.ps1"
if (Test-Path $fwdScript) {
    & $fwdScript
    $fwdWar = "$env:TEMP\forwarder-clienteweb.war"
    if (Test-Path $fwdWar) {
        Write-Host "`nDesplegando redireccionador transparente para /ClienteWebEurekaBank..."
        & $asadmin deploy --force=true --name "forwarder-clienteweb" --contextroot "ClienteWebEurekaBank" $fwdWar
    }
}

Write-Host "`nListando aplicaciones desplegadas:"
& $asadmin list-applications
