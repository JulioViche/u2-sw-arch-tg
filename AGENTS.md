# AI Agent Guidelines & Workspace Instructions (`AGENTS.md`)

This file provides system-level instructions and behavioural constraints for AI coding agents operating within the `u2-sw-arch` repository.

---

## 1. Core Operating Constraints

**Unterm:** Run `iniciar-unterm.cmd` from any project when the Unterm server is needed and unavailable on this Windows machine. If the global launcher is absent, run `just unterm` from the repository root. Both start the server headlessly when needed and verify it responds. Use `unterm-cli` if the MCP tools are unavailable. List the existing panes and identify the intended session before sending input.

1. **Vault Rules & Obsidian Compatibility**:
   - The [`vault/`](./vault/index.md) directory is an **Obsidian-compatible knowledge base**.
   - **Only Markdown files (`.md`)** are allowed in `vault/`.
   - All files in `vault/` must be named in **English** using **kebab-case** (e.g., `examples-inventory.md`).
   - Every vault note must include a valid **YAML frontmatter** block (`title`, `type`, `tags`, `created`, `updated`, `aliases`).
   - Use standard dual-compatible markdown links (e.g. `[Label](../folder/target-note.md)`) so they resolve both in Obsidian Graph View and GitHub renderers.

2. **Commit Policy (Conventional Commits in English)**:
   - Commits must strictly follow **GitHub Conventional Commits** standard:
     ```text
     <type>(<scope>): <short description in imperative mood>
     ```
   - All commit messages must be written in **English**.
   - **Group commits by purpose**: Never create omnibus commits mixing unrelated work. Stage files atomically by intent (`chore(git)`, `docs(vault)`, `feat(examples)`, `docs(repo)`).
   - Refer to [`vault/git-conventions.md`](./vault/01-governance/git-conventions.md) for full specification.

3. **Codebase Hygiene & Build Artifacts**:
   - The [`examples/`](./examples/) folder contains sanitized reference implementations for EurekaBank across 4 technology stacks.
   - **Never commit compiled binaries or build folders** (`bin/`, `obj/`, `build/`, `target/`, `*.dll`, `*.class`, `*.jar`, `*.war`, `*.exe`, `*.zip`).
   - All compiled outputs are filtered via [`.gitignore`](./.gitignore).

4. **Deliverable Hygiene & Office Generation**:
   - **No Markdown or Screenshots inside Deliverable Folders**: Never place `.md` files (context, transcripts, agent instructions, READMEs, or Markdown document sources) or `Capturas/` screenshot folders inside any deliverable folder under `talleres/`. Only final Word (`.docx`) and PowerPoint (`.pptx`) documentation belong inside the deliverable folders (`01. UML/01. ERS/`, `01. UML/02. ECUD/`, `05. DOCUMENTACION/01. MANUAL TECNICO/`, `05. DOCUMENTACION/02. PRESENTACION/`). Store all `.md` sources in `workspace/fuentes-docs/` and all screenshots in `workspace/capturas/`.
   - Create four Office deliverables for each variant: ERS, ECUD, technical manual (`.docx`), and presentation (`.pptx`). Identify the SOAP/REST and Java/.NET variant before adapting content. Use verified project code, UML, database scripts, and run instructions; do not copy unsupported claims or figures from another variant.
   - Treat each deliverable's Markdown file in `workspace/fuentes-docs/<taller>/` as its canonical content source. The Office template in `workspace/templates/` controls layout only. If a source is missing, create it in `workspace/fuentes-docs/` from verified project evidence before generating; do not copy content from another variant's Office file.

     | Deliverable | Canonical source Markdown (outside deliverable) | Master template | Generated output (inside deliverable) |
     | --- | --- | --- | --- |
     | ERS | `workspace/fuentes-docs/<taller>/01. UML/01. ERS/<output-base-name>.md` | `workspace/templates/word/PLANTILLA_ERS.docx` | `01. UML/01. ERS/<output-base-name>.docx` |
     | ECUD | `workspace/fuentes-docs/<taller>/01. UML/02. ECUD/<output-base-name>.md` | `workspace/templates/word/PLANTILLA_ECUD.docx` | `01. UML/02. ECUD/<output-base-name>.docx` |
     | Technical manual DOCX | `workspace/fuentes-docs/<taller>/05. DOCUMENTACION/01. MANUAL TECNICO/<output-base-name>.md` | `workspace/templates/word/PLANTILLA_MANUAL_TECNICO.docx` | `05. DOCUMENTACION/01. MANUAL TECNICO/<output-base-name>.docx` |
     | Technical manual PPTX / presentation | `workspace/fuentes-docs/<taller>/05. DOCUMENTACION/02. PRESENTACION/<output-base-name>.md` | `workspace/templates/powerpoint/PLANTILLA_PRESENTACION.pptx` | `05. DOCUMENTACION/02. PRESENTACION/<output-base-name>.pptx` |

     Use [`srs-template.md`](./vault/03-deliverables/srs-template.md) and [`srs-variations.md`](./vault/03-deliverables/srs-variations.md) for ERS structure; [`ecud-template.md`](./vault/03-deliverables/ecud-template.md) for ECUD; [`technical-manual-template.md`](./vault/03-deliverables/technical-manual-template.md) for the manual; and [`presentation-template.md`](./vault/03-deliverables/presentation-template.md) for the slide sequence. `workspace/templates/README.md` records the master templates and established output names.

   - Generate in this order: confirm the variant and evidence; complete its four Markdown sources in Spanish; generate each Office output from its matching Markdown and master; insert each required diagram or screenshot beside its caption; save using the established output name; then review all four outputs together for consistent names, stack, authorship, and facts.
   - Keep database scripts and verification queries as editable, well-formatted code in the Markdown source and Word output. Never show SQL scripts as screenshots; database screenshots may show result output only, with commands and sensitive terminal details excluded.
   - The only document generator currently present is `TG.1.1. PAO202651_SOAP_JAVA_CONBDD_NRC36884_GR09/01. UML/01. ERS/generar_ers_desde_plantilla.ps1`. It builds only the TG.1.1 SOAP Java ERS from its local Markdown source and ERS template, using Pandoc and Microsoft Word automation. Do not treat it as a generator for ECUD, manuals, presentations, or other variants. No general `scripts/generate_docs.py` exists in this checkout; use the matching template for the other outputs.
   - For all three Word deliverables, follow the approved ERS cover format and preserve each master cover's artwork, text boxes, section breaks, headers, and footers. Use A4 with cover margins of 2.5 cm top/bottom and 3 cm left/right. Preserve body margins, orientation, and section layout from that deliverable's own master. For the PPTX, preserve the presentation template's cover slide and visual style. Never rebuild a cover as plain text.
   - Keep each Word table of contents clickable with Word TOC/hyperlink fields; refresh fields and pagination after edits. Render every DOCX and PPTX before delivery. Inspect every cover, page/slide, margin, figure, caption, and contents link. A folder-presence validator does not replace this visual review.

5. **Requirements Source for the Mashup Work**:
   - Before checking any Mashup feature or deliverable against its requirements, read [`vault/05-reference/mashup-workshop-guide.md`](./vault/05-reference/mashup-workshop-guide.md). It is the Markdown copy of the tutor's guide `U2/T_MASHUP_DOTNET_SQL/TALLER MASHUP EUREKABANK DOTNET_SQL.docx` and holds the functional requirements (RF), non-functional requirements, and design expected for TG.2.1–TG.2.4.
   - The copy has the full text without figures. When a figure matters, or the `.docx` may have changed, open the original `.docx`.

---

## 2. Repository Structure

```text
u2-sw-arch/
├── AGENTS.md                  # System prompt and operational constraints for AI agents
├── README.md                  # Project overview and entry point
├── .gitignore                 # Build artifact and binary exclusion rules
├── docker-compose.yml         # Local MySQL & SQL Server containers
├── entregas/                  # Submission link files (.txt)
├── talleres/                  # Clean deliverable folders (TG.2.1–TG.2.4; no .md or Capturas/)
├── workspace/                 # Non-deliverable working assets
│   ├── capturas/              # Organized screenshots by workshop
│   ├── docker/                # DB initialization scripts
│   ├── docs/                  # Operational workflow docs
│   ├── fuentes-docs/          # Canonical Markdown sources extracted from talleres/
│   ├── scripts/               # infra/, java/, tests/, docs/
│   └── templates/             # Master academic templates (.docx, .pptx, .sws)
├── vault/                     # Obsidian Knowledge Base (AI Context)
│   ├── index.md               # Map of Content (MOC) / Root entry hub
│   ├── 01-governance/         # Metadata, agent guidelines, git conventions
│   ├── 02-architecture/       # Architecture blueprints, layer standard, TI vs TG
│   ├── 03-deliverables/       # ERS, ECUD, Technical Manual, Presentation templates
│   ├── 04-projects/           # Detailed specs for TG.1.1 to TG.1.4
│   └── 05-reference/          # Examples inventory & acquisition provenance
└── examples/                  # Cleaned reference implementations (EurekaBank)
    ├── soap-java/             # JAX-WS / Java Metro / MySQL
    ├── soap-dotnet/           # WCF / ASP.NET / ADO.NET
    ├── restful-java/          # JAX-RS / Jersey / JSON (Grade: 20.0)
    └── restful-dotnet/        # ASP.NET Web API / HttpClient
```

---

## 3. Technology & Architecture Quick Reference

Every reference implementation in `examples/` features an identical 6-tier architecture:
* `01 SERVIDOR`: Web Service or REST API endpoint provider.
* `02 CLICON`: Console application client.
* `02 CLIESC`: Desktop application client (Java Swing / Windows Forms / WPF).
* `02 CLIMOV`: Mobile application client (Android / MAUI).
* `02 CLIWEB`: Web application client (JSP / ASP.NET MVC / Blazor).
* `03 BDD`: EurekaBank SQL database scripts (tables, constraints, stored procedures, test data).
