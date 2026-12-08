---
title: Presentación EurekaBank RESTful .NET GR09
updated: 2026-11-05
---

# Portada institucional

Se conserva la portada de la presentación y el estilo de la plantilla maestra.

## 2. Caso de estudio: EurekaBank

Grupo 09 · RESTful .NET

Autenticación, cuentas y movimientos.

Depósitos, retiros y transferencias según el canal.

Cuatro clientes consumen un servicio central.

## 3. Arquitectura de la variante

Clientes: consola, escritorio, web y móvil.

↓

Endpoint REST → validación y servicio de negocio.

↓

Acceso a datos → SQL Server.

Los clientes acceden al servicio; la persistencia se concentra en el servidor.

## 4. Modelo conceptual

Clientes y cuentas se relacionan con moneda, movimientos y transferencias.

![Modelo conceptual de EurekaBank RESTful .NET](<../../../TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/01. CONCEPTUAL/GR09_EurekaBank_Conceptual_DotNet.png>)

Fuente: `TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/01. CONCEPTUAL/GR09_EurekaBank_Conceptual_DotNet.png`. SHA-256: `9cdec25b9ef11dedf1bc42721a1660708491adebfbed679cce50118218a45344`.

## 5. Modelo lógico

Claves y relaciones permiten seguir origen, destino y apuntes de una operación.

![Modelo lógico de EurekaBank RESTful .NET](<../../../TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/02. LOGICO/GR09_EurekaBank_Logical_DotNet.png>)

Fuente: `TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/02. LOGICO/GR09_EurekaBank_Logical_DotNet.png`. SHA-256: `a25fe36e54bc3dc25b3e14bc875d8782f533ae902ac7340eabb61d2830c09671`.

## 6. Modelo físico: SQL Server

El script ejecutado debe coincidir con el motor y el modelo físico.

![Modelo físico SQL Server del proyecto](<../../../TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_DotNet_SQLServer.png>)

Fuente: `TG.1.4. PAO202651_RESTFUL_DOTNET_CONBDD_NRC36884_GR09/02. MER/03. FISICO/GR09_EurekaBank_Physical_DotNet_SQLServer.png`. SHA-256: `1d17035b26537e82bfec7ffb7aa6781df743a645f15e30476c0963b8ef995e68`.

## 7. Preparación de la base

Motor: SQL Server

Scripts propios: Cargar_Datos_SQLServer.sql, Crear_BD_SQLServer.sql, Migrar_Transferencias_SQLServer.sql

Revisar creación, carga y migración antes de ejecutar.

Comprobar Cuenta, Movimiento, Credenciales y Transferencias.

## 8. Contrato REST / JSON

Servicio: http://127.0.0.1:5081/api/eureka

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

![Consola RESTful .NET · solicitud de credenciales GR09](<../../../capturas/gr09-documentacion/tg-1-4/console-login.png>)

Fuente: `capturas/gr09-documentacion/tg-1-4/console-login.png`. SHA-256: `3f1f1fcf2404ea8e181323e5b98dad28113b4ff0fe6193a143d60807085386d8`.

## 12. Cliente escritorio: acceso

Interfaz gráfica EurekaBank del grupo 09.

Usuario y Contraseña → Iniciar sesión.

![Escritorio RESTful .NET · vista de acceso propia GR09](<../../../capturas/gr09-documentacion/tg-1-4/desktop-login-current.png>)

Fuente: `capturas/gr09-documentacion/tg-1-4/desktop-login-current.png`. SHA-256: `91fe880e74f77c983b63c1d7dfcff8e27bd552ccc8b3acb18448c11a0ef00091`.

## 13. Cliente web: acceso

La web presenta el acceso y consume el servicio desde su propia configuración.

![Web RESTful .NET · vista de acceso propia GR09](<../../../capturas/gr09-documentacion/tg-1-4/web-login-current.png>)

Fuente: `capturas/gr09-documentacion/tg-1-4/web-login-current.png`. SHA-256: `a339c9bcd26216aa41ca6ef3b578a17dea0a7532a7b9201ae4bfb86d481e89c8`.

## 14. Cliente web: selección de cuenta

Después del acceso, seleccionar una cuenta autorizada.

La vista muestra la cuenta activa y sus operaciones.

Cambiar de cuenta actualiza el contexto de consulta.

Los controladores de la web consumen el servicio de la variante.

![Vista web autenticada y contexto de cuenta — RESTful .NET](<../../../capturas/presentacion/tg-1-4/web-menu.png>)

## 15. Cliente web: depósito

Seleccionar la cuenta activa y abrir Depósito.

Completar un importe válido y revisar los datos.

Enviar la solicitud mediante el controlador web.

Interpretar la respuesta y volver a consultar movimientos.

Una confirmación debe corresponder al registro en la BDD.

![Formulario de depósito del cliente web — RESTful .NET](<../../../capturas/presentacion/tg-1-4/web-deposito.png>)

## 16. Cliente web: transferencia

Seleccionar origen y destino diferentes.

Revisar cuenta autorizada, moneda e importe.

El cliente presenta la validación y el servidor aplica las reglas.

Evitar reenvíos ante una respuesta incierta: consultar primero el resultado.

![Formulario de transferencia del cliente web — RESTful .NET](<../../../capturas/presentacion/tg-1-4/web-transferencia.png>)

## 17. Cliente móvil: acceso actual GR09

Aplicación Android compilada desde el proyecto.

La captura muestra el formulario de acceso de esta variante.

![Móvil RESTful .NET · acceso actual de la aplicación GR09](<../../../capturas/presentacion/tg-1-4/mobile-login.png>)

Fuente: `capturas/gr09-documentacion/tg-1-4/mobile-login-current.png`. SHA-256: `a3c9bf473023baff05fdb40cf2dcdf703c9a865795a5637d9d17ad77ad5a5d31`.

## 18. Cliente móvil: transferencia

Acceso → selección de cuenta → operación.

Verificar cuenta activa, destino e importe.

El controlador móvil coordina el consumidor del servicio.

Los errores de conectividad se muestran sin asumir confirmación.

Cerrar sesión al finalizar el uso del dispositivo.

![Formulario de transferencia del cliente móvil — RESTful .NET](<../../../capturas/presentacion/tg-1-4/mobile-transfer.png>)

## 19. Identidad y navegación GR09

EurekaBank conserva una misma identidad bancaria entre variantes.

Acceso → cuenta activa → movimientos y operaciones → cierre.

Cada canal adapta los controles a su plataforma.

El consumidor configura el transporte SOAP o REST; el servidor conserva las reglas.

![Pantalla principal autenticada del cliente móvil — RESTful .NET](<../../../capturas/presentacion/tg-1-4/mobile-menu.png>)

## 20. Construcción del servidor

Restaurar y compilar el csproj de 04. SERVIDOR.

Iniciar el proyecto del servicio con su configuración.

Comprobar el puerto y una lectura de la API.

Una compilación correcta no acredita conexión a la BDD.

![Servicio publicado y respuesta de la variante](<../../../capturas/presentacion/tg-1-4/server-evidence.png>)

## 21. Construcción de los clientes

Consola: dotnet run en su csproj.

Escritorio: proyecto WPF. Web: ASP.NET Core MVC.

Móvil: proyecto MAUI Android y módulo compartido.

Conservar imágenes, estilos y referencias del proyecto.

![Estructura real de los módulos cliente](<../../../capturas/presentacion/tg-1-4/client-structure.png>)

## 22. Configuración y conectividad

Servicio de esta variante:

http://127.0.0.1:5081/api/eureka

En Android, localhost es el propio dispositivo.

Comprobar dirección, puerto, sesión y cuenta activa antes de una operación.

![Dirección del servicio y autenticación](<../../../capturas/presentacion/tg-1-4/api-evidence.png>)

## 23. Reglas bancarias

Autorización de la cuenta y estado operativo.

Importe válido y moneda compatible.

Origen y destino diferentes en transferencia.

Atomicidad de los registros y manejo de reintentos.

![Validación de la transferencia en el cliente web](<../../../capturas/presentacion/tg-1-4/web-transferencia.png>)

## 24. Verificación reproducible

1. Comprobar disponibilidad del servicio y la BDD.

2. Autenticar y obtener cuentas autorizadas.

3. Consultar movimientos de la cuenta activa.

4. Para una operación de laboratorio: registrar respuesta y verificar persistencia.

5. Cerrar sesión y comprobar protección de las rutas.

![Respuesta de autenticación y consulta de cuentas](<../../../capturas/presentacion/tg-1-4/api-evidence.png>)

## 25. Operación y diagnóstico

Revisar por capas: dirección → puerto → contrato → sesión → negocio → BDD.

Consultar registros del servicio ante fallos.

Respaldar antes de actualizar el esquema.

Distinguir error de transporte y rechazo funcional.

![Respuesta funcional y validaciones del cliente](<../../../capturas/presentacion/tg-1-4/web-transferencia.png>)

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
