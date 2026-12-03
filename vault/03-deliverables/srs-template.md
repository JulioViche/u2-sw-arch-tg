---
title: Software Requirements Specification (SRS) Master Template
type: template
tags:
  - template
  - srs
  - ers
  - requirements
  - ieee-830
  - eurekabank
created: 2026-10-31
updated: 2026-10-31
aliases:
  - SRS Master Template
  - ERS Master Template
---

# Software Requirements Specification (SRS / ERS) — Plantilla Maestra IEEE-830

> [!NOTE]
> Esta plantilla formal define la **Especificación de Requisitos de Software (ERS/SRS)** según el estándar **IEEE-830**, adaptada a las directrices de la Universidad de las Fuerzas Armadas ESPE para el sistema bancario **EurekaBank** en modalidad **`CONBDD` / `BDDLOCAL`**.
> 
> Contiene la redacción formal de **todo lo que es común a los cuatro entregables (`TG.1.1` al `TG.1.4`)**.
> Para conocer las variaciones técnicas de protocolos (SOAP vs REST) y plataformas (Java vs .NET), consulta [**`srs-variations.md`**](./srs-variations.md).

---

## 1. PORTADA Y METADATOS INSTITUCIONALES

| Campo | Detalle Institucional |
| :--- | :--- |
| **Institución** | Universidad de las Fuerzas Armadas ESPE |
| **Departamento** | Departamento de Ciencias de la Computación (DECIM) |
| **Carrera** | Tecnologías de la Información / Ingeniería de Software |
| **Asignatura** | Arquitectura de Software |
| **Tema del Documento** | ESPECIFICACIÓN DE REQUISITOS DE SOFTWARE PARA EL SISTEMA BANCARIO MULTI-CANAL EUREKABANK ({{STACK_FULL_TITLE}}) |
| **Entregable** | {{DELIVERABLE_ID}} (TG.1.1, TG.1.2, TG.1.3 o TG.1.4) |
| **NRC** | 36884 |
| **Grupo** | GR09 (Grupo 9) |
| **Integrantes / Autores** | **Viche Castillo, Julio Enrique** · **Murillo Medina, Gabriel Omar** |
| **Docente / Tutor** | Ing. Eduardo Mauricio Campaña Ortega, MIS.MDU.CCNA.CCIA . PhD. (c) |
| **Periodo Académico** | PAO 2026-51 |

---

## 2. INTRODUCCIÓN

### 2.1 Propósito
El presente documento describe los requisitos funcionales y no funcionales para la implementación del sistema transaccional bancario **EurekaBank**, estructurado bajo una Arquitectura Orientada a Servicios (SOA) y desacoplado en seis niveles independientes.

### 2.2 Alcance del Sistema
EurekaBank proporciona servicios financieros automatizados a través de múltiples canales (Consola CLI, Escritorio GUI, Aplicación Móvil y Portal Web). El núcleo del sistema gestiona la autenticación de personal bancario, depósitos, retiros de efectivo, transferencias atómicas inter-bancarias, consultas de balance y generación de estados de cuenta históricos.

### 2.3 Definiciones, Acrónimos y Abreviaturas
* **SOA**: *Service-Oriented Architecture* (Arquitectura Orientada a Servicios).
* **WSDL**: *Web Services Description Language* (Contrato formal de servicios SOAP).
* **REST**: *Representational State Transfer* (Estilo arquitectónico para APIs web).
* **ACID**: *Atomicity, Consistency, Isolation, Durability* (Propiedades de transacciones SQL).
* **ITF**: Impuesto a las Transacciones Financieras.
* **DDL / DML**: *Data Definition Language* / *Data Manipulation Language*.
* **DAO**: *Data Access Object* (Patrón de diseño para persistencia desacoplada).
* **DTO**: *Data Transfer Object* (Objeto de transferencia de datos sobre red).

---

## 3. DESCRIPCIÓN GENERAL

### 3.1 Perspectiva del Producto
EurekaBank es una solución cliente-servidor distribuida donde múltiples clientes ligeros y enriquecidos consumen un único proveedor de servicios web centralizado conectado a un repositorio relacional MySQL 8.0:

```text
[Cliente Consola]  ──┐
[Cliente Escritorio]─┼──> [Servicio Web / API] ──> [MySQL DB: eurekabank]
[Cliente Móvil]    ──┤     (SOAP / REST)
[Cliente Web]      ──┘
```

### 3.2 Funciones del Producto (Resumen)
1. **Control de Acceso:** Autenticación obligatoria de empleados bancarios.
2. **Operaciones de Ventanilla:** Registro inmediato de depósitos y retiros monetarios.
3. **Transferencias Inter-Cuentas:** Ejecución atómica de débitos y créditos entre cuentas.
4. **Auditoría Financiera:** Emisión de estados de cuenta con trazabilidad por fecha y empleado.

### 3.3 Características de los Usuarios
* **Empleado Bancario (Cajero / Operador):** Usuario operativo que interactúa con los clientes para ejecutar transacciones autorizadas.
* **Cliente Cuenta Habiente:** Titular de una o más cuentas bancarias en moneda nacional (PEN) o extranjera (USD).

### 3.4 Restricciones Generales
* **Persistencia:** Base de datos relacional MySQL 8.0 con motor transaccional InnoDB.
* **Reglas Monetarias:** Importes positivos, presentación estricta con **2 decimales** (`%.2f`) y punto decimal (`.`).
* **Código de Cuenta:** Cadena alfanumérica de longitud fija de 8 caracteres.

---

## 4. REQUISITOS ESPECÍFICOS

### 4.1 Requisitos de Interfaces Externas

#### 4.1.1 Interfaces de Usuario (UI)
* **Consola (`CLICON`):** Interfaz interactiva CLI con selección numérica de opciones y soporte de códigos de escape ANSI para estados de error y confirmación.
* **Escritorio (`CLIESC`):** Aplicación gráfica con formularios de captura, validación visual en tiempo real y tablas de resultados.
* **Móvil (`CLIMOV`):** Aplicación Android adaptada a pantallas táctiles con soporte de navegación fluida.
* **Web (`CLIWEB`):** Portal web responsive accesible desde navegadores estándar.

#### 4.1.2 Interfaces de Software y Base de Datos
* **Esquema Relacional:** 10 tablas estándar (`moneda`, `sucursal`, `empleado`, `cliente`, `cuenta`, `movimiento`, `tipomovimiento`, `costomovimiento`, `interesmensual`, `parametros`).
* **Gestor de Persistencia:** MySQL Community Server 8.0 / Docker Container.

---

## 5. REQUISITOS FUNCIONALES (RQF)

### RQF-001: Autenticación de Empleado Bancario
* **Descripción:** El sistema debe validar las credenciales del operador contra la tabla `empleado` antes de autorizar el acceso a las operaciones bancarias.
* **Entradas:** `usuario` (cadena), `clave` (cadena).
* **Procesamiento:** Consulta SQL indexada por usuario; verificación de clave y estado del empleado (`ACTIVO`).
* **Salidas:** Código de éxito, código de empleado (`chr_emplcodigo`) y nombre completo, o mensaje de error descriptivo.

### RQF-002: Registro de Depósito en Cuenta
* **Descripción:** El sistema debe acreditar un monto monetario en una cuenta bancaria activa.
* **Entradas:** Número de cuenta (`chr_cuencodigo`), monto a depositar (`monto > 0`), código de empleado.
* **Procesamiento:**
  1. Validar existencia y estado `ACTIVO` de la cuenta.
  2. Actualizar saldo: `dec_cuensaldo = dec_cuensaldo + monto`.
  3. Registrar movimiento en la tabla `movimiento` con tipo `003` (Depósito).
  4. Incrementar contador de movimientos: `int_cuencontmov = int_cuencontmov + 1`.
* **Salidas:** Objeto `DepositoResultDTO` con número de cuenta, nuevo saldo y fecha de operación.

### RQF-003: Registro de Retiro de Fondos
* **Descripción:** El sistema debe permitir el retiro de efectivo validando previamente la disponibilidad de saldo.
* **Entradas:** Número de cuenta, monto a retirar (`monto > 0`), código de empleado.
* **Procesamiento:**
  1. Validar estado de la cuenta.
  2. Verificar condición de solvencia: `dec_cuensaldo >= monto`.
  3. Debitar saldo e insertar registro en `movimiento` con tipo `004` (Retiro).
* **Salidas:** Confirmación de retiro y balance disponible remanente.

### RQF-004: Transferencia Inter-Cuentas Atómica (ACID)
* **Descripción:** El sistema debe transferir fondos monetarios de una cuenta de origen a una de destino asegurando integridad atómica.
* **Entradas:** Cuenta de origen, cuenta de destino, monto (`> 0`), código de empleado.
* **Procesamiento:**
  1. Validar existencia, estado activo y que `cuentaOrigen != cuentaDestino`.
  2. Iniciar bloque transaccional atómico (`START TRANSACTION`).
  3. Debitar de cuenta origen con movimiento `009` (Transferencia Egreso).
  4. Acreditar en cuenta destino con movimiento `008` (Transferencia Ingreso).
  5. Ejecutar `COMMIT` en caso de éxito total, o `ROLLBACK` ante cualquier excepción.
* **Salidas:** Comprobante de transferencia exitosa con números de operación asociados.

### RQF-005: Consulta de Saldo y Moneda
* **Descripción:** El sistema debe informar el saldo disponible y la denominación monetaria de una cuenta.
* **Entradas:** Número de cuenta.
* **Procesamiento:** Lectura de `cuenta` y cruce con catálogo `moneda`.
* **Salidas:** DTO con saldo, código de moneda (`01` = SOLES, `02` = DÓLARES) y estado.

### RQF-006: Generación de Estado de Cuenta y Movimientos Históricos
* **Descripción:** El sistema debe emitir la cartola cronológica de transacciones de una cuenta.
* **Entradas:** Número de cuenta.
* **Procesamiento:** Consulta filtrada sobre `movimiento` ordenada por `int_movinumero ASC`.
* **Salidas:** Colección de `MovimientoDetalleDTO` con número, fecha, tipo, importe y balance.

---

## 6. REQUISITOS NO FUNCIONALES (RNF)

| Código | Requisito | Criterio de Aceptación |
| :--- | :--- | :--- |
| **RNF-001** | **Arquitectura en Capas** | Desacoplamiento estricto en 6 niveles: `01 SERVIDOR`, `02 CLICON`, `02 CLIESC`, `02 CLIMOV`, `02 CLIWEB`, `03 BDD`. |
| **RNF-002** | **Persistencia Concurrente** | Base de datos relacional MySQL 8.0 con soporte transaccional InnoDB y aislamiento de concurrencia. |
| **RNF-003** | **Formato Numérico y Divisas** | Representación estricta de saldos e importes con 2 decimales (`%.2f`) y punto decimal (`.`). |
| **RNF-004** | **Disponibilidad y Tiempos de Respuesta** | Tiempo de respuesta transaccional inferior a 2 segundos en red local. |
| **RNF-005** | **Seguridad e Integridad** | Prevención de transacciones huérfanas mediante bloques `COMMIT`/`ROLLBACK` y contraseñas de empleado encriptadas. |
| **RNF-006** | **Trazabilidad y Auditoría** | Registro obligatorio de código de empleado, sucursal y marca temporal en cada transacción registrada. |

> [!TIP]
> Los requisitos no funcionales tecnológicos específicos de cada plataforma (servidores de aplicaciones, protocolos SOAP/REST, serialización XML/JSON y herramientas de compilación) se encuentran detallados en [**`srs-variations.md`**](./srs-variations.md).

---

## 7. NOTAS RELACIONADAS
- [ERS/SRS Technical Variations Matrix](./srs-variations.md)
- [Detailed Use Case Specification (ECUD) Master Template](./ecud-template.md)
- [Technical Architecture Manual Template](./technical-manual-template.md)
- [Standard Deliverable Pipeline](./documentation-pipeline.md)
- [Vault Index / MOC](../index.md)
