---
title: TG.1.4 RESTful .NET Multi-Tier Implementation Specification
type: project
deliverable: TG.1.4
protocol: RESTful HTTP (GET / POST)
platform: C# 12 / .NET 8/10 LTS
database: MySQL 8.0 InnoDB (Local)
tags:
  - project
  - tg-1-4
  - restful
  - dotnet
  - eurekabank
  - web-api
created: 2026-10-31
updated: 2026-10-31
aliases:
  - TG.1.4 RESTful .NET
  - EurekaBank RESTful .NET Project
---

# TG.1.4 · EurekaBank RESTful .NET Multi-Tier Implementation (`CONBDD`)

Specification, architectural blueprint, and deliverable tracking for the **RESTful .NET** variant of the EurekaBank transactional banking system.

---

## 1. Technical Data Sheet

| Parameter | Specification |
| :--- | :--- |
| **Deliverable Code** | **TG.1.4** |
| **Target Project Folder** | `TG.1.4. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_DOTNET_NRC36884_GR09/` |
| **Institution** | Universidad de las Fuerzas Armadas ESPE |
| **Course** | Arquitectura de Software (NRC: **36884** \| Grupo: **GR09**) |
| **Authors** | **Julio Enrique Viche Castillo** · **Gabriel Omar Murillo Medina** |
| **Period** | PAO 2026-51 |
| **Service Protocol** | RESTful HTTP (JSON payloads over HTTP/1.1 & HTTP/2) |
| **Backend Framework** | ASP.NET Core Web API (`[ApiController]`, Controllers) |
| **Hosting Platform** | Kestrel / IIS Express (Port `5000` / `7000`) |
| **Language & SDK** | C# 12 / .NET 8 or 10 LTS |
| **Data Access Layer** | ADO.NET (`MySqlCommand`, `MySqlDataReader`) via `MySqlConnector` |
| **Database Engine** | MySQL 8.0 InnoDB (`eurekabank` schema, Port `3306`) |
| **UML Workspace** | `EUREKABANK_RESTFUL_DOTNET_GR09.sws` |

---

## 2. Deliverable Directory Hierarchy

```text
TG.1.4. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_DOTNET_NRC36884_GR09/
├── 01. UML/
│   ├── 01. ERS/                 # ERS_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx
│   ├── 02. ECUD/                # ECUD_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx
│   └── 03. DIAGRAMAS UML/       # PowerDesigner Models (.oom) & exported diagrams
├── 02. MER/                     # EurekaBank.erwin, EurekaBank.pdf, Modelo.png
├── 03. BDD/                     # Crea_BD.sql, Carga_Datos.sql, docker-compose.yml
├── 04. CLICON/                  # C# Console CLI Client (CliUniversalConsole)
├── 04. CLIESC/                  # .NET MAUI / WinForms Desktop Client
├── 04. CLIMOV/                  # .NET MAUI Android Mobile Client
├── 04. CLIWEB/                  # Blazor Web Client
├── 04. SERVIDOR/                # ASP.NET Core Web API backend host
├── 05. DOCUMENTACION/           # EUREKABANK_RESTFUL_DOTNET_GR09.docx & .pptx
└── EUREKABANK_RESTFUL_DOTNET_GR09.sws # Sybase PowerDesigner Workspace
```

---

## 3. Server Architecture (`04. SERVIDOR`)

Namespace hierarchy under `EurekaBank`:

```text
EurekaBank_RestFull_DotNet/
├── constants/           # CostosConstants.cs, EstadosConstants.cs, MensajesConstants.cs, TipoMovimientoConstants.cs
├── Controllers/         # AutenticacionController.cs, ReporteController.cs, TransaccionController.cs ([ApiController])
├── DAL/                 # ClienteDAO.cs, ConexionDB.cs, CuentaDAO.cs, EmpleadoDAO.cs, MovimientoDAO.cs
├── models/              # Cliente.cs, Cuenta.cs, Empleado.cs, Moneda.cs, Movimiento.cs, Sucursal.cs, TipoMovimiento.cs
├── models/DTOs/         # CuentaResumenDTO.cs, DepositoResultDTO.cs, EstadoCuentaDTO.cs, MovimientoDetalleDTO.cs, RespuestaDTO.cs, RetiroResultDTO.cs, TransaccionDTO.cs, TransferenciaDTO.cs, TransferenciaResultDTO.cs
├── services/            # AutenticacionService.cs, ReporteService.cs, TransaccionService.cs
└── validators/          # CuentaValidator.cs, EmpleadoValidator.cs, TransaccionValidator.cs
```

### 3.1 REST API Routes & Endpoints
* `POST /api/autenticacion/login`: Authenticates employee credentials (`vch_emplusuario`, `vch_emplclave`).
* `POST /api/transaccion/deposito`: Credits account balance and records deposit movement (`003`).
* `POST /api/transaccion/retiro`: Debits account balance and records withdrawal movement (`004`).
* `POST /api/transaccion/transferencia`: Executes atomic two-account transfer (`008` & `009`).
* `GET  /api/reporte/saldo/{cuenta}`: Returns account balance and currency info.
* `GET  /api/reporte/movimientos/{cuenta}`: Returns chronological movement history.

---

## 4. Multi-Channel Clients (`04. CLI*`)

1. **Console (`04. CLICON`)**: C# CLI console application invoking REST endpoints via `HttpClient`.
2. **Desktop (`04. CLIESC`)**: Windows desktop GUI client consuming JSON REST endpoints.
3. **Mobile (`04. CLIMOV`)**: .NET MAUI Android mobile app with responsive financial dashboard.
4. **Web (`04. CLIWEB`)**: Blazor Web application with interactive Razor components.

---

## 5. Deployment Instructions

1. **Database Initialization**:
   ```bash
   cd "03. BDD"
   docker-compose up -d
   ```
2. **Backend Compilation & Execution**:
   ```bash
   cd "04. SERVIDOR"
   dotnet build
   dotnet run
   ```
3. **Verify API in Browser / Swagger**:
   Open `http://localhost:5000/swagger` or `http://localhost:5000/api/reporte/saldo/00100001`.

---

## 6. Related Documentation
- [SRS Master Template (IEEE-830)](../03-deliverables/srs-template.md)
- [SRS Technical Variations Matrix](../03-deliverables/srs-variations.md)
- [Detailed Use Case Specification (ECUD) Master Template](../03-deliverables/ecud-template.md)
- [Technical Architecture Manual Template](../03-deliverables/technical-manual-template.md)
- [Vault Index / MOC](../index.md)
