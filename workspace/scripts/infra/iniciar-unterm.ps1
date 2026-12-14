$ErrorActionPreference = 'Stop'

$cli = Get-Command unterm-cli.exe -ErrorAction Stop
$core = Get-Command unterm-core.exe -ErrorAction Stop

& $cli.Source server health 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) {
    Write-Host 'Unterm ya esta disponible.'
    exit 0
}

Start-Process -FilePath $core.Source -ArgumentList '--headless' -WindowStyle Hidden
for ($attempt = 0; $attempt -lt 10; $attempt++) {
    Start-Sleep -Seconds 1
    & $cli.Source server health 2>$null | Out-Null
    if ($LASTEXITCODE -eq 0) {
        Write-Host 'Servidor Unterm disponible en segundo plano.'
        exit 0
    }
}

Write-Error 'Unterm no respondio. Compruebe la instalacion y ejecute unterm-cli server health.'
exit 1
