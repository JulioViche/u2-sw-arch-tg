# Especificación de requisitos de EurekaBank RESTful .NET

TG.2.4 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## Propósito y alcance

EurekaBank RESTful .NET permite a un cliente autenticado consultar cuentas y movimientos, depositar, retirar y transferir entre cuentas. El alcance incluye consola .NET, escritorio WPF, Android .NET MAUI y web Razor y persistencia en SQL Server. BDDNUBE es el entorno objetivo del taller.

BanQuito tiene proyectos de crédito y administración propios en el servidor. Los casos de uso siguientes se limitan a la API principal de EurekaBank.

## Actores e interfaces

El cliente bancario opera sobre sus cuentas. El operador técnico configura el servicio, el motor de persistencia y las URL de los clientes. Los clientes se comunican con ASP.NET Core 10 mediante HTTP y JSON. Las operaciones protegidas requieren el token de la sesión como portador.

## Requisitos funcionales

| ID | Operación | Ruta relativa a /api/eureka | Resultado esperado |
|---|---|---|---|
| RF-01 | Autenticar | `POST /login` | El usuario ingresa sus credenciales. Con una sesión válida, el cliente presenta las cuentas asignadas. |
| RF-02 | Consultar cuentas | `GET /cuentas` | El cliente recupera las cuentas asignadas a la sesión y presenta número, moneda y saldo. |
| RF-03 | Consultar movimientos | `GET /movimientos` | El usuario selecciona una cuenta. El cliente solicita sus movimientos y presenta el resultado para esa cuenta. |
| RF-04 | Registrar depósito | `POST /depositos` | El usuario indica un importe positivo para la cuenta seleccionada. El servidor registra el depósito y el cliente muestra el resultado. |
| RF-05 | Registrar retiro | `POST /retiros` | El usuario confirma la cuenta y un importe positivo. Si hay saldo suficiente, el servidor registra el retiro. |
| RF-06 | Transferir | `POST /transferencias` | El usuario elige origen y destino distintos de la misma moneda, indica un importe positivo y confirma. El servidor aplica el débito y el crédito. |
| RF-07 | Cerrar sesión | `POST /logout` | El usuario cierra la sesión. El cliente limpia el estado de autenticación y vuelve al acceso. |

## Reglas y criterios de aceptación

- Cada consulta y operación usa una cuenta autorizada para la sesión.
- La transferencia requiere origen y destino distintos, moneda compatible, saldo suficiente e importe positivo. Si falla una parte, el usuario no debe quedar con un movimiento aislado.
- Las pantallas muestran la cuenta activa y el resultado de cada operación. En Android, «Mis Cuentas» lleva a «Operaciones». Movimientos, depósito, retiro y transferencia se abren en paneles separados, con regreso al menú de la cuenta activa.
- Los secretos de la base se suministran mediante configuración del entorno. Los parámetros y resultados de verificación se documentan con datos de prueba.
- La demostración BDDNUBE requiere comprobar conectividad, iniciar una sesión de prueba y consultar al menos una cuenta desde el servicio desplegado.

## Evidencia

Compilación sin errores ni advertencias de la API EurekaBank, el cliente web y el APK MAUI. La API pasó las pruebas locales de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión. Se comprobaron los saldos de origen y destino. AWS sigue pendiente. El perfil `eureka` devolvió sesión vencida y el túnel previsto para SQL Server en `127.0.0.1:11433` estaba cerrado.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Inicio de sesión de EurekaBank REST .NET en Android](../../../../capturas/TG.2.4-verificacion-local/MovilInicioSesion.png)
