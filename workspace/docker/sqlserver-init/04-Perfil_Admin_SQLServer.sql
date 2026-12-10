-- =============================================================================
-- Extension Mashup EurekaBank (SQL Server) - Perfil y rol ADMIN
-- Agrega el rol a dbo.Credenciales para una base ya creada (CLIENTE/ADMIN,
-- por defecto CLIENTE) y deja a MONSTER como ADMIN. Se puede ejecutar varias veces.
-- =============================================================================

USE [EurekaBankGR09];
GO

IF COL_LENGTH(N'dbo.Credenciales', N'vch_rol') IS NULL
BEGIN
    ALTER TABLE dbo.Credenciales
        ADD vch_rol VARCHAR(10) NOT NULL
            CONSTRAINT DF_Credenciales_Rol DEFAULT ('CLIENTE');
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Credenciales_Rol')
    ALTER TABLE dbo.Credenciales WITH CHECK
        ADD CONSTRAINT CK_Credenciales_Rol CHECK (vch_rol IN ('CLIENTE', 'ADMIN'));
GO

UPDATE dbo.Credenciales SET vch_rol = 'ADMIN' WHERE usuario = 'MONSTER' AND vch_rol <> 'ADMIN';
GO
