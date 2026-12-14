# Regenera las APK de los clientes móviles (no se versionan: *.apk está en .gitignore):
#   21  TG.2.1 SOAP Java   -> app-soap-debug.apk           Gradle, debug
#   22  TG.2.2 SOAP .NET   -> app-soap-maui-signed.apk     dotnet publish Release, firmada con la clave debug de .NET
#   23  TG.2.3 REST Java   -> app-restful-debug.apk        Gradle, debug
#   24  TG.2.4 REST .NET   -> app-restful-maui-signed.apk  dotnet publish Release, firmada con la clave debug de .NET
# Cada APK queda en talleres\<taller>\04. CLIMOV\APK\.
#
# Uso (desde la raíz del repo: just apks, just apks 21 24, just apks java):
#   .\compilar-apks.ps1                 las 4
#   .\compilar-apks.ps1 21 24           solo TG.2.1 y TG.2.4 (cualquier combinación de 21 22 23 24)
#   .\compilar-apks.ps1 java | dotnet   las 2 Java o las 2 .NET
#
# JAVA_HOME (JDK 21) y ANDROID_HOME (SDK de Android) vienen de .env / .env.local en la raíz del repo.
param([Parameter(ValueFromRemainingArguments)][string[]]$Talleres)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'cargar-env.ps1')

$raiz = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\talleres')).Path

$todos = @(
    @{ Id = '21'; Tipo = 'java';   Carpeta = 'TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36884_GR09';      Apk = 'app-soap-debug.apk' }
    @{ Id = '22'; Tipo = 'dotnet'; Carpeta = 'TG.2.2. PAO202651_SOAP_DOTNET_BDDNUBE_NRC36884_GR09';    Apk = 'app-soap-maui-signed.apk' }
    @{ Id = '23'; Tipo = 'java';   Carpeta = 'TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09';   Apk = 'app-restful-debug.apk' }
    @{ Id = '24'; Tipo = 'dotnet'; Carpeta = 'TG.2.4. PAO202651_RESTFUL_DOTNET_BDDNUBE_NRC36884_GR09'; Apk = 'app-restful-maui-signed.apk' }
)

# Selección: nada o "todos" = las 4; acepta 21, 2.1, tg21, TG.2.1, java, dotnet (separados por espacio o coma).
$pedidos = @($Talleres | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim().ToLower() } | Where-Object { $_ })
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

if ($elegidos | Where-Object Tipo -eq 'java') {
    if (-not (Test-Path "$env:JAVA_HOME\bin\java.exe")) { throw "No hay JDK en JAVA_HOME='$env:JAVA_HOME'. Corrígelo en .env.local." }
    if (-not (Test-Path "$env:ANDROID_HOME\platforms")) { throw "No hay SDK de Android en ANDROID_HOME='$env:ANDROID_HOME'. Corrígelo en .env.local." }
}
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

foreach ($t in $elegidos) {
    $climov = Join-Path $raiz "$($t.Carpeta)\04. CLIMOV"
    Write-Host "`n== $($t.Carpeta) -> $($t.Apk)" -ForegroundColor Cyan
    if ($t.Tipo -eq 'java') {
        & (Join-Path $climov 'gradlew.bat') -p $climov :app:assembleDebug
        if ($LASTEXITCODE -ne 0) { throw "Gradle falló en $($t.Carpeta)." }
        $salida = Join-Path $climov 'app\build\outputs\apk\debug\app-debug.apk'
    } else {
        $csproj = @(Get-ChildItem $climov -Filter *.csproj)
        if ($csproj.Count -ne 1) { throw "Se esperaba un solo .csproj en $climov." }
        & dotnet publish $csproj[0].FullName -f net10.0-android -c Release
        if ($LASTEXITCODE -ne 0) { throw "dotnet publish falló en $($t.Carpeta)." }
        $salida = (Get-ChildItem (Join-Path $climov 'bin\Release\net10.0-android\publish') -Filter *-Signed.apk |
                   Sort-Object LastWriteTime | Select-Object -Last 1).FullName
    }
    $destino = Join-Path $climov "APK\$($t.Apk)"
    New-Item -ItemType Directory -Force (Split-Path $destino) | Out-Null
    Copy-Item $salida $destino -Force
    Write-Host ("APK: {0} ({1:N1} MB)" -f $destino, ((Get-Item $destino).Length / 1MB)) -ForegroundColor Green
}
