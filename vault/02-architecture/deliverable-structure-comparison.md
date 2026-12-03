---
title: Deliverable Structure and TI vs TG Comparison
type: specification
tags:
  - deliverable-structure
  - ti-vs-tg
  - espe
  - standards
  - eurekabank
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Academic Deliverable Structure
  - TI vs TG Comparison
---

# Deliverable Structure: TI (Individual) vs TG (Group) Comparison

## 1. Executive Summary
Yes, **the TG (Trabajos Grupales) follow the exact same formal deliverable structure as the TI (Talleres Individuales)** established by the department and grading rubric at Universidad de las Fuerzas Armadas ESPE.

The apparent difference observed in `examples/` is because the student archive (`TI1.1 SOAP_JAVA_BDD_GR01.rar`) was a **code-only distribution packaging**, whereas the sibling repository (`u1-arch`) represents the **complete, formal academic deliverable tree**.

---

## 2. Complete Academic Deliverable Standard

Every project deliverable (both `TI.1.X` and `TG.1.X`) requires the standard 5-part directory hierarchy:

```text
TG.1.X. PAO202651_EUREKABANK_BDDLOCAL_<STACK>_NRC36884_GR09/
├── 01. UML/
│   ├── 01. ERS/                 # Software Requirements Specification (IEEE 830 .docx)
│   ├── 02. ECUD/                # Detailed Use Case Specifications (.docx)
│   └── 03. DIAGRAMAS UML/       # PowerDesigner Models (.oom, .prj) and exported diagrams
├── 02. MER/                     # Entity-Relationship Models (PowerDesigner CDM/PDM, Erwin, PDF)
├── 03. BDD/                     # Database Scripts (Crea_BD.sql, Carga_Datos.sql, docker-compose.yml)
├── 04. CLICON/                  # Console Client Application (CLI)
├── 04. CLIESC/                  # Desktop GUI Client Application (Windows desktop / Swing)
├── 04. CLIMOV/                  # Mobile Client Application (Android / MAUI)
├── 04. CLIWEB/                  # Web Client Application (Blazor / JSP / HTML5)
├── 04. SERVIDOR/                # Web Service / API Backend Provider (SOAP / REST)
├── 05. DOCUMENTACION/           # Technical Report (.docx) and Defense Slides (.pptx)
└── <PROJECT_NAME>.sws           # Sybase PowerDesigner Workspace file
```

---

## 3. Comparison: TI (`u1-arch`) vs TG (`u1-arch-tg`)

| Component | TI.1 (Conversor de Unidades) | TG.1 (EurekaBank Banking Core) |
| :--- | :--- | :--- |
| **Domain Scope** | Physical unit conversion (Length, Mass, Temperature). | Banking transactions (Deposits, Withdrawals, Transfers, Statements, Auth). |
| **Database Paradigm** | **`SINBDD`** (In-memory, volatile tokens, no SQL). | **`CONBDD` / `BDDLOCAL`** (Relational MySQL database, tables, triggers, constraints). |
| **`01. UML/`** | Requirements and use cases for unit conversions. | Requirements, actor use cases, sequence diagrams for financial transactions. |
| **`02. MER/`** | Justification document explaining `SINBDD`. | **Active**: Conceptual Data Model (CDM), Physical Data Model (PDM), Erwin models. |
| **`03. BDD/`** | Justification document explaining `SINBDD`. | **Active**: `Crea_BD.sql`, `Carga_Datos.sql`, Docker container configs. |
| **`04. Clientes`** | 5 units per physical magnitude, 2 decimals (`%.2f`). | Multi-account management, currency selection (PEN/USD), transactional balance ledger. |
| **`04. SERVIDOR`** | JAX-WS / CoreWCF / Jersey / Web API. | JAX-WS / WCF / Jersey / Web API connected via JDBC / ADO.NET to MySQL. |
| **`05. DOCS`** | Technical manual (`.docx`) and slides (`.pptx`). | Complete technical architecture manual and presentation slides. |

---

## 4. Code Distribution vs Academic Packaging

To maintain clarity across the repository:

1. **`examples/` (Reference Code Archives)**:
   - Contains the decompressed software implementations from past cohorts (`01 SERVIDOR`, `02 CLI*`, `03 BDD`).
   - Serves as the functional source code reference.

2. **Root Workspace Deliverables (`TG.1.1` to `TG.1.4`)**:
   - Must strictly adopt the **complete formal ESPE rubric structure** (`01. UML` through `05. DOCUMENTACION`), mirroring the proven pattern from `u1-arch`.

---

## 5. Related Notes
- [Standard Project Architecture & Tiers](./project-standard-structure.md)
- [Project Metadata & Institutional Context](../01-governance/project-metadata.md)
- [Architecture & Implementation Plan](./architecture-plan.md)
- [Vault Index / MOC](../index.md)
