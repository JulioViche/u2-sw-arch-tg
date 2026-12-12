# Presentación de EurekaBank RESTful Java

TG.2.3 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## 1. Portada

EurekaBank RESTful Java · TG.2.3 · BDDNUBE

## 2. Objetivo y alcance

Operación bancaria desde cuatro tipos de cliente. La API centraliza cuentas, movimientos, depósito, retiro y transferencia.

## 3. Arquitectura

consola Java, escritorio Swing, Android nativo y web JSP → Payara y JAX-RS → MySQL. Los clientes envían solicitudes HTTP. El servidor valida las operaciones y la base conserva saldos y movimientos.

### Base de datos en la nube

Clientes → API JAX-RS en Payara :8080 (JSON y token Bearer) → DAO JDBC/JPA → túnel 127.0.0.1:13306 → MySQL eurekabank_tg23 en la EC2.

![Arquitectura en la nube de TG.2.3 REST Java: aplicación local y base de datos en AWS.](workspace/docs/arquitectura-nube/03-tg23-rest-java.png)

## 4. Persistencia

Cada cuenta tiene una moneda y un saldo. Los movimientos registran los ingresos y las salidas de la cuenta. Una transferencia genera el débito en origen y el crédito en destino.

## 5. API REST

- `POST /login` y `POST /logout` para la sesión.
- `GET /cuentas` y `GET /movimientos` para consultas.
- `POST /depositos`, `POST /retiros` y `POST /transferencias` para operaciones.

## 6. Interfaces

La aplicación Android conserva el flujo de selección de cuenta. En web y Swing, «Actualizar cuentas y movimientos» recarga los saldos y la actividad de la cuenta seleccionada.

## 7. Demostración

Iniciar sesión, consultar una cuenta, registrar una operación en datos de prueba, verificar el saldo y cerrar sesión. Para transferencias, comprobar el débito y el crédito.

## 8. Verificación y cierre

Compilación Maven de consola, escritorio, web y servidor con cuatro pruebas correctas. APK Android generado con Gradle y Build Tools 36.0.0 en esta máquina. La API pasó las pruebas de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión en Payara con MySQL local. La recarga web conservó la segunda cuenta seleccionada. AWS sigue pendiente. El servidor MySQL RDS resolvió por DNS, pero la conexión TCP agotó el tiempo de espera y JDBC devolvió `SQLState 08S01`. Mostrar evidencia de AWS únicamente cuando se confirme con el servicio de este taller.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Cuentas de prueba después del inicio de sesión en Android](../../../../capturas/TG.2.3-verificacion-local/MovilCuentas.png)
