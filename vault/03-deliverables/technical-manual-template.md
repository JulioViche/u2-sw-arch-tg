---
title: Technical Architecture Manual Master Template
type: template
tags:
  - template
  - technical-manual
  - architecture
  - eurekabank
  - documentation
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Technical Manual Template
  - Architecture Manual
---

# Master Template: EurekaBank Technical Architecture Manual

This template provides the required technical outline for compiling the `EUREKABANK_<STACK>_GR09.docx` engineering manuals.

---

## 1. Title Page and Control

```text
UNIVERSIDAD DE LAS FUERZAS ARMADAS ESPE
DEPARTAMENTO DE CIENCIAS DE LA COMPUTACIÓN / CARRERA DE TI
ARQUITECTURA DE SOFTWARE · TAREA {{DELIVERABLE_ID}}
PERIODO ACADÉMICO: PAO 2026-51
NRC: 36884 | GRUPO: GR09
INTEGRANTES: Julio Enrique Viche Castillo / Gabriel Omar Murillo Medina
DOCENTE TUTOR: Ing. Eduardo Mauricio Campaña Ortega, MIS.MDU.CCNA.CCIA . PhD. (c)
FECHA: {{DATE}}
```

---

## 2. Table of Contents & Structure

1. **Introducción y Objetivos de la Arquitectura**
   - 1.1. Contexto del sistema bancario transaccional EurekaBank.
   - 1.2. Principios de arquitectura orientada a servicios (SOA).
2. **Definición del Dominio y Modelo de Datos**
   - 2.1. Entidades de negocio (`Cliente`, `Cuenta`, `Empleado`, `Movimiento`, `Sucursal`, `Moneda`).
   - 2.2. Esquema relacional MySQL y reglas de integridad referencial.
   - 2.3. Control de concurrencia y transaccionalidad ACID en operaciones monetarias.
3. **Arquitectura del Servidor Backend (`01 SERVIDOR`)**
   - 3.1. Estilo de servicio web: {{PROTOCOL}} (Contratos WSDL / OpenAPI JSON).
   - 3.2. Plataforma de backend: {{PLATFORM}} (JAX-WS Tomcat / WCF / Jersey / ASP.NET Core).
   - 3.3. Desglose en capas: `constants`, `models`, `dtos`, `dal`, `db`, `validators`, `services`, `endpoints`.
4. **Diseño e Implementación de Clientes Multi-Canal (`02 CLI*`)**
   - 4.1. **Cliente Consola (`CLICON`):** Arquitectura CLI, menús interactivos, consumo de endpoints y manejo de errores.
   - 4.2. **Cliente Escritorio (`CLIESC`):** Interfaz gráfica de usuario en Windows Desktop.
   - 4.3. **Cliente Móvil (`CLIMOV`):** Aplicación móvil Android.
   - 4.4. **Cliente Web (`CLIWEB`):** Portal bancario web responsive.
5. **Procedimiento de Despliegue y Puesta en Marcha**
   - 5.1. Inicialización de la base de datos MySQL mediante Docker Compose o scripts SQL.
   - 5.2. Compilación y arranque del servicio backend.
   - 5.3. Configuración y ejecución de cada uno de los cuatro clientes.
6. **Conclusiones y Recomendaciones Técnicas**

---

## 3. Related Notes
- [Detailed Use Case Specification (ECUD) Template](./ecud-template.md)
- [Software Requirements Specification (SRS) Template](./srs-template.md)
- [Presentation Slides Template](./presentation-template.md)
- [Vault Index / MOC](../index.md)
