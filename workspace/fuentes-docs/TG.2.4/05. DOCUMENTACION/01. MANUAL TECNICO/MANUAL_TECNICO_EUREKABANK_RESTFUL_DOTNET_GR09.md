# Manual técnico de EurekaBank RESTful .NET

TG.2.4 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## Arquitectura

Clientes de consola .NET, escritorio WPF, Android .NET MAUI y web Razor → API REST en ASP.NET Core 10 → SQL Server. El cliente captura datos y presenta resultados. La API autentica, valida la cuenta y coordina las operaciones. El motor conserva los saldos y movimientos.

BanQuito tiene proyectos de crédito y administración propios en el servidor. Los casos de uso siguientes se limitan a la API principal de EurekaBank.

## Preparar la base

En un entorno de pruebas vacío, revise y ejecute los scripts `Crear_BD_SQLServer.sql` y `Cargar_Datos_SQLServer.sql` de `03. BDD` en ese orden. Antes de aplicar un script de creación o migración a una base existente, confirme su alcance. Configure `EUREKABANK_DB_CONNECTION_STRING` desde el entorno y mantenga las credenciales fuera de los archivos versionados.

## Compilar y arrancar

1. Con .NET SDK 10, ejecute `dotnet build "04. SERVIDOR/EurekaBank.Api/EurekaBank.Api.csproj"`.
2. Configure la conexión a SQL Server y ejecute `dotnet run --project "04. SERVIDOR/EurekaBank.Api/EurekaBank.Api.csproj" --urls http://localhost:5081`.
3. Compile el cliente web con `dotnet build "04. CLIWEB/EurekaBank.ClienteWeb.csproj"` y el cliente Android con `dotnet build "04. CLIMOV/EurekaBank.ClienteMovil.csproj"`. Android requiere el workload MAUI para Android y un SDK compatible.
4. Los clientes aceptan `EUREKABANK_REST_DOTNET_URL`. El emulador usa `10.0.2.2` como acceso al servidor del host.

La URL local de referencia es `http://localhost:5081/api/eureka`. Para conectar con AWS, siga la [guía de verificación BDDNUBE](../../../../docs/workflows/eurekabank-rest-bddnube.md). Incluye la configuración del taller, las condiciones de red y la prueba de lectura.

## Operaciones y comprobación

| ID | Operación | Ruta relativa a /api/eureka | Resultado esperado |
|---|---|---|---|
| RF-01 | Autenticar | `POST /login` | El usuario ingresa sus credenciales. Con una sesión válida, el cliente presenta las cuentas asignadas. |
| RF-02 | Consultar cuentas | `GET /cuentas` | El cliente recupera las cuentas asignadas a la sesión y presenta número, moneda y saldo. |
| RF-03 | Consultar movimientos | `GET /movimientos` | El usuario selecciona una cuenta. El cliente solicita sus movimientos y presenta el resultado para esa cuenta. |
| RF-04 | Registrar depósito | `POST /depositos` | El usuario indica un importe positivo para la cuenta seleccionada. El servidor registra el depósito y el cliente muestra el resultado. |
| RF-05 | Registrar retiro | `POST /retiros` | El usuario confirma la cuenta y un importe positivo. Si hay saldo suficiente, el servidor registra el retiro. |
| RF-06 | Transferir | `POST /transferencias` | El usuario elige origen y destino distintos de la misma moneda, indica un importe positivo y confirma. El servidor aplica el débito y el crédito. |
| RF-07 | Cerrar sesión | `POST /logout` | El usuario cierra la sesión. El cliente limpia el estado de autenticación y vuelve al acceso. |

1. Inicie sesión con un usuario de prueba y compruebe que se muestran solo sus cuentas.
2. Seleccione una cuenta y consulte movimientos. Compare el saldo que reporta el cliente con el de la respuesta de cuentas.
3. En una base de pruebas, registre un depósito y un retiro. Pruebe un importe inválido y el caso de saldo insuficiente.
4. Transfiera entre dos cuentas de prueba de la misma moneda. Compruebe ambos saldos y movimientos. Pruebe también un destino incompatible.
5. Cierre la sesión y verifique que las operaciones protegidas requieren autenticarse otra vez.

En Android, «Mis Cuentas» lleva a «Operaciones». Movimientos, depósito, retiro y transferencia se abren en paneles separados, con regreso al menú de la cuenta activa.

## Evidencia y estado

Compilación sin errores ni advertencias de la API EurekaBank, el cliente web y el APK MAUI. La API pasó las pruebas locales de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión. Se comprobaron los saldos de origen y destino. AWS sigue pendiente. El perfil `eureka` devolvió sesión vencida y el túnel previsto para SQL Server en `127.0.0.1:11433` estaba cerrado. Las capturas de entregas anteriores sirven como referencia visual. La demostración de esta versión requiere capturas tomadas de su propia ejecución, con datos de prueba.

## Diagnóstico

- **API inaccesible.** Confirme puerto, contexto, URL y conectividad desde el cliente. En Android, compruebe si se usa emulador o dispositivo físico.
- **Base inaccesible.** Confirme endpoint, red y configuración TLS con una consulta de lectura antes de iniciar operaciones.
- **Saldo desactualizado.** Recargue la lista de cuentas y los movimientos tras confirmar la operación.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Inicio de sesión de EurekaBank REST .NET en Android](../../../../capturas/TG.2.4-verificacion-local/MovilInicioSesion.png)

![Pantalla Mis Cuentas con datos de prueba](../../../../capturas/TG.2.4-verificacion-local/MovilCuentas.png)

![Menú de la cuenta activa en Android](../../../../capturas/TG.2.4-verificacion-local/MovilOperaciones.png)

![Historial de movimientos de la cuenta de prueba](../../../../capturas/TG.2.4-verificacion-local/MovilMovimientos.png)

![Panel para registrar un depósito](../../../../capturas/TG.2.4-verificacion-local/MovilDeposito.png)

![Panel para registrar un retiro](../../../../capturas/TG.2.4-verificacion-local/MovilRetiro.png)

![Panel para transferir a una cuenta de moneda compatible](../../../../capturas/TG.2.4-verificacion-local/MovilTransferencia.png)
