---
title: Presentación EurekaBank RESTful Java GR09
updated: 2026-11-05
---

# Portada institucional

Portada institucional de la plantilla maestra. Grupo 09 · NRC 36884. Autores: Julio Enrique Viche Castillo y Gabriel Omar Murillo Medina. Docente: Ing. Eduardo Mauricio Campaña Ortega. Fecha: 05/11/2026.

## 2. Caso de estudio: EurekaBank

Grupo 09 · RESTful Java

Autenticación, cuentas y movimientos.

Depósitos, retiros y transferencias según el canal.

Cuatro clientes consumen un servicio central.

## 3. Arquitectura de la variante

Clientes: consola, escritorio, web y móvil.

↓

Endpoint REST → validación y servicio de negocio.

↓

Acceso a datos → MySQL.

Los clientes acceden al servicio; la persistencia se concentra en el servidor.

## 4. Modelo conceptual

Clientes y cuentas se relacionan con moneda, movimientos y transferencias.

![Modelo conceptual de EurekaBank RESTful Java](<../../02. MER/01. CONCEPTUAL/GR09_EurekaBank_Conceptual_Java.png>)

Fuente: `TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/02. MER/01. CONCEPTUAL/GR09_EurekaBank_Conceptual_Java.png`. SHA-256: `9cdec25b9ef11dedf1bc42721a1660708491adebfbed679cce50118218a45344`.

## 5. Modelo lógico

Claves y relaciones permiten seguir origen, destino y apuntes de una operación.

![Modelo lógico de EurekaBank RESTful Java](<../../02. MER/02. LOGICO/GR09_EurekaBank_Logical_Java.png>)

Fuente: `TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/02. MER/02. LOGICO/GR09_EurekaBank_Logical_Java.png`. SHA-256: `32a66512c2080acc9c519adbd101bdeddc002ff557d688c9d0b410854b03cad9`.

## 6. Modelo físico: MySQL

El script ejecutado debe coincidir con el motor y el modelo físico.

![Modelo físico MySQL del proyecto](<../../02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL.png>)

Fuente: `TG.1.3. PAO202651_RESTFUL_JAVA_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_Java_MySQL.png`. SHA-256: `e39e9b889eab883354fe800af408df9698f077d460bdfe09c2eef0a182e0e9f2`.

## 7. Preparación de la base

Motor: MySQL

Scripts propios: Carga_Datos.sql, Crea_BD.sql, Migrar_Transferencias_MySQL.sql

Revisar creación, carga y migración antes de ejecutar.

Comprobar Cuenta, Movimiento, Credenciales y Transferencias.

## 8. Contrato REST / JSON

Servicio: http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka

La API define rutas, verbos y cuerpos JSON.

El cliente interpreta respuesta y errores HTTP.

La sesión identifica al usuario y sus cuentas.

## 9. Autenticación: secuencia

1. La vista recoge usuario y contraseña.

2. El controlador llama al consumidor del servicio.

3. El servidor valida la credencial y crea la sesión.

4. El cliente obtiene las cuentas autorizadas.

5. La vista permite seleccionar una cuenta para operar.

## 10. Transferencia: secuencia

1. Seleccionar cuenta de origen y destino.

2. Validar importe, titularidad, estado y moneda.

3. Enviar la solicitud autenticada al servicio.

4. Registrar los apuntes relacionados en una transacción.

5. Confirmar el conjunto o revertirlo; presentar la respuesta.

## 11. Cliente consola: acceso

La captura muestra el prompt de acceso del cliente de consola.

Después de autenticar, el usuario selecciona una cuenta y una opción del menú.

![Consola RESTful Java · solicitud de credenciales GR09](<../../../capturas/gr09-documentacion/tg-1-3/console-login.png>)

Fuente: `capturas/gr09-documentacion/tg-1-3/console-login.png`. SHA-256: `5ca06d6cc0e7ae4ec20c625b02812566a11408080153600b8f959a8bd505fee8`.

## 12. Cliente escritorio: acceso

Interfaz gráfica EurekaBank del grupo 09.

Usuario y Contraseña → Iniciar sesión.

![Escritorio RESTful Java · vista de acceso propia GR09](<../../../capturas/gr09-documentacion/tg-1-3/desktop-login-current.png>)

Fuente: `capturas/gr09-documentacion/tg-1-3/desktop-login-current.png`. SHA-256: `e8b8e1412f557b01f271865ccf7a137856339ae030c569726b9d00b605830d58`.

## 13. Cliente web: acceso

La web presenta el acceso y consume el servicio desde su propia configuración.

![Web RESTful Java · vista de acceso propia GR09](<../../../capturas/gr09-documentacion/tg-1-3/web-login-current.png>)

Fuente: `capturas/gr09-documentacion/tg-1-3/web-login-current.png`. SHA-256: `9b18055f84bd502c756f063e27dd0fbc86f7833f919fa905e5241eb7e2fa38e5`.

## 14. Cliente web: selección de cuenta

Después del acceso, seleccionar una cuenta autorizada.

La vista muestra la cuenta activa y sus operaciones.

Cambiar de cuenta actualiza el contexto de consulta.

Los controladores de la web consumen el servicio de la variante.

![Vista web autenticada y contexto de cuenta — RESTful Java](<../../../capturas/presentacion/tg-1-3/web-menu.png>)

## 15. Cliente web: depósito

Seleccionar la cuenta activa y abrir Depósito.

Completar un importe válido y revisar los datos.

Enviar la solicitud mediante el controlador web.

Interpretar la respuesta y volver a consultar movimientos.

Una confirmación debe corresponder al registro en la BDD.

![Formulario de depósito del cliente web — RESTful Java](<../../../capturas/presentacion/tg-1-3/web-deposito.png>)

## 16. Cliente web: transferencia

Seleccionar origen y destino diferentes.

Revisar cuenta autorizada, moneda e importe.

El cliente presenta la validación y el servidor aplica las reglas.

Evitar reenvíos ante una respuesta incierta: consultar primero el resultado.

![Formulario de transferencia del cliente web — RESTful Java](<../../../capturas/presentacion/tg-1-3/web-transferencia.png>)

## 17. Cliente móvil: acceso actual GR09

Aplicación Android compilada desde el proyecto.

La captura muestra el formulario de acceso de esta variante.

![Móvil RESTful Java · acceso actual de la aplicación GR09](<../../../capturas/presentacion/tg-1-3/mobile-login.png>)

Fuente: `capturas/gr09-documentacion/tg-1-3/mobile-login-current.png`. SHA-256: `a9aa41dc57b4c195700f3b1f87439907ffa2569091471118b8012fce44937612`.

## 18. Cliente móvil: transferencia

Acceso → selección de cuenta → operación.

Verificar cuenta activa, destino e importe.

El controlador móvil coordina el consumidor del servicio.

Los errores de conectividad se muestran sin asumir confirmación.

Cerrar sesión al finalizar el uso del dispositivo.

![Formulario de transferencia del cliente móvil — RESTful Java](<../../../capturas/presentacion/tg-1-3/mobile-transfer.png>)

## 19. Identidad y navegación GR09

EurekaBank conserva una misma identidad bancaria entre variantes.

Acceso → cuenta activa → movimientos y operaciones → cierre.

Cada canal adapta los controles a su plataforma.

El consumidor configura el transporte SOAP o REST; el servidor conserva las reglas.

![Pantalla principal autenticada del cliente móvil — RESTful Java](<../../../capturas/presentacion/tg-1-3/mobile-menu.png>)

## 20. Construcción del servidor

Abrir el pom.xml del módulo 04. SERVIDOR.

Compilar con Maven y publicar el WAR en Payara.

Comprobar el contexto y el contrato o ruta efectiva.

Una compilación correcta no acredita conexión a la BDD.

![Servicio publicado y respuesta de la variante](<../../../capturas/presentacion/tg-1-3/server-evidence.png>)

## 21. Construcción de los clientes

Consola y escritorio: Maven y punto de entrada del módulo.

Web: WAR publicado con su contexto propio.

Móvil: Gradle y dispositivo Android.

Conservar imágenes, estilos y referencias del proyecto.

![Estructura real de los módulos cliente](<../../../capturas/presentacion/tg-1-3/client-structure.png>)

## 22. Configuración y conectividad

Servicio de esta variante:

http://127.0.0.1:8080/WS_EurekaBank_REST_JAVA/api/eureka

En Android, localhost es el propio dispositivo.

Comprobar dirección, puerto, sesión y cuenta activa antes de una operación.

![Dirección del servicio y autenticación](<../../../capturas/presentacion/tg-1-3/api-evidence.png>)

## 23. Reglas bancarias

Autorización de la cuenta y estado operativo.

Importe válido y moneda compatible.

Origen y destino diferentes en transferencia.

Atomicidad de los registros y manejo de reintentos.

![Validación de la transferencia en el cliente web](<../../../capturas/presentacion/tg-1-3/web-transferencia.png>)

## 24. Verificación reproducible

1. Comprobar disponibilidad del servicio y la BDD.

2. Autenticar y obtener cuentas autorizadas.

3. Consultar movimientos de la cuenta activa.

4. Para una operación de laboratorio: registrar respuesta y verificar persistencia.

5. Cerrar sesión y comprobar protección de las rutas.

![Respuesta de autenticación y consulta de cuentas](<../../../capturas/presentacion/tg-1-3/api-evidence.png>)

## 25. Operación y diagnóstico

Revisar por capas: dirección → puerto → contrato → sesión → negocio → BDD.

Consultar registros del servicio ante fallos.

Respaldar antes de actualizar el esquema.

Distinguir error de transporte y rechazo funcional.

![Respuesta funcional y validaciones del cliente](<../../../capturas/presentacion/tg-1-3/web-transferencia.png>)

## 26. Conclusiones

Los cuatro clientes consumen un servicio central.

La cuenta activa y la sesión delimitan el contexto de operación.

La separación de capas permite cambiar transporte y presentación.

Las transferencias requieren coherencia de los registros persistidos.

## 27. Recomendaciones

Verificar configuración y recursos antes de publicar.

Mantener el contrato y sus consumidores sincronizados.

Respaldar la base antes de modificar el esquema.

Consultar registros por capa ante un error.

Comprobar las operaciones mediante respuesta y persistencia.

## 28. Referencias bibliográficas

Fielding, R. T. (2000). Architectural Styles and the Design of Network-based Software Architectures [Tesis doctoral, University of California, Irvine]. https://ics.uci.edu/~fielding/pubs/dissertation/top.htm

Elmasri, R., & Navathe, S. B. (2016). Fundamentals of Database Systems (7.ª ed.). Pearson.
