---
title: EurekaBank Multi-Tier Architecture & Implementation Plan
type: architectural-plan
tags:
  - eurekabank
  - architecture
  - multi-tier
  - roadmap
  - implementation
created: 2026-10-31
updated: 2026-11-04
aliases:
  - Implementation Plan
  - Architecture Roadmap
---

# EurekaBank Multi-Tier Architecture & Implementation Plan

## 1. Executive Summary
This document establishes the architectural blueprint and execution plan for building the four **EurekaBank** group projects (`TG.1.1` to `TG.1.4`) for **Grupo 09 (NRC 36884)**, leveraging the sanitized reference implementations from `examples/` while tailoring branding, configurations, database scripts, and multi-channel clients to the team's specifications.

---

## 2. Universal 6-Tier Architecture Blueprint

Every one of the 4 deliverables (`TG.1.1` to `TG.1.4`) will replicate the verified 6-tier structure:

```text
TG.1.X. PAO202651_EUREKABANK_BDDLOCAL_<STACK>_NRC36884_GR09/
├── 01. SERVIDOR/   # Web Service / REST API Backend Provider
├── 02. CLICON/     # Console Client Application (CLI)
├── 02. CLIESC/     # Desktop Application Client (GUI: Java Swing / WinForms / WPF)
├── 02. CLIMOV/     # Mobile Client Application (Android / MAUI)
├── 02. CLIWEB/     # Web Client Application (JSP / Blazor / HTML5)
└── 03. BDD/        # Database Scripts (DDL, DML, ER Diagrams, Docker Compose)
```

---

## 3. EurekaBank Core Business Capabilities

All 4 stacks will provide identical transactional capabilities over the EurekaBank domain:

| Capability | Operations | Domain Rules |
| :--- | :--- | :--- |
| **Authentication** | `login(username, password)` | Validates employee credentials against `Empleado` table; returns session context and employee ID. |
| **Deposit** | `depositar(cuenta, monto, codEmp)` | Updates account balance (`dec_cuensaldo`), logs entry in `Movimiento` table (`003` - Depósito), increments movement counter. |
| **Withdrawal** | `retirar(cuenta, monto, codEmp)` | Checks sufficient funds, debits balance, verifies withdrawal limits, logs movement (`004` - Retiro). |
| **Transfer** | `transferir(cuentaOrigen, cuentaDestino, monto, codEmp)` | Atomic transaction: debits origin account (`009`), credits destination account (`008`), rolls back on failure. |
| **Account Statement** | `consultarMovimientos(cuenta)` | Retrieves historical transactions, timestamps, movement types, and balances for a given account. |
| **Balance Inquiry** | `consultarSaldo(cuenta)` | Returns current available balance, currency type (`01` SOLES, `02` DOLARES), and account status (`ACTIVO`). |

---

## 4. Implementation Matrix Across Stacks

| Deliverable | Service Protocol | Server Platform | Data Access | Primary Clients |
| :--- | :--- | :--- | :--- | :--- |
| **TG.1.1 (SOAP Java)** | SOAP 1.1 / 1.2 (WSDL) | JAX-WS Metro on Apache Tomcat | JDBC (`ClienteDAO`, `CuentaDAO`, `MovimientoDAO`) | Swing GUI, CLI, Android, JSP |
| **TG.1.2 (SOAP .NET)** | SOAP 1.1 / BasicHttpBinding | WCF / CoreWCF | ADO.NET (`SqlConnection` / `MySqlConnection`) | WinForms, CLI, Android MAUI, Blazor |
| **TG.1.3 (REST Java)** | REST / JSON | Jakarta REST (JAX-RS) / Jersey | DAO Pattern with MySQL Connector | Swing GUI, CLI, Android, Web HTML/JS |
| **TG.1.4 (REST .NET)** | REST / JSON | ASP.NET Core Web API | Entity Framework Core / ADO.NET | WinForms, CLI, Android MAUI, Blazor |

---

## 5. Continuous Engineering Roadmap

Do not treat implementation as a one-way sequence of “finish all database work, then all servers, then all clients, then write documentation.” Establish a verified baseline for each TG, then build each capability as an end-to-end vertical slice. The source Markdown, tests, diagrams, manual notes, and evidence ledger advance with that slice.

1. **Baseline:** identify each variant's actual structure, stack, code, scripts, build/test/run commands, and required output names; agree the common business acceptance matrix while documenting protocol-specific contracts.
2. **Architecture and specification:** prepare ERS/ECUD criteria and the architecture/sequence/data diagrams needed for the next behavior. Mark unverified plans instead of stating them as implemented.
3. **Vertical development loop:** for one CU/requirement, write and observe a failing behavior test; implement the path through the actual data, service/endpoint and client layers; run targeted and regression tests; update affected Markdown and diagrams before closing the slice.
4. **Parity and evidence:** run the same business scenarios on each of SOAP Java, SOAP .NET, REST Java and REST .NET; verify each native contract and capture actual screens/results for the relevant deliverables.
5. **Final outputs:** generate all four Office documents for each variant from their canonical Markdown and approved masters; render and visually review every page/slide before marking the TG complete.

The reusable operating procedure, traceability fields and completion gates are in [`project-engineering-documentation-workflow.md`](./project-engineering-documentation-workflow.md). The detailed draft → screenshot → final-document path is in [`screenshot-evidence-workflow.md`](../03-deliverables/screenshot-evidence-workflow.md).

---

## 6. Related Notes
- [Integrated Project Engineering and Documentation Workflow](./project-engineering-documentation-workflow.md)
- [Documentation Management and Deliverable Control Pipeline](../03-deliverables/documentation-pipeline.md)
- [Screenshot Evidence and Documentation Workflow](../03-deliverables/screenshot-evidence-workflow.md)
- [Project Metadata & Team Context](../01-governance/project-metadata.md)
- [Vault Index / MOC](../index.md)
- [Examples Inventory](../05-reference/examples-inventory.md)
- [Git Commit Conventions](../01-governance/git-conventions.md)
