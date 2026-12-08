---
title: Manual técnico EurekaBank RESTful .NET GR09
variant: TG.1.4
updated: 2026-11-05
---

# Manual técnico EurekaBank RESTful .NET

Integrantes: Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina. NRC 36884 · Grupo 09.

## 1 Alcance y uso del manual

### 1.1 Componentes incluidos

Se documentan la base EurekaBank, el servicio, los clientes y sus componentes compartidos cuando existen. Los diagramas de datos y los archivos SQL acompañan el código. La explicación de una operación del servidor no supone que todos los clientes tengan un botón o una opción para ella.



### 1.2 Convenciones y directorio de trabajo

```text
Todos los comandos que usan rutas relativas parten de la raíz u1-sw-arch-tg. El identificador TG corresponde al proyecto completo y los módulos se encuentran dentro de esa carpeta. Los nombres de cuentas se manejan como cadenas para conservar sus ceros iniciales. En solicitudes HTTP se utiliza punto como separador decimal.
```

Antes de ejecutar un comando con una ruta parametrizada, sustituirla por una ubicación que exista. Las contraseñas se introducen localmente y no se copian a capturas, informes o archivos versionados. Las instrucciones de recuperación se aplican primero en una base de prueba.

```text
$Repo = (Get-Location).Path
$Proyecto = (Get-ChildItem -Directory 'TG.1.4.*' | Select-Object -First 1).FullName
if (-not $Proyecto) { throw 'Ejecutar desde la raíz del repositorio' }
Get-ChildItem -LiteralPath $Proyecto -Directory
Los proyectos BanQuito.Api, BanQuito.Administracion, BanQuito.Contratos y BanQuito.Dominio también están en la carpeta servidor. Este manual cubre EurekaBank; esos módulos corresponden a otro dominio y no se utilizan para validar sus cuentas o transferencias.
```

### 1.3 Mapa de lectura

La sección 2 explica responsabilidades; las secciones 3 a 5 preparan el entorno y despliegan el servidor. Las secciones 6 y 7 describen el contrato y la lógica bancaria. Las secciones 8 a 11 desarrollan cada cliente. Las secciones 12 y 13 reúnen verificación, operación y mantenimiento. Los anexos conservan referencias y trazabilidad de archivos.

### 1.4 Objetivos del manual

Objetivo general. Proporcionar instrucciones reproducibles para preparar, configurar, construir, ejecutar y mantener la variante TG.1.4, con base en sus módulos, descriptores y configuración reales.

Objetivos específicos.

• Identificar los componentes, sus responsabilidades y el recorrido entre cliente, servicio y base de datos.

• Configurar el entorno, el esquema, las direcciones de servicio y los clientes incluidos en esta variante.

• Explicar cómo construir y poner en marcha el servidor y cada cliente dentro de su alcance.

• Comprobar la autenticación, las respuestas de negocio y la persistencia de las operaciones sin confundir una compilación con una ejecución funcional.

• Localizar registros, diagnosticar fallas y preparar respaldo y recuperación en un entorno aislado.

### 1.5 Introducción y marco teórico

EurekaBank atiende al mismo usuario mediante consola, escritorio, web y móvil. Los clientes recogen datos y presentan respuestas; el servidor autentica, autoriza y aplica las reglas bancarias sobre una única base de datos de la variante. La interfaz utiliza la identidad del grupo 09: EurekaBank, azul marino, superficies claras y acciones bancarias diferenciadas. El protocolo se cambia en el consumidor del servicio; la identidad del producto y el significado de las operaciones se conservan.

La separación por capas evita colocar SQL o decisiones de autorización en una vista. MVC organiza la interacción de cada cliente: la vista recibe la acción, el controlador prepara la solicitud y el modelo representa cuentas, movimientos y resultados. El servicio central conserva las reglas que deben cumplirse desde cualquier canal.

REST expone recursos y operaciones mediante rutas HTTP. El consumidor debe respetar el verbo, la ruta, la codificación JSON, la autenticación y el tratamiento de errores de la API.

Una transferencia es una unidad de trabajo: validar origen, destino, importe y moneda; registrar los apuntes relacionados; confirmar todos los cambios o revertirlos. La pantalla muestra la respuesta de la operación, pero la persistencia se acredita consultando la base.


## 2 Arquitectura y recorrido de las operaciones

### 2.1 Separación de responsabilidades

Las vistas capturan datos y muestran estados; el controlador conserva la sesión y coordina la interacción. El consumidor del servicio construye la solicitud, transporta el token y deserializa la respuesta. En el servidor, el contrato expone las operaciones, el servicio aplica reglas y el acceso a datos ejecuta consultas parametrizadas y transacciones.

Esta separación permite que una validación de negocio se aplique también a una solicitud enviada fuera de la interfaz gráfica. La validación visual mejora la experiencia, pero no sustituye la comprobación del servidor. Los clientes no deben conectarse directamente a la BDD para registrar operaciones.


| Componente | Entrada | Responsabilidad y salida |
| --- | --- | --- |
| Vista | Campos, selección y acciones | Mostrar cuentas, resultados y errores; no escribir SQL. |
| Controlador cliente | Acción de la vista | Administrar sesión y coordinar consumidor y navegación. |
| Consumidor | Operación, token y datos | Construir XML o JSON y convertir la respuesta en modelos. |
| Contrato servidor | Solicitud de red | Definir campos y traducir resultados a la respuesta del protocolo. |
| Servicio de negocio | Identidad y parámetros | Aplicar autorización, normalización y reglas monetarias. |
| DAO o repositorio | Operación validada | Consultar y persistir de manera transaccional. |


### 2.2 Autenticación y consulta de cuentas

1. El operador abre el cliente y configura una dirección del servidor accesible desde ese proceso o dispositivo.

2. La vista recoge usuario y contraseña y el controlador solicita iniciar sesión.

3. El servidor consulta la credencial, comprueba su hash y obtiene el código de cliente asociado.

4. Si la autenticación y la asociación son válidas, crea un token temporal. El token se conserva en el cliente durante la sesión; no se sustituye por el nombre de usuario.

5. El cliente solicita las cuentas con ese token. El servidor utiliza el código de cliente de la sesión para filtrar las cuentas activas.

6. La respuesta alimenta los selectores de consulta y operaciones. Tener una sesión no implica poder operar cualquier cuenta que se escriba manualmente.

Si el token caduca o se reinicia el servidor, el cliente debe autenticarse de nuevo. La sesión es temporal y no es un permiso persistente almacenado en el dispositivo.

### 2.3 Recorrido de una operación monetaria

El cliente envía cuenta e importe y, en transferencias, una clave de operación. El servicio obtiene la identidad desde el token, valida los campos y llama al repositorio. El repositorio vuelve a comprobar el estado de la cuenta en una transacción y bloquea los datos necesarios antes de modificar saldos y registrar movimientos.

La respuesta positiva se emite después de confirmar la transacción. Una respuesta de rechazo debe dejar los saldos sin cambios. Si el cliente pierde conexión después de enviar una transferencia, no debe crear automáticamente una clave nueva para repetirla: primero debe reconciliar su resultado y conservar la clave del intento original.

### 2.4 Archivos principales del servidor

La captura de estructura permite localizar los componentes, pero el contrato y los métodos deben revisarse en el archivo que los implementa. El índice de fuentes del anexo vincula los extractos con su módulo; los archivos generados y las carpetas de compilación no son el lugar para mantener cambios de código.

### 2.5 Arquitectura del proyecto

![Arquitectura de EurekaBank RESTful .NET, diagrama del propio proyecto](<../../01. UML/03. DIAGRAMAS UML/05_ARQUITECTURA/GR09_Arquitectura_Arquitectura EurekaBank.png>)

Figura: Arquitectura de EurekaBank RESTful .NET, diagrama del propio proyecto.


## 3 Preparación del entorno y configuración

### 3.1 Requisitos de la variante


| Requisito | Uso |
| --- | --- |
| Sistema | Windows con PowerShell y Ubuntu en WSL para Docker |
| BDD | SQL Server local o contenedor del repositorio |
| Protocolo | HTTP con JSON y token Bearer |
| SDK | .NET 10 según los csproj |
| Escritorio | Windows y soporte WPF |
| Móvil | .NET MAUI para Android, workload correspondiente y SDK Android |


### 3.1.1 Fuentes oficiales de descarga e instalación


| Componente | Fuente oficial | Aplicación en esta variante |
| --- | --- | --- |
| SDK .NET | Descargas de .NET | Elegir el SDK que coincide con TargetFramework en los csproj. |
| .NET MAUI | Instalación de .NET MAUI | Instalar el workload de la plataforma y comprobar dotnet workload list. |
| Android SDK | Android Studio y herramientas | Instalar las herramientas y el emulador requeridos para compilar y ejecutar MAUI en Android. |
| Docker y WSL 2 | Instalar Docker Desktop en Windows | Habilitar el backend WSL 2 y usar los comandos desde Ubuntu. |
| SQL Server en contenedor | Guía oficial de SQL Server con Docker | El archivo docker-compose.yml del proyecto determina la imagen y los puertos efectivos. |


Las páginas de descarga pueden ofrecer versiones más nuevas que las fijadas en el proyecto. Seguir sus pasos de instalación, pero conservar las versiones requeridas por los descriptores y archivos de bloqueo.

1. Leer TargetFramework y las versiones de paquetes en los csproj. Instalar el SDK de .NET que declara el proyecto; el runtime por sí solo no permite compilar.

2. Para construir el cliente móvil en Windows, seguir la guía oficial de .NET MAUI e instalar el workload Android correspondiente. Confirmar su presencia con dotnet workload list.

3. Instalar Android Studio y los componentes de SDK requeridos por el workload si se va a compilar o probar el cliente móvil.

4. Instalar Docker Desktop con backend WSL 2, iniciar la distribución Ubuntu y habilitar su integración. Si se utiliza SQL Server del Compose, no iniciar además otro motor local en el mismo puerto.

Instalar los componentes de la variante antes de restaurar dependencias. Para Java, seleccionar un JDK compatible en el IDE y configurar JAVA_HOME en la misma terminal donde se ejecuta Maven. Para .NET, comprobar el SDK y el workload MAUI; tener un runtime no equivale a disponer del SDK para compilar. Android requiere además la plataforma y las herramientas que pide su descriptor.

```text
Las versiones exactas de dependencias deben salir de pom.xml, csproj, Gradle y sus archivos lock cuando existan. No cambiar una versión para acomodar una captura del ejemplo. La validación del entorno termina cuando las herramientas pueden resolver esos descriptores y construir el módulo objetivo.
Get-Command dotnet -ErrorAction Stop
dotnet --info
dotnet workload list
wsl.exe -d Ubuntu --exec sh -lc "command -v docker"
wsl.exe -d Ubuntu --exec docker --version
wsl.exe -d Ubuntu --exec docker compose version
wsl.exe -d Ubuntu --exec docker info
```

### 3.2 Parámetros y ámbito de aplicación

```text
Las variables del proceso se heredan al iniciarlo. Cambiar una variable en otra terminal no reconfigura un servidor ya ejecutándose. Un archivo .env no se importa automáticamente por Java, .NET y Gradle de la misma forma; cada cargador o script debe revisarse. Para reproducir este manual se asignan explícitamente las variables en la terminal que lanzará el proceso.
```


| Parámetro | Dónde se aplica | Valor o finalidad |
| --- | --- | --- |
| EUREKABANK_DB_CONNECTION_STRING | Servidor .NET | Cadena SQL Server para EurekaBankGR09; incluir opciones TLS apropiadas al entorno |
| EUREKABANK_REST_DOTNET_URL | Consumidores del servicio | Base API completa en Java; origen HTTP en el cliente .NET |
| ASPNETCORE_URLS | Proceso de construcción o alojamiento | Dirección de escucha del host; en los comandos se fija también con --urls |


### 3.3 Direcciones efectivas y puertos


| Componente | Dirección |
| --- | --- |
| Servicio | http://127.0.0.1:5081/api/eureka |
| Contrato | http://127.0.0.1:5081/api/eureka/cuentas |
| Motor BDD | 127.0.0.1:1433 |
| Web de esta guía | http://127.0.0.1:5181 |
| Host desde emulador Android | 10.0.2.2 en lugar de localhost |


```text
El consumidor .NET añade rutas como api/eureka/cuentas. Su variable debe apuntar al origen, por ejemplo http://127.0.0.1:5081/; incluir de nuevo /api/eureka en la base duplica segmentos y causa 404. El perfil web propone 5090, pero esta guía fija 5181 para separar con claridad el puerto web del puerto API.
```

### 3.4 Emulador y equipo físico

El localhost del emulador es el propio emulador. En Android Emulator, 10.0.2.2 permite dirigirse al anfitrión. Un teléfono físico necesita una dirección LAN alcanzable y un servicio que escuche en esa interfaz; cambiar solo la URL del cliente no abre el puerto del servidor. Confirmar primero el acceso desde el dispositivo con una consulta de lectura.

En .NET se puede usar una escucha local para clientes del mismo equipo y una escucha explícita en una interfaz de red para pruebas móviles. Payara también tiene direcciones de escucha configuradas por listener. No modificar el listener administrativo para resolver un problema del puerto HTTP de las aplicaciones. Antes de capturar, verificar la dirección efectiva del proceso, el puerto y la ruta completa.

Las variables de entorno de Windows no se transfieren automáticamente a una aplicación Android instalada. En Java Android, la URL se incorpora mediante BuildConfig al construir. En SOAP MAUI existe un campo de endpoint editable; en REST MAUI la configuración se obtiene en MauiProgram y debe estar disponible dentro de la aplicación, o utilizarse su valor Android predeterminado.

### 3.5 Preparación del proyecto en el entorno de desarrollo

1. Abrir en Visual Studio los proyectos `.csproj` del servidor y clientes, o la solución correspondiente. Instalar el SDK indicado por `TargetFramework` y restaurar NuGet.
2. Para escritorio, habilitar la carga de trabajo de desarrollo de escritorio .NET/WPF. Para web y servidor, habilitar ASP.NET Core. Para móvil, instalar MAUI y sus componentes Android.
3. Mantener la referencia de cada cliente a `04. COMPARTIDO`; ese módulo implementa el transporte y los DTO utilizados por los canales.
4. Seleccionar explícitamente el proyecto de inicio. Ejecutar primero el servidor, luego el cliente; que una solución compile no significa que el servidor esté escuchando.
5. Comprobar los recursos XAML y las imágenes del proyecto antes de publicar. Una referencia faltante de estilo o recurso puede cambiar la presentación o impedir la apertura.

### 3.6 Comprobación previa a abrir las interfaces


```powershell
dotnet --info
dotnet workload list
adb devices
```

Registrar la versión observada y el dispositivo utilizado. La lista de comandos es una comprobación reproducible; no representa una ejecución realizada durante la edición del manual. Resolver primero las dependencias y después la conectividad al servicio.


## 4 Base de datos SQL Server

### 4.1 Instalación nueva y base existente

El repositorio distingue la creación del esquema, los datos de demostración y las migraciones de estructuras antiguas. Antes de ejecutar SQL, determinar cuál de esos estados corresponde. Una base existente con movimientos no es un destino válido para repetir una carga inicial. Conservar respaldo y resultados de verificación antes de aplicar un cambio de esquema.


| Estado | Procedimiento |
| --- | --- |
| Motor nuevo sin datos | Crear el esquema y cargar los datos iniciales en el orden indicado. |
| Esquema actual y datos existentes | Iniciar el motor y comprobar tablas y consultas; no repetir carga. |
| Esquema legado | Comparar objetos y revisar la migración antes de aplicarla una sola vez. |
| Migración ya aplicada | No repetir CREATE TABLE o ALTER TABLE sin comprobar objetos. |


```text
En 03. BDD, el orden es Crear_BD_SQLServer.sql y después Cargar_Datos_SQLServer.sql. La base utilizada es EurekaBankGR09. Los scripts actuales incluyen soporte de credenciales y transferencias; Migrar_Transferencias_SQLServer.sql se reserva para esquemas anteriores que carecen de esos objetos. No se ejecuta después de una creación con el script actual.
```

### 4.2 Iniciar motores mediante WSL

```text
El archivo docker-compose.yml declara MySQL y SQL Server, sus volúmenes y los scripts de inicialización. Los comandos siguientes inician los servicios; los volúmenes existentes conservan sus datos. Revisar la configuración antes de ejecutarlos. Una inicialización automática solo ocurre cuando el motor y su mecanismo de entrada encuentran el estado apropiado, no cada vez que arranca el contenedor.
Get-Content ./docker-compose.yml
$ComposeWindows = (Resolve-Path ./docker-compose.yml).Path
$ComposeLinux = (wsl.exe -d Ubuntu --exec wslpath -u $ComposeWindows).Trim()
wsl.exe -d Ubuntu --exec docker compose -f $ComposeLinux config --services
wsl.exe -d Ubuntu --exec docker compose -f $ComposeLinux up -d
wsl.exe -d Ubuntu --exec docker ps --format "{{.Names}} {{.Status}} {{.Ports}}"
No usar scripts/start-dbs.ps1 como si fuera únicamente un comando de arranque: también contiene pasos de inicialización SQL Server. Este manual utiliza el arranque directo de Compose y separa la carga de datos. Un contenedor healthy indica que el motor responde; no demuestra por sí solo que exista el esquema correcto o que las cuentas estén asignadas.
```

### 4.3 Ejecutar los scripts de una instalación nueva

```text
En SQL Server Management Studio o un cliente compatible, conectarse al puerto 1433 y revisar primero la base destino. Ejecutar el script de creación y, solo sobre una base vacía de demostración, la carga. El archivo de carga declara que debe ejecutarse una sola vez y comprueba tablas existentes. El contenedor monta los SQL de inicialización bajo /init; confirmar sus nombres antes de invocar sqlcmd. Para autenticación SQLCMDPASSWORD permite evitar contraseñas en la línea de comandos.
wsl.exe -d Ubuntu --exec docker exec sqlserver-eurekabank-gr09 ls /init
# Abrir el cliente SQL Server con credenciales locales y ejecutar, en este orden:
# 01-Crear_BD_SQLServer.sql
# 02-Cargar_Datos_SQLServer.sql
```

Para ejecutar las copias montadas desde el propio contenedor, abrir primero una consola Linux con el siguiente comando PowerShell. Confirmar que la base es nueva y vacía antes del segundo script; no repetir la carga sobre datos existentes.

```text
wsl.exe -d Ubuntu --exec docker exec -it sqlserver-eurekabank-gr09 bash
export SQLCMDPASSWORD="$MSSQL_SA_PASSWORD"
/opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -C -b -i /init/01-Crear_BD_SQLServer.sql
/opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -C -b -i /init/02-Cargar_Datos_SQLServer.sql
unset SQLCMDPASSWORD
exit
```

No continuar a la carga si la creación informa errores de permisos, objetos incompatibles o esquema equivocado. No corregir duplicados eliminando datos indiscriminadamente. En una base heredada, comparar el esquema y planificar su actualización; el juego de datos del ejemplo no es un respaldo del estado actual.

```text
Archivo fuente: 03. BDD/Crear_BD_SQLServer.sql. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
CREATE TABLE [dbo].[Cuenta] (
    [chr_cuencodigo] CHAR(8) NOT NULL,
    [chr_monecodigo] CHAR(2) NOT NULL,
    [chr_sucucodigo] CHAR(3) NOT NULL,
    [chr_emplcreacuenta] CHAR(4) NOT NULL,
    [chr_cliecodigo] CHAR(5) NOT NULL,
    [dec_cuensaldo] DECIMAL(12,2) NOT NULL,
    [dtt_cuenfechacreacion] DATE NOT NULL,
    [vch_cuenestado] VARCHAR(15) NOT NULL,
    [int_cuencontmov] INT NOT NULL,
    [chr_cuenclave] CHAR(6) NOT NULL,
    CONSTRAINT [PK_Cuenta] PRIMARY KEY CLUSTERED ([chr_cuencodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Movimiento', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Movimiento] (
    [chr_cuencodigo] CHAR(8) NOT NULL,
    [int_movinumero] INT NOT NULL,
    [dtt_movifecha] DATE NOT NULL,
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [chr_tipocodigo] CHAR(3) NOT NULL,
```

### 4.4 Tablas relevantes y relaciones


| Tabla | Identificador o vínculo | Función |
| --- | --- | --- |
| Cliente | chr_cliecodigo | Titular que se asocia a las credenciales y a las cuentas. |
| Cuenta | chr_cuencodigo; cliente y moneda | Saldo, estado, contador y pertenencia de la cuenta. |
| Movimiento | Cuenta y número de movimiento | Histórico de operaciones monetarias y referencia de transferencia cuando existe. |
| Moneda | chr_monecodigo | Clasificación monetaria; no realiza conversión automática. |
| TipoMovimiento | chr_tipocodigo | Descripción y acción de ingreso o salida. |
| Credenciales | Usuario y vínculo de cliente | Hash de contraseña y relación usada para autorizar operaciones. |
| Transferencias | ID y usuario con clave_operacion | Registro de débito/crédito y protección ante repetición. |
| Empleado | chr_emplcodigo | Actor asociado a registros operativos del esquema. |


El saldo disponible pertenece a Cuenta; sumar solo los movimientos que aparezcan en una pantalla parcial no sustituye consultar ese saldo. La relación con TipoMovimiento explica si una fila corresponde a ingreso o salida. El código de cliente usado en autorización sale de la sesión, no de un campo libre enviado por el usuario. Las cuentas conservan ceros iniciales y deben leerse como texto.

### 4.5 Consultas de comprobación

Ejecutar las siguientes consultas en la base seleccionada después de crear, cargar o migrar. Comprobar la presencia de Credenciales, Cuenta, Movimiento y Transferencias. La segunda consulta utiliza únicamente las cuentas de demostración y no expone claves ni hashes.

```text
USE EurekaBankGR09;
SELECT table_name FROM information_schema.tables
WHERE table_name IN ('Cuenta','Movimiento','Credenciales','Transferencias');
SELECT chr_cuencodigo, chr_monecodigo, dec_cuensaldo, int_cuencontmov
FROM Cuenta WHERE chr_cuencodigo IN ('00100001','00100002');
INSERT INTO dbo.[Moneda]
    ([chr_monecodigo], [vch_monedescripcion])
VALUES ('01', 'Soles');
INSERT INTO dbo.[Moneda]
    ([chr_monecodigo], [vch_monedescripcion])
VALUES ('02', 'Dolares');
```

### 4.6 Modelos de datos

El modelo conceptual identifica entidades del negocio; el lógico desarrolla sus atributos y relaciones; el físico concreta tipos y restricciones del motor. Revisar los scripts junto con el modelo físico cuando se agrega un campo: cambiar solamente un diagrama no modifica la base ya desplegada.

### 4.7 Conexión desde el servidor

La factoría de conexión concentra los parámetros de acceso. El servidor abre conexiones para ejecutar consultas y transacciones; un fallo al abrirlas puede aparecer en la primera operación y no necesariamente al iniciar el proceso web. Por eso la comprobación de puerto debe acompañarse de una consulta real. Para la instalación de laboratorio, seleccionar explícitamente la base correcta y proporcionar la credencial en el proceso del servidor.

```text
Archivo fuente: 04. SERVIDOR/EurekaBank.Api/Datos/SqlServerConnectionFactory.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public sealed class SqlServerConnectionFactory(string? connectionString) : ISqlConnectionFactory
{
    private const string CadenaPorDefecto = "Server=127.0.0.1,1433;Database=EurekaBankGR09;User Id=sa;Password=<CLAVE_LOCAL>;Encrypt=True;TrustServerCertificate=True";
    public SqlConnection CreateConnection()
    {
        var efectiva = string.IsNullOrWhiteSpace(connectionString) ? CadenaPorDefecto : connectionString;
        return new SqlConnection(efectiva);
    }
}
```

Consulta de verificación ejecutada:

```text
SELECT 1 AS conexion_correcta, DB_NAME() AS base_actual;
SELECT COUNT(*) AS cuentas_disponibles FROM Cuenta;
```

### 4.8 Correspondencia del modelo y los scripts

El modelo físico identifica tablas y relaciones. El esquema que se ejecuta es el definido por los SQL de `03. BDD`; los anexos incluyen su contenido editable. Al modificar una tabla, revisar las restricciones, el acceso a datos y los DTO afectados.

![Modelo físico SQL Server del proyecto](<../../02. MER/03. FISICO/GR09_EurekaBank_Physical_DotNet_SQLServer.png>)

Figura: Modelo físico SQL Server del proyecto.


## 5 Construcción y publicación del servidor

### 5.1 Preparar la sesión de ejecución

Trabajar desde la raíz del repositorio y conservar una terminal para el servidor. Otra terminal permite ejecutar clientes y comprobaciones sin detenerlo. Antes de compilar, revisar cambios locales y restaurar las dependencias del proyecto; no reemplazar descriptores ni copiar bibliotecas de una versión distinta para resolver un error sin conocer su causa.

```text
Los scripts antiguos build_all_java.ps1, deploy_payara.ps1 y run_payara.ps1 incluyen rutas de otro equipo. Los comandos de esta sección utilizan las variables del directorio de trabajo para evitar depender de ese perfil. La ubicación de Payara y el dominio se seleccionan expresamente; no confundir un dominio de prueba con otro que aloje aplicaciones diferentes.
$DbLogin = Get-Credential -Message 'Credencial SQL Server local'
$env:EUREKABANK_DB_CONNECTION_STRING = "Server=127.0.0.1,1433;Database=EurekaBankGR09;User Id=$($DbLogin.UserName);Password=$($DbLogin.GetNetworkCredential().Password);Encrypt=True;TrustServerCertificate=True"
$ServidorProyecto = Join-Path $Proyecto '04. SERVIDOR/EurekaBank.Api/EurekaBank.Api.csproj'
dotnet restore $ServidorProyecto
if ($LASTEXITCODE -ne 0) { throw 'Falló la restauración' }
dotnet build $ServidorProyecto --no-restore
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación' }
dotnet run --project $ServidorProyecto --no-launch-profile --urls http://127.0.0.1:5081
La cadena mostrada corresponde al laboratorio local con certificado no verificado. Al conectar a otro servidor se debe utilizar su configuración TLS y credencial apropiadas. La variable se aplica al proceso del servidor; asignarla únicamente en el cliente no cambia la conexión a SQL Server. --no-launch-profile evita que el perfil de Visual Studio reemplace el puerto utilizado en esta guía.
```

### 5.2 Alojar y separar servidor y web

El host .NET permanece ejecutándose mientras la terminal está activa. Conservar su salida para revisar solicitudes y errores. La API o servicio SOAP y el cliente web son procesos diferentes; cada uno necesita su propio puerto. Detener el cliente web no debería detener el servicio, y abrir el puerto de la API no equivale a iniciar el sitio web.

### 5.3 Comprobar la publicación

```text
Test-NetConnection 127.0.0.1 -Port 5081
Get-NetTCPConnection -LocalPort 5081 -State Listen
$Endpoint = 'http://127.0.0.1:5081/api/eureka'
# Sin sesión, la ruta de cuentas debe rechazar la lectura.
try { Invoke-RestMethod ($Endpoint + '/cuentas') } catch { $_.Exception.Response.StatusCode }
```

### 5.4 Criterio para continuar con los clientes

Continuar cuando el puerto de aplicación corresponda al proceso esperado, el contrato o ruta sea accesible, el servidor pueda consultar su base y el usuario de demostración obtenga las cuentas que tiene asignadas. Si una condición falla, resolverla antes de cambiar código en los cuatro clientes. La sección de diagnóstico ordena las comprobaciones por capa para evitar modificaciones simultáneas que oculten la causa.

### 5.5 Localización del contrato y las capas del servidor


| Archivo propio | Papel en el recorrido |
| --- | --- |
| 04. SERVIDOR/EurekaBank.Api/Controladores/EurekaController.cs | Recibe las solicitudes HTTP y delega en la lógica. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/EurekaBankService.cs | Contiene lógica del servicio o coordinación de casos de uso. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/IEurekaBankService.cs | Contiene lógica del servicio o coordinación de casos de uso. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/IEurekaBankRepository.cs | Implementa persistencia y consultas. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/SqlEurekaBankRepository.cs | Implementa persistencia y consultas. |


Para seguir una operación, comenzar en la firma pública del contrato, identificar el método de servicio llamado y continuar hasta la consulta o transacción. Comprobar que la respuesta pública conserva los tipos que esperan los consumidores. Los errores de autorización y validación deben resolverse antes de registrar cambios en la base.


## 6 Contrato y ejemplos de comunicación

### 6.1 Autenticación y contexto de sesión

El usuario se autentica mediante su credencial y el servidor emite un token con duración de 20 minutos. Las operaciones protegidas utilizan ese token para recuperar el usuario y el código de cliente. La autorización no se concede por conocer un número de cuenta. La contraseña solo viaja durante el inicio de sesión; después se utiliza el token hasta cerrar la sesión o hasta su expiración.

```text
El contrato REST utiliza Authorization: Bearer <token> en consultas y operaciones. Un HTTP 200 debe interpretarse junto con el cuerpo: registrado=false o registrada=false indica un rechazo aunque el intercambio HTTP haya terminado correctamente.
```

### 6.2 Catálogo de operaciones


| Método y ruta relativa | Datos | Resultado |
| --- | --- | --- |
| POST /login | usuario, contrasena | autenticado y token |
| GET /cuentas | Authorization Bearer | Lista de cuentas |
| GET /movimientos?cuenta=... | Cuenta y Authorization | Lista de movimientos |
| POST /depositos | cuenta, importe | registrado |
| POST /retiros | cuenta, importe | registrado |
| POST /transferencias | cuentaOrigen, cuentaDestino, importe, claveOperacion | registrada |
| POST /logout | Authorization Bearer | JSON cerrada=true en Java; HTTP 204 en .NET |


```text
Las rutas son relativas a la base /api/eureka. El importe es un número JSON; el código de cuenta es una cadena. Los modelos principales de cuenta contienen número, moneda y saldo. REST Java añade monedaNombre a su respuesta de cuentas. No exigir igualdad literal de todos los campos entre variantes cuando sus DTO no son idénticos.
```

### 6.3 Ejemplo reproducible de autenticación y lectura

```text
$Base = 'http://127.0.0.1:5081/api/eureka'
$Credencial = Get-Credential -UserName MONSTER
$Body = @{ usuario=$Credencial.UserName; contrasena=$Credencial.GetNetworkCredential().Password } | ConvertTo-Json
$Login = Invoke-RestMethod ($Base + '/login') -Method Post `
 -ContentType 'application/json' -Body $Body
if (-not $Login.autenticado -or -not $Login.token) { throw 'Acceso rechazado' }
$Headers = @{ Authorization = 'Bearer ' + $Login.token }
$Cuentas = Invoke-RestMethod ($Base + '/cuentas') -Headers $Headers
$Cuentas
$Movimientos = Invoke-RestMethod ($Base + '/movimientos?cuenta=00100001') -Headers $Headers
$Movimientos
El código conserva el token en memoria y muestra solo cuentas y movimientos. Una consulta sin autorización debe rechazarse con HTTP 401. Si la API devuelve 404, revisar primero base y contexto; no atribuirlo a una contraseña incorrecta. La contraseña inválida puede expresarse mediante autenticado=false en una respuesta HTTP 200, según el controlador.
```

### 6.4 Depósito y retiro

Estas operaciones modifican datos. Antes de probarlas, registrar saldo y contador de la cuenta y usar una base de laboratorio. Enviar un importe positivo con hasta dos decimales, revisar el resultado y consultar movimientos. Una captura del formulario antes de pulsar el botón no acredita el registro. Un retiro requiere fondos suficientes y debe generar una salida; un depósito genera un ingreso.

```text
{
  "cuenta": "00100001",
  "importe": 1.00
}
Enviar el cuerpo a POST /depositos o POST /retiros, con Content-Type application/json y Authorization Bearer. La respuesta usa el campo registrado. Un 400 puede deberse al modelo de entrada; un resultado false puede corresponder a una regla de negocio.
```

### 6.5 Transferencias y clave de operación

La transferencia envía cuentas distintas y una clave UUID que identifica el intento. La clave se genera al iniciar una operación nueva y se conserva durante su reintento. El repositorio comprueba la combinación de usuario y clave para evitar una segunda ejecución equivalente. No usar una clave fija para todas las transferencias ni cambiarla automáticamente ante un timeout.

```text
{
  "cuentaOrigen": "00100001",
  "cuentaDestino": "CUENTA_DESTINO_DE_OCHO_DIGITOS",
  "importe": 1.00,
  "claveOperacion": "UUID_NUEVO_PARA_ESTA_OPERACION"
}
El cuerpo anterior documenta los campos; los textos en mayúsculas se sustituyen antes de enviarlo. Para SOAP se trasladan a los parámetros de transferir junto con el token. El destino debe existir, estar activo y tener la misma moneda. No se realiza conversión de soles a dólares. Las dos cuentas visibles del usuario de demostración tienen monedas diferentes, por lo que no permiten demostrar una transferencia exitosa entre ellas.
```

### 6.6 Interpretación de respuestas y cierre

En SOAP, las credenciales rechazadas pueden devolver un token vacío; una sesión no válida en una operación protegida genera un Fault. En REST, la falta de sesión se comunica mediante HTTP 401. La validación de campos y el rechazo de negocio pueden tener códigos diferentes entre Java y .NET: conservar siempre el cuerpo y el código durante el diagnóstico, ocultando los datos de autenticación.

REST Java devuelve 400 si el número de cuenta de la consulta de movimientos no tiene ocho caracteres. REST .NET normaliza y puede devolver una lista vacía para una cuenta inválida; además, ApiController puede rechazar modelos de entrada antes de llegar al método. No describir ambas variantes como si tuvieran exactamente la misma política de errores.

```text
Cerrar sesión revoca el token; no debe reutilizarse después. En REST .NET el cierre devuelve 204 sin cuerpo, por lo que un cliente que exija JSON en todas las respuestas produciría un error incorrecto. En Java REST se devuelve cerrada=true, y en SOAP se utiliza el resultado del método cerrarSesion.
```

## 7 Implementación de las reglas bancarias

### 7.1 Modelos y precisión de los datos

La cuenta se identifica con texto, su moneda y su saldo. Un movimiento vincula una cuenta con un número, una fecha, un tipo, una acción y un importe. Los modelos de transferencia añaden origen, destino y clave de operación. Estos objetos representan datos de intercambio o acceso; la autorización se resuelve en la sesión y el repositorio.

En Java se utiliza BigDecimal y en .NET decimal. Evitar convertir importes a float o double para calcular saldos. La normalización monetaria comprueba que se pueda expresar el valor con dos decimales; no debe redondearse silenciosamente un importe introducido con precisión excesiva para hacerlo pasar como válido. Los valores de cuenta se recortan según los validadores, pero no se convierten a enteros.

```text
Archivo fuente: 04. SERVIDOR/EurekaBank.Api/Modelos/OperacionesEureka.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public sealed class LoginRequest
{
    [Required, StringLength(30, MinimumLength = 1)]
    public string Usuario { get; init; } = string.Empty;
    [Required, StringLength(1024, MinimumLength = 1)]
    public string Contrasena { get; init; } = string.Empty;
}
public sealed class DepositoRequest
{
    [Required, StringLength(8, MinimumLength = 1)]
    public string Cuenta { get; init; } = string.Empty;
    public decimal Importe { get; init; }
}
public sealed record CredencialUsuario(string Hash, string? CodigoCliente);
public sealed record LoginResponse(bool Autenticado, string? Token);
public sealed record CuentaResponse(string Numero, string Moneda, decimal Saldo);
```

### 7.2 Servicio de negocio

El servicio separa el resultado de autorización de la validación de datos. Primero recupera la sesión; después normaliza cuenta e importe y llama al acceso a datos usando el código de cliente de esa sesión. Conservar ese orden evita que un cliente suplante la titularidad enviando otro identificador. El contrato adapta la salida a entero, objeto JSON o Fault según la operación.

```text
Archivo fuente: 04. SERVIDOR/EurekaBank.Api/Servicios/EurekaBankService.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public async Task<bool?> RegistrarDepositoAsync(
        string? token,
        string cuenta,
        decimal importe,
        CancellationToken cancellationToken)
    {
        if (!sesiones.TryObtener(token, out var sesion)) return null;
        var bits = decimal.GetBits(importe);
        var escala = (bits[3] >> 16) & 0x7F;
        var cuentaNormalizada = NormalizarCuenta(cuenta);
        if (cuentaNormalizada is null || importe <= 0m || importe > 9_999_999_999.99m || escala > 2)
        {
            return false;
        }
        return sesion.CodigoCliente is null
            ? false
            : await repositorio.RegistrarDepositoAsync(cuentaNormalizada, importe, sesion.CodigoCliente, cancellationToken);
    }
    public async Task<bool?> RegistrarRetiroAsync(
        string? token,
        string cuenta,
        decimal importe,
        CancellationToken cancellationToken)
    {
```

### 7.3 Validación de transferencias


| Regla | Comprobación | Consecuencia |
| --- | --- | --- |
| Identificadores | Ocho dígitos en origen y destino | Rechazo de formato incorrecto. |
| Cuentas distintas | Origen diferente al destino | No se genera una transferencia a la misma cuenta. |
| Importe | Mayor que cero y hasta 9999999999.99 | Rechazo de importe fuera de rango. |
| Decimales | Hasta dos posiciones aceptadas por el validador | Rechazo de precisión no admitida. |
| Clave | UUID válida; .NET rechaza Guid.Empty | Identificación del intento de transferencia. |
| Titularidad | Origen asociado al cliente autenticado | No operar una cuenta ajena como origen. |
| Estado y moneda | Cuentas activas y moneda compatible | No convertir moneda ni operar cuentas inhabilitadas. |
| Fondos | Saldo de origen suficiente | No permitir saldo negativo por esta operación. |


```text
Archivo fuente: 04. SERVIDOR/EurekaBank.Api/Servicios/TransferenciaValidator.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public static partial class TransferenciaValidator
{
    private const decimal ImporteMaximo = 9_999_999_999.99m;
    [GeneratedRegex("^[0-9]{8}$", RegexOptions.CultureInvariant)]
    private static partial Regex CuentaRegex();
    public static bool TryValidate(TransferenciaRequest? solicitud, out TransferenciaRequest normalizada)
    {
        normalizada = null!;
        if (solicitud is null || solicitud.ClaveOperacion == Guid.Empty
            || solicitud.Importe <= 0m || solicitud.Importe > ImporteMaximo
            || decimal.Round(solicitud.Importe, 2) != solicitud.Importe)
            return false;
        var origen = solicitud.CuentaOrigen?.Trim();
        var destino = solicitud.CuentaDestino?.Trim();
        if (origen is null || destino is null || !CuentaRegex().IsMatch(origen)
            || !CuentaRegex().IsMatch(destino) || origen == destino)
            return false;
        normalizada = solicitud with { CuentaOrigen = origen, CuentaDestino = destino };
        return true;
    }
}
```

La coincidencia de forma entre validadores no garantiza una equivalencia absoluta de todos los casos límite. Por ejemplo, el validador Java analiza la cadena con UUID.fromString, mientras .NET comprueba explícitamente la GUID vacía. Los casos de borde deben verificarse contra cada implementación y no deducirse solamente del aspecto de la interfaz.

### 7.4 Atomicidad y acceso concurrente

El depósito y el retiro deben actualizar el saldo y registrar el movimiento dentro de una misma transacción. Si falla cualquiera de esos pasos, se revierte el cambio. El retiro comprueba el saldo bajo las condiciones de bloqueo de la operación, para que dos solicitudes simultáneas no consuman el mismo saldo disponible.

El repositorio SQL Server inicia transacciones con aislamiento Serializable y emplea UPDLOCK y HOLDLOCK en las lecturas de actualización. Los parámetros SqlCommand especifican valores por separado del SQL. El repositorio registra el resultado y confirma la transacción o revierte los cambios al fallar.

```text
Archivo fuente: 04. SERVIDOR/EurekaBank.Api/Servicios/SqlEurekaBankRepository.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public async Task<bool> TransferirAsync(
        string usuario,
        string codigoCliente,
        TransferenciaRequest solicitud,
        CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var transaction = (SqlTransaction)await connection.BeginTransactionAsync(
            IsolationLevel.Serializable, cancellationToken);
        try
        {
            await using (var existenteCommand = new SqlCommand(
                "SELECT chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe " +
                "FROM dbo.Transferencias WITH (UPDLOCK, HOLDLOCK) " +
                "WHERE usuario = @usuario AND clave_operacion = @clave;", connection, transaction))
            {
                existenteCommand.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
                existenteCommand.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = solicitud.ClaveOperacion;
                await using var reader = await existenteCommand.ExecuteReaderAsync(cancellationToken);
                if (await reader.ReadAsync(cancellationToken))
                {
                    var repetida = reader.GetString(0).TrimEnd() == solicitud.CuentaOrigen
                        && reader.GetString(1).TrimEnd() == solicitud.CuentaDestino
                        && reader.GetDecimal(2) == solicitud.Importe;
                    await reader.DisposeAsync();
                    await transaction.CommitAsync(cancellationToken);
                    return repetida;
                }
```

### 7.5 Idempotencia y conciliación

Transferencias registra la relación entre usuario y clave de operación. Cuando se repite una solicitud con esa combinación, el repositorio consulta el registro existente y contrasta el intento. La restricción única de la base forma parte de la garantía; una validación solo en memoria no bastaría frente a reinicios o procesos concurrentes.

Una transferencia produce movimientos relacionados con su identificador: salida de origen y entrada de destino. La conciliación debe revisar el registro de Transferencias, ambos saldos y ambos movimientos, no solo una notificación visual. Un timeout del cliente deja un resultado desconocido hasta consultarlo; no demuestra que el servidor revirtiera la transacción.

### 7.6 Sesiones, hashes y límites del laboratorio

Las sesiones se guardan en memoria y caducan a los 20 minutos. Reiniciar el servidor invalida los tokens existentes y obliga a iniciar sesión nuevamente. La vinculación de Credenciales con Cliente es necesaria para recuperar cuentas; una credencial válida sin asociación no concede una cuenta automáticamente.

Los verificadores de contraseña utilizan PBKDF2 con sal y comparación del resultado. El repositorio también contiene compatibilidad específica con credenciales de demostración. Esa compatibilidad debe revisarse antes de reutilizar el sistema fuera del laboratorio: el manual documenta el código existente y no atribuye a estas rutinas una política de producción que no esté implementada.

## 8 Cliente escritorio

### 8.1 Estructura y responsabilidad

```text
El módulo 04. CLIESC contiene la interfaz escritorio. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
Este cliente utiliza componentes de 04. COMPARTIDO. Las dependencias ProjectReference se restauran al construir su csproj, por lo que no se necesita copiar DLL manualmente. La configuración y el consumidor compartido se explican una sola vez; la integración específica se detalla a continuación.
```

### 8.2 Construcción y configuración

```text
$env:EUREKABANK_REST_DOTNET_URL = 'http://127.0.0.1:5081/'
$ClienteProyecto = Join-Path $Proyecto '04. CLIESC/EurekaBank.ClienteEscritorio.csproj'
dotnet restore $ClienteProyecto
dotnet build $ClienteProyecto --no-restore
dotnet run --project $ClienteProyecto --no-launch-profile
```

WPF necesita Windows y se construye para el framework windows indicado en el proyecto. La ventana enlaza eventos con el controlador y presenta mensajes después de la llamada asíncrona. No bloquear el hilo de la vista esperando red o base de datos.

### 8.3 Controlador y navegación

```text
Archivo fuente: 04. CLIESC/MainWindow.xaml.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public partial class MainWindow : Window
{
    private readonly EurekaBankController controlador;
    public MainWindow(EurekaBankController controlador)
    {
        InitializeComponent();
        this.controlador = controlador;
    }
    private async void IniciarSesion_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            if (!await controlador.IniciarSesionAsync(UsuarioBox.Text.Trim(), ContrasenaBox.Password))
            {
                Mensaje("Credenciales incorrectas o cuenta sin asociación habilitada.");
                return;
            }
            LoginPanel.Visibility = Visibility.Collapsed;
            BancoPanel.Visibility = Visibility.Visible;
            SaludoText.Text = $"Bienvenido, {controlador.UsuarioActivo}";
```

La navegación debe distinguir acceso, consulta, preparación de una operación, resultado y salida. Una excepción de red deja un error de comunicación y no debe convertirse en una confirmación bancaria. Si la sesión expira, limpiar el estado de autorización y solicitar un nuevo acceso; no conservar un selector con cuentas como prueba de que el token sigue vigente.

### 8.4 Recorrido específico del cliente

1. Abrir la ventana de escritorio y comprobar que el formulario de acceso muestra EurekaBank y los campos Usuario y Contraseña.
2. Introducir las credenciales configuradas en el laboratorio y pulsar Iniciar sesión. Ante rechazo, permanecer en acceso y revisar el mensaje; una ventana abierta no acredita una sesión.
3. Seleccionar una cuenta autorizada antes de abrir movimientos u operaciones. Conservar el número como texto y comprobar qué cuenta queda activa.
4. Abrir la acción bancaria deseada, completar los campos visibles y revisar origen, destino e importe antes del envío. Registrar la respuesta y volver a consultar si existe duda de confirmación.
5. Cerrar sesión y comprobar que se vuelve al formulario de acceso.

### 8.5 Aspectos que deben mantenerse

Al modificar esta interfaz, conservar la autorización en el servidor, la representación textual de la cuenta y el tratamiento decimal del importe. Revisar el consumidor cuando cambia un campo del contrato. Después de una operación confirmada, actualizar la consulta de cuentas y movimientos para que la pantalla no conserve un saldo anterior. La clave de transferencia debe mantenerse durante un reintento del mismo intento y renovarse al iniciar una transferencia distinta.

### 8.6 Construcción e integración desde los archivos reales


| Elemento | Archivo del proyecto | Responsabilidad |
| --- | --- | --- |
| Descriptor | 04. CLIESC/EurekaBank.ClienteEscritorio.csproj | Define plataforma, dependencias y proceso de compilación. |
| Vista o entrada | 04. CLIESC/MainWindow.xaml.cs | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLIESC/MainWindow.xaml.cs | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. COMPARTIDO/Servicios/EurekaBankApiClient.cs | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
dotnet restore "04. CLIESC/EurekaBank.ClienteEscritorio.csproj"
dotnet build "04. CLIESC/EurekaBank.ClienteEscritorio.csproj"
dotnet run --project "04. CLIESC/EurekaBank.ClienteEscritorio.csproj"
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 8.7 Evidencia visual y relación con el procedimiento


![Cliente escritorio de RESTful .NET: pantalla de acceso del grupo 09](<../../../capturas/gr09-documentacion/tg-1-4/desktop-login-current.png>)

Figura: Cliente escritorio de RESTful .NET: pantalla de acceso del grupo 09.

Una vista de acceso documenta los campos y la identidad visual del cliente. Para acreditar una operación monetaria se requiere registrar su respuesta y comprobar la persistencia en la base.

### 8.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 8.9 Lectura del código de interacción

Archivo de referencia: [04. CLIESC/MainWindow.xaml.cs](<../../04. CLIESC/MainWindow.xaml.cs>).

Métodos declarados que permiten localizar las acciones de la interfaz: `MainWindow_SizeChanged`, `IniciarSesion_Click`, `RefrescarCuentas`, `ListaTarjetasCuentas_SelectionChanged`, `CuentaDestinoBox_SelectionChanged`, `ActualizarCuentasDestino`, `ActualizarResumenTransferencia`, `Consultar_Click`, `ConsultarAsync`, `Depositar_Click`, `Retirar_Click`, `Transferir_Click`, `ValidarImporte`, `MostrarMensaje`, `CerrarSesion_Click`.

El siguiente método se reproduce completo desde el archivo para mostrar el paso de la acción de acceso hacia la lógica del cliente. Leer sus llamadas y sus ramas de error junto con el consumidor indicado en la tabla de componentes.

```csharp
private async void IniciarSesion_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            if (!await controlador.IniciarSesionAsync(UsuarioBox.Text.Trim(), ContrasenaBox.Password))
            {
                MensajeLogin.Text = "Credenciales incorrectas o cuenta sin asociación habilitada.";
                return;
            }

            LoginPanel.Visibility = Visibility.Collapsed;
            BancoPanel.Visibility = Visibility.Visible;
            SaludoText.Text = $"Sesión de {controlador.UsuarioActivo}";
            ContrasenaBox.Clear();
            MensajeLogin.Text = string.Empty;

            RefrescarCuentas();
            if (controlador.Cuentas.Count == 0)
            {
                MostrarMensaje("No tiene cuentas activas asignadas.", true);
            }
        }
        catch (HttpRequestException)
        {
            MensajeLogin.Text = "No se pudo contactar la API. Revise el servicio EurekaBank.";
        }
    }
```

Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. COMPARTIDO/Servicios/EurekaBankApiClient.cs](<../../04. COMPARTIDO/Servicios/EurekaBankApiClient.cs>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.


## 9 Cliente consola

### 9.1 Estructura y responsabilidad

```text
El módulo 04. CLICON contiene la interfaz consola. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
Este cliente utiliza componentes de 04. COMPARTIDO. Las dependencias ProjectReference se restauran al construir su csproj, por lo que no se necesita copiar DLL manualmente. La configuración y el consumidor compartido se explican una sola vez; la integración específica se detalla a continuación.
```

### 9.2 Construcción y configuración

```text
$env:EUREKABANK_REST_DOTNET_URL = 'http://127.0.0.1:5081/'
$ClienteProyecto = Join-Path $Proyecto '04. CLICON/EurekaBank.ClienteConsola.csproj'
dotnet restore $ClienteProyecto
dotnet build $ClienteProyecto --no-restore
dotnet run --project $ClienteProyecto --no-launch-profile
```

La consola necesita una entrada interactiva para las credenciales y las opciones del menú. Ejecutarla desde una terminal disponible, no como un proceso que pierda su entrada estándar. La presencia de un método en el consumidor no implica que tenga una opción en el menú.

### 9.3 Controlador y navegación

```text
Archivo fuente: 04. CLICON/Vistas/MenuPrincipal.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
using System.Globalization;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Modelos;
namespace EurekaBank.ClienteConsola.Vistas;
public sealed class MenuPrincipal(EurekaBankController controlador)
{
    public async Task EjecutarAsync()
    {
        Console.WriteLine("MONSTER · BANCA");
        Console.WriteLine("EurekaBank · Banca personal");
        Console.WriteLine("Acceso seguro a sus cuentas");
        Console.WriteLine();
        while (true)
        {
            if (!controlador.SesionActiva && !await IniciarSesionAsync())
            {
                return;
            }
            Console.WriteLine($"\nSesión: {controlador.UsuarioActivo}");
            Console.WriteLine("1. Consultar movimientos");
            Console.WriteLine("2. Registrar depósito");
```

La navegación debe distinguir acceso, consulta, preparación de una operación, resultado y salida. Una excepción de red deja un error de comunicación y no debe convertirse en una confirmación bancaria. Si la sesión expira, limpiar el estado de autorización y solicitar un nuevo acceso; no conservar un selector con cuentas como prueba de que el token sigue vigente.

### 9.4 Recorrido específico del cliente

1. Iniciar la aplicación de consola desde su módulo y esperar la solicitud de usuario; escribir la contraseña en el mecanismo que utiliza esa consola.
2. Tras autenticarse, leer el listado de cuentas y elegir una opción existente. No escribir los números de cuenta como valores numéricos que pierdan ceros.
3. Elegir la opción de consultar movimientos y observar la cuenta activa. Utilizar las opciones del menú realmente impreso para depósito, retiro o transferencia.
4. Escribir el importe y, si corresponde, la cuenta destino en los prompts de la operación. Revisar el mensaje devuelto antes de repetir una solicitud.
5. Usar la opción de volver para seleccionar otra cuenta y la opción de cerrar sesión para terminar el contexto autenticado.

### 9.5 Aspectos que deben mantenerse

Al modificar esta interfaz, conservar la autorización en el servidor, la representación textual de la cuenta y el tratamiento decimal del importe. Revisar el consumidor cuando cambia un campo del contrato. Después de una operación confirmada, actualizar la consulta de cuentas y movimientos para que la pantalla no conserve un saldo anterior. La clave de transferencia debe mantenerse durante un reintento del mismo intento y renovarse al iniciar una transferencia distinta.

### 9.6 Construcción e integración desde los archivos reales


| Elemento | Archivo del proyecto | Responsabilidad |
| --- | --- | --- |
| Descriptor | 04. CLICON/EurekaBank.ClienteConsola.csproj | Define plataforma, dependencias y proceso de compilación. |
| Vista o entrada | 04. CLICON/Program.cs | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLICON/Program.cs | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. COMPARTIDO/Servicios/EurekaBankApiClient.cs | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
dotnet restore "04. CLICON/EurekaBank.ClienteConsola.csproj"
dotnet build "04. CLICON/EurekaBank.ClienteConsola.csproj"
dotnet run --project "04. CLICON/EurekaBank.ClienteConsola.csproj"
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 9.7 Evidencia visual y relación con el procedimiento


![Cliente consola de RESTful .NET: pantalla de acceso del grupo 09](<../../../capturas/gr09-documentacion/tg-1-4/console-login.png>)

Figura: Cliente consola de RESTful .NET: pantalla de acceso del grupo 09.

Una vista de acceso documenta los campos y la identidad visual del cliente. Para acreditar una operación monetaria se requiere registrar su respuesta y comprobar la persistencia en la base.

### 9.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 9.9 Lectura del código de interacción

Archivo de referencia: [04. CLICON/Program.cs](<../../04. CLICON/Program.cs>).


Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. COMPARTIDO/Servicios/EurekaBankApiClient.cs](<../../04. COMPARTIDO/Servicios/EurekaBankApiClient.cs>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.


## 10 Cliente web

### 10.1 Estructura y responsabilidad

```text
El módulo 04. CLIWEB contiene la interfaz web. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
Este cliente utiliza componentes de 04. COMPARTIDO. Las dependencias ProjectReference se restauran al construir su csproj, por lo que no se necesita copiar DLL manualmente. La configuración y el consumidor compartido se explican una sola vez; la integración específica se detalla a continuación.
```

### 10.2 Construcción y configuración

```text
$env:EUREKABANK_REST_DOTNET_URL = 'http://127.0.0.1:5081/'
$WebProyecto = Join-Path $Proyecto '04. CLIWEB/EurekaBank.ClienteWeb.csproj'
dotnet restore $WebProyecto
dotnet run --project $WebProyecto --no-launch-profile --urls http://127.0.0.1:5181
```

El cliente web utiliza ASP.NET Core MVC. El navegador llama al sitio y el controlador realiza la comunicación con el servicio. El token se conserva en la sesión del sitio. En SOAP .NET, HomeController consume IEurekaSoapClient directamente; en REST .NET, CuentaController utiliza los servicios registrados por Program. No asumir que todos los clientes usan la misma clase de controlador.

Los formularios deben conservar los tokens antifalsificación que emite el sitio. Un POST directo al sitio web sin esos campos puede rechazarse aunque el servicio bancario esté activo. Para probar el contrato bancario sin el formulario, utilizar el endpoint SOAP o REST de la sección 6, no las acciones del sitio MVC.

### 10.3 Controlador y navegación

```text
Archivo fuente: 04. CLIWEB/Controllers/CuentaController.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public sealed class CuentaController(IEurekaBankService servicio) : Controller
{
    [HttpGet]
    public IActionResult Login() => ExigirSesion()
        ? RedirectToAction(nameof(Index))
        : View(new LoginViewModel());
    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(LoginViewModel modelo)
    {
        if (!ModelState.IsValid) return View(modelo);
        try
        {
            var respuesta = await servicio.IniciarSesionAsync(modelo.Usuario, modelo.Contrasena);
            if (!respuesta.Autenticado || string.IsNullOrWhiteSpace(respuesta.Token))
            {
                ModelState.AddModelError(string.Empty, "Credenciales incorrectas o cuenta sin asociación habilitada.");
                return View(modelo);
            }
            HttpContext.Session.SetString("usuario", modelo.Usuario);
```

La navegación debe distinguir acceso, consulta, preparación de una operación, resultado y salida. Una excepción de red deja un error de comunicación y no debe convertirse en una confirmación bancaria. Si la sesión expira, limpiar el estado de autorización y solicitar un nuevo acceso; no conservar un selector con cuentas como prueba de que el token sigue vigente.

### 10.4 Recorrido específico del cliente

1. Iniciar el módulo web y abrir su ruta de acceso en el navegador. La URL de la web y la del servicio son configuraciones diferentes.
2. Completar Usuario y Contraseña y enviar el formulario. La aplicación web consume el servicio y conserva su contexto de sesión del lado correspondiente.
3. Seleccionar una cuenta desde el menú de cuentas disponible y abrir sus movimientos. Una captura de menú acredita navegación, no una operación monetaria.
4. Abrir Depósito o Transferencia, completar los campos y observar la validación del formulario. Para acreditar una operación, conservar además la respuesta y su comprobación en la base.
5. Cerrar sesión y comprobar que una ruta protegida requiere autenticación otra vez.

### 10.5 Aspectos que deben mantenerse

Al modificar esta interfaz, conservar la autorización en el servidor, la representación textual de la cuenta y el tratamiento decimal del importe. Revisar el consumidor cuando cambia un campo del contrato. Después de una operación confirmada, actualizar la consulta de cuentas y movimientos para que la pantalla no conserve un saldo anterior. La clave de transferencia debe mantenerse durante un reintento del mismo intento y renovarse al iniciar una transferencia distinta.

### 10.6 Construcción e integración desde los archivos reales


| Elemento | Archivo del proyecto | Responsabilidad |
| --- | --- | --- |
| Descriptor | 04. CLIWEB/EurekaBank.ClienteWeb.csproj | Define plataforma, dependencias y proceso de compilación. |
| Vista o entrada | 04. CLIWEB/Controllers/CuentaController.cs | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLIWEB/Controllers/CuentaController.cs | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. COMPARTIDO/Servicios/EurekaBankApiClient.cs | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
dotnet restore "04. CLIWEB/EurekaBank.ClienteWeb.csproj"
dotnet build "04. CLIWEB/EurekaBank.ClienteWeb.csproj"
dotnet run --project "04. CLIWEB/EurekaBank.ClienteWeb.csproj"
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 10.7 Evidencia visual y relación con el procedimiento


![Cliente web de RESTful .NET: pantalla de acceso del grupo 09](<../../../capturas/gr09-documentacion/tg-1-4/web-login-current.png>)

Figura: Cliente web de RESTful .NET: pantalla de acceso del grupo 09.




Una vista de acceso documenta los campos y la identidad visual del cliente. Para acreditar una operación monetaria se requiere registrar su respuesta y comprobar la persistencia en la base.

### 10.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 10.9 Lectura del código de interacción

Archivo de referencia: [04. CLIWEB/Controllers/CuentaController.cs](<../../04. CLIWEB/Controllers/CuentaController.cs>).

Métodos declarados que permiten localizar las acciones de la interfaz: `CuentaController`, `Login`, `Index`, `Movimientos`, `Depositar`, `Retirar`, `Transferir`, `Logout`, `ExigirSesion`, `CargarCuentasAsync`, `Expirada`, `Token`, `CuentaValida`, `ImporteValido`.

El siguiente método se reproduce completo desde el archivo para mostrar el paso de la acción de acceso hacia la lógica del cliente. Leer sus llamadas y sus ramas de error junto con el consumidor indicado en la tabla de componentes.

```csharp
public IActionResult Login() => ExigirSesion()
        ? RedirectToAction(nameof(Index))
        : View(new LoginViewModel());

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(LoginViewModel modelo)
    {
        if (!ModelState.IsValid) return View(modelo);

        try
        {
            var respuesta = await servicio.IniciarSesionAsync(modelo.Usuario, modelo.Contrasena);
            if (!respuesta.Autenticado || string.IsNullOrWhiteSpace(respuesta.Token))
            {
                ModelState.AddModelError(string.Empty, "Credenciales incorrectas o cuenta sin asociación habilitada.");
                return View(modelo);
            }

            HttpContext.Session.SetString("usuario", modelo.Usuario.Trim());
            HttpContext.Session.SetString("token", respuesta.Token);
            return RedirectToAction(nameof(Index));
        }
        catch (HttpRequestException)
        {
            ModelState.AddModelError(string.Empty, "No se pudo contactar la API.");
            return View(modelo);
        }
    }
```

Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. COMPARTIDO/Servicios/EurekaBankApiClient.cs](<../../04. COMPARTIDO/Servicios/EurekaBankApiClient.cs>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.


## 11 Cliente móvil

### 11.1 Estructura y responsabilidad

```text
El módulo 04. CLIMOV contiene la interfaz móvil. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
Este cliente utiliza componentes de 04. COMPARTIDO. Las dependencias ProjectReference se restauran al construir su csproj, por lo que no se necesita copiar DLL manualmente. La configuración y el consumidor compartido se explican una sola vez; la integración específica se detalla a continuación.
```

### 11.2 Construcción y configuración

```text
$MovilProyecto = Join-Path $Proyecto '04. CLIMOV/EurekaBank.ClienteMovil.csproj'
dotnet workload list
dotnet restore $MovilProyecto
dotnet build $MovilProyecto -f net10.0-android -t:SignAndroidPackage -p:EmbedAssembliesIntoApk=true -p:AndroidPackageFormats=apk
# Revisar la APK generada y utilizar el dispositivo Android de pruebas.
# La instalación debe corresponder a su arquitectura y configuración.
```

La opción EmbedAssembliesIntoApk incluye los ensamblados para que una APK copiada manualmente no dependa del mecanismo de despliegue rápido del IDE. Una compilación correcta no garantiza que la aplicación inicie: comprobar su proceso y logcat. Si la aplicación se cierra al iniciar, revisar el tema Android, la arquitectura y la disponibilidad de ensamblados; contrastar el estado observado con las capturas propias del recorrido descrito más adelante.

```text
MauiProgram propone http://10.0.2.2:5081/ para Android y registra HttpClient, consumidor, servicio y controlador. La variable del sistema anfitrión no está disponible automáticamente dentro de la APK; revisar la configuración realmente utilizada en el dispositivo antes de atribuir el fallo a la API.
```

### 11.3 Controlador y navegación

```text
Archivo fuente: 04. CLIMOV/MainPage.xaml.cs. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public partial class MainPage : ContentPage
{
    private readonly EurekaBankController controlador;
    public MainPage(EurekaBankController controlador)
    {
        InitializeComponent();
        this.controlador = controlador;
    }
    private async void IniciarSesion_Click(object sender, EventArgs e)
    {
        try
        {
            if (!await controlador.IniciarSesionAsync(UsuarioEntry.Text?.Trim() ?? string.Empty,
                    ContrasenaEntry.Text ?? string.Empty))
            {
                MostrarMensaje("Credenciales incorrectas o cuenta sin asociación habilitada.");
                return;
            }
            LoginPanel.IsVisible = false;
            BancoPanel.IsVisible = true;
```

La navegación debe distinguir acceso, consulta, preparación de una operación, resultado y salida. Una excepción de red deja un error de comunicación y no debe convertirse en una confirmación bancaria. Si la sesión expira, limpiar el estado de autorización y solicitar un nuevo acceso; no conservar un selector con cuentas como prueba de que el token sigue vigente.

### 11.4 Recorrido específico del cliente

1. Instalar la aplicación Android de esta variante y abrirla en un emulador o dispositivo. Comprobar la dirección del servidor; localhost dentro de Android es el propio dispositivo.
2. Autenticarse y seleccionar una cuenta del usuario. El menú debe mostrar la cuenta activa antes de una consulta u operación.
3. Consultar movimientos y revisar los resultados de la cuenta elegida; comprobar el estado de carga y los mensajes de conectividad.
4. Abrir depósito o transferencia y completar únicamente los campos solicitados por la pantalla. En un formulario sin confirmar, describir la captura como preparación de la operación.
5. Volver al menú o cambiar de cuenta según la navegación visible. Cerrar sesión y verificar el regreso a acceso.

### 11.5 Aspectos que deben mantenerse

Al modificar esta interfaz, conservar la autorización en el servidor, la representación textual de la cuenta y el tratamiento decimal del importe. Revisar el consumidor cuando cambia un campo del contrato. Después de una operación confirmada, actualizar la consulta de cuentas y movimientos para que la pantalla no conserve un saldo anterior. La clave de transferencia debe mantenerse durante un reintento del mismo intento y renovarse al iniciar una transferencia distinta.

### 11.6 Construcción e integración desde los archivos reales


| Elemento | Archivo del proyecto | Responsabilidad |
| --- | --- | --- |
| Descriptor | 04. CLIMOV/EurekaBank.ClienteMovil.csproj | Define plataforma, dependencias y proceso de compilación. |
| Vista o entrada | 04. CLIMOV/MainPage.xaml.cs | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLIMOV/MainPage.xaml.cs | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. COMPARTIDO/Servicios/EurekaBankApiClient.cs | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
dotnet restore "04. CLIMOV/EurekaBank.ClienteMovil.csproj"
dotnet build "04. CLIMOV/EurekaBank.ClienteMovil.csproj"
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 11.7 Evidencia visual y relación con el procedimiento


![Cliente móvil RESTful .NET: formulario de acceso actual GR09](<../../../capturas/gr09-documentacion/tg-1-4/mobile-login-current.png>)

Figura: Cliente móvil RESTful .NET: formulario de acceso actual GR09.

Esta imagen se obtuvo abriendo la aplicación compilada de la variante en el emulador. Muestra el acceso y sus controles; no acredita una sesión ni una transacción. La navegación por cuentas y operaciones se describe en el procedimiento y en el código de interacción del capítulo.

### 11.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 11.9 Lectura del código de interacción

Archivo de referencia: [04. CLIMOV/MainPage.xaml.cs](<../../04. CLIMOV/MainPage.xaml.cs>).

Métodos declarados que permiten localizar las acciones de la interfaz: `MainPage`, `IniciarSesion_Click`, `RenderizarTarjetasCuentas`, `SeleccionarCuenta`, `CambiarCuenta_Click`, `Consultar_Click`, `CargarMovimientosAsync`, `Depositar_Click`, `Retirar_Click`, `Transferir_Click`, `RecargarYActualizarCuentaActivaAsync`, `CerrarSesion_Click`, `MostrarMensaje`, `OnBackButtonPressed`, `MostrarLoginPorCaducidad`.

El siguiente método se reproduce completo desde el archivo para mostrar el paso de la acción de acceso hacia la lógica del cliente. Leer sus llamadas y sus ramas de error junto con el consumidor indicado en la tabla de componentes.

```csharp
private async void IniciarSesion_Click(object sender, EventArgs e)
    {
        try
        {
            if (!await controlador.IniciarSesionAsync(UsuarioEntry.Text?.Trim() ?? string.Empty,
                    ContrasenaEntry.Text ?? string.Empty))
            {
                MostrarMensaje("Credenciales incorrectas o cuenta sin asociación habilitada.");
                return;
            }

            LoginPanel.IsVisible = false;
            PanelOperacionesCuenta.IsVisible = false;
            PanelSeleccionCuentas.IsVisible = true;
            SaludoLabel.Text = $"Bienvenido/a, {controlador.UsuarioActivo}";
            MostrarMensaje(string.Empty);
            RenderizarTarjetasCuentas();
        }
        catch (HttpRequestException)
        {
            MostrarMensaje("No se pudo contactar la API. Revise EUREKABANK_REST_DOTNET_URL.");
        }
    }
```

Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. COMPARTIDO/Servicios/EurekaBankApiClient.cs](<../../04. COMPARTIDO/Servicios/EurekaBankApiClient.cs>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.

Para Android, revisar además el manifiesto y la configuración de red del módulo. Los permisos y la dirección del servidor deben permitir que el proceso móvil alcance el servicio; un APK instalado puede mostrar la interfaz sin que la comunicación esté disponible.


## 12 Pruebas y criterios de aceptación

### 12.1 Preparar una ejecución reproducible

Registrar la variante, revisión de código, fecha, endpoint, motor y cuenta usada. Verificar el estado de los datos antes de una prueba monetaria. Las cuentas 00100001 y 00100002 del usuario de demostración pertenecen a monedas distintas; sirven para comprobar la validación de moneda y no para afirmar una transferencia exitosa entre ellas.

Una prueba debe describir entrada, acción y resultado observable. La evidencia puede ser una respuesta de API, un registro del servidor o una consulta de la base. La captura de pantalla debe añadir información que esos datos no expliquen ya; repetir el mismo recorrido de consola en cada caso no genera pruebas nuevas.

### 12.2 Prueba de contrato sin registro monetario

```text
El script scripts/verify_manual_contracts.py autentica, consulta cuentas y movimientos, envía una transferencia con origen igual al destino y verifica que los saldos permanezcan iguales. Después cierra la sesión. El caso de transferencia usa deliberadamente un dato que el validador rechaza antes de modificar cuentas. No se ejecuta un depósito ni un retiro para obtener un resultado positivo artificial.
python --version
python scripts/verify_manual_contracts.py
```

La siguiente tabla contiene los resultados realmente observados en la revisión de esta variante. Las claves y tokens no se guardan en el registro público. Los códigos HTTP se conservan para distinguir el rechazo SOAP de la respuesta REST.


| Caso ejecutado | HTTP | Resultado observado |
| --- | --- | --- |
| Consulta sin sesión válida | 401 | Rechazada |
| Crear sesión | 200 | Token recibido y oculto |
| Consultar cuentas | 200 | Lista con cuentas |
| Consultar movimientos | 200 | Respuesta recibida |
| Transferencia con origen igual al destino | 200 | registrada=false |
| Comprobar saldos tras rechazo | 200 | Sin cambio |
| Cerrar sesión | 204 | Sesión cerrada |


```text
El registro reproducible está en capturas/manual-completion/contract-verification.json. Estos resultados acreditan la consulta y el rechazo seguro indicado; no acreditan una transferencia exitosa ni un arranque estable del móvil REST .NET. Los casos monetarios positivos de la matriz siguiente son procedimientos de aceptación que deben ejecutarse en una base de laboratorio cuando se necesite esa cobertura.
```

### 12.3 Matriz de pruebas funcionales


| ID y operación | Entrada o condición | Resultado que debe comprobarse |
| --- | --- | --- |
| P01 Acceso válido | Credencial local vinculada a Cliente | Token y cuentas del cliente; sin mostrar secretos. |
| P02 Acceso inválido | Contraseña incorrecta | No se crea sesión operativa. |
| P03 Sesión ausente | Consulta protegida sin token válido | Fault o 401; no se devuelven cuentas ajenas. |
| P04 Consulta | Cuenta propia activa | Movimientos autorizados con estructura correcta. |
| P05 Cuenta ajena | Número existente de otro cliente | No se obtiene acceso por cambiar el campo de cuenta. |
| P06 Depósito | Cuenta propia e importe positivo | Resultado confirmado, saldo aumentado y un movimiento de ingreso. |
| P07 Depósito inválido | Importe cero, negativo o precisión excesiva | Rechazo y estado persistido sin cambio. |
| P08 Retiro | Cuenta propia con fondos suficientes | Saldo reducido y movimiento de salida. |
| P09 Retiro sin fondos | Importe mayor al saldo | Rechazo y ausencia de movimiento confirmado. |
| P10 Origen igual a destino | Misma cuenta en ambos campos | Rechazo antes del registro. |
| P11 Monedas diferentes | Origen y destino de monedas distintas | Rechazo sin conversión automática. |
| P12 Transferencia válida | Cuentas activas de igual moneda y origen autorizado | Dos movimientos relacionados y saldos conciliados. |
| P13 Reintento | Repetir un intento con su misma clave | No crear una segunda transferencia monetaria. |
| P14 Cierre y caducidad | Cerrar sesión o usar token vencido | Solicitar autenticación al volver a consultar. |
| P15 Indisponibilidad | Servicio detenido durante prueba controlada | Mensaje de comunicación; no afirmar operación exitosa. |


### 12.4 Comprobar una operación en la BDD

Antes de enviar un depósito o retiro, consultar saldo y contador de la cuenta. Después de una confirmación, repetir la consulta y revisar el movimiento nuevo. Para transferencias, incluir también la cuenta destino y el registro de Transferencias. Una respuesta de rechazo debe conservar los saldos originales; no basta con que el mensaje tenga color de error.

```text
SELECT chr_cuencodigo, dec_cuensaldo, int_cuencontmov
FROM Cuenta WHERE chr_cuencodigo IN ('00100001','00100002');
SELECT TOP 5 chr_cuencodigo, int_movinumero, chr_tipocodigo, dec_moviimporte
FROM Movimiento WHERE chr_cuencodigo='00100001'
ORDER BY int_movinumero DESC;
```

Consulta de lectura realizada sobre el estado existente. Los movimientos visibles pueden ser anteriores a la verificación del contrato; su presencia no convierte un formulario posterior en una ejecución confirmada.

### 12.5 Pruebas de código y controles previos a entregar

Revisar las pruebas presentes en el módulo antes de ejecutarlas. En REST Java, el servidor incluye pruebas de validación de transferencias y cuentas asignadas; en SOAP Java existen pruebas del cliente de escritorio. Conservar la salida del runner correspondiente y el nombre del módulo. Un build con omisión de tests no se debe reportar como una ejecución de pruebas.

No se presupone la existencia de un proyecto de pruebas .NET de EurekaBank si el árbol no lo declara. Construir el csproj verifica compilación, pero la aceptación de comportamiento se apoya en las pruebas de contrato y la matriz funcional. Las pruebas de BanQuito pertenecen a un dominio distinto.

```text
Los scripts históricos test_soap_java.py, test_soap_dotnet.py, test_rest_java.py y test_rest_dotnet.py incluyen operaciones que registran retiros. No utilizarlos como una comprobación inocua de disponibilidad ni asumir que test_all_java.py deja saldos intactos. Leerlos, preparar datos de laboratorio y registrar sus efectos si se decide usarlos.
```

Antes de entregar, comprobar que la URL y el puerto del manual correspondan al código, que cada captura tenga una función identificable, que las interfaces sean nuestras y que ninguna instrucción remita a una carpeta de otro perfil Windows. Ejecutar al menos el acceso, una consulta, el rechazo de un caso inválido y el cierre en cada variante.

## 13 Operación y mantenimiento

### 13.1 Orden de arranque y apagado

Arrancar primero el motor de base de datos y esperar su disponibilidad. Iniciar después el servicio y comprobar una consulta. Finalmente abrir los clientes. Para apagar, cerrar las sesiones y los clientes, detener los procesos de aplicación seleccionados y detener el motor si ya no tiene consumidores. Detener un dominio Payara puede afectar otras aplicaciones alojadas en él; confirmar su alcance antes de hacerlo.

En .NET, Ctrl+C en la terminal del host permite el apagado normal. En Payara, utilizar el dominio y puerto administrativo seleccionados en la puesta en marcha. Detener Compose sin eliminar volúmenes conserva los datos. No usar una eliminación de volúmenes como procedimiento rutinario para resolver errores de conexión.

### 13.2 Registros y diagnóstico por capas

```text
Conservar la hora, operación, estado HTTP o Fault y un identificador de correlación cuando exista. Los tokens y contraseñas se ocultan. En Payara, revisar glassfish/domains/<dominio>/logs/server.log; en .NET, la salida del host y su configuración Logging. Para Android, logcat distingue fallos de arranque, carga de ensamblados y errores de red antes de llegar al servicio.
```


| Síntoma | Comprobación inicial | Acción técnica |
| --- | --- | --- |
| Connection refused | Proceso y listener del puerto | Iniciar el servicio correcto y confirmar dirección de escucha. |
| HTTP 404 | Contexto y ruta completa | Comparar contextroot, /api/eureka y base del consumidor. |
| HTTP 401 o Fault de sesión | Token y reinicio del servidor | Autenticarse otra vez; no modificar la titularidad para eludirlo. |
| HTTP 400 | Modelo, campos y formato | Revisar cuenta como texto e importe JSON o XML correcto. |
| Lista de cuentas vacía | Vínculo de Credenciales y cuentas activas | Comprobar asociación al cliente sin exponer el hash. |
| Falla SQL al consultar | Base seleccionada, usuario y esquema | Confirmar permiso y tablas; no repetir carga como primer recurso. |
| Transferencia rechazada | Formato, moneda, saldo y origen | Corregir datos o aceptar el rechazo; conservar la evidencia. |
| Cliente web funciona, móvil no | Dirección desde el dispositivo | Revisar 10.0.2.2, host físico y endpoint incorporado en la APK. |
| MAUI se cierra al abrir | logcat y contenido de APK | Comprobar arquitectura y ensamblados; distinguir instalación de ejecución. |
| No se encuentra una clase Java | Dependencias y generación de fuentes | Construir con Maven y revisar WSDL y recursos del módulo. |


### 13.3 Respaldo y recuperación

Antes de una migración o prueba que altere datos, generar un respaldo del motor y registrar la revisión de scripts. Verificar que el archivo exista, tenga tamaño razonable y se pueda restaurar en una base aislada. Una captura de tablas no es un respaldo; tampoco lo es conservar solo la APK o el WAR.

En SQL Server, usar BACKUP DATABASE sobre una ubicación accesible al servicio. Una ruta de Linux dentro del contenedor pertenece al servidor, no al equipo Windows. Preparar sus permisos y copiar después el archivo al almacenamiento de respaldo seleccionado. Para una copia de laboratorio, COPY_ONLY evita alterar la secuencia normal de respaldos de una instalación que ya tenga política propia.

```text
BACKUP DATABASE [EurekaBankGR09]
TO DISK = N'/var/opt/mssql/backup/EurekaBankGR09.bak'
WITH COPY_ONLY, CHECKSUM;
RESTORE VERIFYONLY
FROM DISK = N'/var/opt/mssql/backup/EurekaBankGR09.bak';
```

La carpeta debe existir y permitir escritura al servicio SQL Server antes de ejecutar el ejemplo. VERIFYONLY no reemplaza una restauración de ensayo. Restaurar con otro nombre y ubicaciones de archivos apropiadas, comprobar integridad y abrir las aplicaciones contra ese entorno aislado; no sobrescribir una base operativa para verificar que el respaldo sirve.

### 13.4 Cambios de esquema y actualización de aplicaciones

Comparar la estructura actual con los scripts de la revisión objetivo y respaldar antes de alterar. Aplicar las migraciones necesarias en orden, sin volver a ejecutar una migración que crea objetos ya presentes. Después desplegar el servicio y validar su contrato; actualizar clientes si cambian campos, tipos o rutas. Mantener la combinación de versión de servicio, clientes y esquema usada durante las pruebas.

No corregir una incompatibilidad creando clases directamente dentro de target, bin u obj: esas carpetas se reconstruyen. Los cambios se realizan en fuentes y descriptores, se compilan y se despliegan de nuevo. Si una actualización falla, recuperar la revisión compatible y el estado de datos previsto por el plan de recuperación, conservando los registros para identificar la causa.

### 13.5 Criterio de una instalación mantenible

La instalación queda documentada cuando otra persona puede identificar el motor y esquema, el proceso servidor, su dirección efectiva, las variables de conexión y los artefactos usados por cada cliente. Debe poder ejecutar una consulta, reconocer un rechazo de negocio y localizar los registros sin conocer el perfil Windows del desarrollador original. Registrar las diferencias locales en una nota de operación junto a la revisión desplegada.

```text
Las capturas del explorador y del código se tomaron en Visual Studio Code con los módulos originales abiertos. El árbol muestra directorios reales; los espacios de trabajo temporales solo seleccionan las carpetas y ajustan la presentación. Las imágenes no acreditan una compilación ni una ejecución satisfactoria. Los PNG y su manifiesto de procedencia están en capturas/ide; las vistas de componentes compartidos se incluyen una sola vez y después se referencian.
```

### 13.6 Diagnóstico del arranque Android verificado

El APK REST .NET se verificó en el emulador antes de registrar la figura de acceso. Se corrigieron dos problemas de arranque: el tema `MainTheme` heredaba de un tema de plataforma incompatible con `MauiAppCompatActivity`, y las clases de aplicación y página no inicializaban sus recursos XAML. El primer problema producía una excepción al crear `AppBarLayout`; el segundo dejaba una página sin controles.

El tema propio conserva sus colores y hereda ahora de `Maui.MainTheme.NoActionBar`. `App` carga sus recursos antes de resolver la página mediante el contenedor de dependencias; `MainPage` llama a `InitializeComponent()` en su constructor. Esta secuencia permite resolver los recursos estáticos de la vista y crear los controles antes de mostrarlos.

Configuración de tema utilizada:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="MainTheme" parent="Maui.MainTheme.NoActionBar">
        <item name="android:colorAccent">#087F7B</item>
        <item name="android:windowLightStatusBar">true</item>
        <item name="android:windowBackground">#F3F7FA</item>
    </style>
</resources>
```

Inicialización de la aplicación:

```csharp
using Microsoft.Extensions.DependencyInjection;

namespace EurekaBank.ClienteMovil;

public partial class App : Application
{
    private readonly IServiceProvider services;

    public App(IServiceProvider services)
    {
        this.services = services;
        InitializeComponent();
    }

    protected override Window CreateWindow(IActivationState? activationState) =>
        new(services.GetRequiredService<MainPage>());
}
```

Para verificar el resultado, construir un APK con sus ensamblados incluidos, instalarlo en el dispositivo y abrirlo. Comprobar que la actividad activa pertenece a `EurekaBank.ClienteMovil` y que la jerarquía visible contiene Banca personal, Usuario, Contraseña e Ingresar. Una actividad abierta sin controles no se considera una interfaz verificada. Esta comprobación de arranque no ejecuta operaciones monetarias ni acredita conectividad con la API.


## 14 Anexos y trazabilidad

### 14.1 Lectura de evidencias

```text
Las capturas técnicas propias proceden de consultas del entorno y lecturas de archivos del repositorio. Sus registros y manifiestos se encuentran bajo capturas/tecnicas. Los recortes de código capturados se conservan en capturas/configuracion-codigo; este manual utiliza en su lugar fragmentos editables donde resultan más útiles. No se repiten capturas idénticas para aparentar casos distintos.
```

### 14.2 Índice de archivos explicados

Las rutas siguientes se expresan respecto de la carpeta del proyecto. Permiten encontrar la implementación completa de los fragmentos del manual y verificar un cambio antes de reconstruir. Los scripts SQL, modelos gráficos y capturas tienen sus ubicaciones indicadas en sus secciones respectivas.


| Archivo del proyecto | Uso en el manual |
| --- | --- |
| 03. BDD/Crear_BD_SQLServer.sql | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLICON/Vistas/MenuPrincipal.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLIESC/MainWindow.xaml.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLIMOV/MainPage.xaml.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLIWEB/Controllers/CuentaController.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/EurekaBank.Api/Datos/SqlServerConnectionFactory.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/EurekaBank.Api/Modelos/OperacionesEureka.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/EurekaBankService.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/SqlEurekaBankRepository.cs | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/EurekaBank.Api/Servicios/TransferenciaValidator.cs | Configuración o implementación explicada en el capítulo correspondiente. |


## 15 Conclusiones y recomendaciones

La puesta en marcha depende de una cadena verificable: motor y esquema, proceso servidor, contrato publicado, sesión autorizada y cliente correctamente configurado. El acceso a cuentas y las reglas de operaciones se centralizan en el servidor, por lo que la coincidencia visual de interfaces no elimina las diferencias de protocolo, puerto, clases y tratamiento de errores entre variantes.

Las evidencias de la revisión confirman autenticación, consultas, rechazo de una transferencia a la misma cuenta, conservación de saldos y cierre de sesión. Una transferencia exitosa requiere un juego de datos apropiado y una verificación transaccional separada. El funcionamiento móvil se acredita por una sesión ejecutada en el dispositivo, no por el resultado de compilación de la APK.

Mantener el manual junto a los cambios de rutas, esquemas y contratos. Repetir las comprobaciones de lectura después de actualizar el servidor y preparar datos aislados para pruebas monetarias. Conservar las capturas que distingan un estado relevante y reemplazar las repeticiones por referencias a una única evidencia o por resultados tabulados.


## 16 Anexos de instalación y fuentes verificables

### 16.1 Referencias de implementación

La evidencia técnica de esta variante son sus descriptores, fuentes y scripts. Los archivos enlazados conservan el contexto completo de los extractos explicados en los capítulos anteriores.

- [04. SERVIDOR/BanQuito.Administracion/BanQuito.Administracion.csproj](<../../04. SERVIDOR/BanQuito.Administracion/BanQuito.Administracion.csproj>).
- [04. SERVIDOR/BanQuito.Api/BanQuito.Api.csproj](<../../04. SERVIDOR/BanQuito.Api/BanQuito.Api.csproj>).
- [04. CLIESC/EurekaBank.ClienteEscritorio.csproj](<../../04. CLIESC/EurekaBank.ClienteEscritorio.csproj>).
- [04. CLICON/EurekaBank.ClienteConsola.csproj](<../../04. CLICON/EurekaBank.ClienteConsola.csproj>).
- [04. CLIWEB/EurekaBank.ClienteWeb.csproj](<../../04. CLIWEB/EurekaBank.ClienteWeb.csproj>).
- [04. CLIMOV/EurekaBank.ClienteMovil.csproj](<../../04. CLIMOV/EurekaBank.ClienteMovil.csproj>).

### 16.2 Scripts SQL completos y editables

Revisar el destino y distinguir creación inicial, carga y migración antes de ejecutar. El bloque conserva el archivo fuente; una migración no implica borrar una base existente. Las claves locales se sustituyen por `<CLAVE_LOCAL>` en el documento.

#### 16.2.1 Cargar_Datos_SQLServer.sql

Fuente: [Cargar_Datos_SQLServer.sql](<../../03. BDD/Cargar_Datos_SQLServer.sql>).

```sql
-- Datos de prueba GR09, convertidos desde Carga_Datos.sql de Java.
-- Monster queda vinculado al cliente 00005, titular de dos cuentas activas.
-- Ejecutar una sola vez sobre EurekaBankGR09 vacía.
USE [EurekaBankGR09];
SET XACT_ABORT ON;
IF EXISTS (SELECT 1 FROM dbo.[Asignado]) OR
    EXISTS (SELECT 1 FROM dbo.[CargoMantenimiento]) OR
    EXISTS (SELECT 1 FROM dbo.[Cliente]) OR
    EXISTS (SELECT 1 FROM dbo.[Contador]) OR
    EXISTS (SELECT 1 FROM dbo.[CostoMovimiento]) OR
    EXISTS (SELECT 1 FROM dbo.[Credenciales]) OR
    EXISTS (SELECT 1 FROM dbo.[Cuenta]) OR
    EXISTS (SELECT 1 FROM dbo.[Empleado]) OR
    EXISTS (SELECT 1 FROM dbo.[InteresMensual]) OR
    EXISTS (SELECT 1 FROM dbo.[Modulo]) OR
    EXISTS (SELECT 1 FROM dbo.[Moneda]) OR
    EXISTS (SELECT 1 FROM dbo.[Movimiento]) OR
    EXISTS (SELECT 1 FROM dbo.[Parametro]) OR
    EXISTS (SELECT 1 FROM dbo.[Permiso]) OR
    EXISTS (SELECT 1 FROM dbo.[Sucursal]) OR
    EXISTS (SELECT 1 FROM dbo.[TipoMovimiento]) OR
    EXISTS (SELECT 1 FROM dbo.[Usuario])
BEGIN
    ;THROW 51000, 'La carga de prueba requiere las tablas destino vacias.', 1;
END;
BEGIN TRY
    BEGIN TRANSACTION;
    INSERT INTO dbo.[Moneda] ([chr_monecodigo], [vch_monedescripcion]) VALUES ('01', 'Soles');
    INSERT INTO dbo.[Moneda] ([chr_monecodigo], [vch_monedescripcion]) VALUES ('02', 'Dolares');
    INSERT INTO dbo.[Moneda] ([chr_monecodigo], [vch_monedescripcion]) VALUES ('03', 'Euros');
    INSERT INTO dbo.[CargoMantenimiento] ([chr_monecodigo], [dec_cargMontoMaximo], [dec_cargImporte]) VALUES ('01', 3500.00, 7.00);
    INSERT INTO dbo.[CargoMantenimiento] ([chr_monecodigo], [dec_cargMontoMaximo], [dec_cargImporte]) VALUES ('02', 1200.00, 2.50);
    INSERT INTO dbo.[CargoMantenimiento] ([chr_monecodigo], [dec_cargMontoMaximo], [dec_cargImporte]) VALUES ('03', 1500.00, 3.00);
    INSERT INTO dbo.[CostoMovimiento] ([chr_monecodigo], [dec_costimporte]) VALUES ('01', 2.00);
    INSERT INTO dbo.[CostoMovimiento] ([chr_monecodigo], [dec_costimporte]) VALUES ('02', 0.60);
    INSERT INTO dbo.[CostoMovimiento] ([chr_monecodigo], [dec_costimporte]) VALUES ('03', 0.50);
    INSERT INTO dbo.[InteresMensual] ([chr_monecodigo], [dec_inteimporte]) VALUES ('01', 0.70);
    INSERT INTO dbo.[InteresMensual] ([chr_monecodigo], [dec_inteimporte]) VALUES ('02', 0.60);
    INSERT INTO dbo.[InteresMensual] ([chr_monecodigo], [dec_inteimporte]) VALUES ('03', 0.50);
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('001', 'Apertura de Cuenta', 'INGRESO', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('002', 'Cancelar Cuenta', 'SALIDA', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('003', 'Deposito', 'INGRESO', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('004', 'Retiro', 'SALIDA', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('005', 'Interes', 'INGRESO', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('006', 'Mantenimiento', 'SALIDA', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('007', 'ITF', 'SALIDA', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('008', 'Transferencia', 'INGRESO', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('009', 'Transferencia', 'SALIDA', 'ACTIVO');
    INSERT INTO dbo.[TipoMovimiento] ([chr_tipocodigo], [vch_tipodescripcion], [vch_tipoaccion], [vch_tipoestado]) VALUES ('010', 'Cargo por Movimiento', 'SALIDA', 'ACTIVO');
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('001', 'Sipan', 'Chiclayo', 'Av. Balta 1456', 2);
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('002', 'Chan Chan', 'Trujillo', 'Jr. Independencia 456', 3);
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('003', 'Los Olivos', 'Lima', 'Av. Central 1234', 0);
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('004', 'Pardo', 'Lima', 'Av. Pardo 345 - Miraflores', 0);
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('005', 'Misti', 'Arequipa', 'Bolivar 546', 0);
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('006', 'Machupicchu', 'Cusco', 'Calle El Sol 534', 0);
    INSERT INTO dbo.[Sucursal] ([chr_sucucodigo], [vch_sucunombre], [vch_sucuciudad], [vch_sucudireccion], [int_sucucontcuenta]) VALUES ('007', 'Grau', 'Piura', 'Av. Grau 1528', 0);
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('9999', 'Internet', 'Internet', 'internet', 'Internet', 'internet');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0001', 'Romero', 'Castillo', 'Carlos Alberto', 'Trujillo', 'Call1 1 Nro. 456');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0002', 'Castro', 'Vargas', 'Lidia', 'Lima', 'Federico Villarreal 456 - SMP');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0003', 'Reyes', 'Ortiz', 'Claudia', 'Lima', 'Av. Aviación 3456 - San Borja');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0004', 'Ramos', 'Garibay', 'Angelica', 'Chiclayo', 'Calle Barcelona 345');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0005', 'Ruiz', 'Zabaleta', 'Claudia', 'Cusco', 'Calle Cruz Verde 364');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0006', 'Cruz', 'Tarazona', 'Ricardo', 'Areguipa', 'Calle La Gruta 304');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0007', 'Diaz', 'Flores', 'Edith', 'Lima', 'Av. Pardo 546');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0008', 'Sarmiento', 'Bellido', 'Claudia Rocio', 'Areguipa', 'Calle Alfonso Ugarte 1567');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0009', 'Pachas', 'Sifuentes', 'Luis Alberto', 'Trujillo', 'Francisco Pizarro 1263');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0010', 'Tello', 'Alarcon', 'Hugo Valentin', 'Cusco', 'Los Angeles 865');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0011', 'Carrasco', 'Vargas', 'Pedro Hugo', 'Chiclayo', 'Av. Balta 1265');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0012', 'Mendoza', 'Jara', 'Monica Valeria', 'Lima', 'Calle Las Toronjas 450');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0013', 'Espinoza', 'Melgar', 'Victor Eduardo', 'Huancayo', 'Av. San Martin 6734 Dpto. 508 ');
    INSERT INTO dbo.[Empleado] ([chr_emplcodigo], [vch_emplpaterno], [vch_emplmaterno], [vch_emplnombre], [vch_emplciudad], [vch_empldireccion]) VALUES ('0014', 'Hidalgo', 'Sandoval', 'Milagros Leonor', 'Chiclayo', 'Av. Luis Gonzales 1230');
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('9999', 'internet', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'internet'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0001', 'cromero', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'chicho'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0002', 'lcastro', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'flaca'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0003', 'creyes', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'linda'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0004', 'aramos', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'china'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0005', 'cvalencia', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'angel'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0006', 'rcruz', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'cerebro'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0007', 'ediaz', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'princesa'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0008', 'csarmiento', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'chinita'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0009', 'lpachas', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'gato'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0010', 'htello', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'machupichu'), 2));
    INSERT INTO dbo.[Usuario] ([chr_emplcodigo], [vch_emplusuario], [vch_emplclave]) VALUES ('0011', 'pcarrasco', CONVERT(VARCHAR(40), HASHBYTES('SHA1', 'tinajones'), 2));
    INSERT INTO dbo.[Modulo] ([int_moducodigo], [vch_modunombre]) VALUES (1, 'Procesos');
    INSERT INTO dbo.[Modulo] ([int_moducodigo], [vch_modunombre]) VALUES (2, 'Tablas');
    INSERT INTO dbo.[Modulo] ([int_moducodigo], [vch_modunombre]) VALUES (3, 'Consultas');
    INSERT INTO dbo.[Modulo] ([int_moducodigo], [vch_modunombre]) VALUES (4, 'Reportes');
    INSERT INTO dbo.[Modulo] ([int_moducodigo], [vch_modunombre]) VALUES (5, 'Util');
    INSERT INTO dbo.[Modulo] ([int_moducodigo], [vch_modunombre]) VALUES (6, 'Seguridad');
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0001', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0001', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0001', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0001', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0001', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0001', 6);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0002', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0002', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0002', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0002', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0002', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0002', 6);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0003', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0003', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0003', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0003', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0003', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0003', 6);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0004', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0004', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0004', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0004', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0004', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0004', 6);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0005', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0005', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0005', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0005', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0005', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0005', 6);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0006', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0006', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0006', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0006', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0006', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0006', 6);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0007', 1);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0007', 2);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0007', 3);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0007', 4);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0007', 5);
    INSERT INTO dbo.[Permiso] ([chr_emplcodigo], [int_moducodigo]) VALUES ('0007', 6);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000001', '001', '0004', '20071115', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000002', '002', '0001', '20071120', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000003', '003', '0002', '20071128', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000004', '004', '0003', '20071212', '20080325');
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000005', '005', '0006', '20071220', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000006', '006', '0005', '20080105', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000007', '004', '0007', '20080107', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000008', '005', '0008', '20080107', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000009', '001', '0011', '20080108', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000010', '002', '0009', '20080108', null);
    INSERT INTO dbo.[Asignado] ([chr_asigcodigo], [chr_sucucodigo], [chr_emplcodigo], [dtt_asigfechaalta], [dtt_asigfechabaja]) VALUES ('000011', '006', '0010', '20080108', null);
    INSERT INTO dbo.[Parametro] ([chr_paracodigo], [vch_paradescripcion], [vch_paravalor], [vch_paraestado]) VALUES ('001', 'ITF - Impuesto a la Transacciones Financieras', '0.08', 'ACTIVO');
    INSERT INTO dbo.[Parametro] ([chr_paracodigo], [vch_paradescripcion], [vch_paravalor], [vch_paraestado]) VALUES ('002', 'Número de Operaciones Sin Costo', '15', 'ACTIVO');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00001', 'CORONEL', 'CASTILLO', 'ERIC GUSTAVO', '06914897', 'LIMA', 'LOS OLIVOS', '996-664-457', 'gcoronelc@gmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00002', 'VALENCIA', 'MORALES', 'PEDRO HUGO', '01576173', 'LIMA', 'MAGDALENA', '924-7834', 'pvalencia@terra.com.pe');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00003', 'MARCELO', 'VILLALOBOS', 'RICARDO', '10762367', 'LIMA', 'LINCE', '993-62966', 'ricardomarcelo@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00004', 'ROMERO', 'CASTILLO', 'CARLOS ALBERTO', '06531983', 'LIMA', 'LOS OLIVOS', '865-84762', 'c.romero@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00005', 'ARANDA', 'LUNA', 'ALAN ALBERTO', '10875611', 'LIMA', 'SAN ISIDRO', '834-67125', 'a.aranda@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00006', 'AYALA', 'PAZ', 'JORGE LUIS', '10679245', 'LIMA', 'SAN BORJA', '963-34769', 'j.ayala@yahoo.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00007', 'CHAVEZ', 'CANALES', 'EDGAR RAFAEL', '10145693', 'LIMA', 'MIRAFLORES', '999-96673', 'e.chavez@gmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00008', 'FLORES', 'CHAFLOQUE', 'ROSA LIZET', '10773456', 'LIMA', 'LA MOLINA', '966-87567', 'r.florez@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00009', 'FLORES', 'CASTILLO', 'CRISTIAN RAFAEL', '10346723', 'LIMA', 'LOS OLIVOS', '978-43768', 'c.flores@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00010', 'GONZALES', 'GARCIA', 'GABRIEL ALEJANDRO', '10192376', 'LIMA', 'SAN MIGUEL', '945-56782', 'g.gonzales@yahoo.es');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00011', 'LAY', 'VALLEJOS', 'JUAN CARLOS', '10942287', 'LIMA', 'LINCE', '956-12657', 'j.lay@peru.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00012', 'MONTALVO', 'SOTO', 'DEYSI LIDIA', '10612376', 'LIMA', 'SURCO', '965-67235', 'd.montalvo@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00013', 'RICALDE', 'RAMIREZ', 'ROSARIO ESMERALDA', '10761324', 'LIMA', 'MIRAFLORES', '991-23546', 'r.ricalde@gmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00014', 'RODRIGUEZ', 'FLORES', 'ENRIQUE MANUEL', '10773345', 'LIMA', 'LINCE', '976-82838', 'e.rodriguez@gmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00015', 'ROJAS', 'OSCANOA', 'FELIX NINO', '10238943', 'LIMA', 'LIMA', '962-32158', 'f.rojas@yahoo.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00016', 'TEJADA', 'DEL AGUILA', 'TANIA LORENA', '10446791', 'LIMA', 'PUEBLO LIBRE', '966-23854', 't.tejada@hotmail.com');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00017', 'VALDEVIESO', 'LEYVA', 'LIDIA ROXANA', '10452682', 'LIMA', 'SURCO', '956-78951', 'r.valdivieso@terra.com.pe');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00018', 'VALENTIN', 'COTRINA', 'JUAN DIEGO', '10398247', 'LIMA', 'LA MOLINA', '921-12456', 'j.valentin@terra.com.pe');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00019', 'YAURICASA', 'BAUTISTA', 'YESABETH', '10934584', 'LIMA', 'MAGDALENA', '977-75777', 'y.yauricasa@terra.com.pe');
    INSERT INTO dbo.[Cliente] ([chr_cliecodigo], [vch_cliepaterno], [vch_cliematerno], [vch_clienombre], [chr_cliedni], [vch_clieciudad], [vch_cliedireccion], [vch_clietelefono], [vch_clieemail]) VALUES ('00020', 'ZEGARRA', 'GARCIA', 'FERNANDO MOISES', '10772365', 'LIMA', 'SAN ISIDRO', '936-45876', 'f.zegarra@hotmail.com');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00200001', '01', '002', '0001', '00008', 7000, '20080105', 'ACTIVO', 15, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00200002', '01', '002', '0001', '00001', 6800, '20080109', 'ACTIVO', 3, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00200003', '02', '002', '0001', '00007', 6000, '20080111', 'ACTIVO', 6, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00100001', '01', '001', '0004', '00005', 6900, '20080106', 'ACTIVO', 7, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00100002', '02', '001', '0004', '00005', 4500, '20080108', 'ACTIVO', 4, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00100003', '01', '001', '0004', '00005', 4000, '20080110', 'ACTIVO', 0, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00100004', '02', '001', '0004', '00005', 3000, '20080110', 'ACTIVO', 0, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00100005', '03', '001', '0004', '00005', 2500, '20080110', 'ACTIVO', 0, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00100006', '03', '001', '0004', '00005', 1800, '20080110', 'ACTIVO', 0, '123456');
    INSERT INTO dbo.[Cuenta] ([chr_cuencodigo], [chr_monecodigo], [chr_sucucodigo], [chr_emplcreacuenta], [chr_cliecodigo], [dec_cuensaldo], [dtt_cuenfechacreacion], [vch_cuenestado], [int_cuencontmov], [chr_cuenclave]) VALUES ('00300001', '01', '003', '0002', '00010', 0000, '20080107', 'CANCELADO', 3, '123456');
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100002', 01, '20080108', '0004', '001', 1800, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100002', 02, '20080125', '0004', '004', 1000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100002', 03, '20080213', '0004', '003', 2200, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100002', 04, '20080308', '0004', '003', 1500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 01, '20080106', '0004', '001', 2800, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 02, '20080115', '0004', '003', 3200, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 03, '20080120', '0004', '004', 0800, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 04, '20080214', '0004', '003', 2000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 05, '20080225', '0004', '004', 0500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 06, '20080303', '0004', '004', 0800, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00100001', 07, '20080315', '0004', '003', 1000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200003', 01, '20080111', '0001', '001', 2500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200003', 02, '20080117', '0001', '003', 1500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200003', 03, '20080120', '0001', '004', 0500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200003', 04, '20080209', '0001', '004', 0500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200003', 05, '20080225', '0001', '003', 3500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200003', 06, '20080311', '0001', '004', 0500, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200002', 01, '20080109', '0001', '001', 3800, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200002', 02, '20080120', '0001', '003', 4200, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200002', 03, '20080306', '0001', '004', 1200, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 01, '20080105', '0001', '001', 5000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 02, '20080107', '0001', '003', 4000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 03, '20080109', '0001', '004', 2000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 04, '20080111', '0001', '003', 1000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 05, '20080113', '0001', '003', 2000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 06, '20080115', '0001', '004', 4000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 07, '20080119', '0001', '003', 2000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 08, '20080121', '0001', '004', 3000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 09, '20080123', '0001', '003', 7000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 10, '20080127', '0001', '004', 1000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 11, '20080130', '0001', '004', 3000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 12, '20080204', '0001', '003', 2000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 13, '20080208', '0001', '004', 4000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 14, '20080213', '0001', '003', 2000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00200001', 15, '20080219', '0001', '004', 1000, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00300001', 01, '20080107', '0002', '001', 5600, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00300001', 02, '20080118', '0002', '003', 1400, null);
    INSERT INTO dbo.[Movimiento] ([chr_cuencodigo], [int_movinumero], [dtt_movifecha], [chr_emplcodigo], [chr_tipocodigo], [dec_moviimporte], [chr_cuenreferencia]) VALUES ('00300001', 03, '20080125', '0002', '002', 7000, null);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('Moneda', 2, 2);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('TipoMovimiento', 10, 3);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('Sucursal', 7, 3);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('Empleado', 14, 4);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('Asignado', 11, 6);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('Parametro', 2, 3);
    INSERT INTO dbo.[Contador] ([vch_conttabla], [int_contitem], [int_contlongitud]) VALUES ('Cliente', 20, 5);
    INSERT INTO dbo.[Credenciales] ([usuario], [contrasena], [chr_cliecodigo]) VALUES ('MONSTER', 'pbkdf2-sha256$600000$EjRWeJq83vARIjNEVWZ3iA$aHpJvNp-1xYyxGCK0izXkt8PmAzZ2cVZGg3ttdif1Wo', '00005');
    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
```

#### 16.2.2 Crear_BD_SQLServer.sql

Fuente: [Crear_BD_SQLServer.sql](<../../03. BDD/Crear_BD_SQLServer.sql>).

```sql
IF DB_ID(N'EurekaBankGR09') IS NULL CREATE DATABASE [EurekaBankGR09];
GO
USE [EurekaBankGR09];
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO
-- Generado desde GR09_EurekaBank_Physical_DotNet_SQLServer.pdm.
IF OBJECT_ID(N'dbo.TipoMovimiento', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[TipoMovimiento] (
    [chr_tipocodigo] CHAR(3) NOT NULL,
    [vch_tipodescripcion] VARCHAR(40) NOT NULL,
    [vch_tipoaccion] VARCHAR(10) NOT NULL,
    [vch_tipoestado] VARCHAR(15) NOT NULL,
    CONSTRAINT [PK_TipoMovimiento] PRIMARY KEY CLUSTERED ([chr_tipocodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Sucursal', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Sucursal] (
    [chr_sucucodigo] CHAR(3) NOT NULL,
    [vch_sucunombre] VARCHAR(50) NOT NULL,
    [vch_sucuciudad] VARCHAR(30) NOT NULL,
    [vch_sucudireccion] VARCHAR(50) NULL,
    [int_sucucontcuenta] INT NOT NULL,
    CONSTRAINT [PK_Sucursal] PRIMARY KEY CLUSTERED ([chr_sucucodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Empleado', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Empleado] (
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [vch_emplpaterno] VARCHAR(25) NOT NULL,
    [vch_emplmaterno] VARCHAR(25) NOT NULL,
    [vch_emplnombre] VARCHAR(30) NOT NULL,
    [vch_emplciudad] VARCHAR(30) NOT NULL,
    [vch_empldireccion] VARCHAR(50) NULL,
    CONSTRAINT [PK_Empleado] PRIMARY KEY CLUSTERED ([chr_emplcodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Modulo', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Modulo] (
    [int_moducodigo] INT NOT NULL,
    [vch_modunombre] VARCHAR(50) NULL,
    CONSTRAINT [PK_Modulo] PRIMARY KEY CLUSTERED ([int_moducodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Usuario', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Usuario] (
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [vch_emplusuario] VARCHAR(20) NOT NULL,
    [vch_emplclave] VARCHAR(50) NOT NULL,
    CONSTRAINT [PK_Usuario] PRIMARY KEY CLUSTERED ([chr_emplcodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Permiso', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Permiso] (
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [int_moducodigo] INT NOT NULL,
    CONSTRAINT [PK_Permiso] PRIMARY KEY CLUSTERED ([chr_emplcodigo], [int_moducodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.LOGSESSION', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[LOGSESSION] (
    [ID] INT IDENTITY(1,1) NOT NULL,
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [fec_ingreso] DATETIME2 NOT NULL,
    [fec_salida] DATETIME2 NULL,
    [ip] VARCHAR(20) NOT NULL,
    [hostname] VARCHAR(100) NOT NULL,
    CONSTRAINT [PK_LOGSESSION] PRIMARY KEY CLUSTERED ([ID])
);
END;
GO
IF OBJECT_ID(N'dbo.Asignado', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Asignado] (
    [chr_asigcodigo] CHAR(6) NOT NULL,
    [chr_sucucodigo] CHAR(3) NOT NULL,
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [dtt_asigfechaalta] DATE NOT NULL,
    [dtt_asigfechabaja] DATE NULL,
    CONSTRAINT [PK_Asignado] PRIMARY KEY CLUSTERED ([chr_asigcodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Cliente', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Cliente] (
    [chr_cliecodigo] CHAR(5) NOT NULL,
    [vch_cliepaterno] VARCHAR(25) NOT NULL,
    [vch_cliematerno] VARCHAR(25) NOT NULL,
    [vch_clienombre] VARCHAR(30) NOT NULL,
    [chr_cliedni] CHAR(8) NOT NULL,
    [vch_clieciudad] VARCHAR(30) NOT NULL,
    [vch_cliedireccion] VARCHAR(50) NOT NULL,
    [vch_clietelefono] VARCHAR(20) NULL,
    [vch_clieemail] VARCHAR(50) NULL,
    CONSTRAINT [PK_Cliente] PRIMARY KEY CLUSTERED ([chr_cliecodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Moneda', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Moneda] (
    [chr_monecodigo] CHAR(2) NOT NULL,
    [vch_monedescripcion] VARCHAR(20) NOT NULL,
    CONSTRAINT [PK_Moneda] PRIMARY KEY CLUSTERED ([chr_monecodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Cuenta', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Cuenta] (
    [chr_cuencodigo] CHAR(8) NOT NULL,
    [chr_monecodigo] CHAR(2) NOT NULL,
    [chr_sucucodigo] CHAR(3) NOT NULL,
    [chr_emplcreacuenta] CHAR(4) NOT NULL,
    [chr_cliecodigo] CHAR(5) NOT NULL,
    [dec_cuensaldo] DECIMAL(12,2) NOT NULL,
    [dtt_cuenfechacreacion] DATE NOT NULL,
    [vch_cuenestado] VARCHAR(15) NOT NULL,
    [int_cuencontmov] INT NOT NULL,
    [chr_cuenclave] CHAR(6) NOT NULL,
    CONSTRAINT [PK_Cuenta] PRIMARY KEY CLUSTERED ([chr_cuencodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Movimiento', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Movimiento] (
    [chr_cuencodigo] CHAR(8) NOT NULL,
    [int_movinumero] INT NOT NULL,
    [dtt_movifecha] DATE NOT NULL,
    [chr_emplcodigo] CHAR(4) NOT NULL,
    [chr_tipocodigo] CHAR(3) NOT NULL,
    [dec_moviimporte] DECIMAL(12,2) NOT NULL,
    [chr_cuenreferencia] CHAR(8) NULL,
    [id_transferencia] UNIQUEIDENTIFIER NULL,
    CONSTRAINT [PK_Movimiento] PRIMARY KEY CLUSTERED ([chr_cuencodigo], [int_movinumero])
);
END;
GO
IF OBJECT_ID(N'dbo.Parametro', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Parametro] (
    [chr_paracodigo] CHAR(3) NOT NULL,
    [vch_paradescripcion] VARCHAR(50) NOT NULL,
    [vch_paravalor] VARCHAR(70) NOT NULL,
    [vch_paraestado] VARCHAR(15) NOT NULL,
    CONSTRAINT [PK_Parametro] PRIMARY KEY CLUSTERED ([chr_paracodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.InteresMensual', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[InteresMensual] (
    [chr_monecodigo] CHAR(2) NOT NULL,
    [dec_inteimporte] DECIMAL(12,2) NOT NULL,
    CONSTRAINT [PK_InteresMensual] PRIMARY KEY CLUSTERED ([chr_monecodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.CostoMovimiento', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[CostoMovimiento] (
    [chr_monecodigo] CHAR(2) NOT NULL,
    [dec_costimporte] DECIMAL(12,2) NOT NULL,
    CONSTRAINT [PK_CostoMovimiento] PRIMARY KEY CLUSTERED ([chr_monecodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.CargoMantenimiento', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[CargoMantenimiento] (
    [chr_monecodigo] CHAR(2) NOT NULL,
    [dec_cargMontoMaximo] DECIMAL(12,2) NOT NULL,
    [dec_cargImporte] DECIMAL(12,2) NOT NULL,
    CONSTRAINT [PK_CargoMantenimiento] PRIMARY KEY CLUSTERED ([chr_monecodigo])
);
END;
GO
IF OBJECT_ID(N'dbo.Contador', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Contador] (
    [vch_conttabla] VARCHAR(30) NOT NULL,
    [int_contitem] INT NOT NULL,
    [int_contlongitud] INT NOT NULL,
    CONSTRAINT [PK_Contador] PRIMARY KEY CLUSTERED ([vch_conttabla])
);
END;
GO
IF OBJECT_ID(N'dbo.Credenciales', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Credenciales] (
    [usuario] VARCHAR(30) NOT NULL,
    [contrasena] VARCHAR(255) NOT NULL,
    [chr_cliecodigo] CHAR(5) NULL,
    CONSTRAINT [PK_Credenciales] PRIMARY KEY CLUSTERED ([usuario])
);
END;
GO
IF OBJECT_ID(N'dbo.Transferencias', N'U') IS NULL BEGIN
CREATE TABLE [dbo].[Transferencias] (
    [id_transferencia] UNIQUEIDENTIFIER NOT NULL,
    [usuario] VARCHAR(30) NOT NULL,
    [clave_operacion] UNIQUEIDENTIFIER NOT NULL,
    [chr_cliecodigo] CHAR(5) NOT NULL,
    [chr_cuencodigo_origen] CHAR(8) NOT NULL,
    [chr_cuencodigo_destino] CHAR(8) NOT NULL,
    [dec_importe] DECIMAL(12,2) NOT NULL,
    [dtt_fecha] DATETIME2 NOT NULL,
    CONSTRAINT [PK_Transferencias] PRIMARY KEY CLUSTERED ([id_transferencia])
);
END;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Usuario') AND name=N'U_Usuario_vch_emplusuario') CREATE UNIQUE NONCLUSTERED INDEX [U_Usuario_vch_emplusuario] ON [dbo].[Usuario] ([vch_emplusuario]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Transferencias') AND name=N'UQ_Transferencias_Usuario_Clave') CREATE UNIQUE NONCLUSTERED INDEX [UQ_Transferencias_Usuario_Clave] ON [dbo].[Transferencias] ([usuario], [clave_operacion]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Usuario_Empleado') ALTER TABLE [dbo].[Usuario] WITH CHECK ADD CONSTRAINT [FK_Usuario_Empleado] FOREIGN KEY ([chr_emplcodigo]) REFERENCES [dbo].[Empleado] ([chr_emplcodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Permiso_Modulo') ALTER TABLE [dbo].[Permiso] WITH CHECK ADD CONSTRAINT [FK_Permiso_Modulo] FOREIGN KEY ([int_moducodigo]) REFERENCES [dbo].[Modulo] ([int_moducodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Permiso_Usuario') ALTER TABLE [dbo].[Permiso] WITH CHECK ADD CONSTRAINT [FK_Permiso_Usuario] FOREIGN KEY ([chr_emplcodigo]) REFERENCES [dbo].[Usuario] ([chr_emplcodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_log_session_empleado') ALTER TABLE [dbo].[LOGSESSION] WITH CHECK ADD CONSTRAINT [fk_log_session_empleado] FOREIGN KEY ([chr_emplcodigo]) REFERENCES [dbo].[Empleado] ([chr_emplcodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_asignado_empleado') ALTER TABLE [dbo].[Asignado] WITH CHECK ADD CONSTRAINT [fk_asignado_empleado] FOREIGN KEY ([chr_emplcodigo]) REFERENCES [dbo].[Empleado] ([chr_emplcodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_asignado_sucursal') ALTER TABLE [dbo].[Asignado] WITH CHECK ADD CONSTRAINT [fk_asignado_sucursal] FOREIGN KEY ([chr_sucucodigo]) REFERENCES [dbo].[Sucursal] ([chr_sucucodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_cuenta_cliente') ALTER TABLE [dbo].[Cuenta] WITH CHECK ADD CONSTRAINT [fk_cuenta_cliente] FOREIGN KEY ([chr_cliecodigo]) REFERENCES [dbo].[Cliente] ([chr_cliecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_cuente_empleado') ALTER TABLE [dbo].[Cuenta] WITH CHECK ADD CONSTRAINT [fk_cuente_empleado] FOREIGN KEY ([chr_emplcreacuenta]) REFERENCES [dbo].[Empleado] ([chr_emplcodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_cuenta_sucursal') ALTER TABLE [dbo].[Cuenta] WITH CHECK ADD CONSTRAINT [fk_cuenta_sucursal] FOREIGN KEY ([chr_sucucodigo]) REFERENCES [dbo].[Sucursal] ([chr_sucucodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_cuenta_moneda') ALTER TABLE [dbo].[Cuenta] WITH CHECK ADD CONSTRAINT [fk_cuenta_moneda] FOREIGN KEY ([chr_monecodigo]) REFERENCES [dbo].[Moneda] ([chr_monecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_movimiento_tipomovimiento') ALTER TABLE [dbo].[Movimiento] WITH CHECK ADD CONSTRAINT [fk_movimiento_tipomovimiento] FOREIGN KEY ([chr_tipocodigo]) REFERENCES [dbo].[TipoMovimiento] ([chr_tipocodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_movimiento_empleado') ALTER TABLE [dbo].[Movimiento] WITH CHECK ADD CONSTRAINT [fk_movimiento_empleado] FOREIGN KEY ([chr_emplcodigo]) REFERENCES [dbo].[Empleado] ([chr_emplcodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_movimiento_cuenta') ALTER TABLE [dbo].[Movimiento] WITH CHECK ADD CONSTRAINT [fk_movimiento_cuenta] FOREIGN KEY ([chr_cuencodigo]) REFERENCES [dbo].[Cuenta] ([chr_cuencodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Movimiento_Transferencias') ALTER TABLE [dbo].[Movimiento] WITH CHECK ADD CONSTRAINT [FK_Movimiento_Transferencias] FOREIGN KEY ([id_transferencia]) REFERENCES [dbo].[Transferencias] ([id_transferencia]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_interesmensual_moneda') ALTER TABLE [dbo].[InteresMensual] WITH CHECK ADD CONSTRAINT [fk_interesmensual_moneda] FOREIGN KEY ([chr_monecodigo]) REFERENCES [dbo].[Moneda] ([chr_monecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_costomovimiento_moneda') ALTER TABLE [dbo].[CostoMovimiento] WITH CHECK ADD CONSTRAINT [fk_costomovimiento_moneda] FOREIGN KEY ([chr_monecodigo]) REFERENCES [dbo].[Moneda] ([chr_monecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'fk_cargomantenimiento_moneda') ALTER TABLE [dbo].[CargoMantenimiento] WITH CHECK ADD CONSTRAINT [fk_cargomantenimiento_moneda] FOREIGN KEY ([chr_monecodigo]) REFERENCES [dbo].[Moneda] ([chr_monecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Credenciales_Cliente') ALTER TABLE [dbo].[Credenciales] WITH CHECK ADD CONSTRAINT [FK_Credenciales_Cliente] FOREIGN KEY ([chr_cliecodigo]) REFERENCES [dbo].[Cliente] ([chr_cliecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Transferencias_Cliente') ALTER TABLE [dbo].[Transferencias] WITH CHECK ADD CONSTRAINT [FK_Transferencias_Cliente] FOREIGN KEY ([chr_cliecodigo]) REFERENCES [dbo].[Cliente] ([chr_cliecodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Transferencias_Cuenta_Origen') ALTER TABLE [dbo].[Transferencias] WITH CHECK ADD CONSTRAINT [FK_Transferencias_Cuenta_Origen] FOREIGN KEY ([chr_cuencodigo_origen]) REFERENCES [dbo].[Cuenta] ([chr_cuencodigo]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name=N'FK_Transferencias_Cuenta_Destino') ALTER TABLE [dbo].[Transferencias] WITH CHECK ADD CONSTRAINT [FK_Transferencias_Cuenta_Destino] FOREIGN KEY ([chr_cuencodigo_destino]) REFERENCES [dbo].[Cuenta] ([chr_cuencodigo]);
GO
```

#### 16.2.3 Migrar_Transferencias_SQLServer.sql

Fuente: [Migrar_Transferencias_SQLServer.sql](<../../03. BDD/Migrar_Transferencias_SQLServer.sql>).

```sql
SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF COL_LENGTH('dbo.Credenciales', 'chr_cliecodigo') IS NULL
    ALTER TABLE dbo.Credenciales ADD chr_cliecodigo CHAR(5) NULL;

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_Credenciales_Cliente')
    ALTER TABLE dbo.Credenciales WITH CHECK
        ADD CONSTRAINT FK_Credenciales_Cliente FOREIGN KEY (chr_cliecodigo)
        REFERENCES dbo.Cliente (chr_cliecodigo);

IF OBJECT_ID('dbo.Transferencias', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.Transferencias (
        id_transferencia UNIQUEIDENTIFIER NOT NULL,
        usuario VARCHAR(30) NOT NULL,
        clave_operacion UNIQUEIDENTIFIER NOT NULL,
        chr_cliecodigo CHAR(5) NOT NULL,
        chr_cuencodigo_origen CHAR(8) NOT NULL,
        chr_cuencodigo_destino CHAR(8) NOT NULL,
        dec_importe DECIMAL(12,2) NOT NULL,
        dtt_fecha DATETIME2(0) NOT NULL,
        CONSTRAINT PK_Transferencias PRIMARY KEY (id_transferencia),
        CONSTRAINT UQ_Transferencias_Usuario_Clave UNIQUE (usuario, clave_operacion),
        CONSTRAINT CK_Transferencias_Importe CHECK (dec_importe > 0),
        CONSTRAINT CK_Transferencias_Cuentas CHECK (chr_cuencodigo_origen <> chr_cuencodigo_destino),
        CONSTRAINT FK_Transferencias_Cliente FOREIGN KEY (chr_cliecodigo) REFERENCES dbo.Cliente (chr_cliecodigo),
        CONSTRAINT FK_Transferencias_Origen FOREIGN KEY (chr_cuencodigo_origen) REFERENCES dbo.Cuenta (chr_cuencodigo),
        CONSTRAINT FK_Transferencias_Destino FOREIGN KEY (chr_cuencodigo_destino) REFERENCES dbo.Cuenta (chr_cuencodigo)
    );
END;

IF COL_LENGTH('dbo.Movimiento', 'id_transferencia') IS NULL
    ALTER TABLE dbo.Movimiento ADD id_transferencia UNIQUEIDENTIFIER NULL;

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_Movimiento_Transferencias')
    ALTER TABLE dbo.Movimiento WITH CHECK
        ADD CONSTRAINT FK_Movimiento_Transferencias FOREIGN KEY (id_transferencia)
        REFERENCES dbo.Transferencias (id_transferencia);

COMMIT TRANSACTION;

-- Asigne chr_cliecodigo solo tras validar la identidad del titular. No se infiere desde el nombre de usuario.
```

### 16.3 Recursos visuales comunes del cliente móvil

La vista `MainPage.xaml` carga `Resources/Images/login_hero.png`, declarado como `MauiImage` en el csproj. Se utiliza la misma imagen de la banca del cliente web de esta variante; el botón de acceso conserva el azul #143B60. La incorporación modifica presentación y recursos, manteniendo los manejadores de autenticación existentes.

```xml
<Image Source="login_hero.png" HeightRequest="132" Aspect="AspectFill" />
```


### 16.4 Registro de evidencia visual

- `TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/05_ARQUITECTURA/GR09_Arquitectura_Arquitectura EurekaBank.png`. SHA-256: `8cc12fdc780108b0ff7c180bc391c9455b3db205257312e41486c60b572aae08`. TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/05_ARQUITECTURA/GR09_Arquitectura_Arquitectura EurekaBank.png
- `TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_DotNet_SQLServer.png`. SHA-256: `1d17035b26537e82bfec7ffb7aa6781df743a645f15e30476c0963b8ef995e68`. TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_DotNet_SQLServer.png
- `capturas/gr09-documentacion/tg-1-4/desktop-login-current.png`. SHA-256: `91fe880e74f77c983b63c1d7dfcff8e27bd552ccc8b3acb18448c11a0ef00091`. Captura de la ventana WPF del proyecto compilado, sin autenticar.
- `capturas/gr09-documentacion/tg-1-4/console-login.png`. SHA-256: `3f1f1fcf2404ea8e181323e5b98dad28113b4ff0fe6193a143d60807085386d8`. capturas/gr09-documentacion/tg-1-4/console-login.png
- `capturas/gr09-documentacion/tg-1-4/web-login-current.png`. SHA-256: `a339c9bcd26216aa41ca6ef3b578a17dea0a7532a7b9201ae4bfb86d481e89c8`. Renderizado del HTML/CSS de la vista de acceso propia, sin autenticar ni ejecutar operaciones.
- `capturas/gr09-documentacion/tg-1-4/mobile-login-current.png`. SHA-256: `a3c9bf473023baff05fdb40cf2dcdf703c9a865795a5637d9d17ad77ad5a5d31`. Captura del APK compilado de la variante en emulator-5554, sin autenticar.


## 17 Referencias bibliográficas

- Fielding, R. T. (2000). Architectural Styles and the Design of Network-based Software Architectures [Tesis doctoral, University of California, Irvine]. https://ics.uci.edu/~fielding/pubs/dissertation/top.htm

- Elmasri, R., & Navathe, S. B. (2016). Fundamentals of Database Systems (7.ª ed.). Pearson.

- Microsoft. (s. f.). Overview of ASP.NET Core MVC. https://learn.microsoft.com/en-us/aspnet/core/mvc/overview Consultado el 5 de noviembre de 2026.
- Microsoft. (s. f.). What is .NET MAUI?. https://learn.microsoft.com/en-us/dotnet/maui/what-is-maui Consultado el 5 de noviembre de 2026.
- Microsoft. (s. f.). SQL Server technical documentation. https://learn.microsoft.com/en-us/sql/sql-server/ Consultado el 5 de noviembre de 2026.
