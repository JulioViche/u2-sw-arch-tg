# 02. MER — Modelo Entidad-Relación

Modalidad **BDDNUBE (Base de Datos en la Nube)**: base `conuni_soap_dotnet` en SQL Server 2022 sobre AWS EC2.

Las conversiones se calculan en el servidor SOAP; la base guarda las credenciales del inicio de sesión y el historial de conversiones. Las dos entidades son independientes (sin relación entre ellas).

```
USUARIOS                              CONVERSIONES
------------------------------        ---------------------------------
PK id_usuario     INT IDENTITY           PK id_conversion   (identidad)
   username       VARCHAR(30) UQ         magnitud        VARCHAR(15)
   password_hash  VARCHAR(200)           valor           FLOAT
   activo         BIT                   unidad_origen   VARCHAR(20)
   creado_en      DATETIME2                unidad_destino  VARCHAR(20)
                                         resultado       FLOAT
                                         fecha           DATETIME2
```

- **USUARIOS**: credenciales de `ServicioAutenticacion`; la clave se guarda con hash PBKDF2-SHA256.
- **CONVERSIONES**: un registro por cada conversión exitosa de longitud, masa o temperatura.

Scripts en `03. BDD`.
