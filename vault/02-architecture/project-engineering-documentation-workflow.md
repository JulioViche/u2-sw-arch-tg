---
title: Integrated Project Engineering and Documentation Workflow
type: guideline
tags:
  - engineering-workflow
  - architecture
  - implementation
  - testing
  - documentation
  - eurekabank
created: 2026-11-04
updated: 2026-11-04
aliases:
  - Project Engineering Workflow
  - Continuous Coding and Documentation Process
---
# Flujo general de ingeniería y documentación continua

## Objetivo

Aplicar el mismo método repetible al construir cada uno de los cuatro proyectos EurekaBank: decidir y verificar la arquitectura, implementar funcionalidades completas con pruebas, y mantener requisitos, casos de uso, manual, presentación y evidencia sincronizados con el código. La documentación no se deja para el final ni se escribe copiando otra variante.

Este flujo complementa `AGENTS.md` y sus requisitos de carpetas, templates, nombres y render. Los masters de Office gobiernan el diseño. El manual `examples/04.WS_SOAP_EUREKABANK_JAVA.docx` es referencia de estructura narrativa y figuras, no fuente de verdad del código ni template maestro. La implementación, las pruebas, los scripts BDD y los comandos de ejecución del proyecto actual son la evidencia para afirmaciones técnicas.

## Alcance de variantes

| Proyecto | Arquitectura a implementar | Diferencias que deben conservarse                         |
| -------- | -------------------------- | --------------------------------------------------------- |
| TG.1.1   | SOAP Java                  | JAX-WS/Java y contrato WSDL/XML según código verificado |
| TG.1.2   | SOAP .NET                  | WCF/CoreWCF y contrato SOAP/XML según código verificado |
| TG.1.3   | REST Java                  | Jakarta REST/Jersey y HTTP/JSON según código verificado |
| TG.1.4   | REST .NET                  | ASP.NET Web API y HTTP/JSON según código verificado     |

Las cuatro variantes deben compartir reglas de negocio y escenarios de aceptación, pero son cuatro implementaciones separadas. No asumir que comparten endpoints, librerías, runtimes, pantallas, directorios o comportamiento sólo porque comparten EurekaBank.

## Reglas de trabajo

1. **Primero descubrir, luego afirmar.** Inspeccionar el proyecto y sus instrucciones, árbol, dependencias, scripts, pruebas y documentación existentes antes de codificar o generar archivos. El inventario de referencia ayuda a elegir patrones; el código local decide qué es real.
2. **Una unidad trazable por cambio.** Cada funcionalidad se enlaza con uno o más IDs de requisito/caso de uso, componentes de arquitectura, pruebas, capturas y apartados de documentos.
3. **Cortes verticales, no capas aisladas.** Implementar de extremo a extremo una capacidad pequeña antes de intentar completar todas las capas de todo el sistema.
4. **Pruebas antes de producción.** Para cambios funcionales, escribir una prueba de comportamiento, observar que falla por la razón esperada, implementar lo mínimo y comprobar que pasa; luego ejecutar regresión y refactorizar. No confundir una captura manual con prueba repetible.
5. **Docs en el mismo ciclo.** Una unidad de trabajo no está completa si cambió un requisito, contrato, flujo, capa, configuración o pantalla y los Markdown canónicos afectados siguen describiendo el estado anterior.
6. **Hechos en lugar de relleno.** Si el comportamiento aún no existe o no ha sido probado, dejarlo explícitamente pendiente; no convertir el template, un ejemplo anterior o una expectativa en afirmación de que funciona.

## Ciclo general de proyecto

### 0. Preparar y registrar la variante

Para cada TG, identificar la carpeta raíz exacta, protocolo, lenguaje, servidor, persistencia, clientes que realmente existen, templates, nombres oficiales de salida y comandos comprobados de restauración, compilación, pruebas, ejecución y parada. Revisar el estado Git antes de tocar archivos para conservar trabajo previo.

Mantener una ficha/registro por variante con, al menos: estado de carpetas, build y tests, IDs implementados, defectos/bloqueos, cuatro fuentes Markdown, capturas requeridas, cuatro salidas Office, renders y revisión final. No crear una carpeta o renombrar archivos a partir de una inferencia: respetar `AGENTS.md` y el árbol real.

### 1. Acordar requisitos y arquitectura comprobable

Definir el alcance funcional común y los criterios de aceptación observables. Registrar por caso de uso: actor, precondiciones, flujo principal, alternos/errores y postcondiciones. Separar reglas de negocio de transporte y UI.

Preparar/actualizar:

- ERS: alcance, interfaces, requisitos funcionales/no funcionales y criterios de aceptación.
- ECUD: detalle de los flujos que guiarán la implementación.
- Diagramas: componentes/capas, contratos y datos en el nivel que realmente se conoce.
- Registro de trazabilidad: requisito/CU → componente → prueba → evidencia → fuente Markdown/entregable.

La arquitectura describe componentes y responsabilidades existentes o acordados. Marcar decisiones no verificadas como pendientes, no presentar diagramas previstos como arquitectura ejecutada.

### 2. Establecer la base técnica de cada implementación

Validar cómo se construye y ejecuta la variante local; revisar su manifiesto de dependencias y su código vecino. Preparar el esquema/semillas de la BDD y conexiones reales. Crear o verificar el esqueleto según la estructura académica y técnica vigente, manteniendo servidor, consola, escritorio, móvil, web y BDD separados donde el proyecto los contenga.

No mezclar en un solo proyecto los adaptadores SOAP y REST, ni Java y .NET, salvo que el diseño real lo requiera. No afirmar que hay cuatro clientes en una variante hasta que existan y hayan sido inspeccionados.

### 3. Implementar una funcionalidad como corte vertical

Para cada ID de requisito o CU, repetir:

1. Seleccionar un escenario acotado y sus resultados esperados (éxito, rechazo y límites relevantes).
2. Escribir y ejecutar la prueba antes de implementar; observar el fallo esperado.
3. Completar la ruta necesaria por las capas reales: datos/DAO, lógica y validación, servicio o endpoint del protocolo, y cliente que consuma ese comportamiento.
4. Ejecutar pruebas unitarias/componentes y la integración necesaria; demostrar que la prueba específica pasa y que la suite existente no regresó.
5. Revisar que errores, transacciones monetarias y persistencia cumplen las reglas del caso; comprobar el cambio en BDD cuando corresponda.
6. Refactorizar sólo con pruebas verdes.
7. Actualizar en el mismo ciclo la ficha de trazabilidad, el código y los documentos afectados.

Para usar comportamiento común en las cuatro variantes, compartir vectores de prueba y resultados esperados (por ejemplo, mismo escenario de depósito y mismas reglas monetarias). Escribir pruebas de contrato específicas: SOAP valida WSDL/XML/operaciones; REST valida rutas, verbos, estados HTTP y JSON. No forzar que los contratos técnicos sean idénticos.

### 4. Mantener la documentación al ritmo del código

| Entregable fuente          | Cuándo mantenerlo actualizado                                                                                                              |
| -------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- |
| ERS (`.md`)              | Al acordar alcance y criterios; revisar si una decisión cambia requisitos o interfaces                                                     |
| ECUD (`.md`)             | Al diseñar cada CU antes de implementarlo y corregirlo tras descubrir/validar flujos reales                                                |
| Manual técnico (`.md`)  | Mientras se construyen capas, configuración, BDD, despliegue y clientes; cada comando debe ejecutarse para declararlo como válido         |
| Presentación (`.md`)    | Crear temprano su secuencia y mensajes clave; completar arquitectura, pantallas, resultados y conclusiones después de verificar el sistema |
| Diagramas UML/arquitectura | Actualizar en el mismo cambio cuando clases, capas, endpoints o secuencias difieran del diagrama                                            |
| Manifiesto de capturas     | Preparar IDs y espacios en el borrador; completar después con capturas reales de esa variante                                              |

Cada Markdown es la fuente canónica de su salida Office. Mantener un solo Markdown junto al output oficial con el mismo nombre base, según `AGENTS.md`; los borradores temporales y marcadores de capturas no son entregables finales. No escribir código completo en el manual por defecto: documentar estructura, responsabilidades, fragmentos necesarios y pasos reproducibles, adaptados a la rúbrica.

### 5. Integrar y verificar en cuatro variantes

Una vez implementados los escenarios, probar cada variante con su propia configuración y datos. Comparar resultados de negocio con la misma matriz de aceptación; probar fallos y límites además de la ruta feliz. Validar que cada cliente disponible consuma el endpoint correcto y que la BDD refleje las operaciones esperadas.

Registrar diferencias reales de protocolos y plataformas. Si un cliente/canal no existe o no corre, anotarlo como limitación pendiente; no producir capturas ni apartados que aparenten una implementación inexistente.

### 6. Preparar evidencias y entregables finales

Aplicar [`screenshot-evidence-workflow.md`](../03-deliverables/screenshot-evidence-workflow.md): capturar desde las aplicaciones ejecutadas, revisar con IA legibilidad/coherencia/privacidad, conservar originales, y reemplazar marcadores de borrador por referencias a las capturas reales en los Markdown canónicos.

Generar ERS, ECUD, manual DOCX y presentación PPTX con sus masters aprobados, preservando portadas, campos, secciones y estilo. Renderizar las 4 salidas de cada variante y revisar visualmente todas sus páginas/diapositivas, imágenes, pies, TOC, márgenes y datos. No considerar suficiente un chequeo de carpetas o un DOCX/PPTX que simplemente abre.

## Puertas de calidad

**Puerta de arquitectura:** alcance y stack identificados; requisitos/CU aceptados; decisiones y diagramas trazables; comandos de trabajo confirmados.

**Puerta por funcionalidad:** test observado fallando antes de codificar, implementación ejecutada y test verde, regresiones revisadas, BDD/contrato verificados y Markdown/diagramas afectados sincronizados.

**Puerta por variante:** servidor y clientes existentes ejecutados; pruebas de integración/aceptación registradas; hechos del manual actualizados; capturas reales sin datos sensibles; cuatro Markdown y cuatro documentos Office con nombres requeridos; renders revisados.

**Puerta final de las cuatro:** misma matriz de capacidades y resultados de negocio, contratos/protocolos diferenciados correctamente, sin marcadores ni hechos cruzados, nombres/autores consistentes, todas las salidas renderizadas y revisión visual completada.

## Notas relacionadas

- [EurekaBank Multi-Tier Architecture &amp; Implementation Plan](./architecture-plan.md)
- [Standard Project Architecture and Deliverable Structure](./project-standard-structure.md)
- [Documentation Management and Deliverable Control Pipeline](../03-deliverables/documentation-pipeline.md)
- [Screenshot Evidence and Documentation Workflow](../03-deliverables/screenshot-evidence-workflow.md)
- [SRS Master Template](../03-deliverables/srs-template.md)
- [ECUD Master Template](../03-deliverables/ecud-template.md)
- [Technical Manual Template](../03-deliverables/technical-manual-template.md)
- [Presentation Template](../03-deliverables/presentation-template.md)
