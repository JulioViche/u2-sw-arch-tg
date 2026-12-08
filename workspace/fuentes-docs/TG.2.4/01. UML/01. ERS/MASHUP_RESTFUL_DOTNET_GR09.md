# Anexo Unidad 2: Módulos Mashup y Base de Datos en la Nube (`TG.2.4` RESTful .NET)

## Nuevos Endpoints REST (`EurekaController` / `api/eureka`)

| Método y Ruta | Descripción |
|---|---|
| `GET api/eureka/conversion?origen=...&destino=...&monto=...` | Consume **Frankfurter API** (`https://api.frankfurter.dev/v2/rate/{origen}/{destino}`) mediante `FrankfurterClient` y retorna `TasaCambioResponse`. |
| `GET api/eureka/agencias` | Lista las agencias activas de `dbo.Agencia` en SQL Server. |
| `GET api/eureka/qr/establecimientos` | Lista comercios afiliados y su token QR activo (`EstablecimientoResponse`). |
| `GET api/eureka/qr/base64?tokenQr=...` | Genera la imagen PNG del código QR en Base64 mediante **QRCoder** (`QrGeneratorService`). |
| `POST api/eureka/qr/pagar` | Ejecuta pago QR atómico con `UPDLOCK, HOLDLOCK`, idempotencia por `vch_pagoidempotencia`, débito/crédito y movimientos (`004`/`003`). |
| `GET api/eureka/qr/pagos` | Lista el historial de pagos QR del cliente (`PagoQrResponse`). |
| `POST api/eureka/qr/anular` | Anula un pago QR en estado `PAGADO` revirtiendo los saldos. |

## Extensión de Base de Datos SQL Server (`03. BDD/Migrar_Mashup_SQLServer.sql`)

Comparte las tablas `dbo.Agencia`, `dbo.Establecimiento`, `dbo.CodigoQR` y `dbo.PagoQR` sobre `EurekaBankGR09`, compatible con SQL Server local en Docker y **Amazon RDS for SQL Server (AWS)**.

## Clientes actualizados (`04. COMPARTIDO`, `04. CLIWEB`, `04. CLIESC`, `04. CLIMOV`, `04. CLICON`)

- **Compartido (`04. COMPARTIDO`):** `EurekaBankDtos.cs`, `IEurekaBankApiClient`, `EurekaBankApiClient`, `IEurekaBankService`, `EurekaBankService` y `EurekaBankController`.
- **Web (`04. CLIWEB`):** `CuentaController` + vistas `Conversion.cshtml`, `PagosQr.cshtml` (`html5-qrcode`) y `Agencias.cshtml` (**Leaflet + OpenStreetMap + OSRM**).
- **Escritorio (`04. CLIESC` - WPF):** Diálogos para Conversión Monetaria, Pagos QR (con vista previa de imagen QR) y Agencias (con apertura en OpenStreetMap).
- **Móvil (`04. CLIMOV` - .NET MAUI):** Paneles `PanelConversion`, `PanelPagosQr` y `PanelAgencias` en `MainPage.xaml`.
- **Consola (`04. CLICON`):** Opciones `6`, `7` y `8` en `MenuPrincipal.cs`.
