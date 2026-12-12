# EurekaBank · Arquitectura de nube de la Unidad 2

Los cuatro talleres documentan el mismo despliegue BDDNUBE. Los servidores de aplicación se ejecutan en el equipo del laboratorio y se conectan a dos motores de base de datos en una instancia Amazon EC2 de `us-east-2` mediante AWS Systems Manager Session Manager. La instancia estaba en ejecución y SSM Agent respondía al consultar el inventario el 12 de diciembre de 2026.

![Despliegue compartido de los cuatro talleres EurekaBank](00-vista-general.svg)

| Vista | PlantUML editable | Diagrama SVG |
| --- | --- | --- |
| Despliegue compartido y acceso a AWS | [Fuente](00-vista-general.puml) | [Vista general](00-vista-general.svg) |
| TG.2.1 · SOAP Java | [Fuente](01-tg21-soap-java.puml) | [Despliegue SOAP Java](01-tg21-soap-java.svg) |
| TG.2.2 · SOAP .NET | [Fuente](02-tg22-soap-dotnet.puml) | [Despliegue SOAP .NET](02-tg22-soap-dotnet.svg) |
| TG.2.3 · REST Java | [Fuente](03-tg23-rest-java.puml) | [Despliegue REST Java](03-tg23-rest-java.svg) |
| TG.2.4 · REST .NET | [Fuente](04-tg24-rest-dotnet.puml) | [Despliegue REST .NET](04-tg24-rest-dotnet.svg) |
| Configuración de los servicios REST en ECS | [Fuente](05-aws-ecs-fargate.puml) | [Despliegue configurado en Fargate](05-aws-ecs-fargate.svg) |

## Servidores, puertos y bases

| Taller | Servidor de aplicación local | Contrato | Puerto local del túnel → destino en EC2 | Base asignada |
| --- | --- | --- | --- | --- |
| TG.2.1 · SOAP Java | Payara, WAR en `:8080` | `/eurekabank-soap-java-servidor/WSEureka` con `?wsdl` para el contrato | `13306 → 3306` en la IP privada de EC2, mediante JDBC | `eurekabank_tg21` |
| TG.2.2 · SOAP .NET | ASP.NET Core / Kestrel, CoreWCF en `:5080` | `/WSEureka` con `?wsdl` para el contrato | `11433 → 1433` en el loopback de EC2, mediante SqlClient | `EurekaBankTG22` |
| TG.2.3 · REST Java | Payara, WAR en `:8080` | `/eurekabank-rest-java-servidor/api/eureka` | `13306 → 3306` en la IP privada de EC2, mediante JDBC | `eurekabank_tg23` |
| TG.2.4 · REST .NET | ASP.NET Core Web API / Kestrel en `:5081` | `/api/eureka` | `11433 → 1433` en el loopback de EC2, mediante SqlClient | `EurekaBankTG24` |

1. Los clientes consumen el servidor de su taller. Los clientes web y móviles consultan OpenStreetMap y OSRM para renderizar el mapa y calcular rutas. El servidor consulta las tasas de Frankfurter por HTTPS.
2. La identidad de AWS autoriza el inicio de la sesión y la lectura de los parámetros de conexión. `bddnube.ps1` configura las variables del usuario de Windows que heredan Payara y .NET. Los servidores usan las credenciales de sus respectivos motores SQL.
3. El plugin escucha en `127.0.0.1:13306` y `127.0.0.1:11433`. Session Manager establece el canal con SSM Agent en la EC2. El agente reenvía el tráfico a MySQL por la IP privada de la instancia y a SQL Server por el loopback de esa misma instancia. [Guía de acceso del proyecto](../acceso-companero-bddnube.md) · [Reenvío de puertos de Session Manager](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-sessions-start.html)
4. La EC2 está en `us-east-2a`, dentro de una subred con ruta a Internet Gateway. Tiene perfil IAM de instancia, un volumen EBS `gp3` cifrado de 40 GiB y una IP pública. Su grupo de seguridad limita el ingreso SQL `3306/1433` al grupo `eurekabank-ecs-test`. La ruta de administración usa Session Manager.
5. El cifrado del túnel cubre el tramo entre el equipo y SSM Agent. En el perfil documentado, JDBC usa `sslMode=DISABLED` y SqlClient usa `Encrypt=True` con `TrustServerCertificate=True`, que omite la validación del certificado SQL Server. [Configuración del túnel](../../scripts/infra/bddnube.ps1#L70-L101)

La EC2 es un punto de dependencia común para los cuatro talleres. Las cuatro bases son lógicas y están distribuidas entre dos motores en esa instancia. El estado de sesión de cada aplicación se conserva en memoria del proceso. Un reinicio de la aplicación invalida esas sesiones y una parada de EC2 interrumpe el acceso a la persistencia de los cuatro talleres.

## Configuración de ECS Fargate

Los servicios REST de EurekaBank apuntaban a las definiciones de tarea `:3`, con cero tareas deseadas y cero en ejecución. Cada tarea está configurada con `awsvpc`, IP pública y subredes en `us-east-2a`, `us-east-2b` y `us-east-2c`. Las subredes tienen ruta por defecto a Internet Gateway. Ambos servicios carecen de un balanceador asociado. El grupo de tareas restringe el ingreso a IPv4 específicas con máscara `/32`. [Red de tareas Fargate](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/fargate-task-networking.html)

| Configuración | TG.2.3 · Java REST | TG.2.4 · .NET REST |
| --- | --- | --- |
| Imagen referenciada | `eurekabank/java-rest:20261202` | `eurekabank/dotnet-rest:20261208` |
| Recursos por tarea | 1 vCPU, 2048 MiB | 0,5 vCPU, 1024 MiB |
| Puertos de contenedor | TCP 8080 y 8181 | TCP 8080 |
| Persistencia | MySQL en la IP privada de la EC2, base histórica `java_restful_nube` | Cadena de conexión inyectada desde Secrets Manager. Destino exacto pendiente de verificar |
| Logs | `/ecs/eurekabank-u2`, retención de 7 días | `/ecs/eurekabank-u2`, retención de 7 días |

La definición de tarea referencia un rol de ejecución de ECS para extraer las imágenes de ECR, recuperar las variables declaradas en Secrets Manager y escribir registros con `awslogs`. Las definiciones históricas de SOAP Java y SOAP .NET están registradas, y sus servicios de EurekaBank fueron retirados del clúster. [Rol de ejecución de tareas ECS](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/task_execution_IAM_role.html)

## Evidencia y alcance

- **Configuración de los talleres.** Puertos, endpoints, variables y esquema de conexión contrastados con el código y los scripts. [Configuración BDDNUBE](../../scripts/infra/bddnube.ps1) · [Arranque de los cuatro servidores](../../scripts/infra/levantar-servidores.ps1) · [Fuentes de documentación](../../fuentes-docs/)
- **Amazon RDS.** La guía académica propone RDS y los manuales Java mencionan MySQL en RDS. El script BDDNUBE dirige el túnel hacia la IP privada de EC2 y el inventario de la cuenta consultada devolvió cero instancias RDS en `us-east-2`. Esa evidencia sustenta la topología de los diagramas. [Guía académica](../../../vault/05-reference/mashup-workshop-guide.md) · [Verificación REST previa](../workflows/eurekabank-rest-bddnube.md)
- **Consulta del 12 de diciembre de 2026.** Se consultaron metadatos de EC2, VPC, SSM, ECS, RDS, ECR y CloudWatch Logs en `us-east-2`. La prueba de una operación bancaria de extremo a extremo y el contenido de los secretos quedan fuera de la verificación.

Los archivos `.puml` son autónomos. PlantUML genera un `.svg` por archivo con este comando desde la carpeta de los diagramas.

```powershell
java -jar plantuml.jar -charset UTF-8 -tsvg .
```
