# Verificación de EurekaBank REST en AWS

Esta guía cubre los talleres TG.2.3 REST Java con MySQL y TG.2.4 REST .NET con SQL Server. Los resultados del 5 de diciembre de 2026 corresponden a la copia local del repositorio.

## Estado de la verificación

| Taller | Prueba local | Comprobación de AWS | Evidencia |
|---|---|---|---|
| TG.2.3 REST Java | Payara y MySQL. Inicio de sesión, cuentas, movimientos, depósito, retiro, transferencia y cierre de sesión verificados. La web conservó la cuenta seleccionada al recargar. | El nombre del servidor MySQL RDS resolvió por DNS. La conexión al puerto agotó el tiempo de espera y JDBC devolvió `SQLState 08S01`. Falta establecer una conexión y completar una consulta. | [Capturas de Android](../../capturas/TG.2.3-verificacion-local/) · [Fuentes TG.2.3](../../fuentes-docs/TG.2.3/) |
| TG.2.4 REST .NET | SQL Server local. Inicio de sesión, cuentas, movimientos, depósito, retiro, transferencia y cierre de sesión verificados. Se revisaron ambos saldos tras la transferencia y se abrieron en Android los cuatro paneles de operación. | El perfil `eureka` devolvió sesión vencida y el túnel de SQL Server del flujo documentado en la carpeta de despliegue estaba cerrado en `127.0.0.1:11433`. Falta verificar el destino y ejecutar la consulta. | [Capturas de Android](../../capturas/TG.2.4-verificacion-local/) · [Fuentes TG.2.4](../../fuentes-docs/TG.2.4/) |

## Comprobar el perfil y el destino

1. Renueve la sesión del perfil de despliegue con `aws login --profile eureka` y complete el acceso en el navegador. Compruebe la identidad desde PowerShell.

   ```powershell
   aws sts get-caller-identity --profile eureka
   aws configure get region --profile eureka
   ```

2. En la cuenta y región del despliegue, confirme la instancia, el motor y el nombre de la base asignada al taller. El nombre del entorno local puede diferir del esquema de AWS.
3. Para **TG.2.3**, utilice la ruta de red autorizada hacia el MySQL de RDS. Configure `EUREKABANK_DB_URL`, `EUREKABANK_DB_USER` y `EUREKABANK_DB_PASSWORD` en el proceso de Payara. Use el nombre del servidor y el almacén de confianza del despliegue para validar el certificado.
4. Para **TG.2.4**, abra el túnel de Session Manager hacia el SQL Server confirmado y verifique el puerto local que usa la configuración del despliegue. Para el flujo documentado de la Unidad 2, la comprobación es:

   ```powershell
   Test-NetConnection 127.0.0.1 -Port 11433 -InformationLevel Quiet
   ```

   Configure `EUREKABANK_DB_CONNECTION_STRING` en el proceso de la API .NET con el nombre de base confirmado y la validación TLS de ese destino. Que el puerto local responda solo confirma que hay un proceso escuchando.

## Ejecutar la prueba de lectura

1. Con la configuración privada del taller, ejecute la siguiente consulta desde un cliente JDBC o SQL Server. Registre el motor, el nombre de la base confirmado y si la consulta devuelve el valor esperado.

   ```sql
   SELECT 1 AS conexion_ok;
   ```

2. Apunte el servidor del taller a esa misma base. Con una cuenta de prueba asignada, use `POST /api/eureka/login` y compruebe `GET /api/eureka/cuentas` y `GET /api/eureka/movimientos?cuenta=<cuenta>` con su token de sesión. Registre el código HTTP y el resultado funcional. Cierre la sesión con `POST /api/eureka/logout`.
3. Para la evidencia de BDDNUBE, capture el resultado de la consulta y una pantalla de la aplicación conectada al entorno confirmado. Excluya contraseñas, tokens y datos personales. Use las bases locales para repetir pruebas de depósitos, retiros y transferencias de ejemplo.

La sesión del CLI, la conexión a la base y la consulta desde la API son comprobaciones independientes. Registre cada resultado con su fecha.
