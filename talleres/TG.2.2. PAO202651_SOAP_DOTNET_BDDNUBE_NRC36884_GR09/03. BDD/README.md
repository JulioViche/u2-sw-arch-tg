# 03. BDD — Base de Datos en la Nube (SQL Server)

Modalidad **BDDNUBE**: SQL Server 2022 en AWS EC2 (`us-east-2`), accesible solo desde la VPC.

| Script | Contenido |
|---|---|
| `01_Crear_BD_SQLServer.sql` | Base `conuni_soap_dotnet` con las tablas `usuarios` y `conversiones` |
| `02_Cargar_Datos_SQLServer.sql` | Usuario de prueba `MONSTER` / `MONSTER9` (clave con hash PBKDF2) |

- **usuarios**: credenciales del inicio de sesión del servicio `ServicioAutenticacion`.
- **conversiones**: historial de cada conversión exitosa de `ServicioConversion` (longitud, masa y temperatura).

El servidor lee la conexión de la variable `CONUNI_DB_CONNECTION_STRING`.
