-- Añade la imagen del producto. Ejecutar UNA sola vez:
-- si la columna ya existe, MySQL responde "Duplicate column name 'imagen_url'" y no cambia nada.
USE supermercado_inteligente;

ALTER TABLE producto
    ADD COLUMN imagen_url VARCHAR(500) NULL AFTER ean;
