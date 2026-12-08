---
title: Manual técnico EurekaBank RESTful Java GR09
variant: TG.1.3
updated: 2026-11-05
---

# Manual técnico EurekaBank RESTful Java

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
$Proyecto = (Get-ChildItem -Directory 'TG.1.3.*' | Select-Object -First 1).FullName
if (-not $Proyecto) { throw 'Ejecutar desde la raíz del repositorio' }
Get-ChildItem -LiteralPath $Proyecto -Directory
```

### 1.3 Mapa de lectura

La sección 2 explica responsabilidades; las secciones 3 a 5 preparan el entorno y despliegan el servidor. Las secciones 6 y 7 describen el contrato y la lógica bancaria. Las secciones 8 a 11 desarrollan cada cliente. Las secciones 12 y 13 reúnen verificación, operación y mantenimiento. Los anexos conservan referencias y trazabilidad de archivos.

### 1.4 Objetivos del manual

Objetivo general. Proporcionar instrucciones reproducibles para preparar, configurar, construir, ejecutar y mantener la variante TG.1.3, con base en sus módulos, descriptores y configuración reales.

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

![Arquitectura de EurekaBank RESTful Java, diagrama del propio proyecto](<../../01. UML/03. DIAGRAMAS UML/05_ARQUITECTURA/GR09_Arquitectura_Arquitectura EurekaBank.png>)

Figura: Arquitectura de EurekaBank RESTful Java, diagrama del propio proyecto.


## 3 Preparación del entorno y configuración

### 3.1 Requisitos de la variante


| Requisito | Uso |
| --- | --- |
| Sistema | Windows con PowerShell y Ubuntu en WSL para Docker |
| BDD | MySQL local o contenedor del repositorio |
| Protocolo | HTTP con JSON y token Bearer |
| Servidor y clientes Java | JDK 21 y Maven según los pom.xml |
| Servidor de aplicaciones | Payara compatible con Jakarta EE del proyecto |
| Android Java | Gradle Wrapper, Android SDK 35 y JDK compatible con Android Gradle Plugin 8.9.1 |


### 3.1.1 Fuentes oficiales de descarga e instalación


| Componente | Fuente oficial | Aplicación en esta variante |
| --- | --- | --- |
| JDK 21 | Eclipse Temurin 21 para Windows | Seleccionar JDK x64 y establecer JAVA_HOME. |
| Maven | Instalación de Apache Maven | Instalar el binario y verificar mvn -version. |
| Payara | Azul Payara Community | Usar una versión compatible con Jakarta EE y el WAR de este proyecto. |
| Android SDK | Android Studio y herramientas | Instalar el API 35 y las herramientas que requiere el Gradle Wrapper. |
| Docker y WSL 2 | Instalar Docker Desktop en Windows | Habilitar el backend WSL 2 y usar los comandos desde Ubuntu. |
| MySQL local | Descargas de MySQL Community | Solo si se elige motor local; el Compose del proyecto ya define el contenedor. |


Las páginas de descarga pueden ofrecer versiones más nuevas que las fijadas en el proyecto. Seguir sus pasos de instalación, pero conservar las versiones requeridas por los descriptores y archivos de bloqueo.

1. Consultar las versiones de JDK, plugins Gradle y dependencias en los descriptores del proyecto; instalar JDK 21 y Maven desde sus páginas oficiales y configurar JAVA_HOME.

2. Descargar Payara compatible con las APIs Jakarta EE del WAR. Descomprimirlo, identificar la carpeta bin y usar el dominio previsto por el proyecto.

3. Para el cliente Android, instalar Android Studio o las herramientas de línea de comandos y seleccionar Android API 35, Platform-Tools y las herramientas que exige el build.gradle. Usar el Gradle Wrapper del repositorio; no instalar una versión global por encima de esa configuración.

4. Instalar Docker Desktop con backend WSL 2, iniciar la distribución Ubuntu y habilitar su integración. Si se utiliza la base del Compose, no iniciar además otro MySQL local en el mismo puerto.

Instalar los componentes de la variante antes de restaurar dependencias. Para Java, seleccionar un JDK compatible en el IDE y configurar JAVA_HOME en la misma terminal donde se ejecuta Maven. Para .NET, comprobar el SDK y el workload MAUI; tener un runtime no equivale a disponer del SDK para compilar. Android requiere además la plataforma y las herramientas que pide su descriptor.

```text
Las versiones exactas de dependencias deben salir de pom.xml, csproj, Gradle y sus archivos lock cuando existan. No cambiar una versión para acomodar una captura del ejemplo. La validación del entorno termina cuando las herramientas pueden resolver esos descriptores y construir el módulo objetivo.
Get-Command java, mvn -ErrorAction Stop
java -version
mvn -version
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
| EUREKABANK_DB_URL | Servidor Java | URL JDBC del esquema eurekabank_gr09 |
| EUREKABANK_DB_USER | Servidor Java | Usuario con acceso al esquema |
| EUREKABANK_DB_PASSWORD | Servidor Java | Contraseña local; no publicar su valor |
| EUREKABANK_REST_URL | Consumidores del servicio | Base API completa en Java; origen HTTP en el cliente .NET |
| JAVA_HOME | Proceso de construcción o alojamiento | JDK utilizado por Maven |


### 3.3 Direcciones efectivas y puertos


| Componente | Dirección |
| --- | --- |
| Servicio | http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka |
| Contrato | http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka/cuentas |
| Motor BDD | 127.0.0.1:3306 |
| Web de esta guía | http://127.0.0.1:8080/eurekabank-web-java-gr09/login |
| Host desde emulador Android | 10.0.2.2 en lugar de localhost |


```text
El contexto publicado es /WS_EurekaBank_REST_JAVA, aunque el WAR se llame eurekabank-rest-java-gr09.war. El nombre del archivo compilado y la ruta HTTP no son intercambiables. El cliente debe conservar además el sufijo /api/eureka.
```

### 3.4 Emulador y equipo físico

El localhost del emulador es el propio emulador. En Android Emulator, 10.0.2.2 permite dirigirse al anfitrión. Un teléfono físico necesita una dirección LAN alcanzable y un servicio que escuche en esa interfaz; cambiar solo la URL del cliente no abre el puerto del servidor. Confirmar primero el acceso desde el dispositivo con una consulta de lectura.

En .NET se puede usar una escucha local para clientes del mismo equipo y una escucha explícita en una interfaz de red para pruebas móviles. Payara también tiene direcciones de escucha configuradas por listener. No modificar el listener administrativo para resolver un problema del puerto HTTP de las aplicaciones. Antes de capturar, verificar la dirección efectiva del proceso, el puerto y la ruta completa.

Las variables de entorno de Windows no se transfieren automáticamente a una aplicación Android instalada. En Java Android, la URL se incorpora mediante BuildConfig al construir. En SOAP MAUI existe un campo de endpoint editable; en REST MAUI la configuración se obtiene en MauiProgram y debe estar disponible dentro de la aplicación, o utilizarse su valor Android predeterminado.

### 3.5 Preparación del proyecto en el entorno de desarrollo

1. Instalar el JDK requerido por `maven.compiler.release` y seleccionar ese JDK en Maven y en el IDE. Abrir el proyecto Maven existente con su `pom.xml`; mantener los paquetes `ec.edu.monster` del repositorio.
2. Abrir los módulos `04. SERVIDOR`, `04. CLICON`, `04. CLIESC` y `04. CLIWEB` como proyectos Maven. Esperar la resolución de dependencias antes de ejecutar.
3. En NetBeans, registrar la instalación local de Payara en Servicios → Servidores → Agregar servidor. Seleccionar su carpeta y un dominio propio, comprobar los puertos administrativo y HTTP y asociar los módulos web a ese dominio.
4. Abrir `04. CLIMOV` con Android Studio como proyecto Gradle. Seleccionar el SDK y el JDK compatibles con su configuración, sincronizar y elegir un emulador o dispositivo.
5. Conservar los archivos de recursos junto al código: las vistas pueden cargar imágenes y estilos por rutas de recursos; copiar solo los `.java` produce una interfaz incompleta.

### 3.6 Comprobación previa a abrir las interfaces


```powershell
java -version
mvn -version
adb devices
```

Registrar la versión observada y el dispositivo utilizado. La lista de comandos es una comprobación reproducible; no representa una ejecución realizada durante la edición del manual. Resolver primero las dependencias y después la conectividad al servicio.


## 4 Base de datos MySQL

### 4.1 Instalación nueva y base existente

El repositorio distingue la creación del esquema, los datos de demostración y las migraciones de estructuras antiguas. Antes de ejecutar SQL, determinar cuál de esos estados corresponde. Una base existente con movimientos no es un destino válido para repetir una carga inicial. Conservar respaldo y resultados de verificación antes de aplicar un cambio de esquema.


| Estado | Procedimiento |
| --- | --- |
| Motor nuevo sin datos | Crear el esquema y cargar los datos iniciales en el orden indicado. |
| Esquema actual y datos existentes | Iniciar el motor y comprobar tablas y consultas; no repetir carga. |
| Esquema legado | Comparar objetos y revisar la migración antes de aplicarla una sola vez. |
| Migración ya aplicada | No repetir CREATE TABLE o ALTER TABLE sin comprobar objetos. |


```text
En 03. BDD, el orden es Crea_BD.sql y después Carga_Datos.sql. La base utilizada es eurekabank_gr09. Los scripts actuales incluyen soporte de credenciales y transferencias; Migrar_Transferencias_MySQL.sql se reserva para esquemas anteriores que carecen de esos objetos. No se ejecuta después de una creación con el script actual.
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

Abrir una sesión del cliente MySQL solicitando la contraseña en su entrada interactiva. Convertir la ruta del repositorio a Linux antes de usarla dentro de WSL. Si el motor no está en Docker, utilizar el host y puerto de la instalación local y ejecutar los mismos scripts desde el cliente correspondiente.

```text
$RepoLinux = (wsl.exe -d Ubuntu --exec wslpath -u $Repo).Trim()
wsl.exe -d Ubuntu --exec docker exec -it mysql-eurekabank-gr09 mysql -u root -p
En MySQL, usar source únicamente para una instalación nueva y con las rutas Linux de los archivos. Los archivos del repositorio Windows no están automáticamente dentro del contenedor. Alternativamente abrir los SQL desde MySQL Workbench conectado al puerto publicado, revisar la selección de esquema y ejecutarlos allí. El montaje /docker-entrypoint-initdb.d contiene las copias de inicialización declaradas por Compose; comprobar que coincidan con la versión de 03. BDD antes de usarlas.
```

Si la inicialización automática ya creó y cargó el esquema, no ejecutar los dos comandos siguientes. En una instalación manual todavía vacía, las copias montadas pueden ejecutarse desde el cliente MySQL del contenedor después de revisar su contenido y confirmar que corresponden a esta revisión.

```text
source /docker-entrypoint-initdb.d/01-Crea_BD.sql;
source /docker-entrypoint-initdb.d/02-Carga_Datos.sql;
```

No continuar a la carga si la creación informa errores de permisos, objetos incompatibles o esquema equivocado. No corregir duplicados eliminando datos indiscriminadamente. En una base heredada, comparar el esquema y planificar su actualización; el juego de datos del ejemplo no es un respaldo del estado actual.

```text
Archivo fuente: 03. BDD/Crea_BD.sql. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
CREATE TABLE Cuenta (
	chr_cuencodigo       CHAR(8) NOT NULL,
	chr_monecodigo       CHAR(2) NOT NULL,
	chr_sucucodigo       CHAR(3) NOT NULL,
	chr_emplcreacuenta   CHAR(4) NOT NULL,
	chr_cliecodigo       CHAR(5) NOT NULL,
	dec_cuensaldo        DECIMAL(12,2) NOT NULL,
	dtt_cuenfechacreacion DATE NOT NULL,
	vch_cuenestado       VARCHAR(15) DEFAULT 'ACTIVO' NOT NULL,
	int_cuencontmov      INTEGER NOT NULL,
	chr_cuenclave        CHAR(6) NOT NULL,
	CONSTRAINT chk_cuenta_chr_cuenestado
		CHECK (vch_cuenestado IN ('ACTIVO', 'ANULADO', 'CANCELADO')),
	CONSTRAINT PK_Cuenta 
		PRIMARY KEY (chr_cuencodigo), 
	KEY idx_cuenta01 (chr_cliecodigo),
	CONSTRAINT fk_cuenta_cliente
		FOREIGN KEY (chr_cliecodigo)
		REFERENCES Cliente (chr_cliecodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT, 
	KEY idx_cuenta02 (chr_emplcreacuenta),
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
USE eurekabank_gr09;
SELECT table_name FROM information_schema.tables
WHERE table_name IN ('Cuenta','Movimiento','Credenciales','Transferencias');
SELECT chr_cuencodigo, chr_monecodigo, dec_cuensaldo, int_cuencontmov
FROM Cuenta WHERE chr_cuencodigo IN ('00100001','00100002');
INSERT INTO Moneda
VALUES ('01', 'Soles');
INSERT INTO Moneda
VALUES ('02', 'Dolares');
```

### 4.6 Modelos de datos

El modelo conceptual identifica entidades del negocio; el lógico desarrolla sus atributos y relaciones; el físico concreta tipos y restricciones del motor. Revisar los scripts junto con el modelo físico cuando se agrega un campo: cambiar solamente un diagrama no modifica la base ya desplegada.

### 4.7 Conexión desde el servidor

La factoría de conexión concentra los parámetros de acceso. El servidor abre conexiones para ejecutar consultas y transacciones; un fallo al abrirlas puede aparecer en la primera operación y no necesariamente al iniciar el proceso web. Por eso la comprobación de puerto debe acompañarse de una consulta real. Para la instalación de laboratorio, seleccionar explícitamente la base correcta y proporcionar la credencial en el proceso del servidor.

```text
Archivo fuente: 04. SERVIDOR/src/main/java/ec/edu/monster/db/ConexionDB.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public final class ConexionDB {
    private static final ConexionDB INSTANCIA = new ConexionDB();
    private static final String URL_POR_DEFECTO =
            "jdbc:mysql://127.0.0.1:3306/eurekabank_gr09?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER_POR_DEFECTO = "root";
    private static final String PASS_POR_DEFECTO = "<CLAVE_LOCAL>";
    private final DataSource fuente;
    private ConexionDB() {
        MysqlDataSource mysql = new MysqlDataSource();
        String url = getParam("EUREKABANK_DB_URL", URL_POR_DEFECTO);
        mysql.setURL(url);
        fuente = mysql;
    }
    public static ConexionDB getInstancia() {
        return INSTANCIA;
    }
    public Connection getConnection() throws SQLException {
        String user = getParam("EUREKABANK_DB_USER", USER_POR_DEFECTO);
        String pass = getParam("EUREKABANK_DB_PASSWORD", PASS_POR_DEFECTO);
        return fuente.getConnection(user, pass);
    }
```

Consulta de verificación ejecutada:

```text
SELECT 1 AS conexion_correcta, DATABASE() AS base_actual;
SELECT COUNT(*) AS cuentas_disponibles FROM Cuenta;
```

### 4.8 Correspondencia del modelo y los scripts

El modelo físico identifica tablas y relaciones. El esquema que se ejecuta es el definido por los SQL de `03. BDD`; los anexos incluyen su contenido editable. Al modificar una tabla, revisar las restricciones, el acceso a datos y los DTO afectados.

![Modelo físico MySQL del proyecto](<../../02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL.png>)

Figura: Modelo físico MySQL del proyecto.


## 5 Construcción y publicación del servidor

### 5.1 Preparar la sesión de ejecución

Trabajar desde la raíz del repositorio y conservar una terminal para el servidor. Otra terminal permite ejecutar clientes y comprobaciones sin detenerlo. Antes de compilar, revisar cambios locales y restaurar las dependencias del proyecto; no reemplazar descriptores ni copiar bibliotecas de una versión distinta para resolver un error sin conocer su causa.

```text
Los scripts antiguos build_all_java.ps1, deploy_payara.ps1 y run_payara.ps1 incluyen rutas de otro equipo. Los comandos de esta sección utilizan las variables del directorio de trabajo para evitar depender de ese perfil. La ubicación de Payara y el dominio se seleccionan expresamente; no confundir un dominio de prueba con otro que aloje aplicaciones diferentes.
$DbLogin = Get-Credential -Message 'Credencial de la base MySQL local'
$env:EUREKABANK_DB_URL = 'jdbc:mysql://127.0.0.1:3306/eurekabank_gr09'
$env:EUREKABANK_DB_USER = $DbLogin.UserName
$env:EUREKABANK_DB_PASSWORD = $DbLogin.GetNetworkCredential().Password
$Servidor = Join-Path $Proyecto '04. SERVIDOR'
mvn -f (Join-Path $Servidor 'pom.xml') --batch-mode --no-transfer-progress package
if ($LASTEXITCODE -ne 0) { throw 'Falló la construcción del servidor' }
Las variables de base deben existir en el proceso que inicia el dominio Payara. Un dominio que ya estaba activo no hereda cambios hechos en esta terminal; programar su reinicio o configurar su entorno antes de usarlo. Revisar server.log cuando el WAR se despliega pero una operación falla al conectar a MySQL. La dependencia JDBC declarada por el proyecto debe incluirse en el artefacto o estar disponible en el servidor según el descriptor; no añadir dos versiones del mismo driver.
```

### 5.2 Elegir dominio y desplegar el WAR

Definir las tres variables iniciales con la instalación real. La ruta de ejemplo no es obligatoria. En el entorno de las capturas, el puerto administrativo fue 14848; una instalación nueva puede usar 4848. Comprobarlo en el dominio antes de ejecutar un despliegue.

```text
$PayaraHome = 'C:\ruta\a\payara'
$Dominio = 'nombre_del_dominio'
$PuertoAdmin = 14848
$Asadmin = Join-Path $PayaraHome 'bin\asadmin.bat'
if (-not (Test-Path -LiteralPath $Asadmin)) { throw 'Corregir PayaraHome' }
& $Asadmin list-domains
# Iniciar únicamente si el dominio seleccionado está detenido.
& $Asadmin start-domain $Dominio
& $Asadmin --port $PuertoAdmin list-applications
$War = Join-Path $Servidor 'target\eurekabank-rest-java-gr09.war'
& $Asadmin --port $PuertoAdmin deploy --name 'WS_EurekaBank_REST_JAVA' --contextroot 'WS_EurekaBank_REST_JAVA' $War
El comando de despliegue inicial no incluye --force. Si la aplicación ya está publicada, revisar su nombre y planificar el reemplazo de esa aplicación concreta. El contexto fijado en el comando debe coincidir con las direcciones usadas por los clientes. Tras desplegar, consultar la ruta o WSDL y ejecutar una lectura; BUILD SUCCESSFUL solo confirma la construcción, no la disponibilidad de la base de datos.
```

### 5.3 Comprobar la publicación

```text
Test-NetConnection 127.0.0.1 -Port 8080
Get-NetTCPConnection -LocalPort 8080 -State Listen
$Endpoint = 'http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka'
# Sin sesión, la ruta de cuentas debe rechazar la lectura.
try { Invoke-RestMethod ($Endpoint + '/cuentas') } catch { $_.Exception.Response.StatusCode }
```

### 5.4 Criterio para continuar con los clientes

Continuar cuando el puerto de aplicación corresponda al proceso esperado, el contrato o ruta sea accesible, el servidor pueda consultar su base y el usuario de demostración obtenga las cuentas que tiene asignadas. Si una condición falla, resolverla antes de cambiar código en los cuatro clientes. La sección de diagnóstico ordena las comprobaciones por capa para evitar modificaciones simultáneas que oculten la causa.

### 5.5 Localización del contrato y las capas del servidor


| Archivo propio | Papel en el recorrido |
| --- | --- |
| 04. SERVIDOR/src/main/java/ec/edu/monster/controlador/ControladorEureka.java | Expone y coordina las operaciones del servicio. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/servicios/EurekaBankService.java | Contiene lógica del servicio o coordinación de casos de uso. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/db/ConexionDB.java | Centraliza el acceso a la conexión de base de datos. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/db/RepositorioEurekaBank.java | Implementa persistencia y consultas. |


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
$Base = 'http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka'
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
Archivo fuente: 04. SERVIDOR/src/main/java/ec/edu/monster/modelo/CuentaDto.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public class CuentaDto {
    private String numero;
    private String moneda;
    private String monedaNombre;
    private BigDecimal saldo;
    public CuentaDto() { }
    public CuentaDto(String numero, String moneda, String monedaNombre, BigDecimal saldo) {
        this.numero = numero;
        this.moneda = moneda;
        this.monedaNombre = monedaNombre;
        this.saldo = saldo;
    }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }
    public String getMonedaNombre() { return monedaNombre; }
    public void setMonedaNombre(String monedaNombre) { this.monedaNombre = monedaNombre; }
    public BigDecimal getSaldo() { return saldo; }
```

### 7.2 Servicio de negocio

El servicio separa el resultado de autorización de la validación de datos. Primero recupera la sesión; después normaliza cuenta e importe y llama al acceso a datos usando el código de cliente de esa sesión. Conservar ese orden evita que un cliente suplante la titularidad enviando otro identificador. El contrato adapta la salida a entero, objeto JSON o Fault según la operación.

```text
Archivo fuente: 04. SERVIDOR/src/main/java/ec/edu/monster/servicios/EurekaBankService.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public Boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) return null;
        if (sesion.codigoCliente() == null) return false;
        if (!cuentaValida(cuenta) || importe == null) return false;
        try {
            importe = importe.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            return false;
        }
        if (importe.signum() <= 0 || importe.precision() > 12) return false;
        return dao.registrarDeposito(cuenta.strip(), importe, sesion.codigoCliente());
    }
    public Boolean transferir(String token, SolicitudTransferencia solicitud) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) return null;
        if (sesion.codigoCliente() == null) return false;
        SolicitudTransferencia normalizada = TransferenciaValidator.normalizar(solicitud);
        if (normalizada == null) return false;
        return dao.transferir(sesion.usuario(), sesion.codigoCliente(), normalizada);
    }
    public void cerrarSesion(String token) { SesionesActivas.getInstancia().revocar(token); }
    private boolean cuentaValida(String cuenta) {
        return cuenta != null && !cuenta.isBlank() && cuenta.strip().length() == 8;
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
Archivo fuente: 04. SERVIDOR/src/main/java/ec/edu/monster/servicios/TransferenciaValidator.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public static SolicitudTransferencia normalizar(SolicitudTransferencia solicitud) {
        if (solicitud == null || solicitud.getImporte() == null || solicitud.getClaveOperacion() == null
                || solicitud.getImporte().signum() <= 0 || solicitud.getImporte().compareTo(MAXIMO) > 0) return null;
        try {
            solicitud.setImporte(solicitud.getImporte().setScale(2, RoundingMode.UNNECESSARY));
            UUID.fromString(solicitud.getClaveOperacion());
        } catch (ArithmeticException | IllegalArgumentException e) {
            return null;
        }
        String origen = solicitud.getCuentaOrigen() == null ? "" : solicitud.getCuentaOrigen().strip();
        String destino = solicitud.getCuentaDestino() == null ? "" : solicitud.getCuentaDestino().strip();
        if (!CUENTA.matcher(origen).matches() || !CUENTA.matcher(destino).matches() || origen.equals(destino)) return null;
        solicitud.setCuentaOrigen(origen);
        solicitud.setCuentaDestino(destino);
        return solicitud;
    }
}
```

La coincidencia de forma entre validadores no garantiza una equivalencia absoluta de todos los casos límite. Por ejemplo, el validador Java analiza la cadena con UUID.fromString, mientras .NET comprueba explícitamente la GUID vacía. Los casos de borde deben verificarse contra cada implementación y no deducirse solamente del aspecto de la interfaz.

### 7.4 Atomicidad y acceso concurrente

El depósito y el retiro deben actualizar el saldo y registrar el movimiento dentro de una misma transacción. Si falla cualquiera de esos pasos, se revierte el cambio. El retiro comprueba el saldo bajo las condiciones de bloqueo de la operación, para que dos solicitudes simultáneas no consuman el mismo saldo disponible.

El DAO MySQL utiliza conexiones JDBC, consultas parametrizadas, autocommit desactivado y bloqueos FOR UPDATE en los caminos de actualización. La transferencia establece READ COMMITTED y confirma o revierte la unidad de trabajo. El bloqueo mantiene consistencia entre la lectura de los datos y su modificación; no sustituye las restricciones del esquema.

```text
Archivo fuente: 04. SERVIDOR/src/main/java/ec/edu/monster/db/EurekaBankDao.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
@Override public boolean transferir(String usuario, String codigoCliente, SolicitudTransferencia solicitud) throws SQLException {
        String id = java.util.UUID.randomUUID().toString();
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            cn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            cn.setAutoCommit(false);
            try {
                Boolean repetida = resultadoIdempotente(cn, usuario, solicitud);
                if (repetida != null) { cn.commit(); return repetida; }
                Map<String, CuentaTransferencia> cuentas = new HashMap<>();
                var codigos = java.util.stream.Stream.of(solicitud.getCuentaOrigen(), solicitud.getCuentaDestino())
                        .sorted(Comparator.naturalOrder()).toList();
                for (String codigo : codigos) {
                    CuentaTransferencia cuenta = bloquearCuenta(cn, codigo);
                    if (cuenta == null) { cn.rollback(); return false; }
                    cuentas.put(codigo, cuenta);
                }
                repetida = resultadoIdempotente(cn, usuario, solicitud);
                if (repetida != null) { cn.commit(); return repetida; }
                CuentaTransferencia origen = cuentas.get(solicitud.getCuentaOrigen());
                CuentaTransferencia destino = cuentas.get(solicitud.getCuentaDestino());
                if (!origen.codigoCliente().equals(codigoCliente) || !origen.moneda().equals(destino.moneda())
                        || origen.saldo().compareTo(solicitud.getImporte()) < 0) {
                    cn.rollback();
                    return false;
                }
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Transferencias (id_transferencia, usuario, clave_operacion, chr_cliecodigo, "
                                + "chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe, dtt_fecha) "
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
```

### 8.2 Construcción y configuración

```text
$env:EUREKABANK_REST_URL = 'http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka'
$Cliente = Join-Path $Proyecto '04. CLIESC'
mvn -f (Join-Path $Cliente 'pom.xml') --batch-mode --no-transfer-progress compile exec:java
El punto de entrada es ec.edu.monster.AplicacionEscritorio. El consumidor ClienteEurekaRest usa HTTP y JSON; necesita las dependencias declaradas en pom.xml y conserva los ceros iniciales de las cuentas al serializar los datos.
```

### 8.3 Controlador y navegación

```text
Archivo fuente: 04. CLIESC/src/main/java/ec/edu/monster/controlador/ControladorEscritorio.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public final class ControladorEscritorio {
    private final ClienteEurekaRest cliente;
    private String usuario;
    private String token;
    private TransferenciaPendiente transferenciaPendiente;
    private List<Cuenta> cuentas = List.of();
    public ControladorEscritorio(ClienteEurekaRest cliente) { this.cliente = cliente; }
    public boolean iniciarSesion(String usuario, String contrasena) throws IOException, InterruptedException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException | InterruptedException e) { this.token = null; this.usuario = null; if (e instanceof InterruptedException) Thread.currentThread().interrupt(); throw e; }
        return true;
    }
    public List<Cuenta> cuentas() { return cuentas; }
    public String usuarioActual() { return usuario; }
    public boolean estaAutenticado() { return usuario != null && token != null; }
    public void cerrarSesion() throws IOException, InterruptedException {
        String actual = token; token = null; usuario = null; cuentas = List.of();
        if (actual != null) cliente.cerrarSesion(actual);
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
| Descriptor | 04. CLIESC/pom.xml | Define plataforma, dependencias y proceso de compilación. |
| Vista o entrada | 04. CLIESC/src/main/java/ec/edu/monster/vista/VistaEureka.java | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLIESC/src/main/java/ec/edu/monster/controlador/ControladorEscritorio.java | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. CLIESC/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
mvn -f "04. CLIESC/pom.xml" --batch-mode package
mvn -f "04. CLIESC/pom.xml" exec:java
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 8.7 Evidencia visual y relación con el procedimiento


![Cliente escritorio de RESTful Java: pantalla de acceso del grupo 09](<../../../capturas/gr09-documentacion/tg-1-3/desktop-login-current.png>)

Figura: Cliente escritorio de RESTful Java: pantalla de acceso del grupo 09.

Una vista de acceso documenta los campos y la identidad visual del cliente. Para acreditar una operación monetaria se requiere registrar su respuesta y comprobar la persistencia en la base.

### 8.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 8.9 Lectura del código de interacción

Archivo de referencia: [04. CLIESC/src/main/java/ec/edu/monster/controlador/ControladorEscritorio.java](<../../04. CLIESC/src/main/java/ec/edu/monster/controlador/ControladorEscritorio.java>).

Métodos declarados que permiten localizar las acciones de la interfaz: `iniciarSesion`, `cuentas`, `usuarioActual`, `estaAutenticado`, `recargarCuentas`, `cerrarSesion`, `consultarMovimientos`, `registrarDeposito`, `registrarRetiro`, `transferir`, `exigirSesion`, `expirarSiCorresponde`, `TransferenciaPendiente`.

El siguiente método se reproduce completo desde el archivo para mostrar el paso de la acción de acceso hacia la lógica del cliente. Leer sus llamadas y sus ramas de error junto con el consumidor indicado en la tabla de componentes.

```java
public boolean iniciarSesion(String usuario, String contrasena) throws IOException, InterruptedException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException | InterruptedException e) { this.token = null; this.usuario = null; if (e instanceof InterruptedException) Thread.currentThread().interrupt(); throw e; }
        return true;
    }
```

Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. CLIESC/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java](<../../04. CLIESC/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.


## 9 Cliente consola

### 9.1 Estructura y responsabilidad

```text
El módulo 04. CLICON contiene la interfaz consola. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
```

### 9.2 Construcción y configuración

```text
$env:EUREKABANK_REST_URL = 'http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka'
$Cliente = Join-Path $Proyecto '04. CLICON'
mvn -f (Join-Path $Cliente 'pom.xml') --batch-mode --no-transfer-progress compile exec:java
El punto de entrada es ec.edu.monster.AplicacionConsola. El consumidor ClienteEurekaRest usa HTTP y JSON; necesita las dependencias declaradas en pom.xml y conserva los ceros iniciales de las cuentas al serializar los datos.
```

### 9.3 Controlador y navegación

```text
Archivo fuente: 04. CLICON/src/main/java/ec/edu/monster/controlador/ControladorConsola.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public final class ControladorConsola {
    private final ClienteEurekaRest cliente;
    private String usuario;
    private String token;
    private List<Cuenta> cuentas = List.of();
    public ControladorConsola(ClienteEurekaRest cliente) { this.cliente = cliente; }
    public boolean iniciarSesion(String usuario, String contrasena) throws IOException, InterruptedException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException | InterruptedException e) { this.token = null; this.usuario = null; if (e instanceof InterruptedException) Thread.currentThread().interrupt(); throw e; }
        return true;
    }
    public List<Cuenta> cuentas() { return cuentas; }
    public boolean estaAutenticado() { return usuario != null && token != null; }
    public String usuarioActual() { return usuario; }
    public void cerrarSesion() throws IOException, InterruptedException {
        String actual = token;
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
| Descriptor | 04. CLICON/pom.xml | Define plataforma, dependencias y proceso de compilación. |
| Vista o entrada | 04. CLICON/src/main/java/ec/edu/monster/vista/ConsolaVista.java | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLICON/src/main/java/ec/edu/monster/controlador/ControladorConsola.java | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. CLICON/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
mvn -f "04. CLICON/pom.xml" --batch-mode package
mvn -f "04. CLICON/pom.xml" exec:java
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 9.7 Evidencia visual y relación con el procedimiento


![Cliente consola de RESTful Java: pantalla de acceso del grupo 09](<../../../capturas/gr09-documentacion/tg-1-3/console-login.png>)

Figura: Cliente consola de RESTful Java: pantalla de acceso del grupo 09.

Una vista de acceso documenta los campos y la identidad visual del cliente. Para acreditar una operación monetaria se requiere registrar su respuesta y comprobar la persistencia en la base.

### 9.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 9.9 Lectura del código de interacción

Archivo de referencia: [04. CLICON/src/main/java/ec/edu/monster/controlador/ControladorConsola.java](<../../04. CLICON/src/main/java/ec/edu/monster/controlador/ControladorConsola.java>).

Métodos declarados que permiten localizar las acciones de la interfaz: `iniciarSesion`, `refrescarCuentas`, `cuentas`, `estaAutenticado`, `usuarioActual`, `cerrarSesion`, `consultarMovimientos`, `depositar`, `retirar`, `transferir`, `exigirSesion`, `expirarSiCorresponde`.

El siguiente método se reproduce completo desde el archivo para mostrar el paso de la acción de acceso hacia la lógica del cliente. Leer sus llamadas y sus ramas de error junto con el consumidor indicado en la tabla de componentes.

```java
public boolean iniciarSesion(String usuario, String contrasena) throws IOException, InterruptedException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException | InterruptedException e) { this.token = null; this.usuario = null; if (e instanceof InterruptedException) Thread.currentThread().interrupt(); throw e; }
        return true;
    }
```

Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. CLICON/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java](<../../04. CLICON/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.


## 10 Cliente web

### 10.1 Estructura y responsabilidad

```text
El módulo 04. CLIWEB contiene la interfaz web. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
```

### 10.2 Construcción y configuración

```text
$Web = Join-Path $Proyecto '04. CLIWEB'
mvn -f (Join-Path $Web 'pom.xml') --batch-mode --no-transfer-progress package
if ($LASTEXITCODE -ne 0) { throw 'Falló la construcción web' }
$WarWeb = Join-Path $Web 'target/cliente-web-eurekabank-rest.war'
& $Asadmin --port $PuertoAdmin deploy --name 'eurekabank-web-java-gr09' --contextroot 'eurekabank-web-java-gr09' $WarWeb
```

El consumidor web se ejecuta en el servidor de aplicaciones, no en el navegador. Su endpoint debe ser accesible desde Payara. La cookie de sesión del sitio identifica la sesión HTTP del usuario y el controlador o servlet conserva el token bancario para las llamadas posteriores. Una captura de la URL del navegador no muestra por sí sola el endpoint del servicio consumido.

Los formularios deben conservar los tokens antifalsificación que emite el sitio. Un POST directo al sitio web sin esos campos puede rechazarse aunque el servicio bancario esté activo. Para probar el contrato bancario sin el formulario, utilizar el endpoint SOAP o REST de la sección 6, no las acciones del sitio MVC.

### 10.3 Controlador y navegación

```text
Archivo fuente: 04. CLIWEB/src/main/java/ec/edu/monster/controlador/ServletInicioSesion.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public class ServletInicioSesion extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getSession(false) != null && request.getSession(false).getAttribute("usuario") != null) {
            response.sendRedirect(request.getContextPath() + "/inicio");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/vista/login.jsp").forward(request, response);
    }
    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String usuario = request.getParameter("usuario");
        String contrasena = request.getParameter("contrasena");
        try {
            String token = cliente.iniciarSesion(usuario, contrasena);
            if (token != null && !token.isBlank()) {
                var cuentas = cliente.traerCuentas(token);
                HttpSession sesion = request.getSession(true);
                request.changeSessionId();
                sesion.setAttribute("usuario", usuario.strip());
                sesion.setAttribute("token", token);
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
| Descriptor | 04. CLIWEB/pom.xml | Define plataforma, dependencias y proceso de compilación. |
| Consumidor | 04. CLIWEB/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

Ejecutar desde la carpeta raíz de la variante:

```powershell
mvn -f "04. CLIWEB/pom.xml" --batch-mode package
```

El resultado esperado de construcción es un artefacto del módulo sin errores. Para la web, publicar el WAR en el dominio Payara seleccionado.

### 10.7 Evidencia visual y relación con el procedimiento


![Cliente web de RESTful Java: pantalla de acceso del grupo 09](<../../../capturas/gr09-documentacion/tg-1-3/web-login-current.png>)

Figura: Cliente web de RESTful Java: pantalla de acceso del grupo 09.




Una vista de acceso documenta los campos y la identidad visual del cliente. Para acreditar una operación monetaria se requiere registrar su respuesta y comprobar la persistencia en la base.

### 10.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 10.9 Lectura del código de interacción


El transporte se encuentra en [04. CLIWEB/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java](<../../04. CLIWEB/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.


## 11 Cliente móvil

### 11.1 Estructura y responsabilidad

```text
El módulo 04. CLIMOV contiene la interfaz móvil. Se ejecuta después del motor y del servidor. Antes de interpretar un error de la vista, comprobar su endpoint, la disponibilidad del contrato y la sesión. El consumidor de red adapta el contrato bancario a los modelos del cliente; la vista no debe decidir por sí sola si una cuenta puede modificarse.
```

### 11.2 Construcción y configuración

```text
$Movil = Join-Path $Proyecto '04. CLIMOV'
Push-Location $Movil
try {
  .\gradlew.bat "-PEUREKABANK_REST_URL=http://10.0.2.2:8080/WS_EurekaBank_REST_JAVA/api/eureka" assembleDebug
  if ($LASTEXITCODE -ne 0) { throw 'Falló Android' }
  .\gradlew.bat "-PEUREKABANK_REST_URL=http://10.0.2.2:8080/WS_EurekaBank_REST_JAVA/api/eureka" installDebug
} finally { Pop-Location }
El build usa compileSdk 35 y targetSdk 35; minSdk es 24. El plugin Android declara 8.9.1 y la compatibilidad de fuentes Android es Java 17, mientras los módulos Maven del servidor usan Java 21. No modificar el servidor a Java 17 para resolver el build de Android: son configuraciones de módulos diferentes. La propiedad EUREKABANK_REST_URL se aplica al construir y se incorpora a BuildConfig; reinstalar la APK después de cambiarla.
```

### 11.3 Controlador y navegación

```text
Archivo fuente: 04. CLIMOV/app/src/main/java/ec/edu/monster/controlador/ControladorCliente.java. Extracto para explicar la responsabilidad indicada; el archivo del repositorio conserva la implementación completa.
public final class ControladorCliente {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    private String usuario;
    private String token;
    private TransferenciaPendiente transferenciaPendiente;
    private List<Cuenta> cuentas = List.of();
    public boolean iniciarSesion(String usuario, String contrasena) throws IOException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException e) { this.token = null; this.usuario = null; throw e; }
        return true;
    }
    public List<Cuenta> cuentas() { return cuentas; }
    public String usuarioActual() { return usuario; }
    public boolean estaAutenticado() { return usuario != null && token != null; }
    public void cerrarSesion() throws IOException {
        String actual = token; token = null; usuario = null; cuentas = List.of();
        if (actual != null) cliente.cerrarSesion(actual);
    }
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
| Vista o entrada | 04. CLIMOV/app/src/main/java/ec/edu/monster/vista/ActividadPrincipal.java | Recibe la acción del usuario y presenta estados o resultados. |
| Controlador | 04. CLIMOV/app/src/main/java/ec/edu/monster/controlador/ControladorCliente.java | Coordina la vista con el consumidor del servicio. |
| Consumidor | 04. CLIMOV/app/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java | Construye las solicitudes y transforma las respuestas del servicio. |


1. Abrir el descriptor del módulo y restaurar sus dependencias. Confirmar que se usa el proyecto de esta variante.
2. Revisar el punto de entrada y su vínculo con la vista. Conservar nombres de paquetes, namespaces y recursos.
3. Seguir una acción desde la vista al controlador y al consumidor. El cliente envía la solicitud al endpoint de la variante; no abre conexiones directas a la BDD.
4. Configurar la dirección del servicio en el mecanismo que muestra la sección de configuración. Ejecutar primero una consulta para distinguir fallo de red, rechazo de sesión y error de negocio.

```powershell
Set-Location "04. CLIMOV"
gradle assembleDebug
```

Comprobar el resultado de compilación antes de ejecutar. Los comandos describen el procedimiento; no sustituyen la verificación de la configuración local.

### 11.7 Evidencia visual y relación con el procedimiento


![Cliente móvil RESTful Java: formulario de acceso actual GR09](<../../../capturas/gr09-documentacion/tg-1-3/mobile-login-current.png>)

Figura: Cliente móvil RESTful Java: formulario de acceso actual GR09.

Esta imagen se obtuvo abriendo la aplicación compilada de la variante en el emulador. Muestra el acceso y sus controles; no acredita una sesión ni una transacción. La navegación por cuentas y operaciones se describe en el procedimiento y en el código de interacción del capítulo.

### 11.8 Lista de comprobación de integración


| Comprobación | Acción | Resultado esperado |
| --- | --- | --- |
| Acceso | Abrir el cliente y autenticar con datos del laboratorio | Acceso autorizado o mensaje de rechazo explícito |
| Cuenta activa | Seleccionar una cuenta de la lista | Las consultas se refieren a esa cuenta |
| Conectividad | Consultar movimientos | Respuesta del servicio o error de transporte identificable |
| Cierre | Cerrar sesión y reintentar una acción protegida | El cliente solicita autenticación |



### 11.9 Lectura del código de interacción

Archivo de referencia: [04. CLIMOV/app/src/main/java/ec/edu/monster/controlador/ControladorCliente.java](<../../04. CLIMOV/app/src/main/java/ec/edu/monster/controlador/ControladorCliente.java>).

Métodos declarados que permiten localizar las acciones de la interfaz: `iniciarSesion`, `refrescarCuentas`, `cuentas`, `usuarioActual`, `estaAutenticado`, `cerrarSesion`, `traerMovimientos`, `registrarDeposito`, `registrarRetiro`, `transferir`, `exigirSesion`, `expirarSiCorresponde`, `TransferenciaPendiente`.

El siguiente método se reproduce completo desde el archivo para mostrar el paso de la acción de acceso hacia la lógica del cliente. Leer sus llamadas y sus ramas de error junto con el consumidor indicado en la tabla de componentes.

```java
public boolean iniciarSesion(String usuario, String contrasena) throws IOException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException e) { this.token = null; this.usuario = null; throw e; }
        return true;
    }
```

Al mantener esta capa, comprobar la validación de los campos, el estado de sesión y la actualización de la vista cuando llega la respuesta. Un mensaje de error debe conservar suficiente contexto para distinguir credenciales rechazadas y una conexión no disponible. No incluir contraseñas ni tokens en los mensajes o capturas.

El transporte se encuentra en [04. CLIMOV/app/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java](<../../04. CLIMOV/app/src/main/java/ec/edu/monster/servicios/ClienteEurekaRest.java>). Revisar allí la creación de solicitudes y la interpretación de respuestas antes de cambiar los campos de una vista. La elección del protocolo no se resuelve modificando el SQL desde el cliente.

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
| Cerrar sesión | 200 | Sesión cerrada |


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
SELECT chr_cuencodigo, int_movinumero, chr_tipocodigo, dec_moviimporte
FROM Movimiento WHERE chr_cuencodigo='00100001'
ORDER BY int_movinumero DESC LIMIT 5;
```

Consulta de lectura realizada sobre el estado existente. Los movimientos visibles pueden ser anteriores a la verificación del contrato; su presencia no convierte un formulario posterior en una ejecución confirmada.

### 12.5 Pruebas de código y controles previos a entregar

Revisar las pruebas presentes en el módulo antes de ejecutarlas. En REST Java, el servidor incluye pruebas de validación de transferencias y cuentas asignadas; en SOAP Java existen pruebas del cliente de escritorio. Conservar la salida del runner correspondiente y el nombre del módulo. Un build con omisión de tests no se debe reportar como una ejecución de pruebas.

```text
mvn -f (Join-Path $Proyecto '04. SERVIDOR/pom.xml') test
# Revisar asimismo las pruebas presentes en 04. CLIESC y su ejecutor.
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

Para MySQL, utilizar una herramienta de respaldo del motor, por ejemplo mysqldump con una cuenta autorizada. Solicitar la contraseña interactivamente y guardar el resultado en una ruta de respaldo propia. La opción de transacción consistente es útil cuando las tablas y la actividad permiten esa modalidad. Revisar también rutinas y otros objetos que deban acompañar los datos.

```text
mysqldump -h 127.0.0.1 -P 3306 -u USUARIO_RESPALDO -p `
 --single-transaction --routines --triggers eurekabank_gr09 `
 --result-file="C:\ruta\de\respaldo\eurekabank_gr09.sql"
```

Para recuperar, preparar un destino de prueba y revisar las instrucciones contenidas en el volcado antes de importarlo. Un archivo que incluya CREATE DATABASE o USE puede seleccionar su base original aunque el operador pensara usar otra. Validar el nombre de destino antes de ejecutar y repetir después las consultas de integridad y el acceso de un usuario de prueba.

### 13.4 Cambios de esquema y actualización de aplicaciones

Comparar la estructura actual con los scripts de la revisión objetivo y respaldar antes de alterar. Aplicar las migraciones necesarias en orden, sin volver a ejecutar una migración que crea objetos ya presentes. Después desplegar el servicio y validar su contrato; actualizar clientes si cambian campos, tipos o rutas. Mantener la combinación de versión de servicio, clientes y esquema usada durante las pruebas.

No corregir una incompatibilidad creando clases directamente dentro de target, bin u obj: esas carpetas se reconstruyen. Los cambios se realizan en fuentes y descriptores, se compilan y se despliegan de nuevo. Si una actualización falla, recuperar la revisión compatible y el estado de datos previsto por el plan de recuperación, conservando los registros para identificar la causa.

### 13.5 Criterio de una instalación mantenible

La instalación queda documentada cuando otra persona puede identificar el motor y esquema, el proceso servidor, su dirección efectiva, las variables de conexión y los artefactos usados por cada cliente. Debe poder ejecutar una consulta, reconocer un rechazo de negocio y localizar los registros sin conocer el perfil Windows del desarrollador original. Registrar las diferencias locales en una nota de operación junto a la revisión desplegada.

```text
Las capturas del explorador y del código se tomaron en Visual Studio Code con los módulos originales abiertos. El árbol muestra directorios reales; los espacios de trabajo temporales solo seleccionan las carpetas y ajustan la presentación. Las imágenes no acreditan una compilación ni una ejecución satisfactoria. Los PNG y su manifiesto de procedencia están en capturas/ide; las vistas de componentes compartidos se incluyen una sola vez y después se referencian.
```

## 14 Anexos y trazabilidad

### 14.1 Lectura de evidencias

```text
Las capturas técnicas propias proceden de consultas del entorno y lecturas de archivos del repositorio. Sus registros y manifiestos se encuentran bajo capturas/tecnicas. Los recortes de código capturados se conservan en capturas/configuracion-codigo; este manual utiliza en su lugar fragmentos editables donde resultan más útiles. No se repiten capturas idénticas para aparentar casos distintos.
```

### 14.2 Índice de archivos explicados

Las rutas siguientes se expresan respecto de la carpeta del proyecto. Permiten encontrar la implementación completa de los fragmentos del manual y verificar un cambio antes de reconstruir. Los scripts SQL, modelos gráficos y capturas tienen sus ubicaciones indicadas en sus secciones respectivas.


| Archivo del proyecto | Uso en el manual |
| --- | --- |
| 03. BDD/Crea_BD.sql | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLICON/src/main/java/ec/edu/monster/controlador/ControladorConsola.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLIESC/src/main/java/ec/edu/monster/controlador/ControladorEscritorio.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLIMOV/app/src/main/java/ec/edu/monster/controlador/ControladorCliente.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. CLIWEB/src/main/java/ec/edu/monster/controlador/ServletInicioSesion.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/db/ConexionDB.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/db/EurekaBankDao.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/modelo/CuentaDto.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/servicios/EurekaBankService.java | Configuración o implementación explicada en el capítulo correspondiente. |
| 04. SERVIDOR/src/main/java/ec/edu/monster/servicios/TransferenciaValidator.java | Configuración o implementación explicada en el capítulo correspondiente. |


## 15 Conclusiones y recomendaciones

La puesta en marcha depende de una cadena verificable: motor y esquema, proceso servidor, contrato publicado, sesión autorizada y cliente correctamente configurado. El acceso a cuentas y las reglas de operaciones se centralizan en el servidor, por lo que la coincidencia visual de interfaces no elimina las diferencias de protocolo, puerto, clases y tratamiento de errores entre variantes.

Las evidencias de la revisión confirman autenticación, consultas, rechazo de una transferencia a la misma cuenta, conservación de saldos y cierre de sesión. Una transferencia exitosa requiere un juego de datos apropiado y una verificación transaccional separada. El funcionamiento móvil se acredita por una sesión ejecutada en el dispositivo, no por el resultado de compilación de la APK.

Mantener el manual junto a los cambios de rutas, esquemas y contratos. Repetir las comprobaciones de lectura después de actualizar el servidor y preparar datos aislados para pruebas monetarias. Conservar las capturas que distingan un estado relevante y reemplazar las repeticiones por referencias a una única evidencia o por resultados tabulados.


## 16 Anexos de instalación y fuentes verificables

### 16.1 Referencias de implementación

La evidencia técnica de esta variante son sus descriptores, fuentes y scripts. Los archivos enlazados conservan el contexto completo de los extractos explicados en los capítulos anteriores.

- [04. SERVIDOR/pom.xml](<../../04. SERVIDOR/pom.xml>).
- [04. CLIESC/pom.xml](<../../04. CLIESC/pom.xml>).
- [04. CLICON/pom.xml](<../../04. CLICON/pom.xml>).
- [04. CLIWEB/pom.xml](<../../04. CLIWEB/pom.xml>).

### 16.2 Scripts SQL completos y editables

Revisar el destino y distinguir creación inicial, carga y migración antes de ejecutar. El bloque conserva el archivo fuente; una migración no implica borrar una base existente. Las claves locales se sustituyen por `<CLAVE_LOCAL>` en el documento.

#### 16.2.1 Carga_Datos.sql

Fuente: [Carga_Datos.sql](<../../03. BDD/Carga_Datos.sql>).

```sql
/*
Empresa        :  EurekaBank
Software       :  Sistema de Cuentas de Ahorro
DBMS           :  MySQL Server
Base de Datos  :  eurekabank_gr09
Script         :  Carga Datos
Responsable    :  Ing. Eric Gustavo Coronel Castillo
Email          :  gcoronelc@gmail.com
Sitio Web      :  www.desarrollasoftware.com
Blog           :  http://gcoronelc.blogspot.com
*/

-- =============================================
-- Seleccionar la base de datos
-- =============================================

USE eurekabank_gr09;
set names utf8;


-- =============================================
-- Cargar Datos de Prueba
-- =============================================

-- Tabla: Moneda

INSERT INTO Moneda values ( '01', 'Soles' );
INSERT INTO Moneda values ( '02', 'Dolares' );
INSERT INTO Moneda values ( '03', 'Euros' );

-- Tabla: CargoMantenimiento

INSERT INTO CargoMantenimiento values ( '01', 3500.00, 7.00 );
INSERT INTO CargoMantenimiento values ( '02', 1200.00, 2.50 );
INSERT INTO CargoMantenimiento values ( '03', 1500.00, 3.00 );

-- Tabla: CargoMovimiento

INSERT INTO CostoMovimiento values ( '01', 2.00 );
INSERT INTO CostoMovimiento values ( '02', 0.60 );
INSERT INTO CostoMovimiento values ( '03', 0.50 );

-- Tabla: InteresMensual

INSERT INTO InteresMensual values ( '01', 0.70 );
INSERT INTO InteresMensual values ( '02', 0.60 );
INSERT INTO InteresMensual values ( '03', 0.50 );

-- Tabla: TipoMovimiento

INSERT INTO TipoMovimiento values( '001', 'Apertura de Cuenta', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '002', 'Cancelar Cuenta', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '003', 'Deposito', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '004', 'Retiro', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '005', 'Interes', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '006', 'Mantenimiento', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '007', 'ITF', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '008', 'Transferencia', 'INGRESO', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '009', 'Transferencia', 'SALIDA', 'ACTIVO' );
INSERT INTO TipoMovimiento values( '010', 'Cargo por Movimiento', 'SALIDA', 'ACTIVO' );

-- Tabla: Sucursal

INSERT INTO Sucursal values( '001', 'Sipan', 'Chiclayo', 'Av. Balta 1456', 2 );
INSERT INTO Sucursal values( '002', 'Chan Chan', 'Trujillo', 'Jr. Independencia 456', 3 );
INSERT INTO Sucursal values( '003', 'Los Olivos', 'Lima', 'Av. Central 1234', 0 );
INSERT INTO Sucursal values( '004', 'Pardo', 'Lima', 'Av. Pardo 345 - Miraflores', 0 );
INSERT INTO Sucursal values( '005', 'Misti', 'Arequipa', 'Bolivar 546', 0 );
INSERT INTO Sucursal values( '006', 'Machupicchu', 'Cusco', 'Calle El Sol 534', 0 );
INSERT INTO Sucursal values( '007', 'Grau', 'Piura', 'Av. Grau 1528', 0 );


-- Tabla: Empleado

INSERT INTO Empleado VALUES( '9999', 'Internet', 'Internet', 'internet', 'Internet', 'internet' );
INSERT INTO Empleado VALUES( '0001', 'Romero', 'Castillo', 'Carlos Alberto', 'Trujillo', 'Call1 1 Nro. 456' );
INSERT INTO Empleado VALUES( '0002', 'Castro', 'Vargas', 'Lidia', 'Lima', 'Federico Villarreal 456 - SMP' );
INSERT INTO Empleado VALUES( '0003', 'Reyes', 'Ortiz', 'Claudia', 'Lima', 'Av. AviaciÃ³n 3456 - San Borja' );
INSERT INTO Empleado VALUES( '0004', 'Ramos', 'Garibay', 'Angelica', 'Chiclayo', 'Calle Barcelona 345' );
INSERT INTO Empleado VALUES( '0005', 'Ruiz', 'Zabaleta', 'Claudia', 'Cusco', 'Calle Cruz Verde 364' );
INSERT INTO Empleado VALUES( '0006', 'Cruz', 'Tarazona', 'Ricardo', 'Areguipa', 'Calle La Gruta 304' );
INSERT INTO Empleado VALUES( '0007', 'Diaz', 'Flores', 'Edith', 'Lima', 'Av. Pardo 546' );
INSERT INTO Empleado VALUES( '0008', 'Sarmiento', 'Bellido', 'Claudia Rocio', 'Areguipa', 'Calle Alfonso Ugarte 1567' );
INSERT INTO Empleado VALUES( '0009', 'Pachas', 'Sifuentes', 'Luis Alberto', 'Trujillo', 'Francisco Pizarro 1263' );
INSERT INTO Empleado VALUES( '0010', 'Tello', 'Alarcon', 'Hugo Valentin', 'Cusco', 'Los Angeles 865' );
INSERT INTO Empleado VALUES( '0011', 'Carrasco', 'Vargas', 'Pedro Hugo', 'Chiclayo', 'Av. Balta 1265' );
INSERT INTO Empleado VALUES( '0012', 'Mendoza', 'Jara', 'Monica Valeria', 'Lima', 'Calle Las Toronjas 450' );
INSERT INTO Empleado VALUES( '0013', 'Espinoza', 'Melgar', 'Victor Eduardo', 'Huancayo', 'Av. San Martin 6734 Dpto. 508 ' );
INSERT INTO Empleado VALUES( '0014', 'Hidalgo', 'Sandoval', 'Milagros Leonor', 'Chiclayo', 'Av. Luis Gonzales 1230' );


-- Tabla: Usuario

INSERT INTO Usuario VALUES( '9999',  'internet',     SHA('internet'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0001',  'cromero',      SHA('chicho'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0002',  'lcastro',      SHA('flaca'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0003',  'creyes',       SHA('linda'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0004',  'aramos',       SHA('china'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0005',  'cvalencia',    SHA('angel'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0006',  'rcruz',        SHA('cerebro'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0007',  'ediaz',        SHA('princesa'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0008',  'csarmiento',   SHA('chinita'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0009',  'lpachas',      SHA('gato'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0010',  'htello',       SHA('machupichu'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0011',  'pcarrasco',    SHA('tinajones'), 'ACTIVO' );

-- Tabla: Modulo

INSERT INTO Modulo VALUES( 1, 'Procesos', 'ACTIVO');
INSERT INTO Modulo VALUES( 2, 'Tablas', 'ACTIVO');
INSERT INTO Modulo VALUES( 3, 'Consultas', 'ACTIVO');
INSERT INTO Modulo VALUES( 4, 'Reportes', 'ACTIVO');
INSERT INTO Modulo VALUES( 5, 'Util', 'ACTIVO');
INSERT INTO Modulo VALUES( 6, 'Seguridad', 'ACTIVO');

-- Tabla: Permiso

-- Usuario: 0001
INSERT INTO Permiso VALUES( '0001', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0001', 6, 'ACTIVO');

-- Usuario: 0002
INSERT INTO Permiso VALUES( '0002', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0002', 5, 'CANCELADO');
INSERT INTO Permiso VALUES( '0002', 6, 'CANCELADO');

-- Usuario: 0003
INSERT INTO Permiso VALUES( '0003', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 2, 'CANCELADO');
INSERT INTO Permiso VALUES( '0003', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0003', 6, 'CANCELADO');

-- Usuario: 0004
INSERT INTO Permiso VALUES( '0004', 1, 'CANCELADO');
INSERT INTO Permiso VALUES( '0004', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0004', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0004', 4, 'CANCELADO');
INSERT INTO Permiso VALUES( '0004', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0004', 6, 'CANCELADO');

-- Usuario: 0005
INSERT INTO Permiso VALUES( '0005', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 2, 'CANCELADO');
INSERT INTO Permiso VALUES( '0005', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0005', 6, 'CANCELADO');

-- Usuario: 0006
INSERT INTO Permiso VALUES( '0006', 1, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 4, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0006', 6, 'ACTIVO');

-- Usuario: 0007
INSERT INTO Permiso VALUES( '0007', 1, 'CANCELADO');
INSERT INTO Permiso VALUES( '0007', 2, 'ACTIVO');
INSERT INTO Permiso VALUES( '0007', 3, 'ACTIVO');
INSERT INTO Permiso VALUES( '0007', 4, 'CANCELADO');
INSERT INTO Permiso VALUES( '0007', 5, 'ACTIVO');
INSERT INTO Permiso VALUES( '0007', 6, 'CANCELADO');


-- Asignado

INSERT INTO Asignado values( '000001', '001', '0004', '20071115', null );
INSERT INTO Asignado values( '000002', '002', '0001', '20071120', null );
INSERT INTO Asignado values( '000003', '003', '0002', '20071128', null );
INSERT INTO Asignado values( '000004', '004', '0003', '20071212', '20080325' );
INSERT INTO Asignado values( '000005', '005', '0006', '20071220', null );
INSERT INTO Asignado values( '000006', '006', '0005', '20080105', null );
INSERT INTO Asignado values( '000007', '004', '0007', '20080107', null );
INSERT INTO Asignado values( '000008', '005', '0008', '20080107', null );
INSERT INTO Asignado values( '000009', '001', '0011', '20080108', null );
INSERT INTO Asignado values( '000010', '002', '0009', '20080108', null );
INSERT INTO Asignado values( '000011', '006', '0010', '20080108', null );

-- Tabla: Parametro

INSERT INTO Parametro values( '001', 'ITF - Impuesto a la Transacciones Financieras', '0.08', 'ACTIVO' );
INSERT INTO Parametro values( '002', 'NÃºmero de Operaciones Sin Costo', '15', 'ACTIVO' );

-- Tabla: Cliente

INSERT INTO Cliente values( '00001', 'CORONEL', 'CASTILLO', 'ERIC GUSTAVO', '06914897', 'LIMA', 'LOS OLIVOS', '996-664-457', 'gcoronelc@gmail.com' );
INSERT INTO Cliente values( '00002', 'VALENCIA', 'MORALES', 'PEDRO HUGO', '01576173', 'LIMA', 'MAGDALENA', '924-7834', 'pvalencia@terra.com.pe' );
INSERT INTO Cliente values( '00003', 'MARCELO', 'VILLALOBOS', 'RICARDO', '10762367', 'LIMA', 'LINCE', '993-62966', 'ricardomarcelo@hotmail.com' );
INSERT INTO Cliente values( '00004', 'ROMERO', 'CASTILLO', 'CARLOS ALBERTO', '06531983', 'LIMA', 'LOS OLIVOS', '865-84762', 'c.romero@hotmail.com' );
INSERT INTO Cliente values( '00005', 'ARANDA', 'LUNA', 'ALAN ALBERTO', '10875611', 'LIMA', 'SAN ISIDRO', '834-67125', 'a.aranda@hotmail.com' );
INSERT INTO Cliente values( '00006', 'AYALA', 'PAZ', 'JORGE LUIS', '10679245', 'LIMA', 'SAN BORJA', '963-34769', 'j.ayala@yahoo.com' );
INSERT INTO Cliente values( '00007', 'CHAVEZ', 'CANALES', 'EDGAR RAFAEL', '10145693', 'LIMA', 'MIRAFLORES', '999-96673', 'e.chavez@gmail.com' );
INSERT INTO Cliente values( '00008', 'FLORES', 'CHAFLOQUE', 'ROSA LIZET', '10773456', 'LIMA', 'LA MOLINA', '966-87567', 'r.florez@hotmail.com' );
INSERT INTO Cliente values( '00009', 'FLORES', 'CASTILLO', 'CRISTIAN RAFAEL', '10346723', 'LIMA', 'LOS OLIVOS', '978-43768', 'c.flores@hotmail.com' );
INSERT INTO Cliente values( '00010', 'GONZALES', 'GARCIA', 'GABRIEL ALEJANDRO', '10192376', 'LIMA', 'SAN MIGUEL', '945-56782', 'g.gonzales@yahoo.es' );
INSERT INTO Cliente values( '00011', 'LAY', 'VALLEJOS', 'JUAN CARLOS', '10942287', 'LIMA', 'LINCE', '956-12657', 'j.lay@peru.com' );
INSERT INTO Cliente values( '00012', 'MONTALVO', 'SOTO', 'DEYSI LIDIA', '10612376', 'LIMA', 'SURCO', '965-67235', 'd.montalvo@hotmail.com' );
INSERT INTO Cliente values( '00013', 'RICALDE', 'RAMIREZ', 'ROSARIO ESMERALDA', '10761324', 'LIMA', 'MIRAFLORES', '991-23546', 'r.ricalde@gmail.com' );
INSERT INTO Cliente values( '00014', 'RODRIGUEZ', 'FLORES', 'ENRIQUE MANUEL', '10773345', 'LIMA', 'LINCE', '976-82838', 'e.rodriguez@gmail.com' );
INSERT INTO Cliente values( '00015', 'ROJAS', 'OSCANOA', 'FELIX NINO', '10238943', 'LIMA', 'LIMA', '962-32158', 'f.rojas@yahoo.com' );
INSERT INTO Cliente values( '00016', 'TEJADA', 'DEL AGUILA', 'TANIA LORENA', '10446791', 'LIMA', 'PUEBLO LIBRE', '966-23854', 't.tejada@hotmail.com' );
INSERT INTO Cliente values( '00017', 'VALDEVIESO', 'LEYVA', 'LIDIA ROXANA', '10452682', 'LIMA', 'SURCO', '956-78951', 'r.valdivieso@terra.com.pe' );
INSERT INTO Cliente values( '00018', 'VALENTIN', 'COTRINA', 'JUAN DIEGO', '10398247', 'LIMA', 'LA MOLINA', '921-12456', 'j.valentin@terra.com.pe' );
INSERT INTO Cliente values( '00019', 'YAURICASA', 'BAUTISTA', 'YESABETH', '10934584', 'LIMA', 'MAGDALENA', '977-75777', 'y.yauricasa@terra.com.pe' );
INSERT INTO Cliente values( '00020', 'ZEGARRA', 'GARCIA', 'FERNANDO MOISES', '10772365', 'LIMA', 'SAN ISIDRO', '936-45876', 'f.zegarra@hotmail.com' );

-- Tabla: Cuenta

INSERT INTO Cuenta values('00200001','01','002','0001','00008',7000,'20080105','ACTIVO',15,'123456');
INSERT INTO Cuenta values('00200002','01','002','0001','00001',6800,'20080109','ACTIVO',3,'123456');
INSERT INTO Cuenta values('00200003','02','002','0001','00007',6000,'20080111','ACTIVO',6,'123456');
INSERT INTO Cuenta values('00100001','01','001','0004','00005',6900,'20080106','ACTIVO',7,'123456');
INSERT INTO Cuenta values('00100002','02','001','0004','00005',4500,'20080108','ACTIVO',4,'123456');
INSERT INTO Cuenta values('00100003','01','001','0004','00005',4000,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00100004','02','001','0004','00005',3000,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00100005','03','001','0004','00005',2500,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00100006','03','001','0004','00005',1800,'20080110','ACTIVO',0,'123456');
INSERT INTO Cuenta values('00300001','01','003','0002','00010',0000,'20080107','CANCELADO',3,'123456');


-- Tabla: Movimiento

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',01,'20080108','0004','001',1800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',02,'20080125','0004','004',1000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',03,'20080213','0004','003',2200,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100002',04,'20080308','0004','003',1500,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',01,'20080106','0004','001',2800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',02,'20080115','0004','003',3200,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',03,'20080120','0004','004',0800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',04,'20080214','0004','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',05,'20080225','0004','004',0500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',06,'20080303','0004','004',0800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00100001',07,'20080315','0004','003',1000,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',01,'20080111','0001','001',2500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',02,'20080117','0001','003',1500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',03,'20080120','0001','004',0500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',04,'20080209','0001','004',0500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',05,'20080225','0001','003',3500,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200003',06,'20080311','0001','004',0500,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200002',01,'20080109','0001','001',3800,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200002',02,'20080120','0001','003',4200,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200002',03,'20080306','0001','004',1200,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',01,'20080105','0001','001',5000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',02,'20080107','0001','003',4000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',03,'20080109','0001','004',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',04,'20080111','0001','003',1000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',05,'20080113','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',06,'20080115','0001','004',4000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',07,'20080119','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',08,'20080121','0001','004',3000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',09,'20080123','0001','003',7000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',10,'20080127','0001','004',1000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',11,'20080130','0001','004',3000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',12,'20080204','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',13,'20080208','0001','004',4000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',14,'20080213','0001','003',2000,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00200001',15,'20080219','0001','004',1000,null);

INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00300001',01,'20080107','0002','001',5600,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00300001',02,'20080118','0002','003',1400,null);
INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) VALUES ('00300001',03,'20080125','0002','002',7000,null);


--  Tabla: Contador

INSERT INTO Contador Values( 'Moneda', 2, 2 );
INSERT INTO Contador Values( 'TipoMovimiento', 10, 3 );
INSERT INTO Contador Values( 'Sucursal', 7, 3 );
INSERT INTO Contador Values( 'Empleado', 14, 4 );
INSERT INTO Contador Values( 'Asignado', 11, 6 );
INSERT INTO Contador Values( 'Parametro', 2, 3 );
INSERT INTO Contador Values( 'Cliente', 20, 5 );

-- Tabla Credenciales

INSERT INTO Credenciales (usuario, contrasena, chr_cliecodigo)
VALUES ('MONSTER', 'pbkdf2-sha256$600000$EjRWeJq83vARIjNEVWZ3iA$aHpJvNp-1xYyxGCK0izXkt8PmAzZ2cVZGg3ttdif1Wo', '00005');
```

#### 16.2.2 Crea_BD.sql

Fuente: [Crea_BD.sql](<../../03. BDD/Crea_BD.sql>).

```sql
/*
Empresa        :  EurekaBank
Software       :  Sistema de Cuentas de Ahorro
DBMS           :  MySQL Server
Base de Datos  :  eurekabank_gr09
Script         :  Crea la Base de Datos
Responsable    :  Ing. Eric Gustavo Coronel Castillo
Email          :  gcoronelc@gmail.com
Sitio Web      :  http://www.desarrollasoftware.com
Blog           :  http://gcoronelc.blogspot.com
*/

-- =============================================
-- Ultimos cambios
-- =============================================
/*

02-Junio-2017
   En la tabla EMPLEADO se ha modificado las columnas vch_emplusuario y vch_emplclave 
   para que acepten NULL, esto debido por que no todos los empleados deben tener
   cuentas para utilizar las aplicaciones.
   Quiere decir, que la creación de cuentas de usuario es un proceso independiente
   del mantenimiento de los datos del empleado.
   En el archivo Carga_Datos.sql se han agregado algunos registros de empleados
   con los campos vch_emplusuario y vch_emplclave nulos para ilustrar los cambios.
   
14-Jun-2017
   Se crea la tala para el log de sesiones.

20-Jun-2017
   Se agrega tablas para el modulo de seguridad.
   
*/                                                       


-- =============================================
-- Creación de la Base de Datos
-- =============================================
CREATE DATABASE IF NOT EXISTS eurekabank_gr09;


-- =============================================
-- Seleccionar la Base de Datos
-- =============================================

USE eurekabank_gr09;
SET NAMES 'utf8';


-- =============================================
-- Creación de los Objetos de la Base de Datos
-- =============================================


CREATE TABLE TipoMovimiento (
	chr_tipocodigo       CHAR(3) NOT NULL,
	vch_tipodescripcion  VARCHAR(40) NOT NULL,
	vch_tipoaccion       VARCHAR(10) NOT NULL,
	vch_tipoestado       VARCHAR(15) DEFAULT 'ACTIVO' NOT NULL,
	CONSTRAINT PK_TipoMovimiento 
		PRIMARY KEY (chr_tipocodigo),
	CONSTRAINT chk_tipomovimiento_vch_tipoaccion
		CHECK (vch_tipoaccion IN ('INGRESO', 'SALIDA')),
	CONSTRAINT chk_tipomovimiento_vch_tipoestado
		CHECK (vch_tipoestado IN ('ACTIVO', 'ANULADO', 'CANCELADO'))						
) ENGINE = INNODB ;


CREATE TABLE Sucursal (
	chr_sucucodigo       CHAR(3) NOT NULL,
	vch_sucunombre       VARCHAR(50) NOT NULL,
	vch_sucuciudad       VARCHAR(30) NOT NULL,
	vch_sucudireccion    VARCHAR(50) NULL,
		int_sucucontcuenta   INTEGER NOT NULL,
	CONSTRAINT PK_Sucursal 
		PRIMARY KEY (chr_sucucodigo)
) ENGINE = INNODB ;


CREATE TABLE Empleado (
	chr_emplcodigo       CHAR(4) NOT NULL,
	vch_emplpaterno      VARCHAR(25) NOT NULL,
	vch_emplmaterno      VARCHAR(25) NOT NULL,
	vch_emplnombre       VARCHAR(30) NOT NULL,
	vch_emplciudad       VARCHAR(30) NOT NULL,
	vch_empldireccion    VARCHAR(50) NULL,
	CONSTRAINT PK_Empleado PRIMARY KEY (chr_emplcodigo)
) ENGINE = INNODB ;


CREATE TABLE Modulo
(
	int_moducodigo       INTEGER NOT NULL,
	vch_modunombre       VARCHAR(50) NULL,
	vch_moduestado       VARCHAR(15) NOT NULL 
						           DEFAULT 'ACTIVO' 
		                   CHECK ( vch_moduestado IN ('ACTIVO', 'ANULADO', 'CANCELADO') ),
	CONSTRAINT PK_Modulo PRIMARY KEY (int_moducodigo)
) ENGINE = INNODB ;


CREATE TABLE Usuario
(
	chr_emplcodigo       CHAR(4) NOT NULL,
	vch_emplusuario      VARCHAR(20) NOT NULL,
	vch_emplclave        VARCHAR(50) NOT NULL,
  vch_emplestado       VARCHAR(15) NULL DEFAULT 'ACTIVO' 
                       CHECK ( vch_emplestado IN ('ACTIVO', 'ANULADO', 'CANCELADO') ),
	CONSTRAINT PK_Usuario PRIMARY KEY (chr_emplcodigo),
	CONSTRAINT U_Usuario_vch_emplusuario UNIQUE (vch_emplusuario),
	FOREIGN KEY FK_Usuario_Empleado (chr_emplcodigo) REFERENCES Empleado (chr_emplcodigo)
) ENGINE = INNODB ;


CREATE TABLE Permiso
(
	chr_emplcodigo       CHAR(4) NOT NULL,
	int_moducodigo       INTEGER NOT NULL,
	vch_permestado       VARCHAR(15) NOT NULL 
	                     DEFAULT 'ACTIVO' 
						           CHECK ( vch_permestado IN ('ACTIVO', 'ANULADO', 'CANCELADO') ),
	CONSTRAINT PK_Permiso PRIMARY KEY (chr_emplcodigo,int_moducodigo),
	FOREIGN KEY FK_Permiso_Modulo (int_moducodigo) REFERENCES Modulo (int_moducodigo),
	FOREIGN KEY FK_Permiso_Usuario (chr_emplcodigo) REFERENCES Usuario (chr_emplcodigo)
) ENGINE = INNODB ;


CREATE TABLE LOGSESSION( 
	ID                 INT NOT NULL AUTO_INCREMENT, 
	chr_emplcodigo     CHAR(4) NOT NULL, 
	fec_ingreso        DATETIME NOT NULL, 
	fec_salida         DATETIME NULL, 
	ip                 VARCHAR(20) NOT NULL DEFAULT 'NONE', 
  hostname           VARCHAR(100) NOT NULL DEFAULT 'NONE', 
	CONSTRAINT PK_LOG_SESSION PRIMARY KEY (ID), 
	CONSTRAINT fk_log_session_empleado 
		FOREIGN KEY (chr_emplcodigo) 
		REFERENCES Empleado (chr_emplcodigo) 
		ON DELETE RESTRICT 
		ON UPDATE RESTRICT 
) ENGINE = INNODB ;


CREATE TABLE Asignado (
	chr_asigcodigo       CHAR(6) NOT NULL,
	chr_sucucodigo       CHAR(3) NOT NULL,
	chr_emplcodigo       CHAR(4) NOT NULL,
	dtt_asigfechaalta    DATE NOT NULL,
	dtt_asigfechabaja    DATE NULL,
	CONSTRAINT PK_Asignado 
		PRIMARY KEY (chr_asigcodigo), 
	KEY idx_asignado01 (chr_emplcodigo),
	CONSTRAINT fk_asignado_empleado
		FOREIGN KEY (chr_emplcodigo)
		REFERENCES Empleado (chr_emplcodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT, 
	KEY idx_asignado02 (chr_sucucodigo),
	CONSTRAINT fk_asignado_sucursal
		FOREIGN KEY (chr_sucucodigo)
		REFERENCES Sucursal (chr_sucucodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT
) ENGINE = INNODB;

CREATE TABLE Cliente (
	chr_cliecodigo       CHAR(5) NOT NULL,
	vch_cliepaterno      VARCHAR(25) NOT NULL,
	vch_cliematerno      VARCHAR(25) NOT NULL,
	vch_clienombre       VARCHAR(30) NOT NULL,
	chr_cliedni          CHAR(8) NOT NULL,
	vch_clieciudad       VARCHAR(30) NOT NULL,
	vch_cliedireccion    VARCHAR(50) NOT NULL,
	vch_clietelefono     VARCHAR(20) NULL,
	vch_clieemail        VARCHAR(50) NULL,
	CONSTRAINT PK_Cliente 
		PRIMARY KEY (chr_cliecodigo)
) ENGINE = INNODB ;

CREATE TABLE Moneda (
	chr_monecodigo       CHAR(2) NOT NULL,
	vch_monedescripcion  VARCHAR(20) NOT NULL,
	CONSTRAINT PK_Moneda 
		PRIMARY KEY (chr_monecodigo)
) ENGINE = INNODB ;

CREATE TABLE Cuenta (
	chr_cuencodigo       CHAR(8) NOT NULL,
	chr_monecodigo       CHAR(2) NOT NULL,
	chr_sucucodigo       CHAR(3) NOT NULL,
	chr_emplcreacuenta   CHAR(4) NOT NULL,
	chr_cliecodigo       CHAR(5) NOT NULL,
	dec_cuensaldo        DECIMAL(12,2) NOT NULL,
	dtt_cuenfechacreacion DATE NOT NULL,
	vch_cuenestado       VARCHAR(15) DEFAULT 'ACTIVO' NOT NULL,
	int_cuencontmov      INTEGER NOT NULL,
	chr_cuenclave        CHAR(6) NOT NULL,
	CONSTRAINT chk_cuenta_chr_cuenestado
		CHECK (vch_cuenestado IN ('ACTIVO', 'ANULADO', 'CANCELADO')),
	CONSTRAINT PK_Cuenta 
		PRIMARY KEY (chr_cuencodigo), 
	KEY idx_cuenta01 (chr_cliecodigo),
	CONSTRAINT fk_cuenta_cliente
		FOREIGN KEY (chr_cliecodigo)
		REFERENCES Cliente (chr_cliecodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT, 
	KEY idx_cuenta02 (chr_emplcreacuenta),
	CONSTRAINT fk_cuente_empleado
		FOREIGN KEY (chr_emplcreacuenta)
		REFERENCES Empleado (chr_emplcodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT, 
	KEY idx_cuenta03 (chr_sucucodigo),
	CONSTRAINT fk_cuenta_sucursal
		FOREIGN KEY (chr_sucucodigo)
		REFERENCES Sucursal (chr_sucucodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT, 
	KEY idx_cuenta04 (chr_monecodigo),
	CONSTRAINT fk_cuenta_moneda
		FOREIGN KEY (chr_monecodigo)
		REFERENCES Moneda (chr_monecodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT
) ENGINE = INNODB ;

CREATE TABLE Movimiento (
	chr_cuencodigo       CHAR(8) NOT NULL,
	int_movinumero       INTEGER NOT NULL,
	dtt_movifecha        DATE NOT NULL,
	chr_emplcodigo       CHAR(4) NOT NULL,
	chr_tipocodigo       CHAR(3) NOT NULL,
	dec_moviimporte      DECIMAL(12,2) NOT NULL,
	chr_cuenreferencia   CHAR(8) NULL,
	CONSTRAINT chk_Movimiento_importe4
		CHECK (dec_moviimporte >= 0.0),		 
	CONSTRAINT PK_Movimiento 
		PRIMARY KEY (chr_cuencodigo, int_movinumero), 
	KEY idx_movimiento01 (chr_tipocodigo),
	CONSTRAINT fk_movimiento_tipomovimiento
		FOREIGN KEY (chr_tipocodigo)
		REFERENCES TipoMovimiento (chr_tipocodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT,
	KEY idx_movimiento02 (chr_emplcodigo),
	CONSTRAINT fk_movimiento_empleado
		FOREIGN KEY (chr_emplcodigo)
		REFERENCES Empleado (chr_emplcodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT, 
	KEY idx_movimiento03 (chr_cuencodigo),
	CONSTRAINT fk_movimiento_cuenta
		FOREIGN KEY (chr_cuencodigo)
		REFERENCES Cuenta (chr_cuencodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT
) ENGINE = INNODB ;

CREATE TABLE Parametro (
	chr_paracodigo       CHAR(3) NOT NULL,
	vch_paradescripcion  VARCHAR(50) NOT NULL,
	vch_paravalor        VARCHAR(70) NOT NULL,
	vch_paraestado       VARCHAR(15) DEFAULT 'ACTIVO' NOT NULL,
	CONSTRAINT chk_parametro_vch_paraestado
		CHECK (vch_paraestado IN ('ACTIVO', 'ANULADO', 'CANCELADO')),
	CONSTRAINT PK_Parametro 
		PRIMARY KEY (chr_paracodigo)
) ENGINE = INNODB ;

CREATE TABLE InteresMensual (
	chr_monecodigo       CHAR(2) NOT NULL,
	dec_inteimporte      DECIMAL(12,2) NOT NULL,
	CONSTRAINT PK_InteresMensual 
		PRIMARY KEY (chr_monecodigo), 
	KEY idx_interesmensual01 (chr_monecodigo),
	CONSTRAINT fk_interesmensual_moneda
		FOREIGN KEY (chr_monecodigo)
		REFERENCES Moneda (chr_monecodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT
) ENGINE = INNODB ;

CREATE TABLE CostoMovimiento (
	chr_monecodigo       CHAR(2) NOT NULL,
	dec_costimporte      DECIMAL(12,2) NOT NULL,
	CONSTRAINT PK_CostoMovimiento 
		PRIMARY KEY (chr_monecodigo), 
	KEY idx_costomovimiento (chr_monecodigo),
	CONSTRAINT fk_costomovimiento_moneda
		FOREIGN KEY (chr_monecodigo)
		REFERENCES Moneda (chr_monecodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT
) ENGINE = INNODB ;

CREATE TABLE CargoMantenimiento (
	chr_monecodigo       CHAR(2) NOT NULL,
	dec_cargMontoMaximo  DECIMAL(12,2) NOT NULL,
	dec_cargImporte      DECIMAL(12,2) NOT NULL,
	CONSTRAINT PK_CargoMantenimiento 
		PRIMARY KEY (chr_monecodigo), 
	KEY idx_cargomantenimiento01 (chr_monecodigo),
	CONSTRAINT fk_cargomantenimiento_moneda
		FOREIGN KEY (chr_monecodigo)
		REFERENCES Moneda (chr_monecodigo)
		ON DELETE RESTRICT
		ON UPDATE RESTRICT
) ENGINE = INNODB ;

CREATE TABLE Contador (
	vch_conttabla        VARCHAR(30) NOT NULL,
	int_contitem         INTEGER NOT NULL,
	int_contlongitud     INTEGER NOT NULL,
	CONSTRAINT PK_Contador 
		PRIMARY KEY (vch_conttabla)
) ENGINE = INNODB ;



CREATE TABLE Credenciales(
    usuario VARCHAR(30) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    chr_cliecodigo CHAR(5) NULL,
    CONSTRAINT PK_Credenciales PRIMARY KEY (usuario)
    ,CONSTRAINT FK_Credenciales_Cliente FOREIGN KEY (chr_cliecodigo) REFERENCES Cliente (chr_cliecodigo)
) ENGINE = INNODB;

CREATE TABLE Transferencias (
    id_transferencia CHAR(36) NOT NULL,
    usuario VARCHAR(30) NOT NULL,
    clave_operacion CHAR(36) NOT NULL,
    chr_cliecodigo CHAR(5) NOT NULL,
    chr_cuencodigo_origen CHAR(8) NOT NULL,
    chr_cuencodigo_destino CHAR(8) NOT NULL,
    dec_importe DECIMAL(12,2) NOT NULL,
    dtt_fecha DATETIME NOT NULL,
    CONSTRAINT PK_Transferencias PRIMARY KEY (id_transferencia),
    CONSTRAINT UQ_Transferencias_Usuario_Clave UNIQUE (usuario, clave_operacion),
    CONSTRAINT CK_Transferencias_Importe CHECK (dec_importe > 0),
    CONSTRAINT CK_Transferencias_Cuentas CHECK (chr_cuencodigo_origen <> chr_cuencodigo_destino),
    CONSTRAINT FK_Transferencias_Cliente FOREIGN KEY (chr_cliecodigo) REFERENCES Cliente (chr_cliecodigo),
    CONSTRAINT FK_Transferencias_Origen FOREIGN KEY (chr_cuencodigo_origen) REFERENCES Cuenta (chr_cuencodigo),
    CONSTRAINT FK_Transferencias_Destino FOREIGN KEY (chr_cuencodigo_destino) REFERENCES Cuenta (chr_cuencodigo)
) ENGINE = INNODB;

ALTER TABLE Movimiento ADD COLUMN id_transferencia CHAR(36) NULL;
ALTER TABLE Movimiento ADD CONSTRAINT FK_Movimiento_Transferencias
    FOREIGN KEY (id_transferencia) REFERENCES Transferencias (id_transferencia)
    ON DELETE RESTRICT ON UPDATE RESTRICT;
USE eurekabank_gr09;
```

#### 16.2.3 Migrar_Transferencias_MySQL.sql

Fuente: [Migrar_Transferencias_MySQL.sql](<../../03. BDD/Migrar_Transferencias_MySQL.sql>).

```sql
-- MIGRACION PARA ESQUEMAS LEGADOS: usar solo antes de aplicar el soporte actual de transferencias.
-- No ejecutar en una instalacion nueva ni despues del script vigente de creacion del esquema:
-- este ya crea Transferencias y agrega Movimiento.id_transferencia y su clave foranea.
-- Este archivo usa CREATE TABLE y ALTER TABLE sin proteccion de repeticion; volver a ejecutarlo
-- sobre esos objetos provoca errores por tabla, columna o restriccion ya existentes.
-- Antes de migrar, respaldar la base y validar la asociacion de Credenciales.chr_cliecodigo.
USE eurekabank_gr09;

SET @ddl = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'Credenciales' AND COLUMN_NAME = 'chr_cliecodigo'),
    'SELECT 1',
    'ALTER TABLE Credenciales ADD COLUMN chr_cliecodigo CHAR(5) NULL'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE()
        AND TABLE_NAME = 'Credenciales' AND CONSTRAINT_NAME = 'FK_Credenciales_Cliente'),
    'SELECT 1',
    'ALTER TABLE Credenciales ADD CONSTRAINT FK_Credenciales_Cliente FOREIGN KEY (chr_cliecodigo) REFERENCES Cliente (chr_cliecodigo) ON DELETE RESTRICT ON UPDATE RESTRICT'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

CREATE TABLE Transferencias (
    id_transferencia CHAR(36) NOT NULL,
    usuario VARCHAR(30) NOT NULL,
    clave_operacion CHAR(36) NOT NULL,
    chr_cliecodigo CHAR(5) NOT NULL,
    chr_cuencodigo_origen CHAR(8) NOT NULL,
    chr_cuencodigo_destino CHAR(8) NOT NULL,
    dec_importe DECIMAL(12,2) NOT NULL,
    dtt_fecha DATETIME NOT NULL,
    CONSTRAINT PK_Transferencias PRIMARY KEY (id_transferencia),
    CONSTRAINT UQ_Transferencias_Usuario_Clave UNIQUE (usuario, clave_operacion),
    CONSTRAINT CK_Transferencias_Importe CHECK (dec_importe > 0),
    CONSTRAINT CK_Transferencias_Cuentas CHECK (chr_cuencodigo_origen <> chr_cuencodigo_destino),
    CONSTRAINT FK_Transferencias_Cliente FOREIGN KEY (chr_cliecodigo) REFERENCES Cliente (chr_cliecodigo),
    CONSTRAINT FK_Transferencias_Origen FOREIGN KEY (chr_cuencodigo_origen) REFERENCES Cuenta (chr_cuencodigo),
    CONSTRAINT FK_Transferencias_Destino FOREIGN KEY (chr_cuencodigo_destino) REFERENCES Cuenta (chr_cuencodigo)
) ENGINE = INNODB;

ALTER TABLE Movimiento
    ADD COLUMN id_transferencia CHAR(36) NULL,
    ADD CONSTRAINT FK_Movimiento_Transferencias FOREIGN KEY (id_transferencia)
        REFERENCES Transferencias (id_transferencia)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

GRANT INSERT ON eurekabank_gr09.Transferencias
    TO 'eurekabank_gr09_app'@'127.0.0.1';
GRANT INSERT (id_transferencia) ON eurekabank_gr09.Movimiento
    TO 'eurekabank_gr09_app'@'127.0.0.1';

-- Asigne chr_cliecodigo solo tras validar la identidad del titular. No se infiere desde el nombre de usuario.
```

### 16.3 Herramienta Gradle del cliente móvil

El checkout de TG.1.3 no incluye el JAR del wrapper. Para la construcción documentada se utilizó la distribución Gradle 9.7.1 instalada y un JDK 21. Instalar esa distribución, añadir su carpeta bin al PATH y ejecutar `gradle assembleDebug` desde `04. CLIMOV`. Comprobar la versión con `gradle --version`.


### 16.4 Registro de evidencia visual

- `TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/05_ARQUITECTURA/GR09_Arquitectura_Arquitectura EurekaBank.png`. SHA-256: `b9d827acb1cf3d247044a7faf702aefba9113651f28889794b9166a65d0c8384`. TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/05_ARQUITECTURA/GR09_Arquitectura_Arquitectura EurekaBank.png
- `TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL.png`. SHA-256: `e39e9b889eab883354fe800af408df9698f077d460bdfe09c2eef0a182e0e9f2`. TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL.png
- `capturas/gr09-documentacion/tg-1-3/desktop-login-current.png`. SHA-256: `e8b8e1412f557b01f271865ccf7a137856339ae030c569726b9d00b605830d58`. Vista Swing del código compilado renderizada sin servicio activo.
- `capturas/gr09-documentacion/tg-1-3/console-login.png`. SHA-256: `5ca06d6cc0e7ae4ec20c625b02812566a11408080153600b8f959a8bd505fee8`. capturas/gr09-documentacion/tg-1-3/console-login.png
- `capturas/gr09-documentacion/tg-1-3/web-login-current.png`. SHA-256: `9b18055f84bd502c756f063e27dd0fbc86f7833f919fa905e5241eb7e2fa38e5`. Renderizado del HTML/CSS de la vista de acceso propia, sin autenticar ni ejecutar operaciones.
- `capturas/gr09-documentacion/tg-1-3/mobile-login-current.png`. SHA-256: `a9aa41dc57b4c195700f3b1f87439907ffa2569091471118b8012fce44937612`. Captura del APK compilado de la variante en emulator-5554, sin autenticar.


## 17 Referencias bibliográficas

- Fielding, R. T. (2000). Architectural Styles and the Design of Network-based Software Architectures [Tesis doctoral, University of California, Irvine]. https://ics.uci.edu/~fielding/pubs/dissertation/top.htm

- Elmasri, R., & Navathe, S. B. (2016). Fundamentals of Database Systems (7.ª ed.). Pearson.

- Eclipse Foundation. (s. f.). Jakarta RESTful Web Services. https://jakarta.ee/specifications/restful-ws/ Consultado el 5 de noviembre de 2026.
- Oracle. (s. f.). MySQL 8.0 Reference Manual. https://dev.mysql.com/doc/refman/8.0/en/ Consultado el 5 de noviembre de 2026.
