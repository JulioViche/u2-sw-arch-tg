-- TG.2.2 SOAP .NET BDDNUBE - GR09
-- Base del Conversor de Unidades en SQL Server (AWS EC2). Idempotente.
IF DB_ID(N'conuni_soap_dotnet') IS NULL CREATE DATABASE [conuni_soap_dotnet];
GO
USE [conuni_soap_dotnet];
GO
IF OBJECT_ID(N'dbo.usuarios', N'U') IS NULL
CREATE TABLE dbo.usuarios (
    id_usuario    INT IDENTITY(1,1) PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,
    activo        BIT          NOT NULL DEFAULT 1,
    creado_en     DATETIME2    NOT NULL DEFAULT SYSUTCDATETIME()
);
GO
IF OBJECT_ID(N'dbo.conversiones', N'U') IS NULL
CREATE TABLE dbo.conversiones (
    id_conversion  BIGINT IDENTITY(1,1) PRIMARY KEY,
    magnitud       VARCHAR(15) NOT NULL,
    valor          FLOAT       NOT NULL,
    unidad_origen  VARCHAR(20) NOT NULL,
    unidad_destino VARCHAR(20) NOT NULL,
    resultado      FLOAT       NOT NULL,
    fecha          DATETIME2   NOT NULL DEFAULT SYSUTCDATETIME(),
    INDEX ix_conversiones_fecha (fecha)
);
GO
