# Carga las variables del proyecto en el proceso del script que lo incluye: primero .env
# (versionado, común al equipo) y luego .env.local (de cada equipo, no versionado), que gana.
# Uso, al principio de un script de esta carpeta:  . (Join-Path $PSScriptRoot 'cargar-env.ps1')
# El formato está explicado al principio de .env.
$raizProyecto = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
foreach ($nombreArchivo in '.env', '.env.local') {
    $archivoEnv = Join-Path $raizProyecto $nombreArchivo
    if (-not (Test-Path $archivoEnv)) { continue }
    foreach ($linea in Get-Content $archivoEnv -Encoding UTF8) {
        if ($linea -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') { continue }   # vacías y comentarios
        $valor = [Environment]::ExpandEnvironmentVariables(($Matches[2] -replace '^"(.*)"$', '$1'))
        [Environment]::SetEnvironmentVariable($Matches[1], $valor, 'Process')
    }
}
