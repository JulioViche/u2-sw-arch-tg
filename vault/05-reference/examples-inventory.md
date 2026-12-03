---
title: EurekaBank Examples Inventory and Classification
type: inventory
tags:
  - eurekabank
  - examples
  - soap
  - restful
  - dotnet
  - java
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Examples Inventory
  - Reference Projects
---

# EurekaBank Examples Inventory and Classification

## 1. Inventory Summary

The `examples/` directory contains verified reference implementations for the EurekaBank SOA / Service-Oriented Architecture coursework.

All primary reference solutions originate from **Group 01 (GR01)**, period `PAO202551` (NRC 26754):

| Category | Local Workspace Path | Origin Archive | Drive File ID | Evaluated Score |
| :--- | :--- | :--- | :--- | :--- |
| **SOAP Java** | [`examples/soap-java`](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/soap-java) | `TI1.1 SOAP_JAVA_BDD_GR01.rar` | `1kakURA2VyGJgnoDxjkrOPR5d2FWqPDge` | Baseline reference |
| **SOAP .NET** | [`examples/soap-dotnet`](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/soap-dotnet) | `TI1.2 SOAP_DOTNET_BDD_GR01.rar` | `1ZKRdxktfDG25SZXpJBuNVvmX40PsKWCx` | Baseline reference |
| **RESTful Java** | [`examples/restful-java`](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/restful-java) | `TI1.3 RESTFULL_JAVA_BDD_GR01.rar` | `1xXyl8ovUZoxZdtphIs4HWbMdswTeTdsu` | **20.0 / 20.0** |
| **RESTful .NET** | [`examples/restful-dotnet`](file:///c:/Users/Usuario01/Documents/JULIO%20VICHE/u1-arch-tg/examples/restful-dotnet) | `TI1.4 RESTFULL_DOTNET_BDD_GR01.rar` | `1ueBGo8ml3KTRbX0461L8e6hnB732uxhv` | Baseline reference |

---

## 2. Universal Architectural Pattern

Each project strictly follows a standardized 6-tier distribution:

```text
├── 01 SERVIDOR  # Backend Service (SOAP WSDL / RESTful JSON Controller)
├── 02 CLICON    # Console Client Application
├── 02 CLIESC    # Desktop GUI Client (WPF / WinForms / Java Swing)
├── 02 CLIMOV    # Mobile Client Application (Android / MAUI)
├── 02 CLIWEB    # Web Client Application (JSP / ASP.NET / Blazor)
└── 03 BDD       # Database Initialization Scripts (DDL + DML)
```

---

## 3. Technology Stack Breakdown

### 3.1 Category 1: SOAP Java (JAX-WS)
* **Local Folder**: `examples/soap-java/TI1.1 SOAP_JAVA_BDD_GR01/`
* **Parent Drive Folder ID**: `1P-2P3tHUFqvTve2DhupjHrhPgNbelwzj`
* **Direct Drive File Link**: [TI1.1 SOAP_JAVA_BDD_GR01.rar](https://drive.google.com/file/d/1kakURA2VyGJgnoDxjkrOPR5d2FWqPDge/view?usp=sharing)
* **Direct Download URL**: `https://drive.usercontent.google.com/download?id=1kakURA2VyGJgnoDxjkrOPR5d2FWqPDge&export=download&authuser=0&confirm=t`
* **Technical Characteristics**:
  - Service Layer: Java EE / Jakarta SOAP Web Service (`@WebService`, `@WebMethod`).
  - Data Access: DAO pattern (`ClienteDAO`, `CuentaDAO`, `MovimientoDAO`, `EmpleadoDAO`).
  - Persistence: JDBC connector to MySQL (`ec.edu.monster.db.ConexionDB`).

### 3.2 Category 2: SOAP .NET (WCF / ASMX)
* **Local Folder**: `examples/soap-dotnet/TI1.2 SOAP_DOTNET_BDD_GR01/`
* **Parent Drive Folder ID**: `17L3Or4UNezIjoz5-qBDFKTMrcvU05JII`
* **Direct Drive File Link**: [TI1.2 SOAP_DOTNET_BDD_GR01.rar](https://drive.google.com/file/d/1ZKRdxktfDG25SZXpJBuNVvmX40PsKWCx/view?usp=sharing)
* **Direct Download URL**: `https://drive.usercontent.google.com/download?id=1ZKRdxktfDG25SZXpJBuNVvmX40PsKWCx&export=download&authuser=0&confirm=t`
* **Technical Characteristics**:
  - Service Layer: Windows Communication Foundation (WCF) Service Contracts (`[ServiceContract]`, `[OperationContract]`).
  - Data Access: ADO.NET and direct SQL connection brokers.
  - Endpoints: BasicHttpBinding with SOAP 1.1 / WS-Security support.

### 3.3 Category 3: RESTful Java (JAX-RS / Jersey)
* **Local Folder**: `examples/restful-java/TI1.3 RESTFULL_JAVA_BDD_GR01/`
* **Parent Drive Folder ID**: `1cTa9Ve2A9tqmoENXY4umABhMMNi7Fuky`
* **Direct Drive File Link**: [TI1.3 RESTFULL_JAVA_BDD_GR01.rar](https://drive.google.com/file/d/1xXyl8ovUZoxZdtphIs4HWbMdswTeTdsu/view?usp=sharing)
* **Direct Download URL**: `https://drive.usercontent.google.com/download?id=1xXyl8ovUZoxZdtphIs4HWbMdswTeTdsu&export=download&authuser=0&confirm=t`
* **Evaluation Score**: **20.0 / 20.0**
* **Technical Characteristics**:
  - Service Layer: RESTful endpoints producing and consuming `application/json` (`@Path`, `@GET`, `@POST`).
  - Models & DTOs: Serializable transaction models (`DepositoResultDTO`, `EstadoCuentaDTO`).
  - Error Handling: Standard HTTP response codes (200, 400, 404, 500).

### 3.4 Category 4: RESTful .NET (ASP.NET Web API)
* **Local Folder**: `examples/restful-dotnet/TI1.4 RESTFULL_DOTNET_BDD_GR01/`
* **Parent Drive Folder ID**: `1QXcTeJRFCDTON04_DPb2UqUGr7MJh2O1`
* **Direct Drive File Link**: [TI1.4 RESTFULL_DOTNET_BDD_GR01.rar](https://drive.google.com/file/d/1ueBGo8ml3KTRbX0461L8e6hnB732uxhv/view?usp=sharing)
* **Direct Download URL**: `https://drive.usercontent.google.com/download?id=1ueBGo8ml3KTRbX0461L8e6hnB732uxhv&export=download&authuser=0&confirm=t`
* **Technical Characteristics**:
  - Service Layer: ASP.NET Web API controllers (`ApiController` / Minimal APIs).
  - Client Consumptions: Asynchronous `HttpClient` handlers with `System.Text.Json` or `Newtonsoft.Json`.
  - Architecture: Multi-project solution (`.slnx` / `.csproj`) isolating Core, Web, and Client projects.

---

## 4. Alternative Secondary Reference: PAO202650 GR05
Projects from cohort `PAO202650` (NRC 30741) can be referenced for modern variants:
* SOAP Java: `16Ul0MrS6bd18Q46UKaOpPijjWgil3-ri`
* SOAP .NET: `1xnHDVnd9kpPpSX9eeSvuGYzvRdEpCxdS`
* RESTful Java: `14kTk_kmQLS9ThHb4wy-rhRcT3sIqFAXO`
* RESTful .NET: `1yh63EBnd058NzauZOj1atqOw8Q7XseCm`

---

## 5. Related Notes
- [Vault Index / MOC](../index.md)
- [Examples Acquisition](./examples-acquisition.md)
- [Git Versioning Strategy](../02-architecture/git-versioning-strategy.md)
- [Agent Context Guidelines](../01-governance/agent-context-rules.md)
