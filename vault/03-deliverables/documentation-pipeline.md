---
title: Documentation Management and Deliverable Control Pipeline
type: guideline
tags:
  - documentation
  - templates
  - automation
  - ers
  - ecud
  - office
created: 2026-10-31
updated: 2026-11-04
aliases:
  - Documentation Control Pipeline
  - Deliverables Automation Guide
---

# Documentation Management and Deliverable Control Pipeline

## 1. Overview and Philosophy
This document establishes the official documentation control standard for the four **EurekaBank** group projects (`TG.1.1` to `TG.1.4`) for **Grupo 09 (NRC 36884)**, adopting the proven documentation control and automation pipeline established in the sibling repository [**`u1-arch`**](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch).

The architecture uses a two-tier strategy:
1. **Markdown Knowledge Base (`vault/`)**: The persistent, version-controlled **Source of Truth** for AI agents and developers.
2. **Official Academic Office Deliverables (`.docx` / `.pptx`)**: The binary documents required by the university grading rubric, generated and validated via automated scripts.

---

## 2. Standard 16-Document Deliverable Matrix

Each of the four `TG.1.X` projects contains exactly four formal Office documents:

| Deliverable ID | Technology Stack | ERS Document (`01. UML/01. ERS/`) | ECUD Document (`01. UML/02. ECUD/`) | Technical Manual (`05. DOCS/`) | Presentation (`05. DOCS/`) |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **TG.1.1** | **SOAP Java** | `ERS_EUREKABANK_SOAP_JAVA_BDDLOCAL_GR09.docx` | `ECUD_EUREKABANK_SOAP_JAVA_BDDLOCAL_GR09.docx` | `EUREKABANK_SOAP_JAVA_GR09.docx` | `EUREKABANK_SOAP_JAVA_GR09.pptx` |
| **TG.1.2** | **SOAP .NET** | `ERS_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx` | `ECUD_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx` | `EUREKABANK_SOAP_DOTNET_GR09.docx` | `EUREKABANK_SOAP_DOTNET_GR09.pptx` |
| **TG.1.3** | **RESTful Java** | `ERS_EUREKABANK_RESTFUL_JAVA_BDDLOCAL_GR09.docx` | `ECUD_EUREKABANK_RESTFUL_JAVA_BDDLOCAL_GR09.docx` | `EUREKABANK_RESTFUL_JAVA_GR09.docx` | `EUREKABANK_RESTFUL_JAVA_GR09.pptx` |
| **TG.1.4** | **RESTful .NET** | `ERS_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx` | `ECUD_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx` | `EUREKABANK_RESTFUL_DOTNET_GR09.docx` | `EUREKABANK_RESTFUL_DOTNET_GR09.pptx` |

---

## 3. Template Sourcing and Adaptation Strategy

Templates are imported directly from the approved baseline in `u1-arch`:

```mermaid
flowchart LR
    Source["u1-arch Templates (TI.1)"] --> Adapt["Adaptation Engine: EurekaBank Domain"]
    Adapt --> TargetUML["01. UML/ (ERS & ECUD .docx)"]
    Adapt --> TargetMER["02. MER/ (Active Relational Models)"]
    Adapt --> TargetBDD["03. BDD/ (Active MySQL DDL/DML)"]
    Adapt --> TargetDocs["05. DOCUMENTACION/ (Manual & PPTX)"]
```

### 3.1 Domain Transformation Rules
* **Project Name**: Change *Conversor de Unidades* to **EurekaBank — Sistema Transaccional Bancario Multi-Canal**.
* **Database Paradigm**: Change `SINBDD` (in-memory) to **`CONBDD` / `BDDLOCAL`** (MySQL relational database).
* **Actors**: System Employee (Operador de Ventanilla / Cajero) and Bank Customer (Cliente Cuenta Habiente).
* **Use Cases**:
  - `CU-01`: Autenticación de Empleado Bancario (`vch_emplusuario` / `vch_emplclave`).
  - `CU-02`: Depósito en Cuenta Bancaria (`003` - Depósito).
  - `CU-03`: Retiro de Cuenta Bancaria (`004` - Retiro).
  - `CU-04`: Transferencia entre Cuentas Bancarias (`008` / `009`).
  - `CU-05`: Consulta de Saldo y Moneda (`01` SOLES / `02` DÓLARES).
  - `CU-06`: Consulta de Estado de Cuenta y Movimientos Históricos.

---

## 4. Automation & Quality Control Tooling (`scripts/`)

To guarantee strict compliance with the academic rubric, the repository utilizes automated Python scripts:

1. **`scripts/generate_technical_manuals.py`**:
   - Reads each `technical-manual-tg-1-*.md` in this folder and generates the corresponding `.updated.docx` in the project's `05. DOCUMENTACION/01. MANUAL TECNICO` folder.
   - Uses the first page of the corresponding project's ERS document as the institutional cover, replacing its topic with the manual title and its authors with the Development Team from [project metadata](../01-governance/project-metadata.md). The same authors are written to the Word document properties. Markdown tables become real Word tables and fenced code remains editable; empty code fences are rejected.
   - Also writes the REST Java working copy to `capturas/.work/`. Generation alone leaves the primary manuals untouched. The finalization step below can publish the reviewed versions to the primary filenames with backups. ERS documents are never modified.
   - Install dependencies with `python -m pip install -r scripts/requirements.txt`, then run `python scripts/generate_technical_manuals.py` from the repository root. Add `--project 3`, for example, to generate only TG.1.3.
   - This script generates technical manuals only; it does not generate ERS, ECUD, or presentations. Update the Markdown and rerun it to propagate text changes to Word.
   - Markdown image references in the form `![description](<relative/path.png>)` are embedded in Word while preserving their proportions. Captions stay with their images. The completed sources contain no empty figure placeholders.
   - `scripts/complete_technical_manuals.py` builds the four expanded Markdown sources from repository files and the verified capture inventory. It preserves a backup of the previous sources and manuals in `scratch/manual-completion-before`. Its figure manifest is `capturas/manual-completion/content-manifest.json`. Review source changes before regenerating Word.
   - `scripts/prepare_ide_capture_jobs.py` prepares temporary VS Code workspaces pointing to the original modules. The thirty actual IDE screenshots and their source-file hashes are recorded in `capturas/ide/manifest.json`; no screen is synthesized from text. Directory captures replace their earlier terminal-only equivalents. Shared component and endpoint screenshots appear once per manual and are referenced by the clients that use them. Keep runtime evidence separate from source and configuration screenshots.
   - After generation, run `pwsh -NoProfile -File scripts/finalize_technical_manuals.ps1 -RenderDirectory scratch/manual-completion-review` on Windows with Microsoft Word installed. This replaces the TOC marker with an actual Word table of contents, updates pagination, and exports internal QA PDFs. Render those PDFs to PNG with Poppler and inspect them. Add `-Publish` only to publish the reviewed manuals to the primary filenames; existing primary files are backed up under `scratch/manual-publication-backup`.
   - `scripts/verify_completed_manuals.py` verifies the embedded figure hashes, absence of linked external images and foreign example client interfaces, fifteen chapters, author metadata, tables, table of contents, QA pagination, and synchronization with primary files. It records results in `capturas/manual-completion/deliverable-verification.json`.
   - `scripts/verify_manual_contracts.py` executes authenticated reads, invalid-session checks, a deliberately invalid same-account transfer, balance comparison, and logout against all four local services. Its results are saved to `capturas/manual-completion/contract-verification.json`. It does not execute positive money operations; the manuals distinguish observed results from acceptance procedures awaiting execution.
2. **`scripts/update_presentation_captures.py`**:
   - Generates `.updated.pptx` copies from the four original presentations. Slide 18 receives the project's console walkthrough; slides 26, 28, and 31 receive the project's desktop login; slides 34 and 36 receive the project's web login. It adds a dedicated mobile-interface slide before conclusions when that same project's `InterfazMovil.png` or `InterfazMovilInicioSesion.png` is available.
   - Configuration, folder, IDE, code, database, architecture, and UML images on existing slides remain unchanged. Existing slide text and layouts remain unchanged; the added mobile slide reuses the presentation's existing interface layout. Captures are never borrowed from another project or client. TG1.4 currently has no usable mobile capture: its MAUI app stops at launch because the Android theme does not satisfy the AppCompat requirement.
   - Web and mobile screenshots must come from their project's real running client. If a capture is unavailable, the pipeline does not substitute a screenshot of another client.
   - Run `python scripts/update_presentation_captures.py` from the repository root; use `--project 1` to process one project. Each run reads the original PPTX and the source PNG files, so existing updated copies are regenerated.
3. **`scripts/update_metadata.py`**:
   - Injects institutional metadata into all headers, footers, cover pages, and tables:
     - Authors: **Julio Enrique Viche Castillo** & **Gabriel Omar Murillo Medina**.
     - Institution: **Universidad de las Fuerzas Armadas ESPE**.
     - NRC: **36884** | Group: **GR09** | Term: **PAO 2026-51**.
4. **`scripts/validate_deliverables.py`**:
   - Audits all 4 variant trees to verify:
     - Existence of all required folders (`01. UML` to `05. DOCUMENTACION`).
     - Presence and non-zero size of all 16 Office files.
     - Integrity of author metadata within binary XML documents.

---

## 5. Related Notes
- [Deliverable Structure: TI vs TG Comparison](../02-architecture/deliverable-structure-comparison.md)
- [Standard Project Architecture & Tiers](../02-architecture/project-standard-structure.md)
- [Project Metadata & Institutional Context](../01-governance/project-metadata.md)
- [Vault Index / MOC](../index.md)
