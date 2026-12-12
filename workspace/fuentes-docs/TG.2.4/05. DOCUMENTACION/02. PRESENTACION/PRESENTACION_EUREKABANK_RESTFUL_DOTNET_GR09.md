# Presentación de EurekaBank RESTful .NET

TG.2.4 · Unidad 2 · PAO 2026-51 · NRC 36884 · GR09

Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina

## 1. Portada

EurekaBank RESTful .NET · TG.2.4 · BDDNUBE

## 2. Objetivo y alcance

Operación bancaria desde cuatro tipos de cliente. La API centraliza cuentas, movimientos, depósito, retiro y transferencia.

## 3. Arquitectura

consola .NET, escritorio WPF, Android .NET MAUI y web Razor → ASP.NET Core 10 → SQL Server. Los clientes envían solicitudes HTTP. El servidor valida las operaciones y la base conserva saldos y movimientos.

### Base de datos en la nube

Clientes → API REST en Kestrel :5081 (JSON y token Bearer) → ADO.NET/EF Core → túnel 127.0.0.1:11433 → SQL Server EurekaBankTG24 en la EC2.

![Arquitectura en la nube de TG.2.4 REST .NET: aplicación local y base de datos en AWS.](workspace/docs/arquitectura-nube/04-tg24-rest-dotnet.png)

## 4. Persistencia

Cada cuenta tiene una moneda y un saldo. Los movimientos registran los ingresos y las salidas de la cuenta. Una transferencia genera el débito en origen y el crédito en destino.

## 5. API REST

- `POST /login` y `POST /logout` para la sesión.
- `GET /cuentas` y `GET /movimientos` para consultas.
- `POST /depositos`, `POST /retiros` y `POST /transferencias` para operaciones.

## 6. Interfaces

En Android, «Mis Cuentas» lleva a «Operaciones». Movimientos, depósito, retiro y transferencia se abren en paneles separados, con regreso al menú de la cuenta activa.

## 7. Demostración

Iniciar sesión, consultar una cuenta, registrar una operación en datos de prueba, verificar el saldo y cerrar sesión. Para transferencias, comprobar el débito y el crédito.

## 8. Verificación y cierre

Compilación sin errores ni advertencias de la API EurekaBank, el cliente web y el APK MAUI. La API pasó las pruebas locales de inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión. Se comprobaron los saldos de origen y destino. AWS sigue pendiente. El perfil `eureka` devolvió sesión vencida y el túnel previsto para SQL Server en `127.0.0.1:11433` estaba cerrado. Mostrar evidencia de AWS únicamente cuando se confirme con el servicio de este taller.

## Capturas de la ejecución local

Capturas del APK compilado desde este repositorio con datos de prueba locales.

![Pantalla Mis Cuentas con datos de prueba](../../../../capturas/TG.2.4-verificacion-local/MovilCuentas.png)

![Menú de la cuenta activa en Android](../../../../capturas/TG.2.4-verificacion-local/MovilOperaciones.png)
