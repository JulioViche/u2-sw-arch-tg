# Flujo genérico de generación automática de documentación para .NET REST

## Propósito y alcance

Esta guía define un proceso reutilizable para proyectos cuya arquitectura objetivo es una API REST implementada en .NET/C#. No depende de un dominio, universidad, grupo, base de datos, estructura de carpetas ni formato de nombres específico. El perfil de cada proyecto debe aportar esos valores.

El alcance documental es de cuatro entregables:

1. ERS/SRS (Especificación de Requisitos de Software).
2. ECUD (Especificación de Casos de Uso Detallados; adaptar el nombre si la organización usa otro).
3. Manual técnico en DOCX.
4. Presentación técnica en PPTX.

No es una guía para SOAP ni Java. No presupone que todos los proyectos tengan UI, base de datos, autenticación, un framework de persistencia o una herramienta de documentación API concreta.

## Principios

- El repositorio, las pruebas ejecutadas, el contrato HTTP real y las decisiones confirmadas del proyecto son la fuente de hechos. La IA puede resumirlos y proponer texto, pero una persona o validación automatizada debe confirmar cualquier afirmación.
- Mantener cuatro fuentes Markdown canónicas, una por entregable. Los archivos Office son salidas generadas desde esas fuentes y sus templates asignados.
- Actualizar la documentación en el mismo ciclo que cambia el requisito, contrato, componente o procedimiento; no esperar al cierre del desarrollo.
- Separar contenido del diseño visual: el template aprobado controla portada, estilos, secciones, encabezados, pies, márgenes y layouts.
- Mantener borradores y salidas finales separados. Una salida con marcadores pendientes nunca es una entrega final.
- Capturas y resultados deben venir del sistema ejecutado. No generar pantallas ficticias, respuestas HTTP inventadas ni datos sintéticos que aparenten ser resultados reales.

## Perfil de entrada por proyecto

Crear un perfil parametrizable (YAML/JSON u otro formato legible por máquina) antes de generar. No incorporar al generador valores específicos de un proyecto como constantes.

```yaml
project:
  id: <project-id>
  name: <official-project-name>
  version: <release-or-iteration>
  domain: <business-domain>
  repository: <repository-root>
  source_revision: <verified-commit-or-version>
architecture:
  style: REST
  language: C#
  target_framework: <read-from-project-files>
  hosting: <verified-hosting-model>
  api_description: <OpenAPI-file-or-live-contract-if-present>
  persistence: <verified-database-or-none>
  authentication: <verified-scheme-or-none>
documentation:
  ers_source: <path>
  ecud_source: <path>
  manual_source: <path>
  presentation_source: <path>
  ers_template: <path>
  ecud_template: <path>
  manual_template: <path>
  presentation_template: <path>
  output_names: <exact-required-names>
  evidence_directory: <project-specific-path>
```

Version, framework, hosting, persistence, authentication, endpoints and filenames must be discovered from the current solution, its deployment configuration, its tests and the project's delivery rules. Do not infer a .NET version from a tutorial or use a template value as proof.

## Evidence sources for a .NET REST implementation

Inspect only relevant, non-secret project files. Build the technical description from sources that exist in the target solution, such as:

- Solution and project files (`.sln`, `.slnx`, `.csproj`), `global.json`, package references and build/test configuration.
- Application entry point and service registration, such as `Program.cs` and relevant extension methods.
- Controllers or minimal-API route mappings, HTTP verbs, route templates, filters, middleware and response types.
- Request/response DTOs, validation, domain/service classes and persistence code (repository, EF Core, ADO.NET, or the actual alternative).
- OpenAPI/Swagger artifacts if configured, API versioning and authentication/authorization policies if present.
- Unit, integration and contract tests; test fixtures and sanitized seed data.
- Deployment/run instructions, container/CI configuration, health checks and logging configuration where present.

Do not print or ingest secret values from `.env`, user secrets, production configuration, private certificates or credentials. If configuration must be described, report the variable name and purpose, never its secret value. Do not call a controller, repository or authentication feature “implemented” until the code or a test proves it.

## Traceability record

Maintain one traceability table or machine-readable manifest, scoped to the project:

| ID | Requirement/use case | .NET component or route | Test/evidence | Source document section | Status |
|---|---|---|---|---|---|
| REQ-<id> / UC-<id> | <verified behavior> | <controller/route/service> | <test ID or capture ID> | <ERS/ECUD/manual/slide> | planned / implemented / verified |

A row marked `verified` must link to an executed test or observed behavior. A planned route, screenshot placeholder or draft paragraph does not count as verification.

## Continuous lifecycle: code and documents together

### 1. Discover and establish a baseline

- Confirm project identity, source revision, actual folder layout, output names and templates.
- Run the existing build and tests before editing; record the commands and baseline results.
- Inspect the REST contract from route mappings/OpenAPI and compare it with the implementation and tests.
- Record unresolved questions explicitly instead of filling them with assumptions.

### 2. Define requirements and use cases

- Draft the ERS Markdown with scope, users/actors, external interfaces, functional and quality requirements, constraints and measurable acceptance criteria.
- Draft ECUD Markdown for the use cases needed by the first implementation slice: trigger, preconditions, main flow, alternate/error flows, postconditions and associated requirement IDs.
- Separate business behavior from REST details. Record HTTP method, route, request/response schema and status behavior only when confirmed by the API contract or explicitly marked as a proposal.
- Create the traceability record before implementation so tests and documentation have stable IDs.

### 3. Describe the architecture as it is verified

For an ASP.NET Core REST API, inspect and document only the actual components, which may include:

- HTTP boundary: controllers or minimal endpoints, routing, model binding and serialization.
- Cross-cutting behavior: middleware, exception handling, validation, authentication/authorization, CORS, logging and health checks where present.
- Application/domain logic: services, handlers, validators and domain models as actually structured.
- Data access: repository/DAO, EF Core, ADO.NET or another observed mechanism; include database/migrations only if the project has them.
- Deployment boundary: host, environment configuration, external services and clients where verified.

Generate/update the component, sequence, deployment or data diagrams from the same implementation evidence. Do not force an assumed layered architecture onto a minimal API or a different design.

### 4. Implement vertical slices with tests

For each requirement/use case, take one end-to-end behavior through the layers that exist:

1. Write a behavior or contract test and run it to confirm the expected failure.
2. Implement the smallest change that satisfies the acceptance criterion.
3. Verify the HTTP method, route, input validation, response schema and status code with an integration/contract test where possible.
4. Verify data changes and transactional behavior if persistence is part of the project.
5. Run the focused test and then the relevant regression suite; build the solution.
6. Refactor only while tests stay green.
7. Update the traceability record, ERS/ECUD if behavior changed, architecture diagrams if structure changed, and the manual if setup or operation changed.

Do not create all tests in one batch and implement them much later. Complete a small test → implementation → documentation loop, then proceed to the next slice.

### 5. Maintain the four sources while implementation progresses

| Source | Update rhythm |
|---|---|
| ERS Markdown | Baseline requirements first; update when scope, external interfaces or acceptance criteria change. |
| ECUD Markdown | Define flows before each slice; revise with verified alternate/error paths and observed behavior. |
| Technical manual Markdown | Add architecture, build/run/deploy, configuration, API exploration and troubleshooting as those steps are exercised. Keep commands reproducible and redact secrets. |
| Presentation Markdown | Create the story/slide outline early; fill architecture, endpoints, screenshots, test results and conclusions after verification. |

Use project-controlled templates and their layouts. Do not make Markdown source text depend on hidden facts inside a prior DOCX/PPTX. Where there is no automatic template renderer, implement or select a deterministic generator before bulk production and test it on one deliverable first.

### 6. Prepare drafts and real evidence

- Generate temporary DOCX/PPTX drafts from the canonical sources and approved templates, with explicit markers such as `[SCREENSHOT PENDING: CAP-<id> — <scenario>]` beside intended figures.
- Keep draft outputs outside final delivery paths and do not alter the approved cover or slide master to make room for placeholders.
- Capture only after the relevant .NET API/client is running. Useful evidence may include a real API test client showing sanitized request/response, the actual OpenAPI UI if the project has one, a test report, logs, or an actual client UI if one exists.
- Assign each evidence asset a stable ID, scenario, expected/observed result, caption, source revision and destination documents. Preserve the original screenshot and sanitize test data before capture.
- AI may drive an enabled UI automation tool and inspect an image for legibility or consistency; it must not synthesize or redraw the result. If no live execution or capture mechanism is available, leave the item pending.
- Insert relevant images in ERS/ECUD only where they support the specification; use the manual for detailed procedure and the presentation for a small, legible selection. Do not duplicate an entire image gallery in all four files.

### 7. Generate final DOCX and PPTX deterministically

After the source Markdown is finalized for a release:

1. Validate required fields, project profile values, traceability IDs, image references and output filenames.
2. Fail the build on unresolved tokens, TODOs, screenshot markers, broken local images or missing required sections.
3. Generate ERS and ECUD DOCX using their assigned templates; preserve cover artwork, section boundaries, headers/footers, margins, field-based TOC and required styles.
4. Generate the technical manual DOCX with its assigned template and a clickable/refreshable TOC if required.
5. Generate the PPTX using its assigned master, preserving slide dimensions, cover/master styling, layouts, theme and readable text.
6. Keep each output tied to the source revision/profile/template version used to create it. Do not copy project metadata or screenshots from a previous project run.

The generation tool may be implemented with an approved Word/PowerPoint automation library or an existing office-document toolchain. Pin its versions and make the process repeatable; do not assume a particular library is installed. Human/AI narrative drafting and binary-file generation are separate steps, so a failed renderer cannot silently become an alleged successful output.

### 8. Validate, render and release

For each of the four artifacts:

- Check exact required output name, project metadata, architecture facts and source revision.
- Check required sections, requirements/use-case IDs, tables, citations/references if required, links and embedded-image counts.
- Confirm no placeholder, unverified result, unsupported endpoint, secret, broken image or unresolved field remains.
- Validate DOCX/PPTX package integrity and read the generated text/outline back.
- Render every DOCX page and PPTX slide to a reviewable format and visually inspect cover, pagination, TOC, figures, captions, margins, slide contrast and clipping.
- Compare the rendered documents with the canonical Markdown and traceability record; fix at the source and regenerate rather than editing binary outputs as the source of truth.

The release is complete only when all four documents are generated, render successfully, pass content/structure checks and have a recorded visual review. Report missing tests, screenshots or environment access as blockers, not as completed work.

## Generic folder and naming strategy

The project profile and delivery policy define the real paths and names. A neutral starting layout is:

```text
<project-root>/
├── src/                         # Actual .NET solution layout; preserve project conventions
├── tests/                       # Unit, integration and contract tests
├── docs/
│   ├── sources/
│   │   ├── <project>-ers.md
│   │   ├── <project>-ecud.md
│   │   ├── <project>-technical-manual.md
│   │   └── <project>-presentation.md
│   ├── assets/screenshots/      # Stable, project-scoped evidence IDs
│   ├── templates/               # Only if the project owns its approved masters
│   └── generated/               # Temporary/final outputs according to release policy
└── documentation-profile.yaml  # Project-specific values; no secrets
```

This is illustrative only. If a course, organization or repository prescribes another tree, retain that tree and map the profile to it. Generic name stems such as `<project>-ers.docx`, `<project>-ecud.docx`, `<project>-technical-manual.docx` and `<project>-presentation.pptx` are examples, not mandatory output names.

## Automation acceptance checklist

- [ ] The profile contains no domain-specific constants in the generator.
- [ ] The REST architecture description matches the current .NET solution and its contract.
- [ ] Each requirement/case maps to implementation evidence, tests and document sections.
- [ ] ERS, ECUD, manual and presentation sources are canonical Markdown.
- [ ] Draft placeholders are separate from official output paths.
- [ ] Screenshots/results come from the running target revision and contain no secrets or real personal data.
- [ ] All four Office files are generated from the correct masters and exact project-specific names.
- [ ] No pending markers or unsupported claims remain.
- [ ] Every DOCX page and PPTX slide was rendered and visually reviewed.
- [ ] The build records versions of the generator, templates and project revision.
