---
title: TG.1.1 SOAP Java Multi-Tier Implementation Specification
type: project
deliverable: TG.1.1
protocol: SOAP 1.1 / 1.2
platform: Java SE (JDK 17/21)
database: MySQL 8.0 InnoDB (Local)
tags:
  - project
  - tg-1-1
  - soap
  - java
  - eurekabank
  - jax-ws
created: 2026-10-31
updated: 2026-10-31
aliases:
  - TG.1.1 SOAP Java
  - EurekaBank SOAP Java Project
---

# TG.1.1 · EurekaBank SOAP Java Multi-Tier Implementation (`CONBDD`)

Specification, architectural blueprint, and deliverable tracking for the **SOAP Java** variant of the EurekaBank transactional banking system.

---

## 1. Technical Data Sheet

| Parameter | Specification |
| :--- | :--- |
| **Deliverable Code** | **TG.1.1** |
| **Target Project Folder** | `TG.1.1. PAO202651_EUREKABANK_BDDLOCAL_SOAP_JAVA_NRC36884_GR09/` |
| **Institution** | Universidad de las Fuerzas Armadas ESPE |
| **Course** | Arquitectura de Software (NRC: **36884** \| Grupo: **GR09**) |
| **Authors** | **Julio Enrique Viche Castillo** · **Gabriel Omar Murillo Medina** |
| **Period** | PAO 2026-51 |
| **Service Protocol** | SOAP 1.1 / 1.2 (WSDL Contract, XML SOAP Envelope) |
| **Backend Framework** | Jakarta XML Web Services (JAX-WS / Metro) |
| **Application Server** | Apache Tomcat 10.x / GlassFish (Port `8080`) |
| **Language & SDK** | Java SE (JDK 17 / 21 LTS) |
| **Data Access Layer** | JDBC (`java.sql.PreparedStatement`) via `mysql-connector-j` |
| **Database Engine** | MySQL 8.0 InnoDB (`eurekabank` schema, Port `3306`) |
| **UML Workspace** | `EUREKABANK_SOAP_JAVA_GR09.sws` |

---

## 2. Deliverable Directory Hierarchy

```text
TG.1.1. PAO202651_EUREKABANK_BDDLOCAL_SOAP_JAVA_NRC36884_GR09/
├── 01. UML/
│   ├── 01. ERS/                 # ERS_EUREKABANK_SOAP_JAVA_BDDLOCAL_GR09.docx
│   ├── 02. ECUD/                # ECUD_EUREKABANK_SOAP_JAVA_BDDLOCAL_GR09.docx
│   └── 03. DIAGRAMAS UML/       # PowerDesigner Models (.oom) & exported diagrams
├── 02. MER/                     # EurekaBank.erwin, EurekaBank.pdf, Modelo.png
├── 03. BDD/                     # Crea_BD.sql, Carga_Datos.sql, docker-compose.yml
├── 04. CLICON/                  # Java / C# CLI Console Client
├── 04. CLIESC/                  # Java Swing / MAUI Desktop Client
├── 04. CLIMOV/                  # Android Mobile Client (ksoap2-android)
├── 04. CLIWEB/                  # JSP / Blazor Web Portal
├── 04. SERVIDOR/                # JAX-WS Web Service backend
├── 05. DOCUMENTACION/           # EUREKABANK_SOAP_JAVA_GR09.docx & .pptx
└── EUREKABANK_SOAP_JAVA_GR09.sws # Sybase PowerDesigner Workspace
```

---

## 3. Server Architecture (`04. SERVIDOR`)

Package hierarchy under `ec.edu.monster`:

```text
src/
└── ec/edu/monster/
    ├── constants/       # CostosConstants, EstadosConstants, MensajesConstants, TipoMovimientoConstants
    ├── dal/             # ClienteDAO, CuentaDAO, EmpleadoDAO, MovimientoDAO
    ├── db/              # ConexionDB (JDBC connection pool manager)
    ├── models/          # Cliente, Cuenta, Empleado, Moneda, Movimiento, Sucursal, TipoMovimiento
    ├── models/dto/      # DepositoResultDTO, EstadoCuentaDTO, MovimientoDetalleDTO, RespuestaDTO, RetiroResultDTO, TransferenciaDTO, TransferenciaResultDTO
    ├── services/        # AutenticacionService, ReporteService, TransaccionService
    ├── validators/      # CuentaValidator, EmpleadoValidator, TransaccionValidator
    └── ws/              # ServicioAutenticacion, ServicioReporte, ServicioTransaccion (@WebService)
```

### 3.1 Service Endpoints & WSDL URLs
* `http://localhost:8080/EurekaBank_Soap_Java/ServicioAutenticacion?wsdl`
* `http://localhost:8080/EurekaBank_Soap_Java/ServicioTransaccion?wsdl`
* `http://localhost:8080/EurekaBank_Soap_Java/ServicioReporte?wsdl`

---

## 4. Multi-Channel Clients (`04. CLI*`)

1. **Console (`04. CLICON`)**: Interactive CLI menu consuming JAX-WS proxy ports.
2. **Desktop (`04. CLIESC`)**: Java Swing / Desktop application with employee login and banking tabs.
3. **Mobile (`04. CLIMOV`)**: Android application invoking SOAP operations using `ksoap2-android`.
4. **Web (`04. CLIWEB`)**: Web client using JSP / Servlets with JAX-WS client handlers.

---

## 5. Deployment Instructions

1. **Database Initialization**:
   ```bash
   cd "03. BDD"
   docker-compose up -d
   ```
2. **Backend Compilation & Deployment**:
   ```bash
   cd "04. SERVIDOR"
   ant deploy   # or mvn clean package
   ```
3. **Verify WSDL in Browser**:
   Open `http://localhost:8080/EurekaBank_Soap_Java/ServicioTransaccion?wsdl`.

---

## 6. Related Documentation
- [SRS Master Template (IEEE-830)](../03-deliverables/srs-template.md)
- [SRS Technical Variations Matrix](../03-deliverables/srs-variations.md)
- [Detailed Use Case Specification (ECUD) Master Template](../03-deliverables/ecud-template.md)
- [Technical Architecture Manual Template](../03-deliverables/technical-manual-template.md)
- [Vault Index / MOC](../index.md)
