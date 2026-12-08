-- Condición de compra por observación de precio. Ejecutar después del catálogo 03 y 04.
-- La ausencia de otra condición conocida conserva el supuesto de venta por unidad (1).
USE supermercado_inteligente;

SET @multiplo_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'precio_producto' AND COLUMN_NAME = 'multiplo_compra'
);
SET @crear_multiplo := IF(@multiplo_existe = 0,
    'ALTER TABLE precio_producto ADD COLUMN multiplo_compra INT NOT NULL DEFAULT 1, ADD CONSTRAINT chk_multiplo_compra CHECK (multiplo_compra > 0)',
    'SELECT 1');
PREPARE migrar_multiplo FROM @crear_multiplo;
EXECUTE migrar_multiplo;
DEALLOCATE PREPARE migrar_multiplo;

-- Condición documentada de esta observación del catálogo inicial, conservando su precio.
SET @actualizaciones_seguras := @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;
UPDATE precio_producto pp
JOIN producto p ON p.id = pp.producto_id
JOIN tienda t ON t.id = pp.tienda_id
SET pp.multiplo_compra = 6
WHERE t.nombre = 'El Corte Inglés'
  AND p.nombre = 'Agua mineral natural' AND p.marca = 'Font Vella'
  AND p.contenido = 1500 AND p.unidad_medida = 'ml' AND p.unidades_pack = 1
  AND pp.fecha_consulta = '2026-11-17' AND pp.codigo_postal = '41010';
SET SQL_SAFE_UPDATES = @actualizaciones_seguras;
