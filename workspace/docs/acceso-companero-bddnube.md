# Acceso del compañero a las bases en AWS (BDDNUBE)

Los cuatro talleres (TG.2.1 a TG.2.4) usan bases en una EC2 de la cuenta del dueño del repo. El compañero
entra con un usuario de AWS propio y limitado: solo puede encender esa EC2, abrir túneles hacia sus bases
y leer las credenciales de la base. No puede apagarla ni ver nada más de la cuenta.

## Una sola vez

1. Instalar la AWS CLI y el plugin de Session Manager (PowerShell):

   ```powershell
   winget install Amazon.AWSCLI Amazon.SessionManagerPlugin
   ```

   Cerrar y volver a abrir PowerShell.

2. Configurar el perfil `eureka` con las tres líneas `aws configure set ...` que el dueño envía por privado.
   La clave nunca se sube al repo ni se comparte en grupos.

3. Comprobar:

   ```powershell
   aws sts get-caller-identity --profile eureka
   ```

   Debe mostrar `user/eurekabank-companero`.

## Cada vez que se trabaja

1. Desde la raíz del repo:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\workspace\scripts\infra\bddnube.ps1
   ```

   Enciende la EC2 si está apagada, abre los túneles (MySQL `127.0.0.1:13306`, SQL Server `127.0.0.1:11433`)
   y guarda en el usuario de Windows las variables `EUREKABANK_TG21_DB_URL`, `EUREKABANK_TG23_DB_URL`,
   `EUREKABANK_TG22_DB_CONNECTION_STRING`, `EUREKABANK_TG24_DB_CONNECTION_STRING`, `EUREKABANK_DB_USER`
   y `EUREKABANK_DB_PASSWORD`.

2. La primera vez, cerrar y volver a abrir NetBeans y Visual Studio para que lean las variables.

3. Ejecutar los proyectos como siempre:
   - Java (TG.2.1 y TG.2.3): abrir en NetBeans y ejecutar en Payara.
   - .NET (TG.2.2 y TG.2.4): abrir la solución en Visual Studio y ejecutar el servidor y luego el cliente.

4. Al terminar:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\workspace\scripts\infra\bddnube.ps1 -Detener
   ```

   Cierra solo los túneles propios; la EC2 queda encendida. Solo el dueño la apaga, con `-ApagarEc2`.

## Clientes web

| Taller | Base | URL |
| --- | --- | --- |
| TG.2.1 SOAP Java | MySQL `eurekabank_tg21` | `http://localhost:8080/eurekabank-soap-java/` |
| TG.2.2 SOAP .NET | SQL Server `EurekaBankTG22` | `http://localhost:5082/eurekabank-soap-dotnet/` |
| TG.2.3 REST Java | MySQL `eurekabank_tg23` | `http://localhost:8080/eurekabank-rest-java/` |
| TG.2.4 REST .NET | SQL Server `EurekaBankTG24` | `http://localhost:5090/eurekabank-rest-dotnet/` |

Las bases son compartidas: lo que haga un integrante (depósitos, transferencias) lo ve el otro.

## Usuarios de prueba

| Usuario | Contraseña | Rol |
| --- | --- | --- |
| `jperez`, `mlopez`, `candrade`, `atorres` | `Eureka123!` | Cliente |
| `admin` | `Admin123!` | Administrador (emite QR en TG.2.3 y TG.2.4) |
| `MONSTER` | `MONSTER` | Administrador |

Los cuatro talleres tienen los mismos usuarios, contraseñas, roles y códigos de cliente; el resto de datos
(saldos, movimientos, pagos QR) puede diferir entre bases.

## Problemas frecuentes

| Mensaje | Solución |
| --- | --- |
| `El perfil 'eureka' no tiene credenciales válidas` | Repetir el paso 2 de "Una sola vez". |
| `Instala el plugin` | `winget install Amazon.SessionManagerPlugin` y reabrir PowerShell. |
| `El túnel del puerto ... no abrió` | Volver a ejecutar `bddnube.ps1`; la EC2 puede tardar un par de minutos en arrancar. |
| El proyecto no conecta a la base | Reiniciar NetBeans o Visual Studio después de ejecutar `bddnube.ps1`. |
