-- Añade la imagen del producto. Se puede ejecutar varias veces:
-- solo crea la columna imagen_url si todavía no existe.
-- (MySQL no admite ADD COLUMN IF NOT EXISTS, por eso se comprueba en information_schema.)
USE supermercado_inteligente;

SET @columna_existe := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'producto'
      AND COLUMN_NAME = 'imagen_url'
);

SET @sentencia := IF(@columna_existe = 0,
    'ALTER TABLE producto ADD COLUMN imagen_url VARCHAR(500) NULL AFTER ean',
    'SELECT 1');

PREPARE ejecutar FROM @sentencia;
EXECUTE ejecutar;
DEALLOCATE PREPARE ejecutar;
