---
title: TG.1.3 RESTful Java Multi-Tier Implementation Specification
type: project
deliverable: TG.1.3
protocol: RESTful HTTP (GET / POST)
platform: Java SE (JDK 17/21)
database: MySQL 8.0 InnoDB (Local)
tags:
  - project
  - tg-1-3
  - restful
  - java
  - eurekabank
  - jax-rs
  - jersey
created: 2026-10-31
updated: 2026-10-31
aliases:
  - TG.1.3 RESTful Java
  - EurekaBank RESTful Java Project
---

# TG.1.3 · EurekaBank RESTful Java Multi-Tier Implementation (`CONBDD`)

Specification, architectural blueprint, and deliverable tracking for the **RESTful Java** variant of the EurekaBank transactional banking system (Baseline reference graded **20.0 / 20.0**).

---

## 1. Technical Data Sheet

| Parameter | Specification |
| :--- | :--- |
| **Deliverable Code** | **TG.1.3** |
| **Target Project Folder** | `TG.1.3. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_JAVA_NRC36884_GR09/` |
| **Institution** | Universidad de las Fuerzas Armadas ESPE |
| **Course** | Arquitectura de Software (NRC: **36884** \| Grupo: **GR09**) |
| **Authors** | **Julio Enrique Viche Castillo** · **Gabriel Omar Murillo Medina** |
| **Period** | PAO 2026-51 |
| **Service Protocol** | RESTful HTTP (JSON payloads over HTTP/1.1 & HTTP/2) |
| **Backend Framework** | Jakarta RESTful Web Services (JAX-RS / Jersey) |
| **Application Server** | Apache Tomcat 10.x / GlassFish (Port `8080`) |
| **Language & SDK** | Java SE (JDK 17 / 21 LTS) |
| **Data Access Layer** | JDBC (`java.sql.PreparedStatement`) via `mysql-connector-j` |
| **Database Engine** | MySQL 8.0 InnoDB (`eurekabank` schema, Port `3306`) |
| **UML Workspace** | `EUREKABANK_RESTFUL_JAVA_GR09.sws` |

---

## 2. Deliverable Directory Hierarchy

```text
TG.1.3. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_JAVA_NRC36884_GR09/
├── 01. UML/
│   ├── 01. ERS/                 # ERS_EUREKABANK_RESTFUL_JAVA_BDDLOCAL_GR09.docx
│   ├── 02. ECUD/                # ECUD_EUREKABANK_RESTFUL_JAVA_BDDLOCAL_GR09.docx
│   └── 03. DIAGRAMAS UML/       # PowerDesigner Models (.oom) & exported diagrams
├── 02. MER/                     # EurekaBank.erwin, EurekaBank.pdf, Modelo.png
├── 03. BDD/                     # Crea_BD.sql, Carga_Datos.sql, docker-compose.yml
├── 04. CLICON/                  # Java / C# CLI Console Client
├── 04. CLIESC/                  # Java Swing / MAUI Desktop Client
├── 04. CLIMOV/                  # Android Mobile Client (Retrofit / OkHttp)
├── 04. CLIWEB/                  # Web Client (HTML5 / Fetch API / JSP)
├── 04. SERVIDOR/                # JAX-RS Jersey REST API backend
├── 05. DOCUMENTACION/           # EUREKABANK_RESTFUL_JAVA_GR09.docx & .pptx
└── EUREKABANK_RESTFUL_JAVA_GR09.sws # Sybase PowerDesigner Workspace
```

---

## 3. Server Architecture (`04. SERVIDOR`)

Package hierarchy under `ec.edu.monster`:

```text
src/
└── ec/edu/monster/
    ├── constants/       # CostosConstants, EstadosConstants, MensajesConstants, TipoMovimientoConstants
    ├── controllers/     # AutenticacionResource, ReporteResource, TransaccionResource (@Path)
    ├── dal/             # ClienteDAO, CuentaDAO, EmpleadoDAO, MovimientoDAO
    ├── db/              # ConexionDB (JDBC connection pool)
    ├── dtos/            # CambiarClaveRequest, CuentaResumenDTO, DepositoResultDTO, EstadoCuentaDTO, LoginRequest, MovimientoDetalleDTO, RespuestaDTO, RetiroResultDTO, TransaccionDTO, TransferenciaDTO, TransferenciaResultDTO
    ├── filters/         # CorsFilter (Cross-Origin Resource Sharing filter)
    ├── models/          # Cliente, Cuenta, Empleado, Moneda, Movimiento, Sucursal, TipoMovimiento
    ├── services/        # AutenticacionService, ReporteService, TransaccionService
    └── validators/      # CuentaValidator, EmpleadoValidator, TransaccionValidator
```

### 3.1 REST API Routes & Endpoints
* `POST /api/autenticacion/login`: Authenticates employee credentials against `empleado`.
* `POST /api/transaccion/deposito`: Processes account deposit and logs movement `003`.
* `POST /api/transaccion/retiro`: Verifies available funds and logs withdrawal `004`.
* `POST /api/transaccion/transferencia`: Executes atomic two-phase transfer (`008` & `009`).
* `GET  /api/reporte/saldo/{cuenta}`: Returns account summary and balance DTO.
* `GET  /api/reporte/movimientos/{cuenta}`: Returns chronological transaction history.

---

## 4. Multi-Channel Clients (`04. CLI*`)

1. **Console (`04. CLICON`)**: Interactive CLI invoking HTTP JSON endpoints via `HttpClient`.
2. **Desktop (`04. CLIESC`)**: Java Swing / Desktop application consuming REST services.
3. **Mobile (`04. CLIMOV`)**: Android client using Retrofit / OkHttp with JSON deserialization.
4. **Web (`04. CLIWEB`)**: Responsive single-page web app consuming the REST API via Fetch / Axios.

---

## 5. Deployment Instructions

1. **Database Initialization**:
   ```bash
   cd "03. BDD"
   docker-compose up -d
   ```
2. **Deploy REST Service**:
   ```bash
   cd "04. SERVIDOR"
   ant deploy   # or mvn clean package
   ```
3. **Test Endpoint**:
   ```bash
   curl -X GET http://localhost:8080/EurekaBank_RestFull_Java/api/reporte/saldo/00100001
   ```

---

## 6. Related Documentation
- [SRS Master Template (IEEE-830)](../03-deliverables/srs-template.md)
- [SRS Technical Variations Matrix](../03-deliverables/srs-variations.md)
- [Detailed Use Case Specification (ECUD) Master Template](../03-deliverables/ecud-template.md)
- [Technical Architecture Manual Template](../03-deliverables/technical-manual-template.md)
- [Vault Index / MOC](../index.md)
