---
title: Standard Project Architecture and Deliverable Structure
type: specification
tags:
  - architecture
  - project-structure
  - eurekabank
  - standards
  - multi-tier
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Standard Project Structure
  - Tier Architecture Specification
---

# Standard Project Architecture and Deliverable Structure

## 1. Overview
This specification details the standardized architectural layout, package hierarchies, component tiers, and deliverable conventions for the four **EurekaBank** group projects (`TG.1.1` through `TG.1.4`) developed by **Grupo 09 (NRC 36884)**.

---

## 2. Deliverable Root Directory Structure

Each project is structured into an isolated deliverable folder named strictly according to the academic standard, mirroring the official structure from `u1-arch`:

```text
TG.1.X. PAO202651_EUREKABANK_BDDLOCAL_<STACK>_NRC36884_GR09/
├── 01. UML/              # Requirements (ERS), Detailed Use Cases (ECUD), and UML Diagrams
├── 02. MER/              # Entity-Relationship Data Models (PowerDesigner / Erwin / PDF)
├── 03. BDD/              # Database Initialization Scripts (DDL, DML, Docker Compose)
├── 04. CLICON/           # Console Client Application (CLI)
├── 04. CLIESC/           # Desktop GUI Client Application (Windows desktop / Swing)
├── 04. CLIMOV/           # Mobile Client Application (Android / MAUI)
├── 04. CLIWEB/           # Web Client Application (Blazor / JSP / HTML5)
├── 04. SERVIDOR/         # Web Service / API Backend Provider (SOAP / REST)
├── 05. DOCUMENTACION/    # Technical Report (.docx) and Defense Slides (.pptx)
└── <PROJECT_NAME>.sws    # Sybase PowerDesigner Workspace file
```

> [!NOTE]
> In the historical `examples/` reference code, past students only bundled the software subfolders (`01 SERVIDOR`, `02 CLI*`, `03 BDD`). For our own deliverables, we implement the complete official ESPE deliverable standard (`01. UML` to `05. DOCUMENTACION`), as documented in [Deliverable Structure Comparison](./deliverable-structure-comparison.md).

---

## 3. Server Architecture (`01 SERVIDOR`)

All four technology stacks share an identical **N-Tier layered architecture** ensuring seamless interchangeability:

```mermaid
graph TD
    Client["Clients (CLI / Desktop / Mobile / Web)"] --> Endpoints["Endpoint Layer (ws / controllers)"]
    Endpoints --> Validators["Validation Layer (validators)"]
    Endpoints --> Services["Business Logic Layer (services)"]
    Services --> DAL["Data Access Layer (dal / DAL)"]
    Services --> DTOs["Data Transfer Objects (dtos / DTOs)"]
    DAL --> DB["Database Connection (ConexionDB)"]
    DB --> MySQL[(EurekaBank MySQL DB)]
```

### 3.1 Layer Breakdown

| Layer | Java Package | .NET Namespace | Responsibilities |
| :--- | :--- | :--- | :--- |
| **Constants** | `ec.edu.monster.constants` | `EurekaBank.Constants` | Business codes (`TipoMovimientoConstants`), statuses (`EstadosConstants`), system messages (`MensajesConstants`), operational fees (`CostosConstants`). |
| **Models** | `ec.edu.monster.models` | `EurekaBank.Models` | Relational domain entities matching tables: `Cliente`, `Cuenta`, `Empleado`, `Moneda`, `Movimiento`, `Sucursal`, `TipoMovimiento`. |
| **DTOs** | `ec.edu.monster.models.dto` | `EurekaBank.Models.DTOs` | Network payloads: `CuentaResumenDTO`, `DepositoResultDTO`, `EstadoCuentaDTO`, `MovimientoDetalleDTO`, `RespuestaDTO`, `RetiroResultDTO`, `TransaccionDTO`, `TransferenciaDTO`, `TransferenciaResultDTO`. |
| **DAL** | `ec.edu.monster.dal` | `EurekaBank.DAL` | CRUD and transaction execution: `ClienteDAO`, `CuentaDAO`, `EmpleadoDAO`, `MovimientoDAO`. |
| **DB** | `ec.edu.monster.db` | `EurekaBank.DAL.ConexionDB` | Connection pool, JDBC / ADO.NET connection strings, and statement handling. |
| **Validators** | `ec.edu.monster.validators` | `EurekaBank.Validators` | Business rule assertions: `CuentaValidator`, `EmpleadoValidator`, `TransaccionValidator`. |
| **Services** | `ec.edu.monster.services` | `EurekaBank.Services` | Transaction management: `AutenticacionService`, `ReporteService`, `TransaccionService`. |
| **Endpoints** | `ec.edu.monster.ws` or `controllers` | `EurekaBank.ws` or `Controllers` | Protocol exposure (WSDL `@WebService` or JSON `@Path` / `ApiController`). |

---

## 4. Multi-Channel Client Architecture (`02 CLI*`)

### 4.1 Console Client (`02 CLICON`)
* **Project**: `CliUniversalConsole`
* **Technology**: .NET 10 / C# CLI application.
* **Features**:
  - Interactive ASCII console menu with colored status output.
  - Configuration via `ServiceConfig.cs` pointing to either SOAP or REST endpoints.
  - Interactive flows: Employee login, account balance inquiry, deposit execution, withdrawal execution, transfers, and transaction history.

### 4.2 Desktop, Mobile, and Web Clients (`02 CLIESC`, `02 CLIMOV`, `02 CLIWEB`)
* **Framework**: **.NET MAUI Blazor Hybrid (`net10.0` / Razor SDK)**.
* **Structure**:
  - `EurekaBank.Shared`: Reusable Razor components, UI state management, and API client proxies (`Pages/Login.razor`, `Pages/Transacciones.razor`, `Pages/Reportes.razor`).
  - `02 CLIESC`: Configured for Windows desktop execution (`net10.0-windows10.0.19041.0`).
  - `02 CLIMOV`: Configured for Android mobile execution (`net10.0-android`).
  - `02 CLIWEB`: Configured for Web deployment (`Blazor Web`).

---

## 5. Database Layer (`03 BDD`)

The database tier is completely standardized and shared across all four implementations:

| File | Purpose |
| :--- | :--- |
| **`Crea_BD.sql`** | Complete DDL script creating `eurekabank` schema, 10 primary tables, foreign keys, triggers, and indices. |
| **`Carga_Datos.sql`** | Complete DML seed script inserting test branches, currencies (Soles/Dólares), employees, clients, accounts, and historical movements. |
| **`docker-compose.yml`** | Automated container deployment: spins up MySQL 8.0 on port 3306 with initialized volume and pre-loaded EurekaBank schema. |
| **`Modelo.png`** / **`EurekaBank.pdf`** | Entity-Relationship diagrams detailing relationships, primary keys, and cardinality. |

### 5.1 EurekaBank Core Tables
1. `moneda`: Currency definitions (`01` = SOLES, `02` = DOLARES).
2. `sucursal`: Bank branches and locations.
3. `empleado`: Bank employees with encrypted login credentials (`vch_emplusuario`, `vch_emplclave`).
4. `cliente`: Registered bank customers.
5. `cuenta`: Customer bank accounts (`chr_cuencodigo`, balance `dec_cuensaldo`, status `vch_cuenestado`).
6. `movimiento`: Transaction logs (`001` apertura, `003` depósito, `004` retiro, `008` transf-ingreso, `009` transf-egreso).
7. `tipomovimiento`: Catalog of movement types, actions, and ledger signs.
8. `costomovimiento`: Transaction costs and fee tables.
9. `interesmensual`: Monthly interest rates.
10. `parametros`: Global bank parameters (ITF rates, counter thresholds).

---

## 6. Comparison of the 4 Deliverable Stacks

| Deliverable | Server Technology | Endpoint Style | Client Protocol | Serialization |
| :--- | :--- | :--- | :--- | :--- |
| **TG.1.1 (SOAP Java)** | Java EE / Jakarta Metro | JAX-WS (`@WebService`) | SOAP 1.1 / 1.2 WSDL | XML (SOAP Envelope) |
| **TG.1.2 (SOAP .NET)** | WCF / CoreWCF | ServiceContract (`.svc`) | BasicHttpBinding | XML (DataContract) |
| **TG.1.3 (RESTful Java)** | Jakarta REST (JAX-RS) | Jersey Controllers (`@Path`) | HTTP GET/POST/PUT | JSON |
| **TG.1.4 (RESTful .NET)** | ASP.NET Core Web API | Controllers (`[ApiController]`) | HTTP GET/POST/PUT | JSON (`System.Text.Json`) |

---

## 7. Related Notes
- [Project Metadata & Team Context](../01-governance/project-metadata.md)
- [Architecture & Implementation Plan](./architecture-plan.md)
- [Examples Inventory](../05-reference/examples-inventory.md)
- [Git Commit Conventions](../01-governance/git-conventions.md)
