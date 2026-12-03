---
title: Project Metadata and Institutional Context
type: metadata
tags:
  - metadata
  - institutional
  - espe
  - eurekabank
  - gr09
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Academic Metadata
  - Team Information
---

# Project Metadata and Institutional Context

## 1. Academic & Coursework Specifications

| Parameter | Specification |
| :--- | :--- |
| **Institution** | Universidad de las Fuerzas Armadas ESPE |
| **Department** | Departamento de Ciencias de la Computación |
| **Course** | Arquitectura de Software |
| **Academic Unit** | Unit 1 — Service-Oriented Architecture (SOA) & Web Services |
| **Modality** | Trabajo Grupal (TG.1) — EurekaBank with Local Database (`CONBDD` / `BDDLOCAL`) |
| **Academic Term** | PAO 2026-51 |
| **NRC** | 36884 |
| **Group Number** | GR09 (Grupo 9) |

---

## 2. Development Team

| Full Name | Role | Institutional Affiliation |
| :--- | :--- | :--- |
| **Julio Enrique Viche Castillo** | Software Architect / Developer | ESPE — Computer Science |
| **Gabriel Omar Murillo Medina** | Software Architect / Developer | ESPE — Computer Science |

---

## 3. Scope and Deliverable Projects

This repository (`u1-arch-tg`) is dedicated to implementing the four multi-tier EurekaBank solutions under the `CONBDD` (Local Database) paradigm:

| Deliverable ID | Technology Stack | Protocols & Frameworks | Target Project Folder |
| :---: | :--- | :--- | :--- |
| **TG.1.1** | **SOAP Java** | JAX-WS / Metro / JDBC / MySQL | `TG.1.1. PAO202651_EUREKABANK_BDDLOCAL_SOAP_JAVA_NRC36884_GR09/` |
| **TG.1.2** | **SOAP .NET** | WCF / CoreWCF / ADO.NET | `TG.1.2. PAO202651_EUREKABANK_BDDLOCAL_SOAP_DOTNET_NRC36884_GR09/` |
| **TG.1.3** | **RESTful Java** | Jakarta RESTful (JAX-RS) / Jersey / JSON | `TG.1.3. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_JAVA_NRC36884_GR09/` |
| **TG.1.4** | **RESTful .NET** | ASP.NET Core Web API / HttpClient | `TG.1.4. PAO202651_EUREKABANK_BDDLOCAL_RESTFUL_DOTNET_NRC36884_GR09/` |

---

## 4. Relationship with Sibling Repository (`u1-arch`)

This project builds directly upon the architecture and practices established in the sibling repository **`u1-arch`**:

* **`u1-arch` (Individual Workshops - TI.1)**:
  - Scope: Unit Converter service.
  - Paradigm: `SINBDD` (In-memory, volatile state, no relational database).
  - Fixed master credentials (`MONSTER` / `MONSTER9`).
* **`u1-arch-tg` (Group Project - TG.1)**:
  - Scope: EurekaBank transactional banking core (deposits, withdrawals, transfers, account statements, role-based login).
  - Paradigm: `CONBDD` / `BDDLOCAL` (Relational MySQL database with tables, triggers, constraints, stored procedures, and audit logs).

---

## 5. Related Notes
- [Vault Index / MOC](../index.md)
- [Architecture & Implementation Plan](../02-architecture/architecture-plan.md)
- [Examples Inventory](../05-reference/examples-inventory.md)
- [Agent Context Guidelines](./agent-context-rules.md)
