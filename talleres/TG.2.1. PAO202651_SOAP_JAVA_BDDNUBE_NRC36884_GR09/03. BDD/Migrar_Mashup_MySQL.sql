-- =============================================================================
-- Extensión Mashup EurekaBank (MySQL) - Unidad 2
-- Módulos: Agencias (Geolocalización / Rutas) y Pagos con Códigos QR
-- =============================================================================

USE eurekabank_gr09;
-- Ejecutar con: mysql --default-character-set=utf8mb4 (si no, las tildes se guardan corruptas).
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS Agencia (
    int_agenid          INT AUTO_INCREMENT PRIMARY KEY,
    chr_agencodigo      VARCHAR(15) NOT NULL UNIQUE,
    vch_agennombre      VARCHAR(100) NOT NULL,
    vch_agendireccion   VARCHAR(200) NOT NULL,
    vch_agenciudad      VARCHAR(80) NOT NULL,
    vch_agenprovincia   VARCHAR(80) NOT NULL,
    vch_agentelefono    VARCHAR(20) NULL,
    vch_agencorreo      VARCHAR(120) NULL,
    dec_agenlatitud     DECIMAL(10,7) NOT NULL,
    dec_agenlongitud    DECIMAL(10,7) NOT NULL,
    vch_agenhorario     VARCHAR(150) NULL,
    vch_agenservicios   VARCHAR(500) NULL,
    vch_agenestado      VARCHAR(20) NOT NULL DEFAULT 'ACTIVA',
    dtt_agenregistro    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_agencia_estado CHECK (vch_agenestado IN ('ACTIVA', 'INACTIVA'))
) ENGINE = INNODB;

CREATE TABLE IF NOT EXISTS Establecimiento (
    int_estid           INT AUTO_INCREMENT PRIMARY KEY,
    vch_estnombre       VARCHAR(120) NOT NULL,
    vch_estruc          VARCHAR(20) NOT NULL UNIQUE,
    vch_estdireccion    VARCHAR(200) NOT NULL,
    vch_esttelefono     VARCHAR(20) NULL,
    vch_estcorreo       VARCHAR(120) NULL,
    chr_cuencodigo      CHAR(8) NOT NULL UNIQUE,
    vch_estestado       VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    dtt_estcreacion     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_establecimiento_cuenta
        FOREIGN KEY (chr_cuencodigo) REFERENCES Cuenta (chr_cuencodigo)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_establecimiento_estado CHECK (vch_estestado IN ('ACTIVO', 'INACTIVO'))
) ENGINE = INNODB;

CREATE TABLE IF NOT EXISTS CodigoQR (
    int_qrid            INT AUTO_INCREMENT PRIMARY KEY,
    int_estid           INT NOT NULL,
    chr_qrtoken         CHAR(36) NOT NULL UNIQUE,
    vch_qrestado        VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    dtt_qrcreacion      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    dtt_qrexpiracion    DATETIME NULL,
    CONSTRAINT fk_qr_establecimiento
        FOREIGN KEY (int_estid) REFERENCES Establecimiento (int_estid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_qr_estado CHECK (vch_qrestado IN ('ACTIVO', 'INACTIVO', 'EXPIRADO'))
) ENGINE = INNODB;

CREATE TABLE IF NOT EXISTS PagoQR (
    int_pagoid          INT AUTO_INCREMENT PRIMARY KEY,
    vch_pagoreferencia  VARCHAR(50) NOT NULL UNIQUE,
    chr_cliecodigo      CHAR(5) NOT NULL,
    chr_cuenorigen      CHAR(8) NOT NULL,
    int_estid           INT NOT NULL,
    int_qrid            INT NOT NULL,
    dec_pagoimporte     DECIMAL(12,2) NOT NULL,
    vch_pagomoneda      VARCHAR(3) NOT NULL DEFAULT 'USD',
    vch_pagoestado      VARCHAR(20) NOT NULL DEFAULT 'PAGADO',
    vch_pagoidempotencia VARCHAR(64) NOT NULL UNIQUE,
    dtt_pagofecha       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pago_cliente
        FOREIGN KEY (chr_cliecodigo) REFERENCES Cliente (chr_cliecodigo)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pago_cuenta
        FOREIGN KEY (chr_cuenorigen) REFERENCES Cuenta (chr_cuencodigo)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pago_establecimiento
        FOREIGN KEY (int_estid) REFERENCES Establecimiento (int_estid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pago_qr
        FOREIGN KEY (int_qrid) REFERENCES CodigoQR (int_qrid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_pago_importe CHECK (dec_pagoimporte > 0),
    CONSTRAINT chk_pago_estado CHECK (vch_pagoestado IN ('PENDIENTE', 'PAGADO', 'ANULADO'))
) ENGINE = INNODB;

-- QR dinámico (cobro con importe): el comercio fija el importe en el servidor, la solicitud vence a los
-- 10 minutos y solo puede pagarse una vez (reglas RQ02, RQ08 y RQ12 del taller de pagos QR).
CREATE TABLE IF NOT EXISTS SolicitudPagoQR (
    int_solid           INT AUTO_INCREMENT PRIMARY KEY,
    chr_soltoken        CHAR(64) NOT NULL UNIQUE,
    int_estid           INT NOT NULL,
    dec_solimporte      DECIMAL(12,2) NOT NULL,
    vch_solmoneda       VARCHAR(3) NOT NULL,
    dtt_solcreacion     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    dtt_solexpiracion   DATETIME NOT NULL,
    bit_solpagada       TINYINT(1) NOT NULL DEFAULT 0,
    int_pagoid          INT NULL UNIQUE,
    CONSTRAINT fk_solicitud_establecimiento
        FOREIGN KEY (int_estid) REFERENCES Establecimiento (int_estid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_solicitud_pago
        FOREIGN KEY (int_pagoid) REFERENCES PagoQR (int_pagoid)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_solicitud_importe CHECK (dec_solimporte > 0)
) ENGINE = INNODB;

-- Un pago con QR dinámico no usa un CodigoQR estático.
ALTER TABLE PagoQR MODIFY int_qrid INT NULL;

-- Datos semilla de Agencias (Ecuador)
INSERT INTO Agencia (chr_agencodigo, vch_agennombre, vch_agendireccion, vch_agenciudad, vch_agenprovincia, vch_agentelefono, vch_agencorreo, dec_agenlatitud, dec_agenlongitud, vch_agenhorario, vch_agenservicios, vch_agenestado)
VALUES
    ('AGE001', 'Agencia EurekaBank Centro', 'Av. Venezuela N5-10 y Chile, Centro de Quito', 'Quito', 'Pichincha', '022345678', 'centro@eurekabank.com', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE002', 'Agencia EurekaBank Norte', 'Av. Amazonas N34-451 y Atahualpa, Sector Norte', 'Quito', 'Pichincha', '022345679', 'norte@eurekabank.com', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, atención al cliente', 'ACTIVA'),
    ('AGE003', 'Agencia EurekaBank Valle', 'Av. General Rumiñahui e Isla Genovesa, Valle de Los Chillos', 'Quito', 'Pichincha', '022345680', 'valle@eurekabank.com', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE004', 'Agencia EurekaBank Cumbayá', 'Av. Interoceánica Km 12 y Pampite', 'Quito', 'Pichincha', '022345681', 'cumbaya@eurekabank.com', -0.2036100, -78.4319400, 'Lunes a sábado 09:00-16:00', 'Cajeros, depósitos, retiros, inversiones', 'ACTIVA'),
    ('AGE005', 'Agencia EurekaBank Guayaquil Centro', 'Av. 9 de Octubre 420 y Chile', 'Guayaquil', 'Guayas', '042345682', 'guayaquil@eurekabank.com', -2.1924200, -79.8837100, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, comercio exterior', 'ACTIVA'),
    ('AGE006', 'Agencia EurekaBank Sur (Mantenimiento)', 'Av. Maldonado S15-20', 'Quito', 'Pichincha', '022345683', 'sur@eurekabank.com', -0.2650000, -78.5400000, 'Cerrada temporalmente', 'Sin atención temporal', 'INACTIVA')
AS nueva
ON DUPLICATE KEY UPDATE vch_agennombre = nueva.vch_agennombre, vch_agendireccion = nueva.vch_agendireccion,
    vch_agenhorario = nueva.vch_agenhorario, vch_agenservicios = nueva.vch_agenservicios, vch_agenestado = nueva.vch_agenestado;

-- El comercio es un cliente propio con su propia cuenta en dólares (USD, moneda '02', la de Ecuador):
-- los pagos QR no pueden acreditarse en la cuenta de un cliente particular ni en otra moneda.
INSERT IGNORE INTO Cliente (chr_cliecodigo, vch_cliepaterno, vch_cliematerno, vch_clienombre, chr_cliedni,
    vch_clieciudad, vch_cliedireccion, vch_clietelefono, vch_clieemail)
VALUES ('00021', 'LOS ANDES', 'COMERCIAL', 'SUPERMERCADO', '99999901', 'QUITO',
    'AV. PRINCIPAL Y CALLE CENTRAL', '022345678', 'pagos@losandes.example');
UPDATE Contador SET int_contitem = 21 WHERE vch_conttabla = 'Cliente' AND int_contitem < 21;

INSERT IGNORE INTO Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
VALUES ('00400001', '02', '004', '0001', '00021', 0.00, CURDATE(), 'ACTIVO', 0, '123456');
UPDATE Sucursal SET int_sucucontcuenta = 1 WHERE chr_sucucodigo = '004' AND int_sucucontcuenta < 1;
-- Bases ya migradas con la cuenta en soles: pasarla a dólares solo si aún no tiene movimientos ni saldo.
UPDATE Cuenta SET chr_monecodigo = '02'
WHERE chr_cuencodigo = '00400001' AND chr_monecodigo <> '02' AND int_cuencontmov = 0 AND dec_cuensaldo = 0;
-- Si 00400001 ya tenía pagos en soles no se convierte (cambiaría el valor de su historial): el comercio
-- pasa a cobrar en la cuenta nueva 00400002 en dólares y 00400001 conserva su saldo y movimientos.
INSERT IGNORE INTO Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
SELECT '00400002', '02', '004', '0001', '00021', 0.00, CURDATE(), 'ACTIVO', 0, '123456'
FROM Cuenta WHERE chr_cuencodigo = '00400001' AND chr_monecodigo <> '02';
UPDATE Sucursal SET int_sucucontcuenta = 2
WHERE chr_sucucodigo = '004' AND int_sucucontcuenta < 2 AND EXISTS (SELECT 1 FROM Cuenta WHERE chr_cuencodigo = '00400002');

-- Cuenta en dólares 00900001 del cliente 00001 (datos de prueba de cuentas en dos monedas).
INSERT IGNORE INTO Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
VALUES ('00900001', '02', '001', '0001', '00001', 1000.00, CURDATE(), 'ACTIVO', 0, '123456');

INSERT INTO Establecimiento (int_estid, vch_estnombre, vch_estruc, vch_estdireccion, vch_esttelefono, vch_estcorreo, chr_cuencodigo, vch_estestado)
VALUES (1, 'Supermercado Los Andes', '1799999999001', 'Av. Principal y Calle Central', '022345678', 'pagos@losandes.example', '00400001', 'ACTIVO')
AS nuevo
ON DUPLICATE KEY UPDATE chr_cuencodigo = nuevo.chr_cuencodigo;
-- El comercio cobra en dólares: usa 00400002 cuando 00400001 quedó en soles.
UPDATE Establecimiento e JOIN Cuenta c ON c.chr_cuencodigo = '00400002' AND c.chr_monecodigo = '02'
SET e.chr_cuencodigo = '00400002' WHERE e.int_estid = 1 AND e.chr_cuencodigo = '00400001';

INSERT IGNORE INTO CodigoQR (int_qrid, int_estid, chr_qrtoken, vch_qrestado, dtt_qrexpiracion)
VALUES (1, 1, 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', NULL);
