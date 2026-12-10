# Especificación de requisitos de EurekaBank RESTful Java

TG.2.3 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## Propósito y alcance

EurekaBank RESTful Java permite a un cliente autenticado consultar cuentas y movimientos, depositar, retirar y transferir entre cuentas. El alcance incluye consola Java, escritorio Swing, Android nativo y web JSP y persistencia en MySQL. BDDNUBE es el entorno objetivo del taller.

## Actores e interfaces

El cliente bancario opera sobre sus cuentas. El operador técnico configura el servicio, el motor de persistencia y las URL de los clientes. Los clientes se comunican con Payara y JAX-RS mediante HTTP y JSON. Las operaciones protegidas requieren el token de la sesión como portador.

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
- Las pantallas muestran la cuenta activa y el resultado de cada operación. La aplicación Android conserva el flujo de selección de cuenta. En web y Swing, «Actualizar cuentas y movimientos» recarga los saldos y la actividad de la cuenta seleccionada.
- Los secretos de la base se suministran mediante configuración del entorno. Los parámetros y resultados de verificación se documentan con datos de prueba.
- La demostración BDDNUBE requiere comprobar conectividad, iniciar una sesión de prueba y consultar al menos una cuenta desde el servicio desplegado.

## Evidencia

Compilación Maven de consola, escritorio, web y servidor con cuatro pruebas correctas. APK Android generado con Gradle y Build Tools 36.0.0 en esta máquina. La API pasó las pruebas de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión en Payara con MySQL local. La recarga web conservó la segunda cuenta seleccionada. AWS sigue pendiente. El servidor MySQL RDS resolvió por DNS, pero la conexión TCP agotó el tiempo de espera y JDBC devolvió `SQLState 08S01`.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Inicio de sesión de EurekaBank REST Java en Android](../../../../capturas/TG.2.3-verificacion-local/MovilInicioSesion.png)
