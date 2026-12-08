# TG2.3 · EurekaBank Java REST Nube

Aplicación académica basada en `TG1_clase/eurekabank-mashup`. El servidor contiene la lógica bancaria y una API REST JSON. Los clientes de consola, escritorio, web y Android Java consumen este servidor. La app MAUI pertenece a TG2.4 y está en el proyecto hermano `eureka-mahup-movil-dotnet-rest`.

## Carpetas

- `04. SERVIDOR/EurekaBankRest`: aplicación Java 21, Jakarta EE, Hibernate y MySQL, con sus pruebas y scripts de base de datos.
- `04. CLIMOV`: aplicación Android Java que consume la API REST de TG2.3.
- `04. CLICON`, `04. CLIESC` y `04. CLIWEB`: clientes independientes de consola, escritorio y web.

La copia no incluye el `.env` ni certificados del proyecto original. El proyecto de referencia permanece intacto.

## Preparar el servidor

### Iniciar en Local o AWS

Desde PowerShell en esta carpeta, elige el modo. `Local` es el predeterminado y reinicia la base desde cero cada vez: elimina únicamente el contenedor y el volumen `java_restful_nube_data`, y ejecuta los tres scripts de `04. SERVIDOR/EurekaBankRest/database/init`. El script recupera las credenciales MySQL del contenedor existente y las guarda con ACL privadas en la configuración del dominio Payara.

```powershell
.\iniciar.ps1
.\iniciar.ps1 -Modo AWS
```

Local usa MySQL 8.4 en WSL, publicado en `127.0.0.1:3307`, y despliega `EurekaBankRest` en un dominio Payara aislado en el puerto `10080`. El dominio `domain1`, sus aplicaciones y su configuración quedan intactos. AWS usa las credenciales y el truststore indicados en `EUREKABANK_ENV_FILE`, mantiene TLS `VERIFY_IDENTITY` y apunta la URL JDBC a `java_restful_nube`. El script no inicia RDS; si la instancia no acepta conexiones, deja el modo AWS preparado y mantiene el dominio activo actual.

La aplicación web se abre en <http://localhost:10080/EurekaBankRest/> y la API en <http://localhost:10080/EurekaBankRest/api/>. Para AWS, vuelve a ejecutar `.\iniciar.ps1 -Modo AWS` cuando RDS esté disponible; el endpoint configurado es `eureka-mashup`.

Detén el dominio aislado con `asadmin --port 10048 stop-domain eurekabank-rest`. Para detener también MySQL y su distribución WSL, ejecuta `wsl --terminate Ubuntu`.

El emulador Android del mismo equipo puede usar `http://10.0.2.2:10080/EurekaBankRest/api/` en una compilación Debug. Para un teléfono físico configura HTTPS con un certificado confiable; no desactives la validación del certificado.

## Ejecutar Android

Abre `04. CLIMOV` como proyecto Android/Gradle y configura el SDK Android local. El emulador puede acceder al servidor local mediante `10.0.2.2`; para un dispositivo físico utiliza una URL HTTPS accesible y un certificado confiable. Las funciones disponibles deben verificarse en el cliente Android, independientemente de las funciones del servidor.

## Contrato REST

La sesión usa la cookie `JSESSIONID`; `POST /sesion` devuelve además `csrfToken`. En cada petición que modifica datos o prepara un pago, envía ese valor en `X-CSRF-Token`. Las respuestas de error tienen `codigo` y `mensaje`. Las operaciones bancarias siguen validando la propiedad de la cuenta, el saldo y el rol en el servidor.

| Método y ruta | Función |
| --- | --- |
| `POST /sesion`, `DELETE /sesion` | Iniciar y cerrar sesión |
| `GET /perfil`, `GET /cuentas`, `GET /cuentas/{id}` | Consultar perfil y cuentas |
| `POST /cuentas/preparar`, `POST /cuentas` | Preparar y registrar una cuenta con clave de un solo uso |
| `POST /cuentas/{id}/activacion`, `POST /cuentas/{id}/cierre` | Activar o cerrar una cuenta |
| `GET /cuentas/{id}/movimientos` | Consultar historial de la cuenta |
| `POST /cuentas/{id}/depositos`, `/retiros`, `/transferencias` | Registrar operaciones |
| `GET /conversion?importe=...&origen=...&destino=...` | Consultar conversión informativa |
| `POST /codigos-qr/leer` | Decodificar una imagen QR, máximo 12 MiB |
| `POST /pagos/consulta`, `POST /pagos` | Validar comercio y confirmar un pago con clave de idempotencia |
| `GET /pagos`, `GET /pagos/{referencia}`, `POST /pagos/{referencia}/anulacion` | Historial, comprobante y anulación |
| `GET /agencias` | Agencias activas con coordenadas válidas |
| `GET /comercios`, `GET/POST /codigos-qr`, `GET /codigos-qr/{id}/imagen` | Administración de códigos QR, solo ADMIN |

## Comprobaciones

La consola y la web incluyen conversión informativa con tasas de Frankfurter. Si el proveedor no responde, la consulta muestra un error y no cambia saldos ni registra operaciones.

La web independiente obtiene su endpoint de `EUREKABANK_REST_URL` en el entorno de Payara; si no se indica, usa `HOTSPOT_SERVER_IP` o el servidor local. El archivo privado de entorno no se empaqueta dentro del cliente web.

Las pruebas Java utilizan H2 en memoria; no se conectan a la base configurada para Payara. La aplicación es un prototipo educativo y no está preparada para procesar dinero real.
