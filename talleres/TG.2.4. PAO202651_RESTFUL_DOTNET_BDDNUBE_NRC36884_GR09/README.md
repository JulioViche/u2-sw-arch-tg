# TG2.4 · EurekaBank .NET REST Nube

El servidor REST usa SQL Server. `04. CLICON`, `04. CLIESC` y `04. CLIWEB` son clientes; el móvil MAUI está en `../eureka-mahup-movil-dotnet-rest`. La consola y la web incluyen una conversión informativa con tasas de Frankfurter; la consulta no registra movimientos ni altera saldos.

Configura `EUREKABANK_REST_DOTNET_URL` en el entorno del proceso cliente para indicar la dirección base REST. Si se omite, `HOTSPOT_SERVER_IP` selecciona el servidor de la red y, sin esa variable, se usa `localhost`. La configuración de cliente ya no incorpora un archivo `.env` al ejecutable.

El servidor acepta la cadena de conexión privada en `EUREKABANK_DB_CONNECTION_STRING`. El modo AWS de `iniciar.ps1` requiere un túnel SQL Server y TLS validado: antes de usarlo hay que comprobar el destino real y el nombre del certificado. El servidor adicional BanQuito tiene configuración de base propia y debe revisarse por separado si se utiliza.
