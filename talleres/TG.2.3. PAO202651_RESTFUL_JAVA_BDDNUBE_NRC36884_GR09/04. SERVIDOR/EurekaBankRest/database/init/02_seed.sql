-- ============================================================================
-- Datos semilla de prueba para EurekaBank Mashup
-- Credenciales de prueba:
--   Cliente: jperez / Eureka123!
--   Admin:   admin  / Admin123!
-- ============================================================================

SET NAMES utf8mb4;

USE java_restful_nube;

-- 1. Clientes (Personal, Titular Comercial y Administrador)
INSERT INTO clientes (id_cliente, identificacion, nombre, apellido, correo, telefono)
VALUES
    (1, '1712345678', 'Juan', 'Pérez', 'juan@gmail.com', '0991234567'),
    (2, '1799999999001', 'Supermercado', 'Los Andes', 'pagos@losandes.example', '022345678'),
    (3, '1700000001', 'Administrador', 'EurekaBank', 'admin@eurekabank.com', '022000001');

-- 2. Usuarios con hash BCrypt real (cost 12)
INSERT INTO usuarios (id_usuario, id_cliente, username, password_hash, rol, activo)
VALUES
    (1, 1, 'jperez', '$2a$12$Ue1feiE6tp1gWNaaaK59Wuqs6WiBLxlFOXMR.v.3mPovb/u2.Wilq', 'CLIENTE', TRUE),
    (2, 3, 'admin',  '$2a$12$e5..rKd6UJW4FYeyqH5Bguylu3xwJTclslFLv0oSMQLaC6IvjvBIS', 'ADMIN',   TRUE);

-- 3. Cuentas bancarias (cliente personal y cuenta comercial receptora)
INSERT INTO cuentas (id_cuenta, id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
VALUES
    (1, 1, '22000012345', 'AHORROS',   2500.00, 'USD', 'ACTIVA'),
    (2, 1, '22000099999', 'CORRIENTE',  400.00, 'USD', 'INACTIVA'),
    (3, 2, '99000012345', 'COMERCIAL', 1000.00, 'USD', 'ACTIVA');

-- 4. Movimientos iniciales
INSERT INTO movimientos (id_cuenta, tipo, valor, descripcion, saldo_resultante)
VALUES
    (1, 'DEPOSITO', 2500.00, 'Depósito inicial de prueba', 2500.00),
    (3, 'DEPOSITO', 1000.00, 'Saldo inicial cuenta comercial', 1000.00);

-- 5. Establecimiento comercial (Modulo Pagos QR)
INSERT INTO establecimientos (id_establecimiento, nombre, ruc, direccion, telefono, correo, id_cuenta_receptora, estado)
VALUES
    (1, 'Supermercado Los Andes', '1799999999001', 'Av. Principal y Calle Central', '022345678', 'pagos@losandes.example', 3, 'ACTIVO');

-- 6. Codigo QR activo inicial (contenido: EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0)
INSERT INTO codigos_qr (id_qr, id_establecimiento, token, estado, fecha_expiracion)
VALUES
    (1, 1, 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', NULL);

-- 7. Agencias bancarias en Ecuador (5 activas + 1 inactiva para pruebas MAP04)
INSERT INTO agencias (codigo, nombre, direccion, ciudad, provincia, telefono, correo, latitud, longitud, horario, servicios, estado)
VALUES
    ('AGE001', 'Agencia EurekaBank Centro', 'Av. Venezuela N5-10 y Chile, Centro de Quito', 'Quito', 'Pichincha', '022345678', 'centro@eurekabank.com', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE002', 'Agencia EurekaBank Norte', 'Av. Amazonas N34-451 y Atahualpa, Sector Norte', 'Quito', 'Pichincha', '022345679', 'norte@eurekabank.com', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, atención al cliente', 'ACTIVA'),
    ('AGE003', 'Agencia EurekaBank Valle', 'Av. General Rumiñahui y Isla Genovesa, Valle de Los Chillos', 'Quito', 'Pichincha', '022345680', 'valle@eurekabank.com', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE004', 'Agencia EurekaBank Cumbayá', 'Av. Interoceánica Km 12 y Pampite', 'Quito', 'Pichincha', '022345681', 'cumbaya@eurekabank.com', -0.2036100, -78.4319400, 'Lunes a sábado 09:00-16:00', 'Cajeros, depósitos, retiros, inversiones', 'ACTIVA'),
    ('AGE005', 'Agencia EurekaBank Guayaquil Centro', 'Av. 9 de Octubre 420 y Chile', 'Guayaquil', 'Guayas', '042345682', 'guayaquil@eurekabank.com', -2.1924200, -79.8837100, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, comercio exterior', 'ACTIVA'),
    ('AGE006', 'Agencia EurekaBank Sur (Mantenimiento)', 'Av. Maldonado S15-20', 'Quito', 'Pichincha', '022345683', 'sur@eurekabank.com', -0.2650000, -78.5400000, 'Cerrada temporalmente', 'Sin atención temporal', 'INACTIVA');
