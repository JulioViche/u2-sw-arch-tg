# EurekaBank móvil · TG2.4 .NET REST

Cliente móvil MAUI (Mashup) de TG2.4: consume el servidor de `../04. SERVIDOR`. El móvil Java de TG2.3 permanece en `../JAVA RESTFUL NUBE/04. CLIMOV`.

La app usa `/api/eureka/`, inicio de sesión con token Bearer y las rutas `/api/eureka/movil/` de TG2.4. Por defecto apunta a `http://10.0.2.2:5081/api/eureka/` desde el emulador Android y a `http://localhost:5081/api/eureka/` en el equipo. La URL se puede cambiar en la pantalla de ingreso. Para un dispositivo físico o una red externa utiliza HTTPS con un certificado confiable.

Para ejecutar las comprobaciones del cliente sin el workload MAUI:

```powershell
dotnet run --project EurekaBankMovil.Comprobaciones/EurekaBankMovil.Comprobaciones.csproj
```

Para compilar Android se requieren el SDK .NET y el workload MAUI Android compatibles con el proyecto:

```powershell
dotnet build EurekaBankMovil/EurekaBankMovil.csproj -f net10.0-android
```

El servidor y su base deben estar configurados y accesibles para probar operaciones completas. No guardes credenciales reales en el proyecto.

## Probar contra AWS ECS

En la pantalla de ingreso escriba la URL de la API en la nube, por ejemplo `http://IP_ECS:8080/api/eureka/` (la IP actual la muestra `U2brir-clientes.ps1`). Solo las compilaciones Debug aceptan HTTP; el servidor de ECS no tiene HTTPS.
