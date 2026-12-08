USE [dotnet_restful_nube];
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO
-- TG2.4 Mashup: datos de contacto/horario/servicios de agencias (idempotente).
IF COL_LENGTH(N'dbo.Sucursal', N'vch_sucutelefono') IS NULL
    ALTER TABLE dbo.Sucursal ADD vch_sucutelefono varchar(30) NULL;
GO
IF COL_LENGTH(N'dbo.Sucursal', N'vch_sucuhorario') IS NULL
    ALTER TABLE dbo.Sucursal ADD vch_sucuhorario varchar(80) NULL;
GO
IF COL_LENGTH(N'dbo.Sucursal', N'vch_sucuservicios') IS NULL
    ALTER TABLE dbo.Sucursal ADD vch_sucuservicios varchar(200) NULL;
GO
IF COL_LENGTH(N'dbo.Sucursal', N'vch_sucuprovincia') IS NULL
    ALTER TABLE dbo.Sucursal ADD vch_sucuprovincia varchar(40) NULL;
GO

;WITH datos(codigo, telefono, horario, servicios, provincia) AS (
    SELECT * FROM (VALUES
        ('001', '(074) 123-001', 'Lun-Vie 09:00-16:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, atención en ventanilla', 'Lambayeque'),
        ('002', '(044) 123-002', 'Lun-Vie 09:00-16:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, atención en ventanilla', 'La Libertad'),
        ('003', '(01) 123-0003', 'Lun-Vie 09:00-17:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, pagos, atención en ventanilla', 'Lima'),
        ('004', '(01) 123-0004', 'Lun-Vie 09:00-17:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, pagos, atención en ventanilla', 'Lima'),
        ('005', '(054) 123-005', 'Lun-Vie 09:00-16:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, atención en ventanilla', 'Arequipa'),
        ('006', '(084) 123-006', 'Lun-Vie 09:00-16:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, atención en ventanilla', 'Cusco'),
        ('007', '(073) 123-007', 'Lun-Vie 09:00-16:00, Sáb 09:00-13:00', 'Depósitos, retiros, transferencias, atención en ventanilla', 'Piura')
    ) v(codigo, telefono, horario, servicios, provincia)
)
UPDATE s
SET vch_sucutelefono = COALESCE(s.vch_sucutelefono, d.telefono),
    vch_sucuhorario = COALESCE(s.vch_sucuhorario, d.horario),
    vch_sucuservicios = COALESCE(s.vch_sucuservicios, d.servicios),
    vch_sucuprovincia = COALESCE(s.vch_sucuprovincia, d.provincia)
FROM dbo.Sucursal s
JOIN datos d ON d.codigo = s.chr_sucucodigo;
GO
