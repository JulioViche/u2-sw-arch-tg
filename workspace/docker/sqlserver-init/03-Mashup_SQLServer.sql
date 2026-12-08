-- =============================================================================
-- ExtensiÃ³n Mashup EurekaBank (SQL Server) - Unidad 2
-- MÃ³dulos: Agencias (GeolocalizaciÃ³n / Rutas) y Pagos con CÃ³digos QR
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

-- Datos semilla de Agencias
IF NOT EXISTS (SELECT 1 FROM dbo.Agencia WHERE chr_agencodigo = 'AGE001')
BEGIN
    INSERT INTO dbo.Agencia (chr_agencodigo, vch_agennombre, vch_agendireccion, vch_agenciudad, vch_agenprovincia, vch_agentelefono, vch_agencorreo, dec_agenlatitud, dec_agenlongitud, vch_agenhorario, vch_agenservicios, vch_agenestado)
    VALUES
        ('AGE001', 'Agencia EurekaBank Centro', 'Av. Venezuela N5-10 y Chile, Centro de Quito', 'Quito', 'Pichincha', '022345678', 'centro@eurekabank.com', -0.2201640, -78.5123270, 'Lunes a viernes 09:00-17:00', 'Cajeros, depÃ³sitos, retiros, crÃ©ditos', 'ACTIVA'),
        ('AGE002', 'Agencia EurekaBank Norte', 'Av. Amazonas N34-451 y Atahualpa, Sector Norte', 'Quito', 'Pichincha', '022345679', 'norte@eurekabank.com', -0.1518200, -78.4841200, 'Lunes a viernes 09:00-17:00', 'Cajeros, depÃ³sitos, retiros, atenciÃ³n al cliente', 'ACTIVA'),
        ('AGE003', 'Agencia EurekaBank Valle', 'Av. General RumiÃ±ahui e Isla Genovesa, Valle de Los Chillos', 'Quito', 'Pichincha', '022345680', 'valle@eurekabank.com', -0.2920000, -78.4590000, 'Lunes a viernes 09:00-17:00', 'Cajeros, depÃ³sitos, retiros, crÃ©ditos', 'ACTIVA'),
        ('AGE004', 'Agencia EurekaBank CumbayÃ¡', 'Av. InteroceÃ¡nica Km 12 y Pampite', 'Quito', 'Pichincha', '022345681', 'cumbaya@eurekabank.com', -0.2036100, -78.4319400, 'Lunes a sÃ¡bado 09:00-16:00', 'Cajeros, depÃ³sitos, retiros, inversiones', 'ACTIVA'),
        ('AGE005', 'Agencia EurekaBank Guayaquil Centro', 'Av. 9 de Octubre 420 y Chile', 'Guayaquil', 'Guayas', '042345682', 'guayaquil@eurekabank.com', -2.1924200, -79.8837100, 'Lunes a viernes 09:00-17:00', 'Cajeros, depÃ³sitos, retiros, comercio exterior', 'ACTIVA'),
        ('AGE006', 'Agencia EurekaBank Sur (Mantenimiento)', 'Av. Maldonado S15-20', 'Quito', 'Pichincha', '022345683', 'sur@eurekabank.com', -0.2650000, -78.5400000, 'Cerrada temporalmente', 'Sin atenciÃ³n temporal', 'INACTIVA');
END;
GO

-- Cuenta receptora comercial y Establecimiento + QR de prueba
IF NOT EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo = '00900001')
BEGIN
    INSERT INTO dbo.Cuenta (chr_cuencodigo, chr_monecodigo, chr_sucucodigo, chr_emplcreacuenta, chr_cliecodigo, dec_cuensaldo, dtt_cuenfechacreacion, vch_cuenestado, int_cuencontmov, chr_cuenclave)
    VALUES ('00900001', '02', '001', '0001', '00001', 1000.00, GETDATE(), 'ACTIVO', 0, '123456');
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Establecimiento WHERE vch_estruc = '1799999999001')
BEGIN
    INSERT INTO dbo.Establecimiento (vch_estnombre, vch_estruc, vch_estdireccion, vch_esttelefono, vch_estcorreo, chr_cuencodigo, vch_estestado)
    VALUES ('Supermercado Los Andes', '1799999999001', 'Av. Principal y Calle Central', '022345678', 'pagos@losandes.example', '00900001', 'ACTIVO');
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.CodigoQR WHERE chr_qrtoken = 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0')
BEGIN
    DECLARE @estId INT = (SELECT TOP 1 int_estid FROM dbo.Establecimiento WHERE vch_estruc = '1799999999001');
    INSERT INTO dbo.CodigoQR (int_estid, chr_qrtoken, vch_qrestado, dtt_qrexpiracion)
    VALUES (@estId, 'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0', 'ACTIVO', NULL);
END;
GO

