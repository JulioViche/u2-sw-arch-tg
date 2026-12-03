---
title: TG.1.2 SOAP .NET Multi-Tier Implementation Specification
type: project
deliverable: TG.1.2
protocol: SOAP 1.1 (BasicHttpBinding)
platform: C# 12 / .NET 8/10 LTS
database: MySQL 8.0 InnoDB (Local)
tags:
  - project
  - tg-1-2
  - soap
  - dotnet
  - eurekabank
  - wcf
created: 2026-10-31
updated: 2026-10-31
aliases:
  - TG.1.2 SOAP .NET
  - EurekaBank SOAP .NET Project
---

# TG.1.2 · EurekaBank SOAP .NET Multi-Tier Implementation (`CONBDD`)

Specification, architectural blueprint, and deliverable tracking for the **SOAP .NET** variant of the EurekaBank transactional banking system.

---

## 1. Technical Data Sheet

| Parameter | Specification |
| :--- | :--- |
| **Deliverable Code** | **TG.1.2** |
| **Target Project Folder** | `TG.1.2. PAO202651_EUREKABANK_BDDLOCAL_SOAP_DOTNET_NRC36884_GR09/` |
| **Institution** | Universidad de las Fuerzas Armadas ESPE |
| **Course** | Arquitectura de Software (NRC: **36884** \| Grupo: **GR09**) |
| **Authors** | **Julio Enrique Viche Castillo** · **Gabriel Omar Murillo Medina** |
| **Period** | PAO 2026-51 |
| **Service Protocol** | SOAP 1.1 (`BasicHttpBinding`, WCF Service Contract, DataContract) |
| **Backend Framework** | Windows Communication Foundation (WCF) / CoreWCF |
| **Hosting Platform** | Kestrel / IIS Express (Port `5000` / `7000`) |
| **Language & SDK** | C# 12 / .NET 8 or 10 LTS |
| **Data Access Layer** | ADO.NET (`MySqlCommand`, `MySqlDataReader`) via `MySqlConnector` |
| **Database Engine** | MySQL 8.0 InnoDB (`eurekabank` schema, Port `3306`) |
| **UML Workspace** | `EUREKABANK_SOAP_DOTNET_GR09.sws` |

---

## 2. Deliverable Directory Hierarchy

```text
TG.1.2. PAO202651_EUREKABANK_BDDLOCAL_SOAP_DOTNET_NRC36884_GR09/
├── 01. UML/
│   ├── 01. ERS/                 # ERS_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx
│   ├── 02. ECUD/                # ECUD_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx
│   └── 03. DIAGRAMAS UML/       # PowerDesigner Models (.oom) & exported diagrams
├── 02. MER/                     # EurekaBank.erwin, EurekaBank.pdf, Modelo.png
├── 03. BDD/                     # Crea_BD.sql, Carga_Datos.sql, docker-compose.yml
├── 04. CLICON/                  # C# Console CLI Client (CliUniversalConsole)
├── 04. CLIESC/                  # .NET MAUI / WinForms Desktop Client
├── 04. CLIMOV/                  # .NET MAUI Android Mobile Client
├── 04. CLIWEB/                  # Blazor Web Client
├── 04. SERVIDOR/                # WCF SOAP Service backend host
├── 05. DOCUMENTACION/           # EUREKABANK_SOAP_DOTNET_GR09.docx & .pptx
└── EUREKABANK_SOAP_DOTNET_GR09.sws # Sybase PowerDesigner Workspace
```

---

## 3. Server Architecture (`04. SERVIDOR`)

Namespace hierarchy under `EurekaBank`:

```text
EurekaBank_Soap_DotNet/
├── constants/           # CostosConstants.cs, EstadosConstants.cs, MensajesConstants.cs, TipoMovimientoConstants.cs
├── DAL/                 # ClienteDAO.cs, ConexionDB.cs, CuentaDAO.cs, EmpleadoDAO.cs, MovimientoDAO.cs
├── models/              # Cliente.cs, Cuenta.cs, Empleado.cs, Moneda.cs, Movimiento.cs, Sucursal.cs, TipoMovimiento.cs
├── models/DTOs/         # CuentaResumenDTO.cs, DepositoResultDTO.cs, EstadoCuentaDTO.cs, MovimientoDetalleDTO.cs, RespuestaDTO.cs, RetiroResultDTO.cs, TransaccionDTO.cs, TransferenciaDTO.cs, TransferenciaResultDTO.cs
├── services/            # AutenticacionService.cs, ReporteService.cs, TransaccionService.cs
├── validators/          # CuentaValidator.cs, EmpleadoValidator.cs, TransaccionValidator.cs
└── ws/                  # IServicioAutenticacion.cs, ServicioAutenticacion.svc.cs, IServicioTransaccion.cs, ServicioTransaccion.svc.cs, IServicioReporte.cs, ServicioReporte.svc.cs
```

### 3.1 Service Endpoints & WSDL URLs
* `http://localhost:5000/ws/ServicioAutenticacion.svc?singleWsdl`
* `http://localhost:5000/ws/ServicioTransaccion.svc?singleWsdl`
* `http://localhost:5000/ws/ServicioReporte.svc?singleWsdl`

---

## 4. Multi-Channel Clients (`04. CLI*`)

1. **Console (`04. CLICON`)**: C# CLI application using WCF ServiceReference proxies with ANSI color output.
2. **Desktop (`04. CLIESC`)**: Windows desktop GUI client consuming WCF basicHttp endpoints.
3. **Mobile (`04. CLIMOV`)**: .NET MAUI Android mobile app with responsive financial dashboard.
4. **Web (`04. CLIWEB`)**: Blazor Web application consuming SOAP endpoints.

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
3. **Verify Service in Browser**:
   Open `http://localhost:5000/ws/ServicioTransaccion.svc`.

---

## 6. Related Documentation
- [SRS Master Template (IEEE-830)](../03-deliverables/srs-template.md)
- [SRS Technical Variations Matrix](../03-deliverables/srs-variations.md)
- [Detailed Use Case Specification (ECUD) Master Template](../03-deliverables/ecud-template.md)
- [Technical Architecture Manual Template](../03-deliverables/technical-manual-template.md)
- [Vault Index / MOC](../index.md)
