# Anexo Unidad 2: Módulos Mashup y Base de Datos en la Nube (`TG.2.3` RESTful Java)

## Nuevos Endpoints REST (`ControladorEureka` / `/api/eureka`)

| Método y Ruta | Descripción |
|---|---|
| `GET /api/eureka/conversion?origen=...&destino=...&monto=...` | Consume **Frankfurter API** (`https://api.frankfurter.dev/v2/rate/{origen}/{destino}`) mediante `FrankfurterClient` y retorna `TasaCambioDto`. |
| `GET /api/eureka/agencias` | Lista las agencias activas de la tabla `Agencia` (`chr_agencodigo`, latitud, longitud, horario, servicios). |
| `GET /api/eureka/qr/establecimientos` | Lista establecimientos afiliados y su token QR activo (`EstablecimientoDto`). |
| `GET /api/eureka/qr/base64?tokenQr=...` | Genera el código QR PNG en Base64 mediante **ZXing** (`QrGenerator`). |
| `POST /api/eureka/qr/pagar` | Ejecuta un pago QR atómico ACID (`SELECT ... FOR UPDATE`, idempotencia por `claveIdempotencia`, débito/crédito y movimientos `004`/`003`). |
| `GET /api/eureka/qr/pagos` | Lista el historial de pagos QR del cliente autenticado (`PagoQrDto`). |
| `POST /api/eureka/qr/anular` | Anula un pago QR en estado `PAGADO` revirtiendo los saldos de forma atómica. |

## Extensión de Base de Datos MySQL (`03. BDD/Migrar_Mashup_MySQL.sql`)

Agrega las tablas `Agencia`, `Establecimiento`, `CodigoQR` y `PagoQR` sobre `eurekabank_gr09`, compatible con MySQL local en Docker y **Amazon RDS for MySQL (AWS)**.

## Clientes actualizados (`04. CLIWEB`, `04. CLIESC`, `04. CLIMOV`, `04. CLICON`)

- **Web (`04. CLIWEB`):** Servlets `/conversion`, `/pagos-qr`, `/qr-imagen`, `/agencias` con vistas JSP (`eureka.css`), `html5-qrcode` y mapa interactivo **Leaflet + OpenStreetMap + Geolocation API + OSRM**.
- **Escritorio (`04. CLIESC`):** Diálogos integrados en `VistaEureka` para Conversión Monetaria, Pagos QR (con vista previa de imagen QR) y Agencias (con apertura de rutas en OpenStreetMap).
- **Móvil (`04. CLIMOV`):** Secciones integradas en `ActividadPrincipal` para Conversión Monetaria, Pagos QR (con imagen QR y listado) y Localizador de Agencias.
- **Consola (`04. CLICON`):** Opciones `6`, `7` y `8` en `ConsolaVista`.
