# 03. BDD — Base de Datos en la Nube (MySQL)

Modalidad **BDDNUBE**: MySQL 8 en AWS EC2 (`us-east-2`), accesible solo desde la VPC.

| Script | Contenido |
|---|---|
| `01_Crear_BD_MySQL.sql` | Base `conuni_soap_java` con las tablas `usuarios` y `conversiones` |
| `02_Cargar_Datos_MySQL.sql` | Usuario de prueba `MONSTER` / `MONSTER9` (clave con hash PBKDF2) |

- **usuarios**: credenciales del inicio de sesión del servicio `ServicioAutenticacion`.
- **conversiones**: historial de cada conversión exitosa de `ServicioConversion` (longitud, masa y temperatura).

El servidor lee la conexión de las variables `DB_URL`, `DB_USER` y `DB_PASSWORD`.
