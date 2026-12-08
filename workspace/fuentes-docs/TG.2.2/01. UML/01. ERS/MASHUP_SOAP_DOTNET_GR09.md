# Anexo Unidad 2: Módulos Mashup y Base de Datos en la Nube (`TG.2.2` SOAP .NET)

## Nuevas Operaciones SOAP (`IContratoEureka` / `ControladorEurekaSoap`)

| Operación SOAP | Descripción |
|---|---|
| `convertirMoneda` | Consume **Frankfurter API** (`https://api.frankfurter.dev/v2/rate/{origen}/{destino}`) mediante `FrankfurterClient` y retorna `TasaCambio`. |
| `listarAgencias` | Consulta las agencias activas de `dbo.Agencia` en SQL Server. |
| `listarEstablecimientos` | Lista comercios afiliados y su token QR activo (`dbo.Establecimiento` + `dbo.CodigoQR`). |
| `generarQrBase64` | Genera la imagen PNG del código QR en Base64 mediante **QRCoder** (`QrGeneratorService`). |
| `pagarConQr` | Ejecuta pago QR atómico con `UPDLOCK, HOLDLOCK`, idempotencia por `vch_pagoidempotencia`, débito/crédito y movimientos (`004`/`003`). |
| `listarPagosQr` | Lista el historial de pagos QR del cliente (`dbo.PagoQR`). |
| `anularPagoQr` | Anula un pago QR en estado `PAGADO` revirtiendo los saldos. |

## Extensión de Base de Datos SQL Server (`03. BDD/Migrar_Mashup_SQLServer.sql`)

Agrega `dbo.Agencia`, `dbo.Establecimiento`, `dbo.CodigoQR` y `dbo.PagoQR` sobre `EurekaBankGR09`, compatible con SQL Server local en Docker y **Amazon RDS for SQL Server (AWS)**.

## Clientes actualizados (`04. COMPARTIDO`, `04. CLIWEB`, `04. CLIESC`, `04. CLIMOV`, `04. CLICON`)

- **Compartido (`04. COMPARTIDO`):** `MashupModelos.cs`, `IEurekaSoapClient`, `EurekaSoapClient` y `EurekaBankController`.
- **Web (`04. CLIWEB`):** Vistas `Conversion.cshtml`, `PagosQr.cshtml` (`html5-qrcode`) y `Agencias.cshtml` (**Leaflet + OpenStreetMap + OSRM**).
- **Escritorio (`04. CLIESC` - WPF):** Diálogos para Conversión Monetaria, Pagos QR (con vista previa de imagen QR) y Agencias (con apertura en OpenStreetMap).
- **Móvil (`04. CLIMOV` - .NET MAUI):** Paneles `PanelConversion`, `PanelPagosQr` y `PanelAgencias` en `MainPage.xaml`.
- **Consola (`04. CLICON`):** Opciones `6`, `7` y `8` en `Program.cs`.
