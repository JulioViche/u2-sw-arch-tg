USE [dotnet_restful_nube];
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO
IF COL_LENGTH(N'dbo.Cuenta', N'tipo_movil') IS NULL
    ALTER TABLE dbo.Cuenta ADD tipo_movil varchar(12) NOT NULL CONSTRAINT DF_Cuenta_TipoMovil DEFAULT 'AHORROS';
GO
IF COL_LENGTH(N'dbo.Cuenta', N'clave_apertura') IS NULL
    ALTER TABLE dbo.Cuenta ADD clave_apertura uniqueidentifier NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Cuenta') AND name=N'UQ_Cuenta_Apertura')
    CREATE UNIQUE INDEX UQ_Cuenta_Apertura ON dbo.Cuenta(chr_cliecodigo, clave_apertura) WHERE clave_apertura IS NOT NULL;
GO
IF COL_LENGTH(N'dbo.Sucursal',N'latitud') IS NULL
    ALTER TABLE dbo.Sucursal ADD latitud decimal(9,6) NULL, longitud decimal(9,6) NULL;
GO
UPDATE s SET latitud=p.latitud, longitud=p.longitud
FROM dbo.Sucursal s JOIN (VALUES ('001',-6.7714,-79.8409),('002',-8.1116,-79.0287),
    ('003',-11.9900,-77.0700),('004',-12.1200,-77.0330),('005',-16.3988,-71.5350),
    ('006',-13.5170,-71.9785),('007',-5.1945,-80.6328)) p(codigo,latitud,longitud)
ON s.chr_sucucodigo=p.codigo WHERE s.latitud IS NULL AND s.longitud IS NULL;
GO
IF COL_LENGTH(N'dbo.Credenciales',N'rol_movil') IS NULL
    ALTER TABLE dbo.Credenciales ADD rol_movil varchar(10) NOT NULL CONSTRAINT DF_Credenciales_Rol DEFAULT 'CLIENTE';
GO
IF OBJECT_ID(N'dbo.ComercioQr', N'U') IS NULL
CREATE TABLE dbo.ComercioQr (
    id bigint IDENTITY PRIMARY KEY,
    nombre nvarchar(100) NOT NULL,
    ruc varchar(20) NOT NULL UNIQUE,
    direccion nvarchar(150) NOT NULL,
    cuenta char(8) NOT NULL REFERENCES dbo.Cuenta(chr_cuencodigo),
    activo bit NOT NULL DEFAULT 1
);
GO
IF OBJECT_ID(N'dbo.CodigoQr', N'U') IS NULL
CREATE TABLE dbo.CodigoQr (
    id bigint IDENTITY PRIMARY KEY,
    comercio bigint NOT NULL REFERENCES dbo.ComercioQr(id),
    token uniqueidentifier NOT NULL UNIQUE,
    vence datetime2 NOT NULL
);
GO
IF OBJECT_ID(N'dbo.PagoQr', N'U') IS NULL
CREATE TABLE dbo.PagoQr (
    referencia uniqueidentifier PRIMARY KEY,
    cliente char(5) NOT NULL REFERENCES dbo.Cliente(chr_cliecodigo),
    clave uniqueidentifier NOT NULL,
    codigo bigint NOT NULL REFERENCES dbo.CodigoQr(id),
    origen char(8) NOT NULL REFERENCES dbo.Cuenta(chr_cuencodigo),
    destino char(8) NOT NULL REFERENCES dbo.Cuenta(chr_cuencodigo),
    importe decimal(12,2) NOT NULL CHECK (importe>0),
    fecha datetime2 NOT NULL DEFAULT SYSUTCDATETIME(),
    anulado bit NOT NULL DEFAULT 0,
    CONSTRAINT UQ_PagoQr_ClienteClave UNIQUE (cliente, clave)
);
GO
CREATE OR ALTER PROCEDURE dbo.EurekaPagoQr
    @cliente char(5), @referencia uniqueidentifier = NULL, @origen char(8) = NULL,
    @token uniqueidentifier = NULL, @importe decimal(12,2) = NULL, @clave uniqueidentifier = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    BEGIN TRAN;
    DECLARE @destino char(8), @codigo bigint, @anulado bit, @reversa bit = 0,
            @anterior uniqueidentifier, @prevOrigen char(8), @prevImporte decimal(12,2), @prevCodigo bigint;
    IF @referencia IS NULL
    BEGIN
        SELECT @codigo=q.id,@destino=c.cuenta FROM dbo.CodigoQr q JOIN dbo.ComercioQr c ON c.id=q.comercio
        WHERE q.token=@token AND c.activo=1;
        SELECT @anterior=referencia,@prevOrigen=origen,@prevImporte=importe,@prevCodigo=codigo
        FROM dbo.PagoQr WITH (UPDLOCK,HOLDLOCK) WHERE cliente=@cliente AND clave=@clave;
        IF @anterior IS NOT NULL
        BEGIN
            IF @prevOrigen<>@origen OR @prevImporte<>@importe OR @prevCodigo<>ISNULL(@codigo,0)
                THROW 51001, 'La clave ya tiene otro pago.', 1;
            COMMIT;
            SELECT @anterior;
            RETURN;
        END;
        IF @codigo IS NULL OR NOT EXISTS (SELECT 1 FROM dbo.CodigoQr WHERE id=@codigo AND vence>SYSUTCDATETIME())
            THROW 51001, 'QR inválido o vencido.', 1;
        SET @referencia=NEWID();
    END
    ELSE
    BEGIN
        SET @reversa=1;
        SELECT @origen=origen,@destino=destino,@importe=importe,@anulado=anulado
        FROM dbo.PagoQr WITH (UPDLOCK,HOLDLOCK) WHERE referencia=@referencia AND cliente=@cliente;
        IF @anulado IS NULL THROW 51001, 'Pago no disponible.', 1;
        IF @anulado=1 BEGIN COMMIT; SELECT @referencia; RETURN; END;
    END;
    IF @origen=@destino OR @importe IS NULL OR @importe<=0 THROW 51001, 'Pago inválido.', 1;

    DECLARE @primera char(8)=CASE WHEN @origen<@destino THEN @origen ELSE @destino END,
            @segunda char(8)=CASE WHEN @origen<@destino THEN @destino ELSE @origen END,
            @bloqueada char(8);
    SELECT @bloqueada=chr_cuencodigo FROM dbo.Cuenta WITH (UPDLOCK,HOLDLOCK) WHERE chr_cuencodigo=@primera;
    SELECT @bloqueada=chr_cuencodigo FROM dbo.Cuenta WITH (UPDLOCK,HOLDLOCK) WHERE chr_cuencodigo=@segunda;
    IF NOT EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo=@origen AND chr_cliecodigo=@cliente
                  AND chr_monecodigo='02' AND vch_cuenestado='ACTIVO') OR
       NOT EXISTS (SELECT 1 FROM dbo.Cuenta WHERE chr_cuencodigo=@destino AND chr_monecodigo='02' AND vch_cuenestado='ACTIVO')
        THROW 51001, 'Cuenta de pago no disponible.', 1;
    DECLARE @debito char(8)=CASE WHEN @reversa=1 THEN @destino ELSE @origen END,
            @credito char(8)=CASE WHEN @reversa=1 THEN @origen ELSE @destino END;
    UPDATE dbo.Cuenta SET dec_cuensaldo=dec_cuensaldo-@importe WHERE chr_cuencodigo=@debito AND dec_cuensaldo>=@importe;
    IF @@ROWCOUNT<>1 THROW 51001, 'Saldo insuficiente.', 1;
    UPDATE dbo.Cuenta SET dec_cuensaldo=dec_cuensaldo+@importe WHERE chr_cuencodigo=@credito;
    INSERT dbo.Movimiento(chr_cuencodigo,int_movinumero,dtt_movifecha,chr_emplcodigo,chr_tipocodigo,dec_moviimporte,chr_cuenreferencia)
    SELECT @debito,ISNULL(MAX(int_movinumero),0)+1,CONVERT(date,SYSUTCDATETIME()),'9999','009',@importe,@credito
    FROM dbo.Movimiento WHERE chr_cuencodigo=@debito;
    INSERT dbo.Movimiento(chr_cuencodigo,int_movinumero,dtt_movifecha,chr_emplcodigo,chr_tipocodigo,dec_moviimporte,chr_cuenreferencia)
    SELECT @credito,ISNULL(MAX(int_movinumero),0)+1,CONVERT(date,SYSUTCDATETIME()),'9999','008',@importe,@debito
    FROM dbo.Movimiento WHERE chr_cuencodigo=@credito;
    UPDATE dbo.Cuenta SET int_cuencontmov=(SELECT MAX(m.int_movinumero) FROM dbo.Movimiento m WHERE m.chr_cuencodigo=Cuenta.chr_cuencodigo)
    WHERE chr_cuencodigo IN (@debito,@credito);
    IF @reversa=1 UPDATE dbo.PagoQr SET anulado=1 WHERE referencia=@referencia;
    ELSE INSERT dbo.PagoQr(referencia,cliente,clave,codigo,origen,destino,importe)
         VALUES (@referencia,@cliente,@clave,@codigo,@origen,@destino,@importe);
    COMMIT;
    SELECT @referencia;
END;
GO

-- Mashup: comercio y código QR de prueba (mismos datos que el Mashup Java).
IF NOT EXISTS (SELECT 1 FROM dbo.ComercioQr WHERE ruc='1799999999001')
    INSERT dbo.ComercioQr(nombre,ruc,direccion,cuenta)
    VALUES (N'Supermercado Los Andes','1799999999001',N'Av. Principal y Calle Central','00200003');
GO
IF NOT EXISTS (SELECT 1 FROM dbo.CodigoQr WHERE token='a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0')
    INSERT dbo.CodigoQr(comercio,token,vence)
    SELECT id,'a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0','2027-12-31' FROM dbo.ComercioQr WHERE ruc='1799999999001';
GO
-- Usuario de la API en la nube: pagos QR por procedimiento almacenado.
IF DATABASE_PRINCIPAL_ID(N'eureka_dotnet_rest') IS NOT NULL GRANT EXECUTE ON OBJECT::dbo.EurekaPagoQr TO [eureka_dotnet_rest];
GO
