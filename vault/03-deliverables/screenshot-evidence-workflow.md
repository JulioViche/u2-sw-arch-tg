---
title: Screenshot Evidence and Documentation Workflow
type: guideline
tags:
  - documentation
  - screenshots
  - evidence
  - automation
  - templates
  - eurekabank
created: 2026-11-04
updated: 2026-11-04
aliases:
  - Screenshot Capture Workflow
  - Evidence Capture Pipeline
---

# Flujo de evidencias visuales para los cuatro proyectos

## Propósito

Estandarizar la planificación, captura, selección e inserción de evidencia real para las cuatro variantes de EurekaBank y sus cuatro entregables por variante (16 documentos Office en total). La referencia indicada por el usuario, `examples/04.WS_SOAP_EUREKABANK_JAVA.docx`, sirve para estudiar la narrativa paso a paso, la numeración y los pies/índices de figuras; no es el template maestro aprobado, no verifica el estado del código actual y no autoriza copiar sus capturas, credenciales, nombres ni afirmaciones técnicas. Para producir Office se conserva el template correspondiente de `templates/` y se sigue `AGENTS.md`.

## Principios que no se negocian

1. La captura debe provenir de la variante ejecutada que se documenta. SOAP Java, SOAP .NET, REST Java y REST .NET pueden parecerse, pero sus endpoints, clientes, mensajes y herramientas no son intercambiables.
2. La imagen es evidencia, no ilustración sintética: la IA puede guiar una prueba, tomar la captura mediante una herramienta disponible y revisar legibilidad/coherencia; no debe inventar, reconstruir ni retocar resultados, pantallas o datos. Conservar el PNG original. Si se requiere recorte o anotación, producir una copia identificada y conservar también el original.
3. No capturar credenciales, claves, tokens, datos personales reales ni ventanas ajenas al proyecto. Usar exclusivamente datos de prueba controlados y revisar la imagen antes de insertarla.
4. Cada figura tiene un propósito verificable, un ID estable, un pie informativo y una relación con un requisito, caso de uso o paso de instalación. No capturar por llenar páginas.
5. Las capturas de un proyecto de referencia no reemplazan evidencia de la variante actual. No presentar una captura SOAP Java como prueba de REST o .NET.
6. Incluir evidencia pertinente en los cuatro tipos de documento cuando el template y el propósito lo permitan: una vista de interfaz en ERS, vistas asociadas a los casos de uso en ECUD, secuencia de implementación/pruebas en el manual y una selección breve para la presentación. No copiar toda la galería del manual en cada documento; diagramas UML siguen siendo diagramas y no se sustituyen por capturas de pantalla.

## Variantes que deben mantenerse separadas

| ID | Protocolo | Lenguaje/plataforma | Evidencia específica que debe verificarse |
|---|---|---|---|
| TG.1.1 | SOAP | Java | WSDL y solicitud/respuesta SOAP reales; clientes que existan en esta variante |
| TG.1.2 | SOAP | .NET | Contrato/endpoint SOAP real y solicitud/respuesta SOAP; clientes que existan en esta variante |
| TG.1.3 | REST | Java | Ruta HTTP, método, código de estado y JSON reales; clientes que existan en esta variante |
| TG.1.4 | REST | .NET | Ruta HTTP, método, código de estado y JSON reales; clientes que existan en esta variante |

La estructura académica se mantiene por proyecto: `01. UML/01. ERS/`, `01. UML/02. ECUD/`, `05. DOCUMENTACION/01. MANUAL TECNICO/` y `05. DOCUMENTACION/02. PRESENTACION/`. Confirmar en `AGENTS.md` y en el árbol del proyecto los nombres exactos de carpetas y bases de archivo antes de generar; no inferirlos del nombre de otra variante ni de un documento histórico.

## Flujo recomendado, con puertas de revisión

### 1. Fijar identidad y evidencia de la variante

Antes de redactar, registrar TG, protocolo, lenguaje, ruta raíz, template Word/PPTX, cuatro nombres base establecidos y comandos de ejecución verificados. Consultar el código, scripts de BDD, pruebas y runbooks de esa variante. Mantener una matriz de los 16 entregables con estados `fuente Markdown`, `borrador`, `capturas`, `Office final`, `renderizado` y `revisión visual`. Resolver contradicciones de nombres en las instrucciones antes de generar; la plantilla no decide los hechos técnicos.

### 2. Convertir el ejemplo en una lista de comprobación, no en contenido copiado

Del manual de ejemplo tomar únicamente patrones útiles: orden temporal, explicación breve antes de la figura, numeración consistente y registro de figuras/tablas. Seleccionar primero un conjunto compacto de evidencias que demuestre instalación, configuración, ejecución y resultados significativos de la variante actual. No replicar automáticamente cada paso o cantidad de imágenes del ejemplo.

Preparar un manifiesto de capturas por variante antes de ejecutar la aplicación. Como mínimo, cada fila contiene:

| Campo | Uso |
|---|---|
| ID y nombre de archivo | Identidad estable, por ejemplo `tg-1-1-cap-001-wsdl.png` |
| Proyecto/canal | TG y cliente (consola, escritorio, móvil, web, API/servicio o BDD) |
| Requisito, CU o paso | Qué sección y qué afirmación respalda |
| Precondición y acción | Estado inicial y operación que se ejecuta |
| Resultado esperado y observado | Deben coincidir con lo que se ve realmente |
| Pie de figura y documentos destino | ERS/ECUD/manual/presentación, sólo donde aporte valor |
| Ruta de archivo y revisión | Ubicación de la captura original y control de privacidad/legibilidad |

### 3. Redactar las cuatro fuentes Markdown y preparar el borrador

Completar las fuentes `.md` en español con hechos verificados del proyecto y el template asignado. En la versión de trabajo, poner un marcador explícito junto al pie previsto, como `[CAPTURA PENDIENTE: TG-1.1-CAP-001 — publicar y comprobar WSDL]`, en lugar de dejar un espacio en blanco sin contexto. Vincular ese ID al manifiesto.

Generar borradores `.docx`/`.pptx` con los templates maestros para revisar estructura, paginación, secuencia y espacio de figura. Mantener los borradores y fuentes temporales fuera de las rutas de entrega finales (por ejemplo, en una carpeta temporal de trabajo); identificarlos como borradores y no reemplazar el nombre oficial. Conservar portada, arte, campos, saltos, márgenes, orientación y estilo del template. El borrador no debe presentarse como entrega lista mientras tenga marcadores pendientes.

### 4. Ejecutar y capturar la aplicación real

Preferir recorridos automatizados y repetibles (pruebas de interfaz, navegador automatizado o emulador) cuando existan y hayan sido comprobados para esa variante. Si se usa control de escritorio por IA, sólo hacerlo si la herramienta está habilitada en la sesión, apuntar a la ventana de la aplicación correcta y verificar el resultado tras cada acción. Para Android, usar el emulador/dispositivo de la variante y una captura de pantalla directa; para el portal web, capturar la aplicación ejecutándose, no una maqueta; para consola, capturar el cliente real con la respuesta de prueba.

Una captura es automática sólo si se registra desde la aplicación en ejecución. Si no hay herramienta de captura/control disponible, dejar el estado pendiente y solicitar una captura real o habilitar la herramienta; no sustituirla por una imagen generada por IA ni afirmar que se automatizó.

Guardar los originales en una sola carpeta de evidencia por variante, siguiendo la ubicación de capturas ya establecida en el proyecto cuando exista (en este repositorio: `05. DOCUMENTACION/01. MANUAL TECNICO/Capturas/`). Usar nombres estables, por ejemplo `tg-1-3-cap-004-rest-deposito-web.png`. Referenciar el mismo archivo desde varios Markdown cuando proceda, sin crear copias divergentes. Capturar con resolución suficiente, estado final visible y sólo las ventanas necesarias; preferir PNG y conservar la resolución original.

### 5. Revisar evidencia con IA e insertarla en los cuatro documentos

La revisión visual debe comprobar que el título/caption coincide con el contenido, que se ve la variante y el resultado, que el texto es legible, que no hay credenciales ni datos reales y que la figura respalda la afirmación redactada. La IA puede señalar problemas o sugerir un nuevo recorrido de captura, pero una captura ilegible o falsa se vuelve a tomar desde la aplicación.

Reemplazar cada marcador por la imagen real junto a su pie y actualizar el Markdown canónico para que apunte al archivo de evidencia. Distribución recomendada:

- **ERS:** una o pocas capturas representativas de interfaces en la sección de interfaces de usuario, como complemento de requisitos; mantener intacta la especificación formal.
- **ECUD:** capturas concretas junto al caso/flujo que ilustran; mantener actores, precondiciones, flujos alternos y diagramas coherentes.
- **Manual técnico:** secuencia suficiente para demostrar instalación, despliegue, clientes y operaciones; explicar antes/después de cada imagen.
- **Presentación:** selección mínima de pantallas que ayuden a explicar arquitectura/resultado; no convertir las diapositivas en un manual ni reducir el tamaño hasta volver ilegible la captura.

Generar las cuatro salidas finales desde sus fuentes Markdown canónicas y sus masters aprobados. Cada documento usa únicamente imágenes pertinentes y datos confirmados de su stack. Incluir al menos una evidencia visual relevante en cada tipo si el template/rúbrica admite ese contenido; si un documento requiere un diagrama y no una pantalla, respetar esa exigencia y documentar la decisión en el manifiesto.

### 6. Validar antes de marcar el proyecto terminado

1. Verificar las 4 fuentes Markdown y las 4 salidas Office de la variante; confirmar los nombres exactos, el stack, autores y metadatos.
2. Comprobar que no queda ningún marcador `CAPTURA PENDIENTE`, vínculo roto, pie sin imagen o figura sin pie; actualizar índices de figuras/tablas y campos TOC cuando corresponda.
3. Revisar que cada figura aparece en la sección y página/diapositiva previstas y que el original PNG correspondiente existe.
4. Renderizar todos los DOCX y PPTX y revisar visualmente cada página/diapositiva, incluyendo portada, márgenes, TOC, imágenes y pies. Los validadores de estructura no sustituyen este paso.
5. Repetir la comprobación de privacidad y hechos sobre los documentos renderizados, no sólo sobre los archivos de imagen.
6. Marcar cada celda de la matriz como lista únicamente tras la revisión visual; registrar las capturas faltantes como pendientes, no como éxitos.

## Criterio final

El manual `examples/04.WS_SOAP_EUREKABANK_JAVA.docx` aporta un patrón de documentación ilustrada; la evidencia final debe ser nueva, capturada de cada implementación y consistente con el código y ejecución actuales. La secuencia `fuentes → borrador con marcadores → ejecución/captura → inserción → generación final → render y revisión` reduce retrabajo y evita screenshots falsas o cruzadas entre tecnologías.

## Notas relacionadas

- [Documentation Management and Deliverable Control Pipeline](./documentation-pipeline.md)
- [Technical Architecture Manual Template](./technical-manual-template.md)
- [Defense Presentation Slides Master Template](./presentation-template.md)
- [Standard Project Architecture and Deliverable Structure](../02-architecture/project-standard-structure.md)
- [Examples Inventory](../05-reference/examples-inventory.md)
- [Vault Index](../index.md)
