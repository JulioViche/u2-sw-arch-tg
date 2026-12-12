-- =============================================================================
-- Extensión Mashup EurekaBank (SQL Server) - Unidad 2
-- Módulos: Agencias (geolocalización y rutas) y pagos con códigos QR.
-- Idempotente: se puede ejecutar varias veces; también repara datos ya cargados.
-- Guardar y ejecutar como UTF-8 (sqlcmd -f 65001) para conservar las tildes.
-- =============================================================================

USE [EurekaBankGR09];
GO

IF OBJECT_ID('dbo.Agencia', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.Agencia (
        int_agenid        INT IDENTITY(1,1) PRIMARY KEY,
        chr_agencodigo    VARCHAR(15) NOT NULL UNIQUE,
        vch_agennombre    VARCHAR(100) NOT NULL,
        vch_agendireccion VARCHAR(200) NOT NULL,
        vch_agenciudad    VARCHAR(80) NOT NULL,
        vch_agenprovincia VARCHAR(80) NOT NULL,
        vch_agentelefono  VARCHAR(20) NULL,
        vch_agencorreo    VARCHAR(120) NULL,
        dec_agenlatitud   DECIMAL(10,7) NOT NULL,
        dec_agenlongitud  DECIMAL(10,7) NOT NULL,
        vch_agenhorario   VARCHAR(150) NULL,
        vch_agenservicios VARCHAR(500) NULL,
        vch_agenestado    VARCHAR(20) NOT NULL DEFAULT 'ACTIVA',
        dtt_agenregistro  DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT chk_agencia_estado CHECK (vch_agenestado IN ('ACTIVA', 'INACTIVA'))
    );
END;
GO

IF OBJECT_ID('dbo.Establecimiento', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.Establecimiento (
        int_estid         INT IDENTITY(1,1) PRIMARY KEY,
        vch_estnombre     VARCHAR(120) NOT NULL,
        vch_estruc        VARCHAR(20) NOT NULL UNIQUE,
        vch_estdireccion  VARCHAR(200) NOT NULL,
        vch_esttelefono   VARCHAR(20) NULL,
        vch_estcorreo     VARCHAR(120) NULL,
        chr_cuencodigo    CHAR(8) NOT NULL UNIQUE,
        vch_estestado     VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
        dtt_estcreacion   DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT fk_establecimiento_cuenta
            FOREIGN KEY (chr_cuencodigo) REFERENCES dbo.Cuenta (chr_cuencodigo),
        CONSTRAINT chk_establecimiento_estado CHECK (vch_estestado IN ('ACTIVO', 'INACTIVO'))
    );
END;
GO

IF OBJECT_ID('dbo.CodigoQR', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CodigoQR (
        int_qrid          INT IDENTITY(1,1) PRIMARY KEY,
        int_estid         INT NOT NULL,
        chr_qrtoken       CHAR(36) NOT NULL UNIQUE,
        vch_qrestado      VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
        dtt_qrcreacion    DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        dtt_qrexpiracion  DATETIME2 NULL,
        CONSTRAINT fk_qr_establecimiento
            FOREIGN KEY (int_estid) REFERENCES dbo.Establecimiento (int_estid),
        CONSTRAINT chk_qr_estado CHECK (vch_qrestado IN ('ACTIVO', 'INACTIVO', 'EXPIRADO'))
    );
END;
GO

IF OBJECT_ID('dbo.PagoQR', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.PagoQR (
        int_pagoid           INT IDENTITY(1,1) PRIMARY KEY,
        vch_pagoreferencia   VARCHAR(50) NOT NULL UNIQUE,
        chr_cliecodigo       CHAR(5) NOT NULL,
        chr_cuenorigen       CHAR(8) NOT NULL,
        int_estid            INT NOT NULL,
        int_qrid             INT NOT NULL,
        dec_pagoimporte      DECIMAL(12,2) NOT NULL,
        vch_pagomoneda       VARCHAR(3) NOT NULL DEFAULT 'USD',
        vch_pagoestado       VARCHAR(20) NOT NULL DEFAULT 'PAGADO',
        vch_pagoidempotencia VARCHAR(64) NOT NULL UNIQUE,
        dtt_pagofecha        DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT fk_pago_cliente
            FOREIGN KEY (chr_cliecodigo) REFERENCES dbo.Cliente (chr_cliecodigo),
        CONSTRAINT fk_pago_cuenta
            FOREIGN KEY (chr_cuenorigen) REFERENCES dbo.Cuenta (chr_cuencodigo),
        CONSTRAINT fk_pago_establecimiento
            FOREIGN KEY (int_estid) REFERENCES dbo.Establecimiento (int_estid),
        CONSTRAINT fk_pago_qr
            FOREIGN KEY (int_qrid) REFERENCES dbo.CodigoQR (int_qrid),
        CONSTRAINT chk_pago_importe CHECK (dec_pagoimporte > 0),
        CONSTRAINT chk_pago_estado CHECK (vch_pagoestado IN ('PENDIENTE', 'PAGADO', 'ANULADO'))
    );
END;
GO

-- Agencias: MERGE para insertar o corregir (versiones previas del script dejaron tildes mal codificadas).
MERGE dbo.Agencia AS t
USING (VALUES
    ('AGE001', 'Agencia EurekaBank Centro', 'Av. Venezuela N5-10 y Chile, Centro de Quito', 'Quito', 'Pichincha', '022345678', 'centro@eurekabank.com', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE002', 'Agencia EurekaBank Norte', 'Av. Amazonas N34-451 y Atahualpa, Sector Norte', 'Quito', 'Pichincha', '022345679', 'norte@eurekabank.com', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, atención al cliente', 'ACTIVA'),
    ('AGE003', 'Agencia EurekaBank Valle', 'Av. General Rumiñahui e Isla Genovesa, Valle de Los Chillos', 'Quito', 'Pichincha', '022345680', 'valle@eurekabank.com', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),
    ('AGE004', 'Agencia EurekaBank Cumbayá', 'Av. Interoceánica Km 12 y Pampite', 'Quito', 'Pichincha', '022345681', 'cumbaya@eurekabank.com', -0.2036100, -78.4319400, 'Lunes a sábado 09:00-16:00', 'Cajeros, depósitos, retiros, inversiones', 'ACTIVA'),
    ('AGE005', 'Agencia EurekaBank Guayaquil Centro', 'Av. 9 de Octubre 420 y Chile', 'Guayaquil', 'Guayas', '042345682', 'guayaquil@eurekabank.com', -2.1924200, -79.8837100, 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, comercio exterior', 'ACTIVA'),
    ('AGE006', 'Agencia EurekaBank Sur (Mantenimiento)', 'Av. Maldonado S15-20', 'Quito', 'Pichincha', '022345683', 'sur@eurekabank.com', -0.2650000, -78.5400000, 'Cerrada temporalmente', 'Sin atención temporal', 'INACTIVA')
) AS s (codigo, nombre, direccion, ciudad, provincia, telefono, correo, latitud, longitud, horario, servicios, estado)
ON t.chr_agencodigo = s.codigo
WHEN MATCHED THEN UPDATE SET
    vch_agennombre = s.nombre, vch_agendireccion = s.direccion, vch_agenciudad = s.ciudad,
    vch_agenprovincia = s.provincia, vch_agentelefono = s.telefono, vch_agencorreo = s.correo,
    dec_agenlatitud = s.latitud, dec_agenlongitud = s.longitud, vch_agenhorario = s.horario,
    vch_agenservicios = s.servicios, vch_agenestado = s.estado
WHEN NOT MATCHED THEN INSERT (chr_agencodigo, vch_agennombre, vch_agendireccion, vch_agenciudad, vch_agenprovincia,
    vch_agentelefono, vch_agencorreo, dec_agenlatitud, dec_agenlongitud, vch_agenhorario, vch_agenservicios, vch_agenestado)
    VALUES (s.codigo, s.nombre, s.direccion, s.ciudad, s.provincia, s.telefono, s.correo, s.latitud, s.longitud,
            s.horario, s.servicios, s.estado);
GO

-- El comercio es un cliente propio con su propia cuenta en dólares (USD, moneda '02', la de Ecuador):
-- los pagos QR no pueden acreditarse en la cuenta de un cliente particular ni en otra moneda.
IF NOT EXISTS (SELECT 1 FROM dbo.Cliente WHERE chr_cliecodigo = '00021')
    INSERT INTO dbo.Cliente (chr_cliecodigo, vch_cliepaterno, vch_cliematerno, vch_clienombre, chr_cliedni,
        vch_clieciudad, vch_cliedireccion, vch_clietelefono, vch_clieemail)
    VALUES ('00021', 'LOS ANDES', 'COMERCIAL', 'SUPERMERCADO', '99999901', 'QUITO',
        'AV. PRINCIPAL Y CALLE CENTRAL', '022345678', 'pagos@losandes.example');
UPDATE dbo.Contador SET int_contitem = 21 WHERE vch_conttabla = 'Cliente' AND int_contitem < 21;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00400001')
    INSERT INTO dbo.Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo,
        dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
    VALUES ('00400001', '02', '004', '0001', '00021', 0.00, GETDATE(), 'ACTIVO', 0, '123456');
UPDATE dbo.Sucursal SET int_sucucontcuenta = 1 WHERE chr_sucucodigo = '004' AND int_sucucontcuenta < 1;
GO

-- Bases ya migradas con la cuenta en soles: pasarla a dólares solo si aún no tiene movimientos ni saldo.
UPDATE dbo.Cuenta SET chr_monecodigo = '02'
WHERE chr_cuencodigo = '00400001' AND chr_monecodigo <> '02' AND int_cuencontmov = 0 AND dec_cuensaldo = 0;
GO

-- Si 00400001 ya tenía pagos en soles no se convierte (cambiaría el valor de su historial): el comercio
-- pasa a cobrar en la cuenta nueva 00400002 en dólares y 00400001 conserva su saldo y movimientos.
IF NOT EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00400002')
   AND EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00400001' AND chr_monecodigo <> '02')
    INSERT INTO dbo.Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo,
        dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
    VALUES ('00400002', '02', '004', '0001', '00021', 0.00, GETDATE(), 'ACTIVO', 0, '123456');
UPDATE dbo.Sucursal SET int_sucucontcuenta = 2
WHERE chr_sucucodigo = '004' AND int_sucucontcuenta < 2 AND EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00400002');
GO

-- Cuenta en dólares 00900001 del cliente 00001 (datos de prueba de cuentas en dos monedas).
IF NOT EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00900001')
    INSERT INTO dbo.Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo,
        dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
    VALUES ('00900001', '02', '001', '0001', '00001', 1000.00, GETDATE(), 'ACTIVO', 0, '123456');
GO

MERGE dbo.Establecimiento AS t
USING (VALUES ('Supermercado Los Andes', '1799999999001', 'Av. Principal y Calle Central', '022345678',
               'pagos@losandes.example', '00400001', 'ACTIVO'))
    AS s (nombre, ruc, direccion, telefono, correo, cuenta, estado)
ON t.vch_estruc = s.ruc
WHEN MATCHED THEN UPDATE SET chr_cuencodigo = s.cuenta
WHEN NOT MATCHED THEN INSERT (vch_estnombre, vch_estruc, vch_estdireccion, vch_esttelefono, vch_estcorreo, chr_cuencodigo, vch_estestado)
    VALUES (s.nombre, s.ruc, s.direccion, s.telefono, s.correo, s.cuenta, s.estado);
GO

-- El comercio cobra en dólares: usa 00400002 cuando 00400001 quedó en soles.
UPDATE dbo.Establecimiento SET chr_cuencodigo = '00400002'
WHERE vch_estruc = '1799999999001' AND chr_cuencodigo = '00400001'
  AND EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00400002' AND chr_monecodigo = '02');
GO

IF NOT EXISTS (SELECT 1 FROM dbo.CodigoQR WHERE chr_qrtoken = 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0')
BEGIN
    DECLARE @estId INT = (SELECT TOP 1 int_estid FROM dbo.Establecimiento WHERE vch_estruc = '1799999999001');
    INSERT INTO dbo.CodigoQR (int_estid, chr_qrtoken, vch_qrestado, dtt_qrexpiracion)
    VALUES (@estId, 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', NULL);
END;
GO

-- =============================================================================
-- Solicitudes de pago QR (QR dinámico): el comercio fija el importe en el servidor,
-- la solicitud vence a los 10 minutos y solo puede pagarse una vez (RQ02, RQ08, RQ12).
-- =============================================================================
IF OBJECT_ID('dbo.SolicitudPagoQR', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.SolicitudPagoQR (
        int_solid          INT IDENTITY(1,1) PRIMARY KEY,
        chr_soltoken       CHAR(64) NOT NULL UNIQUE,
        int_estid          INT NOT NULL,
        dec_solimporte     DECIMAL(12,2) NOT NULL,
        vch_solmoneda      VARCHAR(3) NOT NULL,
        dtt_solcreacion    DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        dtt_solexpiracion  DATETIME2 NOT NULL,
        bit_solpagada      BIT NOT NULL DEFAULT 0,
        int_pagoid         INT NULL,
        CONSTRAINT fk_solicitud_establecimiento
            FOREIGN KEY (int_estid) REFERENCES dbo.Establecimiento (int_estid),
        CONSTRAINT fk_solicitud_pago
            FOREIGN KEY (int_pagoid) REFERENCES dbo.PagoQR (int_pagoid),
        CONSTRAINT chk_solicitud_importe CHECK (dec_solimporte > 0)
    );
END;
GO

-- Un pago se hace con el QR fijo del comercio o con una solicitud: int_qrid deja de ser obligatorio.
IF COL_LENGTH('dbo.PagoQR', 'int_solid') IS NULL
    ALTER TABLE dbo.PagoQR ADD int_solid INT NULL
        CONSTRAINT fk_pago_solicitud FOREIGN KEY REFERENCES dbo.SolicitudPagoQR (int_solid);
GO
IF EXISTS (SELECT 1 FROM sys.columns WHERE object_id = OBJECT_ID('dbo.PagoQR') AND name = 'int_qrid' AND is_nullable = 0)
    ALTER TABLE dbo.PagoQR ALTER COLUMN int_qrid INT NULL;
GO
