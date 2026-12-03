# Revisión de contenido de los manuales técnicos

Fecha: 4 de noviembre de 2026.

## Resultado de la comparación

Los manuales necesitan más explicación técnica y procedimientos reproducibles. Haber completado los recuadros con imágenes no equivale a haber completado su contenido. Conviene ampliarlos y, al mismo tiempo, reducir capturas repetidas o ajenas al entorno de cada variante.

Paginación calculada con Microsoft Word sobre los archivos actuales:

| Documento | Páginas | Imágenes en el cuerpo | Tablas |
|---|---:|---:|---:|
| Ejemplo SOAP Java | 243 | 132 | 37 |
| TG.1.1 SOAP Java actualizado | 55 | 81 | 5 |
| TG.1.2 SOAP .NET actualizado | 58 | 79 | 4 |
| TG.1.3 REST Java actualizado | 59 | 76 | 8 |
| TG.1.4 REST .NET actualizado | 50 | 65 | 16 |

Las tablas del ejemplo contienen listados SQL, clases, pruebas, vistas y recursos completos. Los cuadros que aún aparecen como tablas en nuestros documentos corresponden a figuras de interfaces pendientes, no a esos listados. La paginación depende también de fuentes, márgenes, tamaño de imágenes y distribución de tablas; el número de páginas no mide por sí solo la cobertura.

El ejemplo desarrolla la creación de paquetes y clases mediante asistentes, incorpora el SQL de creación y carga, código de acceso a datos, modelos, servicios, pruebas, controladores, vistas y recursos móviles. Nuestros manuales tienen las secciones equivalentes, pero muchas contienen una instrucción general y una captura de aproximadamente 26 líneas del archivo. Falta explicar su papel, configuración, comportamiento y verificación.

## Capturas que aportan poco en su forma actual

1. El recorrido completo de consola aparece siete veces en SOAP Java y REST Java, y ocho veces en las dos variantes .NET. Conservarlo una vez y referenciarlo desde los pasos correspondientes.
2. Solicitud y respuesta del servicio aparecen tanto en el recuadro de código como en las figuras de prueba. Integrar el ejemplo de petición en texto copiable y mantener una sola evidencia de la respuesta.
3. Las mismas capturas del servicio y controlador compartidos de .NET aparecen cuatro veces. Explicar el módulo compartido una vez y documentar después las diferencias de integración de cada cliente.
4. Una pantalla de movimientos se reutiliza como evidencia de depósito en algunos clientes. Puede ilustrar los controles presentes, pero una consulta por sí sola no demuestra un nuevo depósito. Ajustar el pie o usar una confirmación real ya disponible.
5. Los cuatro pasos del instalador SoapUI del ejemplo se repiten en los cuatro manuales. Son material secundario, especialmente en REST. Resumirlos o moverlos a un anexo común; priorizar cómo probar nuestra API.
6. Las imágenes de creación MySQL del ejemplo aportan menos a los manuales SQL Server que una explicación de sus scripts propios. Mantener las referencias solo si ayudan a comprender el procedimiento y separar claramente ambos motores.
7. Algunos extractos de código muestran declaraciones o el inicio de una clase, sin alcanzar el método que se quiere explicar. Elegir el fragmento relevante y presentarlo como código editable con una explicación breve.

## Información que merece completarse

| Prioridad | Contenido | Criterio de finalización |
|---|---|---|
| 1 | Instalación y puesta en marcha de cada variante | Un lector puede preparar dependencias, iniciar la base, compilar, desplegar y abrir los clientes siguiendo comandos y rutas del repositorio. |
| 1 | Configuración | Tabla de variables, propósito, archivo o proceso donde se aplican, puertos y dirección del emulador; ejemplos sin secretos. |
| 1 | Base de datos | Orden de creación/carga/migración, diferencias entre instalación nueva y base existente, consultas de verificación y explicación de tablas y relaciones relevantes. |
| 1 | Contrato SOAP o REST | Entradas, salidas, autenticación y errores por operación; ejemplos copiables y su resultado esperado. |
| 2 | Arquitectura y recorrido de una operación | Diagrama, responsabilidad de cada capa y seguimiento desde cliente hasta base y respuesta. |
| 2 | Reglas bancarias | Titularidad, moneda, importe, sesión y atomicidad; explicación de las validaciones que realmente implementa cada variante. |
| 2 | Construcción e integración de clientes | Punto de entrada, consumidor del servicio, controlador y vista; particularidades reales de consola, escritorio, web y móvil. |
| 2 | Pruebas reproducibles | Datos de entrada, pasos, resultado esperado, resultado observado y evidencia; distinguir operaciones reales, formularios y referencias del ejemplo. |
| 3 | Operación y mantenimiento | Errores frecuentes, ubicación de registros, diagnóstico de conectividad y respaldo/restauración según el motor. |
| 3 | Navegación y anexos | Índice, figuras coherentes, referencias internas y enlaces a archivos fuente; retirar marcadores de funciones no disponibles. |

## Orden recomendado de trabajo

Primero completar la instalación, configuración, BDD y contrato de TG.1.1 SOAP Java con información verificada del código. Después usar esa estructura para las otras tres variantes, sustituyendo los detalles de protocolo, motor, comandos y clientes. La explicación de componentes compartidos y los recorridos visuales pueden reutilizarse con referencias internas.

Eliminar duplicados y ampliar explicaciones son tareas complementarias: el resultado puede tener más contenido útil sin crecer proporcionalmente en páginas. Un rango editorial aproximado de 70 a 100 páginas por manual puede ser razonable después de reorganizarlo, pero no es un requisito ni una meta de relleno. El criterio es poder instalar, entender, probar y mantener la variante con el manual y el repositorio.

## Alcance de esta revisión

Se compararon el ejemplo y las cuatro copias `.updated.docx`, sus fuentes Markdown, las referencias de imágenes y scripts existentes del repositorio. Esta revisión no ejecutó nuevas operaciones bancarias ni modificó los manuales. Los comandos de puesta en marcha deben verificarse antes de publicarlos: por ejemplo, algunos scripts Java existentes conservan rutas absolutas de otro equipo.
