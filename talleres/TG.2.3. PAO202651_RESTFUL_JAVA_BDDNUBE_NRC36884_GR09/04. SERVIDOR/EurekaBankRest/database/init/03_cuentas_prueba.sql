-- Cuentas adicionales para practicar transferencias. Contraseña de prueba: Eureka123!
-- Se puede repetir sin modificar saldos existentes.
USE java_restful_nube;
START TRANSACTION;

INSERT INTO clientes (identificacion, nombre, apellido, correo, telefono)
SELECT 'TEST-TRANSFER-01', 'María', 'López', 'maria.transferencia@example.com', '0990000001'
WHERE NOT EXISTS (SELECT 1 FROM clientes WHERE identificacion = 'TEST-TRANSFER-01');
INSERT INTO clientes (identificacion, nombre, apellido, correo, telefono)
SELECT 'TEST-TRANSFER-02', 'Carlos', 'Andrade', 'carlos.transferencia@example.com', '0990000002'
WHERE NOT EXISTS (SELECT 1 FROM clientes WHERE identificacion = 'TEST-TRANSFER-02');
INSERT INTO clientes (identificacion, nombre, apellido, correo, telefono)
SELECT 'TEST-TRANSFER-03', 'Ana', 'Torres', 'ana.transferencia@example.com', '0990000003'
WHERE NOT EXISTS (SELECT 1 FROM clientes WHERE identificacion = 'TEST-TRANSFER-03');

INSERT INTO usuarios (id_cliente, username, password_hash, rol, activo)
SELECT id_cliente, 'mlopez', '$2a$12$Ue1feiE6tp1gWNaaaK59Wuqs6WiBLxlFOXMR.v.3mPovb/u2.Wilq', 'CLIENTE', TRUE
FROM clientes WHERE identificacion = 'TEST-TRANSFER-01'
AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'mlopez');
INSERT INTO usuarios (id_cliente, username, password_hash, rol, activo)
SELECT id_cliente, 'candrade', '$2a$12$Ue1feiE6tp1gWNaaaK59Wuqs6WiBLxlFOXMR.v.3mPovb/u2.Wilq', 'CLIENTE', TRUE
FROM clientes WHERE identificacion = 'TEST-TRANSFER-02'
AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'candrade');
INSERT INTO usuarios (id_cliente, username, password_hash, rol, activo)
SELECT id_cliente, 'atorres', '$2a$12$Ue1feiE6tp1gWNaaaK59Wuqs6WiBLxlFOXMR.v.3mPovb/u2.Wilq', 'CLIENTE', TRUE
FROM clientes WHERE identificacion = 'TEST-TRANSFER-03'
AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'atorres');

INSERT INTO cuentas (id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
SELECT id_cliente, '22000100001', 'AHORROS', 1200.00, 'USD', 'ACTIVA'
FROM clientes WHERE identificacion = 'TEST-TRANSFER-01'
AND NOT EXISTS (SELECT 1 FROM cuentas WHERE numero_cuenta = '22000100001');
INSERT INTO cuentas (id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
SELECT id_cliente, '22000100002', 'CORRIENTE', 800.00, 'USD', 'ACTIVA'
FROM clientes WHERE identificacion = 'TEST-TRANSFER-02'
AND NOT EXISTS (SELECT 1 FROM cuentas WHERE numero_cuenta = '22000100002');
INSERT INTO cuentas (id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
SELECT id_cliente, '22000100003', 'AHORROS', 1500.00, 'USD', 'ACTIVA'
FROM clientes WHERE identificacion = 'TEST-TRANSFER-03'
AND NOT EXISTS (SELECT 1 FROM cuentas WHERE numero_cuenta = '22000100003');

INSERT INTO movimientos (id_cuenta, tipo, valor, descripcion, saldo_resultante)
SELECT c.id_cuenta, 'DEPOSITO', c.saldo, 'Saldo inicial de prueba para transferencias', c.saldo
FROM cuentas c JOIN clientes cl ON cl.id_cliente = c.id_cliente
WHERE (c.numero_cuenta, cl.identificacion, c.saldo) IN (
    ('22000100001', 'TEST-TRANSFER-01', 1200.00),
    ('22000100002', 'TEST-TRANSFER-02', 800.00),
    ('22000100003', 'TEST-TRANSFER-03', 1500.00)
)
AND NOT EXISTS (SELECT 1 FROM movimientos m WHERE m.id_cuenta = c.id_cuenta);
COMMIT;
