---
title: Defense Presentation Slides Master Template
type: template
tags:
  - template
  - presentation
  - pptx
  - defense
  - eurekabank
created: 2026-10-31
updated: 2026-10-31
aliases:
  - Presentation Template
  - Defense Slides Template
---

# Master Template: EurekaBank Architecture Defense Presentation

This template specifies the slide sequence for the official `EUREKABANK_<STACK>_GR09.pptx` presentation deck.

---

## 1. Slide Deck Structure

* **Slide 1: Portada Institucional**
  - Universidad de las Fuerzas Armadas ESPE
  - Asignatura: Arquitectura de Software | NRC: 36884 | Grupo: GR09
  - Título: Sistema Transaccional Bancario EurekaBank — {{STACK_NAME}}
  - Autores: Julio Enrique Viche Castillo / Gabriel Omar Murillo Medina
  - Docente: Ing. Eduardo Mauricio Campaña Ortega

* **Slide 2: Definición del Caso de Estudio**
  - Misión del sistema bancario EurekaBank.
  - Modelo relacional: Clientes, Cuentas, Monedas, Sucursales y Movimientos.
  - Alcance transaccional: Depósitos, Retiros, Transferencias y Estados de Cuenta.

* **Slide 3: Arquitectura N-Capas del Backend**
  - Diagrama de capas: Endpoints $\rightarrow$ Validators $\rightarrow$ Services $\rightarrow$ DAL $\rightarrow$ DB.
  - Tecnologías empleadas: Protocolo (SOAP / RESTful), plataforma y motor de persistencia MySQL.

* **Slide 4: Contratos de Servicio y DTOs**
  - Especificación de métodos y endpoints del backend.
  - Esquemas de DTOs serializables (`DepositoResultDTO`, `TransferenciaDTO`, `EstadoCuentaDTO`).

* **Slide 5: Clientes Multi-Canal (Demostración de Arquitectura)**
  - Cliente Consola (`CLICON`): Operaciones rápidas y flujo en terminal.
  - Cliente Escritorio (`CLIESC`): Experiencia gráfica de usuario en Windows.
  - Cliente Móvil (`CLIMOV`): Operaciones bancarias en dispositivo Android.
  - Cliente Web (`CLIWEB`): Acceso universal a través del navegador.

* **Slide 6: Demostración Transaccional y Reglas de Negocio**
  - Manejo de transacciones ACID en transferencias bancarias.
  - Validaciones de balance y control de estados de cuenta.

* **Slide 7: Conclusiones y Métricas**
  - Evaluación de latencia, desacoplamiento y mantenibilidad.

---

## 2. Related Notes
- [Technical Architecture Manual Template](./technical-manual-template.md)
- [Detailed Use Case Specification (ECUD) Template](./ecud-template.md)
- [Vault Index / MOC](../index.md)
