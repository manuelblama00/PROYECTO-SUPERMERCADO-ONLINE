-- Una categoría por producto. NULL conserva los productos aún sin clasificar.
CREATE TABLE IF NOT EXISTS categoria (
    nombre VARCHAR(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin PRIMARY KEY
);
INSERT IGNORE INTO categoria (nombre) VALUES
 ('Lácteos'), ('Panadería'), ('Frutas y verduras'), ('Carnes y pescados'),
 ('Despensa'), ('Desayunos'), ('Bebidas'), ('Dulces y aperitivos'),
 ('Higiene personal'), ('Limpieza'), ('Bebidas alcohólicas');

SET @crear_categoria = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'producto' AND column_name = 'categoria'
), 'SELECT 1', 'ALTER TABLE producto ADD COLUMN categoria VARCHAR(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NULL, ADD CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria) REFERENCES categoria(nombre)');
PREPARE migrar_categoria FROM @crear_categoria;
EXECUTE migrar_categoria;
DEALLOCATE PREPARE migrar_categoria;

-- Clasificar únicamente las referencias originales, sin depender de sus identificadores.
UPDATE producto SET categoria = CASE
    WHEN marca IN ('Nocilla','Saimaza','Lotus') THEN 'Desayunos'
    WHEN marca IN ('Valor','Nestlé','Lindt','Pringles') THEN 'Dulces y aperitivos'
    WHEN marca IN ('Estrella Galicia','El Águila','J&B','Coto de Imaz','La Castellana','Barceló','Johnnie Walker') THEN 'Bebidas alcohólicas'
    WHEN marca IN ('Coca-Cola','Font Vella','Fuze Tea') THEN 'Bebidas'
    WHEN marca = 'Puleva' THEN 'Lácteos'
    WHEN marca = 'Ybarra' THEN 'Despensa'
    WHEN marca = 'Listerine' THEN 'Higiene personal'
END
WHERE categoria IS NULL AND (nombre, marca) IN (
    ('Crema de cacao con avellanas original', 'Nocilla'),
    ('Café molido natural', 'Saimaza'),
    ('Chocolate puro con almendras enteras', 'Valor'),
    ('Surtido de bombones Caja Roja', 'Nestlé'),
    ('Cerveza especial', 'Estrella Galicia'),
    ('Bebida láctea desnatada Omega 3', 'Puleva'),
    ('Crema de galleta caramelizada Biscoff', 'Lotus'),
    ('Enjuague bucal Cuidado Total', 'Listerine'),
    ('Bombones de chocolate con leche Lindor', 'Lindt'),
    ('Cerveza sin filtrar', 'El Águila'),
    ('Whisky escocés', 'J&B'),
    ('Vino tinto reserva DO Rioja', 'Coto de Imaz'),
    ('Licor de anís dulce', 'La Castellana'),
    ('Refresco de cola', 'Coca-Cola'),
    ('Mayonesa', 'Ybarra'),
    ('Agua mineral natural', 'Font Vella'),
    ('Refresco de té sabor limón', 'Fuze Tea'),
    ('Aperitivo de patata original', 'Pringles'),
    ('Ron añejo', 'Barceló'),
    ('Whisky escocés Red Label', 'Johnnie Walker')
);
