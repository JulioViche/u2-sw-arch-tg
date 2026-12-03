---
title: ERS/SRS Technical Variations Matrix Across TG Deliverables
type: specification
tags:
  - deliverable
  - ers
  - srs
  - variations
  - soap
  - restful
  - java
  - dotnet
created: 2026-10-31
updated: 2026-10-31
aliases:
  - SRS Variations
  - Technical Variations Matrix
---

# ERS/SRS Technical Variations Matrix Across TG Deliverables (TG.1.1 to TG.1.4)

## 1. Overview
This specification details **what changes across the four EurekaBank group deliverables (`TG.1.1` to `TG.1.4`)** according to communication protocol and programming language/platform.

It serves as the definitive reference to adapt the master requirement specification ([srs-template.md](./srs-template.md)) to each deliverable document:
* `TG.1.1`: `ERS_EUREKABANK_SOAP_JAVA_BDDLOCAL_GR09.docx`
* `TG.1.2`: `ERS_EUREKABANK_SOAP_DOTNET_BDDLOCAL_GR09.docx`
* `TG.1.3`: `ERS_EUREKABANK_RESTFUL_JAVA_BDDLOCAL_GR09.docx`
* `TG.1.4`: `ERS_EUREKABANK_RESTFUL_DOTNET_BDDLOCAL_GR09.docx`

---

## 2. Summary Matrix of the Four Variants

| Deliverable | Protocol | Language & Platform | Server Framework | Serialization Format | Target Project Folder |
| :---: | :---: | :---: | :---: | :---: | :--- |
| **TG.1.1** | **SOAP 1.1/1.2** | Java SE (JDK 17/21) | JAX-WS / Metro (Tomcat) | XML (SOAP Envelope) | `TG.1.1. PAO202651_EUREKABANK_BDDLOCAL_SOAP_JAVA_NRC36884_GR09` |
| **TG.1.2** | **SOAP 1.1** | C# 12 / .NET 8/10 | WCF / CoreWCF (Kestrel/IIS) | XML (DataContract) | `TG.1.2. PAO202651_EUREKABANK_BDDLOCAL_SOAP_DOTNET_NRC36884_GR09` |
| **TG.1.3** | **RESTful HTTP** | Java SE (JDK 17/21) | Jakarta REST (JAX-RS / Jersey) | JSON (`application/json`) | `TG.1.3. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_JAVA_NRC36884_GR09` |
| **TG.1.4** | **RESTful HTTP** | C# 12 / .NET 8/10 | ASP.NET Core Web API (Kestrel) | JSON (`System.Text.Json`) | `TG.1.4. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_DOTNET_NRC36884_GR09` |

---

## 3. What Remains CONSTANT Across All 4 Deliverables

The following specifications are strictly identical across all four variants (see [srs-template.md](./srs-template.md)):

1. **Academic & Institutional Metadata**:
   - Institution: **Universidad de las Fuerzas Armadas ESPE**.
   - Course: **Arquitectura de Software** | NRC: **36884** | Group: **GR09** | Term: **PAO 2026-51**.
   - Authors: **Julio Enrique Viche Castillo** & **Gabriel Omar Murillo Medina**.
   - Professor: **Ing. Eduardo Mauricio Campaña Ortega**.
2. **Domain Scope**:
   - **EurekaBank** multi-tier banking transactional system.
3. **Database Architecture (`CONBDD` / `BDDLOCAL`)**:
   - Relational database engine: **MySQL 8.0 InnoDB**.
   - 10 core tables: `moneda`, `sucursal`, `empleado`, `cliente`, `cuenta`, `movimiento`, `tipomovimiento`, `costomovimiento`, `interesmensual`, `parametros`.
4. **Functional Requirements (RQF)**:
   - `RQF-001`: Employee Authentication.
   - `RQF-002`: Account Deposit.
   - `RQF-003`: Cash Withdrawal.
   - `RQF-004`: Inter-Account Transfer (ACID).
   - `RQF-005`: Balance & Currency Inquiry.
   - `RQF-006`: Historical Account Statement.
5. **Multi-Channel Client Presence**:
   - Every variant provides the same four client interfaces: **Console (CLI)**, **Desktop (GUI)**, **Mobile (Android)**, and **Web**.

---

## 4. Technical Variations Matrix (What Changes)

### 4.1 Communication Protocol & Service Contracts (RNF-001)

| Parameter | SOAP Java (TG.1.1) | SOAP .NET (TG.1.2) | RESTful Java (TG.1.3) | RESTful .NET (TG.1.4) |
| :--- | :--- | :--- | :--- | :--- |
| **Protocol Style** | SOAP 1.1 / 1.2 over HTTP | SOAP 1.1 / BasicHttpBinding | RESTful over HTTP/1.1 & HTTP/2 | RESTful over HTTP/1.1 & HTTP/2 |
| **Contract Specification** | WSDL XML (`?wsdl`) + XSD Types | WSDL XML (`?singleWsdl`) | OpenAPI 3.0 / Swagger JSON | OpenAPI 3.0 / Swagger JSON |
| **Payload Structure** | `<soapenv:Envelope><soapenv:Body>` | `<s:Envelope><s:Body>` | Plain JSON Object / Array | Plain JSON Object / Array |
| **Content-Type** | `text/xml; charset=utf-8` | `text/xml; charset=utf-8` | `application/json` | `application/json` |
| **Fault Handling** | SOAP Fault (`<soapenv:Fault>`) | SOAP Fault (`<s:Fault>`) | HTTP Status Codes (400, 401, 404, 500) | HTTP Status Codes (400, 401, 404, 500) |

---

### 4.2 Server Implementation & Framework (RNF-002)

| Parameter | SOAP Java (TG.1.1) | SOAP .NET (TG.1.2) | RESTful Java (TG.1.3) | RESTful .NET (TG.1.4) |
| :--- | :--- | :--- | :--- | :--- |
| **Language** | Java (JDK 17/21 LTS) | C# 12 / .NET 8/10 LTS | Java (JDK 17/21 LTS) | C# 12 / .NET 8/10 LTS |
| **Primary Framework** | Jakarta XML Web Services (JAX-WS / Metro) | CoreWCF / WCF | Jakarta REST (JAX-RS / Jersey) | ASP.NET Core Web API |
| **Endpoint Annotations** | `@WebService`, `@WebMethod`, `@WebParam` | `[ServiceContract]`, `[OperationContract]` | `@Path`, `@GET`, `@POST`, `@Produces` | `[ApiController]`, `[Route]`, `[HttpGet]` |
| **Data Access Layer** | JDBC (`java.sql.PreparedStatement`) | ADO.NET (`MySqlCommand`, `MySqlDataReader`) | JDBC (`java.sql.PreparedStatement`) | ADO.NET (`MySqlCommand`) / EF Core |
| **MySQL Driver** | `mysql-connector-j` (8.x) | `MySqlConnector` / `MySql.Data` | `mysql-connector-j` (8.x) | `MySqlConnector` |

---

### 4.3 Runtime Environment & Application Servers (RNF-004)

| Parameter | SOAP Java (TG.1.1) | SOAP .NET (TG.1.2) | RESTful Java (TG.1.3) | RESTful .NET (TG.1.4) |
| :--- | :--- | :--- | :--- | :--- |
| **Application Server** | Apache Tomcat 10+ / GlassFish | Kestrel / IIS Express | Apache Tomcat 10+ / Payara | Kestrel / IIS Express |
| **Server Port Default** | `8080` | `5000` / `7000` | `8080` | `5000` / `7000` |
| **Build Tool** | Apache Ant (`build.xml`) / Maven | .NET CLI (`dotnet build`) / MSBuild | Apache Ant (`build.xml`) / Maven | .NET CLI (`dotnet build`) / MSBuild |
| **Project Extension** | `.war` / NetBeans Project | `.csproj` / `.slnx` | `.war` / NetBeans Project | `.csproj` / `.slnx` |

---

### 4.4 Client-Side Service Invocation

| Client Tier | SOAP Java (TG.1.1) | SOAP .NET (TG.1.2) | RESTful Java (TG.1.3) | RESTful .NET (TG.1.4) |
| :--- | :--- | :--- | :--- | :--- |
| **Console (`CLICON`)** | Generated JAX-WS Proxy classes | Generated WCF ServiceReference Client | `HttpClient` sending JSON payloads | `HttpClient` with `System.Text.Json` |
| **Desktop (`CLIESC`)** | Java Swing consuming SOAP port | WinForms / WPF via WCF Client | Java Swing using HTTP JSON Client | WinForms / MAUI with HTTP REST |
| **Mobile (`CLIMOV`)** | Android native with KSOAP2 / Retrofit | .NET MAUI Android via ServiceReference | Android native with Retrofit / OkHttp | .NET MAUI Android with `HttpClient` |
| **Web (`CLIWEB`)** | JSP / Servlets with JAX-WS Client | Blazor Web / ASP.NET MVC with WCF | JSP / HTML5 Fetch API with JSON | Blazor Web with `HttpClient` |

---

## 5. Related Notes
- [Software Requirements Specification (SRS) Master Template](./srs-template.md)
- [Detailed Use Case Specification (ECUD) Template](./ecud-template.md)
- [Technical Architecture Manual Template](./technical-manual-template.md)
- [Standard Project Architecture & Tiers](../02-architecture/project-standard-structure.md)
- [Vault Index / MOC](../index.md)
