-- Estructura de gestión. El backend la aplica una vez bajo bloqueo de inicialización.
USE supermercado_inteligente;

SET @existe := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='producto' AND COLUMN_NAME='version');
SET @ddl := IF(@existe=0, 'ALTER TABLE producto ADD COLUMN version BIGINT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE migracion_gestion FROM @ddl;
EXECUTE migracion_gestion;
DEALLOCATE PREPARE migracion_gestion;

SET @existe := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='precio_producto' AND COLUMN_NAME='version');
SET @ddl := IF(@existe=0, 'ALTER TABLE precio_producto ADD COLUMN version BIGINT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE migracion_gestion FROM @ddl;
EXECUTE migracion_gestion;
DEALLOCATE PREPARE migracion_gestion;

-- UNIQUE rechaza identidades repetidas conservando los registros originales.
SET @existe := (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='producto' AND INDEX_NAME='uq_producto_identidad');
SET @ddl := IF(@existe=0, 'ALTER TABLE producto ADD CONSTRAINT uq_producto_identidad UNIQUE (nombre,marca,contenido,unidad_medida,unidades_pack)', 'SELECT 1');
PREPARE migracion_gestion FROM @ddl;
EXECUTE migracion_gestion;
DEALLOCATE PREPARE migracion_gestion;

-- Sin FK al registro de origen: el historial debe sobrevivir a su eliminación.
CREATE TABLE IF NOT EXISTS cambio_catalogo (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entidad VARCHAR(30) NOT NULL,
    entidad_id BIGINT NOT NULL,
    accion VARCHAR(20) NOT NULL,
    usuario VARCHAR(100) NOT NULL,
    instante TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    anterior JSON NULL,
    posterior JSON NULL
);
