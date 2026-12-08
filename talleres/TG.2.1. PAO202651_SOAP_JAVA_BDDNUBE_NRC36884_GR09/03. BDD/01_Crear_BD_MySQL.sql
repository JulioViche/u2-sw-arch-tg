-- TG.2.1 SOAP Java BDDNUBE - GR09
-- Base del Conversor de Unidades en MySQL (AWS EC2). Idempotente.
CREATE DATABASE IF NOT EXISTS conuni_soap_java CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE conuni_soap_java;

CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario    INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,
    activo        TINYINT(1)   NOT NULL DEFAULT 1,
    creado_en     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS conversiones (
    id_conversion  BIGINT AUTO_INCREMENT PRIMARY KEY,
    magnitud       VARCHAR(15) NOT NULL,
    valor          DOUBLE      NOT NULL,
    unidad_origen  VARCHAR(20) NOT NULL,
    unidad_destino VARCHAR(20) NOT NULL,
    resultado      DOUBLE      NOT NULL,
    fecha          TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX ix_conversiones_fecha (fecha)
);
