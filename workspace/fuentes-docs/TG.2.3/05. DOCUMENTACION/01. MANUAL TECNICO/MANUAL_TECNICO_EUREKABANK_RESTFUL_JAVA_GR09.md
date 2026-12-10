# Manual técnico de EurekaBank RESTful Java

TG.2.3 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## Arquitectura

Clientes de consola Java, escritorio Swing, Android nativo y web JSP → API REST en Payara y JAX-RS → MySQL. El cliente captura datos y presenta resultados. La API autentica, valida la cuenta y coordina las operaciones. El motor conserva los saldos y movimientos.

## Preparar la base

En un entorno de pruebas vacío, revise y ejecute los scripts `Crea_BD.sql` y `Carga_Datos.sql` de `03. BDD` en ese orden. Antes de aplicar un script de creación o migración a una base existente, confirme su alcance. Configure `EUREKABANK_DB_URL`, `EUREKABANK_DB_USER` y `EUREKABANK_DB_PASSWORD` desde el entorno y mantenga las credenciales fuera de los archivos versionados.

## Compilar y arrancar

1. Seleccione JDK 21 y ejecute `mvn -B package` desde la raíz de TG.2.3.
2. Despliegue en Payara los WAR generados en `04. SERVIDOR/target` y `04. CLIWEB/target`. Ajuste `EUREKABANK_REST_URL` al contexto real del WAR de servidor.
3. Desde `04. CLIMOV`, configure JDK y Android SDK. Si falta el JAR del Wrapper, ejecute `gradle wrapper` con Gradle 9.7.1. Luego ejecute `gradlew.bat assembleDebug` con los Build Tools que solicita el plugin. El APK queda bajo `app/build/outputs/apk/debug`. La compilación comprobada aquí usó Build Tools 36.0.0 con una opción local.

En Android, configure la URL al generar el APK. Desde un emulador, `10.0.2.2` apunta al host y el contexto debe coincidir con el desplegado.

La URL local con el contexto del WAR predeterminado es `http://localhost:8080/eurekabank-rest-java-gr09/api/eureka`. Para conectar con AWS, siga la [guía de verificación BDDNUBE](../../../../docs/workflows/eurekabank-rest-bddnube.md). Incluye la configuración del taller, las condiciones de red y la prueba de lectura.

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

La aplicación Android conserva el flujo de selección de cuenta. En web y Swing, «Actualizar cuentas y movimientos» recarga los saldos y la actividad de la cuenta seleccionada.

## Evidencia y estado

Compilación Maven de consola, escritorio, web y servidor con cuatro pruebas correctas. APK Android generado con Gradle y Build Tools 36.0.0 en esta máquina. La API pasó las pruebas de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión en Payara con MySQL local. La recarga web conservó la segunda cuenta seleccionada. AWS sigue pendiente. El servidor MySQL RDS resolvió por DNS, pero la conexión TCP agotó el tiempo de espera y JDBC devolvió `SQLState 08S01`. Las capturas de entregas anteriores sirven como referencia visual. La demostración de esta versión requiere capturas tomadas de su propia ejecución, con datos de prueba.

## Diagnóstico

- **API inaccesible.** Confirme puerto, contexto, URL y conectividad desde el cliente. En Android, compruebe si se usa emulador o dispositivo físico.
- **Base inaccesible.** Confirme endpoint, red y configuración TLS con una consulta de lectura antes de iniciar operaciones.
- **Saldo desactualizado.** Recargue la lista de cuentas y los movimientos tras confirmar la operación.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Inicio de sesión de EurekaBank REST Java en Android](../../../../capturas/TG.2.3-verificacion-local/MovilInicioSesion.png)

![Cuentas de prueba después del inicio de sesión en Android](../../../../capturas/TG.2.3-verificacion-local/MovilCuentas.png)
