---
title: Detailed Use Case Specification (ECUD) Master Template
type: template
tags:
  - template
  - ecud
  - use-cases
  - eurekabank
  - uml
created: 2026-10-31
updated: 2026-10-31
aliases:
  - ECUD Template
  - Detailed Use Cases
---

# Master Template: Detailed Use Case Specification (ECUD)

This template defines the standardized structure for the official `ECUD_EUREKABANK_<STACK>_BDDLOCAL_GR09.docx` documents.

---

## 1. Document Metadata

| Field | Institutional Value |
| :--- | :--- |
| **Institution** | UNIVERSIDAD DE LAS FUERZAS ARMADAS ESPE |
| **Department** | Departamento de Ciencias de la Computación / Carrera de TI |
| **Subject** | Arquitectura de Software |
| **Task / Deliverable** | {{DELIVERABLE_ID}} (e.g., TG.1.1, TG.1.2, TG.1.3, TG.1.4) |
| **NRC** | 36884 |
| **Group** | GR09 (Grupo 9) |
| **Authors** | **Julio Enrique Viche Castillo** / **Gabriel Omar Murillo Medina** |
| **System** | EurekaBank — Sistema Transaccional Bancario Multi-Canal |
| **Database Mode** | `CONBDD` / `BDDLOCAL` (MySQL Relational Database) |

---

## 2. Detailed Use Case Cards

### CU-01: Iniciar Sesión de Empleado (Autenticación)
| Element | Description |
| :--- | :--- |
| **ID** | `CU-01` |
| **Name** | Autenticación de Empleado Bancario |
| **Actors** | Empleado Bancario (Cajero / Operador de Ventanilla) |
| **Purpose** | Validar las credenciales del empleado contra la tabla `empleado` y habilitar operaciones financieras. |
| **Preconditions** | Servidor de base de datos MySQL en línea; servicio web (SOAP / REST) activo. |
| **Inputs** | `vch_emplusuario` (Texto), `vch_emplclave` (Texto). |
| **Main Flow** | 1. El empleado ingresa usuario y contraseña en el cliente (CLI, Desktop, Web, Móvil).<br>2. El cliente envía la solicitud al endpoint de autenticación.<br>3. El servicio consulta la tabla `empleado` vía DAO.<br>4. Se valida la contraseña y el estado activo del usuario.<br>5. El servicio retorna éxito con los datos del empleado (`chr_emplcodigo`, nombres).<br>6. El cliente habilita las opciones transaccionales. |
| **Alternative Flows** | **4a. Credenciales inválidas:** El servicio retorna error; el cliente muestra advertencia.<br>**3a. Fallo de conexión BDD:** El servicio captura excepción JDBC/ADO.NET y responde código 500. |
| **Postconditions** | Sesión del operador iniciada en el cliente con contexto de empleado asignado. |

---

### CU-02: Depósito en Cuenta Bancaria
| Element | Description |
| :--- | :--- |
| **ID** | `CU-02` |
| **Name** | Registrar Depósito en Cuenta |
| **Actors** | Empleado Autenticado, Cliente Cuenta Habiente |
| **Purpose** | Acreditar fondos a una cuenta bancaria y registrar el movimiento contable correspondiente. |
| **Inputs** | `chr_cuencodigo` (Código de Cuenta: 8 caracteres), `dec_cuensaldo` (Monto > 0), `chr_emplcodigo`. |
| **Main Flow** | 1. El operador ingresa número de cuenta y monto a depositar.<br>2. El servicio valida que la cuenta exista y esté en estado `ACTIVO`.<br>3. Se incrementa el saldo en la tabla `cuenta`.<br>4. Se inserta un registro en la tabla `movimiento` con tipo `003` (Depósito).<br>5. Se actualiza el contador de movimientos de la cuenta.<br>6. El servicio retorna el resultado con el nuevo saldo consolidado. |
| **Alternative Flows** | **2a. Cuenta inexistente o cancelada:** Retorna error descriptivo.<br>**1a. Monto menor o igual a cero:** La validación de entrada rechaza la transacción. |
| **Postconditions** | Saldo acreditado; movimiento financiero asentado en el libro mayor. |

---

### CU-03: Retiro de Cuenta Bancaria
| Element | Description |
| :--- | :--- |
| **ID** | `CU-03` |
| **Name** | Registrar Retiro de Fondos |
| **Actors** | Empleado Autenticado, Cliente Cuenta Habiente |
| **Purpose** | Debitar fondos de una cuenta bancaria verificando saldo disponible suficiente. |
| **Inputs** | `chr_cuencodigo`, `monto` (> 0), `chr_emplcodigo`. |
| **Main Flow** | 1. El operador ingresa número de cuenta y monto a retirar.<br>2. El servicio verifica existencia, estado `ACTIVO` y valida que `saldo >= monto`.<br>3. Se debita el importe del balance de la cuenta.<br>4. Se genera movimiento en la tabla `movimiento` con tipo `004` (Retiro).<br>5. Se retorna el nuevo saldo disponible. |
| **Alternative Flows** | **2a. Saldo insuficiente:** Retorna rechazo de operación por fondos insuficientes.<br>**2b. Cuenta bloqueada:** Retorna error de estado de cuenta. |
| **Postconditions** | Saldo debitado; movimiento registrado con auditoría de empleado. |

---

### CU-04: Transferencia entre Cuentas Bancarias
| Element | Description |
| :--- | :--- |
| **ID** | `CU-04` |
| **Name** | Ejecutar Transferencia Bancaria Inter-Cuentas |
| **Actors** | Empleado Autenticado |
| **Purpose** | Mover fondos de forma atómica (ACID) entre dos cuentas de EurekaBank. |
| **Inputs** | `cuentaOrigen`, `cuentaDestino`, `monto`, `chr_emplcodigo`. |
| **Main Flow** | 1. El operador ingresa cuenta de origen, cuenta destino y monto.<br>2. El servicio inicia transacción SQL atómica (`START TRANSACTION`).<br>3. Se valida que ambas cuentas existan, estén activas y que la cuenta de origen tenga saldo suficiente.<br>4. Se debita el monto de la cuenta origen (movimiento `009` - Transferencia Egreso).<br>5. Se acredita el monto en la cuenta destino (movimiento `008` - Transferencia Ingreso).<br>6. Se confirma la transacción (`COMMIT`).<br>7. Se retorna el comprobante de transferencia exitosa. |
| **Alternative Flows** | **Cualquier fallo durante el proceso:** Se ejecuta `ROLLBACK` inmediato asegurando consistencia. |
| **Postconditions** | Ambas cuentas actualizadas atómicamente; dos asientos contables vinculados. |

---

### CU-05: Consulta de Saldo y Moneda
| Element | Description |
| :--- | :--- |
| **ID** | `CU-05` |
| **Name** | Consultar Saldo de Cuenta |
| **Actors** | Empleado Autenticado / Cliente |
| **Inputs** | `chr_cuencodigo`. |
| **Main Flow** | 1. El cliente consulta por número de cuenta.<br>2. El servicio obtiene saldo, código de moneda (`01` SOLES / `02` DÓLARES) y estado.<br>3. Retorna objeto `CuentaResumenDTO`. |

---

### CU-06: Consulta de Movimientos y Estado de Cuenta
| Element | Description |
| :--- | :--- |
| **ID** | `CU-06` |
| **Name** | Generar Estado de Cuenta Histórico |
| **Actors** | Empleado Autenticado / Cliente |
| **Inputs** | `chr_cuencodigo`. |
| **Main Flow** | 1. El cliente solicita movimientos de su cuenta.<br>2. El servicio consulta la tabla `movimiento` ordenada cronológicamente por `int_movinumero`.<br>3. Retorna lista de `MovimientoDetalleDTO` con fechas, tipos, importes y saldos resultantes. |

---

## 3. Related Notes
- [Software Requirements Specification (SRS) Template](./srs-template.md)
- [Technical Manual Template](./technical-manual-template.md)
- [Standard Deliverable Pipeline](./documentation-pipeline.md)
- [Vault Index / MOC](../index.md)
