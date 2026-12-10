-- =============================================================================
-- Extensión Mashup EurekaBank (MySQL) - Perfil y rol ADMIN
-- Agrega el rol a Credenciales para una base ya creada. Se puede ejecutar varias veces.
-- =============================================================================

USE eurekabank_gr09;

SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'Credenciales' AND COLUMN_NAME = 'vch_rol');
SET @sql = IF(@existe = 0,
    'ALTER TABLE Credenciales ADD COLUMN vch_rol VARCHAR(10) NOT NULL DEFAULT ''CLIENTE'', ADD CONSTRAINT chk_credenciales_rol CHECK (vch_rol IN (''CLIENTE'', ''ADMIN''))',
    'SELECT ''La columna vch_rol ya existe'' AS aviso');
PREPARE sentencia FROM @sql;
EXECUTE sentencia;
DEALLOCATE PREPARE sentencia;

UPDATE Credenciales SET vch_rol = 'ADMIN' WHERE usuario = 'MONSTER';
