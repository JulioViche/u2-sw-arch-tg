param([Parameter(Position=0)] [ValidateSet('local','aws')] [string]$Modo = 'local')
$ErrorActionPreference = 'Stop'
if ($Modo -eq 'aws') {
    $configuracion = $env:EUREKABANK_DB_CONNECTION_STRING
    if (!$configuracion) { throw 'Define EUREKABANK_DB_CONNECTION_STRING con la configuración privada.' }
    $cs = [System.Data.Common.DbConnectionStringBuilder]::new()
    $cs.ConnectionString = $configuracion
    if ($cs['Server'] -notmatch '^(?:tcp:)?(?:localhost|127\.0\.0\.1),11433$' -or
        $cs['Database'] -cne 'dotnet_restful_nube' -or
        $cs['Encrypt'] -notin @('True','Mandatory','Strict') -or
        $cs['TrustServerCertificate'] -ne 'False' -or !$cs['User ID'] -or $cs['User ID'] -eq 'sa' -or !$cs['Password']) {
        throw 'AWS requiere el túnel 11433, la base dotnet_restful_nube, TLS validado y un usuario de aplicación.'
    }
    if (!(Test-NetConnection 127.0.0.1 -Port 11433 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
        throw 'Abre el túnel SQL Server de Session Manager antes de iniciar.'
    }
}
dotnet run --project (Join-Path $PSScriptRoot '04. SERVIDOR/EurekaBank.Api/EurekaBank.Api.csproj')
exit $LASTEXITCODE
