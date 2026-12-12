<!-- Fuente de la Unidad 2 del manual técnico TG.2.3. Generado por workspace/scripts/docs/u2/fuentes_u2.py. -->

<!-- destino: 8.4 -->

Capturas del cliente Java Swing en ejecución contra el API REST conectado a la base en la nube. El depósito se muestra preparado y sin enviar; la transferencia con origen y destino iguales la rechaza el cliente antes de llamar al servicio, por lo que no registra movimientos.

![Inicio de sesión del cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/01-InicioSesion.png){ancho=6.0}

![Cuentas del titular en el cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/02-MisCuentas.png){ancho=6.0}

![Formulario de depósito preparado, sin enviar, en el cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/03-DepositoFormulario.png){ancho=6.0}

![Formulario de transferencia con origen y destino iguales en el cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/04-TransferenciaFormulario.png){ancho=6.0}

![Transferencia rechazada en el cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/05-TransferenciaRechazada.png){ancho=6.0}

![Consulta de movimientos en el cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/06-Movimientos.png){ancho=6.0}

![Retorno al acceso después de cerrar sesión en el cliente de escritorio.](workspace/capturas/TG2.3_REST_Java/escritorio-mashup/07-CerrarSesion.png){ancho=6.0}

<!-- destino: 9.4 -->

Recorrido real del cliente de consola en Windows Terminal con la cuenta de demostración. La transferencia hacia la misma cuenta se rechaza en el cliente y no registra movimientos.

![Inicio de sesión del cliente de consola.](workspace/capturas/TG2.3_REST_Java/consola-mashup/01-InicioSesion.png){ancho=6.0}

![Selección de cuenta en el cliente de consola.](workspace/capturas/TG2.3_REST_Java/consola-mashup/02-SeleccionCuenta.png){ancho=6.0}

![Menú de operaciones de la cuenta en el cliente de consola.](workspace/capturas/TG2.3_REST_Java/consola-mashup/03-MenuOperaciones.png){ancho=6.0}

![Consulta de movimientos en el cliente de consola.](workspace/capturas/TG2.3_REST_Java/consola-mashup/04-Movimientos.png){ancho=6.0}

![Transferencia rechazada en el cliente de consola.](workspace/capturas/TG2.3_REST_Java/consola-mashup/05-TransferenciaRechazada.png){ancho=6.0}

<!-- destino: 10.4 -->

Recorrido del cliente web en ejecución. Los servicios Mashup del mismo cliente se describen en la sección 14.6.

![Inicio de sesión del cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/01-InicioSesion.png){ancho=6.0}

![Cuentas del titular en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/02-MisCuentas.png){ancho=6.0}

![Consulta de movimientos en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/03-Movimientos.png){ancho=6.0}

![Retorno al acceso después de cerrar sesión en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/13-CerrarSesion.png){ancho=6.0}

<!-- destino: 11.4 -->

Capturas del emulador Android con la APK de esta variante (Android nativo en Java). Los servicios Mashup se describen en la sección 14.7.

![Inicio de sesión del cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/01-InicioSesion.png){ancho=2.3}

![Servicios Mashup y cuentas del titular en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/02-MenuMashupYCuentas.png){ancho=2.3}

![Cuenta seleccionada y movimientos en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/03-CuentaYMovimientos.png){ancho=2.3}

![Consulta de movimientos en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/04-Movimientos.png){ancho=2.3}

![Retorno al acceso después de cerrar sesión en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/12-CerrarSesion.png){ancho=2.3}

<!-- destino: capitulos -->

## 14 Módulos Mashup y base de datos en la nube

La Unidad 2 amplía EurekaBank RESTful en Java con servicios Mashup que combinan datos del banco con servicios externos, y traslada la base de datos a la nube. Esta sección describe lo implementado y verificado en este taller; el detalle de cada caso de uso está en el documento ECUD (ECUD6 a ECUD12).

### 14.1 Alcance funcional

El cliente web cubre los siete casos de uso. El cliente móvil (Android nativo en Java) cubre CU-11 a CU-15. Los clientes de escritorio y de consola conservan las operaciones bancarias de la Unidad 1.

Tabla: 14.1 Casos de uso de la Unidad 2 por cliente.
| Código | Caso de uso | Actor | Web | Móvil |
|---|---|---|---|---|
| CU-11 | Convertir moneda | Usuario bancario | Sí | Sí |
| CU-12 | Pagar con código QR | Usuario bancario | Sí | Sí |
| CU-13 | Consultar comprobante e historial QR | Usuario bancario | Sí | Sí |
| CU-14 | Localizar agencias y calcular ruta | Usuario bancario | Sí | Sí |
| CU-15 | Consultar perfil | Usuario bancario | Sí | Sí |
| CU-16 | Administrar comercios y códigos QR | Administrador | Sí | No |
| CU-17 | Administrar clientes | Administrador | Sí | No |

![Diagrama de casos de uso de los módulos Mashup en PowerDesigner.](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/01_CASOS_DE_USO/GR09_CasosUso_CU_Mashup.png){ancho=6.0}

### 14.2 Base de datos en la nube

El servidor usa MySQL alojado en AWS (MySQL en una instancia Amazon EC2). El acceso desde el equipo de desarrollo se realiza mediante un túnel de AWS Systems Manager Session Manager, sin abrir el puerto de la base a Internet. La cadena de conexión y las credenciales se leen de variables de entorno del proceso servidor (sección 3.2); no se guardan en el código ni en este manual.

Los scripts de la sección 15 se ejecutan sobre esa base en el orden indicado. Las migraciones Mashup y de perfil son idempotentes y pueden repetirse sobre una base existente.

La figura siguiente muestra cómo se reparten los cuatro talleres de la Unidad 2 entre el laboratorio y AWS. Los servidores de aplicación se ejecutan en el equipo de desarrollo: Payara publica en el puerto 8080 los servicios Java (TG.2.1 SOAP y TG.2.3 REST) y Kestrel publica los servicios .NET (TG.2.2 SOAP en el puerto 5080 y TG.2.4 REST en el 5081). Los clientes web, de consola, de escritorio y Android solo hablan con esos servidores; ninguno se conecta directamente a la base de datos.

![Arquitectura de despliegue compartida de los cuatro talleres en AWS (región us-east-2).](workspace/docs/arquitectura-nube/00-vista-general.png){ancho=5.6}

Las bases de datos están en una sola instancia Amazon EC2 (Ubuntu 22.04, tipo m7i-flex.large, disco EBS gp3 de 40 GiB cifrado) en la región us-east-2 (Ohio). Esa instancia aloja dos motores: MySQL, con las bases eurekabank_tg21 y eurekabank_tg23, y SQL Server, con EurekaBankTG22 y EurekaBankTG24. Cada taller tiene su propia base, así que los datos de una variante no afectan a las demás.

Los puertos de la base no se abren a Internet. El script bddnube.ps1 usa la AWS CLI y el Session Manager Plugin para crear dos túneles de AWS Systems Manager: el puerto local 127.0.0.1:13306 llega a MySQL y el 127.0.0.1:11433 llega a SQL Server. Para el servidor de aplicación la base parece local; el tráfico viaja por el canal de Session Manager hasta el agente SSM de la instancia, que lo entrega al motor. AWS IAM controla quién puede abrir los túneles y los parámetros de conexión se leen de AWS Secrets Manager y quedan en variables de entorno EUREKABANK_* del equipo.

**Nota:** el código completo del script bddnube.ps1, con los datos de infraestructura enmascarados, se puede ver en el Anexo A al final de este documento.

La figura siguiente detalla el recorrido de una petición en TG.2.3. Los clientes web (JSP y servlets desplegados en Payara, ruta /eurekabank-rest-java), móvil (Android nativo en Java, con el mapa en un WebView) y de consola o escritorio (Swing) llaman con JSON al API REST publicado con Jakarta REST (JAX-RS) en http://<host>:8080/eurekabank-rest-java-servidor/api/eureka. El controlador ControladorEureka recibe la ruta y el verbo HTTP, valida el token Bearer de la sesión, guardada en la memoria del proceso, y pasa la operación a los servicios de EurekaBank (banca, pagos QR, agencias y conversión de moneda).

![Arquitectura en la nube de TG.2.3 REST Java: aplicación local y base de datos en AWS.](workspace/docs/arquitectura-nube/03-tg23-rest-java.png){ancho=5.6}

Para leer o escribir datos, la capa DAO (JDBC con Connector/J, y Hibernate/JPA en los módulos Mashup) usa la URL de EUREKABANK_TG23_DB_URL, que apunta al túnel 127.0.0.1:13306; el usuario y la contraseña también llegan por variables de entorno. Session Manager lleva la conexión hasta la EC2 y el agente la entrega a MySQL en el puerto 3306, sobre la base eurekabank_tg23. En este perfil JDBC no usa TLS: la protección del tránsito entre el equipo y AWS la da el canal cifrado de Session Manager.

Los servicios externos del Mashup quedan fuera de AWS: el servidor consulta las tasas de cambio en Frankfurter API, y los clientes web y móvil descargan el mapa de OpenStreetMap y calculan las rutas con OSRM directamente por HTTPS.

Además del despliegue local, el API REST tiene preparada una ejecución en contenedores con Amazon ECS sobre AWS Fargate, que muestra la figura siguiente. La imagen se guarda en Amazon ECR (eurekabank/java-rest); la tarea eurekabank-java-rest:3 reserva 1 vCPU y 2048 MiB, escucha en los puertos 8080 y 8181 y, al arrancar, recibe el usuario y la contraseña de MySQL (DB_USER y DB_PASSWORD) desde AWS Secrets Manager mediante el rol de ejecución EurekabankEcsTaskExecutionRole. Los registros se envían a Amazon CloudWatch Logs (/ecs/eurekabank-u2, retención de 7 días).

![Despliegue previsto del API REST en Amazon ECS Fargate (clúster eurekabank-u2).](workspace/docs/arquitectura-nube/05-aws-ecs-fargate.png){ancho=6.0}

La tarea corre dentro de la VPC con IP pública y sin balanceador de carga. Su grupo de seguridad solo admite tráfico desde una dirección IPv4 autorizada (/32), y el grupo de seguridad de la EC2 solo deja entrar a la base desde las tareas, por los puertos 3306 y 1433; la conexión de la tarea apunta a la base java_restful_nube de MySQL. En la consulta del 12/12/2026 el servicio tenía 0 tareas deseadas: esta ruta está configurada pero no en uso, y el despliegue activo es el local descrito arriba.

### 14.3 Extensión del modelo de datos

Tabla: 14.3 Tablas y columnas incorporadas por la Unidad 2.
| Tabla o columna | Contenido |
|---|---|
| Agencia | Agencias con dirección, ciudad, coordenadas, horario, servicios y estado. |
| Establecimiento | Comercios afiliados con RUC, contacto y cuenta receptora única. |
| CodigoQR | Códigos emitidos por comercio con token único, estado y expiración. |
| SolicitudPagoQR | Cobros con QR dinámico: token de 64 hexadecimales, importe y moneda fijados por el servidor, vencimiento a los 10 minutos y un solo pago (PagoQR.int_qrid queda NULL). |
| PagoQR | Pagos con referencia única, cuenta de origen, importe, moneda, estado y clave de idempotencia única. |
| Credenciales.vch_rol | Rol CLIENTE o ADMIN que autoriza las operaciones de administración. |

![Modelo físico de las tablas Mashup en PowerDesigner.](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL_08_Mashup.png){ancho=6.0}

### 14.4 Servicios externos

Tabla: 14.4 Servicios y bibliotecas externos de los módulos Mashup.
| Servicio | Uso | Dónde se invoca |
|---|---|---|
| Frankfurter API | Tasa de cambio de referencia (GET /v2/rate/{origen}/{destino}). | Servidor |
| OpenStreetMap y Leaflet 1.9.4 | Mapa y marcadores de agencias. | Clientes web y móvil |
| OSRM | Tiempos (Table) y geometría de la ruta (Route) hacia las agencias. | Clientes web y móvil |
| ZXing (com.google.zxing) | Generación y lectura de imágenes de códigos QR. | Servidor y clientes |
| qrcode.js | Dibujo del código QR en el navegador. | Cliente web |

### 14.5 Diagrama de secuencia de un pago QR

La secuencia muestra el recorrido de un pago desde la vista hasta la persistencia en el API REST. Los diagramas de actividad y de secuencia de los siete casos se encuentran en el documento ECUD.

![Secuencia del pago con código QR.](talleres/TG.2.3. PAO202651_RESTFUL_JAVA_BDDNUBE_NRC36884_GR09/01. UML/03. DIAGRAMAS UML/03_SECUENCIA/GR09_Secuencia_DS_PagoQr.png){ancho=6.0}

### 14.6 Recorrido Mashup en el cliente web

Con el usuario de demostración se consultó una conversión, se ubicaron agencias, se pagó un código QR y se revisaron su comprobante y el historial. Con el usuario administrador se abrieron la administración de comercios y la de clientes. El pago QR de prueba quedó registrado en la base de laboratorio.

![Conversión monetaria con la tasa de Frankfurter en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/06-ConversionMonetaria.png){ancho=6.0}

![Agencias y rutas en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/07-AgenciasYRutas.png){ancho=6.0}

![Pagos con código QR en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/08-PagosQr.png){ancho=6.0}

![Formulario de pago con código QR en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/09-PagoQrFormulario.png){ancho=6.0}

![Comprobante del pago QR en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/10-PagoQrComprobante.png){ancho=6.0}

![Historial de pagos QR en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/11-HistorialPagosQr.png){ancho=6.0}

![Perfil del titular en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/12-MiPerfil.png){ancho=6.0}

![Administración de comercios y códigos QR en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/14-AdminComerciosYQr.png){ancho=6.0}

![Administración de clientes en el cliente web.](workspace/capturas/TG2.3_REST_Java/web-mashup/15-AdminClientes.png){ancho=6.0}

### 14.7 Recorrido Mashup en el cliente móvil

Capturas del emulador Android. El cliente Android incluye mapa embebido, historial, comprobante y perfil. El pago QR de prueba quedó registrado en la base de laboratorio.

![Conversión monetaria con la tasa de Frankfurter en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/05-ConversionMonetaria.png){ancho=2.3}

![Formulario de pago con código QR en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/06-PagoQrFormulario.png){ancho=2.3}

![Confirmación del pago QR en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/07-PagoQrConfirmacion.png){ancho=2.3}

![Comprobante del pago QR en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/08-PagoQrComprobante.png){ancho=2.3}

![Historial de pagos QR en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/09-HistorialPagosQr.png){ancho=2.3}

![Agencias y rutas en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/10-AgenciasYRutas.png){ancho=2.3}

![Perfil del titular en el cliente móvil.](workspace/capturas/TG2.3_REST_Java/movil-mashup/11-MiPerfil.png){ancho=2.3}

### 14.8 Clientes de escritorio y de consola

Los clientes Java Swing y de consola no incorporan los servicios Mashup: mantienen inicio de sesión, consulta de cuentas y movimientos, depósito, retiro, transferencia y cierre de sesión (secciones 8 y 9).

## 15 Scripts de base de datos (DDL y DML)

Esta sección reproduce los scripts de 03. BDD como código editable. Los valores de contraseñas y hashes de credenciales se sustituyen por un marcador; el archivo del repositorio conserva el script ejecutable.

### 15.1 Orden de ejecución

Tabla: 15.1 Orden de ejecución de los scripts.
| Orden | Script | Tipo | Propósito |
|---|---|---|---|
| 1 | Crea_BD.sql | DDL | Crea el esquema base de EurekaBank: tablas, claves, restricciones y transferencias. |
| 2 | Carga_Datos.sql | DML | Carga catálogos, clientes, cuentas, movimientos y credenciales de demostración. |
| 3 | Migrar_Mashup_MySQL.sql | DDL y DML | Crea Agencia, Establecimiento, CodigoQR, PagoQR y SolicitudPagoQR y carga sus datos iniciales. |
| 4 | Migrar_Perfil_Admin_MySQL.sql | DDL y DML | Agrega el rol CLIENTE/ADMIN a Credenciales en una base existente. |
| 5 | Migrar_Usuarios_Prueba_MySQL.sql | DML | Registra o actualiza los usuarios de prueba del Mashup. |
| 6 | Migrar_Transferencias_MySQL.sql | DDL | Solo para esquemas legados: agrega el soporte de transferencias. |

### 15.2 Crea_BD.sql

Script: 03. BDD/Crea_BD.sql. DDL. Crea el esquema base de EurekaBank: tablas, claves, restricciones y transferencias.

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
    vch_rol VARCHAR(10) NOT NULL DEFAULT 'CLIENTE',
    CONSTRAINT PK_Credenciales PRIMARY KEY (usuario)
    ,CONSTRAINT chk_credenciales_rol CHECK (vch_rol IN ('CLIENTE', 'ADMIN'))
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

### 15.3 Carga_Datos.sql

Script: 03. BDD/Carga_Datos.sql. DML. Carga catálogos, clientes, cuentas, movimientos y credenciales de demostración.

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

INSERT INTO Usuario VALUES( '9999',  'internet',     SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0001',  'cromero',      SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0002',  'lcastro',      SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0003',  'creyes',       SHA('<omitida>'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0004',  'aramos',       SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0005',  'cvalencia',    SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0006',  'rcruz',        SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0007',  'ediaz',        SHA('<omitida>'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0008',  'csarmiento',   SHA('<omitida>'), 'ANULADO' );
INSERT INTO Usuario VALUES( '0009',  'lpachas',      SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0010',  'htello',       SHA('<omitida>'), 'ACTIVO' );
INSERT INTO Usuario VALUES( '0011',  'pcarrasco',    SHA('<omitida>'), 'ACTIVO' );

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
VALUES ('MONSTER', '<hash PBKDF2 omitido>', '00005');

-- Rol de administración (Mashup: emisión de códigos QR)
UPDATE Credenciales SET vch_rol = 'ADMIN' WHERE usuario = 'MONSTER';



```

### 15.4 Migrar_Mashup_MySQL.sql

Script: 03. BDD/Migrar_Mashup_MySQL.sql. DDL y DML. Crea Agencia, Establecimiento, CodigoQR, PagoQR y SolicitudPagoQR y carga sus datos iniciales.

```sql
-- =============================================================================
-- Extensión Mashup EurekaBank (MySQL) - Unidad 2
-- Módulos: Agencias (Geolocalización / Rutas) y Pagos con Códigos QR
-- =============================================================================

USE eurekabank_gr09;
-- Ejecutar con: mysql --default-character-set=utf8mb4 (si no, las tildes se guardan corruptas).
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS Agencia (
    int_agenid          INT AUTO_INCREMENT PRIMARY KEY,
    chr_agencodigo      VARCHAR(15) NOT NULL UNIQUE,
    vch_agennombre      VARCHAR(100) NOT NULL,
    vch_agendireccion   VARCHAR(200) NOT NULL,
    vch_agenciudad      VARCHAR(80) NOT NULL,
    vch_agenprovincia   VARCHAR(80) NOT NULL,
    vch_agentelefono    VARCHAR(20) NULL,
    vch_agencorreo      VARCHAR(120) NULL,
    dec_agenlatitud     DECIMAL(10,7) NOT NULL,
    dec_agenlongitud    DECIMAL(10,7) NOT NULL,
    vch_agenhorario     VARCHAR(150) NULL,
    vch_agenservicios   VARCHAR(500) NULL,
    vch_agenestado      VARCHAR(20) NOT NULL DEFAULT 'ACTIVA',
    dtt_agenregistro    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_agencia_estado CHECK (vch_agenestado IN ('ACTIVA', 'INACTIVA'))
) ENGINE = INNODB;

CREATE TABLE IF NOT EXISTS Establecimiento (
    int_estid           INT AUTO_INCREMENT PRIMARY KEY,
    vch_estnombre       VARCHAR(120) NOT NULL,
    vch_estruc          VARCHAR(20) NOT NULL UNIQUE,
    vch_estdireccion    VARCHAR(200) NOT NULL,
    vch_esttelefono     VARCHAR(20) NULL,
    vch_estcorreo       VARCHAR(120) NULL,
    chr_cuencodigo      CHAR(8) NOT NULL UNIQUE,
    vch_estestado       VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    dtt_estcreacion     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_establecimiento_cuenta
        FOREIGN KEY (chr_cuencodigo) REFERENCES Cuenta (chr_cuencodigo)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_establecimiento_estado CHECK (vch_estestado IN ('ACTIVO', 'INACTIVO'))
) ENGINE = INNODB;

CREATE TABLE IF NOT EXISTS CodigoQR (
    int_qrid            INT AUTO_INCREMENT PRIMARY KEY,
    int_estid           INT NOT NULL,
    chr_qrtoken         CHAR(36) NOT NULL UNIQUE,
    vch_qrestado        VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    dtt_qrcreacion      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    dtt_qrexpiracion    DATETIME NULL,
    CONSTRAINT fk_qr_establecimiento
        FOREIGN KEY (int_estid) REFERENCES Establecimiento (int_estid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_qr_estado CHECK (vch_qrestado IN ('ACTIVO', 'INACTIVO', 'EXPIRADO'))
) ENGINE = INNODB;

CREATE TABLE IF NOT EXISTS PagoQR (
    int_pagoid          INT AUTO_INCREMENT PRIMARY KEY,
    vch_pagoreferencia  VARCHAR(50) NOT NULL UNIQUE,
    chr_cliecodigo      CHAR(5) NOT NULL,
    chr_cuenorigen      CHAR(8) NOT NULL,
    int_estid           INT NOT NULL,
    int_qrid            INT NOT NULL,
    dec_pagoimporte     DECIMAL(12,2) NOT NULL,
    vch_pagomoneda      VARCHAR(3) NOT NULL DEFAULT 'USD',
    vch_pagoestado      VARCHAR(20) NOT NULL DEFAULT 'PAGADO',
    vch_pagoidempotencia VARCHAR(64) NOT NULL UNIQUE,
    dtt_pagofecha       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pago_cliente
        FOREIGN KEY (chr_cliecodigo) REFERENCES Cliente (chr_cliecodigo)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pago_cuenta
        FOREIGN KEY (chr_cuenorigen) REFERENCES Cuenta (chr_cuencodigo)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pago_establecimiento
        FOREIGN KEY (int_estid) REFERENCES Establecimiento (int_estid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pago_qr
        FOREIGN KEY (int_qrid) REFERENCES CodigoQR (int_qrid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_pago_importe CHECK (dec_pagoimporte > 0),
    CONSTRAINT chk_pago_estado CHECK (vch_pagoestado IN ('PENDIENTE', 'PAGADO', 'ANULADO'))
) ENGINE = INNODB;

-- QR dinámico (cobro con importe): el comercio fija el importe en el servidor, la solicitud vence a los
-- 10 minutos y solo puede pagarse una vez (reglas RQ02, RQ08 y RQ12 del taller de pagos QR).
CREATE TABLE IF NOT EXISTS SolicitudPagoQR (
    int_solid           INT AUTO_INCREMENT PRIMARY KEY,
    chr_soltoken        CHAR(64) NOT NULL UNIQUE,
    int_estid           INT NOT NULL,
    dec_solimporte      DECIMAL(12,2) NOT NULL,
    vch_solmoneda       VARCHAR(3) NOT NULL,
    dtt_solcreacion     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    dtt_solexpiracion   DATETIME NOT NULL,
    bit_solpagada       TINYINT(1) NOT NULL DEFAULT 0,
    int_pagoid          INT NULL UNIQUE,
    CONSTRAINT fk_solicitud_establecimiento
        FOREIGN KEY (int_estid) REFERENCES Establecimiento (int_estid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_solicitud_pago
        FOREIGN KEY (int_pagoid) REFERENCES PagoQR (int_pagoid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_solicitud_importe CHECK (dec_solimporte > 0)
) ENGINE = INNODB;

-- Un pago con QR dinámico no usa un CodigoQR estático.
ALTER TABLE PagoQR MODIFY int_qrid INT NULL;

-- Datos semilla de Agencias (Ecuador)
INSERT INTO Agencia (chr_agencodigo, vch_agennombre, vch_agendireccion, vch_agenciudad, vch_agenprovincia, vch_agentelefono, vch_agencorreo, dec_agenlatitud, dec_agenlongitud, vch_agenhorario, vch_agenservicios, vch_agenestado)
VALUES
    ('AGE001', 'Agencia EurekaBank Centro', 'Av. Venezuela N5-10 y Chile, Centro de Quito', 'Quito', 'Pichincha', '022345678', 'centro@eurekabank.com', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE002', 'Agencia EurekaBank Norte', 'Av. Amazonas N34-451 y Atahualpa, Sector Norte', 'Quito', 'Pichincha', '022345679', 'norte@eurekabank.com', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, atención al cliente', 'ACTIVA'),
    ('AGE003', 'Agencia EurekaBank Valle', 'Av. General Rumiñahui e Isla Genovesa, Valle de Los Chillos', 'Quito', 'Pichincha', '022345680', 'valle@eurekabank.com', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE004', 'Agencia EurekaBank Cumbayá', 'Av. Interoceánica Km 12 y Pampite', 'Quito', 'Pichincha', '022345681', 'cumbaya@eurekabank.com', -0.2036100, -78.4319400, 'Lunes a sábado 09:00-16:00', 'Cajeros, depósitos, retiros, inversiones', 'ACTIVA'),
    ('AGE005', 'Agencia EurekaBank Guayaquil Centro', 'Av. 9 de Octubre 420 y Chile', 'Guayaquil', 'Guayas', '042345682', 'guayaquil@eurekabank.com', -2.1924200, -79.8837100, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, comercio exterior', 'ACTIVA'),
    ('AGE006', 'Agencia EurekaBank Sur (Mantenimiento)', 'Av. Maldonado S15-20', 'Quito', 'Pichincha', '022345683', 'sur@eurekabank.com', -0.2650000, -78.5400000, 'Cerrada temporalmente', 'Sin atención temporal', 'INACTIVA')
AS nueva
ON DUPLICATE KEY UPDATE vch_agennombre = nueva.vch_agennombre, vch_agendireccion = nueva.vch_agendireccion,
    vch_agenhorario = nueva.vch_agenhorario, vch_agenservicios = nueva.vch_agenservicios, vch_agenestado = nueva.vch_agenestado;

-- El comercio es un cliente propio con su propia cuenta en dólares (USD, moneda '02', la de Ecuador):
-- los pagos QR no pueden acreditarse en la cuenta de un cliente particular ni en otra moneda.
INSERT IGNORE INTO Cliente (chr_cliecodigo, vch_cliepaterno, vch_cliematerno, vch_clienombre, chr_cliedni,
    vch_clieciudad, vch_cliedireccion, vch_clietelefono, vch_clieemail)
VALUES ('00021', 'LOS ANDES', 'COMERCIAL', 'SUPERMERCADO', '99999901', 'QUITO',
    'AV. PRINCIPAL Y CALLE CENTRAL', '022345678', 'pagos@losandes.example');
UPDATE Contador SET int_contitem = 21 WHERE vch_conttabla = 'Cliente' AND int_contitem < 21;

INSERT IGNORE INTO Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
VALUES ('00400001', '02', '004', '0001', '00021', 0.00, CURDATE(), 'ACTIVO', 0, '123456');
UPDATE Sucursal SET int_sucucontcuenta = 1 WHERE chr_sucucodigo = '004' AND int_sucucontcuenta < 1;
-- Bases ya migradas con la cuenta en soles: pasarla a dólares solo si aún no tiene movimientos ni saldo.
UPDATE Cuenta SET chr_monecodigo = '02'
WHERE chr_cuencodigo = '00400001' AND chr_monecodigo <> '02' AND int_cuencontmov = 0 AND dec_cuensaldo = 0;
-- Si 00400001 ya tenía pagos en soles no se convierte (cambiaría el valor de su historial): el comercio
-- pasa a cobrar en la cuenta nueva 00400002 en dólares y 00400001 conserva su saldo y movimientos.
INSERT IGNORE INTO Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
SELECT '00400002', '02', '004', '0001', '00021', 0.00, CURDATE(), 'ACTIVO', 0, '123456'
FROM Cuenta WHERE chr_cuencodigo = '00400001' AND chr_monecodigo <> '02';
UPDATE Sucursal SET int_sucucontcuenta = 2
WHERE chr_sucucodigo = '004' AND int_sucucontcuenta < 2 AND EXISTS (SELECT 1 FROM Cuenta WHERE chr_cuencodigo = '00400002');

-- Cuenta en dólares 00900001 del cliente 00001 (datos de prueba de cuentas en dos monedas).
INSERT IGNORE INTO Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
VALUES ('00900001', '02', '001', '0001', '00001', 1000.00, CURDATE(), 'ACTIVO', 0, '123456');

INSERT INTO Establecimiento (int_estid, vch_estnombre, vch_estruc, vch_estdireccion, vch_esttelefono, vch_estcorreo, chr_cuencodigo, vch_estestado)
VALUES (1, 'Supermercado Los Andes', '1799999999001', 'Av. Principal y Calle Central', '022345678', 'pagos@losandes.example', '00400001', 'ACTIVO')
AS nuevo
ON DUPLICATE KEY UPDATE chr_cuencodigo = nuevo.chr_cuencodigo;
-- El comercio cobra en dólares: usa 00400002 cuando 00400001 quedó en soles.
UPDATE Establecimiento e JOIN Cuenta c ON c.chr_cuencodigo = '00400002' AND c.chr_monecodigo = '02'
SET e.chr_cuencodigo = '00400002' WHERE e.int_estid = 1 AND e.chr_cuencodigo = '00400001';

INSERT IGNORE INTO CodigoQR (int_qrid, int_estid, chr_qrtoken, vch_qrestado, dtt_qrexpiracion)
VALUES (1, 1, 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', NULL);
```

### 15.5 Migrar_Perfil_Admin_MySQL.sql

Script: 03. BDD/Migrar_Perfil_Admin_MySQL.sql. DDL y DML. Agrega el rol CLIENTE/ADMIN a Credenciales en una base existente.

```sql
-- =============================================================================
-- Extensión Mashup EurekaBank (MySQL) - Perfil y rol ADMIN
-- Agrega el rol a Credenciales para una base ya creada. Se puede ejecutar varias veces.
-- =============================================================================

USE eurekabank_gr09;

SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'Credenciales' AND COLUMN_NAME = 'vch_rol');
SET @sql = IF(@existe = 0,
    'ALTER TABLE Credenciales ADD COLUMN vch_rol VARCHAR(10) NOT NULL DEFAULT ''CLIENTE'', ADD CONSTRAINT chk_credenciales_rol CHECK (vch_rol IN (''CLIENTE'', ''ADMIN''))',
    'SELECT ''La columna vch_rol ya existe'' AS aviso');
PREPARE sentencia FROM @sql;
EXECUTE sentencia;
DEALLOCATE PREPARE sentencia;

UPDATE Credenciales SET vch_rol = 'ADMIN' WHERE usuario = 'MONSTER';
```

### 15.6 Migrar_Usuarios_Prueba_MySQL.sql

Script: 03. BDD/Migrar_Usuarios_Prueba_MySQL.sql. DML. Registra o actualiza los usuarios de prueba del Mashup.

```sql
-- Usuarios de prueba del mashup (mismos que la referencia): jperez, mlopez, candrade, atorres y admin (contraseñas fuera del repositorio)
-- Idempotente: se puede ejecutar varias veces.
USE eurekabank_gr09;

INSERT INTO Credenciales (usuario, contrasena, chr_cliecodigo, vch_rol) VALUES
    ('jperez', '<hash PBKDF2 omitido>', '00001', 'CLIENTE'),
    ('mlopez', '<hash PBKDF2 omitido>', '00007', 'CLIENTE'),
    ('candrade', '<hash PBKDF2 omitido>', '00008', 'CLIENTE'),
    ('atorres', '<hash PBKDF2 omitido>', '00010', 'CLIENTE'),
    ('admin', '<hash PBKDF2 omitido>', '00005', 'ADMIN')
ON DUPLICATE KEY UPDATE contrasena = VALUES(contrasena), chr_cliecodigo = VALUES(chr_cliecodigo), vch_rol = VALUES(vch_rol);
```

### 15.7 Migrar_Transferencias_MySQL.sql

Script: 03. BDD/Migrar_Transferencias_MySQL.sql. DDL. Solo para esquemas legados: agrega el soporte de transferencias.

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

## Referencias

[1] J. Yu, B. Benatallah, F. Casati y F. Daniel, "Understanding mashup development," IEEE Internet Computing, vol. 12, n.º 5, pp. 44–52, 2008, doi: 10.1109/MIC.2008.114.

[2] M. P. Papazoglou, P. Traverso, S. Dustdar y F. Leymann, "Service-oriented computing: State of the art and research challenges," Computer, vol. 40, n.º 11, pp. 38–45, 2007, doi: 10.1109/MC.2007.400.

[3] C. Pautasso, O. Zimmermann y F. Leymann, "RESTful web services vs. 'big' web services: Making the right architectural decision," en Proc. 17th Int. Conf. World Wide Web (WWW '08), 2008, pp. 805–814, doi: 10.1145/1367497.1367606.

[4] P. Mell y T. Grance, "The NIST definition of cloud computing," NIST, Gaithersburg, MD, EE. UU., SP 800-145, 2011, doi: 10.6028/NIST.SP.800-145.

[5] D. Luxen y C. Vetter, "Real-time routing with OpenStreetMap data," en Proc. 19th ACM SIGSPATIAL Int. Conf. Advances in Geographic Information Systems, 2011, pp. 513–516, doi: 10.1145/2093973.2094062.

[6] R. T. Fielding, "Architectural styles and the design of network-based software architectures," tesis doctoral, University of California, Irvine, 2000.

[7] T. Bray, Ed., "The JavaScript Object Notation (JSON) data interchange format," IETF, RFC 8259, 2017, doi: 10.17487/RFC8259.

[8] R. Fielding, M. Nottingham y J. Reschke, Eds., "HTTP semantics," IETF, RFC 9110, 2022, doi: 10.17487/RFC9110.

[9] K. Moriarty, B. Kaliski y A. Rusch, "PKCS #5: Password-based cryptography specification version 2.1," IETF, RFC 8018, 2017, doi: 10.17487/RFC8018.

[10] ISO/IEC/IEEE 29148:2018, Systems and software engineering — Life cycle processes — Requirements engineering, ISO, Ginebra, 2018.

[11] ISO/IEC 18004:2015, Information technology — Automatic identification and data capture techniques — QR Code bar code symbology specification, ISO, Ginebra, 2015.

[12] Object Management Group, "OMG Unified Modeling Language (OMG UML), Version 2.5.1," formal/17-12-05, 2017. [En línea]. Disponible: https://www.omg.org/spec/UML/2.5.1

[13] Amazon Web Services, "Amazon EC2 User Guide." [En línea]. Disponible: https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/

[14] Amazon Web Services, "AWS Systems Manager Session Manager," AWS Systems Manager User Guide. [En línea]. Disponible: https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager.html

[15] Amazon Web Services, "What is AWS Secrets Manager?" [En línea]. Disponible: https://docs.aws.amazon.com/secretsmanager/latest/userguide/intro.html

[16] Eclipse Foundation, "Jakarta EE Platform 11." [En línea]. Disponible: https://jakarta.ee/specifications/platform/11/

[17] Eclipse Foundation, "Jakarta RESTful Web Services 4.0." [En línea]. Disponible: https://jakarta.ee/specifications/restful-ws/4.0/

[18] Payara Services, "Payara Server Community Documentation." [En línea]. Disponible: https://docs.payara.fish/community/

[19] Oracle, "MySQL 8.4 Reference Manual." [En línea]. Disponible: https://dev.mysql.com/doc/refman/8.4/en/

[20] Google, "Android Developers: Guía para desarrolladores." [En línea]. Disponible: https://developer.android.com/guide

[21] ZXing Project, "ZXing ('Zebra Crossing') barcode scanning library." [En línea]. Disponible: https://github.com/zxing/zxing

[22] Frankfurter, "Frankfurter API documentation." [En línea]. Disponible: https://frankfurter.dev/

[23] European Central Bank, "Euro foreign exchange reference rates." [En línea]. Disponible: https://www.ecb.europa.eu/stats/policy_and_exchange_rates/euro_reference_exchange_rates/html/index.en.html

[24] Leaflet, "Leaflet API reference, v1.9.4." [En línea]. Disponible: https://leafletjs.com/reference.html

[25] OpenStreetMap Foundation, "Copyright and License." [En línea]. Disponible: https://www.openstreetmap.org/copyright

## Anexo A. Script bddnube.ps1: conexión a la base de datos en la nube

Este anexo reproduce el script workspace/scripts/infra/bddnube.ps1, que conecta los servidores locales de los cuatro talleres con las bases de datos alojadas en AWS (sección 14.2). El script enciende la instancia EC2 de la base, espera a que responda a AWS Systems Manager, abre los túneles de Session Manager (MySQL en 127.0.0.1:13306 y SQL Server en 127.0.0.1:11433) y, por último, lee las credenciales desde AWS Secrets Manager para escribir las variables de entorno EUREKABANK_TG2x_* que usan los servidores.

Uso: .\bddnube.ps1 abre los túneles y configura las variables; .\bddnube.ps1 -Detener cierra solo los túneles; .\bddnube.ps1 -ApagarEc2 cierra los túneles y apaga la instancia. Requiere la AWS CLI, el Session Manager Plugin y el perfil AWS eureka.

El script no contiene contraseñas: las obtiene de Secrets Manager en cada ejecución y solo las guarda en las variables de entorno del usuario. En esta copia se sustituyeron además el identificador de la instancia, su IP privada y el nombre del secreto por los marcadores <ID_INSTANCIA_EC2>, <IP_PRIVADA_EC2> y <NOMBRE_DEL_SECRETO>.

```powershell
# bddnube.ps1
# Conecta los servidores locales de TG.2.1-TG.2.4 a las bases en AWS (BDDNUBE).
#   .\bddnube.ps1            Enciende la EC2 de la base, abre los túneles y configura las variables.
#   .\bddnube.ps1 -Detener   Cierra solo tus túneles (la EC2 sigue encendida para tu compañero).
#   .\bddnube.ps1 -ApagarEc2 Cierra tus túneles y apaga la EC2 (solo el dueño de la cuenta; deja de cobrar cómputo).
# Perfil AWS 'eureka': el dueño usa 'aws login'; el compañero, la clave de acceso que le pasó el dueño
# (ver workspace/docs/acceso-companero-bddnube.md).
# Túneles (Session Manager, sin puertos abiertos en AWS):
#   MySQL      127.0.0.1:13306 -> eurekabank_tg21 (TG.2.1 SOAP Java), eurekabank_tg23 (TG.2.3 REST Java)
#   SQL Server 127.0.0.1:11433 -> EurekaBankTG22  (TG.2.2 SOAP .NET), EurekaBankTG24  (TG.2.4 REST .NET)
# Cada taller tiene su propia base y su propia variable (EUREKABANK_TG2x_DB_URL / _CONNECTION_STRING);
# los clientes de un taller comparten la base de su servidor.
# Las credenciales se leen de Secrets Manager (<NOMBRE_DEL_SECRETO>); no se guardan en el repo.
param([switch]$Detener, [switch]$ApagarEc2)

$ErrorActionPreference = 'Stop'
$perfil = 'eureka'; $region = 'us-east-2'
$instancia = '<ID_INSTANCIA_EC2>'   # eurekabank-java-restful-nube-db-primary
$estadoTuneles = Join-Path $env:TEMP 'eurekabank-bddnube-tuneles.json'
$variables = 'EUREKABANK_DB_URL', 'EUREKABANK_DB_USER', 'EUREKABANK_DB_PASSWORD', 'EUREKABANK_DB_CONNECTION_STRING',
    'EUREKABANK_TG21_DB_URL', 'EUREKABANK_TG23_DB_URL', 'EUREKABANK_TG22_DB_CONNECTION_STRING', 'EUREKABANK_TG24_DB_CONNECTION_STRING'

$plugin = 'C:\Program Files\Amazon\SessionManagerPlugin\bin'
if (-not (Test-Path "$plugin\session-manager-plugin.exe")) { throw 'Instala el plugin: winget install Amazon.SessionManagerPlugin' }
if ($env:PATH -notlike "*$plugin*") { $env:PATH += ";$plugin" }

function Invoke-Aws { & aws --profile $perfil --region $region @args; if ($LASTEXITCODE -ne 0) { throw "Falló: aws $args" } }

function Stop-Tuneles {
    if (Test-Path $estadoTuneles) {
        # /T cierra también el session-manager-plugin hijo, que es quien ocupa el puerto local.
        foreach ($id in (Get-Content $estadoTuneles | ConvertFrom-Json)) { cmd /c "taskkill /PID $id /T /F >nul 2>&1" }  # via cmd: en PowerShell 5.1 el stderr de taskkill aborta con Stop
        Remove-Item $estadoTuneles
    }
    Get-NetTCPConnection -LocalPort 13306, 11433 -State Listen -ErrorAction SilentlyContinue |
        Where-Object { (Get-Process -Id $_.OwningProcess).Name -eq 'session-manager-plugin' } |
        ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
}

if ($Detener -or $ApagarEc2) {
    Stop-Tuneles
    if (-not $ApagarEc2) { Write-Host 'Túneles cerrados. La EC2 sigue encendida.'; return }
    Invoke-Aws ec2 stop-instances --instance-ids $instancia --output text | Out-Null
    Write-Host 'Túneles cerrados y EC2 de base de datos apagándose.'
    return
}

& aws sts get-caller-identity --profile $perfil *> $null
if ($LASTEXITCODE -ne 0) {
    # Sesión vencida del dueño: abre el inicio de sesión en el navegador y reintenta una vez.
    & aws login --profile $perfil
    & aws sts get-caller-identity --profile $perfil *> $null
}
if ($LASTEXITCODE -ne 0) {
    throw "El perfil '$perfil' no tiene credenciales válidas. Dueño: aws login --profile $perfil. Compañero: aws configure --profile $perfil con la clave recibida."
}

Write-Host 'Encendiendo la EC2 de la base de datos...'
Invoke-Aws ec2 start-instances --instance-ids $instancia --output text | Out-Null
Invoke-Aws ec2 wait instance-running --instance-ids $instancia
for ($i = 0; $i -lt 30; $i++) {
    $ping = & aws --profile $perfil --region $region ssm describe-instance-information `
        --filters "Key=InstanceIds,Values=$instancia" --query 'InstanceInformationList[0].PingStatus' --output text
    if ($ping -eq 'Online') { break }
    Start-Sleep 10
}
if ($ping -ne 'Online') { throw 'La EC2 no respondió a Session Manager.' }

Stop-Tuneles
# MySQL de la EC2 solo escucha en su IP privada; SQL Server escucha en todas las interfaces.
$pids = foreach ($t in @(@{ Remoto = 3306; Local = 13306; Host = '<IP_PRIVADA_EC2>' }, @{ Remoto = 1433; Local = 11433; Host = 'localhost' })) {
    $argumentos = "ssm start-session --profile $perfil --region $region --target $instancia " +
        "--document-name AWS-StartPortForwardingSessionToRemoteHost " +
        "--parameters host=$($t.Host),portNumber=$($t.Remoto),localPortNumber=$($t.Local)"
    (Start-Process aws -ArgumentList $argumentos -WindowStyle Hidden -PassThru).Id
}
ConvertTo-Json @($pids) | Set-Content $estadoTuneles

foreach ($puerto in 13306, 11433) {
    $listo = $false
    for ($i = 0; $i -lt 30 -and -not $listo; $i++) {
        $listo = Test-NetConnection 127.0.0.1 -Port $puerto -InformationLevel Quiet -WarningAction SilentlyContinue
        if (-not $listo) { Start-Sleep 2 }
    }
    if (-not $listo) { throw "El túnel del puerto $puerto no abrió." }
}

$s = Invoke-Aws secretsmanager get-secret-value --secret-id <NOMBRE_DEL_SECRETO> --query SecretString --output text | ConvertFrom-Json
$valores = @{
    EUREKABANK_DB_URL               = 'jdbc:mysql://127.0.0.1:13306/eurekabank_gr09?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    EUREKABANK_DB_USER              = $s.mysqlUser
    EUREKABANK_DB_PASSWORD          = $s.mysqlPassword
    # El certificado de SQL Server es autofirmado; el tráfico ya viaja cifrado por el túnel de Session Manager.
    EUREKABANK_DB_CONNECTION_STRING = "Server=127.0.0.1,11433;Database=EurekaBankGR09;User Id=$($s.sqlUser);Password=$($s.sqlPassword);Encrypt=True;TrustServerCertificate=True"
    EUREKABANK_TG21_DB_URL                = 'jdbc:mysql://127.0.0.1:13306/eurekabank_tg21?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    EUREKABANK_TG23_DB_URL                = 'jdbc:mysql://127.0.0.1:13306/eurekabank_tg23?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    EUREKABANK_TG22_DB_CONNECTION_STRING = "Server=127.0.0.1,11433;Database=EurekaBankTG22;User Id=$($s.sqlUser);Password=$($s.sqlPassword);Encrypt=True;TrustServerCertificate=True"
    EUREKABANK_TG24_DB_CONNECTION_STRING = "Server=127.0.0.1,11433;Database=EurekaBankTG24;User Id=$($s.sqlUser);Password=$($s.sqlPassword);Encrypt=True;TrustServerCertificate=True"
}
# Variables de usuario: las heredan NetBeans/Payara, Visual Studio y dotnet run (reinícialos tras el primer uso).
foreach ($n in $variables) {
    [Environment]::SetEnvironmentVariable($n, $valores[$n], 'User')
    [Environment]::SetEnvironmentVariable($n, $valores[$n], 'Process')
}

Write-Host 'Listo: túneles abiertos (MySQL 13306, SQL Server 11433) y variables EUREKABANK_TG21/22/23/24_* configuradas.'
Write-Host 'Arranca los servidores; los celulares entran por el hotspot 192.168.137.1.'
Write-Host 'Al terminar: .\bddnube.ps1 -Detener (el dueño, para apagar la EC2: .\bddnube.ps1 -ApagarEc2)'
```
