@echo off
chcp 65001 > nul
echo ========================================================
echo   CONFIGURANDO FIREWALL DE WINDOWS PARA EUREKABANK
echo ========================================================
echo.

:: 1. Eliminar reglas que bloquean EurekaBank
echo [1/4] Eliminando reglas de bloqueo...
netsh advfirewall firewall delete rule name="EurekaBank.SoapServer" >nul 2>&1
netsh advfirewall firewall delete rule name="EurekaBank.SoapServer.exe" >nul 2>&1

:: 2. Permitir puertos SOAP (.NET) y REST (.NET)
echo [2/4] Permitiendo puertos TCP 5080, 5083, 5081 y 8080...
netsh advfirewall firewall add rule name="EurekaBank SOAP (5080-5083)" dir=in action=allow protocol=TCP localport=5080,5083 profile=any >nul 2>&1
netsh advfirewall firewall add rule name="EurekaBank REST (5081)" dir=in action=allow protocol=TCP localport=5081 profile=any >nul 2>&1
netsh advfirewall firewall add rule name="EurekaBank Payara (8080)" dir=in action=allow protocol=TCP localport=8080 profile=any >nul 2>&1

:: 3. Permitir binario dotnet.exe
echo [3/4] Permitiendo runtime .NET (dotnet.exe)...
netsh advfirewall firewall add rule name="DotNet Core Runtime" dir=in action=allow program="C:\Program Files\dotnet\dotnet.exe" profile=any >nul 2>&1

:: 4. Cambiar red Wi-Fi a Privada
echo [4/4] Configurando red Wi-Fi como red Privada...
powershell -NoProfile -Command "Set-NetConnectionProfile -InterfaceAlias 'Wi-Fi 2' -NetworkCategory Private -ErrorAction SilentlyContinue; Set-NetConnectionProfile -NetworkCategory Private -ErrorAction SilentlyContinue" >nul 2>&1

echo.
echo ========================================================
echo   FIREWALL DESBLOQUEADO CON EXITO
echo ========================================================
echo.
timeout /t 3 > nul

